package org.milk13.joint.protocol.message;

import java.util.Optional;

/** All WebSocket message types, with their name on the wire and their payload class. */
public enum MessageType {

    AUTH("auth", AuthPayload.class),
    CHAT_MESSAGE("chat.message", ChatMessagePayload.class),
    BOARD_CHANGED("board.changed", BoardChangedPayload.class),
    CHAT_REMOVED("chat.removed", ChatRemovedPayload.class),
    CHAT_UPDATED("chat.updated", ChatUpdatedPayload.class),
    USER_UPDATED("user.updated", UserUpdatedPayload.class),
    ACK("ack", AckPayload.class),
    ERROR("error", ErrorPayload.class);

    private final String wireName;
    private final Class<? extends Payload> payloadClass;

    MessageType(String wireName, Class<? extends Payload> payloadClass) {
        this.wireName = wireName;
        this.payloadClass = payloadClass;
    }

    /** The value of the {@code type} field in JSON. */
    public String wireName() {
        return wireName;
    }

    public Class<? extends Payload> payloadClass() {
        return payloadClass;
    }

    public static Optional<MessageType> fromWireName(String wireName) {
        for (MessageType type : values()) {
            if (type.wireName.equals(wireName)) {
                return Optional.of(type);
            }
        }
        return Optional.empty();
    }

    /** Finds the message type that belongs to a payload object. */
    public static MessageType of(Payload payload) {
        for (MessageType type : values()) {
            if (type.payloadClass == payload.getClass()) {
                return type;
            }
        }
        // Cannot happen while every Payload subclass has an enum constant (Payload is sealed).
        throw new IllegalArgumentException("No message type for " + payload.getClass());
    }
}
