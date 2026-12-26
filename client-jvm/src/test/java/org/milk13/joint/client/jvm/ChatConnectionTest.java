package org.milk13.joint.client.jvm;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;

import java.io.IOException;
import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.milk13.joint.client.core.ApiException;
import org.milk13.joint.client.core.ChatConnection;
import org.milk13.joint.client.core.ChatListener;
import org.milk13.joint.client.core.ConnectionProblem;
import org.milk13.joint.client.core.Disconnect;
import org.milk13.joint.protocol.JsonCodec;
import org.milk13.joint.protocol.message.AckPayload;
import org.milk13.joint.protocol.message.ChatMessagePayload;
import org.milk13.joint.protocol.message.Envelope;
import org.milk13.joint.protocol.message.ErrorPayload;

/**
 * ChatConnection over the production transport, against a fake server that can misbehave
 * (the real server is tested in :server).
 */
class ChatConnectionTest extends TransportTestSupport {

    private final JsonCodec codec = new JsonCodec();

    /** Far below the 10 s timeout of ChatConnection: a failure must be reported at once. */
    private static final Duration FAST = Duration.ofSeconds(3);

    @Test
    void failsFastWhenServerAnswersAuthWithInvalidJson() throws Exception {
        var transport = newTransport();
        try (FakeWebSocketServer server = new FakeWebSocketServer(connection -> {
            connection.readText(); // the auth message
            connection.sendText("this is not JSON");
            connection.waitForClientToClose();
        })) {
            assertTimeoutPreemptively(FAST, () ->
                    assertThatThrownBy(() -> ChatConnection.open(transport, server.address(), "token", new IgnoringListener()))
                            .isInstanceOf(IOException.class)
                            .hasMessageContaining("invalid"));
        }
    }

    @Test
    void failsFastWhenServerClosesBeforeAnsweringAuth() throws Exception {
        var transport = newTransport();
        try (FakeWebSocketServer server = new FakeWebSocketServer(connection -> {
            connection.readText();
            connection.sendClose(1011);
            connection.waitForClientToClose();
        })) {
            assertTimeoutPreemptively(FAST, () ->
                    assertThatThrownBy(() -> ChatConnection.open(transport, server.address(), "token", new IgnoringListener()))
                            .isInstanceOf(IOException.class)
                            .hasMessageContaining("Server error").hasMessageContaining("1011"));
        }
    }

    @Test
    void rejectedTokenIsReportedAsApiException() throws Exception {
        var transport = newTransport();
        try (FakeWebSocketServer server = new FakeWebSocketServer(connection -> {
            Envelope auth = codec.decode(connection.readText());
            connection.sendText(codec.encode(Envelope.of(new ErrorPayload(auth.id(), "unauthorized", "Invalid token"))));
            connection.sendClose(1008);
            connection.waitForClientToClose();
        })) {
            assertTimeoutPreemptively(FAST, () ->
                    assertThatThrownBy(() -> ChatConnection.open(transport, server.address(), "bad", new IgnoringListener()))
                            .isInstanceOfSatisfying(ApiException.class, e -> assertThat(e.code()).isEqualTo("unauthorized")));
        }
    }

    @Test
    void skipsMessageTypesOfANewerServer() throws Exception {
        var transport = newTransport();
        BlockingQueue<Object> received = new LinkedBlockingQueue<>();
        try (FakeWebSocketServer server = new FakeWebSocketServer(connection -> {
            Envelope auth = codec.decode(connection.readText());
            // Also before the answer to auth: the client keeps waiting for that answer.
            connection.sendText("{\"type\":\"board.updated\",\"id\":\"n1\",\"timestamp\":\"2026-11-14T10:15:30Z\",\"payload\":{}}");
            connection.sendText(codec.encode(Envelope.of(new AckPayload(auth.id()))));
            connection.sendText("{\"type\":\"board.updated\",\"id\":\"n2\",\"timestamp\":\"2026-11-14T10:15:30Z\",\"payload\":{\"board\":7}}");
            connection.sendText(codec.encode(Envelope.of(new ChatMessagePayload(1L, 1L, "alice", "after it", Instant.now()))));
            connection.waitForClientToClose();
        })) {
            try (ChatConnection chat = ChatConnection.open(transport, server.address(), "token", new IgnoringListener() {
                @Override
                public void onMessage(ChatMessagePayload payload) {
                    received.add(payload.text());
                }

                @Override
                public void onError(ErrorPayload error) {
                    received.add(error);
                }
            })) {
                assertThat(chat.isOpen()).isTrue();
                assertThat(received.poll(3, TimeUnit.SECONDS)).as("no error, and the next message arrives")
                        .isEqualTo("after it");
            }
        }
    }

