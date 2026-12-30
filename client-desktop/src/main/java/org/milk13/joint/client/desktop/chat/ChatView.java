package org.milk13.joint.client.desktop.chat;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ContextMenu;
import javafx.scene.control.Hyperlink;
import javafx.scene.control.IndexedCell;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.MenuItem;
import javafx.scene.control.TextArea;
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
import org.milk13.joint.client.core.Disconnect;
import org.milk13.joint.client.core.Messenger.Conversation;
import org.milk13.joint.client.core.Messenger.Delivery;
import org.milk13.joint.client.core.Messenger.Line;
import org.milk13.joint.client.core.Messenger.State;
import org.milk13.joint.client.core.Messenger;
import org.milk13.joint.client.desktop.StateView;
import org.milk13.joint.client.desktop.Ui;
import org.milk13.joint.client.desktop.shell.MainView;
import org.milk13.joint.protocol.ChatKinds;
import org.milk13.joint.protocol.ProtocolConstants;
import org.milk13.joint.protocol.Roles;
import org.milk13.joint.protocol.api.ChatSummary;

/** The open conversation: composer, delivery states and stable scrolling through history. */
public final class ChatView extends BorderPane {
    private static final double NEAR_END = 48;
    private static final int SCROLL_TRIES = 5;
    private final MainView main;
    private final Ui ui;
    private final Messenger messenger;
    private final String username;
    private Long selectedChat;
    /** One row of the conversation: a message, or the link that loads earlier messages. */
    public record Row(Line line, String day, boolean showAuthor) {

        static final Row EARLIER = new Row(null, null, false);

        public boolean isEarlierLink() {
            return line == null;
        }
    }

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
    private Button back;
    private StackPane headerAvatar;
    private Label headerTitle;
    private Label headerSubtitle;
    private final Button manageGroup;
    private Button addMember;
    private ListView<Row> messages;
    private StateView messagesPlaceholder;
    private HBox banner;
    private StackPane bannerIcon;
    private Label bannerText;
    private Button reconnect;
    private String lastProblemCode;
    private String lastProblemText;
    private TextArea input;
    private Button send;
    private Label counter;
    public ChatView(MainView main, Long selectedChat) {
        this.main = main;
        this.ui = main.ui();
        this.messenger = main.messenger();
        this.username = main.username();
        this.selectedChat = selectedChat;
        back = iconButton("back", Ui.ICON_BACK, ui.t("chat.back"));
        back.setOnAction(event -> main.showChatList());
        headerAvatar = new StackPane();
        headerTitle = new Label();
        headerTitle.setId("chatTitle");
        headerTitle.getStyleClass().add("heading");
        headerSubtitle = new Label();
        headerSubtitle.setId("chatSubtitle");
        headerSubtitle.getStyleClass().addAll("muted", "small");
        VBox titles = new VBox(1, headerTitle, headerSubtitle);
        titles.setMinWidth(0);
        HBox.setHgrow(titles, Priority.ALWAYS);
        addMember = new Button(ui.t("chat.addMember"), Ui.icon(Ui.ICON_PLUS, 16));
        addMember.setId("addMember");
        addMember.setOnAction(event -> selected().ifPresent(chat -> main.showSheet(UserSheet.addMember(main, chat), this)));
        manageGroup = iconButton("manageGroup", Ui.ICON_SETTINGS, ui.t("group.manage"));
        manageGroup.setAccessibleText(ui.t("group.manage"));
        manageGroup.setOnAction(event -> selected().ifPresent(chat -> main.showSheet(new GroupSheet(main, chat), this)));
        HBox header = new HBox(10, back, headerAvatar, titles, addMember, manageGroup);
        header.getStyleClass().add("conversation-header");
        header.setAlignment(Pos.CENTER_LEFT);

        messages = new ListView<>();
        messages.setId("messages");
        messages.getStyleClass().add("messages");
        messages.setFocusTraversable(false);
        messagesPlaceholder = new StateView(ui, "messagesPlaceholder", "retryMessages");
        messages.setPlaceholder(messagesPlaceholder);
        messages.setCellFactory(list -> new MessageCell());

        bannerIcon = new StackPane();
        bannerText = new Label();
        bannerText.setId("banner");
        bannerText.setWrapText(true);
        HBox.setHgrow(bannerText, Priority.ALWAYS);
        bannerText.setMaxWidth(Double.MAX_VALUE);
        reconnect = new Button(ui.t("state.reconnect"));
        reconnect.setId("reconnect");
        reconnect.setMinWidth(Region.USE_PREF_SIZE);
        reconnect.setOnAction(event -> messenger.reconnectNow());
        banner = new HBox(10, bannerIcon, bannerText, reconnect);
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

        getStyleClass().add("backdrop");
        setTop(header);
        setCenter(messages);
        setBottom(new VBox(banner, composer));
    }

    private Button iconButton(String id, String icon, String tooltip) {
        Button button = new Button(null, Ui.icon(icon, 20));
        button.setId(id);
        button.getStyleClass().add("ghost");
        button.setTooltip(new Tooltip(tooltip));
        return button;
    }

