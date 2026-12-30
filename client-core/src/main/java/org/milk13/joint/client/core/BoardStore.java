package org.milk13.joint.client.core;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import org.milk13.joint.protocol.ErrorCodes;
import org.milk13.joint.protocol.ProtocolConstants.Features;
import org.milk13.joint.protocol.api.*;

/** One session. All writes, including REST replies and socket events, run on the Messenger worker. */
public final class BoardStore {
    private final Messenger session;
    private final JointApi api;
    private final Messenger.Listener listener;
    private final Map<Long, Board> open = new ConcurrentHashMap<>();
    private final Set<Long> deleted = new HashSet<>();
    private final Set<Long> deniedChats = new HashSet<>();
    private volatile List<BoardSummary> summaries = List.of();

    BoardStore(Messenger session, JointApi api, Messenger.Listener listener) {
        this.session = session;
        this.api = api;
        this.listener = listener;
    }

    public List<BoardSummary> list() {
        if (session.ended()) return List.of();
        if (!session.removalPending()) return summaries;
        var visible = new ArrayList<>(summaries);
        visible.removeIf(summary -> session.removing(summary.chatId()));
        return List.copyOf(visible);
    }

    public Optional<Board> board(long id) {
        return Optional.ofNullable(open.get(id)).filter(board -> visible(board.summary().chatId()));
    }

    public CompletableFuture<Board> openBoard(long id) {
        return session.async(() -> {
            requireOnline();
            return load(id);
        });
    }

    public void closeBoard(long id) {
        session.submit(() -> open.remove(id));
    }

    public CompletableFuture<List<CardRef>> assignedCards() {
        return session.async(() -> {
            requireOnline();
            List<CardRef> cards = api.assignedCards();
            requireOnline();
            if (session.removalPending()) throw new ApiException(ErrorCodes.FORBIDDEN, "Membership changed");
            return List.copyOf(cards);
        });
    }

    public CompletableFuture<BoardPatch> createBoard(CreateBoardRequest request) {
        return change(() -> api.createBoard(request));
    }

    public CompletableFuture<BoardPatch> updateBoard(long id, UpdateBoardRequest request) {
        return change(() -> api.updateBoard(id, request));
    }

    public CompletableFuture<BoardPatch> deleteBoard(long id) {
        return change(() -> api.deleteBoard(id));
    }

    public CompletableFuture<BoardPatch> createColumn(long id, CreateColumnRequest request) {
        return change(() -> api.createColumn(id, request));
    }

    public CompletableFuture<BoardPatch> updateColumn(long id, UpdateColumnRequest request) {
        return change(() -> api.updateColumn(id, request));
    }

    public CompletableFuture<BoardPatch> moveColumn(long id, MoveColumnRequest request) {
        return change(() -> api.moveColumn(id, request));
    }

    public CompletableFuture<BoardPatch> deleteColumn(long id) {
        return change(() -> api.deleteColumn(id));
    }

    public CompletableFuture<BoardPatch> createCard(long id, CreateCardRequest request) {
        return change(() -> api.createCard(id, request));
    }

    public CompletableFuture<BoardPatch> updateCard(long id, UpdateCardRequest request) {
        return change(() -> api.updateCard(id, request));
    }

    public CompletableFuture<BoardPatch> moveCard(long id, MoveCardRequest request) {
        return change(() -> api.moveCard(id, request));
    }

    public CompletableFuture<BoardPatch> deleteCard(long id) {
        return change(() -> api.deleteCard(id));
    }

    private void requireOnline() throws IOException {
        if (session.ended() || session.state() != Messenger.State.ONLINE || !session.supports(Features.BOARDS)) {
            throw new IOException("No active board session");
        }
    }

    private CompletableFuture<BoardPatch> change(Messenger.Request<BoardPatch> command) {
        return session.async(() -> {
            requireOnline();
            BoardPatch patch;
            try {
                patch = command.run();
            } catch (ApiException e) {
                // A 403 can mean either a role change or loss of the entire chat.
                if (lost(e)) session.request(() -> {
                    refresh(false);
                    return null;
                });
                throw e;
            }
            requireOnline();
            if (!visible(patch.chatId())) throw new ApiException(ErrorCodes.FORBIDDEN, "No longer a member");
            receive(patch);
            requireOnline();
            return patch;
        });
    }

    private boolean visible(long chat) {
        return !session.ended() && session.supports(Features.BOARDS) && session.chat(chat).isPresent();
    }

    void removeChat(long chat) {
        deniedChats.remove(chat);
        for (BoardSummary summary : summaries) {
            if (summary.chatId() == chat) remove(summary.id());
        }
    }

    void clear() {
        deleted.clear();
        deniedChats.clear();
        for (long id : new ArrayList<>(open.keySet())) {
            open.remove(id);
            listener.onBoardChanged(id);
        }
        publish(List.of());
    }

