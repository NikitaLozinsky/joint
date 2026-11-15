package org.milk13.joint.client.tui.screen;

import com.googlecode.lanterna.input.KeyStroke;
import com.googlecode.lanterna.input.KeyType;
import java.util.ArrayList;
import java.util.List;
import org.milk13.joint.protocol.Roles;
import org.milk13.joint.protocol.api.ChatSummary;
import org.milk13.joint.protocol.api.UserSummary;

/**
 * Choose a user of the server: for a new direct chat (Ctrl+N), or to add to the open group
 * (Ctrl+A). Typing filters the list, ↑/↓ choose, Enter opens the chat or adds the user.
 */
final class UserPicker extends Dialog {

    private final ChatView chats;
    /** The group to add a member to; {@code null} for a new direct chat. */
    private final ChatSummary group;
    private final LineEditor filter = new LineEditor(false);
    private List<UserSummary> users;
    private String problem;
    private boolean busy;
    private int selected;
    private int top;

    UserPicker(ScreenClient app, ChatView chats, ChatSummary group) {
        super(app);
        this.chats = chats;
        this.group = group;
        app.when(chats.messenger().users(""), list -> users = list, failure -> problem = m().error(failure));
    }

    /** The users that match the filter (and, when adding, are not in the group yet). */
    private List<UserSummary> shown() {
        List<UserSummary> shown = new ArrayList<>();
        if (users == null) {
            return shown;
        }
        String part = filter.text().strip().toLowerCase();
        for (UserSummary user : users) {
            boolean member = group != null && group.members().stream().anyMatch(name -> name.equalsIgnoreCase(user.username()));
            if (!member && user.username().toLowerCase().contains(part)) {
                shown.add(user);
            }
        }
        return shown;
    }

    @Override
    void render(Canvas c, int rows) {
        String title = group == null ? m().get("users.title") : m().get("members.add.title");
        int listed = users == null ? 1 : Math.max(1, shown().size());
        Area area = frame(c, rows, 64, Math.min(24, 9 + Math.min(listed, 14)), title);
        int y = area.y();
        String subtitle = group == null ? m().get("users.subtitle") : m().get("members.add.subtitle", ChatView.title(group));
        for (String line : Cells.wrap(subtitle, area.width())) {
            c.text(area.x(), y++, line, Paint.MUTED);
        }
        y++;
        field(c, area.x(), y++, area.width(), m().get("users.search") + ":", filter, true, false, null);
        y++;
        int listRows = area.bottom() - y - 1;
        List<UserSummary> shown = shown();
        selected = Math.max(0, Math.min(selected, shown.size() - 1));
        if (users == null) {
            c.text(area.x(), y, Cells.fit(problem != null ? problem : m().get("users.loading"), area.width()),
                    problem != null ? Paint.ERROR : Paint.MUTED);
        } else if (shown.isEmpty()) {
            String note = users.isEmpty() ? m().get("users.none")
                    : group != null && filter.isEmpty() ? m().get("members.add.none") : m().get("users.noMatch");
            c.text(area.x(), y, Cells.fit(note, area.width()), Paint.MUTED);
        } else {
            if (selected < top) {
                top = selected;
            }
            if (selected >= top + listRows) {
                top = selected - listRows + 1;
            }
            for (int i = 0; i < listRows && top + i < shown.size(); i++) {
                UserSummary user = shown.get(top + i);
                boolean current = top + i == selected;
                Paint paint = current ? Paint.TEXT.reverse() : Paint.TEXT;
                if (current) {
                    c.fill(area.x(), y + i, area.width(), 1, paint);
                }
                c.text(area.x(), y + i, (current ? "▸ " : "  ") + Cells.fit(Cells.oneLine(user.username()), area.width() - 20), paint);
                if (!Roles.MEMBER.equals(user.role())) {
                    c.textRight(area.x() + area.width(), y + i, ChatView.roleName(m(), user.role()), current ? paint : Paint.MUTED);
                }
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
        List<UserSummary> shown = shown();
        if (Keys.plain(key, KeyType.ArrowUp)) {
            selected = Math.max(0, selected - 1);
        } else if (Keys.plain(key, KeyType.ArrowDown)) {
            selected = Math.min(Math.max(0, shown.size() - 1), selected + 1);
        } else if (key.getKeyType() == KeyType.Enter) {
            if (!shown.isEmpty()) {
                choose(shown.get(Math.min(selected, shown.size() - 1)));
            }
        } else if (edit(filter, key)) {
            selected = 0;
            top = 0;
        }
    }

    private void choose(UserSummary user) {
        busy = true;
        problem = null;
        if (group == null) {
            app.when(chats.messenger().openDirect(user.username()), chat -> {
                app.close(this);
                chats.opened(chat);
            }, this::failed);
        } else {
            app.when(chats.messenger().addMember(group.id(), user.username()), updated -> {
                app.close(this);
                app.info(chats.memberAdded(user.username(), updated));
            }, this::failed);
        }
    }

    private void failed(Throwable failure) {
        busy = false;
        problem = m().error(failure);
    }

    @Override
    List<Hint> hints() {
        return hints(new Hint("↑/↓", m().get("screen.hint.choose")),
                new Hint("Enter", m().get(group == null ? "screen.hint.open" : "screen.hint.add")),
                new Hint(m().get("screen.hint.typeKey"), m().get("screen.hint.filter")), escape());
    }
}
