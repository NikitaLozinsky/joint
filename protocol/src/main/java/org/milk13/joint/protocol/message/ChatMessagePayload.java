package org.milk13.joint.protocol.message;

import java.time.Instant;

/**
 * A chat message, in both directions.
 *
 * <p>Client to server: only {@code room} and {@code text} are set.
 * Server to client: all fields are set; {@code messageId}, {@code author} and {@code sentAt}
 * are assigned by the server when the message is stored. Values for these fields sent by a
 * client are ignored.
 */
public record ChatMessagePayload(Long messageId, String room, String author, String text, Instant sentAt)
        implements Payload {

    /** Creates the payload a client sends: the server fills in the remaining fields. */
    public static ChatMessagePayload outgoing(String room, String text) {
        return new ChatMessagePayload(null, room, null, text, null);
    }
}
