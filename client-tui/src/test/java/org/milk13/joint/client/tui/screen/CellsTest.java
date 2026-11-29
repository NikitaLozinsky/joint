package org.milk13.joint.client.tui.screen;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class CellsTest {

    @Test
    void textOfOtherUsersCannotControlTheTerminal() {
        // ESC [ 2 J clears the screen, ESC ] 0 ; ... BEL sets the window title, U+202E reverses text.
        String hostile = "a\u001b[2Jb\u001b]0;owned\u0007c\u202Ed\u009be";
        String clean = Cells.clean(hostile);
        assertThat(clean).doesNotContain("\u001b", "\u0007", "\u202E", "\u009b");
        assertThat(clean).isEqualTo("a\uFFFD[2Jb\uFFFD]0;owned\uFFFDcd\uFFFDe");
        // Line breaks stay (a message may have several lines), tabs become spaces.
        assertThat(Cells.clean("one\r\ntwo\tthree")).isEqualTo("one\ntwo    three");
        assertThat(Cells.oneLine("one\ntwo")).isEqualTo("one two");
    }

    @Test
    void widthsFollowTheScreenBuffer() {
        assertThat(Cells.width("hello")).isEqualTo(5);
        assertThat(Cells.width("привет")).isEqualTo(6);
        assertThat(Cells.width("你好")).isEqualTo(4);
        assertThat(Cells.width("👋")).isEqualTo(2);
        // An accent that does not combine into one letter would be a cluster of two chars,
        // which Lanterna draws two cells wide; clean() leaves it out, NFC joins the others.
        assertThat(Cells.clean("e\u0301")).isEqualTo("é");
        assertThat(Cells.width(Cells.clean("ы\u0301"))).isEqualTo(1);
        // An emoji that terminals draw two cells wide gets the selector that makes Lanterna agree.
        assertThat(Cells.clean("⌚")).isEqualTo("⌚\uFE0F");
        assertThat(Cells.width(Cells.clean("⌚ ok"))).isEqualTo(5);
    }

    @Test
    void wrapsAtSpacesAndBreaksOnlyWordsLongerThanALine() {
        assertThat(Cells.wrap("the quick brown fox jumps", 10)).containsExactly("the quick", "brown fox", "jumps");
        assertThat(Cells.wrap("abcdefghijklmno pq", 6)).containsExactly("abcdef", "ghijkl", "mno pq");
        assertThat(Cells.wrap("first line\n\nthird", 20)).containsExactly("first line", "", "third");
        assertThat(Cells.wrap("", 5)).containsExactly("");
        // Wide characters count two cells.
        assertThat(Cells.wrap("你好你好 ok", 4)).containsExactly("你好", "你好", "ok");
        for (String line : Cells.wrap("Длинное сообщение 👋 с эмодзи и словами разной длины, которое переносится", 17)) {
            assertThat(Cells.width(line)).isLessThanOrEqualTo(17);
        }
    }

    @Test
    void fitsTextsIntoAGivenWidth() {
        assertThat(Cells.fit("general", 10)).isEqualTo("general");
        assertThat(Cells.fit("a very long title", 8)).isEqualTo("a very …");
        assertThat(Cells.fit("你好你好", 5)).isEqualTo("你好…");
        assertThat(Cells.take("你好", 3)).isEqualTo("你");
        assertThat(Cells.padRight("ab", 4)).isEqualTo("ab  ");
        assertThat(Cells.fit("x", 0)).isEmpty();
    }
}
