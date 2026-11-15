package org.milk13.joint.client.tui;

import java.io.BufferedReader;
import java.io.Console;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.Charset;

/**
 * Line-based terminal input and output. Uses the system console when there is one (so that
 * passwords are not shown while typing); otherwise, for example when input is piped or the
 * client runs under {@code ./gradlew run}, it reads plain lines from standard input.
 */
final class Terminal {

    private final Console console;
    private final BufferedReader reader;

    private Terminal(Console console, BufferedReader reader) {
        this.console = console;
        this.reader = reader;
    }

    static Terminal create() {
        Console console = System.console();
        if (console != null) {
            return new Terminal(console, null);
        }
        return new Terminal(null, new BufferedReader(new InputStreamReader(System.in, Charset.defaultCharset())));
    }

    /** Reads one line; returns {@code null} at the end of input (Ctrl+D, Ctrl+Z on Windows). */
    String readLine(String prompt) throws IOException {
        if (console != null) {
            return console.readLine("%s", prompt);
        }
        print(prompt);
        return reader.readLine();
    }

    /**
     * Reads a password without echo when possible; returns {@code null} at the end of input.
     *
     * @param visibleNote added to the prompt when the input cannot be hidden (no real terminal)
     */
    String readPassword(String prompt, String visibleNote) throws IOException {
        if (console != null) {
            char[] password = console.readPassword("%s", prompt);
            return password == null ? null : new String(password);
        }
        return readLine(prompt + visibleNote + " ");
    }

    /** Prints a whole line; safe to call from several threads. */
    synchronized void println(String line) {
        System.out.println(line);
    }

    private synchronized void print(String text) {
        System.out.print(text);
        System.out.flush();
    }
}
