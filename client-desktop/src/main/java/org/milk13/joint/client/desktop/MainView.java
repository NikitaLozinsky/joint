package org.milk13.joint.client.desktop;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import javafx.animation.Animation;
import javafx.animation.KeyFrame;
import javafx.animation.PauseTransition;
import javafx.animation.Timeline;
import javafx.application.Platform;
import javafx.beans.value.ChangeListener;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ContextMenu;
import javafx.scene.control.IndexedCell;
import javafx.scene.control.Hyperlink;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.MenuItem;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.control.Tooltip;
import javafx.scene.control.skin.VirtualFlow;
import javafx.scene.input.Clipboard;
import javafx.scene.input.ClipboardContent;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import javafx.util.Duration;
import org.milk13.joint.client.core.Disconnect;
import org.milk13.joint.client.core.Messenger;
import org.milk13.joint.client.core.Messenger.Conversation;
import org.milk13.joint.client.core.Messenger.Delivery;
import org.milk13.joint.client.core.Messenger.Line;
import org.milk13.joint.client.core.Messenger.State;
import org.milk13.joint.client.core.ServerAddress;
import org.milk13.joint.protocol.ChatKinds;
import org.milk13.joint.protocol.ProtocolConstants;
import org.milk13.joint.protocol.Roles;
import org.milk13.joint.protocol.api.ChatSummary;

/**
 * The main window of a logged-in user: the chat list on the left, the open conversation on the
 * right. In a narrow window only one of the two is shown at a time.
 *
 * <p>The state (chats, messages, unread counters, connection, the user's role) is kept by
 * {@link Messenger}; this view shows it and passes on what the user does. Events of the
 * messenger arrive on its background thread and are handed to the JavaFX thread before anything
 * is touched.
 *
 * <p>What the user's role does not allow is not offered (a guest has no "New chat" button and
 * cannot type into the general chat). That is a courtesy only: the server refuses it anyway.
 */
final class MainView extends StackPane {

    /** How the main window can end, apart from closing it. */
    interface Exit {

        /** The user logged out. */
        void loggedOut();

        /** The server no longer accepts the session. */
        void sessionEnded();

        /** The user wants another saved account; this session stays saved. */
        void switchAccount();
    }

    /** Below this width the chat list and the conversation take turns. */
    private static final double NARROW = 640;
    private static final double SIDEBAR_WIDTH = 360; // room for the monospaced status line
    /** Closer to the end of the conversation than this (pixels) counts as being at the end. */
    private static final double NEAR_END = 48;
    /** Layouts in which scrolling to the end is retried while the heights of the bubbles settle. */
    private static final int SCROLL_TRIES = 5;

    /** One row of the conversation: a message, or the link that loads earlier messages. */
    record Row(Line line, String day, boolean showAuthor) {

        static final Row EARLIER = new Row(null, null, false);

        boolean isEarlierLink() {
            return line == null;
        }
    }

    private final Ui ui;
    private final Stage stage;
    private final ServerAddress server;
    private final String username;
    private final Exit exit;
    private final Messenger messenger;
    private final Timeline ticker;
    private final ChangeListener<Boolean> focusListener;

    private Long selectedChat;
    /** In a narrow window: whether the chat list (not the conversation) is shown. */
    private boolean showingList = true;
    /** Set while the chat list is refilled, so that restoring the selection is not taken for a click. */
    private boolean refilling;
    private boolean ended;
    /** The newest row shown, to notice new messages (then the view scrolls down). */
    private String newestShown;
    /*
     * Scrolling the conversation waits for the next layout: only then does the list know the
     * heights of the bubbles. Either to the end, or so that a message (the key of its row) is
     * where it was, at the given distance from the top.
     */
    private boolean pendingEnd;
    private String pendingAnchor;
    private double pendingAnchorY;
    private int scrollTries;
    private final Runnable afterLayout = this::scrollAfterLayout;
    /** The role the window shows; a different one later is announced to the user. */
    private String shownRole;

    // Built by build(); rebuilt when the language changes.
    private VBox sidebar;
    private BorderPane conversation;
    private StackPane nothingSelected;
    private Animation statePulse;
    private ListView<ChatSummary> chatList;
    private TextField chatFilter;
    private Label chatListPlaceholder;
    private Region stateDot;
    private Label stateLabel;
    private Label roleLabel;
    private Button people;
    private HBox startActions;
    private Button back;
    private StackPane headerAvatar;
    private Label headerTitle;
    private Label headerSubtitle;
    private Button addMember;
    private ListView<Row> messages;
    private Label messagesPlaceholder;
    private HBox banner;
    private Label bannerText;
    private Button reconnect;
    private TextArea input;
    private Button send;
    private Label counter;
    private StackPane overlay;
    private Label toast;

