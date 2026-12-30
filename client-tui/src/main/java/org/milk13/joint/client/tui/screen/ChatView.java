package org.milk13.joint.client.tui.screen;

import com.googlecode.lanterna.input.KeyStroke;
import com.googlecode.lanterna.input.KeyType;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import org.milk13.joint.client.core.Messenger.Conversation;
import org.milk13.joint.client.core.Messenger.Delivery;
import org.milk13.joint.client.core.Messenger.Line;
import org.milk13.joint.client.core.Messenger.State;
import org.milk13.joint.client.core.Messenger;
import org.milk13.joint.client.jvm.ClientStore;
import org.milk13.joint.client.jvm.ServerTrustCheck;
import org.milk13.joint.client.texts.Messages;
import org.milk13.joint.client.tui.GroupCommands;
import org.milk13.joint.client.tui.Words;
import org.milk13.joint.protocol.BuildInfo;
import org.milk13.joint.protocol.ChatKinds;
import org.milk13.joint.protocol.Fingerprints;
import org.milk13.joint.protocol.ProtocolConstants;
import org.milk13.joint.protocol.Roles;
import org.milk13.joint.protocol.api.ChatSummary;
import org.milk13.joint.protocol.message.ChatMessagePayload;

/**
 * The main screen: the user and the chat list on the left (about 28 % of the width), the open
 * chat on the right with its header, its history and the input field. In a narrow terminal only
 * one side is shown at a time (the chat list while it has the focus).
 *
 * <p>Only the messages of the open chat are drawn. A message in another chat changes only that
 * chat's entry in the list (its last message and its unread counter, {@code [+2]}); the
 * {@link Messenger} keeps the messages and counts what is unread.
 *
 * <p>Tab moves the focus: chat list → history → input field. What the keys do depends on the
 * focus and is shown in the hint line; the commands of the line mode ({@code /role}, ...) work in
 * the input field as well.
 */
final class ChatView extends View {

    enum Focus { CHATS, HISTORY, INPUT }

    /** Narrower than this, the chat list and the chat are shown one at a time. */
    static final int NARROW = 72;
    private static final int SIDEBAR_MIN = 24;
    private static final int SIDEBAR_MAX = 44;
    private static final int MAX_INPUT_ROWS = 5;
    private static final int MAX_LENGTH = ProtocolConstants.MAX_MESSAGE_LENGTH;
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm");
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd.MM");

    private Messenger messenger;
    private Focus focus = Focus.INPUT;
    /** The chat whose messages are shown; {@code null} until the chat list has arrived. */
    private Long activeChat;
    /** The highlighted entry of the chat list (Enter opens it). */
    private Long selectedChat;
    private int listTop;
    /** History rows below the visible part: 0 = the newest message is at the bottom. */
    private int scroll;
    /** New messages arrived below while the user was reading older ones. */
    private boolean newBelow;
    /** Rows of the history area in the last frame, for PgUp/PgDn. */
    private int pageRows = 10;
    private final LineEditor editor = new LineEditor(true);
    /** What was typed in other chats and not sent yet. */
    private final Map<Long, String> drafts = new HashMap<>();
    private boolean chatsSeen;
    private String knownRole;
    /** The oldest message when older ones were asked for: asked only once per page. */
    private Long olderRequestedAt;

    // The laid-out history of the open chat; built again when it, the width or the language changes.
    private Conversation laidOut;
    private int laidOutWidth = -1;
    private String laidOutLanguage;
    private LocalDate laidOutDay;
    private Long laidOutOlderRequest;
    private List<Bubbles.Row> rows = List.of();
    private Object lastLineKey;

    ChatView(ScreenClient app) {
        super(app);
    }

    void attach(Messenger messenger) {
        this.messenger = messenger;
    }

    Messenger messenger() {
        return messenger;
    }

    Focus focus() {
        return focus;
    }

    // --- events of the messenger (on the UI thread) ---------------------------------------------

    void onStateChanged(State state) {
        if (state == State.SIGNED_OUT) {
            app.sessionEnded(messenger);
        }
    }

