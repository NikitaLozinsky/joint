package org.milk13.joint.client.tui.screen;

import com.googlecode.lanterna.input.KeyStroke;
import java.util.List;
import org.milk13.joint.client.jvm.i18n.Messages;

/**
 * Something the full-screen client shows: a screen (server choice, login, chats) or a dialog
 * over it. All methods are called on the client's UI thread, one at a time.
 */
abstract class View {

    /** A key and what it does, for the hint line at the bottom of the screen. */
    record Hint(String keys, String action) {
    }

    protected final ScreenClient app;

    View(ScreenClient app) {
        this.app = app;
    }

    /** The texts in the language chosen now (it can change while the view is shown). */
    protected Messages m() {
        return app.messages();
    }

    /**
     * Draws the view.
     *
     * @param rows the rows the view may use; the row below them is the hint line
     */
    abstract void render(Canvas canvas, int rows);

    /**
     * Handles a key.
     *
     * @param more whether more keys arrived together with this one: a pasted text, in which
     *             Enter is a line break and does not send
     */
    abstract void key(KeyStroke key, boolean more);

    /** The hints for the bottom line, the most important first. */
    abstract List<Hint> hints();

    /** Called when the view is no longer shown. */
    void closed() {
    }
}