    private static void setShown(Node node, boolean shown) {
        node.setVisible(shown);
        node.setManaged(shown);
    }

    /** The input line: usable while connected, and only in a chat the user's role may write to. */
    public void showComposer() {
        boolean online = messenger.state() == State.ONLINE;
        boolean mayWrite = selected().map(chat -> Roles.canWriteTo(messenger.role(), chat.kind())).orElse(true);
        input.setDisable(!online || !mayWrite);
        input.setPromptText(ui.t(!mayWrite ? "chat.guestReadOnly"
                : online ? "chat.messagePrompt" : "chat.messagePromptOffline"));
        send.setDisable(!online || !mayWrite);
    }

    /** The strip above the input line while there is no connection: why, and when the next attempt is. */
    public void showBanner() {
        State state = messenger.state();
        boolean offline = state == State.OFFLINE;
        setShown(banner, offline || (state == State.CONNECTING && !messenger.chats().isEmpty()));
        setShown(reconnect, offline);
        banner.getStyleClass().removeAll("joint-banner-offline", "joint-banner-connecting");
        if (offline) {
            banner.getStyleClass().add("joint-banner-offline");
            bannerIcon.getChildren().setAll(Ui.icon(Ui.ICON_OFFLINE, 16));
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
            banner.getStyleClass().add("joint-banner-connecting");
            bannerIcon.getChildren().setAll(Ui.icon(Ui.ICON_LOADING, 16));
            bannerText.setText(ui.t("state.connecting"));
        }
    }

    private Optional<ChatSummary> selected() {
        return selectedChat == null ? Optional.empty() : messenger.chat(selectedChat);
    }

    public void showHeader() {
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
        setShown(manageGroup, ChatKinds.GROUP.equals(current.kind())
                && messenger.supports(ProtocolConstants.Features.GROUP_MANAGEMENT));
        setShown(addMember, ChatKinds.GROUP.equals(current.kind())
                && Roles.canManageGroup(messenger.role(), groupOwner));
    }

    public void showMessages() {
        if (main.isEnded() || selectedChat == null) {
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
    public void scrollAfterLayout() {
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

    public void showLoadProblem(String code, String text) {
        this.lastProblemCode = code;
        this.lastProblemText = text;
        showMessagesPlaceholder();
    }

    public void stop() {
        messagesPlaceholder.stop();
    }

    public void showMessagesPlaceholder() {
        if (selectedChat == null) {
            return;
        }
        Conversation current = messenger.conversation(selectedChat);
        if (current.loaded()) {
            lastProblemCode = null;
            lastProblemText = null;
            messagesPlaceholder.show(StateView.Kind.EMPTY, ui.t("chat.empty"));
            return;
        }
        State state = messenger.state();
        if (state == State.OFFLINE) {
            Disconnect problem = messenger.problem();
            String detail = problem == null ? ui.t("chat.waitingForConnection")
                    : ui.messages().problem(problem.problem()) + " — " + ui.t("chat.waitingForConnection");
            messagesPlaceholder.show(StateView.Kind.OFFLINE, ui.t("state.title.offline"), detail,
                    ui.t("state.reconnect"), messenger::reconnectNow);
        } else if (lastProblemText != null) {
            boolean offlineErr = Messenger.FAILURE_OFFLINE.equals(lastProblemCode);
            messagesPlaceholder.show(offlineErr ? StateView.Kind.OFFLINE : StateView.Kind.ERROR,
                    ui.t(offlineErr ? "state.title.offline" : "state.title.error"),
                    ui.t("chat.errorMessages", lastProblemText),
                    ui.t("state.action.retry"), () -> {
                        lastProblemCode = null;
                        lastProblemText = null;
                        showMessagesPlaceholder();
                        messenger.openChat(selectedChat);
                    });
        } else {
            messagesPlaceholder.show(StateView.Kind.LOADING, ui.t("chat.loading"));
        }
    }

    private static String key(Line line) {
        return line.messageId() != null ? "m" + line.messageId() : "l" + line.localId();
    }

    private boolean isOwn(Line line) {
        return username.equalsIgnoreCase(line.author());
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

    public void clearSelection() {
        selectedChat = null;
        messages.getItems().clear();
        input.clear();
        headerTitle.setText("");
        headerSubtitle.setText("");
    }

    public void select(long chatId) {
        boolean changed = selectedChat == null || selectedChat != chatId;
        boolean wasHidden = !isVisible();
        selectedChat = chatId;
        if (changed) {
            newestShown = null;
            lastProblemCode = null;
            lastProblemText = null;
            messages.getItems().clear();
            messenger.openChat(chatId);
            input.clear();
        }
        if (changed || wasHidden) {
            requestScroll(true, null, 0);
        }
        showHeader();
        showComposer();
        showMessages();
    }

    public void focusInput() {
        input.requestFocus();
    }

    public void setNarrow(boolean narrow) {
        setShown(back, narrow);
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
