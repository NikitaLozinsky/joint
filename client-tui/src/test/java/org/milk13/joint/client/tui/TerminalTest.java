package org.milk13.joint.client.tui;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class TerminalTest {

    @Test
    void printedTextsCannotControlTheTerminal() {
        // A message that tries to clear the screen, set the window title and reverse the text.
        String hostile = "hi\u001b[2J\u001b]0;owned\u0007 \u202Etxet\u2066";
        assertThat(Terminal.safe(hostile)).isEqualTo("hi\uFFFD[2J\uFFFD]0;owned\uFFFD txet");
        assertThat(Terminal.safe("line one\nline two\tend")).isEqualTo("line one\nline two\tend");
        assertThat(Terminal.safe("привет 👋")).isEqualTo("привет 👋");
    }
}
