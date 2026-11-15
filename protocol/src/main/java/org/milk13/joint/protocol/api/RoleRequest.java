package org.milk13.joint.protocol.api;

/**
 * Request body of {@code PUT /api/users/{username}/role}.
 *
 * @param role the new role, one of {@link org.milk13.joint.protocol.Roles} except the owner
 */
public record RoleRequest(String role) {
}
