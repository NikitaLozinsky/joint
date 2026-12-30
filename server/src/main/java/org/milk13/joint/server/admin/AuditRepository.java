package org.milk13.joint.server.admin;

import java.time.Instant;
import java.util.List;
import org.milk13.joint.protocol.api.AuditEntry;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/**
 * Append-only access to {@code audit_log} (C5). Callers must never place passwords, tokens, or
 * invitation codes in {@code target} or {@code detail} (T7).
 */
@Repository
public class AuditRepository {

    private final JdbcClient jdbc;

    public AuditRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public void record(Instant at, Long actorId, String action, String target, String detail) {
        jdbc.sql("INSERT INTO audit_log (at, actor_id, action, target, detail) VALUES (?, ?, ?, ?, ?)")
                .params(at.toEpochMilli(), actorId, action, target, detail)
                .update();
    }

    /** Returns audit entries newest first; when {@code beforeId} is non-null, only entries with {@code id < beforeId}. */
    public List<AuditEntry> list(Long beforeId, int limit) {
        if (beforeId == null) {
            return jdbc.sql("""
                            SELECT a.id, a.at, u.username AS actor, a.action, a.target, a.detail
                            FROM audit_log a
                            LEFT JOIN users u ON u.id = a.actor_id
                            ORDER BY a.id DESC
                            LIMIT ?
                            """)
                    .param(limit)
                    .query((rs, rowNum) -> new AuditEntry(
                            rs.getLong("id"),
                            Instant.ofEpochMilli(rs.getLong("at")),
                            rs.getString("actor"),
                            rs.getString("action"),
                            rs.getString("target"),
                            rs.getString("detail")))
                    .list();
        }
        return jdbc.sql("""
                        SELECT a.id, a.at, u.username AS actor, a.action, a.target, a.detail
                        FROM audit_log a
                        LEFT JOIN users u ON u.id = a.actor_id
                        WHERE a.id < ?
                        ORDER BY a.id DESC
                        LIMIT ?
                        """)
                .params(beforeId, limit)
                .query((rs, rowNum) -> new AuditEntry(
                        rs.getLong("id"),
                        Instant.ofEpochMilli(rs.getLong("at")),
                        rs.getString("actor"),
                        rs.getString("action"),
                        rs.getString("target"),
                        rs.getString("detail")))
                .list();
    }
}
