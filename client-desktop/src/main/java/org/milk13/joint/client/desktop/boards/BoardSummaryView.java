package org.milk13.joint.client.desktop.boards;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CompletionException;
import java.util.function.LongConsumer;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import org.milk13.joint.client.core.Messenger;
import org.milk13.joint.client.core.Messenger.State;
import org.milk13.joint.client.desktop.StateView;
import org.milk13.joint.client.desktop.Ui;
import org.milk13.joint.client.desktop.shell.MainView;
import org.milk13.joint.protocol.api.BoardSummary;
import org.milk13.joint.protocol.api.CardRef;
import org.milk13.joint.protocol.api.ChatSummary;

/**
 * Task summary view (card 10.5): cards assigned to the current user across accessible boards
 * (C4.4 {@code GET /api/cards?assignee=me}) and completion progress per board.
 */
final class BoardSummaryView extends BorderPane {

    private final MainView main;
    private final Ui ui;
    private final Messenger messenger;
    private final LongConsumer onOpenBoard;

    private final Button backButton;
    private final Label totalsLabel = new Label();
    private final Button refreshButton;
    private final VBox myTasksBox = new VBox(8);
    private final StateView myTasksState;
    private final VBox boardProgressBox = new VBox(8);
    private final StateView boardProgressState;

    private List<CardRef> assigned = List.of();
    private boolean loading;
    private Throwable loadFailure;
    private long loadGeneration;

    BoardSummaryView(MainView main, Runnable onBack, LongConsumer onOpenBoard) {
        this.main = main;
        this.ui = main.ui();
        this.messenger = main.messenger();
        this.onOpenBoard = onOpenBoard;

        setId("boardSummaryView");
        getStyleClass().add("backdrop");

        backButton = new Button(null, Ui.icon(Ui.ICON_BACK, 20));
        backButton.setId("summaryBack");
        backButton.getStyleClass().add("ghost");
        backButton.setTooltip(new Tooltip(ui.t("board.back")));
        backButton.setOnAction(event -> onBack.run());

        Label title = new Label(ui.t("board.summary.title"));
        title.setId("summaryTitle");
        title.getStyleClass().add("heading");
        title.setWrapText(true);

        totalsLabel.setId("summaryTotals");
        totalsLabel.getStyleClass().addAll("muted", "small");
        totalsLabel.setWrapText(true);

        VBox titles = new VBox(2, title, totalsLabel);
        HBox.setHgrow(titles, Priority.ALWAYS);

        refreshButton = new Button(ui.t("board.summary.refresh"));
        refreshButton.setId("refreshSummary");
        refreshButton.setMinWidth(Region.USE_PREF_SIZE);
        refreshButton.setOnAction(event -> reloadAssigned());

        HBox header = new HBox(10, backButton, titles, refreshButton);
        header.setAlignment(Pos.CENTER_LEFT);
        header.getStyleClass().add("conversation-header");
        setTop(header);

        // --- section 1: assigned cards ----------------------------------------------------------
        Label myTasksHeading = Ui.caption(ui.t("board.summary.myTasks"));
        myTasksBox.setId("myTasksBox");
        myTasksState = new StateView(ui, "myTasksState", "retryMyTasks");
        VBox myTasksSection = new VBox(10, myTasksHeading, myTasksBox, myTasksState);
        myTasksSection.getStyleClass().add("joint-summary-section");

        // --- section 2: progress per board ------------------------------------------------------
        Label progressHeading = Ui.caption(ui.t("board.summary.boardProgress"));
        boardProgressBox.setId("boardProgressBox");
        boardProgressState = new StateView(ui, "boardProgressState", null);
        VBox progressSection = new VBox(10, progressHeading, boardProgressBox, boardProgressState);
        progressSection.getStyleClass().add("joint-summary-section");

        VBox body = new VBox(14, myTasksSection, progressSection);
        body.setPadding(new Insets(14));

        ScrollPane scroll = new ScrollPane(body);
        scroll.setId("summaryScroll");
        scroll.getStyleClass().add("joint-boards-scroll");
        scroll.setFitToWidth(true);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        setCenter(scroll);
    }

