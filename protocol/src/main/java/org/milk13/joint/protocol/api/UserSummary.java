package org.milk13.joint.protocol.api;

import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * A user of the server, as other users see them. Users and their names belong to one server:
 * the same name on another Joint server is a different account.
 *
 * @param role the user's role on this server, one of {@link org.milk13.joint.protocol.Roles}
 */
public record UserSummary(
        @JsonProperty("username") String username,
        @JsonProperty("role") String role) {
}