    void onChatsChanged() {
        List<ChatSummary> chats = messenger.chats();
        if (!chatsSeen && !chats.isEmpty()) {
            chatsSeen = true;
            if (activeChat == null) {
                // Start in the chat everyone is in.
                ChatSummary first = chats.get(0);
                for (ChatSummary chat : chats) {
                    if (ChatKinds.GENERAL.equals(chat.kind())) {
                        first = chat;
                        break;
                    }
                }
                open(first.id(), false);
            }
        }
        drafts.keySet().removeIf(id -> messenger.chat(id).isEmpty());
        if (activeChat != null && messenger.chat(activeChat).isEmpty()) {
            activeChat = null;
            editor.clear();
            app.closeDialogs(UserPicker.class);
            app.info(m().get("group.removed"));
        }
        if (selectedChat == null || messenger.chat(selectedChat).isEmpty()) {
            selectedChat = activeChat;
        }
    }

    void onMessagesChanged(long chatId) {
        // Nothing to do: the history is laid out from the conversation when it is drawn.
    }

    void onRoleChanged() {
        String role = messenger.role();
        if (knownRole != null && !knownRole.equals(role)) {
            app.toast(m().get("role.changed", roleName(m(), role)), Paint.WARNING);
            if (!Roles.canStartChats(role)) {
                app.closeDialogs(UserPicker.class);
                app.closeDialogs(GroupDialog.class);
                app.closeDialogs(PeopleDialog.class);
            }
        }
        knownRole = role;
    }

    void onProblem(String code, String message) {
        app.error(m().error(code, message));
    }

    // --- opening chats ----------------------------------------------------------------------------

    /** Shows a chat; what was typed in the chat before is kept as a draft. */
    void open(long chatId, boolean focusInput) {
        if (activeChat == null || activeChat != chatId) {
            if (activeChat != null) {
                if (editor.isEmpty()) {
                    drafts.remove(activeChat);
                } else {
                    drafts.put(activeChat, editor.text());
                }
            }
            activeChat = chatId;
            editor.set(drafts.getOrDefault(chatId, ""));
            scroll = 0;
            newBelow = false;
            olderRequestedAt = null;
            laidOut = null;
            messenger.openChat(chatId);
        }
        selectedChat = chatId;
        if (focusInput) {
            focus = Focus.INPUT;
        }
    }

    /** A chat that a dialog has opened or created. */
    void opened(ChatSummary chat) {
        open(chat.id(), true);
    }

    private ChatSummary activeSummary() {
        return activeChat == null ? null : messenger.chat(activeChat).orElse(null);
    }

    // --- drawing ------------------------------------------------------------------------------------

    @Override
    void render(Canvas canvas, int rows) {
        int width = canvas.width();
        if (width < NARROW) {
            if (focus == Focus.CHATS) {
                sidebar(canvas, 0, width, rows);
            } else {
                chatArea(canvas, 0, width, rows);
            }
        } else {
            int side = Math.max(SIDEBAR_MIN, Math.min(SIDEBAR_MAX, width * 28 / 100));
            sidebar(canvas, 0, side, rows);
            chatArea(canvas, side, width - side, rows);
        }
    }

    private void sidebar(Canvas c, int x, int w, int h) {
        Paint border = focus == Focus.CHATS ? Paint.ACCENT : Paint.MUTED;
        c.box(x, 0, w, h, border);
        c.label(x, 0, w, "Joint " + BuildInfo.current().version(), border.bold());
        int left = x + 2;
        int room = w - 4;
        State state = messenger.state();

        // Who and where: name, role and connection, server.
        c.text(left, 1, "●", statePaint(state));
        c.text(left + 2, 1, Cells.fit(Cells.oneLine(messenger.username()), room - 2), Paint.TEXT.bold());
        int after = left + 2;
        String role = messenger.role();
        if (role != null) {
            after = c.text(after, 2, roleName(m(), role), Paint.MUTED, room - 2);
            after = c.text(after, 2, " · ", Paint.MUTED, left + room - after);
        }
        c.text(after, 2, Cells.fit(stateText(state), left + room - after), statePaint(state));
        c.text(left + 2, 3, Cells.fit(Cells.oneLine(messenger.server().toString()), room - 2), Paint.MUTED);
        boolean unencrypted = !messenger.server().secure();
        int dividerRow = unencrypted ? 5 : 4;
        if (unencrypted) {
            c.text(left + 2, 4, Cells.fit(m().get("trust.badge.http"), room - 2), Paint.WARNING.bold());
        }

        c.divider(x, dividerRow, w, border);
        int unread = messenger.unreadTotal();
        c.label(x, dividerRow, w, m().get("screen.chats") + (unread > 0 ? " · +" + unread : ""), unread > 0 ? Paint.BADGE : border);

        List<ChatSummary> chats = messenger.chats();
        int top = dividerRow + 1;
        int listRows = Math.max(0, h - top - 1);
        if (chats.isEmpty()) {
            String note = state == State.ONLINE ? m().get("chat.none") : m().get("chat.loadingList");
            c.text(left, top, Cells.fit(note, room), Paint.MUTED);
            return;
        }
        int perPage = Math.max(1, listRows / 2);
        int selected = Math.max(0, indexOf(chats, focus == Focus.CHATS ? selectedChat : activeChat));
        if (selected < listTop) {
            listTop = selected;
        }
        if (selected >= listTop + perPage) {
            listTop = selected - perPage + 1;
        }
        listTop = Math.max(0, Math.min(listTop, chats.size() - perPage));
        for (int i = 0; i < perPage && listTop + i < chats.size(); i++) {
            chatEntry(c, chats.get(listTop + i), x + 1, top + 2 * i, w - 2);
        }
        if (listTop > 0) {
            c.text(x + w - 1, top, "↑", Paint.ACCENT);
        }
        if (listTop + perPage < chats.size()) {
            c.text(x + w - 1, top + listRows - 1, "↓", Paint.ACCENT);
        }
    }

