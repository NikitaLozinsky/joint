package org.milk13.joint.server.auth;

import jakarta.servlet.http.HttpServletRequest;
import org.milk13.joint.protocol.ProtocolConstants;
import org.milk13.joint.protocol.api.AuthRequest;
import org.milk13.joint.protocol.api.AuthResponse;
import org.milk13.joint.protocol.api.UserSummary;
import org.milk13.joint.server.chat.ChatService;
import org.milk13.joint.server.realtime.ConnectionRegistry;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** REST endpoints for accounts and sessions, see docs/protocol.md. */
@RestController
public class AuthController {

    private final ConnectionRegistry registry;
    private final LoginLimits limits = new LoginLimits(System::nanoTime);
    private final AuthService authService;
    private final ChatService chatService;
    private final UserService userService;

    public AuthController(AuthService authService, ChatService chatService, UserService userService,
                          ConnectionRegistry registry) {
        this.registry = registry;
        this.authService = authService;
        this.chatService = chatService;
        this.userService = userService;
    }

    @PostMapping(ProtocolConstants.REGISTER_PATH)
    @ResponseStatus(HttpStatus.CREATED)
    public AuthResponse register(@RequestBody AuthRequest request) {
        AuthResponse response = authService.register(request);
        chatService.userRegistered();
        return response;
    }

    @PostMapping(ProtocolConstants.LOGIN_PATH)
    public AuthResponse login(@RequestBody AuthRequest request, HttpServletRequest http) {
        limits.check(http.getRemoteAddr(), request.username());
        return authService.login(request);
    }

    /** Revokes the token of this request and closes the WebSocket connections that used it. */
    @PostMapping(ProtocolConstants.LOGOUT_PATH)
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void logout(Authentication authentication) {
        String token = (String) authentication.getCredentials();
        authService.logout(token);
        registry.disconnectSession(TokenService.hash(token));
    }

    /** Who the token belongs to and their role; a client uses it to check a saved session. */
    @GetMapping(ProtocolConstants.ME_PATH)
    public UserSummary me(@AuthenticationPrincipal User user) {
        return userService.me(user);
    }
}
