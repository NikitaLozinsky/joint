package org.milk13.joint.server;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.TreeMap;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.milk13.joint.client.core.ApiException;
import org.milk13.joint.client.core.ChatConnection;
import org.milk13.joint.client.core.ServerAddress;
import org.milk13.joint.client.jvm.TransportTestSupport;
import org.milk13.joint.client.core.transport.Transport;
import org.milk13.joint.protocol.ChatKinds;
import org.milk13.joint.protocol.ErrorCodes;
import org.milk13.joint.protocol.ProtocolConstants;
import org.milk13.joint.protocol.api.ChatSummary;
import org.milk13.joint.protocol.message.ChatMessagePayload;
import org.milk13.joint.protocol.message.ErrorPayload;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

/** Real WebSocket clients chatting through a running server. */
@Tag("integration")
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {"joint.mdns-enabled=false", "joint.beacon.enabled=false"})
// Close the server after this class, so that the SQLite files can be deleted (needed on Windows).
@DirtiesContext
class ChatIntegrationTest extends TransportTestSupport {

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

    final Transport transport = newTransport();

    ServerAddress server;

    @BeforeEach
    void setUp() {
        server = new ServerAddress("test", "localhost", port);
    }

    @Test
    void messageFromOneClientReachesTheOtherAndIsStored() throws Exception {
        TestUser alice = TestUser.register(transport, server, "alice");
        TestUser bob = TestUser.register(transport, server, "bob");
        long general = alice.generalChat();
        RecordingListener aliceEvents = new RecordingListener();
        RecordingListener bobEvents = new RecordingListener();

        try (ChatConnection aliceChat = alice.connect(aliceEvents);
             ChatConnection bobChat = bob.connect(bobEvents)) {
            assertThat(bobChat.isOpen()).isTrue();

            String envelopeId = aliceChat.sendMessage(general, "Hello, Bob! Привет!");

            // Bob receives the message live, with the fields the server assigns.
            ChatMessagePayload received = bobEvents.nextMessage();
            assertThat(received.text()).isEqualTo("Hello, Bob! Привет!");
            assertThat(received.author()).isEqualTo("alice");
            assertThat(received.chatId()).isEqualTo(general);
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

            // A user who registers later reads the message as history; nothing is pushed on connect.
            TestUser carol = TestUser.register(transport, server, "carol");
            RecordingListener carolEvents = new RecordingListener();
            try (ChatConnection carolChat = carol.connect(carolEvents)) {
                assertThat(carolChat.isOpen()).isTrue();
                assertThat(carol.api().messages(general, null, null, ProtocolConstants.DEFAULT_HISTORY_PAGE))
                        .contains(received);
                assertThat(carolEvents.messages).isEmpty();
            }
        }
    }

    @Test
    void aRetryReplaysTheStoredMessageOnlyToTheRequestingConnection() throws Exception {
        TestUser author = TestUser.register(transport, server, "retry-author");
        TestUser reader = TestUser.register(transport, server, "retry-reader");
        long general = author.generalChat();
        long group = author.api().createGroup("Other chat", List.of(reader.name())).id();
        String clientId = "same-envelope";
        RecordingListener authored = new RecordingListener();
        RecordingListener otherDevice = new RecordingListener();
        RecordingListener observed = new RecordingListener();

        try (ChatConnection sender = author.connect(authored);
             ChatConnection secondDevice = author.connect(otherDevice);
             ChatConnection observer = reader.connect(observed)) {
            assertThat(secondDevice.isOpen()).isTrue();
            sender.sendMessage(general, "original", clientId);
            ChatMessagePayload original = authored.nextMessage();
            assertThat(otherDevice.nextMessage()).isEqualTo(original);
            assertThat(observed.nextMessage()).isEqualTo(original);
            assertThat(authored.nextAck().ref()).isEqualTo(clientId);

            sender.sendMessage(general, "retry body is ignored", clientId);
            assertThat(authored.nextMessage()).isEqualTo(original);
            assertThat(authored.nextAck().ref()).isEqualTo(clientId);
            assertThat(author.api().messages(general, null, null, 50)).filteredOn(m -> m.author().equals(author.name()))
                    .containsExactly(original);

            sender.sendMessage(group, "wrong chat", clientId);
            ErrorPayload rejected = authored.nextError();
            assertThat(rejected.ref()).isEqualTo(clientId);
            assertThat(rejected.code()).isEqualTo(ErrorCodes.BAD_REQUEST);
            assertThat(author.api().messages(group, null, null, 50)).isEmpty();

            // A different author may use the same id. Their live message follows all earlier sends.
            observer.sendMessage(general, "other author", clientId);
            assertThat(observed.nextMessage().text()).isEqualTo("other author");
            assertThat(otherDevice.nextMessage().text()).isEqualTo("other author");
        }
    }

