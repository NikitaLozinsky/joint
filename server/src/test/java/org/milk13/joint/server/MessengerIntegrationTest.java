package org.milk13.joint.server;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.milk13.joint.server.ChatApiTest.assertCode;
import static org.milk13.joint.server.ChatApiTest.find;

import java.io.IOException;
import java.net.URI;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.milk13.joint.client.core.ApiException;
import org.milk13.joint.client.core.AuthClient;
import org.milk13.joint.client.core.ConnectionProblem;
import org.milk13.joint.client.core.Disconnect;
import org.milk13.joint.client.core.JointApi;
import org.milk13.joint.client.core.Messenger;
import org.milk13.joint.client.core.Messenger.Delivery;
import org.milk13.joint.client.core.Messenger.Line;
import org.milk13.joint.client.core.Messenger.State;
import org.milk13.joint.client.core.ServerAddress;
import org.milk13.joint.client.core.transport.Transport;
import org.milk13.joint.client.core.transport.WebSocketChannel;
import org.milk13.joint.client.jvm.ClientTransports;
import org.milk13.joint.client.jvm.TransportTestSupport;
import org.milk13.joint.protocol.ChatKinds;
import org.milk13.joint.protocol.ErrorCodes;
import org.milk13.joint.protocol.ProtocolConstants;
import org.milk13.joint.protocol.ProtocolConstants.Features;
import org.milk13.joint.protocol.Roles;
import org.milk13.joint.protocol.api.ChatSummary;
import org.milk13.joint.protocol.api.UserSummary;
import org.milk13.joint.protocol.api.CardRef;
import org.milk13.joint.protocol.api.CreateBoardRequest;
import org.milk13.joint.protocol.api.CreateCardRequest;
import org.milk13.joint.protocol.api.CreateColumnRequest;
import org.milk13.joint.protocol.api.MoveCardRequest;
import org.milk13.joint.protocol.api.MoveColumnRequest;
import org.milk13.joint.protocol.api.UpdateBoardRequest;
import org.milk13.joint.protocol.api.UpdateCardRequest;
import org.milk13.joint.protocol.api.UpdateColumnRequest;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

/**
 * {@link Messenger}, the state behind every user interface, against the real server: chat list,
 * conversations, unread counters, delivery states, reconnecting after a network loss, the
 * user's role.
 */
@Tag("integration")
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {"joint.mdns-enabled=false", "joint.beacon.enabled=false"})
@DirtiesContext
class MessengerIntegrationTest extends TransportTestSupport {

    private static final Duration WAIT = Duration.ofSeconds(10);

