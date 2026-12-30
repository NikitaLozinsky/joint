package org.milk13.joint.client.tui.screen;

import com.googlecode.lanterna.input.KeyStroke;
import com.googlecode.lanterna.input.KeyType;
import java.io.IOException;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import org.milk13.joint.client.core.ApiException;
import org.milk13.joint.client.core.DiscoveredServer;
import org.milk13.joint.client.core.ProbeResult.Decision;
import org.milk13.joint.client.core.ServerAddress;
import org.milk13.joint.client.core.ServerDiscovery;
import org.milk13.joint.client.jvm.ClientStore.SavedServer;
import org.milk13.joint.client.jvm.ServerTrustCheck;
import org.milk13.joint.protocol.ProtocolConstants;

/** Live nearby spaces and saved addresses; manual entry is always available at the bottom. */
final class ServerView extends View {
    private static final Duration DISCOVERY_TIMEOUT = Duration.ofSeconds(3);
    private record Entry(ServerAddress address, DiscoveredServer discovery, boolean known) { }
    private static final class ServerProblem extends Exception {
        ServerProblem(String message) { super(message); }
    }

    private final LineEditor address = new LineEditor(false);
    private List<DiscoveredServer> found = List.of();
    private List<SavedServer> recents;
    private boolean searching;
    private boolean subnetScan;
    private boolean attempted;
    private long started;
    private String searchNote;
    private ServerDiscovery.Result latest;
    private java.util.concurrent.Future<?> searchTask;
    private int generation;
    private int selected = -1;
    private String problem;
    private String checking;
    private final boolean hasAccounts;

    ServerView(ScreenClient app, boolean searchNow) {
        super(app);
        recents = app.store().servers();
        hasAccounts = !app.store().accounts().isEmpty();
        subnetScan = app.store().settings().subnetScan();
        if (searchNow) search(false);
    }

    private void search(boolean thorough) {
        closed();
        int request = generation;
        searching = true;
        attempted = true;
        started = System.nanoTime();
        searchNote = null;
        latest = null;
        found = List.of();
        selected = -1;
        recents = app.store().servers();
        subnetScan = app.store().settings().subnetScan();
        boolean scan = subnetScan;
        searchTask = app.background(() -> app.discovery().search(DISCOVERY_TIMEOUT, scan, thorough,
                result -> app.post(() -> { if (request == generation) received(result); })), result -> {
            if (request != generation) return;
            searching = false;
            received(result);
            if (found.isEmpty()) searchNote = m().get("screen.noServers");
        }, failure -> {
            if (request != generation) return;
            searching = false;
            searchNote = m().get("server.searchFailed", describe(failure));
        });
    }

    private void received(ServerDiscovery.Result result) {
        List<Entry> before = entries();
        ServerAddress chosen = selected < 0 || selected >= before.size() ? null : before.get(selected).address();
        latest = result;
        found = result.servers();
        selected = -1;
        if (chosen != null) {
            List<Entry> after = entries();
            for (int i = 0; i < after.size(); i++) {
                if (after.get(i).address().sameServer(chosen)) { selected = i; break; }
            }
        }
    }

    @Override void closed() {
        generation++;
        if (searchTask != null) searchTask.cancel(true);
    }

    private boolean rescueAvailable() {
        return attempted && found.isEmpty() && System.nanoTime() - started >= Duration.ofSeconds(3).toNanos();
    }

    private String explanation() {
        return m().discoverySummary(latest, subnetScan) + "\n\n"
                + m().get("discovery.technical") + "\n" + (latest == null ? searchNote == null ? "" : searchNote : latest.describe());
    }

    private List<Entry> entries() {
        List<Entry> entries = new ArrayList<>();
        for (DiscoveredServer server : found) entries.add(new Entry(server.address(), server,
                recents.stream().anyMatch(recent -> recent.address().sameServer(server.address()))));
        for (SavedServer recent : recents) {
            if (entries.stream().noneMatch(entry -> entry.address().sameServer(recent.address())))
                entries.add(new Entry(recent.address(), null, true));
        }
        return entries;
    }

    void connect(ServerAddress server) {
        runProbe(server.authority(), () -> ServerTrustCheck.evaluate(app.store(), server));
    }

    private void connectManual(String rawInput, ServerAddress parsed) {
        runProbe(parsed.authority(), () -> ServerTrustCheck.evaluate(app.store(), rawInput));
    }

