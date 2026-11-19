package org.milk13.joint.protocol.message;

import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Server to client: confirms that the message with envelope id {@code ref} was accepted
 * (for {@code auth}: the connection is authenticated; for {@code chat.message}: the message
 * was stored and handed to the connections of the chat's members).
 */
public record AckPayload(@JsonProperty("ref") String ref) implements Payload {
}