    /** Two rows: marker, kind and title, unread counter; then the last message and its time. */
    private void chatEntry(Canvas c, ChatSummary chat, int x, int y, int w) {
        boolean selected = focus == Focus.CHATS && Objects.equals(selectedChat, chat.id());
        boolean active = Objects.equals(activeChat, chat.id());
        Paint plain = selected ? Paint.TEXT.reverse() : Paint.TEXT;
        Paint muted = selected ? Paint.TEXT.reverse() : Paint.MUTED;
        if (selected) {
            c.fill(x, y, w, 2, plain);
        }
        c.text(x, y, active ? "▌" : " ", selected ? plain : Paint.ACCENT);
        String badge = chat.unreadCount() > 0 ? "[+" + Math.min(chat.unreadCount(), 999) + "]" : "";
        int badgeWidth = Cells.width(badge);
        Paint titlePaint = selected ? plain.bold()
                : active ? Paint.ACCENT.bold()
                : chat.unreadCount() > 0 ? Paint.TEXT.bold() : Paint.TEXT;
        int titleRoom = w - 2 - badgeWidth - (badgeWidth > 0 ? 1 : 0);
        c.text(x + 1, y, Cells.fit(icon(chat) + " " + title(chat), titleRoom), titlePaint);
        if (badgeWidth > 0) {
            c.textRight(x + w - 1, y, badge, selected ? Paint.BADGE.reverse() : Paint.BADGE);
        }
        ChatMessagePayload last = chat.lastMessage();
        String time = last == null ? "" : shortTime(last.sentAt());
        String preview = last == null ? m().get("chat.noMessages")
                : (messenger.username().equalsIgnoreCase(last.author()) ? m().get("chat.you") : Cells.oneLine(last.author()))
                + ": " + Cells.oneLine(last.text());
        int timeWidth = Cells.width(time);
        c.text(x + 3, y + 1, Cells.fit(preview, w - 4 - timeWidth - (timeWidth > 0 ? 1 : 0)), muted);
        if (timeWidth > 0) {
            c.textRight(x + w - 1, y + 1, time, muted);
        }
    }

    private void chatArea(Canvas c, int x, int w, int h) {
        ChatSummary chat = activeSummary();
        boolean readOnly = chat != null && !Roles.canWriteTo(messenger.role(), chat.kind());
        LineEditor.Layout input = editor.layout(w - 4, false);
        int inputRows = Math.max(1, Math.min(MAX_INPUT_ROWS, input.rows().size()));
        int historyHeight = Math.max(5, h - inputRows - 2);
        history(c, x, w, historyHeight, chat);
        inputBox(c, x, historyHeight, w, h - historyHeight, chat, readOnly, input);
    }

