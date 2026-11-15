package org.milk13.joint.protocol.message;

import java.time.Instant;

/**
 * A chat message, in both directions, and an entry of the message history
 * ({@code GET /api/chats/{id}/messages}).
 *
 * <p>Client to server: only {@code chatId} and {@code text} are set.
 * Server to client: all fields are set; {@code messageId}, {@code author} and {@code sentAt}
 * are assigned by the server when the message is stored. Values for these fields sent by a
 * client are ignored.
 *
 * @param messageId grows with every message stored on the server, in every chat: gives the order
 * @param chatId    the chat the message belongs to
 */
public record ChatMessagePayload(Long messageId, Long chatId, String author, String text, Instant sentAt)
        implements Payload {

    /** Creates the payload a client sends: the server fills in the remaining fields. */
    public static ChatMessagePayload outgoing(long chatId, String text) {
        return new ChatMessagePayload(null, chatId, null, text, null);
    }
}
