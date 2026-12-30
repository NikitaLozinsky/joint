package org.milk13.joint.protocol.api;

import com.fasterxml.jackson.annotation.JsonProperty;

/** Request body of {@code POST /api/admin/invites} (C5). */
public record CreateInviteRequest(
        @JsonProperty("role") String role,
        @JsonProperty("maxUses") Integer maxUses,
        @JsonProperty("hours") Integer hours) {
}
