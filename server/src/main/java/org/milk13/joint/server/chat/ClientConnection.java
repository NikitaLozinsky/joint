package org.milk13.joint.server.chat;

import java.io.IOException;
import org.milk13.joint.protocol.JsonCodec;
import org.milk13.joint.protocol.message.Envelope;
import org.milk13.joint.protocol.message.ErrorPayload;
import org.milk13.joint.server.auth.User;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.ConcurrentWebSocketSessionDecorator;

/** One client's WebSocket connection, before and after authentication. */
public class ClientConnection {

    private static final Logger log = LoggerFactory.getLogger(ClientConnection.class);

    /** A client that cannot receive for 10 s, or that has 1 MiB of unsent messages, is disconnected. */
    private static final int SEND_TIME_LIMIT_MS = 10_000;
    private static final int SEND_BUFFER_LIMIT_BYTES = 1024 * 1024;

    private final WebSocketSession session;
    private final JsonCodec codec;
    /** {@code null} until the client has sent a valid {@code auth} message. */
    private volatile User user;

    public ClientConnection(WebSocketSession session, JsonCodec codec) {
        // A WebSocketSession must not be used by two threads at the same time. The decorator
        // queues messages, so broadcasts from several threads are sent one after another.
        this.session = new ConcurrentWebSocketSessionDecorator(session, SEND_TIME_LIMIT_MS, SEND_BUFFER_LIMIT_BYTES);
        this.codec = codec;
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

    void authenticated(User user) {
        this.user = user;
    }

    /**
     * Sends a message; a client that cannot receive it is disconnected. Note that closing the
     * session makes Tomcat call {@code afterConnectionClosed} immediately, on this thread.
     */
    public void send(Envelope envelope) {
        if (!session.isOpen()) {
            return;
        }
        try {
            session.sendMessage(new TextMessage(codec.encode(envelope)));
        } catch (IOException | RuntimeException e) {
            // RuntimeException includes SessionLimitExceededException (slow client, see limits above).
            log.info("Could not send to {}, closing the connection: {}", this, e.toString());
            close(CloseStatus.SESSION_NOT_RELIABLE);
        }
    }

    public void sendError(String ref, String code, String message) {
        send(Envelope.of(new ErrorPayload(ref, code, message)));
    }

    public void close(CloseStatus status) {
        try {
            session.close(status);
        } catch (IOException e) {
            log.debug("Error while closing {}", this, e);
        }
    }

    @Override
    public String toString() {
        return "connection " + session.getId() + (user != null ? " (" + user.username() + ")" : "");
    }
}
