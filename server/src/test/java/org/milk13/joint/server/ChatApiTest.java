package org.milk13.joint.server;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.milk13.joint.client.core.ApiException;
import org.milk13.joint.client.core.ChatConnection;
import org.milk13.joint.client.core.JointApi;
import org.milk13.joint.client.core.ServerAddress;
import org.milk13.joint.client.core.transport.Transport;
import org.milk13.joint.client.jvm.TransportTestSupport;
import org.milk13.joint.protocol.BuildInfo;
import org.milk13.joint.protocol.ChatKinds;
import org.milk13.joint.protocol.ErrorCodes;
import org.milk13.joint.protocol.ProtocolConstants;
import org.milk13.joint.protocol.api.ChatSummary;
import org.milk13.joint.protocol.api.ServerInfo;
import org.milk13.joint.protocol.api.UserSummary;
import org.milk13.joint.protocol.message.ChatMessagePayload;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

/**
 * The REST API of the chats, through the client library: chat list, direct chats, groups,
 * history, unread counters, users. What a user is <em>not</em> allowed to do is in
 * {@link ChatPermissionTest}.
 */
@Tag("integration")
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {"joint.mdns-enabled=false", "joint.beacon.enabled=false", "joint.server-name=Test Lab"})
@DirtiesContext
class ChatApiTest extends TransportTestSupport {

