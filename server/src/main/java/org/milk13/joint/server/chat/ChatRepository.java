package org.milk13.joint.server.chat;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.milk13.joint.protocol.ChatKinds;
import org.milk13.joint.protocol.api.ChatSummary;
import org.milk13.joint.protocol.message.ChatMessagePayload;
import org.milk13.joint.server.auth.User;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** Access to the {@code chats}, {@code chat_members} and {@code messages} tables. */
@Repository
public class ChatRepository {

    /** A chat without the parts that depend on who looks at it. */
    public record Chat(long id, String kind, String title, Long ownerId) {
    }

    /** A member of a chat, for building {@link ChatSummary#members()}. */
    private record Member(long userId, String username) {
    }

    private final JdbcClient jdbc;

    public ChatRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    // --- chats and members -----------------------------------------------------------------

    public Optional<Chat> findChat(long chatId) {
        return jdbc.sql("SELECT id, kind, title, owner_id FROM chats WHERE id = ?")
                .param(chatId)
                .query((rs, rowNum) -> {
                    long ownerId = rs.getLong("owner_id");
                    return new Chat(rs.getLong("id"), rs.getString("kind"), rs.getString("title"),
                            rs.wasNull() ? null : ownerId);
                })
                .optional();
    }

    /** The id of the chat that every user is a member of (created by the database migration). */
    public long generalChatId() {
        return jdbc.sql("SELECT id FROM chats WHERE kind = ?").param(ChatKinds.GENERAL).query(Long.class).single();
    }

    public Optional<Long> findDirectChatId(String directKey) {
        return jdbc.sql("SELECT id FROM chats WHERE direct_key = ?").param(directKey).query(Long.class).optional();
    }

    /** Creates a chat without members and returns its id. */
    public long insertChat(String kind, String title, Long ownerId, String directKey, Instant createdAt) {
        return jdbc.sql("""
                        INSERT INTO chats (kind, title, owner_id, direct_key, created_at)
                        VALUES (?, ?, ?, ?, ?) RETURNING id
                        """)
                .params(kind, title, ownerId, directKey, createdAt.toEpochMilli())
                .query(Long.class)
                .single();
    }

    /**
     * Makes a user a member of a chat; does nothing if the user is one already. Messages written
     * before the user joined do not count as unread.
     */
    public void addMember(long chatId, long userId, Instant joinedAt) {
        jdbc.sql("""
                        INSERT OR IGNORE INTO chat_members (chat_id, user_id, joined_at, last_read_message_id)
                        VALUES (?, ?, ?, COALESCE((SELECT MAX(id) FROM messages WHERE chat_id = ?), 0))
                        """)
                .params(chatId, userId, joinedAt.toEpochMilli(), chatId)
                .update();
    }

    public void renameGroup(long id, String title) {
        jdbc.sql("UPDATE chats SET title = ? WHERE id = ?").params(title, id).update();
    }

    public void transferOwnership(long id, long owner) {
        jdbc.sql("UPDATE chats SET owner_id = ? WHERE id = ?").params(owner, id).update();
    }

    public void removeMember(long id, long member) {
        jdbc.sql("DELETE FROM chat_members WHERE chat_id = ? AND user_id = ?").params(id, member).update();
    }

    public boolean isMember(long chatId, long userId) {
        return jdbc.sql("SELECT COUNT(*) FROM chat_members WHERE chat_id = ? AND user_id = ?")
                .params(chatId, userId)
                .query(Integer.class)
                .single() > 0;
    }

    public List<Long> findMemberIds(long chatId) {
        return jdbc.sql("SELECT user_id FROM chat_members WHERE chat_id = ?").param(chatId).query(Long.class).list();
    }

    // --- messages --------------------------------------------------------------------------

    public Optional<ChatMessagePayload> findMessageByClientId(long authorId, String clientId) {
        return jdbc.sql("""
                        SELECT m.id, m.chat_id, u.username AS author, m.body, m.created_at
                        FROM messages m JOIN users u ON u.id = m.author_id
                        WHERE m.author_id = ? AND m.client_id = ?
                        """)
                .params(authorId, clientId)
                .query(ChatRepository::mapMessage)
                .optional();
    }

    /** Stores a message and returns it with the id assigned by the database. */
    public ChatMessagePayload insertMessage(long chatId, User author, String text, Instant sentAt, String clientId) {
        long id = jdbc.sql("""
                        INSERT INTO messages (chat_id, author_id, body, created_at, client_id)
                        VALUES (?, ?, ?, ?, ?) RETURNING id
                        """)
                .params(chatId, author.id(), text, sentAt.toEpochMilli(), clientId)
                .query(Long.class)
                .single();
        return new ChatMessagePayload(id, chatId, author.username(), text, sentAt);
    }

    /**
     * Messages of a chat, oldest first.
     *
     * @param before only messages with a smaller id, or {@code null}
     * @param after  only messages with a larger id, or {@code null}
     * @param limit  with {@code after}: the first {@code limit} messages after that id (to read
     *               forward page by page); otherwise the newest {@code limit} messages
     */
    public List<ChatMessagePayload> findMessages(long viewer, long chatId, Long before, Long after, int limit) {
        String newestFirst = after == null ? "DESC" : "ASC";
        return jdbc.sql("""
                        SELECT * FROM (
                            SELECT m.id, m.chat_id, u.username AS author, m.body, m.created_at
                            FROM messages m JOIN users u ON u.id = m.author_id
                            JOIN chat_members cm ON cm.chat_id = m.chat_id AND cm.user_id = ?
                            WHERE m.chat_id = ? AND m.id < ? AND m.id > ?
                            ORDER BY m.id %s
                            LIMIT ?
                        ) ORDER BY id
                        """.formatted(newestFirst))
                .params(viewer, chatId, before == null ? Long.MAX_VALUE : before, after == null ? 0L : after, limit)
                .query(ChatRepository::mapMessage)
                .list();
    }

