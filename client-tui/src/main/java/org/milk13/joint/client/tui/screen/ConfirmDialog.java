package org.milk13.joint.client.tui.screen;

import com.googlecode.lanterna.input.KeyStroke;
import com.googlecode.lanterna.input.KeyType;
import java.util.ArrayList;
import java.util.List;

/** Asks before something that cannot simply be undone (logging out): Enter does it, Esc does not. */
final class ConfirmDialog extends Dialog {

    private final String title;
    private final String text;
    private final String action;
    private final Runnable onConfirm;

    ConfirmDialog(ScreenClient app, String title, String text, String action, Runnable onConfirm) {
        super(app);
        this.title = title;
        this.text = text;
        this.action = action;
        this.onConfirm = onConfirm;
    }

    @Override
    void render(Canvas c, int rows) {
        int width = Math.min(60, c.width() - 4);
        List<String> lines = new ArrayList<>();
        for (String paragraph : text.split("\n", -1)) {
            lines.addAll(Cells.wrap(paragraph, width - 4));
        }
        Area area = frame(c, rows, width, lines.size() + 5, title);
        int y = area.y();
        for (String line : lines) {
            c.text(area.x(), y++, line, Paint.TEXT);
        }
        String buttons = "[ Enter: " + action + " ]   [ Esc: " + m().get("action.cancel") + " ]";
        c.textCentered(area.x(), area.bottom() - 1, area.width(), buttons, Paint.ACCENT.bold());
    }

    @Override
    void handle(KeyStroke key, boolean more) {
        if (key.getKeyType() == KeyType.Enter) {
            app.close(this);
            onConfirm.run();
        }
    }

    @Override
    List<Hint> hints() {
        return hints(new Hint("Enter", action), escape());
    }
}