    private void runProbe(String authority, java.util.concurrent.Callable<ServerTrustCheck.Evaluation> probeTask) {
        checking = authority;
        problem = null;
        app.background(probeTask::call, eval -> {
            checking = null;
            if (eval.decision() == Decision.UNREACHABLE) {
                String failure = eval.probe().failure();
                problem = ApiException.class.getSimpleName().equals(failure)
                        ? m().get("server.notJoint", authority)
                        : m().get("server.unreachable", authority, failure == null ? "" : failure);
                return;
            }
            if (eval.protocolMismatch()) {
                problem = m().get("server.version", authority, eval.probe().info().protocolVersion(),
                        ProtocolConstants.PROTOCOL_VERSION);
                return;
            }
            if (!eval.requiresPrompt()) {
                app.showLogin(eval.resolved(), null, null);
            } else {
                app.open(new TrustDialog(app, eval, () -> {
                    try {
                        ServerAddress accepted = ServerTrustCheck.accept(app.store(), eval);
                        app.showLogin(accepted, null, null);
                    } catch (RuntimeException e) {
                        problem = describe(e);
                    }
                }));
            }
        }, failure -> {
            checking = null;
            problem = failure instanceof ServerProblem ? failure.getMessage() : describe(failure);
        });
    }

    @Override void render(Canvas c, int rows) {
        int width = Math.min(76, c.width() - 4);
        int x = (c.width() - width) / 2;
        List<Entry> entries = entries();
        int desired = 12 + 2 * Math.max(1, entries.size());
        int y = StartScreen.logo(c, rows, Math.min(24, desired));
        int height = Math.min(rows - y, desired);
        int bottom = y + height - 1;
        c.box(x, y, width, height, Paint.ACCENT);
        StartScreen.version(c, rows, y + height, m().buildVersion());
        c.label(x, y, width, m().get("server.title"), Paint.ACCENT.bold());
        int left = x + 2, room = width - 4, row = y + 1;
        if (height >= 17) {
            List<String> subtitle = Cells.wrap(m().get("server.subtitle"), room);
            for (int i = 0; i < Math.min(2, subtitle.size()); i++) c.text(left, row++, subtitle.get(i), Paint.MUTED);
        }
        c.text(left, row++, Cells.fit(m().get(searching ? "server.searching" : "server.list"), room), Paint.ACCENT);
        int listEnd = bottom - 4;
        int visible = Math.max(1, (listEnd - row) / 2);
        int first = Math.max(0, selected - visible + 1);
        for (int i = first; i < entries.size() && row + 1 < listEnd; i++) {
            Entry entry = entries.get(i);
            boolean current = i == selected;
            Paint paint = current ? Paint.TEXT.reverse() : Paint.TEXT;
            if (current) c.fill(left, row, room, 2, paint);
            String name = entry.address().name() + (entry.known() ? " · " + m().get("server.usedBefore") : "")
                    + " · " + entry.address().authority();
            c.text(left, row++, Cells.fit((current ? "▸ " : "  ") + Cells.oneLine(name), room), paint);
            String mode = entry.discovery() == null ? null : entry.discovery().registration();
            c.text(left + 2, row++, Cells.fit(m().get(entry.address().secure() ? "discovery.tls" : "discovery.plain")
                    + " · " + m().discoveryRegistration(mode), room - 2), current ? paint : Paint.MUTED);
        }
        if (entries.isEmpty() && row < listEnd)
            c.text(left, row++, Cells.fit(searchNote == null ? m().get("screen.noServers") : searchNote, room), Paint.MUTED);
        if (rescueAvailable() && row < listEnd)
            c.text(left, row, Cells.fit("F7 " + m().get("discovery.why"), room), Paint.KEY);
        boolean scan = subnetScan;
        c.text(left, bottom - 3, Cells.fit("F8 " + (scan ? "[ ] " : "[x] ") + m().get("discovery.disableScan"), room), Paint.MUTED);
        Dialog.drawField(c, left, bottom - 2, room, m().get("tui.address"), address, selected == -1, false, m().get("server.addressPrompt"));
        if (checking != null) c.text(left, bottom - 1, Cells.fit(m().get("server.checking", checking), room), Paint.WARNING);
        else if (problem != null) c.text(left, bottom - 1, Cells.fit(problem, room), Paint.ERROR);
        else if (rescueAvailable()) c.text(left, bottom - 1, Cells.fit("F6 " + m().get(scan ? "discovery.thorough" : "discovery.scanOffShort"), room), Paint.KEY);
        else c.text(left, bottom - 1, Cells.fit("F7 " + m().get("discovery.why"), room), Paint.KEY);
    }

