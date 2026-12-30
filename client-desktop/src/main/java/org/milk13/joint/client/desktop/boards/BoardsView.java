package org.milk13.joint.client.desktop.boards;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ChoiceBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.MenuButton;
import javafx.scene.control.MenuItem;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.SeparatorMenuItem;
import javafx.scene.control.Tooltip;
import javafx.scene.input.ClipboardContent;
import javafx.scene.input.Dragboard;
import javafx.scene.input.MouseButton;
import javafx.scene.input.TransferMode;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.util.StringConverter;
import org.milk13.joint.client.core.Messenger;
import org.milk13.joint.client.core.Messenger.State;
import org.milk13.joint.client.desktop.StateView;
import org.milk13.joint.client.desktop.Ui;
import org.milk13.joint.client.desktop.shell.MainView;
import org.milk13.joint.protocol.ChatKinds;
import org.milk13.joint.protocol.Roles;
import org.milk13.joint.protocol.api.Board;
import org.milk13.joint.protocol.api.BoardColumn;
import org.milk13.joint.protocol.api.BoardPatch;
import org.milk13.joint.protocol.api.BoardSummary;
import org.milk13.joint.protocol.api.Card;
import org.milk13.joint.protocol.api.ChatSummary;
import org.milk13.joint.protocol.api.MoveCardRequest;
import org.milk13.joint.protocol.api.MoveColumnRequest;

/**
 * Task boards section (card 10.3): board list by chat on the left, horizontal columns and cards
 * on the right, with drag-and-drop plus menu/keyboard movement and role-aware controls.
 * Renders directly from the immutable {@link Board} snapshot in {@link Messenger#boards()}.
 */
public final class BoardsView extends HBox {

    private static final double SIDEBAR_WIDTH = 300;
    private static final String DRAG_PREFIX = "joint-card:";

    private final MainView main;
    private final Ui ui;
    private final Messenger messenger;

    private Long selectedBoardId;
    private Long filterChatId;
    private boolean showingSummary;
    private boolean showingList = true;
    private boolean narrow;
    private boolean refilling;
    private Throwable openFailure;

    private final VBox sidebar;
    private final Button newBoard;
    private final Button summaryButton;
    private final ChoiceBox<ChatSummary> chatFilter = new ChoiceBox<>();
    private final ListView<BoardSummary> boardList = new ListView<>();
    private final StateView boardListPlaceholder;

    private final StackPane detailRoot = new StackPane();
    private final StateView detailState;
    private final BoardSummaryView summaryView;
    private final BorderPane boardPane = new BorderPane();
    private final Button backButton;
    private final Label boardTitle = new Label();
    private final Label boardMeta = new Label();
    private final Label readOnlyBadge = new Label();
    private final FlowPane boardActions = new FlowPane(6, 6);
    private final Button addColumnButton;
    private final Button renameBoardButton;
    private final Button deleteBoardButton;
    private final HBox columnsBox = new HBox(12);
    private final ScrollPane columnsScroll = new ScrollPane(columnsBox);

    public BoardsView(MainView main, Long initialBoardId) {
        this(main, initialBoardId, false);
    }

