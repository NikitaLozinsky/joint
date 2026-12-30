package org.milk13.joint.server.chat;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ScheduledThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import org.milk13.joint.protocol.ErrorCodes;
import org.milk13.joint.protocol.JsonCodec;
import org.milk13.joint.protocol.ProtocolException;
import org.milk13.joint.protocol.message.AckPayload;
import org.milk13.joint.protocol.message.AuthPayload;
import org.milk13.joint.protocol.message.ChatMessagePayload;
import org.milk13.joint.protocol.message.BoardChangedPayload;
import org.milk13.joint.protocol.message.ChatRemovedPayload;
import org.milk13.joint.protocol.message.ChatUpdatedPayload;
import org.milk13.joint.protocol.message.Envelope;
import org.milk13.joint.protocol.message.ErrorPayload;
import org.milk13.joint.protocol.message.UserUpdatedPayload;
import org.milk13.joint.server.auth.TokenService;
import org.milk13.joint.server.auth.User;
import org.milk13.joint.server.realtime.ConnectionRegistry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.SmartLifecycle;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.PongMessage;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;

/**
 * Handles the WebSocket endpoint {@code /ws}. The protocol is described in docs/protocol.md:
 * the first message must be {@code auth} with a valid token; after that the client receives the
 * new messages and changes of its chats and can send {@code chat.message}. Older messages are
 * read over REST.
 */
@Component
public class ChatWebSocketHandler extends TextWebSocketHandler implements SmartLifecycle {

    private static final Logger log = LoggerFactory.getLogger(ChatWebSocketHandler.class);

    private final ConnectionRegistry registry;
    private final JsonCodec codec = new JsonCodec();
    private final TokenService tokens;
    private final ChatService chat;
    /** Open connections by WebSocket session id. */
    private final Map<String, ClientConnection> connections = new ConcurrentHashMap<>();

    // Tomcat can accept an upgrade before Spring starts the highest lifecycle phase.
    private ScheduledThreadPoolExecutor timers = newTimers();

    public ChatWebSocketHandler(TokenService tokens, ChatService chat, ConnectionRegistry registry) {
        this.registry = registry;
        this.tokens = tokens;
        this.chat = chat;
    }

    @Override
    public synchronized void start() {
        if (!isRunning()) {
            timers = newTimers();
        }
    }

    private static ScheduledThreadPoolExecutor newTimers() {
        var executor = new ScheduledThreadPoolExecutor(1, Thread.ofPlatform().daemon().name("joint-ws-timer").factory());
        executor.setRemoveOnCancelPolicy(true);
        return executor;
    }

    @Override
    public synchronized boolean isRunning() {
        return !timers.isShutdown();
    }

    @Override
    public void stop() {
        List<ClientConnection> clients;
        synchronized (this) {
            if (!isRunning()) {
                return;
            }
            clients = List.copyOf(connections.values());
            for (ClientConnection client : clients) {
                client.shutdown();
            }
            timers.shutdownNow();
        }
        // One shared deadline for the close frames before Spring stops Tomcat.
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(5);
        try {
            for (ClientConnection client : clients) {
                client.awaitSender(deadline);
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    @Override
    public synchronized void afterConnectionEstablished(WebSocketSession session) {
        ClientConnection client = ClientConnection.open(session, codec, timers);
        if (!isRunning()) {
            return;
        }
        connections.put(session.getId(), client);
        log.debug("Connection {} opened from {}", session.getId(), session.getRemoteAddress());
    }

    @Override
    protected void handleTextMessage(WebSocketSession session, TextMessage message) {
        ClientConnection client = connections.get(session.getId());
        if (client == null || !client.isOpen()) {
            return;
        }
        Envelope envelope;
        try {
            envelope = codec.decode(message.getPayload());
        } catch (ProtocolException e) {
            client.sendError(null, ErrorCodes.BAD_REQUEST, e.getMessage());
            return;
        }

        if (!client.isAuthenticated()) {
            registry.ordered(() -> authenticate(client, envelope));
            return;
        }
        switch (envelope.payload()) {
            case ChatMessagePayload chatMessage -> registry.ordered(() -> postMessage(client, envelope.id(), chatMessage));
            case AuthPayload auth -> client.sendError(envelope.id(), ErrorCodes.BAD_REQUEST, "Already authenticated");
            case BoardChangedPayload changed -> rejectServerOnlyType(client, envelope);
            case ChatRemovedPayload removed -> rejectServerOnlyType(client, envelope);
            case ChatUpdatedPayload updated -> rejectServerOnlyType(client, envelope);
            case UserUpdatedPayload updated -> rejectServerOnlyType(client, envelope);
            case AckPayload ack -> rejectServerOnlyType(client, envelope);
            case ErrorPayload error -> rejectServerOnlyType(client, envelope);
        }
    }

    @Override
    protected void handlePongMessage(WebSocketSession session, PongMessage message) {
        ClientConnection client = connections.get(session.getId());
        if (client != null) {
            client.receivedPong();
        }
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
        ClientConnection client = connections.remove(session.getId());
        if (client != null) {
            client.stopSending();
            registry.disconnect(client);
            log.debug("{} closed: {}", client, status);
        }
    }

    private void authenticate(ClientConnection client, Envelope envelope) {
        if (!(envelope.payload() instanceof AuthPayload auth)) {
            rejectAndClose(client, envelope.id(), "The first message must be of type auth");
            return;
        }
        Optional<User> user = tokens.findUser(auth.token());
        if (user.isEmpty()) {
            rejectAndClose(client, envelope.id(), "Invalid or expired token");
            return;
        }
        if (!client.authenticated(user.get(), TokenService.hash(auth.token()))) {
            return;
        }
        log.info("{} authenticated", client);
        client.send(Envelope.of(new AckPayload(envelope.id())));
        registry.connect(client);
    }

    private void postMessage(ClientConnection client, String ref, ChatMessagePayload message) {
        try {
            chat.post(client.user(), message.chatId(), message.text(), ref)
                    .ifPresent(stored -> client.send(Envelope.of(stored)));
            client.send(Envelope.of(new AckPayload(ref)));
        } catch (ChatException e) {
            client.sendError(ref, e.code(), e.getMessage());
        } catch (RuntimeException e) {
            log.error("Could not post message from {}", client, e);
            client.sendError(ref, ErrorCodes.INTERNAL_ERROR, "The server could not store the message");
        }
    }

    private static void rejectServerOnlyType(ClientConnection client, Envelope envelope) {
        client.sendError(envelope.id(), ErrorCodes.BAD_REQUEST,
                "Clients may not send messages of type " + envelope.type().wireName());
    }

    private static void rejectAndClose(ClientConnection client, String ref, String message) {
        client.sendError(ref, ErrorCodes.UNAUTHORIZED, message);
        client.close(CloseStatus.POLICY_VIOLATION);
    }
}
