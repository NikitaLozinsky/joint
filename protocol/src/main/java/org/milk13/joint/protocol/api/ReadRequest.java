package org.milk13.joint.protocol.api;

import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Request body of {@code POST /api/chats/{id}/read}: the user has seen the messages of the chat
 * up to and including this message id.
 */
public record ReadRequest(@JsonProperty("messageId") long messageId) {
}