    /** Moves the user's read mark forward to {@code messageId} (never back, never past the newest message). */
    public boolean markRead(long chatId, long userId, long messageId) {
        return jdbc.sql("""
                        UPDATE chat_members
                        SET last_read_message_id = target
                        FROM (SELECT MIN(?, COALESCE(MAX(id), 0)) AS target FROM messages WHERE chat_id = ?)
                        WHERE chat_id = ? AND user_id = ? AND last_read_message_id < target
                        """)
                .params(messageId, chatId, chatId, userId)
                .update() > 0;
    }

    // --- summaries -------------------------------------------------------------------------

    /** The chats of a user as that user sees them, most recently active first. */
    public List<ChatSummary> findSummaries(long userId) {
        return findSummaries(userId, null);
    }

    /** One chat as a user sees it; empty if the chat does not exist or the user is not a member. */
    public Optional<ChatSummary> findSummary(long chatId, long userId) {
        return findSummaries(userId, chatId).stream().findFirst();
    }

    private List<ChatSummary> findSummaries(long userId, Long onlyChatId) {
        Map<Long, List<Member>> members = findMembers(userId, onlyChatId);
        return jdbc.sql("""
                        SELECT c.id, c.kind, c.title, owner.username AS owner, me.last_read_message_id,
                               (SELECT COUNT(*) FROM chat_members cm WHERE cm.chat_id = c.id) AS member_count,
                               (SELECT COUNT(*) FROM messages x
                                 WHERE x.chat_id = c.id AND x.id > me.last_read_message_id
                                   AND x.author_id <> me.user_id) AS unread_count,
                               last.id AS last_id, last_author.username AS last_author,
                               last.body AS last_body, last.created_at AS last_created_at
                        FROM chat_members me
                        JOIN chats c ON c.id = me.chat_id
                        LEFT JOIN users owner ON owner.id = c.owner_id
                        LEFT JOIN messages last ON last.id = (SELECT MAX(id) FROM messages WHERE chat_id = c.id)
                        LEFT JOIN users last_author ON last_author.id = last.author_id
                        WHERE me.user_id = ? AND (? IS NULL OR c.id = ?)
                        ORDER BY COALESCE(last.created_at, c.created_at) DESC, c.id DESC
                        """)
                .params(userId, onlyChatId, onlyChatId)
                .query((rs, rowNum) -> mapSummary(rs, userId, members))
                .list();
    }

    /** Members of the user's direct and group chats, by chat id, in alphabetical order. */
    private Map<Long, List<Member>> findMembers(long userId, Long onlyChatId) {
        Map<Long, List<Member>> byChat = new HashMap<>();
        jdbc.sql("""
                        SELECT cm.chat_id, u.id AS user_id, u.username
                        FROM chat_members cm
                        JOIN chats c ON c.id = cm.chat_id
                        JOIN users u ON u.id = cm.user_id
                        WHERE c.kind <> ? AND (? IS NULL OR c.id = ?)
                          AND cm.chat_id IN (SELECT chat_id FROM chat_members WHERE user_id = ?)
                        ORDER BY u.username
                        """)
                .params(ChatKinds.GENERAL, onlyChatId, onlyChatId, userId)
                .query((rs, rowNum) -> {
                    byChat.computeIfAbsent(rs.getLong("chat_id"), id -> new ArrayList<>())
                            .add(new Member(rs.getLong("user_id"), rs.getString("username")));
                    return null;
                })
                .list();
        return byChat;
    }

    private static ChatSummary mapSummary(ResultSet rs, long viewerId, Map<Long, List<Member>> membersByChat)
            throws SQLException {
        long chatId = rs.getLong("id");
        String kind = rs.getString("kind");
        List<Member> members = membersByChat.getOrDefault(chatId, List.of());
        String title = rs.getString("title");
        String peer = null;
        if (ChatKinds.DIRECT.equals(kind)) {
            // A direct chat is shown under the name of the other user.
            peer = members.stream().filter(member -> member.userId() != viewerId)
                    .map(Member::username).findFirst().orElse(null);
            title = peer;
        }
        ChatMessagePayload lastMessage = null;
        long lastId = rs.getLong("last_id");
        if (!rs.wasNull()) {
            lastMessage = new ChatMessagePayload(lastId, chatId, rs.getString("last_author"),
                    rs.getString("last_body"), Instant.ofEpochMilli(rs.getLong("last_created_at")));
        }
        return new ChatSummary(chatId, kind, title, peer, rs.getString("owner"),
                members.stream().map(Member::username).toList(), rs.getInt("member_count"), lastMessage,
                rs.getInt("unread_count"), rs.getLong("last_read_message_id"));
    }

    private static ChatMessagePayload mapMessage(ResultSet rs, int rowNum) throws SQLException {
        return new ChatMessagePayload(rs.getLong("id"), rs.getLong("chat_id"), rs.getString("author"),
                rs.getString("body"), Instant.ofEpochMilli(rs.getLong("created_at")));
    }
}
