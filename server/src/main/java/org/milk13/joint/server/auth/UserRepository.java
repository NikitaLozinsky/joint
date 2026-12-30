package org.milk13.joint.server.auth;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.milk13.joint.protocol.Roles;
import org.milk13.joint.protocol.api.UserSummary;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** Access to the {@code users} table. */
@Repository
public class UserRepository {

    /** A user row including the password hash. */
    public record StoredUser(long id, String username, String passwordHash) {
    }

    private final JdbcClient jdbc;

    public UserRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    /** Finds a user by name, ignoring case. */
    public Optional<StoredUser> findByUsername(String username) {
        return jdbc.sql("SELECT id, username, password_hash FROM users WHERE username = ?")
                .param(username)
                .query((rs, rowNum) -> new StoredUser(rs.getLong("id"), rs.getString("username"),
                        rs.getString("password_hash")))
                .optional();
    }

    /** Finds a user by id including password hash (for ownership transfer verification). */
    public Optional<StoredUser> findStoredById(long userId) {
        return jdbc.sql("SELECT id, username, password_hash FROM users WHERE id = ?")
                .param(userId)
                .query((rs, rowNum) -> new StoredUser(rs.getLong("id"), rs.getString("username"),
                        rs.getString("password_hash")))
                .optional();
    }

    /** Finds a user by name, ignoring case; the result has the name as it was registered. */
    public Optional<User> findUser(String username) {
        return jdbc.sql("SELECT id, username FROM users WHERE username = ?")
                .param(username)
                .query((rs, rowNum) -> new User(rs.getLong("id"), rs.getString("username")))
                .optional();
    }

    boolean existsByUsername(String username) {
        return jdbc.sql("SELECT COUNT(*) FROM users WHERE username = ?")
                .param(username)
                .query(Integer.class)
                .single() > 0;
    }

    /**
     * The role the user has now, one of {@link Roles}. Permission checks call this every time
     * instead of remembering the role: a change takes effect with the next request, also on
     * connections that were opened before it.
     */
    public String roleOf(long userId) {
        return jdbc.sql("SELECT role FROM users WHERE id = ?").param(userId).query(String.class).single();
    }

    /** Whether the server has any registered user at all. */
    public boolean anyUserExists() {
        return jdbc.sql("SELECT COUNT(*) FROM users").query(Integer.class).single() > 0;
    }

    /** Whether the server has its owner already; if not, the next user to register becomes the owner. */
    public boolean ownerExists() {
        return jdbc.sql("SELECT COUNT(*) FROM users WHERE role = ?").param(Roles.OWNER).query(Integer.class).single() > 0;
    }

    public void setRole(long userId, String role) {
        jdbc.sql("UPDATE users SET role = ? WHERE id = ?").params(role, userId).update();
    }

    /**
     * The users whose name contains {@code query} (ignoring case; an empty query matches
     * everyone), in alphabetical order, without the user who asks.
     */
    List<UserSummary> search(String query, long exceptUserId, int limit) {
        // In a LIKE pattern, % and _ are wildcards; "_" is allowed in user names, so escape them.
        String pattern = "%" + query.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_") + "%";
        return jdbc.sql("""
                        SELECT username, role FROM users
                        WHERE username LIKE ? ESCAPE '\\' AND id <> ?
                        ORDER BY username
                        LIMIT ?
                        """)
                .params(pattern, exceptUserId, limit)
                .query((rs, rowNum) -> new UserSummary(rs.getString("username"), rs.getString("role")))
                .list();
    }

    /** Inserts a user and returns the new id. The caller makes sure the name is free. */
    public long insert(String username, String passwordHash, String role, Instant createdAt) {
        return jdbc.sql("INSERT INTO users (username, password_hash, role, created_at) VALUES (?, ?, ?, ?) RETURNING id")
                .params(username, passwordHash, role, createdAt.toEpochMilli())
                .query(Long.class)
                .single();
    }
}
