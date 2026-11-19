package org.milk13.joint.client.tui.screen;

import java.text.BreakIterator;
import java.util.ArrayList;
import java.util.List;

/**
 * The text of an input field and its cursor. The cursor always stands between two grapheme
 * clusters, so an emoji or a letter with an accent is deleted as a whole. A text may have line
 * breaks (pasted text, Shift+Enter, Alt+Enter); on the screen it is wrapped to the width of the field.
 */
final class LineEditor {

    /** How a text is shown in a field: its rows, and the row and column of the cursor. */
    record Layout(List<String> rows, int cursorRow, int cursorColumn) {
    }

    private final StringBuilder text = new StringBuilder();
    private final boolean multiLine;
    private int cursor;

    /** @param multiLine whether line breaks may be typed (a message) or not (a name, an address) */
    LineEditor(boolean multiLine) {
        this.multiLine = multiLine;
    }

    String text() {
        return text.toString();
    }

    boolean isEmpty() {
        return text.length() == 0;
    }

    /** Length in Java characters, as the server counts the length of a message. */
    int length() {
        return text.length();
    }

    void set(String value) {
        text.setLength(0);
        text.append(value == null ? "" : value);
        cursor = text.length();
    }

    void clear() {
        set("");
    }

    /** Inserts typed or pasted text at the cursor; control characters are left out. */
    void insert(String typed) {
        StringBuilder clean = new StringBuilder(typed.length());
        for (int i = 0; i < typed.length(); i++) {
            char c = typed.charAt(i);
            if (c == '\n' && multiLine) {
                clean.append('\n');
            } else if (c == '\t') {
                clean.append(' ');
            } else if (!Character.isISOControl(c)) {
                clean.append(c);
            }
        }
        text.insert(cursor, clean);
        cursor += clean.length();
    }

    void newLine() {
        if (multiLine) {
            insert("\n");
        }
    }

    void backspace() {
        if (cursor > 0) {
            int start = previousBoundary(cursor);
            text.delete(start, cursor);
            cursor = start;
        }
    }

    void delete() {
        if (cursor < text.length()) {
            text.delete(cursor, nextBoundary(cursor));
        }
    }

    void left() {
        cursor = previousBoundary(cursor);
    }

    void right() {
        cursor = nextBoundary(cursor);
    }

    /** To the start of the current line of the text. */
    void home() {
        int lineStart = text.lastIndexOf("\n", cursor - 1);
        cursor = lineStart < 0 ? 0 : lineStart + 1;
    }

    /** To the end of the current line of the text. */
    void end() {
        int lineEnd = text.indexOf("\n", cursor);
        cursor = lineEnd < 0 ? text.length() : lineEnd;
    }

    /** Ctrl+Left: to the start of the word before the cursor. */
    void wordLeft() {
        int i = cursor;
        while (i > 0 && Character.isWhitespace(text.charAt(i - 1))) {
            i--;
        }
        while (i > 0 && !Character.isWhitespace(text.charAt(i - 1))) {
            i--;
        }
        cursor = i;
    }

    /** Ctrl+Right: to the end of the word after the cursor. */
    void wordRight() {
        int i = cursor;
        while (i < text.length() && Character.isWhitespace(text.charAt(i))) {
            i++;
        }
        while (i < text.length() && !Character.isWhitespace(text.charAt(i))) {
            i++;
        }
        cursor = i;
    }

    /** Ctrl+W: deletes the word before the cursor. */
    void deleteWordBefore() {
        int end = cursor;
        wordLeft();
        text.delete(cursor, end);
    }

    /** Ctrl+U: deletes everything before the cursor on its line. */
    void deleteToLineStart() {
        int end = cursor;
        home();
        text.delete(cursor, end);
    }

    /**
     * The rows of the text in a field {@code cells} cells wide (hard-wrapped at the width,
     * broken at line breaks), with the position of the cursor.
     *
     * @param masked shows a dot for each character (passwords)
     */
    Layout layout(int cells, boolean masked) {
        int width = Math.max(1, cells);
        List<String> rows = new ArrayList<>();
        StringBuilder row = new StringBuilder();
        int rowWidth = 0;
        int cursorRow = 0;
        int cursorColumn = 0;
        int position = 0;
        for (String cluster : Cells.clusters(text.toString())) {
            if (position == cursor) {
                cursorRow = rows.size();
                cursorColumn = rowWidth;
            }
            position += cluster.length();
            if (cluster.equals("\n")) {
                rows.add(row.toString());
                row.setLength(0);
                rowWidth = 0;
                continue;
            }
            String shown = masked ? "•" : Cells.clean(cluster);
            if (shown.isEmpty()) {
                continue;
            }
            int w = Cells.width(shown);
            if (rowWidth + w > width) {
                rows.add(row.toString());
                row.setLength(0);
                rowWidth = 0;
                if (position - cluster.length() == cursor) {
                    cursorRow = rows.size();
                    cursorColumn = 0;
                }
            }
            row.append(shown);
            rowWidth += w;
        }
        if (position == cursor) {
            if (rowWidth >= width) {
                rows.add(row.toString());
                row.setLength(0);
                rowWidth = 0;
            }
            cursorRow = rows.size();
            cursorColumn = rowWidth;
        }
        rows.add(row.toString());
        return new Layout(rows, cursorRow, cursorColumn);
    }

    private int previousBoundary(int from) {
        if (from <= 0) {
            return 0;
        }
        BreakIterator breaks = BreakIterator.getCharacterInstance();
        breaks.setText(text.toString());
        int boundary = breaks.preceding(from);
        return boundary == BreakIterator.DONE ? 0 : boundary;
    }

    private int nextBoundary(int from) {
        if (from >= text.length()) {
            return text.length();
        }
        BreakIterator breaks = BreakIterator.getCharacterInstance();
        breaks.setText(text.toString());
        int boundary = breaks.following(from);
        return boundary == BreakIterator.DONE ? text.length() : boundary;
    }
}
