package org.milk13.joint.protocol.api;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.time.Instant;

public record BoardSummary(
        @JsonProperty("id") long id,
        @JsonProperty("chatId") long chatId,
        @JsonProperty("title") String title,
        @JsonProperty("template") String template,
        @JsonProperty("version") long version,
        @JsonProperty("cardCount") int cardCount,
        @JsonProperty("doneCount") int doneCount,
        @JsonProperty("updatedAt") Instant updatedAt) {
}
