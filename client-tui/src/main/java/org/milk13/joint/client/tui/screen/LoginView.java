package org.milk13.joint.client.tui.screen;

import com.googlecode.lanterna.input.KeyStroke;
import com.googlecode.lanterna.input.KeyType;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import org.milk13.joint.client.core.ApiException;
import org.milk13.joint.client.core.AuthClient;
import org.milk13.joint.client.core.ServerAddress;
import org.milk13.joint.protocol.api.AuthResponse;

/**
 * Logging in or registering on a chosen server. The account (never the password) is saved, so
 * that the next start opens the chats at once and F3 in the chats can switch back to it.
 */
final class LoginView extends View {

    private static final int USER = 0;
    private static final int PASSWORD = 1;
    private static final int LOG_IN = 2;
    private static final int REGISTER = 3;
    private static final int OTHER_SERVER = 4;
    private static final int PARTS = 5;

    private final ServerAddress server;
    private final LineEditor username = new LineEditor(false);
    private final LineEditor password = new LineEditor(false);
    private int focus = USER;
    private String notice;
    private String problem;
    private boolean busy;
    /** Whether F3 leads to saved accounts (read once: the hints are asked for at every frame). */
    private final boolean hasAccounts;

    /**
     * @param knownUser the user name to fill in (a saved account whose session has ended), or {@code null}
     * @param notice    why the login is shown again (session ended, logged out), or {@code null}
     */
    LoginView(ScreenClient app, ServerAddress server, String knownUser, String notice) {
        super(app);
        this.server = server;
        this.notice = notice;
        this.hasAccounts = !app.store().accounts().isEmpty();
        if (knownUser != null) {
            username.set(knownUser);
            focus = PASSWORD;
        }
    }

    @Override
    void render(Canvas c, int rows) {
        int width = Math.min(72, c.width() - 4);
        int x = (c.width() - width) / 2;
        int left = x + 2;
        int room = width - 4;
        List<String> hint = Cells.wrap(m().get("login.hint"), room);
        List<String> warning = server.secure() ? List.of() : Cells.wrap(m().get("login.unencrypted"), room);
        int height = 12 + hint.size() + warning.size();
        int y = StartScreen.logo(c, rows, height);
        height = Math.min(height, rows - y);
        c.box(x, y, width, height, Paint.ACCENT);
        StartScreen.version(c, rows, y + height, m().buildVersion());
        c.label(x, y, width, m().get("login.title"), Paint.ACCENT.bold());
        int row = y + 1;
        c.text(left, row++, Cells.fit(m().get("tui.server", Cells.oneLine(server.toString())), room), Paint.TEXT);
        row++;
        int labels = Math.max(Cells.width(m().get("login.username")), Cells.width(m().get("login.password"))) + 1;
        Dialog.drawField(c, left, row++, room, Cells.padRight(m().get("login.username") + ":", labels), username,
                focus == USER, false, m().get("login.usernameRule"));
        Dialog.drawField(c, left, row++, room, Cells.padRight(m().get("login.password") + ":", labels), password,
                focus == PASSWORD, true, m().get("login.passwordRule"));
        row++;
        int bx = left;
        bx = button(c, bx, row, m().get("login.logIn"), focus == LOG_IN) + 2;
        bx = button(c, bx, row, m().get("login.register"), focus == REGISTER) + 2;
        button(c, bx, row, m().get("login.otherServer"), focus == OTHER_SERVER);
        row += 2;
        if (busy) {
            c.text(left, row, Cells.fit(m().get("login.wait"), room), Paint.WARNING);
        } else if (problem != null) {
            c.text(left, row, Cells.fit(problem, room), Paint.ERROR);
        } else if (notice != null) {
            c.text(left, row, Cells.fit(notice, room), Paint.WARNING);
        }
        row += 2;
        for (String line : hint) {
            c.text(left, row++, line, Paint.MUTED);
        }
        for (String line : warning) {
            c.text(left, row++, line, Paint.WARNING);
        }
    }

    private static int button(Canvas c, int x, int y, String label, boolean focused) {
        return c.text(x, y, "[ " + label + " ]", focused ? Paint.ACCENT.bold().reverse() : Paint.ACCENT);
    }

    @Override
    void key(KeyStroke key, boolean more) {
        if (Keys.plain(key, KeyType.Escape)) {
            app.quit();
            return;
        }
        if (busy) {
            return;
        }
        if (Keys.plain(key, KeyType.F3) && hasAccounts) {
            app.showAccounts(null);
        } else if (Keys.plain(key, KeyType.Tab) || (focus < LOG_IN && Keys.plain(key, KeyType.ArrowDown))) {
            focus = (focus + 1) % PARTS;
        } else if (Keys.plain(key, KeyType.ReverseTab) || (focus <= LOG_IN && Keys.plain(key, KeyType.ArrowUp))) {
            focus = (focus + PARTS - 1) % PARTS;
        } else if (focus >= LOG_IN && Keys.plain(key, KeyType.ArrowRight)) {
            focus = Math.min(OTHER_SERVER, focus + 1);
        } else if (focus >= LOG_IN && Keys.plain(key, KeyType.ArrowLeft)) {
            focus = Math.max(LOG_IN, focus - 1);
        } else if (key.getKeyType() == KeyType.Enter) {
            switch (focus) {
                case USER -> focus = PASSWORD;
                case PASSWORD, LOG_IN -> submit(false);
                case REGISTER -> submit(true);
                default -> app.showServers();
            }
        } else if (focus == USER) {
            Dialog.edit(username, key);
        } else if (focus == PASSWORD) {
            Dialog.edit(password, key);
        }
    }

    private void submit(boolean register) {
        String name = username.text().strip();
        String secret = password.text();
        if (name.isEmpty() || secret.isEmpty()) {
            problem = m().get("login.empty");
            focus = name.isEmpty() ? USER : PASSWORD;
            return;
        }
        busy = true;
        problem = null;
        notice = null;
        AuthClient auth = new AuthClient(app.transport(), server);
        app.background(() -> register ? auth.register(name, secret) : auth.login(name, secret), this::loggedIn, failure -> {
            busy = false;
            if (failure instanceof ApiException) {
                problem = m().error(failure);
            } else if (failure instanceof IOException) {
                problem = m().get("server.unreachable", server.authority(),
                        failure.getMessage() != null ? failure.getMessage() : failure.getClass().getSimpleName());
            } else {
                problem = m().error(failure);
            }
        });
    }

    private void loggedIn(AuthResponse response) {
        password.clear();
        app.loggedIn(server, response);
    }

    @Override
    List<Hint> hints() {
        String enter = switch (focus) {
            case REGISTER -> m().get("login.register");
            case OTHER_SERVER -> m().get("login.otherServer");
            case USER -> m().get("screen.hint.next");
            default -> m().get("login.logIn");
        };
        List<Hint> hints = new ArrayList<>(List.of(new Hint("Tab", m().get("screen.hint.next")), new Hint("Enter", enter)));
        if (hasAccounts) {
            hints.add(new Hint("F3", m().get("screen.hint.accounts")));
        }
        hints.add(new Hint("F2", m().get("screen.hint.language")));
        hints.add(new Hint("Esc", m().get("screen.hint.quit")));
        return hints;
    }
}
