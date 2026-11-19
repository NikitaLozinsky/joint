package org.milk13.joint.client.tui.screen;

import com.googlecode.lanterna.input.KeyStroke;
import com.googlecode.lanterna.input.KeyType;
import java.io.IOException;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import org.milk13.joint.client.core.ApiException;
import org.milk13.joint.client.core.JointApi;
import org.milk13.joint.client.core.ServerAddress;
import org.milk13.joint.client.core.ServerDiscovery;
import org.milk13.joint.client.jvm.ClientStore.SavedServer;
import org.milk13.joint.protocol.ProtocolConstants;
import org.milk13.joint.protocol.api.ServerInfo;

/**
 * Choosing a server: an address field, the servers found in the local network (mDNS) and the
 * servers used before. The address is checked ({@code GET /api/server}) before the login.
 */
final class ServerView extends View {

    private static final Duration DISCOVERY_TIMEOUT = Duration.ofSeconds(3);

    /** A server of the list. */
    private record Entry(ServerAddress address, boolean found) {
    }

    /** What is wrong with a server, in the user's language. */
    private static final class ServerProblem extends Exception {
        ServerProblem(String message) {
            super(message);
        }
    }

    private final LineEditor address = new LineEditor(false);
    private List<ServerAddress> found = List.of();
    private boolean searching;
    private String searchNote;
    /** -1: the address field; otherwise an entry of the list. */
    private int selected = -1;
    private String problem;
    private String checking;
    /** Whether F3 leads to saved accounts (read once: the hints are asked for at every frame). */
    private final boolean hasAccounts;

    ServerView(ScreenClient app, boolean searchNow) {
        super(app);
        hasAccounts = !app.store().accounts().isEmpty();
        if (searchNow) {
            search();
        }
    }

    private void search() {
        searching = true;
        searchNote = null;
        app.background(() -> new ServerDiscovery().search(DISCOVERY_TIMEOUT), result -> {
            searching = false;
            found = result.servers();
            if (found.isEmpty()) {
                searchNote = m().get("screen.noneFound");
            }
        }, failure -> {
            searching = false;
            searchNote = m().get("server.searchFailed", describe(failure));
        });
    }

    private List<Entry> entries() {
        List<Entry> entries = new ArrayList<>();
        for (ServerAddress server : found) {
            entries.add(new Entry(server, true));
        }
        for (SavedServer recent : app.store().servers()) {
            boolean listed = entries.stream().anyMatch(entry -> ScreenClient.same(entry.address(), recent.address()));
            if (!listed) {
                entries.add(new Entry(recent.address(), false));
            }
        }
        return entries;
    }

    /** Checks that the address is a Joint server of this protocol version, then shows the login. */
    void connect(ServerAddress server) {
        checking = server.authority();
        problem = null;
        app.background(() -> check(server), checked -> {
            checking = null;
            app.showLogin(checked, null, null);
        }, failure -> {
            checking = null;
            problem = failure instanceof ServerProblem ? failure.getMessage() : describe(failure);
        });
    }

    private ServerAddress check(ServerAddress server) throws ServerProblem, InterruptedException {
        try {
            ServerInfo info = new JointApi(app.transport(), server, null).serverInfo();
            if (info.protocolVersion() != ProtocolConstants.PROTOCOL_VERSION) {
                throw new ServerProblem(m().get("server.version", server.authority(), info.protocolVersion(),
                        ProtocolConstants.PROTOCOL_VERSION));
            }
            return server.withName(info.name());
        } catch (ApiException e) {
            throw new ServerProblem(m().get("server.notJoint", server.authority()));
        } catch (IOException e) {
            throw new ServerProblem(m().get("server.unreachable", server.authority(), describe(e)));
        }
    }

