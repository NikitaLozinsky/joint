package org.milk13.joint.server.board;

import static org.milk13.joint.protocol.ErrorCodes.*;
import static org.milk13.joint.protocol.ProtocolConstants.*;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import org.milk13.joint.protocol.BoardTemplates;
import org.milk13.joint.protocol.ChatKinds;
import org.milk13.joint.protocol.Roles;
import org.milk13.joint.protocol.api.*;
import org.milk13.joint.protocol.message.BoardChangedPayload;
import org.milk13.joint.protocol.message.Envelope;
import org.milk13.joint.server.JointException;
import org.milk13.joint.server.auth.User;
import org.milk13.joint.server.auth.UserRepository;
import org.milk13.joint.server.chat.ChatRepository;
import org.milk13.joint.server.realtime.ConnectionRegistry;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

@Service
class BoardService {
    private final BoardRepository boards;
    private final ChatRepository chats;
    private final UserRepository users;
    private final TransactionTemplate transaction;
    private final ConnectionRegistry registry;

    BoardService(BoardRepository boards, ChatRepository chats, UserRepository users,
                 TransactionTemplate transaction, ConnectionRegistry registry) {
        this.boards = boards;
        this.chats = chats;
        this.users = users;
        this.transaction = transaction;
        this.registry = registry;
    }

    List<BoardSummary> list(User user, Long chatId) {
        if (chatId != null) requireChat(user, chatId);
        return boards.list(user.id(), chatId);
    }

    // Keep the summary and both lists at the same version without a SQLite write transaction.
    synchronized Board get(User user, long id) {
        BoardSummary summary = boards.summary(id);
        requireChat(user, summary.chatId());
        return new Board(summary, boards.columns(id), boards.cards(id));
    }

    List<CardRef> assigned(User user, String assignee) {
        if (!"me".equals(assignee)) throw bad("Expected assignee=me");
        return boards.assigned(user.id());
    }

    private ChatRepository.Chat requireChat(User user, long id) {
        var chat = chats.findChat(id).orElseThrow(() -> new JointException(NOT_FOUND, "No such chat"));
        if (!chats.isMember(id, user.id())) throw new JointException(FORBIDDEN, "Not a chat member");
        if (ChatKinds.DIRECT.equals(chat.kind())) throw bad("Direct chats cannot have boards");
        return chat;
    }

    private enum Target { CHAT, BOARD, COLUMN, NEW_CARD, CARD }

    private static final class Change {
        final BoardSummary before;
        final long now = System.currentTimeMillis();
        long id;
        String title;
        boolean deleted;
        boolean resync;
        List<BoardColumn> columns = List.of();
        List<Card> cards = List.of();
        List<Long> removedColumns = List.of();
        List<Long> removedCards = List.of();

        Change(BoardSummary before) {
            this.before = before;
            if (before != null) {
                id = before.id();
                title = before.title();
            }
        }
    }

    private synchronized BoardPatch change(User user, Target target, long id, Consumer<Change> write) {
        return registry.ordered(() -> {
            BoardPatch patch = transaction.execute(status -> {
                BoardSummary before = switch (target) {
                    case CHAT -> null;
                    case BOARD, NEW_CARD -> boards.summary(id);
                    case COLUMN -> boards.summary(boards.boardOfColumn(id));
                    case CARD -> boards.summary(boards.boardOfCard(id));
                };
                long chatId = before == null ? id : before.chatId();
                var chat = requireChat(user, chatId);
                String role = users.roleOf(user.id());
                boolean owner = chat.ownerId() != null && chat.ownerId() == user.id();
                boolean allowed = target == Target.CARD || target == Target.NEW_CARD
                        ? Roles.canEditCards(role) : Roles.canManageBoard(role, owner);
                if (!allowed) throw new JointException(FORBIDDEN, "Insufficient board permissions");

                Change c = new Change(before);
                write.accept(c);
                if (c.deleted) {
                    boards.deleteBoard(c.id);
                } else if (before != null) {
                    boards.advance(c.id, c.title, c.now);
                }
                BoardSummary after = c.deleted ? null : boards.summary(c.id);
                return new BoardPatch(c.id, chatId, c.deleted ? before.version() + 1 : after.version(),
                        user.username(), after, c.deleted, c.resync, c.columns, c.cards,
                        c.removedColumns, c.removedCards);
            });
            registry.sendToUsers(chats.findMemberIds(patch.chatId()), Envelope.of(new BoardChangedPayload(patch)));
            return patch;
        });
    }

    BoardPatch createBoard(User user, CreateBoardRequest request) {
        if (request.chatId() == null) throw bad("Missing chatId");
        return change(user, Target.CHAT, request.chatId(), c -> {
            String key = request.template();
            if (key == null || !BoardTemplates.ALL.containsKey(key)) throw bad("Unknown template");
            var template = BoardTemplates.ALL.get(key);
            var names = request.columns();
            if (names.size() > MAX_COLUMNS) throw limit();
            if (!names.isEmpty() && !template.isEmpty() && names.size() != template.size()) {
                throw bad("Expected one name per template column");
            }
            if (boards.list(user.id(), request.chatId()).size() >= MAX_BOARDS) throw limit();
            c.id = boards.create(request.chatId(), title(request.title(), MAX_BOARD_TITLE_LENGTH), key, user.id(), c.now);
            for (int i = 0; i < Math.max(names.size(), template.size()); i++) {
                String name = names.isEmpty() ? template.get(i).title() : names.get(i);
                boards.addColumn(c.id, title(name, MAX_BOARD_TITLE_LENGTH), i,
                        !template.isEmpty() && template.get(i).done());
            }
            c.columns = boards.columns(c.id);
        });
    }

