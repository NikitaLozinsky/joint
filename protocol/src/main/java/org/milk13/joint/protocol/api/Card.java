package org.milk13.joint.protocol.api;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.time.Instant;

public record Card(
        @JsonProperty("id") long id,
        @JsonProperty("boardId") long boardId,
        @JsonProperty("columnId") long columnId,
        @JsonProperty("position") long position,
        @JsonProperty("title") String title,
        @JsonProperty("description") String description,
        @JsonProperty("assignee") String assignee,
        @JsonProperty("createdBy") String createdBy,
        @JsonProperty("createdAt") Instant createdAt,
        @JsonProperty("updatedAt") Instant updatedAt) {
}
