package org.milk13.joint.server.chat;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import org.milk13.joint.protocol.ErrorCodes;
import org.milk13.joint.protocol.ProtocolConstants;
import org.milk13.joint.protocol.message.ChatMessagePayload;
import org.milk13.joint.protocol.message.Envelope;
import org.milk13.joint.server.auth.User;
import org.springframework.stereotype.Service;

/**
 * The chat room {@code general}: stores messages and delivers them to every connected client.
 *
 * <p>{@link #join} and {@link #post} are {@code synchronized} on the same object. Because of
 * that, a message is either already in the history a joining client receives, or it is posted
 * after the client joined and is delivered live: never both, never neither.
 *
 * <p>Inside the lock, messages are only put into each client's outbox
 * ({@link ClientConnection#send} does not wait for the network), so a client that does not read
 * cannot hold up the room. Each outbox is sent in order, so the order of the history and of new
 * messages is the same for every client.
 */
@Service
public class ChatService {

    /** How many old messages a client receives when it connects. */
    static final int HISTORY_LIMIT = 100;

    private final ChatRepository repository;
    /** Authenticated clients in the room. Guarded by {@code this}. */
    private final Set<ClientConnection> members = new LinkedHashSet<>();

    public ChatService(ChatRepository repository) {
        this.repository = repository;
    }

    /** Sends the recent history to the client, then adds it to the room. */
    public synchronized void join(ClientConnection client) {
        long roomId = repository.findRoomId(ProtocolConstants.DEFAULT_ROOM).orElseThrow();
        for (ChatMessagePayload message : repository.findRecentMessages(roomId, HISTORY_LIMIT)) {
            client.send(Envelope.of(message));
        }
        // The client may have disconnected meanwhile.
        if (client.isOpen()) {
            members.add(client);
        }
    }

    public synchronized void leave(ClientConnection client) {
        members.remove(client);
    }

    /** Validates and stores a message, then sends it to everyone in the room, including the author. */
    public synchronized ChatMessagePayload post(User author, String room, String text) throws ChatException {
        if (text == null || text.isBlank()) {
            throw new ChatException(ErrorCodes.BAD_REQUEST, "Message text must not be empty");
        }
        if (text.length() > ProtocolConstants.MAX_MESSAGE_LENGTH) {
            throw new ChatException(ErrorCodes.BAD_REQUEST,
                    "Message text must be at most " + ProtocolConstants.MAX_MESSAGE_LENGTH + " characters");
        }
        long roomId = repository.findRoomId(room == null ? "" : room)
                .orElseThrow(() -> new ChatException(ErrorCodes.UNKNOWN_ROOM, "Unknown room: " + room));

        Instant now = Instant.now().truncatedTo(ChronoUnit.MILLIS);
        ChatMessagePayload stored = repository.insertMessage(roomId, room, author, text, now);
        Envelope envelope = Envelope.of(stored);
        // Iterate over a copy, so that closing a connection (which calls leave()) can never
        // change the set while it is being iterated.
        for (ClientConnection member : List.copyOf(members)) {
            member.send(envelope);
        }
        return stored;
    }
}
