package org.milk13.joint.protocol.api;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;

public record BoardPatch(
        @JsonProperty("boardId") long boardId,
        @JsonProperty("chatId") long chatId,
        @JsonProperty("version") long version,
        @JsonProperty("actor") String actor,
        @JsonProperty("summary") BoardSummary summary,
        @JsonProperty("deleted") boolean deleted,
        @JsonProperty("resync") boolean resync,
        @JsonProperty("columns") List<BoardColumn> columns,
        @JsonProperty("cards") List<Card> cards,
        @JsonProperty("removedColumnIds") List<Long> removedColumnIds,
        @JsonProperty("removedCardIds") List<Long> removedCardIds) {

    public BoardPatch {
        columns = columns == null ? List.of() : List.copyOf(columns);
        cards = cards == null ? List.of() : List.copyOf(cards);
        removedColumnIds = removedColumnIds == null ? List.of() : List.copyOf(removedColumnIds);
        removedCardIds = removedCardIds == null ? List.of() : List.copyOf(removedCardIds);
    }
}
