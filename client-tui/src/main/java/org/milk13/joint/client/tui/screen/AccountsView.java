package org.milk13.joint.client.tui.screen;

import com.googlecode.lanterna.input.KeyStroke;
import com.googlecode.lanterna.input.KeyType;
import java.util.ArrayList;
import java.util.List;
import org.milk13.joint.client.core.JointApi;
import org.milk13.joint.client.jvm.ClientStore.Profile;

/**
 * The saved accounts, "user · server": Enter continues one without the password, Del removes one,
 * the buttons below log in with another account on the same server or choose another server.
 * Shown at the start when there are several accounts, and from the chats with F3.
 *
 * <p>In a narrow terminal the buttons wrap onto more rows, the address is left out and the user
 * name keeps its room before the server name.
 */
final class AccountsView extends View {

    private static final int LIST = 0;
    private static final int CONTINUE = 1;
    private static final int REMOVE = 2;
    private static final int OTHER_ACCOUNT = 3;
    private static final int OTHER_SERVER = 4;
    private static final int PARTS = 5;
    /** Below this inner width the address is not shown in the list. */
    private static final int ADDRESS_ROOM = 56;

    private List<Profile> accounts;
    /** The chosen account; -1 after removing one, so that a second Del removes nothing. */
    private int selected;
    private int focus = LIST;
    private String notice;

    /** @param notice what just happened (logged out, removed), or {@code null} */
    AccountsView(ScreenClient app, String notice) {
        super(app);
        this.notice = notice;
        accounts = app.store().accounts();
    }

    @Override
    void render(Canvas c, int rows) {
        int width = Math.min(76, c.width() - 4);
        int x = (c.width() - width) / 2;
        int left = x + 2;
        int room = width - 4;
        List<String> subtitle = Cells.wrap(m().get("accounts.subtitle"), room);
        List<List<String>> buttonRows = buttonRows(room);
        int listRows = Math.max(1, accounts.size());
        int fixed = 2 + 1 + buttonRows.size() + (notice != null ? 1 : 0); // frame, gap, buttons, notice
        int wanted = fixed + subtitle.size() + 1 + listRows;
        int y = StartScreen.logo(c, rows, wanted);
        int height = Math.min(wanted, rows - y);
        // Not enough rows: the subtitle goes first, then the list scrolls.
        boolean showSubtitle = height >= fixed + subtitle.size() + 1 + Math.min(listRows, 2);
        c.box(x, y, width, height, Paint.ACCENT);
        StartScreen.version(c, rows, y + height, m().buildVersion());
        c.label(x, y, width, m().get("accounts.title"), Paint.ACCENT.bold());
        int bottom = y + height - 1;
        int row = y + 1;
        if (showSubtitle) {
            for (String line : subtitle) {
                c.text(left, row++, line, Paint.MUTED);
            }
            row++;
        }
        int buttonsTop = bottom - (notice != null ? 1 : 0) - buttonRows.size();
        int listEnd = Math.max(row + 1, buttonsTop - 1);
        int visible = Math.max(1, listEnd - row);
        int focusRow = Math.max(selected, 0);
        int first = Math.max(0, Math.min(focusRow - visible + 1, accounts.size() - visible));
        for (int i = first; i < accounts.size() && row < listEnd; i++, row++) {
            drawAccount(c, left, row, room, accounts.get(i), i == selected);
        }
        if (accounts.isEmpty() && row < listEnd) {
            c.text(left, row, Cells.fit(m().get("accounts.none"), room), Paint.MUTED);
        }
        int buttonRow = Math.max(buttonsTop, y + 1);
        int index = CONTINUE;
        for (List<String> labels : buttonRows) {
            int bx = left;
            for (String label : labels) {
                if (buttonRow < bottom) {
                    bx = button(c, bx, buttonRow, label, focus == index) + 2;
                }
                index++;
            }
            buttonRow++;
        }
        if (notice != null && bottom - 1 > y) {
            c.text(left, bottom - 1, Cells.fit(notice, room), Paint.OK);
        }
    }

    /** One account: the marker, the user name (kept whole as long as possible), the server, the address or a note. */
    private void drawAccount(Canvas c, int left, int row, int room, Profile profile, boolean current) {
        boolean highlighted = current && focus == LIST;
        Paint paint = highlighted ? Paint.TEXT.reverse() : Paint.TEXT;
        if (highlighted) {
            c.fill(left, row, room, 1, paint);
        }
        String note = !profile.usable() ? m().get("accounts.needsPassword")
                : room >= ADDRESS_ROOM ? profile.address().typed() : "";
        int noteWidth = Math.min(Cells.width(note), room / 3);
        int textRoom = room - 2 - (noteWidth > 0 ? noteWidth + 1 : 0);
        String name = Cells.oneLine(profile.username());
        String server = Cells.oneLine(profile.server().name());
        String shownName = Cells.fit(name, textRoom);
        int x = c.text(left, row, current ? "▸ " : "  ", paint);
        x = c.text(x, row, shownName, highlighted ? paint : Paint.TEXT.bold());
        int rest = textRoom - Cells.width(shownName) - 3;
        if (rest >= 3) {
            c.text(x, row, " · " + Cells.fit(server, rest), highlighted ? paint : Paint.MUTED);
        }
        if (noteWidth > 0) {
            c.textRight(left + room, row, Cells.fit(note, noteWidth),
                    highlighted ? paint : profile.usable() ? Paint.MUTED : Paint.WARNING);
        }
    }