    @TempDir
    static Path dataDir;

    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry registry) {
        registry.add("joint.data-dir", dataDir::toString);
    }

    @LocalServerPort
    int port;

    final Transport transport = newTransport();

    ServerAddress server;

    @BeforeEach
    void setUp() {
        server = new ServerAddress("test", "localhost", port);
    }

    @Test
    void serverInfoNeedsNoToken() throws Exception {
        ServerInfo info = new JointApi(transport, server, null).serverInfo();

        assertThat(info.name()).isEqualTo("Test Lab");
        assertThat(info.protocolVersion()).isEqualTo(ProtocolConstants.PROTOCOL_VERSION);
        assertThat(info.features()).containsExactly("boards", "group-management", "admin");
        assertThat(info.registration()).isEqualTo(ProtocolConstants.RegistrationModes.OPEN);
        assertThat(info.version()).isEqualTo(BuildInfo.current().known() ? BuildInfo.current().full() : null);
    }

    @Test
    void newUserIsAMemberOfTheGeneralChatOnly() throws Exception {
        TestUser user = register("newcomer");

        List<ChatSummary> chats = user.api().chats();

        assertThat(chats).hasSize(1);
        ChatSummary general = chats.get(0);
        assertThat(general.kind()).isEqualTo(ChatKinds.GENERAL);
        assertThat(general.title()).isEqualTo("general");
        assertThat(general.memberCount()).isPositive();
        assertThat(general.members()).as("the general chat does not list everyone").isEmpty();
        assertThat(general.unreadCount()).as("what was written before the user registered is not unread").isZero();
        assertThat(user.api().me().username()).isEqualTo("newcomer");
    }

    @Test
    void directChatExistsOncePerPairAndIsShownUnderTheOtherUsersName() throws Exception {
        TestUser ann = register("ann");
        TestUser ben = register("Ben");

        ChatSummary forAnn = ann.api().openDirect("ben"); // names ignore case
        ChatSummary forBen = ben.api().openDirect("ann");

        assertThat(forBen.id()).as("the same dialog from both sides").isEqualTo(forAnn.id());
        assertThat(ann.api().openDirect("Ben").id()).as("opening again returns the existing dialog").isEqualTo(forAnn.id());
        assertThat(forAnn.kind()).isEqualTo(ChatKinds.DIRECT);
        assertThat(forAnn.title()).isEqualTo("Ben");
        assertThat(forAnn.peer()).isEqualTo("Ben");
        assertThat(forBen.title()).isEqualTo("ann");
        assertThat(forAnn.members()).containsExactly("ann", "Ben");
        assertThat(forAnn.memberCount()).isEqualTo(2);
        assertThat(forAnn.owner()).isNull();
        assertThat(forAnn.lastMessage()).isNull();
        assertThat(ben.api().chats()).extracting(ChatSummary::id).contains(forAnn.id());
    }

    @Test
    void groupHasAnOwnerWhoCanAddMembers() throws Exception {
        TestUser owner = register("gina");
        TestUser member = register("hugo");
        TestUser later = register("ivan");

        ChatSummary group = owner.api().createGroup("  Команда А  ", List.of("hugo", "HUGO"));

        assertThat(group.kind()).isEqualTo(ChatKinds.GROUP);
        assertThat(group.title()).isEqualTo("Команда А");
        assertThat(group.owner()).isEqualTo("gina");
        assertThat(group.members()).containsExactly("gina", "hugo");
        assertThat(member.api().chats()).extracting(ChatSummary::id).contains(group.id());
        assertThat(later.api().chats()).extracting(ChatSummary::id).doesNotContain(group.id());

        ChatSummary extended = owner.api().addMember(group.id(), "ivan");

        assertThat(extended.members()).containsExactly("gina", "hugo", "ivan");
        assertThat(extended.memberCount()).isEqualTo(3);
        assertThat(later.api().chats()).extracting(ChatSummary::title).contains("Команда А");
        assertThat(owner.api().addMember(group.id(), "ivan").memberCount()).as("adding twice changes nothing").isEqualTo(3);
        // Two groups may have the same title.
        assertThat(owner.api().createGroup("Команда А", List.of()).id()).isNotEqualTo(group.id());
    }

    @Test
    void historyIsReadInPagesInBothDirections() throws Exception {
        TestUser user = register("pager");
        long chat = user.api().createGroup("Pages", List.of()).id();
        RecordingListener events = new RecordingListener();
        try (ChatConnection connection = user.connect(events)) {
            for (int i = 1; i <= 7; i++) {
                connection.sendMessage(chat, "m" + i);
                events.nextAck();
            }
        }
        JointApi api = user.api();

        List<ChatMessagePayload> newest = api.messages(chat, null, null, 3);
        assertThat(texts(newest)).containsExactly("m5", "m6", "m7");

        List<ChatMessagePayload> older = api.messages(chat, newest.get(0).messageId(), null, 3);
        assertThat(texts(older)).containsExactly("m2", "m3", "m4");
        assertThat(texts(api.messages(chat, older.get(0).messageId(), null, 3))).containsExactly("m1");

        // Forward from a known message: the first ones after it, to catch up without gaps.
        List<ChatMessagePayload> afterM1 = api.messages(chat, null, older.get(0).messageId() - 1, 2);
        assertThat(texts(afterM1)).containsExactly("m2", "m3");
        assertThat(texts(api.messages(chat, null, newest.get(2).messageId(), 50))).isEmpty();
        assertThat(texts(api.messages(chat, null, null, ProtocolConstants.MAX_HISTORY_PAGE))).hasSize(7);
    }

    @Test
    void unreadCounterCountsOtherUsersMessagesAfterTheReadMark() throws Exception {
        TestUser kate = register("kate");
        TestUser liam = register("liam");
        long chat = kate.api().openDirect("liam").id();
        RecordingListener events = new RecordingListener();
        try (ChatConnection connection = kate.connect(events)) {
            for (String text : List.of("one", "two", "three")) {
                connection.sendMessage(chat, text);
                events.nextAck();
            }
        }

        ChatSummary forLiam = find(liam.api().chats(), chat);
        assertThat(forLiam.unreadCount()).isEqualTo(3);
        assertThat(forLiam.lastMessage().text()).isEqualTo("three");
        assertThat(forLiam.lastMessage().author()).isEqualTo("kate");
        assertThat(find(kate.api().chats(), chat).unreadCount()).as("own messages are never unread").isZero();

        List<ChatMessagePayload> messages = liam.api().messages(chat, null, null, 50);
        liam.api().markRead(chat, messages.get(1).messageId());
        assertThat(find(liam.api().chats(), chat).unreadCount()).isEqualTo(1);

        liam.api().markRead(chat, messages.get(0).messageId());
        assertThat(find(liam.api().chats(), chat).unreadCount()).as("the read mark never moves back").isEqualTo(1);

        liam.api().markRead(chat, Long.MAX_VALUE);
        ChatSummary read = find(liam.api().chats(), chat);
        assertThat(read.unreadCount()).isZero();
        assertThat(read.lastReadMessageId()).as("not past the newest message").isEqualTo(messages.get(2).messageId());
    }

    @Test
    void chatListStartsWithTheMostRecentlyActiveChat() throws Exception {
        TestUser user = register("sorter");
        long first = user.api().createGroup("First", List.of()).id();
        Thread.sleep(5); // creation times are stored in milliseconds
        long second = user.api().createGroup("Second", List.of()).id();
        assertThat(user.api().chats()).extracting(ChatSummary::id).startsWith(second, first);

        RecordingListener events = new RecordingListener();
        try (ChatConnection connection = user.connect(events)) {
            Thread.sleep(5);
            connection.sendMessage(first, "activity");
            events.nextAck();
        }

        assertThat(user.api().chats()).extracting(ChatSummary::id).startsWith(first, second);
    }

    @Test
    void userSearchFindsOtherUsersByAPartOfTheName() throws Exception {
        TestUser searcher = register("search_me");
        register("search_you");
        register("searchXyou");

        assertThat(names(searcher.api().users("SEARCH"))).contains("search_you", "searchXyou").doesNotContain("search_me");
        // "_" is a letter of the name here, not a wildcard for any character.
        assertThat(names(searcher.api().users("search_"))).contains("search_you").doesNotContain("searchXyou");
        assertThat(names(searcher.api().users("no-such-user-%"))).isEmpty();
        assertThat(names(searcher.api().users(""))).contains("search_you").doesNotContain("search_me")
                .isSortedAccordingTo(String.CASE_INSENSITIVE_ORDER);
    }

    @Test
    void responsesLeaveNullFieldsOutLikeWebSocketMessages() throws Exception {
        TestUser user = register("format");
        user.api().openDirect(register("format2").name());

        Transport.HttpResult response = transport.request("GET", server.httpUri(ProtocolConstants.CHATS_PATH),
                Map.of(ProtocolConstants.AUTHORIZATION_HEADER, ProtocolConstants.BEARER_PREFIX + user.token()),
                null, Duration.ofSeconds(5));

        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(response.body()).contains("\"kind\":\"direct\"").contains("\"peer\":\"format2\"")
                .doesNotContain("null").doesNotContain("\"owner\"").doesNotContain("\"lastMessage\"");
    }

    @Test
    void invalidRequestsAreRejectedWithoutSideEffects() throws Exception {
        TestUser user = register("strict");
        JointApi api = user.api();
        int chatsBefore = api.chats().size();
        long general = user.generalChat();

        assertCode(ErrorCodes.BAD_REQUEST, () -> api.createGroup("   ", List.of()));
        assertCode(ErrorCodes.BAD_REQUEST,
                () -> api.createGroup("x".repeat(ProtocolConstants.MAX_GROUP_TITLE_LENGTH + 1), List.of()));
        assertCode(ErrorCodes.NOT_FOUND, () -> api.createGroup("Half", List.of("nobody-here")));
        assertCode(ErrorCodes.BAD_REQUEST, () -> api.openDirect("strict"));
        assertCode(ErrorCodes.NOT_FOUND, () -> api.openDirect("nobody-here"));
        assertCode(ErrorCodes.BAD_REQUEST, () -> api.openDirect(" "));
        assertCode(ErrorCodes.BAD_REQUEST, () -> api.messages(general, null, null, 0));
        assertCode(ErrorCodes.BAD_REQUEST,
                () -> api.messages(general, null, null, ProtocolConstants.MAX_HISTORY_PAGE + 1));
        assertThat(api.chats()).as("no chat was created by a rejected request").hasSize(chatsBefore);

        Map<String, String> auth = Map.of(ProtocolConstants.AUTHORIZATION_HEADER,
                ProtocolConstants.BEARER_PREFIX + user.token());
        Duration timeout = Duration.ofSeconds(5);
        assertThat(transport.request("POST", server.httpUri(ProtocolConstants.CHATS_PATH), auth,
                "{\"kind\":\"channel\"}", timeout).statusCode()).isEqualTo(400);
        assertThat(transport.request("POST", server.httpUri(ProtocolConstants.CHATS_PATH), auth,
                "this is not JSON", timeout).statusCode()).isEqualTo(400);
        assertThat(transport.request("GET", server.httpUri("/api/chats/abc/messages"), auth, null, timeout)
                .statusCode()).isEqualTo(400);
        Transport.HttpResult unknownPath = transport.request("GET", server.httpUri("/api/no-such-path"), auth,
                null, timeout);
        assertThat(unknownPath.statusCode()).isEqualTo(404);
        assertThat(unknownPath.body()).contains("\"code\":\"not_found\"");
    }

    // --- helpers ---------------------------------------------------------------------------

    private TestUser register(String name) throws Exception {
        return TestUser.register(transport, server, name);
    }

    static ChatSummary find(List<ChatSummary> chats, long id) {
        return chats.stream().filter(chat -> chat.id() == id).findFirst().orElseThrow();
    }

    static List<String> texts(List<ChatMessagePayload> messages) {
        return messages.stream().map(ChatMessagePayload::text).toList();
    }

    private static List<String> names(List<UserSummary> users) {
        return users.stream().map(UserSummary::username).toList();
    }

    static void assertCode(String code, ThrowingCallable request) {
        assertThatThrownBy(request).isInstanceOfSatisfying(ApiException.class,
                e -> assertThat(e.code()).as(e.getMessage()).isEqualTo(code));
    }
}