    void setNarrow(boolean narrow) {
        backButton.setVisible(narrow);
        backButton.setManaged(narrow);
    }

    void stop() {
        myTasksState.stop();
        boardProgressState.stop();
    }

    /** Updates board progress immediately and triggers an assigned-cards reload when online. */
    void refresh(boolean fetchAssigned) {
        if (main.isEnded()) {
            return;
        }
        renderBoardProgress();
        filterAssignedToAccessibleBoards();
        renderAssigned();
        if (fetchAssigned) {
            reloadAssigned();
        }
    }

    void reloadAssigned() {
        if (main.isEnded()) {
            return;
        }
        State state = messenger.state();
        refreshButton.setDisable(state != State.ONLINE);
        if (state != State.ONLINE) {
            loading = false;
            loadFailure = null;
            renderAssigned();
            return;
        }
        long gen = ++loadGeneration;
        loading = true;
        loadFailure = null;
        renderAssigned();
        messenger.boards().assignedCards().whenComplete((cards, failure) -> Platform.runLater(() -> {
            if (main.isEnded() || gen != loadGeneration) {
                return;
            }
            loading = false;
            if (failure != null) {
                loadFailure = failure instanceof CompletionException && failure.getCause() != null
                        ? failure.getCause() : failure;
            } else {
                loadFailure = null;
                assigned = cards == null ? List.of() : List.copyOf(cards);
                filterAssignedToAccessibleBoards();
            }
            renderAssigned();
        }));
    }

    private void filterAssignedToAccessibleBoards() {
        Set<Long> accessible = new HashSet<>();
        for (BoardSummary summary : messenger.boards().list()) {
            accessible.add(summary.id());
        }
        if (assigned.isEmpty()) {
            return;
        }
        List<CardRef> kept = new ArrayList<>(assigned.size());
        for (CardRef ref : assigned) {
            if (accessible.contains(ref.card().boardId())) {
                kept.add(ref);
            }
        }
        assigned = List.copyOf(kept);
    }

    private void renderAssigned() {
        State state = messenger.state();
        refreshButton.setDisable(state != State.ONLINE);

        if (state == State.OFFLINE) {
            myTasksBox.getChildren().clear();
            setShown(myTasksBox, false);
            setShown(myTasksState, true);
            myTasksState.show(StateView.Kind.OFFLINE, ui.t("state.title.offline"),
                    ui.t("board.offline"), ui.t("state.reconnect"), messenger::reconnectNow);
            return;
        }
        if (loading && assigned.isEmpty()) {
            myTasksBox.getChildren().clear();
            setShown(myTasksBox, false);
            setShown(myTasksState, true);
            myTasksState.show(StateView.Kind.LOADING, ui.t("board.summary.loading"));
            return;
        }
        if (loadFailure != null) {
            boolean offline = loadFailure instanceof IOException;
            myTasksBox.getChildren().clear();
            setShown(myTasksBox, false);
            setShown(myTasksState, true);
            myTasksState.show(offline ? StateView.Kind.OFFLINE : StateView.Kind.ERROR,
                    ui.t(offline ? "state.title.offline" : "state.title.error"),
                    ui.messages().error(loadFailure),
                    ui.t("state.action.retry"), this::reloadAssigned);
            return;
        }
        if (assigned.isEmpty()) {
            myTasksBox.getChildren().clear();
            setShown(myTasksBox, false);
            setShown(myTasksState, true);
            myTasksState.show(StateView.Kind.EMPTY, ui.t("board.summary.noTasks"));
            return;
        }

        setShown(myTasksState, false);
        setShown(myTasksBox, true);
        List<HBox> rows = new ArrayList<>(assigned.size());
        for (CardRef ref : assigned) {
            rows.add(buildTaskRow(ref));
        }
        myTasksBox.getChildren().setAll(rows);
    }

