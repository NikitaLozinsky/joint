package org.milk13.joint.server.auth;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Optional;
import java.util.regex.Pattern;
import org.milk13.joint.protocol.ErrorCodes;
import org.milk13.joint.protocol.api.AuthRequest;
import org.milk13.joint.protocol.api.AuthResponse;
import org.milk13.joint.server.auth.UserRepository.StoredUser;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

/** Registration and login. Passwords are hashed with BCrypt; a successful call issues a token. */
@Service
public class AuthService {

    private static final Pattern USERNAME_PATTERN = Pattern.compile("[A-Za-z0-9._-]{3,32}");
    private static final int MIN_PASSWORD_LENGTH = 8;
    /** BCrypt only uses the first 72 bytes of a password; Spring Security rejects longer ones. */
    private static final int MAX_PASSWORD_BYTES = 72;

    private final UserRepository users;
    private final TokenService tokens;
    private final PasswordEncoder passwordEncoder;
    /** Hash of a random password, compared against when the username does not exist (see login). */
    private final String unknownUserHash;

    public AuthService(UserRepository users, TokenService tokens, PasswordEncoder passwordEncoder) {
        this.users = users;
        this.tokens = tokens;
        this.passwordEncoder = passwordEncoder;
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

        String passwordHash = passwordEncoder.encode(request.password());
        long userId;
        try {
            userId = users.insert(request.username(), passwordHash, now());
        } catch (DataIntegrityViolationException e) {
            // Another request registered the same name between the check above and the insert.
            throw usernameTaken();
        }
        return issueToken(userId, request.username());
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
