package org.milk13.joint.server.realtime;

import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;
import org.milk13.joint.protocol.message.Envelope;
import org.milk13.joint.server.chat.ClientConnection;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;

/** Orders storage and fan-out against registration. Socket writes run on each connection's sender. */
@Component
public final class ConnectionRegistry {

    private final Map<Long, Set<ClientConnection>> connections = new HashMap<>();

    public synchronized void ordered(Runnable action) {
        action.run();
    }

    public synchronized <T> T ordered(Supplier<T> action) {
        return action.get();
    }

    /** Starts delivering messages and chat changes to an authenticated connection. */
    public synchronized void connect(ClientConnection client) {
        // The client may have disconnected meanwhile.
        if (client.isOpen()) {
            connections.computeIfAbsent(client.user().id(), id -> new LinkedHashSet<>()).add(client);
        }
    }

    public synchronized void disconnect(ClientConnection client) {
        if (client.user() == null) {
            return;
        }
        Set<ClientConnection> ofUser = connections.get(client.user().id());
        if (ofUser != null) {
            ofUser.remove(client);
            if (ofUser.isEmpty()) {
                connections.remove(client.user().id());
            }
        }
    }

    /** Closes the connections that were authenticated with a token that has just been revoked. */
    public synchronized void disconnectSession(String tokenHash) {
        for (Set<ClientConnection> ofUser : connections.values()) {
            for (ClientConnection client : ofUser) {
                if (client.usesToken(tokenHash)) {
                    client.close(CloseStatus.POLICY_VIOLATION.withReason("logged out"));
                }
            }
        }
    }

    public synchronized boolean isConnected(long userId) {
        return connections.containsKey(userId);
    }

    public synchronized void sendToUser(long userId, Envelope envelope) {
        for (ClientConnection client : connections.getOrDefault(userId, Set.of())) {
            client.send(envelope);
        }
    }

    public synchronized void sendToUsers(Collection<Long> userIds, Envelope envelope) {
        for (long userId : userIds) {
            sendToUser(userId, envelope);
        }
    }
}
