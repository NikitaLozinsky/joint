package org.milk13.joint.client.tui.screen;

import com.googlecode.lanterna.TerminalPosition;
import com.googlecode.lanterna.TerminalSize;
import com.googlecode.lanterna.TextCharacter;
import com.googlecode.lanterna.screen.Screen;

/**
 * Draws one frame into the back buffer of a Lanterna screen: text clipped to a width, frames
 * with box-drawing characters, and the position of the text cursor. Everything outside the
 * screen is clipped, so a view never has to check the terminal size before drawing.
 *
 * <p>Each frame is drawn completely (see {@link ScreenClient}); Lanterna then sends only the
 * cells that differ from the frame before.
 */
final class Canvas {

    // The box-drawing characters of the frames (single line).
    static final char H = '─';
    static final char V = '│';
    static final char TOP_LEFT = '┌';
    static final char TOP_RIGHT = '┐';
    static final char BOTTOM_LEFT = '└';
    static final char BOTTOM_RIGHT = '┘';
    static final char T_LEFT = '├';
    static final char T_RIGHT = '┤';

    private final Screen screen;
    private TerminalSize size = new TerminalSize(80, 24);
    private TerminalPosition cursor;

    Canvas(Screen screen) {
        this.screen = screen;
    }

    /** Starts a frame: everything empty, no cursor. */
    void begin() {
        size = screen.getTerminalSize();
        screen.clear();
        cursor = null;
    }

    /** Ends a frame: shows the cursor where a view put it, or hides it. */
    void finish() {
        screen.setCursorPosition(cursor);
    }

    int width() {
        return size.getColumns();
    }

    int height() {
        return size.getRows();
    }

    /** Shows the text cursor at this cell; {@code null} hides it. */
    void cursor(TerminalPosition position) {
        cursor = position;
    }

    void cursor(int column, int row) {
        cursor = column >= 0 && row >= 0 && column < width() && row < height() ? new TerminalPosition(column, row) : null;
    }

    /** Draws a text without line breaks; returns the column after it. */
    int text(int column, int row, String text, Paint paint) {
        return text(column, row, text, paint, width() - column);
    }

    /**
     * Draws a text without line breaks into at most {@code cells} cells (what does not fit is cut;
     * a wide character that would be cut in half is left out). Returns the column after it.
     */
    int text(int column, int row, String text, Paint paint, int cells) {
        if (text == null || text.isEmpty() || row < 0 || row >= height() || cells <= 0) {
            return column;
        }
        int end = Math.min(width(), column + cells);
        int x = column;
        for (TextCharacter character : TextCharacter.fromString(text, paint.foreground(), paint.background(), paint.styles())) {
            int w = character.isDoubleWidth() ? 2 : 1;
            if (x + w > end) {
                break;
            }
            if (x >= 0) {
                screen.setCharacter(x, row, character);
            }
            x += w;
        }
        return x;
    }

    /** A text whose right end is at {@code rightColumn} (exclusive); returns its first column. */
    int textRight(int rightColumn, int row, String text, Paint paint) {
        int start = rightColumn - Cells.width(text);
        text(start, row, text, paint, rightColumn - start);
        return start;
    }

    /** A text in the middle of {@code cells} cells starting at {@code column}. */
    void textCentered(int column, int row, int cells, String text, Paint paint) {
        String fitted = Cells.fit(text, cells);
        text(column + Math.max(0, (cells - Cells.width(fitted)) / 2), row, fitted, paint, cells);
    }

    /** Fills a rectangle with spaces of this paint (for example a selected row). */
    void fill(int column, int row, int columns, int rows, Paint paint) {
        if (columns <= 0 || rows <= 0) {
            return;
        }
        String blank = " ".repeat(columns);
        for (int r = row; r < row + rows; r++) {
            text(column, r, blank, paint, columns);
        }
    }

    /** A frame around a rectangle; the inside is not touched. */
    void box(int column, int row, int columns, int rows, Paint border) {
        if (columns < 2 || rows < 2) {
            return;
        }
        String middle = Cells.repeat(H, columns - 2);
        text(column, row, TOP_LEFT + middle + TOP_RIGHT, border);
        text(column, row + rows - 1, BOTTOM_LEFT + middle + BOTTOM_RIGHT, border);
        String side = String.valueOf(V);
        for (int r = row + 1; r < row + rows - 1; r++) {
            text(column, r, side, border);
            text(column + columns - 1, r, side, border);
        }
    }

    /** A horizontal line across a frame: {@code ├────┤}. */
    void divider(int column, int row, int columns, Paint border) {
        if (columns >= 2) {
            text(column, row, T_LEFT + Cells.repeat(H, columns - 2) + T_RIGHT, border);
        }
    }

    /**
     * A label in a horizontal line of a frame, after its first two cells: {@code ┌─ Title ───┐}.
     * The label is cut to fit; nothing is drawn when there is no room.
     */
    void label(int column, int row, int columns, String label, Paint paint) {
        int room = columns - 6;
        if (room < 1 || label.isEmpty()) {
            return;
        }
        text(column + 2, row, " " + Cells.fit(label, room) + " ", paint);
    }

    /** {@link #label}, right-aligned before the last two cells of the line. */
    void labelRight(int column, int row, int columns, String label, Paint paint) {
        int room = columns - 6;
        if (room < 1 || label.isEmpty()) {
            return;
        }
        String text = " " + Cells.fit(label, room) + " ";
        textRight(column + columns - 2, row, text, paint);
    }
}
