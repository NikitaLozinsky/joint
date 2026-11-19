package org.milk13.joint.client.tui.screen;

import com.googlecode.lanterna.input.KeyStroke;
import com.googlecode.lanterna.input.KeyType;
import java.util.ArrayList;
import java.util.List;
import org.milk13.joint.client.core.JointApi;
import org.milk13.joint.client.jvm.ClientStore.Profile;

/**
 * The saved accounts, "server · user": Enter continues one without the password, Del removes one,
 * the buttons below log in with another account on the same server or choose another server.
 * Shown at the start when there are several accounts, and from the chats with F3.
 */
final class AccountsView extends View {

    private static final int LIST = 0;
    private static final int CONTINUE = 1;
    private static final int REMOVE = 2;
    private static final int OTHER_ACCOUNT = 3;
    private static final int OTHER_SERVER = 4;
    private static final int PARTS = 5;

    private List<Profile> accounts;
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
        int height = 8 + subtitle.size() + Math.max(1, accounts.size());
        int y = StartScreen.logo(c, rows, height);
        height = Math.min(height, rows - y);
        c.box(x, y, width, height, Paint.ACCENT);
        StartScreen.version(c, rows, y + height, m().buildVersion());
        c.label(x, y, width, m().get("accounts.title"), Paint.ACCENT.bold());
        int row = y + 1;
        for (String line : subtitle) {
            c.text(left, row++, line, Paint.MUTED);
        }
        row++;
        int bottom = y + height - 1;
        int listEnd = bottom - 4;
        // Scrolled so that the chosen account is always visible.
        int visible = Math.max(1, listEnd - row);
        int first = Math.max(0, Math.min(selected - visible + 1, accounts.size() - visible));
        for (int i = first; i < accounts.size() && row < listEnd; i++, row++) {
            Profile profile = accounts.get(i);
            boolean current = i == selected;
            Paint paint = current && focus == LIST ? Paint.TEXT.reverse() : Paint.TEXT;
            if (current && focus == LIST) {
                c.fill(left, row, room, 1, paint);
            }
            String note = profile.usable() ? profile.address().typed() : m().get("accounts.needsPassword");
            int noteWidth = Math.min(Cells.width(note), room / 2);
            String line = m().get("accounts.row", Cells.oneLine(profile.server().name()), Cells.oneLine(profile.username()));
            c.text(left, row, (current ? "▸ " : "  ") + Cells.fit(line, room - noteWidth - 4), paint);
            c.textRight(left + room, row, Cells.fit(note, noteWidth),
                    current && focus == LIST ? paint : profile.usable() ? Paint.MUTED : Paint.WARNING);
        }
        if (accounts.isEmpty()) {
            c.text(left, row++, Cells.fit(m().get("accounts.none"), room), Paint.MUTED);
        }
        row = Math.max(row + 1, bottom - 3);
        int bx = left;
        bx = button(c, bx, row, m().get("accounts.continue"), focus == CONTINUE) + 2;
        bx = button(c, bx, row, m().get("accounts.remove"), focus == REMOVE) + 2;
        bx = button(c, bx, row, m().get("accounts.otherAccount"), focus == OTHER_ACCOUNT) + 2;
        button(c, bx, row, m().get("accounts.otherServer"), focus == OTHER_SERVER);
        if (notice != null) {
            c.text(left, bottom - 1, Cells.fit(notice, room), Paint.OK);
        }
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

    /** Forgets the account here and, if the server answers, ends its session there (in the background). */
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
        selected = Math.min(selected, Math.max(0, accounts.size() - 1));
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
