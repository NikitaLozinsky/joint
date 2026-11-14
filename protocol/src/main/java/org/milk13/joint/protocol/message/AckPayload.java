package org.milk13.joint.protocol.message;

/**
 * Server to client: confirms that the message with envelope id {@code ref} was accepted
 * (for {@code auth}: the connection is authenticated; for {@code chat.message}: the message
 * was stored and delivered to the room).
 */
public record AckPayload(String ref) implements Payload {
}