    MainView(Ui ui, Stage stage, ServerAddress server, String username, String token, Exit exit) {
        this.ui = ui;
        this.stage = stage;
        this.server = server;
        this.username = username;
        this.exit = exit;
        this.messenger = new Messenger(ui.transport, server, username, token, new Messenger.Listener() {
            @Override
            public void onStateChanged(State state, Disconnect problem) {
                Platform.runLater(MainView.this::showState);
            }

            @Override
            public void onChatsChanged() {
                Platform.runLater(MainView.this::showChats);
            }

            @Override
            public void onMessagesChanged(long chatId) {
                Platform.runLater(() -> {
                    if (selectedChat != null && selectedChat == chatId) {
                        showMessages();
                    }
                });
            }

            @Override
            public void onRoleChanged() {
                Platform.runLater(MainView.this::roleChanged);
            }

            @Override
            public void onProblem(String code, String message) {
                Platform.runLater(() -> showToast(ui.messages().error(code, message)));
            }
        });
        // The "next attempt in N s" text of the banner counts down.
        this.ticker = new Timeline(new KeyFrame(Duration.seconds(1), event -> showBanner()));
        this.ticker.setCycleCount(Timeline.INDEFINITE);
        // Messages that arrive while the window is in the background count as unread.
        this.focusListener = (observable, was, focused) -> {
            if (selectedChat == null) {
                return;
            }
            if (focused) {
                messenger.openChat(selectedChat);
            } else {
                messenger.closeChat();
            }
        };
        widthProperty().addListener((observable, before, now) -> arrange());
        addEventFilter(KeyEvent.KEY_PRESSED, event -> {
            if (event.getCode() == KeyCode.ESCAPE && overlay.isVisible()) {
                closeSheet();
                event.consume();
            }
        });
        build();
    }

    /** Connects; call once after the view is in the scene. */
    void start() {
        stage.focusedProperty().addListener(focusListener);
        getScene().addPostLayoutPulseListener(afterLayout);
        ticker.play();
        messenger.start();
    }

    /** Closes the connection (the session stays valid) and detaches from the window. */
    void shutDown() {
        ended = true;
        ticker.stop();
        stage.focusedProperty().removeListener(focusListener);
        if (getScene() != null) {
            getScene().removePostLayoutPulseListener(afterLayout);
        }
        stage.setTitle(Ui.TITLE);
        messenger.closeAndWait(3_000);
    }

    Messenger messenger() {
        return messenger;
    }

    // --- layout ------------------------------------------------------------------------------------

    /** Creates all controls with texts in the current language and fills them from the messenger. */
    private void build() {
        sidebar = buildSidebar();
        conversation = buildConversation();
        nothingSelected = buildNothingSelected();
        HBox.setHgrow(conversation, Priority.ALWAYS);
        HBox.setHgrow(nothingSelected, Priority.ALWAYS);
        HBox content = new HBox(sidebar, conversation, nothingSelected);

        overlay = new StackPane();
        overlay.setVisible(false);
        toast = new Label();
        toast.setId("toast");
        toast.getStyleClass().add("notice");
        toast.setWrapText(true);
        toast.setMaxWidth(420);
        toast.setVisible(false);
        StackPane.setAlignment(toast, Pos.BOTTOM_CENTER);
        StackPane.setMargin(toast, new Insets(0, 0, 90, 0));

        getChildren().setAll(content, toast, overlay);
        newestShown = null;
        showRole();
        showState();
        showChats();
        showMessages();
        arrange();
    }

    private VBox buildSidebar() {
        Label name = new Label(username);
        name.setId("currentUser");
        name.getStyleClass().add("heading");
        stateDot = new Region();
        stateDot.getStyleClass().add("dot");
        stateLabel = new Label();
        stateLabel.setId("status");
        stateLabel.getStyleClass().addAll("muted", "small");
        roleLabel = new Label();
        roleLabel.setId("role");
        roleLabel.getStyleClass().addAll("muted", "small");
        HBox stateRow = new HBox(6, stateDot, stateLabel, roleLabel);
        stateRow.setAlignment(Pos.CENTER_LEFT);
        Tooltip.install(stateRow, new Tooltip(server.toString()));
        VBox who = new VBox(2, name, stateRow);
        HBox.setHgrow(who, Priority.ALWAYS);
        people = iconButton("people", Ui.ICON_GROUP, ui.t("people.open"));
        people.setOnAction(event -> showSheet(new PeopleSheet(this)));
        Button settings = iconButton("settings", Ui.ICON_SETTINGS, ui.t("settings.title"));
        settings.setOnAction(event -> showSheet(new SettingsSheet(this)));
        HBox header = new HBox(4, Ui.avatar(username, false, 40), who, people, settings);
        HBox.setMargin(who, new Insets(0, 6, 0, 6));
        header.getStyleClass().add("sidebar-header");
        header.setAlignment(Pos.CENTER_LEFT);

        Button newChat = new Button(ui.t("chat.newDirect"), Ui.icon(Ui.ICON_PERSON, 16));
        newChat.setId("newChat");
        newChat.setOnAction(event -> showSheet(UserSheet.newChat(this)));
        Button newGroup = new Button(ui.t("chat.newGroup"), Ui.icon(Ui.ICON_GROUP, 16));
        newGroup.setId("newGroup");
        newGroup.setOnAction(event -> showSheet(UserSheet.newGroup(this)));
        newChat.setMaxWidth(Double.MAX_VALUE);
        newGroup.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(newChat, Priority.ALWAYS);
        HBox.setHgrow(newGroup, Priority.ALWAYS);
        startActions = new HBox(8, newChat, newGroup);
        startActions.setPadding(new Insets(0, 12, 8, 12));

        chatFilter = new TextField();
        chatFilter.setId("chatFilter");
        chatFilter.setPromptText(ui.t("chat.search"));
        chatFilter.textProperty().addListener((observable, before, now) -> showChats());
        VBox.setMargin(chatFilter, new Insets(0, 12, 8, 12));

        chatList = new ListView<>();
        chatList.setId("chatList");
        chatList.getStyleClass().add("rows");
        chatListPlaceholder = new Label();
        chatListPlaceholder.getStyleClass().add("muted");
        chatList.setPlaceholder(chatListPlaceholder);
        chatList.setCellFactory(list -> new ChatCell());
        chatList.getSelectionModel().selectedItemProperty().addListener((observable, before, chat) -> {
            if (!refilling && chat != null) {
                select(chat.id());
            }
        });
        // A click on the chat that is selected already (narrow window: back to its conversation).
        chatList.setOnMouseClicked(event -> {
            ChatSummary chat = chatList.getSelectionModel().getSelectedItem();
            if (chat != null) {
                select(chat.id());
            }
        });
        VBox.setVgrow(chatList, Priority.ALWAYS);

        VBox box = new VBox(header, startActions, chatFilter, chatList);
        box.getStyleClass().add("sidebar");
        return box;
    }