    private HBox buildTaskRow(CardRef ref) {
        long cardId = ref.card().id();
        Label title = new Label(ref.card().title());
        title.setId("myTaskTitle-" + cardId);
        title.getStyleClass().add("joint-board-card-title");
        title.setWrapText(true);

        Label where = new Label(ref.boardTitle() + "  ·  " + ref.columnTitle());
        where.setId("myTaskWhere-" + cardId);
        where.getStyleClass().addAll("muted", "small");
        where.setWrapText(true);

        VBox texts = new VBox(2, title, where);
        texts.setMinWidth(0);
        HBox.setHgrow(texts, Priority.ALWAYS);

        Label badge = new Label(ui.t(ref.done() ? "board.summary.done" : "board.summary.open"));
        badge.setId("myTaskStatus-" + cardId);
        badge.getStyleClass().addAll("joint-pill", ref.done() ? "joint-pill-ready" : "joint-pill-warn");
        badge.setMinWidth(Region.USE_PREF_SIZE);

        HBox row = new HBox(10, texts, badge);
        row.setId("myTask-" + cardId);
        row.getStyleClass().add("joint-summary-row");
        row.setAlignment(Pos.CENTER_LEFT);
        row.setOnMouseClicked(event -> onOpenBoard.accept(ref.card().boardId()));
        return row;
    }

    private void renderBoardProgress() {
        List<BoardSummary> boards = messenger.boards().list();
        int totalCards = 0;
        int totalDone = 0;
        for (BoardSummary summary : boards) {
            totalCards += summary.cardCount();
            totalDone += summary.doneCount();
        }
        if (boards.isEmpty()) {
            totalsLabel.setText(ui.t("board.summary.totalsEmpty"));
            boardProgressBox.getChildren().clear();
            setShown(boardProgressBox, false);
            setShown(boardProgressState, true);
            boardProgressState.show(StateView.Kind.EMPTY, ui.t("board.summary.noBoards"));
            return;
        }

        totalsLabel.setText(ui.t("board.summary.totals", boards.size(), totalDone, totalCards));
        setShown(boardProgressState, false);
        setShown(boardProgressBox, true);

        List<VBox> rows = new ArrayList<>(boards.size());
        for (BoardSummary summary : boards) {
            rows.add(buildBoardRow(summary));
        }
        boardProgressBox.getChildren().setAll(rows);
    }

    private VBox buildBoardRow(BoardSummary summary) {
        ChatSummary chat = messenger.chat(summary.chatId()).orElse(null);
        Label title = new Label(summary.title());
        title.setId("summaryBoardTitle-" + summary.id());
        title.getStyleClass().add("joint-board-card-title");
        title.setWrapText(true);
        HBox.setHgrow(title, Priority.ALWAYS);

        Label count = new Label(ui.t("board.progress", summary.doneCount(), summary.cardCount()));
        count.setId("summaryBoardCount-" + summary.id());
        count.getStyleClass().addAll("muted", "small");
        count.setMinWidth(Region.USE_PREF_SIZE);

        HBox top = new HBox(10, title, count);
        top.setAlignment(Pos.CENTER_LEFT);

        ProgressBar bar = new ProgressBar(summary.cardCount() == 0 ? 0.0
                : (double) summary.doneCount() / summary.cardCount());
        bar.setId("summaryBoardBar-" + summary.id());
        bar.getStyleClass().add("joint-progress-bar");
        bar.setMaxWidth(Double.MAX_VALUE);

        VBox row = new VBox(6);
        row.setId("summaryBoard-" + summary.id());
        row.getStyleClass().add("joint-summary-row");
        if (chat != null) {
            Label chatLabel = new Label(Ui.title(chat));
            chatLabel.getStyleClass().addAll("muted", "small");
            chatLabel.setWrapText(true);
            row.getChildren().addAll(top, chatLabel, bar);
        } else {
            row.getChildren().addAll(top, bar);
        }
        row.setOnMouseClicked(event -> onOpenBoard.accept(summary.id()));
        return row;
    }

    private static void setShown(javafx.scene.Node node, boolean shown) {
        node.setVisible(shown);
        node.setManaged(shown);
    }
}
