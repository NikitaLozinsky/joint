package org.milk13.joint.protocol.api;

import com.fasterxml.jackson.annotation.JsonProperty;

public record BoardColumn(
        @JsonProperty("id") long id,
        @JsonProperty("boardId") long boardId,
        @JsonProperty("title") String title,
        @JsonProperty("position") int position,
        @JsonProperty("done") boolean done) {
}
