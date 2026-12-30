package org.milk13.joint.server.admin;

import java.security.SecureRandom;
import java.time.Instant;
import java.util.Locale;
import java.util.Optional;
import org.milk13.joint.server.auth.TokenService;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/**
 * Storage for invitation codes in {@code invites} (C5, C9.3). Only the SHA-256 hash of the
 * normalized Crockford Base32 code is persisted.
 */
@Repository
public class InviteRepository {

    private static final String BASE32 = "0123456789ABCDEFGHJKMNPQRSTVWXYZ";
    private static final int CODE_CHARS = 16;

    private final SecureRandom random = new SecureRandom();
    private final JdbcClient jdbc;

    public InviteRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    /** Generates a 16-character (80-bit) Crockford Base32 code formatted as {@code XXXX-XXXX-XXXX-XXXX}. */
    public String generateCode() {
        StringBuilder raw = new StringBuilder(CODE_CHARS);
        for (int i = 0; i < CODE_CHARS; i++) {
            raw.append(BASE32.charAt(random.nextInt(BASE32.length())));
        }
        return raw.substring(0, 4) + "-" + raw.substring(4, 8) + "-" + raw.substring(8, 12) + "-" + raw.substring(12, 16);
    }

    /** Normalizes user-typed invite codes (strips dashes/spaces, Crockford O->0, I/L->1) before hashing. */
    public static String normalize(String code) {
        if (code == null) {
            return "";
        }
        StringBuilder out = new StringBuilder(code.length());
        for (int i = 0; i < code.length(); i++) {
            char ch = code.charAt(i);
            if (ch == '-' || Character.isWhitespace(ch)) {
                continue;
            }
            ch = Character.toUpperCase(ch);
            if (ch == 'O') ch = '0';
            if (ch == 'I' || ch == 'L') ch = '1';
            out.append(ch);
        }
        return out.toString();
    }

    public static String hashCode(String rawCode) {
        String normalized = normalize(rawCode);
        if (normalized.isEmpty()) {
            return "";
        }
        return TokenService.hash(normalized.toUpperCase(Locale.ROOT));
    }

    public void insert(String codeHash, long createdBy, Instant createdAt, Instant expiresAt, int maxUses, String role) {
        jdbc.sql("""
                        INSERT INTO invites (code_hash, created_by, created_at, expires_at, max_uses, uses, role)
                        VALUES (?, ?, ?, ?, ?, 0, ?)
                        """)
                .params(codeHash, createdBy, createdAt.toEpochMilli(), expiresAt.toEpochMilli(), maxUses, role)
                .update();
    }

    /**
     * Atomically consumes one use of an active invite code. Must be called inside a transaction
     * ({@code BEGIN IMMEDIATE}, DB3/DB4) so concurrent registrations cannot exceed {@code max_uses}.
     *
     * @return the role granted by the invite, or empty if unknown, expired, or exhausted
     */
    public Optional<String> consume(String rawCode, Instant now) {
        String hash = hashCode(rawCode);
        if (hash.isEmpty()) {
            return Optional.empty();
        }
        record Row(String role, long expiresAt, int uses, int maxUses) { }
        Optional<Row> found = jdbc.sql("SELECT role, expires_at, uses, max_uses FROM invites WHERE code_hash = ?")
                .param(hash)
                .query((rs, rowNum) -> new Row(
                        rs.getString("role"),
                        rs.getLong("expires_at"),
                        rs.getInt("uses"),
                        rs.getInt("max_uses")))
                .optional();
        if (found.isEmpty()) {
            return Optional.empty();
        }
        Row row = found.get();
        if (row.expiresAt() <= now.toEpochMilli() || row.uses() >= row.maxUses()) {
            return Optional.empty();
        }
        int updated = jdbc.sql("UPDATE invites SET uses = uses + 1 WHERE code_hash = ? AND uses < max_uses")
                .param(hash)
                .update();
        return updated == 1 ? Optional.of(row.role()) : Optional.empty();
    }
}
