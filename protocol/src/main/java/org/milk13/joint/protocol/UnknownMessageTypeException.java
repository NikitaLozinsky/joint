package org.milk13.joint.protocol;

/**
 * Thrown when a message is well-formed but has a {@code type} this version of the protocol does
 * not know. A client that gets such a message from a newer server skips it; the server answers
 * a client that sends one with {@code bad_request}.
 */
public class UnknownMessageTypeException extends ProtocolException {

    private final String type;

    public UnknownMessageTypeException(String type) {
        super("Unknown message type: " + type);
        this.type = type;
    }

    /** The value of the {@code type} field. */
    public String type() {
        return type;
    }
}
