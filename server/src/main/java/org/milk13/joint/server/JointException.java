package org.milk13.joint.server;

/** A service request rejected with a stable protocol error code. */
public class JointException extends RuntimeException {

    private final String code;

    public JointException(String code, String message) {
        super(message);
        this.code = code;
    }

    public String code() {
        return code;
    }
}