    private BorderPane buildConversation() {
        back = iconButton("back", Ui.ICON_BACK, ui.t("chat.back"));
        back.setOnAction(event -> {
            showingList = true;
            arrange();
        });
        headerAvatar = new StackPane();
        headerTitle = new Label();
        headerTitle.setId("chatTitle");
        headerTitle.getStyleClass().add("heading");
        headerSubtitle = new Label();
        headerSubtitle.setId("chatSubtitle");
        headerSubtitle.getStyleClass().addAll("muted", "small");
        VBox titles = new VBox(1, headerTitle, headerSubtitle);
        HBox.setHgrow(titles, Priority.ALWAYS);
        addMember = new Button(ui.t("chat.addMember"), Ui.icon(Ui.ICON_PLUS, 16));
        addMember.setId("addMember");
        addMember.setOnAction(event -> selected().ifPresent(chat -> showSheet(UserSheet.addMember(this, chat))));
        HBox header = new HBox(10, back, headerAvatar, titles, addMember);
        header.getStyleClass().add("conversation-header");
        header.setAlignment(Pos.CENTER_LEFT);

        messages = new ListView<>();
        messages.setId("messages");
        messages.getStyleClass().add("messages");
        messages.setFocusTraversable(false);
        messagesPlaceholder = new Label();
        messagesPlaceholder.setId("messagesPlaceholder");
        messagesPlaceholder.getStyleClass().add("muted");
        messagesPlaceholder.setWrapText(true);
        messages.setPlaceholder(messagesPlaceholder);
        messages.setCellFactory(list -> new MessageCell());

        bannerText = new Label();
        bannerText.setId("banner");
        bannerText.setWrapText(true);
        HBox.setHgrow(bannerText, Priority.ALWAYS);
        bannerText.setMaxWidth(Double.MAX_VALUE);
        reconnect = new Button(ui.t("state.reconnect"));
        reconnect.setId("reconnect");
        reconnect.setOnAction(event -> messenger.reconnectNow());
        banner = new HBox(10, bannerText, reconnect);
        banner.getStyleClass().add("banner");
        banner.setAlignment(Pos.CENTER_LEFT);

        input = new TextArea();
        input.setId("messageInput");
        input.setWrapText(true);
        input.setPrefRowCount(1);
        input.setMinHeight(Region.USE_PREF_SIZE);
        input.textProperty().addListener((observable, before, text) -> inputChanged(text));
        // Enter sends, Shift+Enter starts a new line.
        input.addEventFilter(KeyEvent.KEY_PRESSED, event -> {
            if (event.getCode() == KeyCode.ENTER) {
                event.consume();
                if (event.isShiftDown()) {
                    input.insertText(input.getCaretPosition(), "\n");
                } else {
                    sendMessage();
                }
            }
        });
        HBox.setHgrow(input, Priority.ALWAYS);
        send = new Button(null, Ui.icon(Ui.ICON_SEND, 18));
        send.setId("send");
        send.getStyleClass().add("primary");
        send.setTooltip(new Tooltip(ui.t("chat.send")));
        send.setOnAction(event -> sendMessage());
        counter = new Label();
        counter.setId("counter");
        counter.getStyleClass().addAll("small", "error-text");
        counter.setVisible(false);
        counter.setManaged(false);
        HBox inputRow = new HBox(8, input, send);
        inputRow.setAlignment(Pos.BOTTOM_LEFT);
        VBox composer = new VBox(4, inputRow, counter);
        composer.getStyleClass().add("composer");

        BorderPane pane = new BorderPane();
        pane.getStyleClass().add("backdrop");
        pane.setTop(header);
        pane.setCenter(messages);
        pane.setBottom(new VBox(banner, composer));
        return pane;
    }

