package org.milk13.joint.server.chat;

import org.milk13.joint.protocol.ErrorCodes;
import org.milk13.joint.server.JointException;

/**
 * A chat request that the rules reject. Over WebSocket it becomes an {@code error} message,
 * over REST an HTTP error response with the same code.
 */
public class ChatException extends JointException {

    public ChatException(String code, String message) {
        super(code, message);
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
