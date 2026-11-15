package org.milk13.joint.protocol.api;

/** Request body of {@code POST /api/chats/{id}/members}. */
public record AddMemberRequest(String username) {
}
