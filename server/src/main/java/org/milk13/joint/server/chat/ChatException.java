package org.milk13.joint.server.chat;

/** A chat message that is rejected; sent back to the client as an {@code error} message. */
public class ChatException extends Exception {

    private final String code;

    public ChatException(String code, String message) {
        super(message);
        this.code = code;
    }

    /** One of the constants in {@link org.milk13.joint.protocol.ErrorCodes}. */
    public String code() {
        return code;
    }
}