    void refresh(boolean reconnect) throws ApiException, IOException, InterruptedException {
        if (!session.supports(Features.BOARDS) || session.ended()) {
            clear();
            return;
        }
        if (reconnect) deleted.clear();
        for (BoardSummary old : summaries) {
            if (!visible(old.chatId())) remove(old.id());
        }
        List<BoardSummary> current = new ArrayList<>(api.boards(null));
        current.removeIf(summary -> !visible(summary.chatId()) || deleted.contains(summary.id()));
        if (session.ended()) return;
        Set<Long> accessible = new HashSet<>();
        for (BoardSummary summary : current) {
            accessible.add(summary.id());
            deniedChats.remove(summary.chatId());
        }
        for (long id : new ArrayList<>(open.keySet())) {
            if (!accessible.contains(id)) remove(id);
        }
        publish(current);
        for (BoardSummary summary : current) {
            Board previous = open.get(summary.id());
            if (previous != null && (reconnect || previous.summary().version() < summary.version())) {
                try {
                    load(summary.id());
                } catch (ApiException e) {
                    if (!lost(e)) throw e;
                }
            }
        }
    }

    private static boolean lost(ApiException e) {
        return ErrorCodes.NOT_FOUND.equals(e.code()) || ErrorCodes.FORBIDDEN.equals(e.code());
    }

    private Board load(long id) throws ApiException, IOException, InterruptedException {
        Board board;
        try {
            board = api.board(id);
        } catch (ApiException e) {
            if (ErrorCodes.NOT_FOUND.equals(e.code())) {
                deleted.add(id);
                remove(id);
            } else if (ErrorCodes.FORBIDDEN.equals(e.code())) {
                BoardSummary known = find(summaries, id);
                if (known != null) {
                    deniedChats.add(known.chatId());
                    for (BoardSummary summary : summaries) {
                        if (summary.chatId() == known.chatId()) remove(summary.id());
                    }
                }
            }
            throw e;
        }
        if (board.summary().id() != id || !visible(board.summary().chatId()) || deleted.contains(id)) {
            throw new ApiException(ErrorCodes.FORBIDDEN, "Board is no longer accessible");
        }
        BoardSummary known = find(summaries, id);
        if (known != null && board.summary().version() < known.version()) {
            throw new IOException("Outdated board snapshot");
        }
        deniedChats.remove(board.summary().chatId());
        put(board.summary(), board);
        return board;
    }

    void receive(BoardPatch patch) {
        if (patch == null || !visible(patch.chatId()) || deniedChats.contains(patch.chatId())
                || deleted.contains(patch.boardId())) return;
        long id = patch.boardId();
        BoardSummary known = find(summaries, id);
        Board previous = open.get(id);
        if (known != null && patch.version() < known.version()) return;
        if (previous != null && patch.version() <= previous.summary().version()) return;
        if (previous == null && known != null && patch.version() == known.version()) return;
        if (patch.deleted()) {
            deleted.add(id);
            remove(id);
            return;
        }
        if (patch.summary() == null || patch.summary().id() != id || patch.summary().chatId() != patch.chatId()
                || patch.summary().version() != patch.version()) return;
        if (previous != null && (patch.resync() || patch.version() != previous.summary().version() + 1)) {
            // The list can advance even if the snapshot request fails. Never apply a partial gap.
            put(patch.summary(), null);
            session.request(() -> load(id));
        } else {
            put(patch.summary(), previous == null ? null : merge(previous, patch));
        }
    }

    private static Board merge(Board previous, BoardPatch patch) {
        Map<Long, BoardColumn> columns = new HashMap<>();
        for (BoardColumn column : previous.columns()) columns.put(column.id(), column);
        for (BoardColumn column : patch.columns()) columns.put(column.id(), column);
        for (long id : patch.removedColumnIds()) columns.remove(id);
        Map<Long, Card> cards = new HashMap<>();
        for (Card card : previous.cards()) cards.put(card.id(), card);
        for (Card card : patch.cards()) cards.put(card.id(), card);
        for (long id : patch.removedCardIds()) cards.remove(id);
        cards.values().removeIf(card -> !columns.containsKey(card.columnId()));
        List<BoardColumn> ordered = new ArrayList<>(columns.values());
        ordered.sort(Comparator.comparingInt(BoardColumn::position));
        List<Card> sorted = new ArrayList<>(cards.values());
        sorted.sort(Comparator.comparingLong(Card::position).thenComparingLong(Card::id));
        return new Board(patch.summary(), ordered, sorted);
    }

    private static BoardSummary find(List<BoardSummary> list, long id) {
        for (BoardSummary summary : list) {
            if (summary.id() == id) return summary;
        }
        return null;
    }

    private void put(BoardSummary summary, Board board) {
        long id = summary.id();
        List<BoardSummary> next = new ArrayList<>(summaries);
        next.removeIf(old -> old.id() == id);
        next.add(summary);
        next.sort(Comparator.comparing(BoardSummary::updatedAt).thenComparingLong(BoardSummary::id).reversed());
        Board previous = board == null ? null : open.put(id, board);
        publish(next);
        if (board != null && !board.equals(previous)) listener.onBoardChanged(id);
    }

    private void remove(long id) {
        List<BoardSummary> next = new ArrayList<>(summaries);
        next.removeIf(summary -> summary.id() == id);
        boolean changed = open.remove(id) != null;
        publish(next);
        if (changed) listener.onBoardChanged(id);
    }

    private void publish(List<BoardSummary> next) {
        if (!summaries.equals(next)) {
            summaries = List.copyOf(next);
            listener.onBoardsChanged();
        }
    }
}
