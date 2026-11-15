package org.milk13.joint.server.chat;

import org.milk13.joint.protocol.ErrorCodes;

/**
 * A chat request that the rules reject. Over WebSocket it becomes an {@code error} message,
 * over REST an HTTP error response with the same code.
 */
public class ChatException extends RuntimeException {

    private final String code;

    public ChatException(String code, String message) {
        super(message);
        this.code = code;
    }

    /** One of the constants in {@link ErrorCodes}. */
    public String code() {
        return code;
    }

    static ChatException badRequest(String message) {
        return new ChatException(ErrorCodes.BAD_REQUEST, message);
    }

    static ChatException forbidden(String message) {
        return new ChatException(ErrorCodes.FORBIDDEN, message);
    }

    static ChatException notFound(String message) {
        return new ChatException(ErrorCodes.NOT_FOUND, message);
    }
}
