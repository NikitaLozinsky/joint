package org.milk13.joint.server;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.nio.file.Path;
import java.time.Duration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.milk13.joint.client.core.ApiException;
import org.milk13.joint.client.core.AuthClient;
import org.milk13.joint.client.core.ChatConnection;
import org.milk13.joint.client.core.ServerAddress;
import org.milk13.joint.client.jvm.JdkTransport;
import org.milk13.joint.protocol.ErrorCodes;
import org.milk13.joint.protocol.ProtocolConstants;
import org.milk13.joint.protocol.message.ChatMessagePayload;
import org.milk13.joint.protocol.message.ErrorPayload;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

/** Two real WebSocket clients chatting through a running server. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = "joint.mdns-enabled=false")
// Close the server after this class, so that the SQLite files can be deleted (needed on Windows).
@DirtiesContext
class ChatIntegrationTest {

    @TempDir
    static Path dataDir;

    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry registry) {
        registry.add("joint.data-dir", dataDir::toString);
    }

    @LocalServerPort
    int port;

    @Autowired
    JdbcClient jdbc;

    final JdkTransport transport = new JdkTransport();

    ServerAddress server;

    @BeforeEach
    void setUp() {
        server = new ServerAddress("test", "localhost", port);
    }

    @Test
    void messageFromOneClientReachesTheOtherAndIsStored() throws Exception {
        String aliceToken = new AuthClient(transport, server).register("alice", "password-1").token();
        String bobToken = new AuthClient(transport, server).register("bob", "password-1").token();
        RecordingListener aliceEvents = new RecordingListener();
        RecordingListener bobEvents = new RecordingListener();

        try (ChatConnection alice = ChatConnection.open(transport, server, aliceToken, aliceEvents);
             ChatConnection bob = ChatConnection.open(transport, server, bobToken, bobEvents)) {
            assertThat(bob.isOpen()).isTrue();

            String envelopeId = alice.sendMessage("Hello, Bob! Привет!");

            // Bob receives the message live, with the fields the server assigns.
            ChatMessagePayload received = bobEvents.nextMessage();
            assertThat(received.text()).isEqualTo("Hello, Bob! Привет!");
            assertThat(received.author()).isEqualTo("alice");
            assertThat(received.room()).isEqualTo(ProtocolConstants.DEFAULT_ROOM);
            assertThat(received.messageId()).isNotNull();
            assertThat(received.sentAt()).isNotNull();

            // Alice gets her own message back, and an ack for it.
            assertThat(aliceEvents.nextMessage()).isEqualTo(received);
            assertThat(aliceEvents.nextAck().ref()).isEqualTo(envelopeId);

            // The message is in the database.
            String storedText = jdbc.sql("SELECT body FROM messages WHERE id = ?")
                    .param(received.messageId())
                    .query(String.class)
                    .single();
            assertThat(storedText).isEqualTo("Hello, Bob! Привет!");
        }

        // A client that connects later receives the message as history.
        String carolToken = new AuthClient(transport, server).register("carol", "password-1").token();
        RecordingListener carolEvents = new RecordingListener();
        try (ChatConnection carol = ChatConnection.open(transport, server, carolToken, carolEvents)) {
            assertThat(carol.isOpen()).isTrue();
            assertThat(carolEvents.nextMessage().text()).isEqualTo("Hello, Bob! Привет!");
        }
    }

    @Test
    void rejectsInvalidToken() {
        assertThatThrownBy(() -> ChatConnection.open(transport, server, "not-a-valid-token", new RecordingListener()))
                .isInstanceOfSatisfying(ApiException.class,
                        e -> assertThat(e.code()).isEqualTo(ErrorCodes.UNAUTHORIZED));
    }

    @Test
    void rejectsInvalidMessagesButKeepsTheConnection() throws Exception {
        String token = new AuthClient(transport, server).register("dave", "password-1").token();
        RecordingListener events = new RecordingListener();

        try (ChatConnection chat = ChatConnection.open(transport, server, token, events)) {
            String blankId = chat.sendMessage("   ");
            ErrorPayload blank = events.nextError();
            assertThat(blank.ref()).isEqualTo(blankId);
            assertThat(blank.code()).isEqualTo(ErrorCodes.BAD_REQUEST);

            chat.sendMessage("x".repeat(ProtocolConstants.MAX_MESSAGE_LENGTH + 1));
            assertThat(events.nextError().code()).isEqualTo(ErrorCodes.BAD_REQUEST);

            chat.sendMessage("random", "Hello");
            assertThat(events.nextError().code()).isEqualTo(ErrorCodes.UNKNOWN_ROOM);

            // Still connected and able to chat.
            chat.sendMessage("Still here");
            assertThat(events.nextAck()).isNotNull();
            assertThat(chat.isOpen()).isTrue();
        }
    }

    @Test
    void serverAnswersHeartbeatPingsSoTheConnectionStaysOpen() throws Exception {
        // Ping every 200 ms, give up after 1 s without pong: over 3 s that is about 15 pings.
        JdkTransport fastHeartbeat = new JdkTransport(Duration.ofMillis(200), Duration.ofSeconds(1));
        String token = new AuthClient(fastHeartbeat, server).register("erin", "password-1").token();
        RecordingListener events = new RecordingListener();

        try (ChatConnection chat = ChatConnection.open(fastHeartbeat, server, token, events)) {
            Thread.sleep(3_000);
            assertThat(chat.isOpen()).isTrue();
            chat.sendMessage("still connected");
            assertThat(events.nextAck()).isNotNull();
        }
    }

    @Test
    void databaseUsesWalModeAndForeignKeys() {
        assertThat(jdbc.sql("PRAGMA journal_mode").query(String.class).single()).isEqualToIgnoringCase("wal");
        assertThat(jdbc.sql("PRAGMA foreign_keys").query(Integer.class).single()).isEqualTo(1);
    }
}