    /** The button labels in rows that fit {@code room} cells. */
    private List<List<String>> buttonRows(int room) {
        List<String> labels = List.of(m().get("accounts.continue"), m().get("accounts.remove"),
                m().get("accounts.otherAccount"), m().get("accounts.otherServer"));
        List<List<String>> rows = new ArrayList<>();
        List<String> current = new ArrayList<>();
        int used = 0;
        for (String label : labels) {
            int needed = Cells.width(label) + 4 + (current.isEmpty() ? 0 : 2);
            if (!current.isEmpty() && used + needed > room) {
                rows.add(current);
                current = new ArrayList<>();
                used = 0;
                needed = Cells.width(label) + 4;
            }
            current.add(label);
            used += needed;
        }
        rows.add(current);
        return rows;
    }

    private static int button(Canvas c, int x, int y, String label, boolean focused) {
        return c.text(x, y, "[ " + label + " ]", focused ? Paint.ACCENT.bold().reverse() : Paint.ACCENT);
    }

    @Override
    void key(KeyStroke key, boolean more) {
        if (Keys.plain(key, KeyType.Escape)) {
            app.quit();
        } else if (Keys.plain(key, KeyType.Tab)) {
            focus = (focus + 1) % PARTS;
        } else if (Keys.plain(key, KeyType.ReverseTab)) {
            focus = (focus + PARTS - 1) % PARTS;
        } else if (focus == LIST && Keys.plain(key, KeyType.ArrowUp)) {
            selected = Math.max(0, selected - 1);
        } else if (focus == LIST && Keys.plain(key, KeyType.ArrowDown)) {
            selected = Math.min(accounts.size() - 1, selected + 1);
        } else if (focus != LIST && Keys.plain(key, KeyType.ArrowRight)) {
            focus = Math.min(OTHER_SERVER, focus + 1);
        } else if (focus != LIST && Keys.plain(key, KeyType.ArrowLeft)) {
            focus = Math.max(CONTINUE, focus - 1);
        } else if (Keys.plain(key, KeyType.Delete)) {
            remove();
        } else if (key.getKeyType() == KeyType.Enter) {
            switch (focus) {
                case LIST, CONTINUE -> {
                    Profile profile = chosen();
                    if (profile != null) {
                        app.continueWith(profile);
                    }
                }
                case REMOVE -> remove();
                case OTHER_ACCOUNT -> {
                    Profile profile = chosen();
                    if (profile != null) {
                        app.showLogin(profile.address(), null, null);
                    }
                }
                default -> app.showServers();
            }
        }
    }

    private Profile chosen() {
        return selected >= 0 && selected < accounts.size() ? accounts.get(selected) : null;
    }

    /**
     * Forgets the chosen account here and, if the server answers, ends its session there (in the
     * background). Afterwards nothing is chosen: ↑/↓ choose the next account to act on.
     */
    private void remove() {
        Profile profile = chosen();
        if (profile == null) {
            return;
        }
        app.store().removeAccount(profile);
        if (profile.token() != null) {
            app.background(() -> {
                new JointApi(app.transport(), profile.address(), profile.token()).logout();
                return null;
            }, done -> { }, failure -> { });
        }
        accounts = app.store().accounts();
        selected = -1;
        notice = m().get("accounts.removed", m().get("accounts.row", profile.server().name(), profile.username()));
        if (accounts.isEmpty()) {
            app.showServers();
        }
    }

    @Override
    List<Hint> hints() {
        List<Hint> hints = new ArrayList<>();
        String enter = switch (focus) {
            case REMOVE -> m().get("screen.hint.remove");
            case OTHER_ACCOUNT -> m().get("screen.hint.otherAccount");
            case OTHER_SERVER -> m().get("screen.hint.otherServer");
            default -> m().get("accounts.continue");
        };
        hints.add(new Hint("Enter", enter));
        hints.add(new Hint("↑/↓", m().get("screen.hint.choose")));
        hints.add(new Hint("Del", m().get("screen.hint.remove")));
        hints.add(new Hint("Tab", m().get("screen.hint.next")));
        hints.add(new Hint("F2", m().get("screen.hint.language")));
        hints.add(new Hint("Esc", m().get("screen.hint.quit")));
        return hints;
    }
}
