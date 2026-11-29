package org.milk13.joint.client.tui.screen;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.Test;

class HintsTest {

    @Test
    void hintsThatDoNotFitAreLeftOutButHelpAndQuitStay() {
        List<View.Hint> hints = List.of(new View.Hint("Tab", "panel"), new View.Hint("Enter", "send"),
                new View.Hint("Ctrl+N", "new chat"), new View.Hint("F1", "help"), new View.Hint("Esc", "quit"));
        assertThat(ScreenClient.fitHints(hints, 200, 3)).isEqualTo(hints);
        List<View.Hint> narrow = ScreenClient.fitHints(hints, 34, 3);
        assertThat(narrow).extracting(View.Hint::keys).containsExactly("Tab", "F1", "Esc");
    }
}
