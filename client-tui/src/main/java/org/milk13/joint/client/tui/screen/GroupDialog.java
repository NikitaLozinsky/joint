package org.milk13.joint.client.tui.screen;

import com.googlecode.lanterna.input.KeyStroke;
import com.googlecode.lanterna.input.KeyType;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import org.milk13.joint.protocol.ProtocolConstants;
import org.milk13.joint.protocol.api.UserSummary;

/**
 * A new group (Ctrl+G): its name, and the users to put in it. Tab moves between the name and
 * the list; in the list Space marks a user and typing filters; Enter creates the group.
 */
final class GroupDialog extends Dialog {

    private final ChatView chats;
    private final LineEditor name = new LineEditor(false);
    private final LineEditor filter = new LineEditor(false);
    private final Set<String> chosen = new LinkedHashSet<>();
    private List<UserSummary> users;
    private boolean inList;
    private int selected;
    private int top;
    private String problem;
    private boolean busy;

    GroupDialog(ScreenClient app, ChatView chats) {
        super(app);
        this.chats = chats;
        app.when(chats.messenger().users(""), list -> users = list, failure -> problem = m().error(failure));
    }

    private List<UserSummary> shown() {
        List<UserSummary> shown = new ArrayList<>();
        if (users != null) {
            String part = filter.text().strip().toLowerCase();
            for (UserSummary user : users) {
                if (user.username().toLowerCase().contains(part)) {
                    shown.add(user);
                }
            }
        }
        return shown;
    }

    @Override
    void render(Canvas c, int rows) {
        int listed = users == null ? 1 : Math.max(1, shown().size());
        Area area = frame(c, rows, 64, Math.min(26, 9 + Math.min(listed, 14)), m().get("group.title"));
        int y = area.y();
        field(c, area.x(), y++, area.width(), m().get("group.name") + ":", name, !inList, false, null);
        y++;
        String members = m().get("group.members") + " (" + chosen.size() + ")";
        c.text(area.x(), y, members, inList ? Paint.ACCENT.bold() : Paint.TEXT);
        if (inList || !filter.isEmpty()) {
            c.textRight(area.x() + area.width(), y, Cells.fit(m().get("users.search") + ": " + filter.text(), area.width() / 2),
                    Paint.MUTED);
        }
        y++;
        if (!chosen.isEmpty()) {
            c.text(area.x(), y, Cells.fit(String.join(", ", chosen), area.width()), Paint.MUTED);
        }
        y++;
        int listRows = area.bottom() - y - 1;
        List<UserSummary> shown = shown();
        selected = Math.max(0, Math.min(selected, shown.size() - 1));
        if (users == null) {
            c.text(area.x(), y, Cells.fit(problem != null ? problem : m().get("users.loading"), area.width()),
                    problem != null ? Paint.ERROR : Paint.MUTED);
        } else if (shown.isEmpty()) {
            c.text(area.x(), y, Cells.fit(users.isEmpty() ? m().get("users.none") : m().get("users.noMatch"), area.width()), Paint.MUTED);
        } else {
            if (selected < top) {
                top = selected;
            }
            if (selected >= top + listRows) {
                top = selected - listRows + 1;
            }
            for (int i = 0; i < listRows && top + i < shown.size(); i++) {
                UserSummary user = shown.get(top + i);
                boolean current = inList && top + i == selected;
                Paint paint = current ? Paint.TEXT.reverse() : Paint.TEXT;
                if (current) {
                    c.fill(area.x(), y + i, area.width(), 1, paint);
                }
                String mark = chosen.contains(user.username()) ? "[x] " : "[ ] ";
                c.text(area.x(), y + i, mark + Cells.fit(Cells.oneLine(user.username()), area.width() - 4), paint);
            }
        }
        if (problem != null && users != null) {
            c.text(area.x(), area.bottom() - 1, Cells.fit(problem, area.width()), Paint.ERROR);
        } else if (busy) {
            c.text(area.x(), area.bottom() - 1, Cells.fit(m().get("login.wait"), area.width()), Paint.MUTED);
        }
    }

    @Override
    void handle(KeyStroke key, boolean more) {
        if (busy) {
            return;
        }
        if (Keys.plain(key, KeyType.Tab) || Keys.plain(key, KeyType.ReverseTab)) {
            inList = !inList;
        } else if (key.getKeyType() == KeyType.Enter) {
            create();
        } else if (!inList) {
            if (Keys.plain(key, KeyType.ArrowDown)) {
                inList = true;
            } else {
                edit(name, key);
            }
        } else {
            List<UserSummary> shown = shown();
            if (Keys.plain(key, KeyType.ArrowUp)) {
                if (selected == 0) {
                    inList = false;
                } else {
                    selected--;
                }
            } else if (Keys.plain(key, KeyType.ArrowDown)) {
                selected = Math.min(Math.max(0, shown.size() - 1), selected + 1);
            } else if (Keys.typed(key) && key.getCharacter() == ' ') {
                if (!shown.isEmpty()) {
                    String user = shown.get(Math.min(selected, shown.size() - 1)).username();
                    if (!chosen.remove(user)) {
                        chosen.add(user);
                    }
                }
            } else if (edit(filter, key)) {
                selected = 0;
                top = 0;
            }
        }
    }

    private void create() {
        String title = name.text().strip();
        if (title.isEmpty() || title.length() > ProtocolConstants.MAX_GROUP_TITLE_LENGTH) {
            problem = m().get("group.nameRequired", ProtocolConstants.MAX_GROUP_TITLE_LENGTH);
            inList = false;
            return;
        }
        busy = true;
        problem = null;
        app.when(chats.messenger().createGroup(title, new ArrayList<>(chosen)), group -> {
            app.close(this);
            chats.opened(group);
        }, failure -> {
            busy = false;
            problem = m().error(failure);
        });
    }

    @Override
    List<Hint> hints() {
        if (inList) {
            return hints(new Hint("Space", m().get("screen.hint.mark")), new Hint("↑/↓", m().get("screen.hint.choose")),
                    new Hint("Tab", m().get("screen.hint.name")), new Hint("Enter", m().get("screen.hint.create")), escape());
        }
        return hints(new Hint("Tab", m().get("screen.hint.members")), new Hint("Enter", m().get("screen.hint.create")), escape());
    }
}
