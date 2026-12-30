package org.milk13.joint.server.admin;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** Access to the {@code server_settings} table (C5). */
@Repository
public class ServerSettingsRepository {

    private final JdbcClient jdbc;

    public ServerSettingsRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public Map<String, String> findAll() {
        Map<String, String> values = new LinkedHashMap<>();
        jdbc.sql("SELECT key, value FROM server_settings")
                .query(rs -> {
                    values.put(rs.getString("key"), rs.getString("value"));
                });
        return values;
    }

    public void upsert(String key, String value, Instant updatedAt, Long updatedBy) {
        jdbc.sql("""
                        INSERT INTO server_settings (key, value, updated_at, updated_by)
                        VALUES (?, ?, ?, ?)
                        ON CONFLICT (key) DO UPDATE SET
                            value = excluded.value,
                            updated_at = excluded.updated_at,
                            updated_by = excluded.updated_by
                        """)
                .params(key, value, updatedAt.toEpochMilli(), updatedBy)
                .update();
    }
}
