package org.milk13.joint.server.auth;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Optional;
import java.util.regex.Pattern;
import org.milk13.joint.protocol.ErrorCodes;
import org.milk13.joint.protocol.Roles;
import org.milk13.joint.protocol.api.AuthRequest;
import org.milk13.joint.protocol.api.AuthResponse;
import org.milk13.joint.server.auth.UserRepository.StoredUser;
import org.milk13.joint.server.chat.ChatRepository;
import org.milk13.joint.server.config.JointProperties;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Registration and login. Passwords are hashed with BCrypt; a successful call issues a token.
 * The first user to register becomes the owner of the server, the following ones get the
 * configured default role.
 */
@Service
public class AuthService {

    private static final Pattern USERNAME_PATTERN = Pattern.compile("[A-Za-z0-9._-]{3,32}");
    private static final int MIN_PASSWORD_LENGTH = 8;
    /** BCrypt only uses the first 72 bytes of a password; Spring Security rejects longer ones. */
    private static final int MAX_PASSWORD_BYTES = 72;

    private final UserRepository users;
    private final ChatRepository chats;
    private final TokenService tokens;
    private final PasswordEncoder passwordEncoder;
    private final TransactionTemplate transaction;
    /** {@link Roles#MEMBER} or {@link Roles#GUEST}: what a new user is, once the server has its owner. */
    private final String defaultRole;
    /** Hash of a random password, compared against when the username does not exist (see login). */
    private final String unknownUserHash;

    public AuthService(UserRepository users, ChatRepository chats, TokenService tokens,
                       PasswordEncoder passwordEncoder, TransactionTemplate transaction,
                       JointProperties properties) {
        this.users = users;
        this.chats = chats;
        this.tokens = tokens;
        this.passwordEncoder = passwordEncoder;
        this.transaction = transaction;
        this.defaultRole = properties.defaultRole();
        if (!Roles.MEMBER.equals(defaultRole) && !Roles.GUEST.equals(defaultRole)) {
            throw new IllegalStateException("Setting joint.default-role must be '" + Roles.MEMBER + "' or '"
                    + Roles.GUEST + "', but is '" + defaultRole + "'");
        }
        this.unknownUserHash = passwordEncoder.encode("not-a-real-password");
    }

    public AuthResponse register(AuthRequest request) {
        requireFields(request);
        if (!USERNAME_PATTERN.matcher(request.username()).matches()) {
            throw badRequest("Username must be 3 to 32 characters: letters, digits, '.', '_' or '-'");
        }
        if (request.password().length() < MIN_PASSWORD_LENGTH) {
            throw badRequest("Password must be at least " + MIN_PASSWORD_LENGTH + " characters long");
        }
        if (passwordBytes(request.password()) > MAX_PASSWORD_BYTES) {
            throw badRequest("Password must be at most " + MAX_PASSWORD_BYTES + " bytes long");
        }
        if (users.existsByUsername(request.username())) {
            throw usernameTaken();
        }

        // Hashing takes about 0.1 s on purpose; do it before the transaction takes the write lock.
        String passwordHash = passwordEncoder.encode(request.password());
        Instant now = now();
        // One transaction: the new user exists and is a member of the general chat, or neither.
        // The name is checked again inside it, because another request may have registered the
        // same name since the check above (transactions do not overlap, see DatabaseConfig).
        Long userId = transaction.execute(status -> {
            if (users.existsByUsername(request.username())) {
                return null;
            }
            // Inside the transaction: of two users who register at the same moment on a new
            // server, exactly one finds it without an owner.
            String role = users.ownerExists() ? defaultRole : Roles.OWNER;
            long id = users.insert(request.username(), passwordHash, role, now);
            chats.addMember(chats.generalChatId(), id, now);
            return id;
        });
        if (userId == null) {
            throw usernameTaken();
        }
        return issueToken(userId, request.username());
    }

    /** Ends the session of a token: it can no longer be used. */
    public void logout(String token) {
        tokens.revoke(token);
    }

    public AuthResponse login(AuthRequest request) {
        requireFields(request);
        Optional<StoredUser> user = users.findByUsername(request.username());

        // Always run BCrypt, even for unknown users, so that the response time does not reveal
        // which usernames exist.
        String hash = user.map(StoredUser::passwordHash).orElse(unknownUserHash);
        boolean passwordMatches = passwordBytes(request.password()) <= MAX_PASSWORD_BYTES
                && passwordEncoder.matches(request.password(), hash);

        if (user.isEmpty() || !passwordMatches) {
            throw new AuthException(HttpStatus.UNAUTHORIZED, ErrorCodes.UNAUTHORIZED, "Wrong username or password");
        }
        return issueToken(user.get().id(), user.get().username());
    }

    private AuthResponse issueToken(long userId, String username) {
        TokenService.IssuedToken token = tokens.issue(userId);
        return new AuthResponse(token.token(), username, token.expiresAt());
    }

    private static void requireFields(AuthRequest request) {
        if (request == null || request.username() == null || request.password() == null) {
            throw badRequest("Fields 'username' and 'password' are required");
        }
    }

    private static int passwordBytes(String password) {
        return password.getBytes(StandardCharsets.UTF_8).length;
    }

    private static Instant now() {
        return Instant.now().truncatedTo(ChronoUnit.MILLIS);
    }

    private static AuthException badRequest(String message) {
        return new AuthException(HttpStatus.BAD_REQUEST, ErrorCodes.BAD_REQUEST, message);
    }

    private static AuthException usernameTaken() {
        return new AuthException(HttpStatus.CONFLICT, ErrorCodes.USERNAME_TAKEN, "Username is already taken");
    }
}