    private void history(Canvas c, int x, int w, int h, ChatSummary chat) {
        Paint border = focus == Focus.HISTORY ? Paint.ACCENT : Paint.MUTED;
        c.box(x, 0, w, h, border);
        int inner = w - 2;
        if (chat == null) {
            c.text(x + 2, 1, Cells.fit(m().get("chat.select"), w - 4), Paint.MUTED);
        } else {
            int after = c.text(x + 2, 1, Cells.fit(icon(chat) + " " + title(chat), w - 4), Paint.TEXT.bold());
            c.text(after, 1, Cells.fit("  " + describe(m(), chat), x + w - 2 - after), Paint.MUTED);
        }
        c.divider(x, 2, w, border);
        String banner = connectionBanner();
        if (banner != null) {
            c.label(x, 2, w, banner, messenger.state() == State.CONNECTING ? Paint.WARNING : Paint.ERROR);
        } else if (!messenger.server().secure()) {
            c.label(x, 2, w, m().get("trust.badge.http"), Paint.WARNING);
        }
        int top = 3;
        int viewRows = h - 4;
        pageRows = Math.max(1, viewRows - 2);
        if (chat == null || viewRows <= 0) {
            return;
        }
        Conversation conversation = messenger.conversation(chat.id());
        if (!conversation.loaded()) {
            String note = messenger.state() == State.ONLINE ? m().get("chat.loading") : m().get("chat.waitingForConnection");
            c.textCentered(x + 1, top + viewRows / 2, inner, note, Paint.MUTED);
            return;
        }
        if (conversation.lines().isEmpty()) {
            c.textCentered(x + 1, top + viewRows / 2, inner, m().get("chat.empty"), Paint.MUTED);
            return;
        }
        List<Bubbles.Row> all = rows(conversation, inner);
        scroll = Math.max(0, Math.min(scroll, all.size() - viewRows));
        if (scroll == 0) {
            newBelow = false;
        }
        int end = all.size() - scroll;
        int start = Math.max(0, end - viewRows);
        // Few messages stand at the bottom, next to the input field, as in a messenger.
        int y = top + viewRows - (end - start);
        for (int i = start; i < end; i++, y++) {
            for (Bubbles.Segment segment : all.get(i).segments()) {
                c.text(x + 1 + segment.column(), y, segment.text(), segment.paint(), inner - segment.column());
            }
        }
        if (start == 0 && conversation.hasOlder()) {
            requestOlder(chat.id(), conversation);
        }
        if (scroll > 0) {
            String below = newBelow ? "↓ " + m().get("screen.newBelow") : "↓ End";
            c.labelRight(x, h - 1, w, below, newBelow ? Paint.ACCENT.bold() : border);
        }
    }

    /** The rows of the history: a first row (more above, or the start of the chat), then the messages. */
    private List<Bubbles.Row> rows(Conversation conversation, int width) {
        LocalDate today = LocalDate.now();
        String language = m().language();
        if (conversation == laidOut && width == laidOutWidth && language.equals(laidOutLanguage)
                && today.equals(laidOutDay) && Objects.equals(olderRequestedAt, laidOutOlderRequest)) {
            return rows;
        }
        List<Bubbles.Row> built = new ArrayList<>();
        String first = !conversation.hasOlder() ? m().get("screen.chatStart")
                : olderRequestedAt != null ? m().get("chat.loading") : "↑ " + m().get("screen.olderHint");
        String text = Cells.fit(first, width);
        built.add(Bubbles.Row.of(new Bubbles.Segment(Math.max(0, (width - Cells.width(text)) / 2), text, Paint.MUTED)));
        built.addAll(Bubbles.layout(conversation.lines(), messenger.username(), width, m(), ZoneId.systemDefault(), today));
        Object lastKey = lastKey(conversation);
        if (laidOut != null && scroll > 0 && width == laidOutWidth && !Objects.equals(lastKey, lastLineKey)) {
            // New messages at the bottom while the user reads older ones: the view stays where it is.
            scroll += Math.max(0, built.size() - rows.size());
            newBelow = true;
        }
        laidOut = conversation;
        laidOutWidth = width;
        laidOutLanguage = language;
        laidOutDay = today;
        laidOutOlderRequest = olderRequestedAt;
        lastLineKey = lastKey;
        rows = built;
        return rows;
    }

    private static Object lastKey(Conversation conversation) {
        List<Line> lines = conversation.lines();
        if (lines.isEmpty()) {
            return null;
        }
        Line last = lines.get(lines.size() - 1);
        return last.messageId() != null ? last.messageId() : last.localId();
    }

    /** The top of the loaded history is visible: loads the page before it (once per page). */
    private void requestOlder(long chatId, Conversation conversation) {
        Long oldest = null;
        for (Line line : conversation.lines()) {
            if (line.messageId() != null) {
                oldest = line.messageId();
                break;
            }
        }
        if (oldest != null && !oldest.equals(olderRequestedAt)) {
            olderRequestedAt = oldest;
            messenger.loadOlder(chatId);
        }
    }

