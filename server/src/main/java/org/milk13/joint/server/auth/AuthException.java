package org.milk13.joint.server.auth;

import org.milk13.joint.server.JointException;

/** An account or session request rejected by the server. */
public class AuthException extends JointException {

    public AuthException(String code, String message) {
        super(code, message);
    }
}
