package org.milk13.joint.client.tui.screen;

import com.googlecode.lanterna.input.KeyStroke;
import com.googlecode.lanterna.input.KeyType;
import java.util.ArrayList;
import java.util.List;
import org.milk13.joint.protocol.Roles;
import org.milk13.joint.protocol.api.UserSummary;

/**
 * The people of the server and their roles (Ctrl+P). The owner and the administrators choose a
 * user and press Enter to give another role; the list offers exactly the roles they may give
 * ({@link Roles#assignable}), and the server checks the change again.
 */
final class PeopleDialog extends Dialog {

    private final ChatView chats;
    private final LineEditor filter = new LineEditor(false);
    private List<UserSummary> users;
    private int selected;
    private int top;
    /** The roles offered for the selected user; {@code null} while no choice is open. */
    private List<String> roleChoice;
    private int roleSelected;
    private String problem;
    private boolean busy;

    PeopleDialog(ScreenClient app, ChatView chats) {
        super(app);
        this.chats = chats;
        app.when(chats.messenger().users(""), list -> users = new ArrayList<>(list), failure -> problem = m().error(failure));
    }

    private String myRole() {
        return chats.messenger().role();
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
        Area area = frame(c, rows, 72, Math.min(28, 13 + Roles.ALL.size() + Math.min(listed, 12)), m().get("people.title"));
        int y = area.y();
        String me = Cells.oneLine(chats.messenger().username()) + " · " + m().get("people.you") + " · "
                + ChatView.roleName(m(), myRole());
        c.text(area.x(), y++, Cells.fit(me, area.width()), Paint.TEXT.bold());
        field(c, area.x(), y++, area.width(), m().get("users.search") + ":", filter, roleChoice == null, false, null);
        y++;
        // The legend of the roles takes the last rows, if there is room for it.
        int legendRows = area.height() >= 14 ? Roles.ALL.size() + 1 : 0;
        int listRows = area.bottom() - y - 1 - legendRows;
        List<UserSummary> shown = shown();
        selected = Math.max(0, Math.min(selected, shown.size() - 1));
        if (users == null) {
            c.text(area.x(), y, Cells.fit(problem != null ? problem : m().get("users.loading"), area.width()),
                    problem != null ? Paint.ERROR : Paint.MUTED);
        } else if (shown.isEmpty()) {
            c.text(area.x(), y, Cells.fit(users.isEmpty() ? m().get("people.none") : m().get("users.noMatch"), area.width()), Paint.MUTED);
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
                c.text(area.x(), y + i, (current ? "▸ " : "  ") + Cells.fit(Cells.oneLine(user.username()), area.width() - 22), paint);
                boolean changeable = !Roles.assignable(myRole(), user.role()).isEmpty();
                String role = ChatView.roleName(m(), user.role()) + (changeable ? " ▾" : "");
                c.textRight(area.x() + area.width(), y + i, role, current ? paint : changeable ? Paint.ACCENT : Paint.MUTED);
            }
            if (roleChoice != null) {
                drawRoleChoice(c, area, y + selected - top, shown.get(selected));
            }
        }
        if (legendRows > 0) {
            int ly = area.bottom() - legendRows;
            for (String role : Roles.ALL) {
                String line = ChatView.roleName(m(), role) + " — " + m().get("role.about." + role);
                c.text(area.x(), ly++, Cells.fit(line, area.width()), Paint.MUTED);
            }
        }
        if (problem != null && users != null) {
            c.text(area.x(), area.bottom() - 1, Cells.fit(problem, area.width()), Paint.ERROR);
        } else if (busy) {
            c.text(area.x(), area.bottom() - 1, Cells.fit(m().get("login.wait"), area.width()), Paint.MUTED);
        }
    }

    /** A small frame under the selected user with the roles that may be given. */
    private void drawRoleChoice(Canvas c, Area area, int row, UserSummary user) {
        int width = 0;
        for (String role : roleChoice) {
            width = Math.max(width, Cells.width(ChatView.roleName(m(), role)));
        }
        String title = m().get("people.roleFor", Cells.oneLine(user.username()));
        width = Math.min(area.width(), Math.max(width + 6, Cells.width(title) + 6));
        int height = roleChoice.size() + 2;
        int x = area.x() + area.width() - width;
        int y = Math.min(row + 1, area.bottom() - height);
        c.fill(x, y, width, height, Paint.TEXT);
        c.box(x, y, width, height, Paint.ACCENT);
        c.label(x, y, width, title, Paint.ACCENT);
        for (int i = 0; i < roleChoice.size(); i++) {
            boolean current = i == roleSelected;
            Paint paint = current ? Paint.TEXT.reverse() : Paint.TEXT;
            if (current) {
                c.fill(x + 1, y + 1 + i, width - 2, 1, paint);
            }
            c.text(x + 2, y + 1 + i, Cells.fit(ChatView.roleName(m(), roleChoice.get(i)), width - 4), paint);
        }
    }

    @Override
    void handle(KeyStroke key, boolean more) {
        if (busy) {
            return;
        }
        List<UserSummary> shown = shown();
        if (roleChoice != null) {
            if (Keys.plain(key, KeyType.ArrowUp)) {
                roleSelected = Math.max(0, roleSelected - 1);
            } else if (Keys.plain(key, KeyType.ArrowDown)) {
                roleSelected = Math.min(roleChoice.size() - 1, roleSelected + 1);
            } else if (key.getKeyType() == KeyType.Enter && !shown.isEmpty()) {
                give(shown.get(selected), roleChoice.get(roleSelected));
            } else if (Keys.plain(key, KeyType.Backspace) || Keys.plain(key, KeyType.ArrowLeft)) {
                roleChoice = null;
            }
            return;
        }
        if (Keys.plain(key, KeyType.ArrowUp)) {
            selected = Math.max(0, selected - 1);
        } else if (Keys.plain(key, KeyType.ArrowDown)) {
            selected = Math.min(Math.max(0, shown.size() - 1), selected + 1);
        } else if (key.getKeyType() == KeyType.Enter) {
            if (!shown.isEmpty()) {
                List<String> offered = Roles.assignable(myRole(), shown.get(selected).role());
                if (offered.isEmpty()) {
                    problem = m().get("screen.roleNotChangeable");
                } else {
                    roleChoice = offered;
                    roleSelected = 0;
                    problem = null;
                }
            }
        } else if (edit(filter, key)) {
            selected = 0;
            top = 0;
        }
    }

    private void give(UserSummary user, String role) {
        busy = true;
        problem = null;
        app.when(chats.messenger().setRole(user.username(), role), changed -> {
            busy = false;
            roleChoice = null;
            users.replaceAll(known -> known.username().equalsIgnoreCase(changed.username()) ? changed : known);
            app.info(m().get("people.roleSet", changed.username(), ChatView.roleName(m(), changed.role())));
        }, failure -> {
            busy = false;
            roleChoice = null;
            problem = m().error(failure);
        });
    }

    /** Esc closes the choice of roles first, then the dialog. */
    @Override
    boolean back() {
        if (roleChoice == null) {
            return false;
        }
        roleChoice = null;
        return true;
    }

    @Override
    List<Hint> hints() {
        if (roleChoice != null) {
            return hints(new Hint("↑/↓", m().get("screen.hint.choose")), new Hint("Enter", m().get("screen.hint.give")),
                    new Hint("←", m().get("screen.hint.back")), escape());
        }
        boolean staff = Roles.isStaff(myRole());
        if (staff) {
            return hints(new Hint("↑/↓", m().get("screen.hint.choose")), new Hint("Enter", m().get("screen.hint.changeRole")),
                    new Hint(m().get("screen.hint.typeKey"), m().get("screen.hint.filter")), escape());
        }
        return hints(new Hint("↑/↓", m().get("screen.hint.choose")),
                new Hint(m().get("screen.hint.typeKey"), m().get("screen.hint.filter")), escape());
    }
}