    private StackPane buildNothingSelected() {
        Label hint = new Label(ui.t("chat.select"));
        hint.setId("nothingSelected");
        hint.getStyleClass().add("muted");
        hint.setWrapText(true);
        VBox box = new VBox(16, Branding.logoView(170), hint);
        box.setAlignment(Pos.CENTER);
        box.setPadding(new Insets(24));
        return new StackPane(Motion.aurora(ui.lessMotion()), box);
    }

    private Button iconButton(String id, String icon, String tooltip) {
        Button button = new Button(null, Ui.icon(icon, 20));
        button.setId(id);
        button.getStyleClass().add("ghost");
        button.setTooltip(new Tooltip(tooltip));
        return button;
    }

    /** Shows the chat list, the conversation or both, depending on the width of the window. */
    private void arrange() {
        boolean narrow = getWidth() > 0 && getWidth() < NARROW;
        boolean chatOpen = selectedChat != null;
        boolean listVisible = !narrow || showingList || !chatOpen;
        boolean rightVisible = !narrow || !listVisible;
        setShown(sidebar, listVisible);
        setShown(conversation, rightVisible && chatOpen);
        setShown(nothingSelected, rightVisible && !chatOpen);
        setShown(back, narrow);
        sidebar.setMinWidth(narrow ? 0 : SIDEBAR_WIDTH);
        sidebar.setPrefWidth(narrow ? getWidth() : SIDEBAR_WIDTH);
        sidebar.setMaxWidth(narrow ? Double.MAX_VALUE : SIDEBAR_WIDTH);
        HBox.setHgrow(sidebar, narrow ? Priority.ALWAYS : Priority.NEVER);
    }

    private static void setShown(Node node, boolean shown) {
        node.setVisible(shown);
        node.setManaged(shown);
    }

    // --- showing the messenger's state ---------------------------------------------------------

    private void showState() {
        if (ended) {
            return;
        }
        State state = messenger.state();
        if (state == State.SIGNED_OUT) {
            ended = true;
            exit.sessionEnded();
            return;
        }
        boolean online = state == State.ONLINE;
        stateDot.getStyleClass().removeAll("online", "offline");
        stateDot.getStyleClass().add(online ? "online" : state == State.OFFLINE ? "offline" : "connecting");
        Motion.stop(statePulse, stateDot);
        statePulse = online || state == State.OFFLINE ? null : Motion.pulse(stateDot, ui.lessMotion());
        stateLabel.setText(ui.t(online ? "state.online" : state == State.OFFLINE ? "state.offline" : "state.connecting"));
        showComposer();
        showBanner();
        showMessagesPlaceholder();
    }

    /** The input line: usable while connected, and only in a chat the user's role may write to. */
    private void showComposer() {
        boolean online = messenger.state() == State.ONLINE;
        boolean mayWrite = selected().map(chat -> Roles.canWriteTo(messenger.role(), chat.kind())).orElse(true);
        input.setDisable(!online || !mayWrite);
        input.setPromptText(ui.t(!mayWrite ? "chat.guestReadOnly"
                : online ? "chat.messagePrompt" : "chat.messagePromptOffline"));
        send.setDisable(!online || !mayWrite);
    }

    /** Shows the user's role and offers what it allows. */
    private void showRole() {
        String role = messenger.role();
        roleLabel.setText(role == null ? "" : "·  " + ui.t("role." + role));
        // Guests cannot see the other users or start chats (the server refuses both).
        setShown(people, Roles.canStartChats(role));
        setShown(startActions, Roles.canStartChats(role));
        showComposer();
        showHeader();
    }

    /** The messenger has learned the user's role, or the role has changed on the server. */
    private void roleChanged() {
        if (ended) {
            return;
        }
        String role = messenger.role();
        boolean announce = shownRole != null && !shownRole.equals(role);
        shownRole = role;
        showRole();
        if (!overlay.getChildren().isEmpty()) {
            Node sheet = overlay.getChildren().get(overlay.getChildren().size() - 1);
            if (!Roles.canStartChats(role) && (sheet instanceof PeopleSheet || sheet instanceof UserSheet)) {
                closeSheet(); // a list of users that a guest may not see
            } else if (sheet instanceof PeopleSheet) {
                ((PeopleSheet) sheet).reload();
            }
        }
        if (announce) {
            showToast(ui.t("role.changed", ui.t("role." + role)));
        }
    }