    @Override void key(KeyStroke key, boolean more) {
        if (checking != null) {
            if (Keys.plain(key, KeyType.Escape)) app.quit();
            return;
        }
        List<Entry> entries = entries();
        if (Keys.plain(key, KeyType.Escape)) app.quit();
        else if (Keys.plain(key, KeyType.F3) && hasAccounts) app.showAccounts(null);
        else if (Keys.plain(key, KeyType.F5)) search(false);
        else if (Keys.plain(key, KeyType.F6) && rescueAvailable() && subnetScan) search(true);
        else if (Keys.plain(key, KeyType.F7)) app.open(new DiscoveryDetails(app, this::explanation));
        else if (Keys.plain(key, KeyType.F8)) {
            app.store().saveSettings(app.store().settings().withSubnetScan(!subnetScan));
            search(false);
        } else if (Keys.plain(key, KeyType.ArrowUp)) selected = Math.max(-1, selected - 1);
        else if (Keys.plain(key, KeyType.ArrowDown)) selected = Math.min(entries.size() - 1, selected + 1);
        else if (Keys.plain(key, KeyType.Tab) || Keys.plain(key, KeyType.ReverseTab)) selected = selected == -1 && !entries.isEmpty() ? 0 : -1;
        else if (key.getKeyType() == KeyType.Enter) {
            if (selected >= 0 && selected < entries.size()) connect(entries.get(selected).address());
            else if (!address.text().isBlank()) {
                String raw = address.text().strip();
                try { connectManual(raw, ServerAddress.parse(raw)); }
                catch (IllegalArgumentException e) { problem = m().get("server.badAddress", raw); }
            } else if (!entries.isEmpty()) selected = 0;
        } else { selected = -1; Dialog.edit(address, key); }
    }

    @Override List<Hint> hints() {
        List<Hint> hints = new ArrayList<>(List.of(new Hint("Enter", m().get("server.connect")), new Hint("↑/↓", m().get("screen.hint.choose"))));
        if (rescueAvailable()) {
            hints.add(new Hint("F6", m().get("discovery.thorough")));
        }
        hints.add(new Hint("F7", m().get("discovery.why")));
        hints.add(new Hint("F5", m().get("server.searchAgain")));
        hints.add(new Hint("F8", m().get("discovery.scanShort")));
        if (hasAccounts) hints.add(new Hint("F3", m().get("screen.hint.accounts")));
        hints.add(new Hint("F2", m().get("screen.hint.language")));
        hints.add(new Hint("Esc", m().get("screen.hint.quit")));
        return hints;
    }

    private static String describe(Throwable failure) {
        return failure.getMessage() != null ? failure.getMessage() : failure.getClass().getSimpleName();
    }

    /** Scrollable, human explanation first; technical diagnostics below it. */
    private static final class DiscoveryDetails extends Dialog {
        private final java.util.function.Supplier<String> text;
        private int first;
        DiscoveryDetails(ScreenClient app, java.util.function.Supplier<String> text) { super(app); this.text = text; }
        @Override void render(Canvas c, int rows) {
            int width = Math.min(82, c.width() - 4);
            List<String> lines = new ArrayList<>();
            for (String line : text.get().split("\n", -1)) {
                if (line.isEmpty()) lines.add("");
                else lines.addAll(Cells.wrap(Cells.oneLine(line), width - 4));
            }
            Area area = frame(c, rows, width, lines.size() + 2, m().get("discovery.why"));
            first = Math.max(0, Math.min(first, lines.size() - area.height()));
            for (int i = 0; i < area.height() && first + i < lines.size(); i++)
                c.text(area.x(), area.y() + i, lines.get(first + i), Paint.TEXT, area.width());
        }
        @Override void handle(KeyStroke key, boolean more) {
            switch (key.getKeyType()) {
                case ArrowUp -> first = Math.max(0, first - 1);
                case ArrowDown -> first++;
                case PageUp -> first = Math.max(0, first - 10);
                case PageDown -> first += 10;
                case Enter, F7 -> app.close(this);
                default -> { }
            }
        }
        @Override List<Hint> hints() { return hints(new Hint("↑/↓", m().get("screen.hint.scroll")), new Hint("Enter", m().get("screen.hint.close")), escape()); }
    }
}
