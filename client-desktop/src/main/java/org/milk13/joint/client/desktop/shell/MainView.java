package org.milk13.joint.client.desktop.shell;

import java.util.ArrayList;
import java.util.List;
import javafx.animation.Animation;
import javafx.animation.KeyFrame;
import javafx.animation.PauseTransition;
import javafx.animation.Timeline;
import javafx.application.Platform;
import javafx.beans.value.ChangeListener;
import javafx.geometry.Insets;
import javafx.geometry.Orientation;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.TextField;
import javafx.scene.control.Tooltip;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import javafx.util.Duration;
import org.milk13.joint.client.core.Disconnect;
import org.milk13.joint.client.core.Messenger.State;
import org.milk13.joint.client.core.Messenger;
import org.milk13.joint.client.core.ServerAddress;
import org.milk13.joint.client.desktop.Branding;
import org.milk13.joint.client.desktop.Motion;
import org.milk13.joint.client.desktop.Ui;
import org.milk13.joint.client.desktop.chat.ChatView;
import org.milk13.joint.client.desktop.chat.UserSheet;
import org.milk13.joint.client.desktop.people.PeopleSheet;
import org.milk13.joint.client.desktop.settings.SettingsSheet;
import org.milk13.joint.protocol.ChatKinds;
import org.milk13.joint.protocol.ProtocolConstants.Features;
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
public final class MainView extends StackPane {

    /** How the main window can end, apart from closing it. */
    public interface Exit {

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
    /** The role the window shows; a different one later is announced to the user. */
    private String shownRole;

    // Built by build(); rebuilt when the language changes.
    private VBox sidebar;
    private BorderPane frame;
    private FlowPane navigation;
    private Button boards;
    private ChatView conversation;
    private final Runnable afterLayout = () -> conversation.scrollAfterLayout();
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
    private StackPane overlay;
    private Label toast;

