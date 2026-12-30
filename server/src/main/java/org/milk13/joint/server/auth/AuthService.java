package org.milk13.joint.server.auth;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Optional;
import java.util.regex.Pattern;
import org.milk13.joint.protocol.ErrorCodes;
import org.milk13.joint.protocol.ProtocolConstants.RegistrationModes;
import org.milk13.joint.protocol.Roles;
import org.milk13.joint.protocol.api.AuthRequest;
import org.milk13.joint.protocol.api.AuthResponse;
import org.milk13.joint.server.admin.AuditRepository;
import org.milk13.joint.server.admin.InviteRepository;
import org.milk13.joint.server.admin.ServerSettingsService;
import org.milk13.joint.server.auth.UserRepository.StoredUser;
import org.milk13.joint.server.chat.ChatRepository;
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
    private final ServerSettingsService settings;
    private final InviteRepository invites;
    private final AuditRepository audit;
    private final PasswordEncoder passwordEncoder;
    private final TransactionTemplate transaction;
    /** Hash of a random password, compared against when the username does not exist (see login). */
    private final String unknownUserHash;

    public AuthService(UserRepository users, ChatRepository chats, TokenService tokens,
                       ServerSettingsService settings, InviteRepository invites, AuditRepository audit,
                       PasswordEncoder passwordEncoder, TransactionTemplate transaction) {
        this.users = users;
        this.chats = chats;
        this.tokens = tokens;
        this.settings = settings;
        this.invites = invites;
        this.audit = audit;
        this.passwordEncoder = passwordEncoder;
        this.transaction = transaction;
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
        String preMode = settings.registration();
        if (RegistrationModes.CLOSED.equals(preMode)) {
            throw registrationClosed("Registration is closed on this server");
        }
        boolean hasInvite = request.invite() != null && !request.invite().isBlank();
        if (RegistrationModes.INVITE.equals(preMode) && !hasInvite) {
            throw registrationClosed("An invitation code is required to register on this server");
        }
        if (users.existsByUsername(request.username())) {
            throw usernameTaken();
        }

        // Hashing takes about 0.1 s on purpose; do it before the transaction takes the write lock.
        String passwordHash = passwordEncoder.encode(request.password());
        Instant now = now();
        // One transaction: check registration mode, consume invite, check username, create user
        // and add to general chat atomically (DB3, DB4, C5, C9.2).
        Long userId = transaction.execute(status -> {
            String mode = settings.registration();
            if (RegistrationModes.CLOSED.equals(mode)) {
                throw registrationClosed("Registration is closed on this server");
            }
            if (users.existsByUsername(request.username())) {
                return null;
            }
            String inviteRole = null;
            if (hasInvite) {
                inviteRole = invites.consume(request.invite(), now).orElse(null);
                if (inviteRole == null) {
                    if (RegistrationModes.INVITE.equals(mode)) {
                        throw registrationClosed("Invalid, expired, or already used invitation code");
                    }
                    throw badRequest("Invalid, expired, or already used invitation code");
                }
            } else if (RegistrationModes.INVITE.equals(mode)) {
                throw registrationClosed("An invitation code is required to register on this server");
            }
            // Inside the transaction: of two users who register at the same moment on a new
            // server, exactly one finds it without an owner.
            String role = users.ownerExists()
                    ? (inviteRole != null ? inviteRole : settings.defaultRole())
                    : Roles.OWNER;
            long id = users.insert(request.username(), passwordHash, role, now);
            chats.addMember(chats.generalChatId(), id, now);
            if (inviteRole != null) {
                // Never log the invite code in the audit log (T7).
                audit.record(now, id, "invite.used", request.username(), "role=" + role);
            }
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
            throw new AuthException(ErrorCodes.UNAUTHORIZED, "Wrong username or password");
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
        return new AuthException(ErrorCodes.BAD_REQUEST, message);
    }

    private static AuthException usernameTaken() {
        return new AuthException(ErrorCodes.USERNAME_TAKEN, "Username is already taken");
    }

    private static AuthException registrationClosed(String message) {
        return new AuthException(ErrorCodes.REGISTRATION_CLOSED, message);
    }
}
