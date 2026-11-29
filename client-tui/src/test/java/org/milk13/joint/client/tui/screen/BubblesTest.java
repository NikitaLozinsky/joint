package org.milk13.joint.client.tui.screen;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.milk13.joint.client.core.Messenger.Delivery;
import org.milk13.joint.client.core.Messenger.Line;
import org.milk13.joint.client.jvm.i18n.Messages;

class BubblesTest {

    private static final ZoneId UTC = ZoneOffset.UTC;
    private static final Instant NOON = Instant.parse("2026-11-15T12:05:00Z");
    private static final LocalDate TODAY = LocalDate.of(2026, 11, 15);
    private final Messages en = Messages.forChoice("en");

    private static Line line(String author, String text, Instant at, Delivery delivery) {
        boolean delivered = delivery == Delivery.DELIVERED;
        return new Line(delivered ? null : "local-1", delivered ? 1L : null, 7, author, text, at, delivery,
                delivery == Delivery.FAILED ? "offline" : null, null);
    }

    private static List<String> plain(List<Bubbles.Row> rows) {
        return rows.stream().map(Bubbles.Row::plain).toList();
    }

    @Test
    void othersAreAtTheLeftWithTheirNameAndTheUserAtTheRight() {
        int width = 60;
        List<String> rows = plain(Bubbles.layout(List.of(
                line("bob", "Hello alice", NOON, Delivery.DELIVERED),
                line("alice", "Hi bob", NOON, Delivery.DELIVERED)), "alice", width, en, UTC, TODAY));
        String left = " ";
        String right = " ".repeat(46);
        assertThat(rows).containsExactly(
                " ".repeat(24) + "── Today ──",
                left + "┌─ bob ───────┐",
                left + "│ Hello alice │",
                left + "└───── 12:05 ─┘",
                right + "┌───────────┐",
                right + "│ Hi bob    │",
                right + "└─ 12:05 ✓ ─┘");
        // The user's bubble ends one cell before the edge of the area.
        assertThat(Cells.width(rows.get(6))).isEqualTo(width - 1);
    }

    @Test
    void longTextsAreWrappedInsideTheBubbleAtSpaces() {
        String text = "This message is long enough to need several lines in a narrow area of the chat";
        List<String> rows = plain(Bubbles.layout(List.of(line("bob", text, NOON, Delivery.DELIVERED)),
                "alice", 40, en, UTC, TODAY));
        int bubbleWidth = Cells.width(rows.get(1).strip());
        List<String> body = rows.subList(2, rows.size() - 1);
        assertThat(body).hasSizeGreaterThan(2);
        StringBuilder joined = new StringBuilder();
        for (String row : body) {
            assertThat(Cells.width(row.strip())).isEqualTo(bubbleWidth);
            joined.append(row.strip(), 2, row.strip().length() - 2).append(' ');
        }
        // No word was cut: the text reads the same when the lines are joined again.
        assertThat(joined.toString().replaceAll("\\s+", " ").strip()).isEqualTo(text);
    }

    @Test
    void theStateOfTheUsersOwnMessagesIsShown() {
        List<String> rows = plain(Bubbles.layout(List.of(
                line("alice", "on its way", NOON, Delivery.SENDING),
                line("alice", "lost", NOON, Delivery.FAILED)), "alice", 70, en, UTC, TODAY));
        assertThat(String.join("\n", rows)).contains("12:05 · sending ...").contains("✗ Not sent: No connection to the server");
    }

    @Test
    void aDateLineStandsBeforeTheFirstMessageOfEachDay() {
        Instant yesterday = NOON.minusSeconds(86_400);
        Instant earlier = Instant.parse("2026-03-02T09:00:00Z");
        List<String> rows = plain(Bubbles.layout(List.of(
                line("bob", "a", earlier, Delivery.DELIVERED),
                line("bob", "b", yesterday, Delivery.DELIVERED),
                line("bob", "c", NOON, Delivery.DELIVERED)), "alice", 50, Messages.forChoice("ru"), UTC, TODAY));
        assertThat(rows).filteredOn(row -> row.contains("──") && !row.contains("┌") && !row.contains("└"))
                .extracting(String::strip)
                .containsExactly("── 2 марта ──", "── Вчера ──", "── Сегодня ──");
    }
}