    /** The strip above the input line while there is no connection: why, and when the next attempt is. */
    private void showBanner() {
        State state = messenger.state();
        boolean offline = state == State.OFFLINE;
        setShown(banner, offline || (state == State.CONNECTING && !messenger.chats().isEmpty()));
        setShown(reconnect, offline);
        if (offline) {
            // What happened, in the user's language; the technical detail is in the tooltip.
            Disconnect problem = messenger.problem();
            String text = problem == null ? ui.t("problem.none") : ui.messages().problem(problem.problem());
            bannerText.setTooltip(problem == null || problem.detail() == null ? null : new Tooltip(problem.detail()));
            long wait = messenger.nextRetryAtMillis() - System.currentTimeMillis();
            if (messenger.nextRetryAtMillis() > 0 && wait > 0) {
                text += "  ·  " + ui.t("state.retryIn", (wait + 999) / 1000);
            }
            bannerText.setText(text);
        } else {
            bannerText.setText(ui.t("state.connecting"));
        }
    }

    private void showChats() {
        if (ended) {
            return;
        }
        List<ChatSummary> all = messenger.chats();
        String filter = chatFilter.getText().strip().toLowerCase();
        List<ChatSummary> shown = new ArrayList<>();
        for (ChatSummary chat : all) {
            if (filter.isEmpty() || Ui.title(chat).toLowerCase().contains(filter)) {
                shown.add(chat);
            }
        }
        refilling = true;
        chatList.getItems().setAll(shown);
        chatList.getSelectionModel().clearSelection();
        for (ChatSummary chat : shown) {
            if (selectedChat != null && selectedChat == chat.id()) {
                chatList.getSelectionModel().select(chat);
            }
        }
        refilling = false;
        chatListPlaceholder.setText(ui.t(!filter.isEmpty() ? "chat.noMatch"
                : messenger.state() == State.ONLINE ? "chat.none" : "chat.loadingList"));
        int unread = messenger.unreadTotal();
        stage.setTitle(unread > 0 ? Ui.TITLE + " (" + unread + ")" : Ui.TITLE);
        showHeader();
    }

    private Optional<ChatSummary> selected() {
        return selectedChat == null ? Optional.empty() : messenger.chat(selectedChat);
    }

    private void showHeader() {
        Optional<ChatSummary> chat = selected();
        if (chat.isEmpty()) {
            return;
        }
        ChatSummary current = chat.get();
        headerAvatar.getChildren().setAll(Ui.avatar(current, 38));
        headerTitle.setText(Ui.title(current));
        String subtitle;
        if (ChatKinds.DIRECT.equals(current.kind())) {
            subtitle = ui.t("chat.direct");
        } else {
            subtitle = ui.messages().plural("members", current.memberCount());
            if (!current.members().isEmpty()) {
                subtitle += ": " + String.join(", ", current.members());
            }
        }
        headerSubtitle.setText(subtitle);
        boolean groupOwner = username.equalsIgnoreCase(current.owner());
        setShown(addMember, ChatKinds.GROUP.equals(current.kind())
                && Roles.canManageGroup(messenger.role(), groupOwner));
    }

    private void showMessages() {
        if (ended || selectedChat == null) {
            return;
        }
        Conversation current = messenger.conversation(selectedChat);
        boolean direct = selected().map(chat -> ChatKinds.DIRECT.equals(chat.kind())).orElse(false);
        List<Row> rows = new ArrayList<>();
        if (current.hasOlder()) {
            rows.add(Row.EARLIER);
        }
        LocalDate previousDay = null;
        String previousAuthor = null;
        for (Line line : current.lines()) {
            LocalDate day = line.sentAt().atZone(ZoneId.systemDefault()).toLocalDate();
            boolean newDay = !day.equals(previousDay);
            boolean showAuthor = !direct && !isOwn(line) && (newDay || !line.author().equals(previousAuthor));
            rows.add(new Row(line, newDay ? ui.day(day) : null, showAuthor));
            previousDay = day;
            previousAuthor = line.author();
        }
        // Where the view is before the rows change (unless a scroll is still waiting for a layout):
        // at the end, or reading from the message at the top.
        boolean atEnd = pendingEnd || (pendingAnchor == null && isAtEnd());
        String anchor = pendingAnchor;
        double anchorY = pendingAnchorY;
        if (!pendingEnd && anchor == null) {
            IndexedCell<Row> top = firstMessageCell();
            if (top != null) {
                anchor = key(top.getItem().line());
                anchorY = top.getLayoutY();
            }
        }
        List<Row> before = List.copyOf(messages.getItems());
        // Replacing the rows keeps the list at the same index, not at the same message.
        messages.getItems().setAll(rows);
        showMessagesPlaceholder();

        String newest = rows.isEmpty() || rows.get(rows.size() - 1).isEarlierLink() ? null : key(rows.get(rows.size() - 1).line());
        boolean opened = newestShown == null;
        boolean arrived = !Objects.equals(newest, newestShown);
        boolean ownArrived = arrived && newest != null && isOwn(rows.get(rows.size() - 1).line());
        newestShown = newest;
        if (opened || ownArrived || (atEnd && !earlierAdded(before, rows))) {
            // A chat that opens, an own message, or the user was at the end: show the end.
            requestScroll(true, null, 0);
        } else if (anchor != null) {
            // The user reads the history (or earlier messages were added above): stay at that message.
            requestScroll(false, anchor, anchorY);
        }
    }