    @Test
    void reassemblesMessagesSplitIntoSeveralFrames() throws Exception {
        var transport = newTransport();
        String message = codec.encode(Envelope.of(new ChatMessagePayload(1L, 1L, "alice", "Hello", Instant.now())));
        int middle = message.length() / 2;
        BlockingQueue<ChatMessagePayload> received = new LinkedBlockingQueue<>();
        try (FakeWebSocketServer server = new FakeWebSocketServer(connection -> {
            Envelope auth = codec.decode(connection.readText());
            connection.sendText(codec.encode(Envelope.of(new AckPayload(auth.id()))));
            connection.sendFragmentedText(message.substring(0, middle), message.substring(middle));
            connection.waitForClientToClose();
        })) {
            try (ChatConnection chat = ChatConnection.open(transport, server.address(), "token", new IgnoringListener() {
                @Override
                public void onMessage(ChatMessagePayload payload) {
                    received.add(payload);
                }
            })) {
                assertThat(chat.isOpen()).isTrue();
                assertThat(received.poll(3, TimeUnit.SECONDS)).extracting(ChatMessagePayload::text).isEqualTo("Hello");
            }
        }
    }

    @Test
    void reportsServerThatClosesTheConnectionNormally() throws Exception {
        var transport = newTransport();
        BlockingQueue<Disconnect> disconnects = new LinkedBlockingQueue<>();
        try (FakeWebSocketServer server = new FakeWebSocketServer(connection -> {
            Envelope auth = codec.decode(connection.readText());
            connection.sendText(codec.encode(Envelope.of(new AckPayload(auth.id()))));
            Thread.sleep(300);
            connection.sendClose(1001); // "going away", e.g. the server shuts down
            connection.waitForClientToClose();
        })) {
            try (ChatConnection chat = ChatConnection.open(transport, server.address(), "token", new IgnoringListener() {
                @Override
                public void onDisconnected(Disconnect disconnect) {
                    disconnects.add(disconnect);
                }
            })) {
                Disconnect disconnect = disconnects.poll(3, TimeUnit.SECONDS);
                assertThat(disconnect).isNotNull();
                assertThat(disconnect.problem()).isEqualTo(ConnectionProblem.SERVER_STOPPED);
                assertThat(disconnect.describe()).contains("shutting down").contains("1001");
                assertThat(chat.isOpen()).isFalse();
            }
        }
    }

    /**
     * The server process dies right after sending a message: its TCP close (FIN) arrives
     * together with the last frame. The client must still report the disconnect.
     */
    @Test
    void heartbeatDetectsServerThatVanishesRightAfterAMessage() throws Exception {
        var transport = newFastHeartbeatTransport();
        BlockingQueue<Disconnect> disconnects = new LinkedBlockingQueue<>();
        try (FakeWebSocketServer server = new FakeWebSocketServer(connection -> {
            Envelope auth = codec.decode(connection.readText());
            connection.sendText(codec.encode(Envelope.of(new AckPayload(auth.id()))));
            connection.closeSocket(); // the server "crashes"
        })) {
            try (ChatConnection chat = ChatConnection.open(transport, server.address(), "token", new IgnoringListener() {
                @Override
                public void onDisconnected(Disconnect disconnect) {
                    disconnects.add(disconnect);
                }
            })) {
                Disconnect disconnect = disconnects.poll(3, TimeUnit.SECONDS);
                assertThat(disconnect).isNotNull();
                // Either the network reports the broken connection, or the heartbeat notices it.
                assertThat(disconnect.problem()).isIn(ConnectionProblem.NO_ANSWER, ConnectionProblem.CONNECTION_LOST);
                assertThat(chat.isOpen()).isFalse();
            }
        }
    }

    private static class IgnoringListener implements ChatListener {
        @Override
        public void onMessage(ChatMessagePayload message) {
        }

        @Override
        public void onError(ErrorPayload error) {
        }

        @Override
        public void onDisconnected(Disconnect disconnect) {
        }
    }
}