    private void inputBox(Canvas c, int x, int y, int w, int h, ChatSummary chat, boolean readOnly, LineEditor.Layout input) {
        Paint border = focus == Focus.INPUT ? Paint.ACCENT : Paint.MUTED;
        c.box(x, y, w, h, border);
        c.label(x, y, w, readOnly ? m().get("screen.readOnly") : m().get("screen.message"), border);
        int length = editor.length();
        if (length > MAX_LENGTH - 200) {
            c.labelRight(x, y + h - 1, w, m().get("chat.tooLong", length, MAX_LENGTH),
                    length > MAX_LENGTH ? Paint.ERROR : Paint.WARNING);
        }
        int left = x + 2;
        int room = w - 4;
        int visible = h - 2;
        boolean cursorShown = focus == Focus.INPUT && chat != null && !readOnly;
        if (editor.isEmpty()) {
            String placeholder = chat == null ? ""
                    : readOnly ? m().get("chat.guestReadOnly")
                    : messenger.state() != State.ONLINE ? m().get("chat.messagePromptOffline")
                    : m().get("screen.messagePrompt");
            c.text(left, y + 1, Cells.fit(placeholder, room), Paint.MUTED);
            if (cursorShown) {
                c.cursor(left, y + 1);
            }
            return;
        }
        int total = input.rows().size();
        int first = Math.max(0, Math.min(input.cursorRow() - visible + 1, total - visible));
        for (int i = 0; i < visible && first + i < total; i++) {
            c.text(left, y + 1 + i, input.rows().get(first + i), Paint.TEXT, room);
        }
        if (cursorShown) {
            c.cursor(left + input.cursorColumn(), y + 1 + input.cursorRow() - first);
        }
    }

    /** What the line under the chat header says while there is no connection; {@code null} when online. */
    private String connectionBanner() {
        State state = messenger.state();
        if (state == State.CONNECTING) {
            return m().get("state.connecting");
        }
        if (state != State.OFFLINE) {
            return null;
        }
        long seconds = (messenger.nextRetryAtMillis() - System.currentTimeMillis() + 999) / 1000;
        String text = "● " + m().get("state.offline");
        if (seconds > 0) {
            text += " · " + m().get("state.retryIn", seconds);
        }
        return text + " · Ctrl+R " + m().get("screen.now");
    }

    private String stateText(State state) {
        return switch (state) {
            case ONLINE -> m().get("state.online");
            case CONNECTING -> m().get("state.connecting");
            case OFFLINE -> m().get("state.offline");
            case SIGNED_OUT, CLOSED -> m().get("problem.REJECTED");
        };
    }

    private static Paint statePaint(State state) {
        return switch (state) {
            case ONLINE -> Paint.OK;
            case CONNECTING -> Paint.WARNING;
            default -> Paint.ERROR;
        };
    }

    // --- keys ---------------------------------------------------------------------------------------

    @Override
    void key(KeyStroke key, boolean more) {
        if (Keys.plain(key, KeyType.Escape)) {
            app.quit();
        } else if (Keys.plain(key, KeyType.F1)) {
            app.open(new HelpDialog(app));
        } else if (Keys.plain(key, KeyType.F3)) {
            app.showAccounts(null);
        } else if (Keys.ctrl(key, 'n')) {
            newDirectChat();
        } else if (Keys.ctrl(key, 'g')) {
            newGroup();
        } else if (Keys.ctrl(key, 'a')) {
            addMember();
        } else if (Keys.ctrl(key, 'p')) {
            people();
        } else if (Keys.ctrl(key, 'l')) {
            askLogout();
        } else if (Keys.ctrl(key, 'r')) {
            retry();
        } else if (Keys.ctrl(key, 'k')) {
            dismissFailed();
        } else if (Keys.plain(key, KeyType.Tab)) {
            focus = Focus.values()[(focus.ordinal() + 1) % Focus.values().length];
        } else if (Keys.plain(key, KeyType.ReverseTab)) {
            focus = Focus.values()[(focus.ordinal() + Focus.values().length - 1) % Focus.values().length];
        } else if (Keys.modified(key, KeyType.ArrowUp)) {
            step(-1);
        } else if (Keys.modified(key, KeyType.ArrowDown)) {
            step(1);
        } else if (Keys.plain(key, KeyType.PageUp)) {
            scroll += pageRows;
        } else if (Keys.plain(key, KeyType.PageDown)) {
            scroll = Math.max(0, scroll - pageRows);
        } else {
            switch (focus) {
                case CHATS -> chatsKey(key, more);
                case HISTORY -> historyKey(key, more);
                case INPUT -> inputKey(key, more);
            }
        }
    }

