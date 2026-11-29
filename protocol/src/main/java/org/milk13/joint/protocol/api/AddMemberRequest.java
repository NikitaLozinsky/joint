package org.milk13.joint.protocol.api;

import com.fasterxml.jackson.annotation.JsonProperty;

/** Request body of {@code POST /api/chats/{id}/members}. */
public record AddMemberRequest(@JsonProperty("username") String username) {
}
