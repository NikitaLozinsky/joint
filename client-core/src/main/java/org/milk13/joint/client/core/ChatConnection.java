package org.milk13.joint.client.core;

import java.io.IOException;
import java.time.Duration;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import org.milk13.joint.client.core.transport.Transport;
import org.milk13.joint.client.core.transport.WebSocketChannel;
import org.milk13.joint.protocol.JsonCodec;
import org.milk13.joint.protocol.ProtocolConstants;
import org.milk13.joint.protocol.ProtocolException;
import org.milk13.joint.protocol.message.AckPayload;
import org.milk13.joint.protocol.message.AuthPayload;
import org.milk13.joint.protocol.message.ChatMessagePayload;
import org.milk13.joint.protocol.message.Envelope;
import org.milk13.joint.protocol.message.ErrorPayload;
import org.milk13.joint.protocol.message.Payload;

/**
 * An authenticated WebSocket connection to the chat.
 *
 * <pre>
 * try (ChatConnection chat = ChatConnection.open(transport, server, token, listener)) {
 *     chat.sendMessage("Hello");
 * }
 * </pre>
 *
 * <p>{@link #open} connects, sends the {@code auth} message and waits for the server's answer.
 * After that the server sends the room history and new messages to the {@link ChatListener}.
 */
public final class ChatConnection implements AutoCloseable {

    private static final Duration TIMEOUT = Duration.ofSeconds(10);

    private final WebSocketChannel channel;
    private final JsonCodec codec;

    private ChatConnection(WebSocketChannel channel, JsonCodec codec) {
        this.channel = channel;
        this.codec = codec;
    }

    /**
     * Connects and authenticates.
     *
     * @throws ApiException if the server rejects the token
     * @throws IOException  if the server cannot be reached, answers with something invalid,
     *                      closes the connection or does not answer in time
     */
    public static ChatConnection open(Transport transport, ServerAddress server, String token, ChatListener listener)
            throws ApiException, IOException, InterruptedException {
        JsonCodec codec = new JsonCodec();
        Envelope auth = Envelope.of(new AuthPayload(token));
        Receiver receiver = new Receiver(codec, listener, auth.id());

        WebSocketChannel channel = transport.openWebSocket(server.webSocketUri(), TIMEOUT, receiver);
        ChatConnection connection = new ChatConnection(channel, codec);
        try {
            connection.send(auth);
            Optional<ErrorPayload> rejection = await(receiver.authResult);
            if (rejection.isPresent()) {
                throw new ApiException(rejection.get().code(), rejection.get().message());
            }
            return connection;
        } catch (ApiException | IOException | InterruptedException e) {
            channel.abort();
            throw e;
        }
    }

    /** Sends a message to the room {@code general}; returns the envelope id (see {@link ChatListener#onAck}). */
    public String sendMessage(String text) throws IOException, InterruptedException {
        return sendMessage(ProtocolConstants.DEFAULT_ROOM, text);
    }

    public String sendMessage(String room, String text) throws IOException, InterruptedException {
        Envelope envelope = Envelope.of(ChatMessagePayload.outgoing(room, text));
        send(envelope);
        return envelope.id();
    }

    public boolean isOpen() {
        return channel.isOpen();
    }

    /** Closes the connection normally (WebSocket status 1000). */
    @Override
    public void close() {
        channel.close();
    }

    private void send(Envelope envelope) throws IOException, InterruptedException {
        channel.send(codec.encode(envelope));
    }

    private static <T> T await(CompletableFuture<T> future) throws IOException, InterruptedException {
        try {
            return future.get(TIMEOUT.toMillis(), TimeUnit.MILLISECONDS);
        } catch (TimeoutException e) {
            throw new IOException("Timed out waiting for the server to accept the token");
        } catch (ExecutionException e) {
            Throwable cause = e.getCause();
            if (cause instanceof IOException) {
                throw (IOException) cause;
            }
            throw new IOException("Could not authenticate: " + cause.getMessage(), cause);
        }
    }

    /** A short explanation of the common WebSocket close status codes (RFC 6455, section 7.4.1). */
    static String describeClose(int statusCode) {
        switch (statusCode) {
            case 1000: return "Connection closed";
            case 1001: return "The server is shutting down";
            case 1006: return "Connection lost";
            case 1008: return "Rejected by the server";
            case 1011: return "Server error";
            default: return "Connection closed";
        }
    }

    /** Turns WebSocket events into protocol events for the {@link ChatListener}. */
    private static final class Receiver implements WebSocketChannel.Listener {

        private final JsonCodec codec;
        private final ChatListener listener;
        private final String authId;
        /**
         * Completed when the server answers the {@code auth} message: with an empty Optional for
         * {@code ack}, or with the {@code error} the server sent. Fails if the connection breaks
         * or the server sends something that is not a protocol message.
         */
        final CompletableFuture<Optional<ErrorPayload>> authResult = new CompletableFuture<>();
        /** Set once the server accepted the token; before that, the listener gets no events. */
        private volatile boolean authenticated;

        Receiver(JsonCodec codec, ChatListener listener, String authId) {
            this.codec = codec;
            this.listener = listener;
            this.authId = authId;
        }

        @Override
        public void onText(String json) {
            Envelope envelope;
            try {
                envelope = codec.decode(json);
            } catch (ProtocolException e) {
                if (!authenticated) {
                    // Without this, open() would wait for its timeout although the answer has arrived.
                    authResult.completeExceptionally(
                            new IOException("The server sent an invalid message: " + e.getMessage(), e));
                } else {
                    listener.onError(new ErrorPayload(null, "invalid_server_message", e.getMessage()));
                }
                return;
            }
            Payload payload = envelope.payload();
            if (payload instanceof ChatMessagePayload) {
                listener.onMessage((ChatMessagePayload) payload);
            } else if (payload instanceof AckPayload) {
                AckPayload ack = (AckPayload) payload;
                if (authId.equals(ack.ref())) {
                    authenticated = true;
                    authResult.complete(Optional.empty());
                } else {
                    listener.onAck(ack);
                }
            } else if (payload instanceof ErrorPayload) {
                ErrorPayload error = (ErrorPayload) payload;
                if (authId.equals(error.ref())) {
                    authResult.complete(Optional.of(error));
                } else {
                    listener.onError(error);
                }
            }
            // AuthPayload is never sent by the server; ignore it.
        }

        @Override
        public void onClosed(int statusCode, String reason) {
            String text = describeClose(statusCode) + " (WebSocket status " + statusCode
                    + (reason.isEmpty() ? "" : ": " + reason) + ")";
            authResult.completeExceptionally(new IOException(text));
            if (authenticated) {
                listener.onDisconnected(text);
            }
        }

        @Override
        public void onFailure(Throwable error) {
            authResult.completeExceptionally(new IOException("Connection failed: " + error, error));
            if (authenticated) {
                listener.onDisconnected("Connection failed: " + error);
            }
        }
    }
}
