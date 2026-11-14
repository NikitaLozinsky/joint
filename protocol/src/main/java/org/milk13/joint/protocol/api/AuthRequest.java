package org.milk13.joint.protocol.api;

/** Request body of {@code POST /api/auth/register} and {@code POST /api/auth/login}. */
public record AuthRequest(String username, String password) {

    /** Never print the password, for example in logs. */
    @Override
    public String toString() {
        return "AuthRequest[username=" + username + ", password=***]";
    }
}
