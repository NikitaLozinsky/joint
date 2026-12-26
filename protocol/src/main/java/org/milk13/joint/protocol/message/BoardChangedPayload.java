package org.milk13.joint.protocol.message;

import com.fasterxml.jackson.annotation.JsonProperty;
import org.milk13.joint.protocol.api.BoardPatch;

public record BoardChangedPayload(
        @JsonProperty("patch") BoardPatch patch) implements Payload {
}