    public MainView(Ui ui, Stage stage, ServerAddress server, String username, String token, Exit exit) {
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
                        conversation.showMessages();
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
        this.ticker = new Timeline(new KeyFrame(Duration.seconds(1), event -> conversation.showBanner()));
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
    public void start() {
        stage.focusedProperty().addListener(focusListener);
        getScene().addPostLayoutPulseListener(afterLayout);
        ticker.play();
        messenger.start();
    }

    /** Closes the connection (the session stays valid) and detaches from the window. */
    public void shutDown() {
        ended = true;
        ticker.stop();
        stage.focusedProperty().removeListener(focusListener);
        if (getScene() != null) {
            getScene().removePostLayoutPulseListener(afterLayout);
        }
        stage.setTitle(Ui.TITLE);
        messenger.closeAndWait(3_000);
    }

    public Messenger messenger() {
        return messenger;
    }

    public boolean isEnded() {
        return ended;
    }

    // --- layout ------------------------------------------------------------------------------------

    /** Creates all controls with texts in the current language and fills them from the messenger. */
    private void build() {
        navigation = buildNavigation();
        sidebar = buildSidebar();
        conversation = new ChatView(this, selectedChat);
        nothingSelected = buildNothingSelected();
        HBox.setHgrow(conversation, Priority.ALWAYS);
        HBox.setHgrow(nothingSelected, Priority.ALWAYS);
        HBox content = new HBox(sidebar, conversation, nothingSelected);
        frame = new BorderPane(content);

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

        getChildren().setAll(frame, toast, overlay);
        showRole();
        showState();
        showChats();
        conversation.showMessages();
        arrange();
    }

    private FlowPane buildNavigation() {
        Button chats = iconButton("navChats", Ui.ICON_CHAT, ui.t("nav.chats"));
        chats.setOnAction(event -> {
            if (overlay.isVisible()) {
                closeSheet();
            }
            showChatList();
        });
        boards = iconButton("navBoards", Ui.ICON_BOARDS, ui.t("nav.boardsUnavailable"));
        boards.setAccessibleText(ui.t("nav.boards"));
        boards.setDisable(true); // Enabled with the board UI in card 10.3.
        people = iconButton("people", Ui.ICON_GROUP, ui.t("people.open"));
        people.setOnAction(event -> showSheet(new PeopleSheet(this)));
        Button settings = iconButton("settings", Ui.ICON_SETTINGS, ui.t("settings.title"));
        settings.setOnAction(event -> showSheet(new SettingsSheet(this)));
        FlowPane bar = new FlowPane(Orientation.VERTICAL, 8, 8, chats, boards, people, settings);
        bar.setId("navigation");
        bar.getStyleClass().add("navigation");
        bar.setPrefWrapLength(10_000);
        for (Node node : bar.getChildren()) {
            ((Button) node).setMinSize(44, 44);
            ((Button) node).setPrefSize(44, 44);
        }
        return bar;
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
        HBox header = new HBox(4, Ui.avatar(username, false, 40), who);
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
        button.setAccessibleText(tooltip);
        return button;
    }

    /** Shows the chat list, the conversation or both, depending on the width of the window. */
    private void arrange() {
        boolean narrow = getWidth() > 0 && getWidth() < NARROW;
        frame.setLeft(null);
        frame.setBottom(null);
        navigation.setOrientation(narrow ? Orientation.HORIZONTAL : Orientation.VERTICAL);
        navigation.setMinSize(narrow ? 0 : 64, narrow ? 64 : 0);
        navigation.setPrefSize(narrow ? USE_COMPUTED_SIZE : 64, narrow ? 64 : USE_COMPUTED_SIZE);
        navigation.setMaxSize(narrow ? Double.MAX_VALUE : 64, narrow ? 64 : Double.MAX_VALUE);
        if (narrow) {
            frame.setBottom(navigation);
        } else {
            frame.setLeft(navigation);
        }
        boolean chatOpen = selectedChat != null;
        boolean listVisible = !narrow || showingList || !chatOpen;
        boolean rightVisible = !narrow || !listVisible;
        setShown(sidebar, listVisible);
        setShown(conversation, rightVisible && chatOpen);
        setShown(nothingSelected, rightVisible && !chatOpen);
        conversation.setNarrow(narrow);
        sidebar.setMinWidth(narrow ? 0 : SIDEBAR_WIDTH);
        sidebar.setPrefWidth(narrow ? frame.getWidth() : SIDEBAR_WIDTH);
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
        setShown(boards, messenger.supports(Features.BOARDS));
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
        conversation.showComposer();
        conversation.showBanner();
        conversation.showMessagesPlaceholder();
    }

    /** Shows the user's role and offers what it allows. */
    private void showRole() {
        String role = messenger.role();
        roleLabel.setText(role == null ? "" : "·  " + ui.t("role." + role));
        // Guests cannot see the other users or start chats (the server refuses both).
        setShown(people, Roles.canStartChats(role));
        setShown(startActions, Roles.canStartChats(role));
        conversation.showComposer();
        conversation.showHeader();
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
        conversation.showHeader();
    }

    // --- what the user does ----------------------------------------------------------------------

    /** Opens a chat in the conversation pane. */
    public void select(long chatId) {
        selectedChat = chatId;
        showingList = false;
        conversation.select(chatId);
        refilling = true;
        for (ChatSummary chat : chatList.getItems()) {
            if (chat.id() == chatId) {
                chatList.getSelectionModel().select(chat);
            }
        }
        refilling = false;
        arrange();
        conversation.focusInput();
    }

    public void showChatList() {
        showingList = true;
        arrange();
    }

    // --- used by the sheets (settings, new chat, new group) ------------------------------------------

    public Ui ui() {
        return ui;
    }

    public String username() {
        return username;
    }

    public ServerAddress server() {
        return server;
    }

    public void showSheet(Node sheet) {
        Region shade = new Region();
        shade.getStyleClass().add("shade");
        shade.setOnMouseClicked(event -> closeSheet());
        StackPane.setAlignment(sheet, Pos.CENTER);
        overlay.getChildren().setAll(shade, sheet);
        overlay.setVisible(true);
        Motion.sheetIn(shade, sheet, ui.lessMotion());
    }

    public void closeSheet() {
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

    public void motionChanged(boolean less) {
        ui.setLessMotion(less);
    }

    /** The language was changed in the settings: every text is created again. */
    public void languageChanged() {
        build();
    }

    public void themeChanged(boolean dark) {
        ui.setDark(dark, getScene());
    }

    /** Leaves this account (the session stays saved) for the list of saved accounts. */
    public void switchAccount() {
        ended = true;
        exit.switchAccount();
    }

    public void logOut() {
        ended = true;
        messenger.logout().whenComplete((nothing, failure) -> Platform.runLater(exit::loggedOut));
    }

    /** A short notice at the bottom of the window that disappears by itself. */
    public void showToast(String text) {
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


}
