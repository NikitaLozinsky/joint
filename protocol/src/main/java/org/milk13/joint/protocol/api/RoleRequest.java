package org.milk13.joint.protocol.api;

import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Request body of {@code PUT /api/users/{username}/role}.
 *
 * @param role the new role, one of {@link org.milk13.joint.protocol.Roles} except the owner
 */
public record RoleRequest(@JsonProperty("role") String role) {
}
