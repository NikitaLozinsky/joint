package org.milk13.joint.client.tui.screen;

import com.googlecode.lanterna.input.KeyStroke;
import com.googlecode.lanterna.input.KeyType;
import java.util.ArrayList;
import java.util.List;

/** All keys and commands of the full-screen mode (F1). Longer than the screen: ↑/↓ scroll. */
final class HelpDialog extends Dialog {

    private static final int WIDTH = 90;

    private int first;

    HelpDialog(ScreenClient app) {
        super(app);
    }

    /** The help text, from the resource strings: lines "keys|description", headings without "|". */
    private List<String[]> entries() {
        List<String[]> entries = new ArrayList<>();
        for (String line : m().get("screen.help").split("\n")) {
            int bar = line.indexOf('|');
            entries.add(bar < 0 ? new String[] {line.strip()} : new String[] {line.substring(0, bar).strip(), line.substring(bar + 1).strip()});
        }
        return entries;
    }

    @Override
    void render(Canvas c, int rows) {
        List<String[]> entries = entries();
        // The same width as frame() will give the dialog, to wrap the descriptions before drawing.
        int inner = Math.max(20, Math.min(WIDTH, c.width() - 4)) - 4;
        int keyWidth = 0;
        for (String[] entry : entries) {
            if (entry.length == 2) {
                keyWidth = Math.max(keyWidth, Cells.width(entry[0]));
            }
        }
        keyWidth = Math.min(keyWidth, inner / 3);
        // Display lines: {heading} or {keys, one line of the description}.
        List<String[]> lines = new ArrayList<>();
        for (String[] entry : entries) {
            if (entry.length == 1) {
                lines.add(entry);
            } else {
                List<String> wrapped = Cells.wrap(entry[1], Math.max(10, inner - keyWidth - 2));
                for (int i = 0; i < wrapped.size(); i++) {
                    lines.add(new String[] {i == 0 ? entry[0] : "", wrapped.get(i)});
                }
            }
        }
        Area area = frame(c, rows, WIDTH, lines.size() + 2, m().get("screen.helpTitle"));
        int visible = area.height();
        first = Math.max(0, Math.min(first, lines.size() - visible));
        for (int i = 0; i < visible && first + i < lines.size(); i++) {
            String[] line = lines.get(first + i);
            int y = area.y() + i;
            if (line.length == 1) {
                c.text(area.x(), y, Cells.fit(line[0], area.width()), Paint.ACCENT.bold());
            } else {
                c.text(area.x(), y, Cells.fit(line[0], keyWidth), Paint.KEY);
                c.text(area.x() + keyWidth + 2, y, line[1], Paint.TEXT, area.width() - keyWidth - 2);
            }
        }

        if (first > 0) {
            c.text(area.x() + area.width() + 1, area.y(), "↑", Paint.ACCENT);
        }
        if (first + visible < lines.size()) {
            c.text(area.x() + area.width() + 1, area.bottom() - 1, "↓", Paint.ACCENT);
        }
    }

    @Override
    void handle(KeyStroke key, boolean more) {
        switch (key.getKeyType()) {
            case ArrowUp -> first = Math.max(0, first - 1);
            case ArrowDown -> first++;
            case PageUp -> first = Math.max(0, first - 10);
            case PageDown -> first += 10;
            case Enter, F1 -> app.close(this);
            default -> { }
        }
    }

    @Override
    List<Hint> hints() {
        return hints(new Hint("↑/↓", m().get("screen.hint.scroll")), new Hint("Enter", m().get("screen.hint.close")), escape());
    }
}
