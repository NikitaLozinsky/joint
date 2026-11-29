package org.milk13.joint.protocol.api;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.time.Instant;

/**
 * Successful response of the register and login endpoints.
 *
 * @param token     session token; sent in the {@code auth} message of each WebSocket connection
 * @param username  the user's name as stored on the server
 * @param expiresAt when the token stops being valid
 */
public record AuthResponse(
        @JsonProperty("token") String token,
        @JsonProperty("username") String username,
        @JsonProperty("expiresAt") Instant expiresAt) {

    /** Never print the token itself, for example in logs. */
    @Override
    public String toString() {
        return "AuthResponse[token=***, username=" + username + ", expiresAt=" + expiresAt + "]";
    }
}
