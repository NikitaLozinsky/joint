package org.milk13.joint.protocol.message;

/**
 * The type-specific part of an {@link Envelope}. Each message type has exactly one payload class,
 * see {@link MessageType}. The interface is sealed so that code handling messages can be sure it
 * covers every type.
 */
public sealed interface Payload
        permits BoardChangedPayload, AuthPayload, ChatMessagePayload, ChatRemovedPayload, ChatUpdatedPayload, UserUpdatedPayload, AckPayload, ErrorPayload {
}
