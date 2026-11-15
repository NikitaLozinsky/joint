package org.milk13.joint.client.tui.screen;

import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import org.milk13.joint.client.core.Messenger.Delivery;
import org.milk13.joint.client.core.Messenger.Line;
import org.milk13.joint.client.jvm.i18n.Messages;

/**
 * Lays out the messages of a conversation as rows of the history area, like a messenger does:
 * each message in a frame ("bubble"), the user's own messages at the right edge, the messages
 * of others at the left edge with the sender's name in the frame, the time (and for the user's
 * own messages the delivery state) in the bottom line of the frame, long texts wrapped at
 * spaces, and a line with the date before the first message of each day.
 */
final class Bubbles {

    /** Text at a column of a row, in one paint. */
    record Segment(int column, String text, Paint paint) {
    }

    /** One row of the history area. */
    record Row(List<Segment> segments) {

        static Row of(Segment... segments) {
            return new Row(List.of(segments));
        }

        /** The row as plain text, for tests and debugging. */
        String plain() {
            StringBuilder out = new StringBuilder();
            for (Segment segment : segments) {
                while (Cells.width(out.toString()) < segment.column()) {
                    out.append(' ');
                }
                out.append(segment.text());
            }
            return out.toString();
        }
    }

    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm");
    /** Narrower than this, messages are shown as "name: text" without frames. */
    private static final int MIN_WIDTH_FOR_FRAMES = 20;

    private Bubbles() {
    }

    /**
     * @param me    the user's name: these messages are drawn at the right
     * @param width the width of the history area in cells
     */
    static List<Row> layout(List<Line> lines, String me, int width, Messages m, ZoneId zone, LocalDate today) {
        List<Row> rows = new ArrayList<>();
        LocalDate shownDay = null;
        for (Line line : lines) {
            ZonedDateTime local = line.sentAt().atZone(zone);
            if (!local.toLocalDate().equals(shownDay)) {
                shownDay = local.toLocalDate();
                rows.add(dayRow(day(shownDay, today, m), width));
            }
            boolean mine = me.equalsIgnoreCase(line.author());
            if (width < MIN_WIDTH_FOR_FRAMES) {
                addPlain(rows, line, mine, width, m, local);
            } else {
                addBubble(rows, line, mine, width, m, local);
            }
        }
        return rows;
    }

    /** "Today", "Yesterday", or the date in the user's language ("15 ноября"). */
    static String day(LocalDate day, LocalDate today, Messages m) {
        if (day.equals(today)) {
            return m.get("chat.today");
        }
        if (day.equals(today.minusDays(1))) {
            return m.get("chat.yesterday");
        }
        String pattern = day.getYear() == today.getYear() ? "d MMMM" : "d MMMM yyyy";
        return DateTimeFormatter.ofPattern(pattern, m.locale()).format(day);
    }

    private static Row dayRow(String label, int width) {
        String text = "── " + label + " ──";
        int column = Math.max(0, (width - Cells.width(text)) / 2);
        return Row.of(new Segment(column, Cells.fit(text, width), Paint.MUTED));
    }

    private static void addBubble(List<Row> rows, Line line, boolean mine, int width, Messages m, ZonedDateTime local) {
        // Outer width of the widest bubble: three quarters of the area, at least 28 cells if the area allows.
        int widest = Math.max(MIN_WIDTH_FOR_FRAMES - 2, Math.min(width - 2, Math.max(28, width * 3 / 4)));
        int textRoom = widest - 4;
        List<String> body = Cells.wrap(Cells.clean(line.text()), textRoom);
        String name = Cells.fit(Cells.oneLine(line.author()), textRoom - 2);
        String meta = Cells.fit(meta(line, mine, m, local), textRoom - 2);
        int nameWidth = mine ? 0 : Cells.width(name);
        int metaWidth = Cells.width(meta);

        int inner = 1;
        for (String text : body) {
            inner = Math.max(inner, Cells.width(text));
        }
        inner = Math.max(inner, metaWidth + 2);
        if (!mine) {
            inner = Math.max(inner, nameWidth + 2);
        }
        inner = Math.min(inner, textRoom);
        int outer = inner + 4;
        int x = mine ? Math.max(0, width - 1 - outer) : 1;

        Paint border = mine ? Paint.MINE : Paint.MUTED;
        Paint metaPaint = line.delivery() == Delivery.FAILED ? Paint.ERROR : Paint.MUTED;

        if (mine) {
            rows.add(Row.of(new Segment(x, Canvas.TOP_LEFT + Cells.repeat(Canvas.H, inner + 2) + Canvas.TOP_RIGHT, border)));
        } else {
            rows.add(Row.of(
                    new Segment(x, Canvas.TOP_LEFT + "" + Canvas.H + " ", border),
                    new Segment(x + 3, name, Paint.name(line.author())),
                    new Segment(x + 3 + nameWidth, " " + Cells.repeat(Canvas.H, inner - nameWidth - 1) + Canvas.TOP_RIGHT, border)));
        }
        for (String text : body) {
            rows.add(Row.of(
                    new Segment(x, Canvas.V + " ", border),
                    new Segment(x + 2, Cells.padRight(text, inner), Paint.TEXT),
                    new Segment(x + 2 + inner, " " + Canvas.V, border)));
        }
        int dashes = inner - metaWidth - 1;
        rows.add(Row.of(
                new Segment(x, Canvas.BOTTOM_LEFT + Cells.repeat(Canvas.H, dashes) + " ", border),
                new Segment(x + 2 + dashes, meta, metaPaint),
                new Segment(x + 2 + dashes + metaWidth, " " + Canvas.H + Canvas.BOTTOM_RIGHT, border)));
    }

    /** For a very narrow area: "time name: text", wrapped, without frames. */
    private static void addPlain(List<Row> rows, Line line, boolean mine, int width, Messages m, ZonedDateTime local) {
        String head = TIME.format(local) + " " + (mine ? m.get("chat.you") : Cells.oneLine(line.author())) + ":";
        rows.add(Row.of(new Segment(0, Cells.fit(head, width), mine ? Paint.MINE : Paint.name(line.author()))));
        for (String text : Cells.wrap(Cells.clean(line.text()), Math.max(1, width - 1))) {
            rows.add(Row.of(new Segment(1, text, Paint.TEXT)));
        }
        if (line.delivery() != Delivery.DELIVERED) {
            rows.add(Row.of(new Segment(1, Cells.fit(meta(line, true, m, local), width - 1),
                    line.delivery() == Delivery.FAILED ? Paint.ERROR : Paint.MUTED)));
        }
    }

    /** The bottom line of a frame: the time, and for the user's messages whether it has arrived. */
    private static String meta(Line line, boolean mine, Messages m, ZonedDateTime local) {
        String time = TIME.format(local);
        return switch (line.delivery()) {
            case FAILED -> "✗ " + m.get("chat.notSent", m.error(line.failureCode(), line.failureMessage()));
            case SENDING -> time + " · " + m.get("chat.sending");
            case DELIVERED -> mine ? time + " ✓" : time;
        };
    }
}
