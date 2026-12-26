package org.milk13.joint.protocol.api;

import com.fasterxml.jackson.annotation.JsonProperty;

public record CardRef(
        @JsonProperty("card") Card card,
        @JsonProperty("boardTitle") String boardTitle,
        @JsonProperty("columnTitle") String columnTitle,
        @JsonProperty("done") boolean done) {
}
