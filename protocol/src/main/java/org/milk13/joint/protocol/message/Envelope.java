package org.milk13.joint.protocol.message;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * One WebSocket message. Every message on the wire has the same four top-level fields:
 *
 * <pre>
 * { "type": "chat.message", "id": "...", "timestamp": "2026-01-01T12:00:00Z", "payload": { ... } }
 * </pre>
 *
 * @param type      what kind of message this is; determines the payload class
 * @param id        unique id chosen by the sender (a UUID); replies refer to it in {@code ref}
 * @param timestamp when the sender created the message (UTC)
 * @param payload   the type-specific content
 */
public record Envelope(
        @JsonProperty("type") MessageType type,
        @JsonProperty("id") String id,
        @JsonProperty("timestamp") Instant timestamp,
        @JsonProperty("payload") Payload payload) {

    public Envelope {
        Objects.requireNonNull(type, "type");
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(timestamp, "timestamp");
        Objects.requireNonNull(payload, "payload");
        if (!type.payloadClass().isInstance(payload)) {
            throw new IllegalArgumentException(
                    "Payload " + payload.getClass().getSimpleName() + " does not match type " + type);
        }
    }

    /** Creates an envelope with a new random id and the current time. */
    public static Envelope of(Payload payload) {
        return new Envelope(MessageType.of(payload), UUID.randomUUID().toString(), Instant.now(), payload);
    }
}
