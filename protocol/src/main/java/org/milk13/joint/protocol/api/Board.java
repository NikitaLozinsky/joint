package org.milk13.joint.protocol.api;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;

public record Board(
        @JsonProperty("summary") BoardSummary summary,
        @JsonProperty("columns") List<BoardColumn> columns,
        @JsonProperty("cards") List<Card> cards) {

    public Board {
        columns = columns == null ? List.of() : List.copyOf(columns);
        cards = cards == null ? List.of() : List.copyOf(cards);
    }
}
