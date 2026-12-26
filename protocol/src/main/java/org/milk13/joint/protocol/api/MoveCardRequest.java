package org.milk13.joint.protocol.api;

import com.fasterxml.jackson.annotation.JsonProperty;

public record MoveCardRequest(
        @JsonProperty("columnId") Long columnId,
        @JsonProperty("beforeCardId") Long beforeCardId) {
}
