package org.milk13.joint.client.core;

import java.io.IOException;
import java.net.http.HttpClient;
import java.net.http.WebSocket;
import java.time.Duration;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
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
 * An authenticated WebSocket connection to the chat, based on {@code java.net.http.WebSocket}.
 *
 * <pre>
 * try (ChatConnection chat = ChatConnection.open(server, token, listener)) {
 *     chat.sendMessage("Hello");
 * }
 * </pre>
 *
 * <p>{@link #open} connects, sends the {@code auth} message and waits for the server's answer.
 * After that the server sends the room history and new messages to the {@link ChatListener}.
 */
public final class ChatConnection implements AutoCloseable {

    private static final Duration TIMEOUT = Duration.ofSeconds(10);

    private final WebSocket webSocket;
    private final JsonCodec codec;

    private ChatConnection(WebSocket webSocket, JsonCodec codec) {
        this.webSocket = webSocket;
        this.codec = codec;
    }

    public static ChatConnection open(ServerAddress server, String token, ChatListener listener)
            throws ApiException, IOException, InterruptedException {
        return open(Http.newClient(), server, token, listener);
    }

    /**
     * Connects and authenticates.
     *
     * @throws ApiException if the server rejects the token
     * @throws IOException  if the server cannot be reached or does not answer in time
     */
    public static ChatConnection open(HttpClient http, ServerAddress server, String token, ChatListener listener)
            throws ApiException, IOException, InterruptedException {
        JsonCodec codec = new JsonCodec();
        Envelope auth = Envelope.of(new AuthPayload(token));
        Receiver receiver = new Receiver(codec, listener, auth.id());

        WebSocket webSocket = await(http.newWebSocketBuilder()
                .connectTimeout(TIMEOUT)
                .buildAsync(server.webSocketUri(), receiver), "connect to " + server);
        ChatConnection connection = new ChatConnection(webSocket, codec);
        try {
            connection.send(auth);
            Optional<ErrorPayload> rejection = await(receiver.authResult, "authenticate");
            if (rejection.isPresent()) {
                throw new ApiException(rejection.get().code(), rejection.get().message());
            }
            return connection;
        } catch (ApiException | IOException | InterruptedException e) {
            webSocket.abort();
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
        return !webSocket.isInputClosed() && !webSocket.isOutputClosed();
    }

    /** Closes the connection normally (WebSocket status 1000). */
    @Override
    public void close() {
        if (webSocket.isOutputClosed()) {
            return;
        }
        try {
            webSocket.sendClose(WebSocket.NORMAL_CLOSURE, "bye").get(TIMEOUT.toMillis(), TimeUnit.MILLISECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            webSocket.abort();
        } catch (ExecutionException | TimeoutException e) {
            webSocket.abort();
        }
    }

    /**
     * java.net.http allows only one outstanding send at a time, so sending is synchronized and
     * waits until the message has been handed to the network.
     */
    private synchronized void send(Envelope envelope) throws IOException, InterruptedException {
        await(webSocket.sendText(codec.encode(envelope), true), "send a message");
    }

    /** Waits for a future and turns its failure into the matching checked exception. */
    private static <T> T await(CompletableFuture<T> future, String action) throws IOException, InterruptedException {
        try {
            return future.get(TIMEOUT.toMillis(), TimeUnit.MILLISECONDS);
        } catch (TimeoutException e) {
            future.cancel(true);
            throw new IOException("Timed out trying to " + action);
        } catch (ExecutionException e) {
            throw new IOException("Could not " + action + ": " + e.getCause().getMessage(), e.getCause());
        }
    }

    /**
     * Receives WebSocket events from java.net.http. The JDK calls these methods one at a time,
     * and delivers the next message only after {@code request(1)}.
     */
    private static final class Receiver implements WebSocket.Listener {

        private final JsonCodec codec;
        private final ChatListener listener;
        private final String authId;
        /**
         * Completed when the server answers the {@code auth} message: with an empty Optional for
         * {@code ack}, or with the {@code error} the server sent. Fails if the connection breaks.
         */
        final CompletableFuture<Optional<ErrorPayload>> authResult = new CompletableFuture<>();
        /** Set once the server accepted the token; before that, the listener gets no events. */
        private volatile boolean authenticated;
        /** A long message can arrive in several parts; they are collected here. */
        private final StringBuilder buffer = new StringBuilder();

        Receiver(JsonCodec codec, ChatListener listener, String authId) {
            this.codec = codec;
            this.listener = listener;
            this.authId = authId;
        }

        @Override
        public void onOpen(WebSocket webSocket) {
            webSocket.request(1);
        }

        @Override
        public CompletionStage<?> onText(WebSocket webSocket, CharSequence data, boolean last) {
            buffer.append(data);
            if (last) {
                String json = buffer.toString();
                buffer.setLength(0);
                dispatch(json);
            }
            webSocket.request(1);
            return null;
        }

        @Override
        public CompletionStage<?> onClose(WebSocket webSocket, int statusCode, String reason) {
            String text = "Connection closed (" + statusCode + (reason.isEmpty() ? "" : ": " + reason) + ")";
            authResult.completeExceptionally(new IOException(text));
            if (authenticated) {
                listener.onDisconnected(text);
            }
            return null;
        }

        @Override
        public void onError(WebSocket webSocket, Throwable error) {
            authResult.completeExceptionally(error);
            if (authenticated) {
                listener.onDisconnected("Connection failed: " + error);
            }
        }

        private void dispatch(String json) {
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
            if (payload instanceof ChatMessagePayload message) {
                listener.onMessage(message);
            } else if (payload instanceof AckPayload ack) {
                if (authId.equals(ack.ref())) {
                    authenticated = true;
                    authResult.complete(Optional.empty());
                } else {
                    listener.onAck(ack);
                }
            } else if (payload instanceof ErrorPayload error) {
                if (authId.equals(error.ref())) {
                    authResult.complete(Optional.of(error));
                } else {
                    listener.onError(error);
                }
            }
            // AuthPayload is never sent by the server; ignore it.
        }
    }
}