    @Test
    void concurrentSendsWithTheSameIdFromTwoDevicesStoreAndBroadcastOnce() throws Exception {
        TestUser author = TestUser.register(transport, server, "concurrent-author");
        TestUser reader = TestUser.register(transport, server, "concurrent-reader");
        long group = author.api().createGroup("Concurrent", List.of(reader.name())).id();
        String clientId = "concurrent-envelope";
        RecordingListener first = new RecordingListener();
        RecordingListener second = new RecordingListener();
        RecordingListener observed = new RecordingListener();

        try (ChatConnection one = author.connect(first);
             ChatConnection two = author.connect(second);
             ChatConnection observer = reader.connect(observed);
             var senders = Executors.newFixedThreadPool(2)) {
            var start = new CyclicBarrier(2);
            var sentOne = senders.submit(() -> {
                start.await(5, TimeUnit.SECONDS);
                return one.sendMessage(group, "one message", clientId);
            });
            var sentTwo = senders.submit(() -> {
                start.await(5, TimeUnit.SECONDS);
                return two.sendMessage(group, "one message", clientId);
            });
            assertThat(sentOne.get(5, TimeUnit.SECONDS)).isEqualTo(clientId);
            assertThat(sentTwo.get(5, TimeUnit.SECONDS)).isEqualTo(clientId);

            ChatMessagePayload original = observed.nextMessage();
            assertThat(first.nextMessage()).isEqualTo(original);
            assertThat(second.nextMessage()).isEqualTo(original);
            assertThat(first.nextAck().ref()).isEqualTo(clientId);
            assertThat(second.nextAck().ref()).isEqualTo(clientId);
            assertThat(reader.api().messages(group, null, null, 50)).containsExactly(original);

            observer.sendMessage(group, "after the concurrent sends");
            assertThat(observed.nextMessage().text()).isEqualTo("after the concurrent sends");
        }
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 65})
    void acceptsIdsOutsideTheRetryRangeWithoutDeduplication(int length) throws Exception {
        TestUser author = TestUser.register(transport, server, "length-" + length);
        long general = author.generalChat();
        String clientId = "x".repeat(length);
        RecordingListener events = new RecordingListener();

        try (ChatConnection sender = author.connect(events)) {
            sender.sendMessage(general, "first", clientId);
            ChatMessagePayload first = events.nextMessage();
            assertThat(events.nextAck().ref()).isEqualTo(clientId);
            sender.sendMessage(general, "second", clientId);
            ChatMessagePayload second = events.nextMessage();
            assertThat(events.nextAck().ref()).isEqualTo(clientId);
            assertThat(second.messageId()).isGreaterThan(first.messageId());
            assertThat(jdbc.sql("SELECT COUNT(*) FROM messages WHERE id IN (?, ?) AND client_id IS NULL")
                    .params(first.messageId(), second.messageId()).query(Integer.class).single()).isEqualTo(2);
        }
    }

    @Test
    void connectedUsersLearnThatSomeoneJoinedTheGeneralChat() throws Exception {
        TestUser early = TestUser.register(transport, server, "early");
        RecordingListener events = new RecordingListener();

        try (ChatConnection connection = early.connect(events)) {
            assertThat(connection.isOpen()).isTrue();
            int before = early.api().chats().get(0).memberCount();

            TestUser.register(transport, server, "late");

            ChatSummary general = events.nextChat();
            assertThat(general.kind()).isEqualTo(ChatKinds.GENERAL);
            assertThat(general.memberCount()).isEqualTo(before + 1);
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
        TestUser dave = TestUser.register(transport, server, "dave");
        long general = dave.generalChat();
        RecordingListener events = new RecordingListener();

        try (ChatConnection chat = dave.connect(events)) {
            String blankId = chat.sendMessage(general, "   ");
            ErrorPayload blank = events.nextError();
            assertThat(blank.ref()).isEqualTo(blankId);
            assertThat(blank.code()).isEqualTo(ErrorCodes.BAD_REQUEST);

            chat.sendMessage(general, "x".repeat(ProtocolConstants.MAX_MESSAGE_LENGTH + 1));
            assertThat(events.nextError().code()).isEqualTo(ErrorCodes.BAD_REQUEST);

            chat.sendMessage(987_654, "Hello");
            assertThat(events.nextError().code()).isEqualTo(ErrorCodes.NOT_FOUND);

            // Still connected and able to chat.
            chat.sendMessage(general, "Still here");
            assertThat(events.nextAck()).isNotNull();
            assertThat(chat.isOpen()).isTrue();
        }
    }

    @Test
    void serverAnswersHeartbeatPingsSoTheConnectionStaysOpen() throws Exception {
        // Over 3 s at 200 ms per interval the server must answer about 15 pings.
        Transport fastHeartbeat = newFastHeartbeatTransport();
        TestUser erin = TestUser.register(fastHeartbeat, server, "erin");
        RecordingListener events = new RecordingListener();

        try (ChatConnection chat = erin.connect(events)) {
            Thread.sleep(3_000);
            assertThat(chat.isOpen()).isTrue();
            chat.sendMessage(erin.generalChat(), "still connected");
            assertThat(events.nextAck()).isNotNull();
        }
    }

    /**
     * A client connects while another one is posting quickly, and reads the history after
     * connecting, as the protocol prescribes. Live messages and history together must contain
     * every message: nothing may fall between the two. (A message that arrives both ways has
     * the same id, so the client keeps it once.)
     */
    @Test
    void clientConnectingDuringPostsMissesNothing() throws Exception {
        TestUser writer = TestUser.register(transport, server, "writer");
        TestUser joiner = TestUser.register(transport, server, "joiner");
        long chat = writer.api().createGroup("Burst", List.of("joiner")).id();
        RecordingListener writerEvents = new RecordingListener();
        int total = 300;

        try (ChatConnection writerChat = writer.connect(writerEvents)) {
            Thread posting = new Thread(() -> {
                try {
                    for (int i = 0; i < total; i++) {
                        writerChat.sendMessage(chat, "burst " + i);
                    }
                } catch (Exception e) {
                    throw new IllegalStateException(e);
                }
            });
            posting.start();
            // Connect in the middle of the burst.
            while (writerEvents.messages.size() < total / 3) {
                Thread.sleep(1);
            }
            RecordingListener joinerEvents = new RecordingListener();
            try (ChatConnection joinerChat = joiner.connect(joinerEvents)) {
                // History, page by page, read while the writer is still posting.
                TreeMap<Long, String> seen = new TreeMap<>();
                long after = 0;
                List<ChatMessagePayload> page;
                do {
                    page = joiner.api().messages(chat, null, after, ProtocolConstants.MAX_HISTORY_PAGE);
                    for (ChatMessagePayload message : page) {
                        seen.put(message.messageId(), message.text());
                        after = message.messageId();
                    }
                } while (page.size() == ProtocolConstants.MAX_HISTORY_PAGE);
                // Live messages, up to the last one of the burst.
                posting.join();
                String lastText = "burst " + (total - 1);
                ChatMessagePayload live;
                do {
                    live = joinerEvents.nextMessage();
                    seen.put(live.messageId(), live.text());
                } while (!live.text().equals(lastText));

                assertThat(joinerChat.isOpen()).isTrue();
                List<String> expected = new ArrayList<>();
                for (int i = 0; i < total; i++) {
                    expected.add("burst " + i);
                }
                assertThat(seen.values()).as("all messages, in the order of their ids").containsExactlyElementsOf(expected);
            }
        }
    }

    @Test
    void databaseUsesWalModeAndForeignKeys() {
        assertThat(jdbc.sql("PRAGMA journal_mode").query(String.class).single()).isEqualToIgnoringCase("wal");
        assertThat(jdbc.sql("PRAGMA foreign_keys").query(Integer.class).single()).isEqualTo(1);
    }
}
