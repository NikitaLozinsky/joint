package org.milk13.joint.client.desktop.mcp;

import static com.fasterxml.jackson.databind.node.JsonNodeFactory.instance;

import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.milk13.joint.client.core.Messenger;
import org.milk13.joint.client.jvm.ClientStore;
import org.milk13.joint.protocol.api.Board;
import org.milk13.joint.protocol.api.BoardColumn;
import org.milk13.joint.protocol.api.BoardPatch;
import org.milk13.joint.protocol.api.BoardSummary;
import org.milk13.joint.protocol.api.Card;
import org.milk13.joint.protocol.api.CardRef;
import org.milk13.joint.protocol.api.ChatSummary;
import org.milk13.joint.protocol.api.ServerInfo;
import org.milk13.joint.protocol.api.UserSummary;
import org.milk13.joint.protocol.message.ChatMessagePayload;

/** Safe JSON serializers for Joint protocol DTOs. Never exposes tokens or passwords. */
public final class JointJson {

    private JointJson() {
    }

    public static ObjectNode serverInfo(ServerInfo info) {
        ObjectNode out = instance.objectNode()
                .put("name", info.name())
                .put("protocolVersion", info.protocolVersion());
        if (info.version() != null) out.put("version", info.version());
        if (info.serverId() != null) out.put("serverId", info.serverId());
        ArrayNode features = out.putArray("features");
        info.features().forEach(features::add);
        return out;
    }

    public static ObjectNode user(UserSummary user) {
        return instance.objectNode()
                .put("username", user.username())
                .put("role", user.role());
    }

    public static ObjectNode chat(ChatSummary chat) {
        ObjectNode out = instance.objectNode()
                .put("id", chat.id())
                .put("kind", chat.kind())
                .put("unreadCount", chat.unreadCount())
                .put("memberCount", chat.memberCount());
        if (chat.title() != null) out.put("title", chat.title());
        if (chat.owner() != null) out.put("owner", chat.owner());
        ArrayNode members = out.putArray("members");
        chat.members().forEach(members::add);
        if (chat.lastMessage() != null) out.set("lastMessage", message(chat.lastMessage()));
        return out;
    }

    public static ObjectNode message(ChatMessagePayload msg) {
        ObjectNode out = instance.objectNode()
                .put("id", msg.messageId())
                .put("chatId", msg.chatId())
                .put("author", msg.author())
                .put("text", msg.text());
        if (msg.sentAt() != null) out.put("sentAt", msg.sentAt().toString());
        return out;
    }

    public static ObjectNode line(Messenger.Line line) {
        ObjectNode out = instance.objectNode()
                .put("chatId", line.chatId())
                .put("author", line.author())
                .put("text", line.text())
                .put("delivery", line.delivery().name());
        if (line.messageId() != null) out.put("messageId", line.messageId());
        if (line.localId() != null) out.put("localId", line.localId());
        if (line.sentAt() != null) out.put("sentAt", line.sentAt().toString());
        if (line.failureCode() != null) out.put("failureCode", line.failureCode());
        if (line.failureMessage() != null) out.put("failureMessage", line.failureMessage());
        return out;
    }

    public static ObjectNode boardSummary(BoardSummary b) {
        ObjectNode out = instance.objectNode()
                .put("id", b.id())
                .put("chatId", b.chatId())
                .put("title", b.title())
                .put("template", b.template())
                .put("version", b.version())
                .put("cardCount", b.cardCount())
                .put("doneCount", b.doneCount());
        if (b.updatedAt() != null) out.put("updatedAt", b.updatedAt().toString());
        return out;
    }

    public static ObjectNode column(BoardColumn c) {
        return instance.objectNode()
                .put("id", c.id())
                .put("boardId", c.boardId())
                .put("title", c.title())
                .put("position", c.position())
                .put("done", c.done());
    }

    public static ObjectNode card(Card c) {
        ObjectNode out = instance.objectNode()
                .put("id", c.id())
                .put("boardId", c.boardId())
                .put("columnId", c.columnId())
                .put("position", c.position())
                .put("title", c.title());
        if (c.description() != null) out.put("description", c.description());
        if (c.assignee() != null) out.put("assignee", c.assignee());
        if (c.createdBy() != null) out.put("createdBy", c.createdBy());
        if (c.createdAt() != null) out.put("createdAt", c.createdAt().toString());
        if (c.updatedAt() != null) out.put("updatedAt", c.updatedAt().toString());
        return out;
    }

    public static ObjectNode cardRef(CardRef ref) {
        ObjectNode out = instance.objectNode()
                .put("boardTitle", ref.boardTitle())
                .put("columnTitle", ref.columnTitle())
                .put("done", ref.done());
        out.set("card", card(ref.card()));
        return out;
    }

    public static ObjectNode board(Board board) {
        ObjectNode out = instance.objectNode();
        out.set("summary", boardSummary(board.summary()));
        Map<Long, List<Card>> byColumn = new LinkedHashMap<>();
        List<BoardColumn> cols = new ArrayList<>(board.columns());
        cols.sort(Comparator.comparingInt(BoardColumn::position));
        for (BoardColumn col : cols) byColumn.put(col.id(), new ArrayList<>());
        List<Card> cards = new ArrayList<>(board.cards());
        cards.sort(Comparator.comparingLong(Card::position).thenComparingLong(Card::id));
        for (Card c : cards) {
            byColumn.computeIfAbsent(c.columnId(), ignored -> new ArrayList<>()).add(c);
        }
        ArrayNode colsArr = out.putArray("columns");
        for (BoardColumn col : cols) {
            ObjectNode colNode = column(col);
            ArrayNode colCards = colNode.putArray("cards");
            for (Card c : byColumn.getOrDefault(col.id(), List.of())) {
                colCards.add(card(c));
            }
            colsArr.add(colNode);
        }
        return out;
    }

    public static ObjectNode boardPatch(BoardPatch patch) {
        ObjectNode out = instance.objectNode()
                .put("boardId", patch.boardId())
                .put("chatId", patch.chatId())
                .put("version", patch.version())
                .put("deleted", patch.deleted())
                .put("resync", patch.resync());
        if (patch.actor() != null) out.put("actor", patch.actor());
        if (patch.summary() != null) out.set("summary", boardSummary(patch.summary()));
        ArrayNode cols = out.putArray("columns");
        patch.columns().forEach(c -> cols.add(column(c)));
        ArrayNode cards = out.putArray("cards");
        patch.cards().forEach(c -> cards.add(card(c)));
        ArrayNode rmCols = out.putArray("removedColumnIds");
        patch.removedColumnIds().forEach(rmCols::add);
        ArrayNode rmCards = out.putArray("removedCardIds");
        patch.removedCardIds().forEach(rmCards::add);
        return out;
    }

    public static ObjectNode profile(ClientStore.Profile p) {
        ObjectNode out = instance.objectNode()
                .put("username", p.username())
                .put("serverName", p.server().name())
                .put("host", p.server().host())
                .put("port", p.server().port())
                .put("scheme", p.server().scheme())
                .put("authority", p.address().authority())
                .put("tlsPinned", p.server().certSha256() != null)
                .put("usable", p.usable());
        if (p.account().lastUsedAt() != null) out.put("lastUsedAt", p.account().lastUsedAt().toString());
        return out;
    }
}