    private void chatsKey(KeyStroke key, boolean more) {
        List<ChatSummary> chats = messenger.chats();
        int index = indexOf(chats, selectedChat);
        switch (key.getKeyType()) {
            case ArrowUp -> select(chats, index - 1);
            case ArrowDown -> select(chats, index + 1);
            case Home -> select(chats, 0);
            case End -> select(chats, chats.size() - 1);
            case Enter, ArrowRight -> {
                if (selectedChat != null) {
                    open(selectedChat, true);
                }
            }
            default -> {
                if (Keys.typed(key)) {
                    // Typing in the list goes to the input field of the open chat.
                    focus = Focus.INPUT;
                    inputKey(key, more);
                }
            }
        }
    }

    private void select(List<ChatSummary> chats, int index) {
        if (!chats.isEmpty()) {
            selectedChat = chats.get(Math.max(0, Math.min(chats.size() - 1, index))).id();
        }
    }

    private void historyKey(KeyStroke key, boolean more) {
        switch (key.getKeyType()) {
            case ArrowUp -> scroll++;
            case ArrowDown -> scroll = Math.max(0, scroll - 1);
            case Home -> scroll = Integer.MAX_VALUE / 2;
            case End -> scroll = 0;
            case Enter -> focus = Focus.INPUT;
            default -> {
                if (Keys.typed(key)) {
                    focus = Focus.INPUT;
                    inputKey(key, more);
                }
            }
        }
    }

    private void inputKey(KeyStroke key, boolean more) {
        if (key.getKeyType() == KeyType.Enter) {
            if (more || key.isShiftDown() || key.isAltDown()) {
                // A pasted text, Shift+Enter or Alt+Enter: a line break, not "send".
                editor.newLine();
            } else {
                send();
            }
            return;
        }
        if (Keys.plain(key, KeyType.ArrowUp)) {
            // Also what a terminal sends for the mouse wheel or the touchpad.
            scroll++;
            return;
        }
        if (Keys.plain(key, KeyType.ArrowDown)) {
            scroll = Math.max(0, scroll - 1);
            return;
        }
        ChatSummary chat = activeSummary();
        if (Keys.typed(key) && chat != null && !Roles.canWriteTo(messenger.role(), chat.kind())) {
            app.error(m().get("chat.guestReadOnly"));
            return;
        }
        Dialog.edit(editor, key);
    }

    /** Ctrl+Up/Down, Alt+Up/Down: the previous or next chat of the list, from any focus. */
    private void step(int direction) {
        List<ChatSummary> chats = messenger.chats();
        if (chats.isEmpty()) {
            return;
        }
        int index = indexOf(chats, activeChat);
        int next = Math.max(0, Math.min(chats.size() - 1, index + direction));
        open(chats.get(next).id(), false);
    }

    // --- actions --------------------------------------------------------------------------------------

    private void send() {
        String text = editor.text();
        if (text.isBlank()) {
            return;
        }
        String trimmed = text.strip();
        if (trimmed.startsWith("/") && !trimmed.startsWith("//")) {
            editor.clear();
            command(trimmed);
            return;
        }
        ChatSummary chat = activeSummary();
        if (chat == null) {
            app.error(m().get("chat.select"));
            return;
        }
        if (!Roles.canWriteTo(messenger.role(), chat.kind())) {
            app.error(m().get("tui.guestReadOnly"));
            return;
        }
        if (messenger.state() != State.ONLINE) {
            // Kept in the field: sent when the user presses Enter again after the reconnect.
            app.error(m().get("screen.offlineKept"));
            return;
        }
        // "//text" sends "/text"; blank lines at the start and spaces at the end are dropped.
        String body = trimmed.startsWith("//") ? trimmed.substring(1) : text.replaceFirst("^\\n+", "").stripTrailing();
        if (body.length() > MAX_LENGTH) {
            app.error(m().get("screen.tooLong", body.length(), MAX_LENGTH));
            return;
        }
        messenger.send(chat.id(), body);
        editor.clear();
        drafts.remove(chat.id());
        scroll = 0;
        newBelow = false;
    }

