package org.milk13.joint.server.auth;

import org.springframework.http.HttpStatus;

/** A registration or login request that is rejected; turned into an HTTP error response. */
public class AuthException extends RuntimeException {

    private final HttpStatus status;
    private final String code;

    public AuthException(HttpStatus status, String code, String message) {
        super(message);
        this.status = status;
        this.code = code;
    }

    public HttpStatus status() {
        return status;
    }

    /** One of the constants in {@link org.milk13.joint.protocol.ErrorCodes}. */
    public String code() {
        return code;
    }
}
