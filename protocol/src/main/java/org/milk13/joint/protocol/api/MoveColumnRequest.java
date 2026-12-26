package org.milk13.joint.protocol.api;

import com.fasterxml.jackson.annotation.JsonProperty;

public record MoveColumnRequest(
        @JsonProperty("beforeColumnId") Long beforeColumnId) {
}
