package org.milk13.joint.client.core;

/**
 * The server rejected a request, for example a wrong password, a taken username or an
 * invalid token.
 */
public class ApiException extends Exception {

    private final String code;

    public ApiException(String code, String message) {
        super(message);
        this.code = code;
    }

    /** One of the constants in {@link org.milk13.joint.protocol.ErrorCodes} (or {@code http_<status>}). */
    public String code() {
        return code;
    }
}
