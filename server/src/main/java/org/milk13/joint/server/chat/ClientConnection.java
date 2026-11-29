package org.milk13.joint.server.chat;

import java.io.IOException;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import org.milk13.joint.protocol.JsonCodec;
import org.milk13.joint.protocol.message.Envelope;
import org.milk13.joint.protocol.message.ErrorPayload;
import org.milk13.joint.server.auth.User;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;

/**
 * One client's WebSocket connection, before and after authentication.
 *
 * <p><b>Sending.</b> {@link #send} never blocks: it puts the message into this connection's
 * outbox, and the connection's own sender thread writes the outbox to the network in order.
 * A client that stops reading therefore only delays itself, not the room (writing to it blocks
 * only its own sender thread). A client that falls more than {@link #OUTBOX_LIMIT} messages
 * behind is disconnected.
 *
 * <p>The sender is a platform thread, not a virtual thread: Tomcat's blocking write waits inside
 * a {@code synchronized} block, which in Java 21 pins a virtual thread to its carrier thread, so a
 * few stalled clients could block all virtual threads. One thread per connection is fine for a
 * team in a local network.
 */
public final class ClientConnection {

    private static final Logger log = LoggerFactory.getLogger(ClientConnection.class);

    /** How many unsent messages a client may have before it is disconnected as too slow. */
    static final int OUTBOX_LIMIT = 500;

    /** An entry of the outbox: a message to send, or the request to close the connection. */
    private record Outgoing(String text, CloseStatus closeStatus) {
    }

    private final WebSocketSession session;
    private final JsonCodec codec;
    private final BlockingQueue<Outgoing> outbox = new LinkedBlockingQueue<>(OUTBOX_LIMIT);
    /** Set by {@link #open} right after construction, before the object is shared. */
    private Thread sender;
    /** {@code null} until the client has sent a valid {@code auth} message. */
    private volatile User user;
    /** Hash of the token the connection was authenticated with: logging out closes the connection. */
    private volatile String tokenHash;

    private ClientConnection(WebSocketSession session, JsonCodec codec) {
        this.session = session;
        this.codec = codec;
    }

    /**
     * Creates the connection and starts its sender thread. The thread is started only after the
     * object is completely built (starting it in the constructor would let the thread see a
     * half-initialized object).
     */
    public static ClientConnection open(WebSocketSession session, JsonCodec codec) {
        ClientConnection connection = new ClientConnection(session, codec);
        connection.sender = Thread.ofPlatform().daemon().name("joint-sender-" + session.getId())
                .start(connection::sendLoop);
        return connection;
    }

    public boolean isOpen() {
        return session.isOpen();
    }

    public boolean isAuthenticated() {
        return user != null;
    }

    public User user() {
        return user;
    }

    public boolean usesToken(String hash) {
        return hash.equals(tokenHash);
    }

    void authenticated(User user, String tokenHash) {
        this.tokenHash = tokenHash;
        this.user = user;
    }

    /** Queues a message; returns at once. A client that is too far behind is disconnected. */
    public void send(Envelope envelope) {
        if (!session.isOpen()) {
            return;
        }
        if (!outbox.offer(new Outgoing(codec.encode(envelope), null))) {
            log.info("{} has {} unsent messages, closing the connection", this, OUTBOX_LIMIT);
            closeNow(CloseStatus.SESSION_NOT_RELIABLE);
        }
    }

    public void sendError(String ref, String code, String message) {
        send(Envelope.of(new ErrorPayload(ref, code, message)));
    }

    /** Closes the connection after the messages queued before (for example an error reply) are sent. */
    public void close(CloseStatus status) {
        if (!outbox.offer(new Outgoing(null, status))) {
            closeNow(status);
        }
    }

    /** Stops the sender thread; called when the connection has been closed (by either side). */
    void stopSending() {
        sender.interrupt();
    }

    /** For a client that does not read: close without waiting for the queue, on a separate thread. */
    private void closeNow(CloseStatus status) {
        stopSending();
        // Closing writes a close frame, which can block for a slow client; the caller must not wait.
        Thread.ofPlatform().daemon().name("joint-close-" + session.getId()).start(() -> {
            try {
                session.close(status);
            } catch (IOException e) {
                log.debug("Error while closing {}", this, e);
            }
        });
    }

    /** The sender thread: writes queued messages one after another until the connection ends. */
    private void sendLoop() {
        try {
            while (true) {
                Outgoing next = outbox.take();
                if (next.closeStatus() != null) {
                    session.close(next.closeStatus());
                    return;
                }
                // Blocks while the client does not read; Tomcat gives up after 20 s (IOException).
                session.sendMessage(new TextMessage(next.text()));
            }
        } catch (InterruptedException e) {
            // The connection was closed: stop.
        } catch (IOException | RuntimeException e) {
            if (session.isOpen()) {
                log.info("Could not send to {}, closing the connection: {}", this, e.toString());
                closeNow(CloseStatus.SESSION_NOT_RELIABLE);
            }
        }
    }

    @Override
    public String toString() {
        return "connection " + session.getId() + (user != null ? " (" + user.username() + ")" : "");
    }
}
