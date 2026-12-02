package org.milk13.joint.client.tui.screen;

import com.googlecode.lanterna.TerminalSize;
import com.googlecode.lanterna.TextCharacter;
import com.googlecode.lanterna.input.KeyStroke;
import com.googlecode.lanterna.input.KeyType;
import com.googlecode.lanterna.terminal.virtual.DefaultVirtualTerminal;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import org.milk13.joint.client.core.ServerAddress;
import org.milk13.joint.client.jvm.ClientStore;
import org.milk13.joint.client.texts.Messages;

/**
 * The full-screen client on Lanterna's virtual terminal: the test presses keys and reads the
 * characters on the screen, exactly as the client drew them (with the same cell widths as a
 * real terminal). Screens can be saved as text to {@code build/reports/tui-screens/}.
 */
final class VirtualScreen implements AutoCloseable {

    /** Where the client is drawn and read in a position: {@code column} counts cells. */
    record Position(int row, int column) {
    }

    private static final Path SAVED = Path.of("build", "reports", "tui-screens");
    private static final Duration TIMEOUT = Duration.ofSeconds(30);

    private final DefaultVirtualTerminal terminal;
    private final ScreenClient client;
    private final Thread thread;
    private volatile Throwable failure;

    private VirtualScreen(Path configDir, String language, ServerAddress server, int columns, int rows) throws IOException {
        // UI fixtures must never select a real LAN server and register test accounts there.
        this(configDir, language, server, columns, rows,
                (timeout, subnetScan, thorough, progress) -> org.milk13.joint.client.jvm.ControlledDiscovery.report());
    }

    private VirtualScreen(Path configDir, String language, ServerAddress server, int columns, int rows,
                          org.milk13.joint.client.core.DiscoverySearch discovery) throws IOException {
        this.terminal = new DefaultVirtualTerminal(new TerminalSize(columns, rows));
        this.client = new ScreenClient(terminal, new ClientStore(configDir), Messages.forChoice(language), false, discovery);
        this.thread = new Thread(() -> {
            try {
                client.run(server);
            } catch (Throwable e) {
                failure = e;
            }
        }, "screen-client");
        thread.setDaemon(true);
        thread.start();
    }

    /** A client on a terminal of 110 x 32 characters. */
    static VirtualScreen start(Path configDir, String language, ServerAddress server) throws IOException {
        return new VirtualScreen(configDir, language, server, 110, 32);
    }

    static VirtualScreen discovery(Path configDir, String language,
                                   org.milk13.joint.client.core.DiscoverySearch discovery) throws IOException {
        return new VirtualScreen(configDir, language, null, 110, 32, discovery);
    }

    ScreenClient client() {
        return client;
    }

    // --- keys -------------------------------------------------------------------------------

    void type(String text) {
        text.codePoints().forEach(cp -> {
            for (char c : Character.toChars(cp)) {
                terminal.addInput(new KeyStroke(c, false, false));
            }
        });
    }

    /** Any key, for example Shift+Enter as the kitty keyboard protocol reports it. */
    void press(KeyStroke key) {
        terminal.addInput(key);
    }

    void press(KeyType type) {
        terminal.addInput(new KeyStroke(type));
    }

    void press(KeyType type, int times) {
        for (int i = 0; i < times; i++) {
            press(type);
        }
    }

    void ctrl(char letter) {
        terminal.addInput(new KeyStroke(letter, true, false));
    }

    void ctrl(KeyType type) {
        terminal.addInput(new KeyStroke(type, true, false));
    }

    void resize(int columns, int rows) {
        terminal.setTerminalSize(new TerminalSize(columns, rows));
    }

    // --- reading the screen ---------------------------------------------------------------------

    /** The rows of the screen as text; a wide character is one character of the string. */
    List<String> lines() {
        TerminalSize size = terminal.getTerminalSize();
        List<String> lines = new ArrayList<>();
        for (int row = 0; row < size.getRows(); row++) {
            StringBuilder line = new StringBuilder();
            for (int column = 0; column < size.getColumns(); column++) {
                TextCharacter character = terminal.getCharacter(column, row);
                line.append(character.getCharacterString());
                if (character.isDoubleWidth()) {
                    column++; // the second cell holds no character of its own
                }
            }
            lines.add(line.toString());
        }
        return lines;
    }

    String text() {
        return String.join("\n", lines());
    }

    /** The last two rows, joined: the key hints, or a note (a long note takes two rows). */
    String bottomLine() {
        List<String> lines = lines();
        return lines.get(lines.size() - 2).strip() + " " + lines.get(lines.size() - 1).strip();
    }

    /** Where a text is on the screen, searching from the given cell column of each row; {@code null} if nowhere. */
    Position find(String text, int fromColumn) {
        List<String> lines = lines();
        for (int row = 0; row < lines.size(); row++) {
            String line = lines.get(row);
            String right = Dialog.dropCells(line, fromColumn);
            int index = right.indexOf(text);
            if (index >= 0) {
                return new Position(row, Cells.width(line) - Cells.width(right) + Cells.width(right.substring(0, index)));
            }
        }
        return null;
    }

    /** The part of a row from the given cell column to the end. */
    String right(int row, int fromColumn) {
        return Dialog.dropCells(lines().get(row), fromColumn);
    }

    /** The rows from the given cell column to the end, as one text (for example the chat area). */
    String region(int fromColumn) {
        StringBuilder out = new StringBuilder();
        for (String line : lines()) {
            out.append(Dialog.dropCells(line, fromColumn)).append('\n');
        }
        return out.toString();
    }

    void waitFor(String text) throws InterruptedException {
        waitUntil(screen -> screen.contains(text), "'" + text + "' on the screen");
    }

    void waitUntilGone(String text) throws InterruptedException {
        waitUntil(screen -> !screen.contains(text), "'" + text + "' gone from the screen");
    }

    void waitUntil(Predicate<String> condition, String what) throws InterruptedException {
        long deadline = System.nanoTime() + TIMEOUT.toNanos();
        while (!condition.test(text())) {
            if (failure != null) {
                throw new AssertionError("The client failed while waiting for " + what, failure);
            }
            if (System.nanoTime() > deadline) {
                throw new AssertionError("Waited in vain for " + what + ". The screen:\n" + text());
            }
            Thread.sleep(40);
        }
    }

    /** Saves the screen as text, for the test report and for looking at it. */
    void save(String name) throws IOException {
        Files.createDirectories(SAVED);
        Files.writeString(SAVED.resolve(name + ".txt"), text() + "\n", StandardCharsets.UTF_8);
    }

    /** Waits until the client has ended (the user left); {@code false} if it is still running. */
    boolean ended(Duration timeout) throws InterruptedException {
        thread.join(timeout.toMillis());
        if (failure != null) {
            throw new AssertionError("The client failed", failure);
        }
        return !thread.isAlive();
    }

    @Override
    public void close() {
        if (thread.isAlive()) {
            client.post(client::quit);
            try {
                thread.join(10_000);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
    }
}
