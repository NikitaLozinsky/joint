package org.milk13.joint.protocol.api;

import com.fasterxml.jackson.annotation.JsonProperty;

public record UpdateCardRequest(
        @JsonProperty("title") String title,
        @JsonProperty("description") String description,
        @JsonProperty("assignee") String assignee) {
}
