package org.milk13.joint.client.desktop.chat;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.milk13.joint.client.core.Messenger.Delivery;
import org.milk13.joint.client.core.Messenger.Line;

/**
 * When the rows of a conversation change, were earlier messages added above (the view then stays
 * at the message the user reads), or was the history replaced (a user at the end stays at the end)?
 */
class EarlierMessagesTest {

    @Test
    void earlierMessagesAboveTheOldestShownAreAdded() {
        List<ChatView.Row> before = rows(true, 51, 100);
        List<ChatView.Row> after = rows(false, 1, 100);
        assertThat(ChatView.earlierAdded(before, after)).isTrue();
    }

    @Test
    void newMessagesAtTheEndAreNotEarlierOnes() {
        assertThat(ChatView.earlierAdded(rows(true, 51, 100), rows(true, 51, 101))).isFalse();
        assertThat(ChatView.earlierAdded(rows(false, 1, 3), rows(false, 1, 4))).isFalse();
    }

    @Test
    void replacedHistoryIsNotEarlierMessages() {
        // After a long time offline the messenger drops the history and loads the newest page:
        // the oldest message shown before is gone, its key is older than everything shown now.
        assertThat(ChatView.earlierAdded(rows(true, 51, 100), rows(true, 2_151, 2_200))).isFalse();
    }

    @Test
    void anEmptyConversationGetsNoEarlierMessages() {
        assertThat(ChatView.earlierAdded(List.of(), rows(true, 1, 50))).isFalse();
        assertThat(ChatView.earlierAdded(List.of(ChatView.Row.EARLIER), rows(true, 1, 50))).isFalse();
    }

    /** Rows of messages with the ids from first to last, with the "earlier messages" link above if asked. */
    private static List<ChatView.Row> rows(boolean earlierLink, long first, long last) {
        List<ChatView.Row> rows = new ArrayList<>();
        if (earlierLink) {
            rows.add(ChatView.Row.EARLIER);
        }
        for (long id = first; id <= last; id++) {
            Line line = new Line("l" + id, id, 1, "someone", "Message " + id, Instant.EPOCH.plusSeconds(id),
                    Delivery.DELIVERED, null, null);
            rows.add(new ChatView.Row(line, null, false));
        }
        return rows;
    }
}