    /**
     * Whether earlier messages were added above the ones shown before: the oldest message shown
     * before is still there, further down. (Not when the history was replaced, for example after a
     * long time offline: then the old oldest message is gone.)
     */
    static boolean earlierAdded(List<Row> before, List<Row> after) {
        String oldest = null;
        int oldIndex = -1;
        for (int i = 0; i < before.size() && oldest == null; i++) {
            if (!before.get(i).isEarlierLink()) {
                oldest = key(before.get(i).line());
                oldIndex = i;
            }
        }
        if (oldest == null) {
            return false;
        }
        for (int i = 0; i < after.size(); i++) {
            if (!after.get(i).isEarlierLink() && key(after.get(i).line()).equals(oldest)) {
                return i > oldIndex;
            }
        }
        return false;
    }

    @SuppressWarnings("unchecked")
    private VirtualFlow<ListCell<Row>> messageFlow() {
        VirtualFlow<ListCell<Row>> flow = (VirtualFlow<ListCell<Row>>) messages.lookup(".virtual-flow");
        return flow == null || flow.getHeight() <= 0 ? null : flow;
    }

    /** Whether the end of the conversation is shown (or nearly: by less than {@link #NEAR_END}). */
    private boolean isAtEnd() {
        VirtualFlow<ListCell<Row>> flow = messageFlow();
        if (flow == null) {
            return false;
        }
        int count = messages.getItems().size();
        ListCell<Row> last = flow.getLastVisibleCell();
        return count == 0 || (last != null && last.getIndex() == count - 1
                && last.getLayoutY() + last.getHeight() <= flow.getHeight() + NEAR_END);
    }

    /** The cell of the first message at least partly shown at the top. */
    private IndexedCell<Row> firstMessageCell() {
        VirtualFlow<ListCell<Row>> flow = messageFlow();
        ListCell<Row> first = flow == null ? null : flow.getFirstVisibleCell();
        if (first == null) {
            return null;
        }
        for (int i = first.getIndex(); i < messages.getItems().size(); i++) {
            ListCell<Row> cell = flow.getVisibleCell(i);
            if (cell == null) {
                return null;
            }
            if (cell.getItem() != null && !cell.getItem().isEarlierLink()) {
                return cell;
            }
        }
        return null;
    }

    private void requestScroll(boolean end, String anchor, double anchorY) {
        pendingEnd = end;
        pendingAnchor = anchor;
        pendingAnchorY = anchorY;
        scrollTries = 0;
        Platform.requestNextPulse();
    }

    /** After a layout: does the scrolling that {@link #showMessages()} asked for. */
    private void scrollAfterLayout() {
        if (!pendingEnd && pendingAnchor == null) {
            return;
        }
        VirtualFlow<ListCell<Row>> flow = messageFlow();
        if (flow == null) {
            return; // not shown yet (or hidden in a narrow window): waits for a layout that shows it
        }
        List<Row> rows = messages.getItems();
        if (pendingEnd) {
            int last = rows.size() - 1;
            boolean shown = last < 0;
            // Within this pulse, so that no frame shows another place; a message taller than the
            // view shows its end (its bottom at the bottom of the view).
            for (int attempt = 0; attempt < 3 && !shown; attempt++) {
                ListCell<Row> cell = flow.getVisibleCell(last);
                if (cell != null) {
                    flow.scrollToBottom(cell); // exact: the cell is laid out
                } else {
                    flow.scrollTo(last); // estimated from the heights of other cells
                }
                messages.layout();
                cell = flow.getVisibleCell(last);
                shown = cell != null && cell.getLayoutY() + cell.getHeight() <= flow.getHeight() + 1;
            }
            if (!shown && ++scrollTries < SCROLL_TRIES) {
                Platform.requestNextPulse(); // still off: once more after the next layout
                return;
            }
        } else {
            for (int i = 0; i < rows.size(); i++) {
                if (!rows.get(i).isEarlierLink() && key(rows.get(i).line()).equals(pendingAnchor)) {
                    flow.scrollToTop(i);
                    messages.layout();
                    ListCell<Row> cell = flow.getVisibleCell(i);
                    if (cell != null && Math.abs(cell.getLayoutY() - pendingAnchorY) > 0.5) {
                        flow.scrollPixels(cell.getLayoutY() - pendingAnchorY);
                        messages.layout();
                    }
                    break;
                }
            }
        }
        pendingEnd = false;
        pendingAnchor = null;
    }

    private void showMessagesPlaceholder() {
        if (selectedChat == null) {
            return;
        }
        Conversation current = messenger.conversation(selectedChat);
        messagesPlaceholder.setText(ui.t(current.loaded() ? "chat.empty"
                : messenger.state() == State.OFFLINE ? "chat.waitingForConnection" : "chat.loading"));
    }

