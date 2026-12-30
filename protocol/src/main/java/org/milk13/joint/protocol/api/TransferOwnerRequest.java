package org.milk13.joint.protocol.api;

import com.fasterxml.jackson.annotation.JsonProperty;

/** Request body of {@code PUT /api/server/owner} (C5). */
public record TransferOwnerRequest(
        @JsonProperty("username") String username,
        @JsonProperty("password") String password) {

    /** Never print the password in logs (T7). */
    @Override
    public String toString() {
        return "TransferOwnerRequest[username=" + username + ", password=***]";
    }
}