    public BoardsView(MainView main, Long initialBoardId, boolean initialSummary) {
        this.main = main;
        this.ui = main.ui();
        this.messenger = main.messenger();
        this.showingSummary = initialSummary && initialBoardId == null;
        this.selectedBoardId = initialBoardId;
        this.showingList = initialBoardId == null && !this.showingSummary;

        setId("boardsView");
        HBox.setHgrow(this, Priority.ALWAYS);

        // --- left sidebar: board list and chat filter -------------------------------------------
        Label title = new Label(ui.t("board.title"));
        title.getStyleClass().add("heading");
        HBox.setHgrow(title, Priority.ALWAYS);
        title.setMaxWidth(Double.MAX_VALUE);

        newBoard = new Button(ui.t("board.new"), Ui.icon(Ui.ICON_PLUS, 15));
        newBoard.setId("newBoard");
        newBoard.getStyleClass().add("primary");
        newBoard.setMinWidth(Region.USE_PREF_SIZE);
        newBoard.setOnAction(event -> openCreateBoard());

        HBox sideHeader = new HBox(8, title, newBoard);
        sideHeader.getStyleClass().add("sidebar-header");
        sideHeader.setAlignment(Pos.CENTER_LEFT);

        chatFilter.setId("boardChatFilter");
        chatFilter.setMaxWidth(Double.MAX_VALUE);
        chatFilter.setConverter(new StringConverter<>() {
            @Override public String toString(ChatSummary chat) {
                return chat == null ? ui.t("board.allChats") : Ui.title(chat);
            }
            @Override public ChatSummary fromString(String s) { return null; }
        });
        chatFilter.valueProperty().addListener((obs, before, now) -> {
            if (!refilling) {
                filterChatId = now == null ? null : now.id();
                showBoardList();
            }
        });
        VBox.setMargin(chatFilter, new Insets(8, 12, 6, 12));

        summaryButton = new Button(ui.t("board.summary.button"), Ui.icon(Ui.ICON_BOARDS, 15));
        summaryButton.setId("boardSummaryButton");
        summaryButton.getStyleClass().add("joint-summary-btn");
        summaryButton.setMaxWidth(Double.MAX_VALUE);
        summaryButton.setOnAction(event -> openSummary());
        VBox.setMargin(summaryButton, new Insets(0, 12, 8, 12));

        boardList.setId("boardList");
        boardList.getStyleClass().add("rows");
        boardListPlaceholder = new StateView(ui, "boardListPlaceholder", "retryBoardList");
        boardList.setPlaceholder(boardListPlaceholder);
        boardList.setCellFactory(list -> new BoardCell());
        boardList.getSelectionModel().selectedItemProperty().addListener((obs, before, board) -> {
            if (!refilling && board != null) {
                openBoard(board.id());
            }
        });
        boardList.setOnMouseClicked(event -> {
            BoardSummary board = boardList.getSelectionModel().getSelectedItem();
            if (board != null) {
                openBoard(board.id());
            }
        });
        VBox.setVgrow(boardList, Priority.ALWAYS);

        sidebar = new VBox(sideHeader, chatFilter, summaryButton, boardList);
        sidebar.getStyleClass().add("sidebar");

        // --- right pane: open board with columns and cards --------------------------------------
        backButton = new Button(null, Ui.icon(Ui.ICON_BACK, 20));
        backButton.setId("boardsBack");
        backButton.getStyleClass().add("ghost");
        backButton.setTooltip(new Tooltip(ui.t("board.back")));
        backButton.setOnAction(event -> {
            showingList = true;
            arrange();
        });

        boardTitle.setId("boardTitle");
        boardTitle.getStyleClass().add("heading");
        boardTitle.setWrapText(true);
        boardMeta.setId("boardProgress");
        boardMeta.getStyleClass().addAll("muted", "small");
        boardMeta.setWrapText(true);
        VBox titles = new VBox(2, boardTitle, boardMeta);
        HBox.setHgrow(titles, Priority.ALWAYS);

        readOnlyBadge.setId("boardReadOnly");
        readOnlyBadge.setText(ui.t("board.guestReadOnly"));
        readOnlyBadge.getStyleClass().add("chip");
        readOnlyBadge.setMinWidth(Region.USE_PREF_SIZE);

        addColumnButton = new Button(ui.t("board.addColumn"), Ui.icon(Ui.ICON_PLUS, 15));
        addColumnButton.setId("addColumn");
        addColumnButton.setMinWidth(Region.USE_PREF_SIZE);
        addColumnButton.setOnAction(event -> {
            if (selectedBoardId != null) {
                main.showSheet(ColumnSheet.create(main, selectedBoardId), this);
            }
        });
        renameBoardButton = new Button(ui.t("board.rename"));
        renameBoardButton.setId("renameBoard");
        renameBoardButton.setMinWidth(Region.USE_PREF_SIZE);
        renameBoardButton.setOnAction(event -> currentSummary().ifPresent(summary ->
                main.showSheet(BoardSheet.rename(main, summary), this)));
        deleteBoardButton = new Button(ui.t("board.delete"));
        deleteBoardButton.setId("deleteBoard");
        deleteBoardButton.getStyleClass().add("danger");
        deleteBoardButton.setMinWidth(Region.USE_PREF_SIZE);
        deleteBoardButton.setOnAction(event -> deleteSelectedBoard());

        boardActions.getChildren().setAll(addColumnButton, renameBoardButton, deleteBoardButton);
        boardActions.setAlignment(Pos.CENTER_LEFT);

        HBox topRow = new HBox(10, backButton, titles, readOnlyBadge);
        topRow.setAlignment(Pos.CENTER_LEFT);
        VBox header = new VBox(8, topRow, boardActions);
        header.getStyleClass().add("conversation-header");

        columnsBox.setId("boardColumns");
        columnsBox.setPadding(new Insets(14));
        columnsBox.setAlignment(Pos.TOP_LEFT);
        columnsScroll.setId("boardColumnsScroll");
        columnsScroll.getStyleClass().add("joint-boards-scroll");
        columnsScroll.setFitToHeight(true);
        columnsScroll.setVbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        columnsScroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);

