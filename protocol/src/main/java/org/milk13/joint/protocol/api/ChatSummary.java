package org.milk13.joint.protocol.api;

import java.util.List;
import org.milk13.joint.protocol.message.ChatMessagePayload;

/**
 * One chat as a member sees it: an entry of {@code GET /api/chats} and the content of a
 * {@code chat.updated} message. {@code title}, {@code peer}, {@code unreadCount} and
 * {@code lastReadMessageId} depend on who asks.
 *
 * @param id                unique id of the chat on this server
 * @param kind              one of {@link org.milk13.joint.protocol.ChatKinds}
 * @param title             what to show as the name: "general", the group title, or for a
 *                          direct chat the other user's name
 * @param peer              direct chats only: the other user's name
 * @param owner             groups only: the user who may add members
 * @param members           user names in alphabetical order; empty for the general chat
 *                          (everyone is a member, see {@code memberCount})
 * @param memberCount       number of members
 * @param lastMessage       the newest message, or {@code null} if the chat is empty
 * @param unreadCount       messages of other users that are newer than {@code lastReadMessageId}
 * @param lastReadMessageId id of the newest message this user has marked as read (0 = none)
 */
public record ChatSummary(long id, String kind, String title, String peer, String owner, List<String> members,
                          int memberCount, ChatMessagePayload lastMessage, int unreadCount,
                          long lastReadMessageId) {

    public ChatSummary {
        members = members == null ? List.of() : List.copyOf(members);
    }
}
