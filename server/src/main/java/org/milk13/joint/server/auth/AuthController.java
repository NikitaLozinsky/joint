package org.milk13.joint.server.auth;

import org.milk13.joint.protocol.ProtocolConstants;
import org.milk13.joint.protocol.api.AuthRequest;
import org.milk13.joint.protocol.api.AuthResponse;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** REST endpoints {@code /api/auth/register} and {@code /api/auth/login}, see docs/protocol.md. */
@RestController
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping(ProtocolConstants.REGISTER_PATH)
    @ResponseStatus(HttpStatus.CREATED)
    public AuthResponse register(@RequestBody AuthRequest request) {
        return authService.register(request);
    }

    @PostMapping(ProtocolConstants.LOGIN_PATH)
    public AuthResponse login(@RequestBody AuthRequest request) {
        return authService.login(request);
    }
}