    @TempDir
    static Path dataDir;

    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry registry) {
        registry.add("joint.data-dir", dataDir::toString);
    }

    @LocalServerPort
    int port;

    final Transport transport = newTransport();
    final List<Messenger> opened = new CopyOnWriteArrayList<>();

    ServerAddress server;
    /** The first user of the test server; everyone else here is a plain member. */
    TestUser root;

    private static String ownerToken;

    // One server per class. Repeated logins of the same owner hit the real login limit.
    @BeforeAll
    static void registerOwner(@LocalServerPort int port) throws Exception {
        try (var client = ClientTransports.create()) {
            ownerToken = TestUser.owner(client, new ServerAddress("test", "localhost", port)).token();
        }
    }

    @BeforeEach
    void setUp() {
        server = new ServerAddress("test", "localhost", port);
        root = new TestUser(TestUser.OWNER_NAME, ownerToken, new JointApi(transport, server, ownerToken), transport, server);
    }

    @AfterEach
    void closeMessengers() {
        opened.forEach(messenger -> messenger.closeAndWait(5_000));
    }

    @Test
    void readsCapabilitiesFromOldAndNewServerResponses() throws Exception {
        String legacy = "{\"name\":\"test\",\"protocolVersion\":3}";
        AtomicReference<String> serverInfo = new AtomicReference<>(legacy);
        Transport network = new Transport() {
            @Override
            public HttpResult request(String method, URI uri, Map<String, String> headers, String jsonBody,
                                      Duration timeout) throws IOException, InterruptedException {
                if (uri.getPath().equals(ProtocolConstants.SERVER_INFO_PATH)) {
                    assertThat(headers).isEmpty();
                    return new HttpResult(200, serverInfo.get());
                }
                return transport.request(method, uri, headers, jsonBody, timeout);
            }

            @Override
            public WebSocketChannel openWebSocket(URI uri, Duration timeout, WebSocketChannel.Listener listener)
                    throws IOException, InterruptedException {
                return transport.openWebSocket(uri, timeout, listener);
            }
        };

        Messenger messenger = start(register("features-user"), network);
        assertThat(messenger.features()).isEmpty();
        assertThat(messenger.supports(Features.BOARDS)).isFalse();

        serverInfo.set("""
                {"name":"test","protocolVersion":3,"features":["boards","future_feature"]}
                """);
        messenger.reconnectNow();
        await("updated capabilities after reconnect",
                () -> messenger.state() == State.ONLINE && messenger.supports(Features.BOARDS));
        assertThat(messenger.features()).containsExactly(Features.BOARDS, "future_feature");
        assertThat(messenger.supports(Features.GIT)).isFalse();

        serverInfo.set("""
                {"name":"test","protocolVersion":3,"features":null}
                """);
        messenger.reconnectNow();
        await("capabilities reset", () -> messenger.state() == State.ONLINE && messenger.features().isEmpty());
    }

    @Test
    void twoUsersTalkInADirectChat() throws Exception {
        TestUser aliceUser = register("alice");
        TestUser bobUser = register("bob");
        Messenger alice = start(aliceUser, transport);
        Messenger bob = start(bobUser, transport);
        assertThat(alice.chats()).extracting(ChatSummary::kind).containsExactly(ChatKinds.GENERAL);
        assertThat(alice.users("").get(5, TimeUnit.SECONDS)).extracting(UserSummary::username).contains("bob");

        // Alice opens the dialog; bob's chat list gets it without asking.
        ChatSummary dialog = alice.openDirect("bob").get(5, TimeUnit.SECONDS);
        assertThat(alice.chats().get(0)).as("a new chat is first in the list").isEqualTo(dialog);
        await("bob sees the dialog", () -> bob.chat(dialog.id()).isPresent());
        assertThat(bob.chat(dialog.id()).orElseThrow().title()).isEqualTo("alice");

        alice.openChat(dialog.id());
        await("empty dialog loaded", () -> alice.conversation(dialog.id()).loaded());
        alice.send(dialog.id(), "Привет, bob");
        await("message delivered", () -> deliveredTexts(alice, dialog.id()).contains("Привет, bob")
                && alice.conversation(dialog.id()).lines().size() == 1);
        Line line = alice.conversation(dialog.id()).lines().get(0);
        assertThat(line.delivery()).isEqualTo(Delivery.DELIVERED);
        assertThat(line.author()).isEqualTo("alice");
        assertThat(line.messageId()).isNotNull();

        // Bob has not opened the dialog: one unread message, shown as the chat's last message.
        await("bob has an unread message", () -> bob.chat(dialog.id()).orElseThrow().unreadCount() == 1);
        assertThat(bob.chat(dialog.id()).orElseThrow().lastMessage().text()).isEqualTo("Привет, bob");
        assertThat(bob.unreadTotal()).isEqualTo(1);
        assertThat(bob.chats().get(0).id()).as("the chat with the newest message is first").isEqualTo(dialog.id());
        assertThat(bob.conversation(dialog.id()).loaded()).isFalse();

        // A second session starts with the same unread message and never opens the dialog.
        FlakyNetwork network = new FlakyNetwork(newTransport());
        var login = new AuthClient(network, server).login(bobUser.name(), TestUser.PASSWORD);
        assertThat(login.token().equals(bobUser.token())).as("distinct sessions").isFalse();
        Messenger second = new Messenger(network, server, login.username(), login.token(), new Messenger.Listener() { });
        opened.add(second);
        second.setAutoReconnect(false);
        second.start();
        await("second session sees one unread", () -> second.state() == State.ONLINE && second.unreadTotal() == 1);

        // Bob opens it: the history is loaded, the message is read (also on the server).
        bob.openChat(dialog.id());
        await("bob read the message", () -> bob.conversation(dialog.id()).loaded()
                && bob.chat(dialog.id()).orElseThrow().unreadCount() == 0);
        assertThat(deliveredTexts(bob, dialog.id())).containsExactly("Привет, bob");
        await("read mark stored on the server", () -> find(bobUser.api().chats(), dialog.id()).unreadCount() == 0);

        await("read mark pushed to the other session", () -> second.unreadTotal() == 0
                && second.chat(dialog.id()).orElseThrow().lastReadMessageId() == line.messageId());

        network.goDown();
        await("second session disconnected", () -> second.state() == State.OFFLINE);

        // While bob is looking at the dialog, new messages are read at once.
        alice.send(dialog.id(), "Ты тут?");
        await("second message shown to bob", () -> deliveredTexts(bob, dialog.id()).size() == 2);
        long latest = lines(bob, dialog.id()).get(1).messageId();
        assertThat(latest).isGreaterThan(line.messageId());
        await("second read mark stored before reconnect", () -> {
            ChatSummary chat = find(bobUser.api().chats(), dialog.id());
            return chat.lastReadMessageId() == latest && chat.unreadCount() == 0;
        });
        assertThat(bob.chat(dialog.id()).orElseThrow().unreadCount()).isZero();

        network.comeBack();
        second.reconnectNow();
        await("missed read mark restored", () -> second.state() == State.ONLINE
                && second.chat(dialog.id()).orElseThrow().lastReadMessageId() == latest);
        assertThat(second.unreadTotal()).isZero();
        assertThat(second.conversation(dialog.id()).loaded()).isFalse();

        bobUser.api().markRead(dialog.id(), line.messageId());
        ChatSummary stored = find(bobUser.api().chats(), dialog.id());
        assertThat(stored.lastReadMessageId()).isEqualTo(latest);
        assertThat(stored.unreadCount()).isZero();

        // After bob looks away, they count as unread again.
        bob.closeChat();
        alice.send(dialog.id(), "Ладно, позже");
        await("unread after looking away", () -> bob.chat(dialog.id()).orElseThrow().unreadCount() == 1);
        long third = lines(bob, dialog.id()).get(2).messageId();
        await("only the new message is unread on the other session", () -> second.unreadTotal() == 1
                && second.chat(dialog.id()).orElseThrow().lastMessage().messageId() == third);
        assertThat(second.chat(dialog.id()).orElseThrow().lastReadMessageId()).isEqualTo(latest);
        assertThat(deliveredTexts(bob, dialog.id())).containsExactly("Привет, bob", "Ты тут?", "Ладно, позже");
    }

    @Test
    void groupCreatedByOneUserAppearsForItsMembers() throws Exception {
        Messenger owner = start(register("gina"), transport);
        Messenger member = start(register("hugo"), transport);
        Messenger stranger = start(register("ivan"), transport);

        ChatSummary group = owner.createGroup("Команда", List.of("hugo")).get(5, TimeUnit.SECONDS);
        await("member sees the group", () -> member.chat(group.id()).isPresent());
        owner.openChat(group.id());
        owner.send(group.id(), "Всем привет");
        await("member got the message", () -> member.chat(group.id()).orElseThrow().unreadCount() == 1);
        assertThat(stranger.chat(group.id())).isEmpty();

        // A non-member is refused, and sees the reason on the message it tried to send.
        stranger.send(group.id(), "можно к вам?");
        await("refused", () -> lines(stranger, group.id()).stream().anyMatch(line -> line.delivery() == Delivery.FAILED));
        Line refused = lines(stranger, group.id()).get(0);
        assertThat(refused.failureCode()).isEqualTo(ErrorCodes.FORBIDDEN);
        assertThat(stranger.state()).as("a refused message does not end the connection").isEqualTo(State.ONLINE);

        // Added by the owner, the stranger gets the group and its further messages.
        owner.addMember(group.id(), "ivan").get(5, TimeUnit.SECONDS);
        await("new member sees the group", () -> stranger.chat(group.id()).isPresent());
        assertThat(member.chat(group.id()).orElseThrow().unreadCount()).as("counter kept when the group changes").isEqualTo(1);
        stranger.retry(refused.localId());
        await("delivered after joining", () -> deliveredTexts(owner, group.id()).contains("можно к вам?"));
        assertThat(lines(stranger, group.id())).noneMatch(line -> line.delivery() != Delivery.DELIVERED);
    }

    @Test
    void messageTheServerRejectsStaysVisibleAsFailedUntilDismissed() throws Exception {
        TestUser user = register("writer");
        Messenger messenger = start(user, transport);
        long general = user.generalChat();
        messenger.openChat(general);
        await("loaded", () -> messenger.conversation(general).loaded());
        int before = lines(messenger, general).size();

        messenger.send(general, "x".repeat(ProtocolConstants.MAX_MESSAGE_LENGTH + 1));
        await("rejected", () -> lines(messenger, general).stream().anyMatch(line -> line.delivery() == Delivery.FAILED));
        Line failed = lines(messenger, general).get(lines(messenger, general).size() - 1);
        assertThat(failed.failureCode()).isEqualTo(ErrorCodes.BAD_REQUEST);
        assertThat(failed.messageId()).isNull();

        messenger.dismiss(failed.localId());
        await("dismissed", () -> lines(messenger, general).size() == before);
    }

    @Test
    void reconnectsAfterANetworkLossAndCatchesUp() throws Exception {
        TestUser aliceUser = register("anna");
        TestUser bobUser = register("boris");
        FlakyNetwork bobNetwork = new FlakyNetwork(transport);
        Messenger alice = start(aliceUser, transport);
        Messenger bob = start(bobUser, bobNetwork);
        long dialog = alice.openDirect("boris").get(5, TimeUnit.SECONDS).id();
        alice.openChat(dialog);
        bob.openChat(dialog);
        alice.send(dialog, "before the outage");
        await("first message at bob", () -> deliveredTexts(bob, dialog).contains("before the outage"));
        // The conversation is published before the server receives Bob's read mark.
        await("bob's first read mark stored", () -> find(bobUser.api().chats(), dialog).lastReadMessageId() > 0);

        // Bob's network goes away: he notices, and what he writes meanwhile is marked as not sent.
        bobNetwork.goDown();
        await("bob is offline", () -> bob.state() == State.OFFLINE);
        assertThat(bob.problem().problem()).isEqualTo(ConnectionProblem.CONNECTION_LOST);
        bob.send(dialog, "written while offline");
        bob.send(dialog, "second offline message");
        await("both marked as failed", () -> lines(bob, dialog).stream()
                .filter(line -> line.delivery() == Delivery.FAILED).count() == 2);
        Line failed = lines(bob, dialog).get(lines(bob, dialog).size() - 1);
        assertThat(failed.failureCode()).isEqualTo(Messenger.FAILURE_OFFLINE);
        // Alice keeps writing, also in a chat bob has never opened.
        for (int i = 1; i <= 3; i++) {
            alice.send(dialog, "during the outage " + i);
        }
        long general = aliceUser.generalChat();
        alice.send(general, "news for everyone");
        await("alice's messages stored", () -> find(bobUser.api().chats(), dialog).unreadCount() == 3);
        Thread.sleep(300); // a few failed attempts of bob to reconnect
        assertThat(bob.state()).isEqualTo(State.OFFLINE);
        assertThat(bob.problem().problem()).isEqualTo(ConnectionProblem.UNREACHABLE);

        // The network is back: bob reconnects on his own and gets everything exactly once.
        bobNetwork.comeBack();
        await("bob is online again", () -> bob.state() == State.ONLINE);
        await("bob caught up and offline messages delivered", () -> deliveredTexts(bob, dialog).size() == 6);
        assertThat(deliveredTexts(bob, dialog)).containsExactly("before the outage", "during the outage 1",
                "during the outage 2", "during the outage 3", "written while offline", "second offline message");
        await("the open dialog is read", () -> bob.chat(dialog).orElseThrow().unreadCount() == 0);
        assertThat(bob.chat(general).orElseThrow().unreadCount()).as("the other chat has an unread message").isEqualTo(1);
        assertThat(bob.chat(general).orElseThrow().lastMessage().text()).isEqualTo("news for everyone");

        // No manual retry is needed; the original creation order is preserved.
        await("retried messages delivered", () -> deliveredTexts(alice, dialog).contains("second offline message"));
        await("no pending lines left", () -> lines(bob, dialog).stream().allMatch(line -> line.delivery() == Delivery.DELIVERED));
        assertThat(deliveredTexts(bob, dialog)).endsWith("written while offline", "second offline message");
    }

    @Test
    void retriesAStoredMessageWhenItsAckWasLost() throws Exception {
        TestUser author = register("ack-author");
        TestUser reader = register("ack-reader");
        FlakyNetwork network = new FlakyNetwork(transport);
        Messenger sender = start(author, network);
        long group = sender.createGroup("Lost confirmation", List.of(reader.name())).get(5, TimeUnit.SECONDS).id();
        sender.openChat(group);
        await("sender loaded the chat", () -> sender.conversation(group).loaded());
        RecordingListener observed = new RecordingListener();

        try (var observer = reader.connect(observed)) {
            network.dropNextAck.set(true);
            sender.send(group, "stored once");
            var original = observed.nextMessage();
            await("the transport discarded the ack", () -> !network.dropNextAck.get());

            network.goDown();
            await("send failed after the connection dropped",
                    () -> lines(sender, group).stream().anyMatch(line -> line.delivery() == Delivery.FAILED));
            network.comeBack();
            await("sender reconnected", () -> sender.state() == State.ONLINE);
            await("retry confirmed with one delivered line",
                    () -> lines(sender, group).size() == 1 && lines(sender, group).get(0).delivery() == Delivery.DELIVERED);
            assertThat(lines(sender, group).get(0).messageId()).isEqualTo(original.messageId());
            assertThat(reader.api().messages(group, null, null, 50)).containsExactly(original);

            observer.sendMessage(group, "after the retry");
            assertThat(observed.nextMessage().text()).isEqualTo("after the retry");
        }
    }

    @Test
    void endsAsSignedOutWhenTheSessionIsRevoked() throws Exception {
        TestUser user = register("leaver");
        Messenger messenger = start(user, transport);

        // The same session is ended elsewhere (for example "log out" on another window of the app).
        user.api().logout();

        await("signed out", () -> messenger.state() == State.SIGNED_OUT);
        Thread.sleep(300);
        assertThat(messenger.state()).as("no further reconnect attempts").isEqualTo(State.SIGNED_OUT);
    }

    @Test
    void logoutEndsTheSessionOnTheServer() throws Exception {
        TestUser user = register("quitter");
        Messenger messenger = start(user, transport);

        messenger.logout().get(5, TimeUnit.SECONDS);

        assertThat(messenger.state()).isEqualTo(State.CLOSED);
        ChatApiTest.assertCode(ErrorCodes.UNAUTHORIZED, () -> user.api().me());
    }

    @Test
    void roleIsKnownOnceConnectedAndFollowsChangesAlsoThoseMadeWhileOffline() throws Exception {
        TestUser user = register("role-user");
        FlakyNetwork network = new FlakyNetwork(transport);
        List<String> rolesSeen = new CopyOnWriteArrayList<>();
        Messenger[] self = new Messenger[1];
        Messenger messenger = new Messenger(network, server, user.name(), user.token(), new Messenger.Listener() {
            @Override
            public void onRoleChanged() {
                rolesSeen.add(self[0].role());
            }
        });
        self[0] = messenger;
        assertThat(messenger.role()).as("not known before the first connection").isNull();
        messenger.setRetryDelaysMillis(50, 100);
        opened.add(messenger);
        messenger.start();
        await("online", () -> messenger.state() == State.ONLINE);
        assertThat(messenger.role()).isEqualTo(Roles.MEMBER);

        Messenger owner = start(root, transport);
        assertThat(owner.role()).isEqualTo(Roles.OWNER);
        assertThat(owner.users("role-user").get(5, TimeUnit.SECONDS))
                .containsExactly(new UserSummary("role-user", Roles.MEMBER));

        // A change made while the client is connected arrives at once.
        assertThat(owner.setRole("role-user", Roles.GUEST).get(5, TimeUnit.SECONDS))
                .isEqualTo(new UserSummary("role-user", Roles.GUEST));
        await("told about the new role", () -> Roles.GUEST.equals(messenger.role()));

        // What a guest may not do is refused by the server, and the client shows why.
        long general = messenger.chats().stream().filter(chat -> ChatKinds.GENERAL.equals(chat.kind()))
                .findFirst().orElseThrow().id();
        messenger.openChat(general);
        await("general chat loaded", () -> messenger.conversation(general).loaded());
        messenger.send(general, "may I write here?");
        await("message refused", () -> lines(messenger, general).stream()
                .anyMatch(line -> line.delivery() == Delivery.FAILED));
        Line refused = lines(messenger, general).get(lines(messenger, general).size() - 1);
        assertThat(refused.failureCode()).isEqualTo(ErrorCodes.FORBIDDEN);
        assertThatThrownBy(() -> messenger.users("").get(5, TimeUnit.SECONDS))
                .satisfies(e -> assertThat(((ApiException) e.getCause()).code()).isEqualTo(ErrorCodes.FORBIDDEN));
        assertThat(messenger.state()).as("a refused request does not end the session").isEqualTo(State.ONLINE);

        // A change made while this client had no connection is noticed when it is back.
        network.goDown();
        await("offline", () -> messenger.state() == State.OFFLINE);
        owner.setRole("role-user", Roles.ADMIN).get(5, TimeUnit.SECONDS);
        network.comeBack();
        await("administrator after reconnecting",
                () -> messenger.state() == State.ONLINE && Roles.ADMIN.equals(messenger.role()));
        assertThat(rolesSeen).containsExactly(Roles.MEMBER, Roles.GUEST, Roles.ADMIN);
        messenger.users("").get(5, TimeUnit.SECONDS); // wait for reconnect work before checking the refusal
        assertThat(lines(messenger, general)).contains(refused);
        assertThat(deliveredTexts(messenger, general)).doesNotContain("may I write here?");
        messenger.retry(refused.localId());
        await("the refused message is sent now", () -> deliveredTexts(messenger, general).contains("may I write here?"));

        // The client's own idea of its role decides nothing: a member's attempt is refused.
        Messenger member = start(register("role-plain"), transport);
        assertThatThrownBy(() -> member.setRole("role-user", Roles.GUEST).get(5, TimeUnit.SECONDS))
                .satisfies(e -> assertThat(((ApiException) e.getCause()).code()).isEqualTo(ErrorCodes.FORBIDDEN));
        assertThat(root.api().users("role-user")).containsExactly(new UserSummary("role-user", Roles.ADMIN));
    }

    // --- helpers ---------------------------------------------------------------------------

    @Test
    void removalRevokesAllSessionsAndBoardAccessUntilReadmitted() throws Exception {
        var original = register("former-owner");
        var next = register("next-owner");
        var first = start(original, transport);
        var second = start(next, transport);
        long chat = first.createGroup("Team", List.of(next.name())).get(5, TimeUnit.SECONDS).id();
        first.openChat(chat);
        first.send(chat, "before");
        await("stored", () -> deliveredTexts(first, chat).contains("before"));
        var board = original.api().createBoard(new CreateBoardRequest(chat, "Group board", "kanban", null));
        long id = board.boardId();
        first.boards().openBoard(id).get(5, TimeUnit.SECONDS);
        var task = new CreateCardRequest(board.columns().getFirst().id(), "Task", "", original.name());
        original.api().createCard(id, task);
        assertThat(original.api().assignedCards()).hasSize(1);
        first.transferOwnership(chat, next.name()).get(5, TimeUnit.SECONDS);
        await("transfer", () -> second.chat(chat).map(c -> next.name().equals(c.owner())).orElse(false));
        assertCode(ErrorCodes.FORBIDDEN, () -> original.api().renameGroup(chat, "Forbidden"));
        assertCode(ErrorCodes.FORBIDDEN, () -> original.api().updateBoard(id, new UpdateBoardRequest("Forbidden")));
        second.renameGroup(chat, "Renamed").get(5, TimeUnit.SECONDS);
        await("rename", () -> first.chat(chat).orElseThrow().title().equals("Renamed"));

        var events = new RecordingListener();
        try (var extra = original.connect(events)) {
            second.removeMember(chat, original.name()).get(5, TimeUnit.SECONDS);
            assertThat(events.removed.poll(5, TimeUnit.SECONDS)).isEqualTo(chat);
            await("evicted", () -> first.chats().stream().noneMatch(c -> c.id() == chat)
                    && first.conversation(chat).lines().isEmpty() && first.boards().list().isEmpty());
            await("remaining member", () -> second.chat(chat).orElseThrow().memberCount() == 1);
            assertThat(first.boards().board(id)).isEmpty();
            assertThatThrownBy(() -> first.boards().openBoard(id).get(5, TimeUnit.SECONDS))
                    .hasCauseInstanceOf(ApiException.class);
            assertCode(ErrorCodes.FORBIDDEN, () -> original.api().messages(chat, null, null, 1));
            assertCode(ErrorCodes.FORBIDDEN, () -> original.api().markRead(chat, 1));
            assertCode(ErrorCodes.FORBIDDEN, () -> original.api().boards(chat));
            assertCode(ErrorCodes.FORBIDDEN, () -> original.api().board(id));
            assertCode(ErrorCodes.FORBIDDEN, () -> original.api().createCard(id, task));
            assertThat(original.api().boards(null)).isEmpty();
            assertThat(original.api().assignedCards()).isEmpty();
            next.api().updateBoard(id, new UpdateBoardRequest("Private"));
            second.send(chat, "after");
            await("new message stored", () -> find(next.api().chats(), chat).lastMessage().text().equals("after"));
            extra.sendMessage(chat, "refused");
            assertThat(events.nextError().code()).isEqualTo(ErrorCodes.FORBIDDEN);
            assertThat(events.messages).isEmpty();
            assertThat(events.boards).isEmpty();
            assertThat(events.chats).isEmpty();
        }
        second.addMember(chat, original.name()).get(5, TimeUnit.SECONDS);
        await("readmitted", () -> first.boards().list().size() == 1);
        assertThat(first.boards().board(id)).isEmpty();
        first.removeMember(chat, original.name()).get(5, TimeUnit.SECONDS);
        assertThat(first.chat(chat)).isEmpty();
        assertThat(first.boards().list()).isEmpty();
    }

    @Test
    void boardsCatchUpAfterNetworkLoss() throws Exception {
        var network = new FlakyNetwork(transport);
        var reader = register("board-reader");
        Messenger first = start(root, transport);
        Messenger second = start(reader, network);
        long chat = first.createGroup("Project", List.of()).get(5, TimeUnit.SECONDS).id();
        var a = first.boards();
        var b = second.boards();
        var created = a.createBoard(new CreateBoardRequest(chat, "Plan", "kanban", null)).get(5, TimeUnit.SECONDS);
        long id = created.boardId();
        assertThat(b.list()).doesNotContain(created.summary());
        first.addMember(chat, reader.name()).get(5, TimeUnit.SECONDS);
        await("new chat brings its boards", () -> b.list().contains(created.summary()));
        assertThat(reader.api().boards(chat)).containsExactly(created.summary());
        assertThat(b.openBoard(id).get(5, TimeUnit.SECONDS)).isEqualTo(a.openBoard(id).get(5, TimeUnit.SECONDS));
        long todo = created.columns().getFirst().id();
        long done = created.columns().getLast().id();
        var task = new CreateCardRequest(todo, "Work", "Before", reader.name());
        var added = a.createCard(id, task).get(5, TimeUnit.SECONDS);
        long card = added.cards().getFirst().id();
        await("live update", () -> b.board(id).equals(a.board(id)));
        assertThat(b.assignedCards().get(5, TimeUnit.SECONDS)).extracting(CardRef::card).isEqualTo(added.cards());

        network.goDown();
        await("offline", () -> second.state() == State.OFFLINE);
        a.updateBoard(id, new UpdateBoardRequest("Milestone")).get(5, TimeUnit.SECONDS);
        a.updateCard(card, new UpdateCardRequest(null, "After", null)).get(5, TimeUnit.SECONDS);
        a.moveCard(card, new MoveCardRequest(done, null)).get(5, TimeUnit.SECONDS);
        assertThat(b.board(id)).isNotEqualTo(a.board(id));
        network.comeBack();
        second.reconnectNow();
        await("open board refreshed", () -> second.state() == State.ONLINE && b.board(id).equals(a.board(id)));
        assertThat(b.board(id)).contains(root.api().board(id));
        assertThat(b.list()).isEqualTo(a.list());
        assertThat(b.board(id).orElseThrow().summary().doneCount()).isOne();

        b.deleteCard(card).get(5, TimeUnit.SECONDS);
        long col = a.createColumn(id, new CreateColumnRequest("Notes", null)).get(5, TimeUnit.SECONDS)
                .columns().getFirst().id();
        a.updateColumn(col, new UpdateColumnRequest("Archive", true)).get(5, TimeUnit.SECONDS);
        a.moveColumn(col, new MoveColumnRequest(todo)).get(5, TimeUnit.SECONDS);
        a.deleteColumn(col).get(5, TimeUnit.SECONDS);
        await("column changes", () -> b.board(id).equals(a.board(id)));
        assertThat(a.board(id)).contains(root.api().board(id));
        a.deleteBoard(id).get(5, TimeUnit.SECONDS);
        await("deleted board gone", () -> b.board(id).isEmpty()
                && b.list().stream().noneMatch(s -> s.id() == id));
        assertThat(a.board(id)).isEmpty();
    }

    private TestUser register(String name) throws Exception {
        return TestUser.register(transport, server, name);
    }

    /** Starts a messenger with short reconnect waits and waits until it is online. */
    private Messenger start(TestUser user, Transport network) throws Exception {
        Messenger messenger = new Messenger(network, server, user.name(), user.token(), new Messenger.Listener() { });
        messenger.setRetryDelaysMillis(50, 100);
        opened.add(messenger);
        messenger.start();
        await(user.name() + " online", () -> messenger.state() == State.ONLINE);
        return messenger;
    }

    private static List<Line> lines(Messenger messenger, long chatId) {
        return messenger.conversation(chatId).lines();
    }

    private static List<String> deliveredTexts(Messenger messenger, long chatId) {
        return lines(messenger, chatId).stream().filter(line -> line.delivery() == Delivery.DELIVERED)
                .map(Line::text).toList();
    }

    private static void await(String what, Callable<Boolean> condition) throws Exception {
        long deadline = System.nanoTime() + WAIT.toNanos();
        while (!condition.call()) {
            if (System.nanoTime() > deadline) {
                throw new AssertionError("Timed out waiting for: " + what);
            }
            Thread.sleep(20);
        }
    }

    /** A network that can disappear: open connections break and new requests fail until it is back. */
    private static final class FlakyNetwork implements Transport {

        private final Transport real;
        private final List<Link> links = new CopyOnWriteArrayList<>();
        private final AtomicBoolean dropNextAck = new AtomicBoolean();
        private volatile boolean down;

        FlakyNetwork(Transport real) {
            this.real = real;
        }

        void goDown() {
            down = true;
            links.forEach(Link::cut);
            links.clear();
        }

        void comeBack() {
            down = false;
        }

        @Override
        public HttpResult request(String method, URI uri, Map<String, String> headers, String jsonBody, Duration timeout)
                throws IOException, InterruptedException {
            if (down) {
                throw new IOException("Network is unreachable");
            }
            return real.request(method, uri, headers, jsonBody, timeout);
        }

        @Override
        public WebSocketChannel openWebSocket(URI uri, Duration timeout, WebSocketChannel.Listener listener)
                throws IOException, InterruptedException {
            if (down) {
                throw new IOException("Network is unreachable");
            }
            Link link = new Link(listener);
            link.channel = real.openWebSocket(uri, timeout, link);
            links.add(link);
            return link.channel;
        }

        /** One WebSocket connection; when the network goes down it ends like a broken connection does. */
        private final class Link implements WebSocketChannel.Listener {

            private final WebSocketChannel.Listener listener;
            private volatile WebSocketChannel channel;
            private volatile boolean cut;

            Link(WebSocketChannel.Listener listener) {
                this.listener = listener;
            }

            void cut() {
                cut = true;
                channel.abort();
                listener.onFailure(new IOException("Connection reset"));
            }

            @Override
            public void onText(String message) {
                if (!cut && !(message.startsWith("{\"type\":\"ack\",") && dropNextAck.compareAndSet(true, false))) {
                    listener.onText(message);
                }
            }

            @Override
            public void onClosed(int statusCode, String reason) {
                if (!cut) {
                    listener.onClosed(statusCode, reason);
                }
            }

            @Override
            public void onFailure(Throwable error) {
                if (!cut) {
                    listener.onFailure(error);
                }
            }
        }
    }

    /** Only here to show that a problem carries a readable description. */
    @Test
    void disconnectReasonsAreReadable() {
        assertThat(new Disconnect(ConnectionProblem.NO_ANSWER, "no pong for 10 s").describe())
                .isEqualTo("No answer from the server (no pong for 10 s)");
        assertThat(new Disconnect(ConnectionProblem.UNREACHABLE, null).describe()).isEqualTo("Cannot reach the server");
    }
}