    private static String key(Line line) {
        return line.messageId() != null ? "m" + line.messageId() : "l" + line.localId();
    }

    private boolean isOwn(Line line) {
        return username.equalsIgnoreCase(line.author());
    }

    // --- what the user does ----------------------------------------------------------------------

    /** Opens a chat in the conversation pane. */
    void select(long chatId) {
        boolean changed = selectedChat == null || selectedChat != chatId;
        boolean wasHidden = !conversation.isVisible();
        selectedChat = chatId;
        showingList = false;
        if (changed) {
            newestShown = null;
            messages.getItems().clear();
            messenger.openChat(chatId);
            input.clear();
        }
        if (changed || wasHidden) {
            // An opened chat shows its newest messages; a click on the chat already shown changes nothing.
            requestScroll(true, null, 0);
        }
        refilling = true;
        for (ChatSummary chat : chatList.getItems()) {
            if (chat.id() == chatId) {
                chatList.getSelectionModel().select(chat);
            }
        }
        refilling = false;
        showHeader();
        showComposer();
        showMessages();
        arrange();
        input.requestFocus();
    }

    private void sendMessage() {
        String text = input.getText().strip();
        if (text.isEmpty() || selectedChat == null || messenger.state() != State.ONLINE || input.isDisabled()
                || text.length() > ProtocolConstants.MAX_MESSAGE_LENGTH) {
            return;
        }
        input.clear();
        messenger.send(selectedChat, text);
    }

    /** The input grows with its text (up to six lines) and warns before the length limit. */
    private void inputChanged(String text) {
        int lines = 1;
        for (int i = 0; i < text.length(); i++) {
            if (text.charAt(i) == '\n') {
                lines++;
            }
        }
        input.setPrefRowCount(Math.min(lines, 6));
        boolean nearLimit = text.length() > ProtocolConstants.MAX_MESSAGE_LENGTH - 200;
        setShown(counter, nearLimit);
        if (nearLimit) {
            counter.setText(ui.t("chat.tooLong", text.length(), ProtocolConstants.MAX_MESSAGE_LENGTH));
        }
    }

    // --- used by the sheets (settings, new chat, new group) ------------------------------------------

    Ui ui() {
        return ui;
    }

    String username() {
        return username;
    }

    ServerAddress server() {
        return server;
    }

    void showSheet(Node sheet) {
        Region shade = new Region();
        shade.getStyleClass().add("shade");
        shade.setOnMouseClicked(event -> closeSheet());
        StackPane.setAlignment(sheet, Pos.CENTER);
        overlay.getChildren().setAll(shade, sheet);
        overlay.setVisible(true);
        Motion.sheetIn(shade, sheet, ui.lessMotion());
    }

    void closeSheet() {
        List<Node> closing = List.copyOf(overlay.getChildren());
        overlay.setMouseTransparent(true);
        Motion.fadeOut(overlay, ui.lessMotion(), () -> {
            overlay.setOpacity(1);
            overlay.setMouseTransparent(false);
            if (overlay.getChildren().equals(closing)) { // no other sheet was opened meanwhile
                overlay.getChildren().clear();
                overlay.setVisible(false);
            }
        });
    }

    void motionChanged(boolean less) {
        ui.setLessMotion(less);
    }

    /** The language was changed in the settings: every text is created again. */
    void languageChanged() {
        build();
    }

    void themeChanged(boolean dark) {
        ui.setDark(dark, getScene());
    }

    /** Leaves this account (the session stays saved) for the list of saved accounts. */
    void switchAccount() {
        ended = true;
        exit.switchAccount();
    }

    void logOut() {
        ended = true;
        messenger.logout().whenComplete((nothing, failure) -> Platform.runLater(exit::loggedOut));
    }

    /** A short notice at the bottom of the window that disappears by itself. */
    void showToast(String text) {
        if (ended) {
            return;
        }
        toast.setText(text);
        toast.setVisible(true);
        Motion.rise(toast, ui.lessMotion());
        PauseTransition hide = new PauseTransition(Duration.seconds(5));
        hide.setOnFinished(event -> Motion.fadeOut(toast, ui.lessMotion(), () -> toast.setVisible(false)));
        hide.play();
    }

    // --- cells ---------------------------------------------------------------------------------------

    /** A chat in the list: avatar, name, time and beginning of the last message, unread counter. */
    private final class ChatCell extends ListCell<ChatSummary> {

