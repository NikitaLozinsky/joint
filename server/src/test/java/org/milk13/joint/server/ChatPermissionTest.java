package org.milk13.joint.server;

import static org.assertj.core.api.Assertions.assertThat;
import static org.milk13.joint.server.ChatApiTest.assertCode;
import static org.milk13.joint.server.ChatApiTest.find;
import static org.milk13.joint.server.ChatApiTest.texts;

import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.milk13.joint.client.core.ChatConnection;
import org.milk13.joint.client.core.ConnectionProblem;
import org.milk13.joint.client.core.JointApi;
import org.milk13.joint.client.core.ServerAddress;
import org.milk13.joint.client.core.transport.Transport;
import org.milk13.joint.client.jvm.TransportTestSupport;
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

/**
 * What the server refuses: requests without a valid session, and users who try to read,
 * write or change a chat they are not allowed to. These are the "access without permission"
 * checks of the thesis; each one also verifies that the refused request changed nothing.
 * The users here are all plain members; what the roles change is in {@link RolePermissionTest}.
 */
@Tag("integration")
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {"joint.mdns-enabled=false", "joint.beacon.enabled=false"})
@DirtiesContext
class ChatPermissionTest extends TransportTestSupport {

    private static final Duration TIMEOUT = Duration.ofSeconds(5);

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
    void setUp() throws Exception {
        server = new ServerAddress("test", "localhost", port);
        // The first user of a server becomes its owner; everyone registered below is a member.
        TestUser.owner(transport, server);
    }

    @Test
    void everyChatEndpointNeedsAValidToken() throws Exception {
        TestUser user = register("tokens");
        long chat = user.generalChat();
        String[][] endpoints = {
                {"GET", ProtocolConstants.ME_PATH, null},
                {"GET", ProtocolConstants.USERS_PATH, null},
                {"PUT", ProtocolConstants.userRolePath("tokens"), "{\"role\":\"guest\"}"},
                {"GET", ProtocolConstants.CHATS_PATH, null},
                {"POST", ProtocolConstants.CHATS_PATH, "{\"kind\":\"direct\",\"username\":\"tokens\"}"},
                {"GET", ProtocolConstants.chatMessagesPath(chat), null},
                {"POST", ProtocolConstants.chatReadPath(chat), "{\"messageId\":1}"},
                {"POST", ProtocolConstants.chatMembersPath(chat), "{\"username\":\"tokens\"}"},
                {"POST", ProtocolConstants.LOGOUT_PATH, null},
        };
        List<Map<String, String>> badCredentials = List.of(
                Map.of(),
                Map.of(ProtocolConstants.AUTHORIZATION_HEADER, ProtocolConstants.BEARER_PREFIX + "not-a-token"),
                Map.of(ProtocolConstants.AUTHORIZATION_HEADER, ProtocolConstants.BEARER_PREFIX),
                // The token itself is valid, but it is not sent as a Bearer token.
                Map.of(ProtocolConstants.AUTHORIZATION_HEADER, "Basic " + user.token()),
                Map.of(ProtocolConstants.AUTHORIZATION_HEADER, user.token()));

        for (String[] endpoint : endpoints) {
            for (Map<String, String> headers : badCredentials) {
                Transport.HttpResult response = transport.request(endpoint[0], server.httpUri(endpoint[1]), headers,
                        endpoint[2], TIMEOUT);
                assertThat(response.statusCode()).as("%s %s with %s", endpoint[0], endpoint[1], headers).isEqualTo(401);
                assertThat(response.body()).contains("\"code\":\"unauthorized\"");
            }
        }
        assertThat(user.api().me().role()).as("the refused role change changed nothing").isEqualTo("member");
        // Nothing outside the documented API is reachable, with or without a token.
        assertThat(transport.request("GET", server.httpUri("/"), Map.of(), null, TIMEOUT).statusCode()).isEqualTo(401);
        assertThat(transport.request("GET", server.httpUri("/actuator/health"),
                Map.of(ProtocolConstants.AUTHORIZATION_HEADER, ProtocolConstants.BEARER_PREFIX + user.token()),
                null, TIMEOUT).statusCode()).isEqualTo(403);
    }

