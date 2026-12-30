package org.milk13.joint.protocol.api;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.time.Instant;

/** Response of {@code POST /api/admin/invites}: the code is shown once and stored hashed on the server (C5). */
public record InviteResponse(
        @JsonProperty("code") String code,
        @JsonProperty("role") String role,
        @JsonProperty("maxUses") int maxUses,
        @JsonProperty("expiresAt") Instant expiresAt) {

    /** Never print the invitation code in logs (T7). */
    @Override
    public String toString() {
        return "InviteResponse[code=***, role=" + role + ", maxUses=" + maxUses + ", expiresAt=" + expiresAt + "]";
    }
}
