package org.milk13.joint.protocol.message;

/**
 * Server to client: the message with envelope id {@code ref} was rejected.
 * {@code ref} is {@code null} when the server could not read the id (for example malformed JSON).
 *
 * @param code one of the constants in {@link org.milk13.joint.protocol.ErrorCodes}
 * @param message human-readable description
 */
public record ErrorPayload(String ref, String code, String message) implements Payload {
}
