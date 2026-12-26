package org.milk13.joint.protocol.api;

import com.fasterxml.jackson.annotation.JsonProperty;

public record CreateCardRequest(
        @JsonProperty("columnId") Long columnId,
        @JsonProperty("title") String title,
        @JsonProperty("description") String description,
        @JsonProperty("assignee") String assignee) {
}
