package org.milk13.joint.protocol.message;

import com.fasterxml.jackson.annotation.JsonProperty;

public record ChatRemovedPayload(@JsonProperty("chatId") long chatId) implements Payload {
}
