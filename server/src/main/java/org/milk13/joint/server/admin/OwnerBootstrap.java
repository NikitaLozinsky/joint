package org.milk13.joint.server.admin;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.regex.Pattern;
import org.milk13.joint.protocol.Roles;
import org.milk13.joint.server.auth.UserRepository;
import org.milk13.joint.server.chat.ChatRepository;
import org.milk13.joint.server.config.JointProperties;
import org.milk13.joint.server.config.JointProperties.OwnerProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Bootstraps the initial server owner before the embedded web server accepts any network traffic
 * (C5, D14, card 14.1).
 *
 * <p>Because this bean runs in its constructor during Spring context initialization (before
 * {@code finishRefresh()} starts the HTTP connector), any configuration error aborts startup
 * cleanly without exposing open registration, and an external registration request can never race
 * with bootstrap ownership.
 */
@Component
public class OwnerBootstrap {

    private static final Logger log = LoggerFactory.getLogger(OwnerBootstrap.class);
    private static final Pattern USERNAME_PATTERN = Pattern.compile("[A-Za-z0-9._-]{3,32}");
    private static final int MIN_PASSWORD_LENGTH = 8;
    private static final int MAX_PASSWORD_BYTES = 72;

    public OwnerBootstrap(JointProperties properties,
                          UserRepository users,
                          ChatRepository chats,
                          AuditRepository audit,
                          PasswordEncoder passwordEncoder,
                          TransactionTemplate transaction) {
        OwnerProperties owner = properties.owner();
        boolean anyConfigured = owner.username() != null || owner.password() != null || owner.passwordFile() != null;
        if (!anyConfigured) {
            if (!users.anyUserExists()) {
                log.warn("No initial owner configured (JOINT_OWNER_USERNAME / JOINT_OWNER_PASSWORD); "
                        + "the first user to register will become owner (development/test mode)");
            }
            return;
        }

        boolean hasUser = owner.username() != null && !owner.username().isBlank();
        boolean hasPass = owner.password() != null && !owner.password().isEmpty();
        boolean hasFile = owner.passwordFile() != null && !owner.passwordFile().toString().isBlank();

        if (!hasUser) {
            throw new IllegalStateException("Owner bootstrap failed: joint.owner.username (JOINT_OWNER_USERNAME) is required");
        }
        String username = owner.username().strip();
        if (!USERNAME_PATTERN.matcher(username).matches()) {
            throw new IllegalStateException("Owner bootstrap failed: joint.owner.username must be 3..32 characters "
                    + "(letters, digits, '.', '_' or '-')");
        }
        if (hasPass && hasFile) {
            throw new IllegalStateException("Owner bootstrap failed: specify either joint.owner.password or "
                    + "joint.owner.password-file, not both");
        }
        if (!hasPass && !hasFile) {
            throw new IllegalStateException("Owner bootstrap failed: specify joint.owner.password "
                    + "(JOINT_OWNER_PASSWORD) or joint.owner.password-file (JOINT_OWNER_PASSWORD_FILE)");
        }

        // Idempotent restart: if users already exist, keep existing owner and accounts untouched.
        if (users.anyUserExists()) {
            log.info("Owner bootstrap skipped: database already contains users");
            return;
        }

        String rawPassword = hasFile ? readPasswordFile(owner.passwordFile()) : owner.password();
        if (rawPassword.length() < MIN_PASSWORD_LENGTH) {
            throw new IllegalStateException("Owner bootstrap failed: password must be at least "
                    + MIN_PASSWORD_LENGTH + " characters long");
        }
        if (rawPassword.getBytes(StandardCharsets.UTF_8).length > MAX_PASSWORD_BYTES) {
            throw new IllegalStateException("Owner bootstrap failed: password must be at most "
                    + MAX_PASSWORD_BYTES + " bytes long");
        }

        // Hash outside the SQLite write transaction (DB3).
        String hash = passwordEncoder.encode(rawPassword);
        Instant now = Instant.now().truncatedTo(ChronoUnit.MILLIS);

        Boolean created = transaction.execute(status -> {
            if (users.anyUserExists()) {
                return Boolean.FALSE;
            }
            long id = users.insert(username, hash, Roles.OWNER, now);
            chats.addMember(chats.generalChatId(), id, now);
            audit.record(now, null, "owner.bootstrapped", username, "startup");
            return Boolean.TRUE;
        });
        if (Boolean.TRUE.equals(created)) {
            log.info("Bootstrapped initial server owner '{}'", username);
        }
    }

    private static String readPasswordFile(Path file) {
        try {
            if (!Files.isRegularFile(file) || !Files.isReadable(file)) {
                throw new IllegalStateException("Owner bootstrap failed: password file is missing or unreadable: " + file);
            }
            String content = Files.readString(file, StandardCharsets.UTF_8);
            // Strip only trailing line endings added by editors/secret mounts.
            int end = content.length();
            while (end > 0 && (content.charAt(end - 1) == '\n' || content.charAt(end - 1) == '\r')) {
                end--;
            }
            String password = content.substring(0, end);
            if (password.isEmpty()) {
                throw new IllegalStateException("Owner bootstrap failed: password file is empty: " + file);
            }
            return password;
        } catch (IOException e) {
            throw new IllegalStateException("Owner bootstrap failed: could not read password file: " + file, e);
        }
    }
}