    /** The commands of the line mode, typed into the input field. */
    private void command(String text) {
        List<String> words = Words.split(text);
        String name = words.get(0);
        List<String> args = words.subList(1, words.size());
        switch (name) {
            case "/help", "/h", "/?" -> app.open(new HelpDialog(app));
            case "/dm" -> {
                if (args.size() != 1) {
                    app.error(m().get("tui.usage", "/dm " + m().get("tui.arg.user")));
                } else {
                    app.when(messenger.openDirect(args.get(0)), this::opened, failure -> app.error(m().error(failure)));
                }
            }
            case "/group", "/g" -> {
                if (args.isEmpty()) {
                    app.error(m().get("tui.usage", "/group " + m().get("tui.arg.group")));
                } else if (mayStartChats()) {
                    app.when(messenger.createGroup(args.get(0), args.subList(1, args.size())), this::opened,
                            failure -> app.error(m().error(failure)));
                }
            }
            case "/rename", "/remove", "/owner", "/leave" ->
                    app.when(GroupCommands.run(messenger, activeSummary(), name, args, m()),
                            app::info, failure -> app.error(m().error(failure)));
            case "/add" -> {
                ChatSummary chat = activeSummary();
                if (args.size() != 1 || chat == null) {
                    app.error(m().get("tui.usage", "/add " + m().get("tui.arg.user")));
                } else {
                    app.when(messenger.addMember(chat.id(), args.get(0)), updated -> app.info(memberAdded(args.get(0), updated)),
                            failure -> app.error(m().error(failure)));
                }
            }
            case "/users", "/u", "/people" -> people();
            case "/role" -> changeRole(args);
            case "/whoami" -> {
                String fp = messenger.server().secure()
                        ? ServerTrustCheck.savedFingerprint(app.store(), messenger.server())
                        : null;
                String trustNote = fp != null ? Fingerprints.display(fp) : m().get("trust.settings.none");
                app.info(m().get("tui.whoami", messenger.username(), messenger.server(),
                        roleName(m(), messenger.role())) + " · " + m().get("trust.settings.title") + ": " + trustNote);
            }
            case "/lang" -> {
                if (args.size() == 1 && (args.get(0).equals("en") || args.get(0).equals("ru"))) {
                    app.setLanguage(args.get(0));
                } else {
                    app.error(m().get("tui.usage", "/lang en|ru"));
                }
            }
            case "/reconnect" -> {
                messenger.reconnectNow();
                app.info(m().get("state.connecting"));
            }
            case "/older" -> scroll = Integer.MAX_VALUE / 2;
            case "/logout" -> askLogout();
            case "/accounts" -> app.showAccounts(null);
            case "/quit", "/q" -> app.quit();
            default -> app.error(m().get("tui.unknownCommand", name));
        }
    }

    private void changeRole(List<String> args) {
        if (args.size() != 2) {
            app.error(m().get("tui.usage", "/role " + m().get("tui.arg.role")));
            return;
        }
        String role = null;
        for (String known : Roles.ALL) {
            if (known.equalsIgnoreCase(args.get(1)) || roleName(m(), known).equalsIgnoreCase(args.get(1))) {
                role = known;
            }
        }
        if (role == null) {
            app.error(m().get("tui.unknownRole", args.get(1)));
            return;
        }
        app.when(messenger.setRole(args.get(0), role),
                changed -> app.info(m().get("tui.roleSet", changed.username(), roleName(m(), changed.role()))),
                failure -> app.error(m().error(failure)));
    }

    String memberAdded(String user, ChatSummary group) {
        return m().get("tui.memberAdded", user, title(group), String.join(", ", group.members()));
    }

    private boolean mayStartChats() {
        if (Roles.canStartChats(messenger.role())) {
            return true;
        }
        app.error(m().get("tui.guestNoChats"));
        return false;
    }

    private void newDirectChat() {
        if (mayStartChats()) {
            app.open(new UserPicker(app, this, null));
        }
    }

    private void newGroup() {
        if (mayStartChats()) {
            app.open(new GroupDialog(app, this));
        }
    }

    private void addMember() {
        ChatSummary chat = activeSummary();
        if (chat == null || !ChatKinds.GROUP.equals(chat.kind())) {
            app.error(m().get("screen.addOnlyGroups"));
        } else if (!Roles.canManageGroup(messenger.role(), messenger.username().equalsIgnoreCase(chat.owner()))) {
            app.error(m().get("screen.addNotAllowed"));
        } else {
            app.open(new UserPicker(app, this, chat));
        }
    }

    private void people() {
        if (Roles.canStartChats(messenger.role())) {
            app.open(new PeopleDialog(app, this));
        } else {
            app.error(m().get("people.guestsOnly"));
        }
    }

    private void askLogout() {
        app.open(new ConfirmDialog(app, m().get("settings.logout"),
                m().get("settings.accountLine", messenger.username(), messenger.server()) + "\n\n" + m().get("settings.logoutHint"),
                m().get("settings.logout"), app::logout));
    }

