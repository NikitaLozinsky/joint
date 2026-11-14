package org.milk13.joint.server.chat;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.milk13.joint.protocol.message.ChatMessagePayload;
import org.milk13.joint.server.auth.User;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** Access to the {@code rooms} and {@code messages} tables. */
@Repository
public class ChatRepository {

    private final JdbcClient jdbc;

    public ChatRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public Optional<Long> findRoomId(String roomName) {
        return jdbc.sql("SELECT id FROM rooms WHERE name = ?")
                .param(roomName)
                .query(Long.class)
                .optional();
    }

    /** Stores a message and returns it with the id assigned by the database. */
    public ChatMessagePayload insertMessage(long roomId, String roomName, User author, String text, Instant sentAt) {
        long id = jdbc.sql("INSERT INTO messages (room_id, author_id, body, created_at) VALUES (?, ?, ?, ?) RETURNING id")
                .params(roomId, author.id(), text, sentAt.toEpochMilli())
                .query(Long.class)
                .single();
        return new ChatMessagePayload(id, roomName, author.username(), text, sentAt);
    }

    /** The newest {@code limit} messages of a room, oldest first. */
    public List<ChatMessagePayload> findRecentMessages(long roomId, int limit) {
        return jdbc.sql("""
                        SELECT * FROM (
                            SELECT m.id, r.name AS room, u.username AS author, m.body, m.created_at
                            FROM messages m
                            JOIN rooms r ON r.id = m.room_id
                            JOIN users u ON u.id = m.author_id
                            WHERE m.room_id = ?
                            ORDER BY m.id DESC
                            LIMIT ?
                        ) ORDER BY id
                        """)
                .params(roomId, limit)
                .query(ChatRepository::mapMessage)
                .list();
    }

    private static ChatMessagePayload mapMessage(ResultSet rs, int rowNum) throws SQLException {
        return new ChatMessagePayload(rs.getLong("id"), rs.getString("room"), rs.getString("author"),
                rs.getString("body"), Instant.ofEpochMilli(rs.getLong("created_at")));
    }
}
