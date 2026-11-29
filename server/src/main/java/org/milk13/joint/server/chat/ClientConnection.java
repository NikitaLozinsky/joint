package org.milk13.joint.server.chat;

import java.io.IOException;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import jakarta.websocket.CloseReason;
import org.apache.tomcat.websocket.WsSession;
import org.milk13.joint.protocol.JsonCodec;
import org.milk13.joint.protocol.message.Envelope;
import org.milk13.joint.protocol.message.ErrorPayload;
import org.milk13.joint.server.auth.User;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.PingMessage;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.adapter.NativeWebSocketSession;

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
    private record Outgoing(WebSocketMessage<?> frame, CloseStatus closeStatus) {
    }

    private final WebSocketSession session;
    private final JsonCodec codec;
    private final ScheduledExecutorService timers;
    private ScheduledFuture<?> timer;
    private ScheduledFuture<?> pongTimeout;
    private long pingSequence;
    private volatile boolean closing;
    private final BlockingQueue<Outgoing> outbox = new LinkedBlockingQueue<>(OUTBOX_LIMIT);
    /** Set by {@link #open} right after construction, before the object is shared. */
    private Thread sender;
    /** {@code null} until the client has sent a valid {@code auth} message. */
    private volatile User user;
    /** Hash of the token the connection was authenticated with: logging out closes the connection. */
    private volatile String tokenHash;

    private ClientConnection(WebSocketSession session, JsonCodec codec, ScheduledExecutorService timers) {
        this.session = session;
        this.codec = codec;
        this.timers = timers;
    }

    /**
     * Creates the connection and starts its sender thread. The thread is started only after the
     * object is completely built (starting it in the constructor would let the thread see a
     * half-initialized object).
     */
    public static ClientConnection open(WebSocketSession session, JsonCodec codec, ScheduledExecutorService timers) {
        ClientConnection connection = new ClientConnection(session, codec, timers);
        synchronized (connection) {
            connection.sender = Thread.ofPlatform().daemon().name("joint-sender-" + session.getId())
                    .start(connection::sendLoop);
            if (timers.isShutdown()) {
                connection.shutdown();
            } else {
                connection.timer = timers.schedule(connection::expireUnauthenticated, 10, TimeUnit.SECONDS);
            }
        }
        return connection;
    }

    public boolean isOpen() {
        return !closing && session.isOpen();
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

    private synchronized void expireUnauthenticated() {
        if (user == null) {
            closePromptly(CloseStatus.POLICY_VIOLATION.withReason("authentication timeout"));
        }
    }

    synchronized boolean authenticated(User user, String tokenHash) {
        if (!isOpen()) {
            return false;
        }
        timer.cancel(false);
        timer = timers.scheduleWithFixedDelay(() -> enqueue(new PingMessage()), 30, 30, TimeUnit.SECONDS);
        this.tokenHash = tokenHash;
        this.user = user;
        return true;
    }

    // Start the reply deadline when the sender reaches the ping, even if chat frames were queued ahead.
    private synchronized boolean beginPing() {
        if (closing) {
            return false;
        }
        if (pongTimeout == null) {
            long sequence = ++pingSequence;
            pongTimeout = timers.schedule(() -> expirePing(sequence), 60, TimeUnit.SECONDS);
        }
        return true;
    }

    private synchronized void expirePing(long sequence) {
        if (pongTimeout != null && sequence == pingSequence) {
            closePromptly(CloseStatus.SERVER_ERROR.withReason("pong timeout"));
        }
    }

    synchronized void receivedPong() {
        if (pongTimeout != null) {
            pongTimeout.cancel(false);
            pongTimeout = null;
        }
    }

    /** Queues a message; returns at once. A client that is too far behind is disconnected. */
    public void send(Envelope envelope) {
        enqueue(new TextMessage(codec.encode(envelope)));
    }

    private synchronized void enqueue(WebSocketMessage<?> frame) {
        if (!isOpen()) {
            return;
        }
        if (!outbox.offer(new Outgoing(frame, null))) {
            log.info("{} has {} unsent messages, closing the connection", this, OUTBOX_LIMIT);
            closePromptly(CloseStatus.SESSION_NOT_RELIABLE);
        }
    }

    public void sendError(String ref, String code, String message) {
        send(Envelope.of(new ErrorPayload(ref, code, message)));
    }

    synchronized void shutdown() {
        closePromptly(CloseStatus.GOING_AWAY.withReason("server shutdown"));
    }

    private void closePromptly(CloseStatus status) {
        if (!closing) {
            outbox.clear();
            close(status);
        }
    }

    /** Closes the connection after the messages queued before (for example an error reply) are sent. */
    public synchronized void close(CloseStatus status) {
        if (closing) {
            return;
        }
        finish();
        Outgoing close = new Outgoing(null, status);
        if (!outbox.offer(close)) {
            outbox.clear();
            outbox.add(close);
        }
    }

    synchronized void stopSending() {
        finish();
        if (sender != Thread.currentThread()) {
            sender.interrupt();
        }
    }

    private void finish() {
        closing = true;
        if (timer != null) {
            timer.cancel(false);
        }
        receivedPong();
    }

    void awaitSender(long deadlineNanos) throws InterruptedException {
        long left = deadlineNanos - System.nanoTime();
        if (left > 0) {
            TimeUnit.NANOSECONDS.timedJoin(sender, left);
        }
    }

    /** The sender thread: writes queued messages one after another until the connection ends. */
    private void sendLoop() {
        try {
            while (true) {
                Outgoing next = outbox.take();
                if (next.closeStatus() != null) {
                    closeSocket(next.closeStatus());
                    return;
                }
                if (next.frame() instanceof PingMessage && !beginPing()) {
                    continue;
                }
                // Blocks while the client does not read; Tomcat gives up after 20 s (IOException).
                session.sendMessage(next.frame());
            }
        } catch (InterruptedException e) {
            // The connection was closed: stop.
        } catch (IOException | RuntimeException e) {
            if (session.isOpen()) {
                log.info("Could not send to {}, closing the connection: {}", this, e.toString());
                try {
                    session.close(CloseStatus.SESSION_NOT_RELIABLE);
                } catch (IOException closeError) {
                    log.debug("Error while closing {}", this, closeError);
                }
            }
        }
    }

    private void closeSocket(CloseStatus status) throws IOException {
        // A stalled receiver cannot complete the close handshake. Release its TCP socket after the close frame.
        if (status.equals(CloseStatus.SESSION_NOT_RELIABLE) && session instanceof NativeWebSocketSession nativeSession) {
            WsSession tomcat = nativeSession.getNativeSession(WsSession.class);
            if (tomcat != null) {
                var reason = new CloseReason(CloseReason.CloseCodes.getCloseCode(status.getCode()), status.getReason());
                tomcat.doClose(reason, reason, true);
                return;
            }
        }
        session.close(status);
    }

    @Override
    public String toString() {
        return "connection " + session.getId() + (user != null ? " (" + user.username() + ")" : "");
    }
}