    /** Ctrl+R: connect now when offline, otherwise send the failed messages of this chat again. */
    private void retry() {
        if (messenger.state() != State.ONLINE) {
            messenger.reconnectNow();
            app.info(m().get("state.connecting"));
            return;
        }
        List<Line> failed = failed();
        if (failed.isEmpty()) {
            messenger.reconnectNow();
            app.info(m().get("state.connecting"));
        }
        for (Line line : failed) {
            messenger.retry(line.localId());
        }
    }

    /** Ctrl+K: removes the failed messages of this chat without sending them. */
    private void dismissFailed() {
        for (Line line : failed()) {
            messenger.dismiss(line.localId());
        }
    }

    private List<Line> failed() {
        List<Line> failed = new ArrayList<>();
        if (activeChat != null) {
            for (Line line : messenger.conversation(activeChat).lines()) {
                if (line.delivery() == Delivery.FAILED) {
                    failed.add(line);
                }
            }
        }
        return failed;
    }

    // --- hints -----------------------------------------------------------------------------------------

    @Override
    List<Hint> hints() {
        Messages m = m();
        List<Hint> hints = new ArrayList<>();
        if (messenger.state() == State.OFFLINE) {
            hints.add(new Hint("Ctrl+R", m.get("screen.hint.reconnect")));
        } else if (!failed().isEmpty()) {
            hints.add(new Hint("Ctrl+R", m.get("screen.hint.retry")));
            hints.add(new Hint("Ctrl+K", m.get("screen.hint.dismiss")));
        }
        // The order is the priority: in a narrow terminal the later ones are left out first,
        // except the last two (help and quit), which ScreenClient always keeps.
        hints.add(new Hint("Tab", m.get("screen.hint.panel")));
        Hint secondary = null;
        switch (focus) {
            case CHATS -> {
                hints.add(new Hint("↑/↓", m.get("screen.hint.choose")));
                hints.add(new Hint("Enter", m.get("screen.hint.open")));
            }
            case HISTORY -> {
                hints.add(new Hint("↑/↓ PgUp/PgDn", m.get("screen.hint.scroll")));
                secondary = new Hint("End", m.get("screen.hint.newest"));
            }
            case INPUT -> {
                hints.add(new Hint("Enter", m.get("screen.hint.send")));
                secondary = new Hint("↑/↓", m.get("screen.hint.scroll"));
            }
        }
        hints.add(new Hint("Ctrl+N", m.get("screen.hint.newChat")));
        hints.add(new Hint("Ctrl+L", m.get("screen.hint.logout")));
        hints.add(new Hint("F3", m.get("screen.hint.accounts")));
        if (secondary != null) {
            hints.add(secondary);
        }
        hints.add(new Hint("Ctrl+G", m.get("screen.hint.newGroup")));
        hints.add(new Hint("F1", m.get("screen.hint.help")));
        hints.add(new Hint("Esc", m.get("screen.hint.quit")));
        return hints;
    }

    // --- texts shared with the dialogs ----------------------------------------------------------------

    /** The sign of a chat's kind: # general chat, @ direct chat, ◆ group. */
    static String icon(ChatSummary chat) {
        if (ChatKinds.GENERAL.equals(chat.kind())) {
            return "#";
        }
        return ChatKinds.DIRECT.equals(chat.kind()) ? "@" : "◆";
    }

    static String title(ChatSummary chat) {
        return Cells.oneLine(chat.title());
    }

    /** "3 members: alice, bob, carol", "direct chat". */
    static String describe(Messages m, ChatSummary chat) {
        if (ChatKinds.DIRECT.equals(chat.kind())) {
            return m.get("chat.direct");
        }
        String count = m.plural("members", chat.memberCount());
        return chat.members().isEmpty() ? count : count + ": " + Cells.oneLine(String.join(", ", chat.members()));
    }

    static String roleName(Messages m, String role) {
        return role != null && m.has("role." + role) ? m.get("role." + role) : String.valueOf(role);
    }

    private static String shortTime(Instant instant) {
        ZonedDateTime local = instant.atZone(ZoneId.systemDefault());
        return (local.toLocalDate().equals(LocalDate.now()) ? TIME : DATE).format(local);
    }

    private static int indexOf(List<ChatSummary> chats, Long chatId) {
        if (chatId == null) {
            return -1;
        }
        for (int i = 0; i < chats.size(); i++) {
            if (chats.get(i).id() == chatId) {
                return i;
            }
        }
        return -1;
    }
}