    @Override
    void render(Canvas c, int rows) {
        int width = Math.min(76, c.width() - 4);
        int x = (c.width() - width) / 2;
        int y = StartScreen.logo(c, rows, 24);
        List<Entry> entries = entries();
        int height = Math.min(rows - y, 14 + Math.max(1, entries.size()));
        c.box(x, y, width, height, Paint.ACCENT);
        StartScreen.version(c, rows, y + height, m().buildVersion());
        c.label(x, y, width, m().get("server.title"), Paint.ACCENT.bold());
        int left = x + 2;
        int room = width - 4;
        int row = y + 1;
        for (String line : Cells.wrap(m().get("server.subtitle"), room)) {
            c.text(left, row++, line, Paint.MUTED);
        }
        row++;
        Dialog.drawField(c, left, row++, room, m().get("tui.address"), address, selected == -1, false, m().get("server.addressPrompt"));
        row++;
        c.text(left, row, m().get("server.list"), Paint.TEXT.bold());
        if (searching) {
            c.textRight(left + room, row, m().get("server.searching"), Paint.WARNING);
        }
        row++;
        int bottom = y + height - 1;
        int listEnd = bottom - 2;
        for (int i = 0; i < entries.size() && row < listEnd; i++, row++) {
            Entry entry = entries.get(i);
            boolean current = i == selected;
            Paint paint = current ? Paint.TEXT.reverse() : Paint.TEXT;
            if (current) {
                c.fill(left, row, room, 1, paint);
            }
            String note = entry.found() ? m().get("server.found") : m().get("server.usedBefore");
            int noteWidth = Math.min(Cells.width(note), room / 2);
            c.text(left, row, (current ? "▸ " : "  ") + Cells.fit(Cells.oneLine(entry.address().toString()), room - noteWidth - 4), paint);
            c.textRight(left + room, row, Cells.fit(note, noteWidth), current ? paint : Paint.MUTED);
        }
        if (entries.isEmpty() && row < listEnd) {
            c.text(left, row++, Cells.fit(searching ? m().get("server.searching") : m().get("screen.noServers"), room), Paint.MUTED);
        }
        if (searchNote != null) {
            for (String line : Cells.wrap(searchNote, room)) {
                if (row >= listEnd) {
                    break;
                }
                c.text(left, row++, line, Paint.MUTED);
            }
        }
        if (checking != null) {
            c.text(left, bottom - 1, Cells.fit(m().get("server.checking", checking), room), Paint.WARNING);
        } else if (problem != null) {
            c.text(left, bottom - 1, Cells.fit(problem, room), Paint.ERROR);
        }
    }

    @Override
    void key(KeyStroke key, boolean more) {
        if (checking != null) {
            if (Keys.plain(key, KeyType.Escape)) {
                app.quit();
            }
            return;
        }
        List<Entry> entries = entries();
        if (Keys.plain(key, KeyType.Escape)) {
            app.quit();
        } else if (Keys.plain(key, KeyType.F3) && hasAccounts) {
            app.showAccounts(null);
        } else if (Keys.plain(key, KeyType.F5)) {
            search();
        } else if (Keys.plain(key, KeyType.ArrowUp)) {
            selected = Math.max(-1, selected - 1);
        } else if (Keys.plain(key, KeyType.ArrowDown)) {
            selected = Math.min(entries.size() - 1, selected + 1);
        } else if (Keys.plain(key, KeyType.Tab) || Keys.plain(key, KeyType.ReverseTab)) {
            selected = selected == -1 && !entries.isEmpty() ? 0 : -1;
        } else if (key.getKeyType() == KeyType.Enter) {
            if (selected >= 0 && selected < entries.size()) {
                connect(entries.get(selected).address());
            } else if (!address.text().isBlank()) {
                try {
                    connect(ServerAddress.parse(address.text()));
                } catch (IllegalArgumentException e) {
                    problem = m().get("server.badAddress", address.text().strip());
                }
            } else if (!entries.isEmpty()) {
                selected = 0;
            }
        } else {
            selected = -1;
            Dialog.edit(address, key);
        }
    }

    @Override
    List<Hint> hints() {
        List<Hint> hints = new ArrayList<>(List.of(new Hint("Enter", m().get("server.connect")),
                new Hint("↑/↓", m().get("screen.hint.choose")), new Hint("F5", m().get("server.searchAgain"))));
        if (hasAccounts) {
            hints.add(new Hint("F3", m().get("screen.hint.accounts")));
        }
        hints.add(new Hint("F2", m().get("screen.hint.language")));
        hints.add(new Hint("Esc", m().get("screen.hint.quit")));
        return hints;
    }

    private static String describe(Throwable failure) {
        return failure.getMessage() != null ? failure.getMessage() : failure.getClass().getSimpleName();
    }
}
