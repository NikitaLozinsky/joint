package org.milk13.joint.client.tui.screen;

import com.googlecode.lanterna.input.KeyStroke;
import com.googlecode.lanterna.input.KeyType;
import java.util.List;

/**
 * A modal window over the screen: a frame in the middle with a title. It receives all keys
 * until it is closed; Esc closes it.
 */
abstract class Dialog extends View {

    /** The inside of a dialog's frame. */
    record Area(int x, int y, int width, int height) {

        int bottom() {
            return y + height;
        }
    }

    Dialog(ScreenClient app) {
        super(app);
    }

    /**
     * Draws the frame of the dialog in the middle of the screen and clears its inside.
     *
     * @return the inside, with one column of space at the left and right
     */
    protected Area frame(Canvas canvas, int rows, int width, int height, String title) {
        int w = Math.max(20, Math.min(width, canvas.width() - 4));
        int h = Math.max(5, Math.min(height, rows - 2));
        int x = Math.max(0, (canvas.width() - w) / 2);
        int y = Math.max(0, (rows - h) / 2);
        // One empty column around the frame, so that it stands out from what is behind it.
        canvas.fill(x - 1, y, w + 2, h, Paint.TEXT);
        canvas.box(x, y, w, h, Paint.ACCENT);
        canvas.label(x, y, w, title, Paint.ACCENT.bold());
        return new Area(x + 2, y + 1, w - 4, h - 2);
    }

    /** Draws an input field: a label, then the text in brackets; the cursor is shown when it has the focus. */
    protected void field(Canvas canvas, int x, int y, int width, String label, LineEditor editor,
                         boolean focused, boolean masked, String placeholder) {
        drawField(canvas, x, y, width, label, editor, focused, masked, placeholder);
    }

    /** {@link #field}, for screens that are not dialogs. */
    static void drawField(Canvas canvas, int x, int y, int width, String label, LineEditor editor,
                          boolean focused, boolean masked, String placeholder) {
        int labelEnd = canvas.text(x, y, label, focused ? Paint.ACCENT.bold() : Paint.TEXT);
        int start = labelEnd + 2;
        int room = Math.max(1, x + width - start - 1);
        canvas.text(start - 1, y, "[", Paint.MUTED);
        canvas.text(start + room, y, "]", Paint.MUTED);
        LineEditor.Layout layout = editor.layout(10_000, masked);
        String text = layout.rows().get(0);
        int cursor = layout.cursorColumn();
        // Long texts scroll horizontally so that the cursor stays visible.
        int shift = Math.max(0, cursor - room + 1);
        String visible = shift == 0 ? text : dropCells(text, shift);
        if (editor.isEmpty() && placeholder != null && !focused) {
            canvas.text(start, y, Cells.fit(placeholder, room), Paint.MUTED);
        } else {
            canvas.text(start, y, Cells.take(visible, room), Paint.TEXT);
        }
        if (focused) {
            canvas.cursor(start + cursor - shift, y);
        }
    }

    /** A text without its first {@code cells} cells. */
    static String dropCells(String text, int cells) {
        int used = 0;
        int index = 0;
        for (String cluster : Cells.clusters(text)) {
            if (used >= cells) {
                break;
            }
            used += Cells.clusterWidth(cluster);
            index += cluster.length();
        }
        return text.substring(index);
    }

    /** Lets an editor handle the usual editing keys; returns whether it did. */
    protected static boolean edit(LineEditor editor, KeyStroke key) {
        if (Keys.typed(key)) {
            editor.insert(String.valueOf(key.getCharacter()));
        } else if (Keys.plain(key, KeyType.Backspace)) {
            editor.backspace();
        } else if (Keys.modified(key, KeyType.Backspace)) {
            // Ctrl+Backspace, Alt+Backspace: the word before the cursor.
            editor.deleteWordBefore();
        } else if (Keys.plain(key, KeyType.Delete)) {
            editor.delete();
        } else if (key.getKeyType() == KeyType.ArrowLeft) {
            if (key.isCtrlDown() || key.isAltDown()) {
                editor.wordLeft();
            } else {
                editor.left();
            }
        } else if (key.getKeyType() == KeyType.ArrowRight) {
            if (key.isCtrlDown() || key.isAltDown()) {
                editor.wordRight();
            } else {
                editor.right();
            }
        } else if (Keys.plain(key, KeyType.Home)) {
            editor.home();
        } else if (Keys.plain(key, KeyType.End) || Keys.ctrl(key, 'e')) {
            editor.end();
        } else if (Keys.ctrl(key, 'w')) {
            editor.deleteWordBefore();
        } else if (Keys.ctrl(key, 'u')) {
            editor.deleteToLineStart();
        } else {
            return false;
        }
        return true;
    }

    /** Esc goes back (see {@link #back()}) or closes the dialog; a subclass handles the other keys. */
    @Override
    final void key(KeyStroke key, boolean more) {
        if (Keys.plain(key, KeyType.Escape)) {
            if (!back()) {
                app.close(this);
            }
        } else {
            handle(key, more);
        }
    }

    abstract void handle(KeyStroke key, boolean more);

    /** Esc in a part of the dialog (a list that was opened in it): closes that part and returns {@code true}. */
    boolean back() {
        return false;
    }

    protected Hint escape() {
        return new Hint("Esc", m().get("screen.hint.cancel"));
    }

    protected List<Hint> hints(Hint... hints) {
        return List.of(hints);
    }
}
