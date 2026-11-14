package org.milk13.joint.server.auth;

import java.time.Instant;
import java.util.Optional;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** Access to the {@code users} table. */
@Repository
public class UserRepository {

    /** A user row including the password hash; only used inside the auth package. */
    record StoredUser(long id, String username, String passwordHash) {
    }

    private final JdbcClient jdbc;

    public UserRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    /** Finds a user by name, ignoring case. */
    Optional<StoredUser> findByUsername(String username) {
        return jdbc.sql("SELECT id, username, password_hash FROM users WHERE username = ?")
                .param(username)
                .query((rs, rowNum) -> new StoredUser(rs.getLong("id"), rs.getString("username"),
                        rs.getString("password_hash")))
                .optional();
    }

    boolean existsByUsername(String username) {
        return jdbc.sql("SELECT COUNT(*) FROM users WHERE username = ?")
                .param(username)
                .query(Integer.class)
                .single() > 0;
    }

    /**
     * Inserts a user and returns the new id.
     *
     * @throws org.springframework.dao.DataIntegrityViolationException if the username exists
     */
    long insert(String username, String passwordHash, Instant createdAt) {
        return jdbc.sql("INSERT INTO users (username, password_hash, created_at) VALUES (?, ?, ?) RETURNING id")
                .params(username, passwordHash, createdAt.toEpochMilli())
                .query(Long.class)
                .single();
    }
}
