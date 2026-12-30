package org.milk13.joint.protocol.api;

import com.fasterxml.jackson.annotation.JsonProperty;

/** Request body of {@code POST /api/auth/register} and {@code POST /api/auth/login}. */
public record AuthRequest(
        @JsonProperty("username") String username,
        @JsonProperty("password") String password,
        @JsonProperty("invite") String invite) {

    public AuthRequest(String username, String password) {
        this(username, password, null);
    }

    /** Never print the password or invite code, for example in logs. */
    @Override
    public String toString() {
        return "AuthRequest[username=" + username + ", password=***, invite=" + (invite == null ? "none" : "***") + "]";
    }
}