    @Test
    void outsiderCanNeitherReadNorWriteNorChangeAChat() throws Exception {
        TestUser alice = register("alice");
        TestUser bob = register("bob");
        TestUser mallory = register("mallory");
        long direct = alice.api().openDirect("bob").id();
        long group = alice.api().createGroup("Private", List.of("bob")).id();
        RecordingListener aliceEvents = new RecordingListener();
        try (ChatConnection connection = alice.connect(aliceEvents)) {
            connection.sendMessage(direct, "a secret for bob");
            connection.sendMessage(group, "a secret for the group");
            aliceEvents.nextAck();
            aliceEvents.nextAck();
        }
        long secretId = alice.api().messages(direct, null, null, 1).get(0).messageId();
        int messagesBefore = countMessages();

        JointApi outsider = mallory.api();
        for (long chat : new long[] {direct, group}) {
            assertCode(ErrorCodes.FORBIDDEN, () -> outsider.messages(chat, null, null, 50));
            assertCode(ErrorCodes.FORBIDDEN, () -> outsider.messages(chat, null, 0L, 50));
            assertCode(ErrorCodes.FORBIDDEN, () -> outsider.markRead(chat, secretId));
            assertCode(ErrorCodes.FORBIDDEN, () -> outsider.addMember(chat, "mallory"));
        }
        assertThat(outsider.chats()).extracting(ChatSummary::id).doesNotContain(direct, group);

        // Writing over the WebSocket is refused too, and the connection stays usable.
        RecordingListener malloryEvents = new RecordingListener();
        RecordingListener bobEvents = new RecordingListener();
        try (ChatConnection malloryConnection = mallory.connect(malloryEvents);
             ChatConnection bobConnection = bob.connect(bobEvents)) {
            String ref = malloryConnection.sendMessage(direct, "let me in");
            ErrorPayload error = malloryEvents.nextError();
            assertThat(error.ref()).isEqualTo(ref);
            assertThat(error.code()).isEqualTo(ErrorCodes.FORBIDDEN);
            malloryConnection.sendMessage(group, "let me in");
            assertThat(malloryEvents.nextError().code()).isEqualTo(ErrorCodes.FORBIDDEN);

            malloryConnection.sendMessage(mallory.generalChat(), "allowed here");
            assertThat(malloryEvents.nextAck()).isNotNull();
            assertThat(bobConnection.isOpen()).isTrue();
            assertThat(bobEvents.nextMessage().text()).as("bob only receives what mallory may write")
                    .isEqualTo("allowed here");
        }

        assertThat(countMessages()).as("only the allowed message was stored").isEqualTo(messagesBefore + 1);
        assertThat(texts(bob.api().messages(direct, null, null, 50))).containsExactly("a secret for bob");
        assertThat(find(bob.api().chats(), group).members()).containsExactly("alice", "bob");
        assertThat(find(bob.api().chats(), direct).unreadCount()).as("mallory could not move bob's read mark").isEqualTo(1);
    }

    @Test
    void chatThatDoesNotExistIsNotFound() throws Exception {
        TestUser user = register("seeker");
        long missing = 4_000_000_000L;

        assertCode(ErrorCodes.NOT_FOUND, () -> user.api().messages(missing, null, null, 50));
        assertCode(ErrorCodes.NOT_FOUND, () -> user.api().markRead(missing, 1));
        assertCode(ErrorCodes.NOT_FOUND, () -> user.api().addMember(missing, "seeker"));
    }

    @Test
    void onlyTheOwnerOfAGroupMayAddMembers() throws Exception {
        TestUser owner = register("olga");
        TestUser member = register("mike");
        TestUser guest = register("gwen");
        long group = owner.api().createGroup("Owned", List.of("mike")).id();
        long direct = owner.api().openDirect("mike").id();

        assertCode(ErrorCodes.FORBIDDEN, () -> member.api().addMember(group, "gwen"));
        assertThat(guest.api().chats()).extracting(ChatSummary::id).doesNotContain(group);
        assertCode(ErrorCodes.NOT_FOUND, () -> owner.api().addMember(group, "nobody-here"));
        // Only groups have a member list that can grow.
        assertCode(ErrorCodes.BAD_REQUEST, () -> owner.api().addMember(direct, "gwen"));
        assertCode(ErrorCodes.BAD_REQUEST, () -> owner.api().addMember(owner.generalChat(), "gwen"));
        assertThat(find(member.api().chats(), direct).members()).containsExactly("mike", "olga");

        assertThat(owner.api().addMember(group, "gwen").members()).containsExactly("gwen", "mike", "olga");
        assertThat(texts(guest.api().messages(group, null, null, 50))).as("a member may read").isEmpty();
    }