        @Override
        protected void updateItem(ChatSummary chat, boolean empty) {
            super.updateItem(chat, empty);
            if (empty || chat == null) {
                setGraphic(null);
                return;
            }
            Label title = new Label(Ui.title(chat));
            title.getStyleClass().add("heading");
            title.setMinWidth(0);
            Region gap = new Region();
            HBox.setHgrow(gap, Priority.ALWAYS);
            Label time = new Label(chat.lastMessage() == null ? "" : Ui.timeOrDay(chat.lastMessage().sentAt()));
            time.getStyleClass().addAll("muted", "small");
            time.setMinWidth(Region.USE_PREF_SIZE);

            String text;
            if (chat.lastMessage() == null) {
                text = ui.t("chat.noMessages");
            } else {
                String author = username.equalsIgnoreCase(chat.lastMessage().author()) ? ui.t("chat.you")
                        : ChatKinds.DIRECT.equals(chat.kind()) ? null : chat.lastMessage().author();
                text = (author == null ? "" : author + ": ") + chat.lastMessage().text().replace('\n', ' ');
            }
            Label preview = new Label(text);
            preview.getStyleClass().addAll("muted", "small");
            preview.setMinWidth(0);
            HBox.setHgrow(preview, Priority.ALWAYS);
            preview.setMaxWidth(Double.MAX_VALUE);
            HBox second = new HBox(6, preview);
            if (chat.unreadCount() > 0) {
                Label badge = new Label(String.valueOf(chat.unreadCount()));
                badge.getStyleClass().add("badge");
                badge.setMinWidth(Region.USE_PREF_SIZE);
                second.getChildren().add(badge);
            }
            second.setAlignment(Pos.CENTER_LEFT);
            VBox texts = new VBox(3, new HBox(6, title, gap, time), second);
            HBox.setHgrow(texts, Priority.ALWAYS);
            texts.setMinWidth(0);
            HBox row = new HBox(10, Ui.avatar(chat, 44), texts);
            row.getStyleClass().add("row");
            row.setAlignment(Pos.CENTER_LEFT);
            setGraphic(row);
            setPrefWidth(0); // the row takes the width of the list instead of widening it
        }
    }

    /** A message as a bubble (own messages on the right), with the day above the first one of a day. */
    private final class MessageCell extends ListCell<Row> {

        @Override
        protected void updateItem(Row row, boolean empty) {
            super.updateItem(row, empty);
            if (empty || row == null) {
                setGraphic(null);
                return;
            }
            setPrefWidth(0); // lets long messages wrap instead of widening the list
            if (row.isEarlierLink()) {
                Hyperlink earlier = new Hyperlink(ui.t("chat.older"));
                earlier.setId("earlier");
                earlier.setOnAction(event -> messenger.loadOlder(selectedChat));
                HBox line = new HBox(earlier);
                line.setAlignment(Pos.CENTER);
                line.setPadding(new Insets(6));
                setGraphic(line);
                return;
            }
            Line line = row.line();
            boolean own = isOwn(line);
            VBox bubble = new VBox(2);
            bubble.getStyleClass().add("bubble");
            if (own) {
                bubble.getStyleClass().add("own");
            }
            if (row.showAuthor()) {
                Label author = new Label(line.author());
                author.getStyleClass().add("author");
                author.setStyle("-fx-text-fill: " + Ui.nameColour(line.author()) + ";");
                bubble.getChildren().add(author);
            }
            Label text = new Label(line.text());
            text.setWrapText(true);
            bubble.getChildren().add(text);

            Label meta = new Label(Ui.time(line.sentAt()));
            meta.getStyleClass().add("meta");
            HBox footer = new HBox(8, meta);
            footer.setAlignment(Pos.CENTER_RIGHT);
            if (line.delivery() == Delivery.SENDING) {
                meta.setText(ui.t("chat.sending"));
            } else if (line.delivery() == Delivery.FAILED) {
                bubble.getStyleClass().add("failed");
                meta.setText(ui.t("chat.notSent", ui.messages().error(line.failureCode(), line.failureMessage())));
                meta.getStyleClass().add("error-text");
                meta.setWrapText(true);
                Hyperlink retry = new Hyperlink(ui.t("chat.retry"));
                retry.setOnAction(event -> messenger.retry(line.localId()));
                Hyperlink delete = new Hyperlink(ui.t("chat.delete"));
                delete.setOnAction(event -> messenger.dismiss(line.localId()));
                footer.getChildren().addAll(retry, delete);
            }
            bubble.getChildren().add(footer);
            bubble.maxWidthProperty().bind(getListView().widthProperty().multiply(0.72));
            MenuItem copy = new MenuItem(ui.t("chat.copy"));
            copy.setOnAction(event -> {
                ClipboardContent content = new ClipboardContent();
                content.putString(line.text());
                Clipboard.getSystemClipboard().setContent(content);
            });
            ContextMenu menu = new ContextMenu(copy);
            bubble.setOnContextMenuRequested(event -> menu.show(bubble, event.getScreenX(), event.getScreenY()));

            HBox aligned = new HBox(bubble);
            aligned.setAlignment(own ? Pos.CENTER_RIGHT : Pos.CENTER_LEFT);
            VBox cell = new VBox(6);
            if (row.day() != null) {
                Label day = new Label(row.day());
                day.getStyleClass().add("day");
                HBox centered = new HBox(day);
                centered.setAlignment(Pos.CENTER);
                centered.setPadding(new Insets(8, 0, 2, 0));
                cell.getChildren().add(centered);
            }
            cell.getChildren().add(aligned);
            setGraphic(cell);
        }
    }
}
