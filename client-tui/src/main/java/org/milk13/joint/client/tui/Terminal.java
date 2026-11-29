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
 *
 * <p>Everything printed goes through {@link #safe}: messages, names and titles come from other
 * users and must not be able to control the terminal with escape sequences.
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
        System.out.println(safe(line));
    }

    private synchronized void print(String text) {
        System.out.print(safe(text));
        System.out.flush();
    }

    /**
     * A text without terminal control: control characters (ESC, BEL, the C1 controls, ...)
     * except line breaks and tabs become U+FFFD, and the invisible characters that reorder the
     * text around them (U+202A-U+202E, U+2066-U+2069) are left out.
     */
    static String safe(String text) {
        if (text == null) {
            return "null";
        }
        StringBuilder out = null;
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            boolean control = Character.isISOControl(c) && c != '\n' && c != '\t';
            boolean reorders = (c >= '\u202A' && c <= '\u202E') || (c >= '\u2066' && c <= '\u2069');
            if (control || reorders) {
                if (out == null) {
                    out = new StringBuilder(text.length()).append(text, 0, i);
                }
                if (control) {
                    out.append('\uFFFD');
                }
            } else if (out != null) {
                out.append(c);
            }
        }
        return out == null ? text : out.toString();
    }
}
