package org.milk13.joint.client.core;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;

import java.io.IOException;
import java.time.Duration;
import org.junit.jupiter.api.Test;
import org.milk13.joint.protocol.message.ChatMessagePayload;
import org.milk13.joint.protocol.message.ErrorPayload;

/** ChatConnection against a fake server that misbehaves (the real server is tested in :server). */
class ChatConnectionTest {

    /** Far below the 10 s timeout of ChatConnection: a failure must be reported at once. */
    private static final Duration FAST = Duration.ofSeconds(3);

    @Test
    void failsFastWhenServerAnswersAuthWithInvalidJson() throws Exception {
        try (FakeWebSocketServer server = new FakeWebSocketServer(connection -> {
            connection.readText(); // the auth message
            connection.sendText("this is not JSON");
            connection.waitForClientToClose();
        })) {
            assertTimeoutPreemptively(FAST, () ->
                    assertThatThrownBy(() -> ChatConnection.open(server.address(), "token", new IgnoringListener()))
                            .isInstanceOf(IOException.class)
                            .hasMessageContaining("invalid"));
        }
    }

    @Test
    void failsFastWhenServerClosesBeforeAnsweringAuth() throws Exception {
        try (FakeWebSocketServer server = new FakeWebSocketServer(connection -> {
            connection.readText();
            connection.sendClose(1011);
            connection.waitForClientToClose();
        })) {
            assertTimeoutPreemptively(FAST, () ->
                    assertThatThrownBy(() -> ChatConnection.open(server.address(), "token", new IgnoringListener()))
                            .isInstanceOf(IOException.class)
                            .hasMessageContaining("closed"));
        }
    }

    private static final class IgnoringListener implements ChatListener {
        @Override
        public void onMessage(ChatMessagePayload message) {
        }

        @Override
        public void onError(ErrorPayload error) {
        }

        @Override
        public void onDisconnected(String reason) {
        }
    }
}