    @Test
    void messagesAndChatChangesReachMembersOnly() throws Exception {
        TestUser alice = register("anna");
        TestUser bob = register("boris");
        TestUser carol = register("clara");
        RecordingListener aliceEvents = new RecordingListener();
        RecordingListener bobEvents = new RecordingListener();
        RecordingListener carolEvents = new RecordingListener();

        try (ChatConnection aliceConnection = alice.connect(aliceEvents);
             ChatConnection bobConnection = bob.connect(bobEvents);
             ChatConnection carolConnection = carol.connect(carolEvents)) {
            assertThat(bobConnection.isOpen() && carolConnection.isOpen()).isTrue();

            // A new dialog is announced to both of its members, each with their own view of it.
            long direct = alice.api().openDirect("boris").id();
            assertThat(bobEvents.nextChat()).satisfies(chat -> {
                assertThat(chat.id()).isEqualTo(direct);
                assertThat(chat.title()).isEqualTo("anna");
            });
            assertThat(aliceEvents.nextChat().title()).isEqualTo("boris");

            aliceConnection.sendMessage(direct, "for boris only");
            assertThat(bobEvents.nextMessage().text()).isEqualTo("for boris only");
            assertThat(aliceEvents.nextMessage().text()).isEqualTo("for boris only");

            // A marker in the general chat: everything sent to clara before it has arrived by now.
            aliceConnection.sendMessage(alice.generalChat(), "for everyone");
            ChatMessagePayload firstForCarol = carolEvents.nextMessage();
            assertThat(firstForCarol.text()).as("clara got nothing from the dialog").isEqualTo("for everyone");
            assertThat(carolEvents.chats).as("clara was not told about the dialog").isEmpty();

            // Clara is added to a group: from then on she is told about it and gets its messages.
            long group = alice.api().createGroup("Trio", List.of("boris")).id();
            assertThat(bobEvents.nextChat().id()).isEqualTo(group);
            aliceConnection.sendMessage(group, "before clara joined");
            assertThat(bobEvents.nextMessage().text()).isEqualTo("for everyone");
            assertThat(bobEvents.nextMessage().text()).isEqualTo("before clara joined");
            alice.api().addMember(group, "clara");
            ChatSummary announced = carolEvents.nextChat();
            assertThat(announced.id()).isEqualTo(group);
            assertThat(announced.members()).containsExactly("anna", "boris", "clara");
            assertThat(announced.unreadCount()).as("what was written before she joined is not unread").isZero();
            assertThat(bobEvents.nextChat().memberCount()).as("members see the new member").isEqualTo(3);

            aliceConnection.sendMessage(group, "welcome clara");
            assertThat(carolEvents.nextMessage().text()).isEqualTo("welcome clara");
            assertThat(carolEvents.messages).as("nothing from before she joined was pushed").isEmpty();
            assertThat(texts(carol.api().messages(group, null, null, 50))).as("but a member may read the history")
                    .containsExactly("before clara joined", "welcome clara");
        }
    }

    @Test
    void logoutRevokesTheTokenAndClosesItsConnections() throws Exception {
        TestUser user = register("leaver");
        TestUser other = register("stayer");
        RecordingListener events = new RecordingListener();
        RecordingListener otherEvents = new RecordingListener();

        try (ChatConnection connection = user.connect(events);
             ChatConnection otherConnection = other.connect(otherEvents)) {
            user.api().logout();

            assertThat(events.nextDisconnect().problem()).isEqualTo(ConnectionProblem.REJECTED);
            assertThat(connection.isOpen()).isFalse();
            assertCode(ErrorCodes.UNAUTHORIZED, () -> user.api().me());
            assertCode(ErrorCodes.UNAUTHORIZED, () -> user.api().chats());
            assertCode(ErrorCodes.UNAUTHORIZED, () -> user.connect(new RecordingListener()));
            assertThat(jdbc.sql("SELECT COUNT(*) FROM auth_tokens t JOIN users u ON u.id = t.user_id WHERE u.username = 'leaver'")
                    .query(Integer.class).single()).isZero();

            // Other sessions are not affected.
            assertThat(otherConnection.isOpen()).isTrue();
            assertThat(other.api().me().username()).isEqualTo("stayer");
        }
    }

    private TestUser register(String name) throws Exception {
        return TestUser.register(transport, server, name);
    }

    private int countMessages() {
        return jdbc.sql("SELECT COUNT(*) FROM messages").query(Integer.class).single();
    }
}