        boardPane.setTop(header);
        boardPane.setCenter(columnsScroll);
        boardPane.getStyleClass().add("backdrop");

        summaryView = new BoardSummaryView(main, () -> {
            showingList = true;
            arrange();
        }, this::openBoard);

        detailState = new StateView(ui, "boardDetailState", "retryBoardOpen");
        detailRoot.getStyleClass().add("backdrop");
        detailRoot.getChildren().setAll(boardPane, summaryView, detailState);
        HBox.setHgrow(detailRoot, Priority.ALWAYS);

        getChildren().setAll(sidebar, detailRoot);
        refresh();
        if (selectedBoardId != null) {
            openBoard(selectedBoardId);
        } else if (showingSummary) {
            openSummary();
        }
    }

    public Long selectedBoardId() {
        return selectedBoardId;
    }

    public boolean showingSummary() {
        return showingSummary;
    }

    public void setNarrow(boolean isNarrow) {
        this.narrow = isNarrow;
        summaryView.setNarrow(isNarrow);
        arrange();
        renderBoard();
    }

    public void stop() {
        boardListPlaceholder.stop();
        detailState.stop();
        summaryView.stop();
    }

    public void refresh() {
        if (main.isEnded()) {
            return;
        }
        refreshChatFilter();
        showBoardList();
        renderBoard();
        if (showingSummary) {
            summaryView.refresh(true);
        }
        arrange();
    }

    public void onBoardChanged(long boardId) {
        if (main.isEnded()) {
            return;
        }
        showBoardList();
        if (showingSummary) {
            summaryView.refresh(true);
        }
        if (selectedBoardId != null && selectedBoardId == boardId) {
            renderBoard();
            arrange();
        }
    }

    public void openSummary() {
        showingSummary = true;
        selectedBoardId = null;
        showingList = false;
        openFailure = null;
        refilling = true;
        boardList.getSelectionModel().clearSelection();
        refilling = false;
        updateSummaryButtonStyle();
        renderBoard();
        summaryView.refresh(true);
        arrange();
    }

    public void openBoard(long boardId) {
        boolean changed = selectedBoardId == null || selectedBoardId != boardId;
        showingSummary = false;
        selectedBoardId = boardId;
        showingList = false;
        openFailure = null;
        updateSummaryButtonStyle();
        if (changed) {
            selectInList(boardId);
        }
        renderBoard();
        arrange();
        if (messenger.boards().board(boardId).isEmpty() && messenger.state() == State.ONLINE) {
            messenger.boards().openBoard(boardId).whenComplete((board, failure) -> Platform.runLater(() -> {
                if (main.isEnded() || selectedBoardId == null || selectedBoardId != boardId) {
                    return;
                }
                if (failure != null) {
                    openFailure = failure instanceof CompletionException && failure.getCause() != null
                            ? failure.getCause() : failure;
                } else {
                    openFailure = null;
                }
                renderBoard();
            }));
        }
    }

    // --- internal rendering --------------------------------------------------------------------

    private void arrange() {
        boolean detailOpen = selectedBoardId != null || showingSummary;
        boolean listVisible = !narrow || showingList || !detailOpen;
        boolean rightVisible = !narrow || !listVisible;
        setShown(sidebar, listVisible);
        setShown(detailRoot, rightVisible);
        setShown(backButton, narrow);
        summaryView.setNarrow(narrow);
        sidebar.setMinWidth(narrow ? 0 : SIDEBAR_WIDTH);
        sidebar.setPrefWidth(narrow ? Double.MAX_VALUE : SIDEBAR_WIDTH);
        sidebar.setMaxWidth(narrow ? Double.MAX_VALUE : SIDEBAR_WIDTH);
        HBox.setHgrow(sidebar, narrow ? Priority.ALWAYS : Priority.NEVER);
        updateSummaryButtonStyle();
    }

    private void updateSummaryButtonStyle() {
        summaryButton.getStyleClass().remove("joint-nav-active");
        if (showingSummary) {
            summaryButton.getStyleClass().add("joint-nav-active");
        }
    }

    private void refreshChatFilter() {
        List<ChatSummary> eligible = boardEligibleChats();
        refilling = true;
        List<ChatSummary> choices = new ArrayList<>();
        choices.add(null); // "All chats"
        choices.addAll(eligible);
        chatFilter.getItems().setAll(choices);
        ChatSummary kept = filterChatId == null ? null : eligible.stream()
                .filter(c -> c.id() == filterChatId).findFirst().orElse(null);
        filterChatId = kept == null ? null : kept.id();
        chatFilter.setValue(kept);
        refilling = false;

        boolean canCreate = !manageableChats().isEmpty();
        setShown(newBoard, canCreate);
        newBoard.setDisable(messenger.state() != State.ONLINE);
    }

    private void showBoardList() {
        List<BoardSummary> all = messenger.boards().list();
        // The list can lose access while the first board snapshot is still loading.
        if (selectedBoardId != null && all.stream().noneMatch(b -> b.id() == selectedBoardId)) {
            main.closeSheetFor(this);
            selectedBoardId = null;
            showingList = true;
            openFailure = null;
        }
        List<BoardSummary> shown = new ArrayList<>();
        for (BoardSummary summary : all) {
            if (filterChatId == null || summary.chatId() == filterChatId) {
                shown.add(summary);
            }
        }
        refilling = true;
        boardList.getItems().setAll(shown);
        boardList.getSelectionModel().clearSelection();
        if (selectedBoardId != null) {
            for (BoardSummary summary : shown) {
                if (summary.id() == selectedBoardId) {
                    boardList.getSelectionModel().select(summary);
                    break;
                }
            }
        }
        refilling = false;

        State state = messenger.state();
        if (state == State.OFFLINE) {
            boardListPlaceholder.show(StateView.Kind.OFFLINE, ui.t("state.title.offline"),
                    ui.t("board.offline"), ui.t("state.reconnect"), messenger::reconnectNow);
        } else if (state == State.CONNECTING && all.isEmpty()) {
            boardListPlaceholder.show(StateView.Kind.LOADING, ui.t("board.loading"));
        } else {
            boolean canCreate = !manageableChats().isEmpty();
            boardListPlaceholder.show(StateView.Kind.EMPTY, ui.t(canCreate ? "board.none" : "board.noneGuest"));
        }
    }

    private void selectInList(long boardId) {
        refilling = true;
        for (BoardSummary summary : boardList.getItems()) {
            if (summary.id() == boardId) {
                boardList.getSelectionModel().select(summary);
                break;
            }
        }
        refilling = false;
    }

    private void renderBoard() {
        if (showingSummary) {
            setShown(boardPane, false);
            setShown(detailState, false);
            setShown(summaryView, true);
            return;
        }
        setShown(summaryView, false);
        if (selectedBoardId == null) {
            setShown(boardPane, false);
            setShown(detailState, true);
            detailState.show(StateView.Kind.EMPTY, ui.t("board.select"));
            return;
        }
        Optional<Board> loaded = messenger.boards().board(selectedBoardId);
        if (loaded.isEmpty()) {
            setShown(boardPane, false);
            setShown(detailState, true);
            if (messenger.state() == State.OFFLINE) {
                detailState.show(StateView.Kind.OFFLINE, ui.t("state.title.offline"),
                        ui.t("board.offline"), ui.t("state.reconnect"), messenger::reconnectNow);
            } else if (openFailure != null) {
                boolean offline = openFailure instanceof IOException;
                long id = selectedBoardId;
                detailState.show(offline ? StateView.Kind.OFFLINE : StateView.Kind.ERROR,
                        ui.t(offline ? "state.title.offline" : "state.title.error"),
                        ui.messages().error(openFailure),
                        ui.t("state.action.retry"), () -> openBoard(id));
            } else {
                detailState.show(StateView.Kind.LOADING, ui.t("board.loading"));
            }
            return;
        }

        Board board = loaded.get();
        BoardSummary summary = board.summary();
        ChatSummary chat = messenger.chat(summary.chatId()).orElse(null);
        boolean online = messenger.state() == State.ONLINE;
        boolean canEditCards = Roles.canEditCards(messenger.role());
        boolean canManage = canManageChat(chat);

        setShown(detailState, false);
        setShown(boardPane, true);

        boardTitle.setText(summary.title());
        String chatLabel = chat == null ? "" : Ui.title(chat) + "  ·  ";
        boardMeta.setText(chatLabel + ui.t("board.progress", summary.doneCount(), summary.cardCount()));
        setShown(readOnlyBadge, !canEditCards);
        setShown(boardActions, canManage);
        addColumnButton.setDisable(!online);
        renameBoardButton.setDisable(!online);
        deleteBoardButton.setDisable(!online);

        List<BoardColumn> columns = new ArrayList<>(board.columns());
        columns.sort(Comparator.comparingInt(BoardColumn::position));
        Map<Long, List<Card>> cardsByColumn = new LinkedHashMap<>();
        for (BoardColumn col : columns) {
            cardsByColumn.put(col.id(), new ArrayList<>());
        }
        List<Card> sortedCards = new ArrayList<>(board.cards());
        sortedCards.sort(Comparator.comparingLong(Card::position).thenComparingLong(Card::id));
        for (Card card : sortedCards) {
            cardsByColumn.computeIfAbsent(card.columnId(), ignored -> new ArrayList<>()).add(card);
        }

        List<Node> rendered = new ArrayList<>(columns.size());
        for (int i = 0; i < columns.size(); i++) {
            rendered.add(buildColumnNode(board, columns, i,
                    cardsByColumn.getOrDefault(columns.get(i).id(), List.of()),
                    chat, canManage, canEditCards, online));
        }
        columnsBox.getChildren().setAll(rendered);
    }

    private VBox buildColumnNode(Board board, List<BoardColumn> allColumns, int colIndex,
                                 List<Card> cards, ChatSummary chat,
                                 boolean canManage, boolean canEditCards, boolean online) {
        BoardColumn col = allColumns.get(colIndex);
        double width = narrow ? 256 : 276;

        VBox columnBox = new VBox(8);
        columnBox.setId("boardColumn-" + col.id());
        columnBox.getStyleClass().add("joint-board-column");
        columnBox.setMinWidth(width);
        columnBox.setPrefWidth(width);
        columnBox.setMaxWidth(width);

        Label title = new Label(col.title());
        title.setId("columnTitle-" + col.id());
        title.getStyleClass().add("heading");
        title.setWrapText(true);
        HBox.setHgrow(title, Priority.ALWAYS);
        title.setMaxWidth(Double.MAX_VALUE);

        Label count = new Label(Integer.toString(cards.size()));
        count.setId("columnCount-" + col.id());
        count.getStyleClass().addAll("joint-pill", col.done() ? "joint-pill-ready" : "chip");
        count.setMinWidth(Region.USE_PREF_SIZE);

        HBox colHeader = new HBox(6, title, count);
        colHeader.setAlignment(Pos.CENTER_LEFT);
        if (col.done()) {
            Label doneTag = new Label(ui.t("board.column.doneTag"));
            doneTag.getStyleClass().addAll("muted", "small");
            doneTag.setMinWidth(Region.USE_PREF_SIZE);
            colHeader.getChildren().add(1, doneTag);
        }
        if (canManage) {
            MenuButton menu = buildColumnMenu(allColumns, colIndex, online);
            colHeader.getChildren().add(menu);
        }

        VBox cardsBox = new VBox(8);
        cardsBox.setId("columnCards-" + col.id());
        cardsBox.setPadding(new Insets(2, 2, 2, 2));
        if (cards.isEmpty()) {
            Label empty = new Label(ui.t("board.column.empty"));
            empty.getStyleClass().addAll("muted", "small");
            empty.setPadding(new Insets(8, 4, 8, 4));
            cardsBox.getChildren().add(empty);
        } else {
            for (int i = 0; i < cards.size(); i++) {
                cardsBox.getChildren().add(buildCardNode(board, allColumns, col, cards, i, chat, canEditCards, online));
            }
        }

        ScrollPane cardsScroll = new ScrollPane(cardsBox);
        cardsScroll.getStyleClass().add("joint-boards-scroll");
        cardsScroll.setFitToWidth(true);
        cardsScroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        cardsScroll.setVbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        VBox.setVgrow(cardsScroll, Priority.ALWAYS);

        if (canEditCards && online) {
            attachColumnDropTarget(columnBox, col.id());
        }

        columnBox.getChildren().addAll(colHeader, cardsScroll);
        if (canEditCards) {
            Button addCard = new Button(ui.t("board.card.add"), Ui.icon(Ui.ICON_PLUS, 14));
            addCard.setId("addCard-" + col.id());
            addCard.setMaxWidth(Double.MAX_VALUE);
            addCard.setDisable(!online);
            addCard.setOnAction(event -> main.showSheet(CardSheet.create(main, board.summary().id(), col.id(), chat), this));
            columnBox.getChildren().add(addCard);
        }
        return columnBox;
    }

    private MenuButton buildColumnMenu(List<BoardColumn> columns, int index, boolean online) {
        BoardColumn col = columns.get(index);
        MenuButton menu = new MenuButton("...");
        menu.setId("columnMenu-" + col.id());
        menu.getStyleClass().add("joint-card-menu");
        menu.setDisable(!online);

        MenuItem edit = new MenuItem(ui.t("board.column.edit"));
        edit.setId("columnEdit-" + col.id());
        edit.setOnAction(event -> main.showSheet(ColumnSheet.edit(main, col), this));

        MenuItem moveLeft = new MenuItem(ui.t("board.column.moveLeft"));
        moveLeft.setId("columnMoveLeft-" + col.id());
        moveLeft.setDisable(index == 0);
        moveLeft.setOnAction(event -> {
            if (index > 0) {
                runMutation(messenger.boards().moveColumn(col.id(),
                        new MoveColumnRequest(columns.get(index - 1).id())));
            }
        });

        MenuItem moveRight = new MenuItem(ui.t("board.column.moveRight"));
        moveRight.setId("columnMoveRight-" + col.id());
        moveRight.setDisable(index >= columns.size() - 1);
        moveRight.setOnAction(event -> {
            if (index < columns.size() - 1) {
                Long beforeId = index + 2 < columns.size() ? columns.get(index + 2).id() : null;
                runMutation(messenger.boards().moveColumn(col.id(), new MoveColumnRequest(beforeId)));
            }
        });

        MenuItem delete = new MenuItem(ui.t("board.column.delete"));
        delete.setId("columnDelete-" + col.id());
        delete.setOnAction(event -> runMutation(messenger.boards().deleteColumn(col.id())));

        menu.getItems().addAll(edit, new SeparatorMenuItem(), moveLeft, moveRight, new SeparatorMenuItem(), delete);
        return menu;
    }

    private VBox buildCardNode(Board board, List<BoardColumn> allColumns, BoardColumn column,
                               List<Card> columnCards, int cardIndex, ChatSummary chat,
                               boolean canEditCards, boolean online) {
        Card card = columnCards.get(cardIndex);
        VBox box = new VBox(5);
        box.setId("boardCard-" + card.id());
        box.getStyleClass().add("joint-board-card");

        Label title = new Label(card.title());
        title.setId("cardTitle-" + card.id());
        title.getStyleClass().add("joint-board-card-title");
        title.setWrapText(true);
        HBox.setHgrow(title, Priority.ALWAYS);
        title.setMaxWidth(Double.MAX_VALUE);

        HBox top = new HBox(6, title);
        top.setAlignment(Pos.TOP_LEFT);
        if (canEditCards) {
            top.getChildren().add(buildCardMenu(allColumns, column, columnCards, cardIndex, chat, online));
        }
        box.getChildren().add(top);

        if (card.description() != null && !card.description().isBlank()) {
            String snippet = card.description().strip().replace('\n', ' ');
            if (snippet.length() > 120) {
                snippet = snippet.substring(0, 117) + "...";
            }
            Label desc = new Label(snippet);
            desc.getStyleClass().addAll("muted", "small");
            desc.setWrapText(true);
            box.getChildren().add(desc);
        }

        if (card.assignee() != null && !card.assignee().isBlank()) {
            Label assignee = new Label(card.assignee());
            assignee.setId("cardAssignee-" + card.id());
            assignee.getStyleClass().addAll("muted", "small");
            HBox footer = new HBox(6, Ui.avatar(card.assignee(), false, 20), assignee);
            footer.setAlignment(Pos.CENTER_LEFT);
            box.getChildren().add(footer);
        }

        box.setOnMouseClicked(event -> {
            if (event.getButton() == MouseButton.PRIMARY && !event.isConsumed()) {
                main.showSheet(CardSheet.open(main, card, chat, canEditCards && online), this);
            }
        });

        if (canEditCards && online) {
            attachCardDrag(box, card, column.id());
        }
        return box;
    }

    private MenuButton buildCardMenu(List<BoardColumn> allColumns, BoardColumn column,
                                     List<Card> columnCards, int cardIndex, ChatSummary chat, boolean online) {
        Card card = columnCards.get(cardIndex);
        MenuButton menu = new MenuButton("...");
        menu.setId("cardMenu-" + card.id());
        menu.getStyleClass().add("joint-card-menu");
        menu.setDisable(!online);
        // Prevent the card's own click handler from also opening CardSheet when clicking the menu.
        menu.setOnMouseClicked(javafx.event.Event::consume);

        MenuItem edit = new MenuItem(ui.t("board.card.edit"));
        edit.setId("cardEdit-" + card.id());
        edit.setOnAction(event -> main.showSheet(CardSheet.open(main, card, chat, true), this));
        menu.getItems().add(edit);

        List<MenuItem> moveTargets = new ArrayList<>();
        for (BoardColumn target : allColumns) {
            if (target.id() == column.id()) {
                continue;
            }
            MenuItem moveTo = new MenuItem(ui.t("board.card.moveTo", target.title()));
            moveTo.setId("cardMoveCol-" + card.id() + "-" + target.id());
            moveTo.setOnAction(event -> runMutation(messenger.boards().moveCard(card.id(),
                    new MoveCardRequest(target.id(), null))));
            moveTargets.add(moveTo);
        }
        if (!moveTargets.isEmpty()) {
            menu.getItems().add(new SeparatorMenuItem());
            menu.getItems().addAll(moveTargets);
        }

        menu.getItems().add(new SeparatorMenuItem());
        MenuItem moveUp = new MenuItem(ui.t("board.card.moveUp"));
        moveUp.setId("cardMoveUp-" + card.id());
        moveUp.setDisable(cardIndex == 0);
        moveUp.setOnAction(event -> {
            if (cardIndex > 0) {
                runMutation(messenger.boards().moveCard(card.id(),
                        new MoveCardRequest(column.id(), columnCards.get(cardIndex - 1).id())));
            }
        });
        MenuItem moveDown = new MenuItem(ui.t("board.card.moveDown"));
        moveDown.setId("cardMoveDown-" + card.id());
        moveDown.setDisable(cardIndex >= columnCards.size() - 1);
        moveDown.setOnAction(event -> {
            if (cardIndex < columnCards.size() - 1) {
                Long beforeId = cardIndex + 2 < columnCards.size() ? columnCards.get(cardIndex + 2).id() : null;
                runMutation(messenger.boards().moveCard(card.id(), new MoveCardRequest(column.id(), beforeId)));
            }
        });
        MenuItem delete = new MenuItem(ui.t("board.card.delete"));
        delete.setId("cardDelete-" + card.id());
        delete.setOnAction(event -> runMutation(messenger.boards().deleteCard(card.id())));

        menu.getItems().addAll(moveUp, moveDown, new SeparatorMenuItem(), delete);
        return menu;
    }

    // --- drag and drop -------------------------------------------------------------------------

    private void attachCardDrag(VBox cardBox, Card card, long columnId) {
        cardBox.setOnDragDetected(event -> {
            Dragboard board = cardBox.startDragAndDrop(TransferMode.MOVE);
            ClipboardContent content = new ClipboardContent();
            content.putString(DRAG_PREFIX + card.id());
            board.setContent(content);
            event.consume();
        });
        cardBox.setOnDragOver(event -> {
            Long dragged = parseDraggedCard(event.getDragboard());
            if (dragged != null && dragged != card.id()) {
                event.acceptTransferModes(TransferMode.MOVE);
            }
            event.consume();
        });
        cardBox.setOnDragEntered(event -> {
            Long dragged = parseDraggedCard(event.getDragboard());
            if (dragged != null && dragged != card.id() && !cardBox.getStyleClass().contains("joint-drop-target")) {
                cardBox.getStyleClass().add("joint-drop-target");
            }
        });
        cardBox.setOnDragExited(event -> cardBox.getStyleClass().remove("joint-drop-target"));
        cardBox.setOnDragDropped(event -> {
            cardBox.getStyleClass().remove("joint-drop-target");
            Long dragged = parseDraggedCard(event.getDragboard());
            boolean accepted = dragged != null && dragged != card.id();
            if (accepted) {
                runMutation(messenger.boards().moveCard(dragged, new MoveCardRequest(columnId, card.id())));
            }
            event.setDropCompleted(accepted);
            event.consume();
        });
    }

    private void attachColumnDropTarget(VBox columnBox, long columnId) {
        columnBox.setOnDragOver(event -> {
            if (parseDraggedCard(event.getDragboard()) != null) {
                event.acceptTransferModes(TransferMode.MOVE);
            }
            event.consume();
        });
        columnBox.setOnDragEntered(event -> {
            if (parseDraggedCard(event.getDragboard()) != null
                    && !columnBox.getStyleClass().contains("joint-drop-target")) {
                columnBox.getStyleClass().add("joint-drop-target");
            }
        });
        columnBox.setOnDragExited(event -> columnBox.getStyleClass().remove("joint-drop-target"));
        columnBox.setOnDragDropped(event -> {
            columnBox.getStyleClass().remove("joint-drop-target");
            Long dragged = parseDraggedCard(event.getDragboard());
            boolean accepted = dragged != null;
            if (accepted) {
                runMutation(messenger.boards().moveCard(dragged, new MoveCardRequest(columnId, null)));
            }
            event.setDropCompleted(accepted);
            event.consume();
        });
    }

    private static Long parseDraggedCard(Dragboard db) {
        if (db == null || !db.hasString()) {
            return null;
        }
        String text = db.getString();
        if (text == null || !text.startsWith(DRAG_PREFIX)) {
            return null;
        }
        try {
            return Long.parseLong(text.substring(DRAG_PREFIX.length()));
        } catch (NumberFormatException e) {
            return null;
        }
    }

    // --- actions & helpers ---------------------------------------------------------------------

    private void openCreateBoard() {
        List<ChatSummary> chats = manageableChats();
        if (chats.isEmpty()) {
            return;
        }
        main.showSheet(BoardSheet.create(main, chats, filterChatId, this::openBoard));
    }

    private void deleteSelectedBoard() {
        if (selectedBoardId == null) {
            return;
        }
        long id = selectedBoardId;
        runMutation(messenger.boards().deleteBoard(id), () -> {
            if (selectedBoardId != null && selectedBoardId == id) {
                selectedBoardId = null;
                showingList = true;
            }
            main.showToast(ui.t("board.deleted"));
            refresh();
        });
    }

    private void runMutation(CompletableFuture<BoardPatch> request) {
        runMutation(request, null);
    }

    private void runMutation(CompletableFuture<BoardPatch> request, Runnable onSuccess) {
        request.whenComplete((patch, failure) -> Platform.runLater(() -> {
            if (main.isEnded()) {
                return;
            }
            if (failure != null) {
                Throwable cause = failure instanceof CompletionException && failure.getCause() != null
                        ? failure.getCause() : failure;
                main.showToast(ui.messages().error(cause));
                return;
            }
            if (onSuccess != null) {
                onSuccess.run();
            }
        }));
    }

    private Optional<BoardSummary> currentSummary() {
        if (selectedBoardId == null) {
            return Optional.empty();
        }
        return messenger.boards().list().stream().filter(b -> b.id() == selectedBoardId).findFirst();
    }

    private List<ChatSummary> boardEligibleChats() {
        List<ChatSummary> result = new ArrayList<>();
        for (ChatSummary chat : messenger.chats()) {
            if (ChatKinds.GENERAL.equals(chat.kind()) || ChatKinds.GROUP.equals(chat.kind())) {
                result.add(chat);
            }
        }
        return result;
    }

    private List<ChatSummary> manageableChats() {
        List<ChatSummary> result = new ArrayList<>();
        for (ChatSummary chat : boardEligibleChats()) {
            if (canManageChat(chat)) {
                result.add(chat);
            }
        }
        return result;
    }

    private boolean canManageChat(ChatSummary chat) {
        if (chat == null || ChatKinds.DIRECT.equals(chat.kind())) {
            return false;
        }
        boolean groupOwner = ChatKinds.GROUP.equals(chat.kind())
                && main.username().equalsIgnoreCase(chat.owner());
        return Roles.canManageBoard(messenger.role(), groupOwner);
    }

    private static void setShown(Node node, boolean shown) {
        node.setVisible(shown);
        node.setManaged(shown);
    }

    private final class BoardCell extends ListCell<BoardSummary> {

        @Override
        protected void updateItem(BoardSummary board, boolean empty) {
            super.updateItem(board, empty);
            if (empty || board == null) {
                setGraphic(null);
                return;
            }
            Label name = new Label(board.title());
            name.getStyleClass().add("heading");
            name.setMinWidth(0);
            HBox.setHgrow(name, Priority.ALWAYS);
            name.setMaxWidth(Double.MAX_VALUE);

            Label counter = new Label(board.doneCount() + "/" + board.cardCount());
            counter.getStyleClass().addAll("joint-pill",
                    board.cardCount() > 0 && board.doneCount() == board.cardCount() ? "joint-pill-ready" : "chip");
            counter.setMinWidth(Region.USE_PREF_SIZE);

            String chatName = messenger.chat(board.chatId()).map(Ui::title).orElse("");
            Label meta = new Label(chatName);
            meta.getStyleClass().addAll("muted", "small");
            meta.setMinWidth(0);

            VBox texts = new VBox(3, new HBox(6, name, counter), meta);
            texts.setMinWidth(0);
            HBox row = new HBox(10, texts);
            HBox.setHgrow(texts, Priority.ALWAYS);
            row.getStyleClass().add("row");
            row.setAlignment(Pos.CENTER_LEFT);
            setGraphic(row);
            setPrefWidth(0);
        }
    }
}
