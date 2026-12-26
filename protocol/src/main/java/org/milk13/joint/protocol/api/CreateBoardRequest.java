package org.milk13.joint.protocol.api;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;

public record CreateBoardRequest(
        @JsonProperty("chatId") Long chatId,
        @JsonProperty("title") String title,
        @JsonProperty("template") String template,
        @JsonProperty("columns") List<String> columns) {

    public CreateBoardRequest {
        columns = columns == null ? List.of() : List.copyOf(columns);
    }
}
