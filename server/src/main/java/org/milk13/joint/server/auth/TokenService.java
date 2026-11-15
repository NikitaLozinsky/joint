package org.milk13.joint.server.auth;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Optional;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;

/**
 * Creates and checks session tokens.
 *
 * <p>A token is 32 random bytes from {@link SecureRandom}, encoded as Base64url text (43
 * characters). The database stores only the SHA-256 hash of each token: whoever reads the
 * database file cannot use the stored values to log in. Hashing with SHA-256 (no salt, fast) is
 * enough here because the token is random and long; slow hashing like BCrypt is only needed for
 * passwords, which people choose and which can be guessed.
 */
@Service
public class TokenService {

    static final Duration TOKEN_LIFETIME = Duration.ofDays(30);
    private static final int TOKEN_BYTES = 32;

    /** A newly created token; {@code token} is the only copy of the plain token. */
    public record IssuedToken(String token, Instant expiresAt) {
    }

    private final SecureRandom random = new SecureRandom();
    private final JdbcClient jdbc;

    public TokenService(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public IssuedToken issue(long userId) {
        byte[] bytes = new byte[TOKEN_BYTES];
        random.nextBytes(bytes);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);

        Instant now = Instant.now().truncatedTo(ChronoUnit.MILLIS);
        Instant expiresAt = now.plus(TOKEN_LIFETIME);
        // Housekeeping: remove expired tokens of all users.
        jdbc.sql("DELETE FROM auth_tokens WHERE expires_at <= ?").param(now.toEpochMilli()).update();
        jdbc.sql("INSERT INTO auth_tokens (token_hash, user_id, created_at, expires_at) VALUES (?, ?, ?, ?)")
                .params(hash(token), userId, now.toEpochMilli(), expiresAt.toEpochMilli())
                .update();
        return new IssuedToken(token, expiresAt);
    }

    /** Returns the user a token belongs to, or empty if the token is unknown or expired. */
    public Optional<User> findUser(String token) {
        if (token == null || token.isBlank()) {
            return Optional.empty();
        }
        return jdbc.sql("""
                        SELECT u.id, u.username
                        FROM auth_tokens t JOIN users u ON u.id = t.user_id
                        WHERE t.token_hash = ? AND t.expires_at > ?
                        """)
                .params(hash(token), Instant.now().toEpochMilli())
                .query((rs, rowNum) -> new User(rs.getLong("id"), rs.getString("username")))
                .optional();
    }

    /** Makes a token unusable at once (log out). Unknown tokens are ignored. */
    public void revoke(String token) {
        jdbc.sql("DELETE FROM auth_tokens WHERE token_hash = ?").param(hash(token)).update();
    }

    /** What the database stores instead of the token: its SHA-256 hash as hexadecimal text. */
    public static String hash(String token) {
        try {
            MessageDigest sha256 = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(sha256.digest(token.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            // Every Java runtime must support SHA-256.
            throw new IllegalStateException(e);
        }
    }
}