    BoardPatch updateBoard(User user, long id, UpdateBoardRequest request) {
        return change(user, Target.BOARD, id, c -> {
            if (request.title() != null) c.title = title(request.title(), MAX_BOARD_TITLE_LENGTH);
        });
    }

    BoardPatch deleteBoard(User user, long id) {
        return change(user, Target.BOARD, id, c -> c.deleted = true);
    }

    BoardPatch createColumn(User user, long id, CreateColumnRequest request) {
        return change(user, Target.BOARD, id, c -> {
            int count = boards.columns(id).size();
            if (count >= MAX_COLUMNS) throw limit();
            boards.addColumn(id, title(request.title(), MAX_BOARD_TITLE_LENGTH), count, Boolean.TRUE.equals(request.done()));
            c.columns = List.of(boards.columns(id).getLast());
        });
    }

    BoardPatch updateColumn(User user, long id, UpdateColumnRequest request) {
        return change(user, Target.COLUMN, id, c -> {
            boards.editColumn(id, request.title() == null ? null : title(request.title(), MAX_BOARD_TITLE_LENGTH),
                    request.done());
            c.columns = boards.columns(c.id).stream().filter(k -> k.id() == id).toList();
        });
    }

    BoardPatch moveColumn(User user, long id, MoveColumnRequest request) {
        return change(user, Target.COLUMN, id, c -> {
            var ids = columnIds(c.id);
            if (!Long.valueOf(id).equals(request.beforeColumnId())) {
                ids.remove(id);
                int index = ids.indexOf(request.beforeColumnId());
                ids.add(index < 0 ? ids.size() : index, id);
                boards.orderColumns(ids);
            }
            c.columns = boards.columns(c.id);
        });
    }

    BoardPatch deleteColumn(User user, long id) {
        return change(user, Target.COLUMN, id, c -> {
            if (!boards.slots(id).isEmpty()) throw new JointException(CONFLICT, "Column is not empty");
            boards.deleteColumn(id);
            boards.orderColumns(columnIds(c.id));
            c.columns = boards.columns(c.id);
            c.removedColumns = List.of(id);
        });
    }

    private List<Long> columnIds(long board) {
        return new ArrayList<>(boards.columns(board).stream().map(BoardColumn::id).toList());
    }

    BoardPatch createCard(User user, long id, CreateCardRequest request) {
        return change(user, Target.NEW_CARD, id, c -> {
            long column = column(id, request.columnId());
            if (c.before.cardCount() >= MAX_CARDS) throw limit();
            long card = boards.addCard(id, column, title(request.title(), MAX_CARD_TITLE_LENGTH),
                    request.description() == null ? "" : description(request.description()),
                    assignee(c.before, request.assignee()), user.id(), c.now);
            c.cards = List.of(boards.card(card));
        });
    }

    BoardPatch updateCard(User user, long id, UpdateCardRequest request) {
        return change(user, Target.CARD, id, c -> {
            boards.editCard(id, request.title() == null ? null : title(request.title(), MAX_CARD_TITLE_LENGTH),
                    description(request.description()), request.assignee() != null,
                    assignee(c.before, request.assignee()), c.now);
            c.cards = List.of(boards.card(id));
        });
    }

    BoardPatch deleteCard(User user, long id) {
        return change(user, Target.CARD, id, c -> {
            boards.deleteCard(id);
            c.removedCards = List.of(id);
        });
    }

    BoardPatch moveCard(User user, long id, MoveCardRequest request) {
        return change(user, Target.CARD, id, c -> {
            long column = column(c.id, request.columnId());
            var slots = new ArrayList<>(boards.slots(column));
            boolean sameColumn = slots.removeIf(slot -> slot.id() == id);
            if (sameColumn && Long.valueOf(id).equals(request.beforeCardId())) {
                c.cards = List.of(boards.card(id));
                return;
            }
            int index = 0;
            while (index < slots.size() && !Long.valueOf(slots.get(index).id()).equals(request.beforeCardId())) index++;
            long left = index == 0 ? 0 : slots.get(index - 1).position();
            long right = index == slots.size() ? left + 2048 : slots.get(index).position();
            if (right - left > 1) {
                boards.move(id, column, (left + right) / 2, c.now);
                c.cards = List.of(boards.card(id));
                return;
            }
            slots.add(index, new BoardRepository.Slot(id, 0));
            c.resync = slots.size() > MAX_PATCH_CARDS;
            for (int i = 0; i < slots.size(); i++) {
                long card = slots.get(i).id();
                boards.move(card, column, (i + 1L) * 1024, c.now);
            }
            if (!c.resync) c.cards = boards.cards(c.id).stream().filter(card -> card.columnId() == column).toList();
        });
    }

    private long column(long board, Long id) {
        if (id == null || !columnIds(board).contains(id)) throw bad("Expected a column of this board");
        return id;
    }

    private Long assignee(BoardSummary board, String name) {
        if (name == null || name.isEmpty()) return null;
        User user = users.findUser(name).orElseThrow(() -> bad("Unknown assignee"));
        if (!chats.isMember(board.chatId(), user.id())) throw bad("Assignee is not a member");
        return user.id();
    }

    private static String title(String value, int max) {
        if (value == null || value.isBlank() || value.length() > max) throw bad("Invalid title");
        return value.strip();
    }

    private static String description(String value) {
        if (value != null && value.length() > MAX_CARD_DESCRIPTION_LENGTH) throw bad("Description too long");
        return value;
    }

    private static JointException limit() {
        return new JointException(LIMIT_REACHED, "Board, column or card limit reached");
    }

    private static JointException bad(String message) {
        return new JointException(BAD_REQUEST, message);
    }
}
