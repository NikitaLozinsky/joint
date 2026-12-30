package org.milk13.joint.server;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.milk13.joint.server.ChatApiTest.assertCode;
import static org.milk13.joint.server.ChatApiTest.find;
import static org.milk13.joint.server.ChatApiTest.texts;

import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.milk13.joint.client.core.ApiException;
import org.milk13.joint.client.core.ChatConnection;
import org.milk13.joint.client.core.ServerAddress;
import org.milk13.joint.client.core.transport.Transport;
import org.milk13.joint.client.jvm.TransportTestSupport;
import org.milk13.joint.protocol.ChatKinds;
import org.milk13.joint.protocol.ErrorCodes;
import org.milk13.joint.protocol.ProtocolConstants;
import org.milk13.joint.protocol.Roles;
import org.milk13.joint.protocol.api.ChatSummary;
import org.milk13.joint.protocol.api.UserSummary;
import org.milk13.joint.protocol.message.ErrorPayload;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

/**
 * The roles of the server (owner, administrator, member, guest), checked from outside through
 * the real API: what each role is refused, that a refused request changes nothing, and that a
 * role on the server opens no chat the user is not a member of.
 */
@Tag("integration")
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {"joint.mdns-enabled=false", "joint.beacon.enabled=false"})
@DirtiesContext
class RolePermissionTest extends TransportTestSupport {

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
    /** The first user of this server. */
    TestUser owner;

    @BeforeEach
    void setUp() throws Exception {
        server = new ServerAddress("test", "localhost", port);
        owner = TestUser.owner(transport, server);
    }

    @Test
    void theFirstUserOwnsTheServerAndTheNextOnesAreMembers() throws Exception {
        TestUser second = register("second");

        assertThat(owner.api().me()).isEqualTo(new UserSummary("root", Roles.OWNER));
        assertThat(second.api().me()).isEqualTo(new UserSummary("second", Roles.MEMBER));
        // The list of users shows the roles.
        assertThat(second.api().users("")).contains(new UserSummary("root", Roles.OWNER));
        assertThat(owner.api().users("second")).containsExactly(new UserSummary("second", Roles.MEMBER));
        assertThat(jdbc.sql("SELECT COUNT(*) FROM users WHERE role = 'owner'").query(Integer.class).single()).isEqualTo(1);
    }

    @Test
    void whoMayGiveWhichRole() throws Exception {
        // One user of every role who asks, and another one of every role whose role is to change.
        Map<String, TestUser> actors = Map.of(
                Roles.OWNER, owner,
                Roles.ADMIN, withRole("asks-as-admin", Roles.ADMIN),
                Roles.MEMBER, register("asks-as-member"),
                Roles.GUEST, withRole("asks-as-guest", Roles.GUEST));
        Map<String, String> targets = Map.of(
                Roles.OWNER, owner.name(), // there is only one owner: here the owner asks about themselves
                Roles.ADMIN, register("is-admin").name(),
                Roles.MEMBER, register("is-member").name(),
                Roles.GUEST, register("is-guest").name());
        // actor > role of the other user now > new role. Everything that is not listed is refused.
        Set<String> allowed = Set.of(
                "owner>admin>admin", "owner>admin>member", "owner>admin>guest",
                "owner>member>admin", "owner>member>member", "owner>member>guest",
                "owner>guest>admin", "owner>guest>member", "owner>guest>guest",
                "admin>member>member", "admin>member>guest",
                "admin>guest>member", "admin>guest>guest");

        int refused = 0;
        for (String actorRole : Roles.ALL) {
            for (String targetRole : Roles.ALL) {
                for (String newRole : Roles.ALL) {
                    String target = targets.get(targetRole);
                    storeRole(target, targetRole);
                    String change = actorRole + ">" + targetRole + ">" + newRole;
                    TestUser actor = actors.get(actorRole);

                    if (allowed.contains(change)) {
                        assertThat(actor.api().setRole(target, newRole)).as(change).isEqualTo(new UserSummary(target, newRole));
                        assertThat(storedRole(target)).as(change).isEqualTo(newRole);
                    } else {
                        assertThatThrownBy(() -> actor.api().setRole(target, newRole)).as(change)
                                .isInstanceOfSatisfying(ApiException.class,
                                        e -> assertThat(e.code()).as(change).isEqualTo(ErrorCodes.FORBIDDEN));
                        assertThat(storedRole(target)).as(change + " changed nothing").isEqualTo(targetRole);
                        refused++;
                    }
                }
            }
        }
        assertThat(refused).isEqualTo(4 * 4 * 4 - allowed.size());
        assertThat(storedRole(owner.name())).isEqualTo(Roles.OWNER);
    }

    @Test
    void rolesCannotBeChangedForOneselfOrToSomethingUnknown() throws Exception {
        TestUser admin = withRole("self-admin", Roles.ADMIN);
        TestUser member = register("self-member");

        // Also not to step down: the server would be left without an owner.
        assertCode(ErrorCodes.FORBIDDEN, () -> owner.api().setRole(owner.name(), Roles.ADMIN));
        assertCode(ErrorCodes.FORBIDDEN, () -> admin.api().setRole("self-admin", Roles.MEMBER));
        assertCode(ErrorCodes.FORBIDDEN, () -> admin.api().setRole("SELF-ADMIN", Roles.MEMBER)); // names ignore case
        assertCode(ErrorCodes.BAD_REQUEST, () -> owner.api().setRole("self-member", "superuser"));
        assertCode(ErrorCodes.BAD_REQUEST, () -> owner.api().setRole("self-member", "Owner"));
        Transport.HttpResult withoutRole = transport.request("PUT",
                server.httpUri(ProtocolConstants.userRolePath("self-member")),
                Map.of(ProtocolConstants.AUTHORIZATION_HEADER, ProtocolConstants.BEARER_PREFIX + owner.token()),
                "{}", TIMEOUT);
        assertThat(withoutRole.statusCode()).isEqualTo(400);
        assertCode(ErrorCodes.NOT_FOUND, () -> owner.api().setRole("no-such-user", Roles.GUEST));
        // Someone who may not change roles does not find out which names exist.
        assertCode(ErrorCodes.FORBIDDEN, () -> member.api().setRole("no-such-user", Roles.GUEST));
        assertCode(ErrorCodes.FORBIDDEN, () -> member.api().setRole("self-admin", Roles.GUEST));

        assertThat(storedRole(owner.name())).isEqualTo(Roles.OWNER);
        assertThat(storedRole("self-admin")).isEqualTo(Roles.ADMIN);
        assertThat(storedRole("self-member")).isEqualTo(Roles.MEMBER);
    }

    @Test
    void guestReadsTheGeneralChatButNeitherWritesToItNorStartsChats() throws Exception {
        TestUser member = register("g1-member");
        TestUser guest = withRole("g1-guest", Roles.GUEST);
        long general = guest.generalChat();
        int chatsBefore = count("chats");
        int messagesBefore = count("messages");
        RecordingListener memberEvents = new RecordingListener();
        RecordingListener guestEvents = new RecordingListener();

        try (ChatConnection memberConnection = member.connect(memberEvents);
             ChatConnection guestConnection = guest.connect(guestEvents)) {
            // Reading: live, from the history, and the read mark.
            memberConnection.sendMessage(general, "news for everyone");
            long newsId = guestEvents.nextMessage().messageId();
            assertThat(texts(guest.api().messages(general, null, null, 1))).containsExactly("news for everyone");
            guest.api().markRead(general, newsId);
            assertThat(find(guest.api().chats(), general).unreadCount()).isZero();

            // Writing is refused; the connection stays usable and nobody receives the message.
            String ref = guestConnection.sendMessage(general, "from a guest");
            ErrorPayload error = guestEvents.nextError();
            assertThat(error.ref()).isEqualTo(ref);
            assertThat(error.code()).isEqualTo(ErrorCodes.FORBIDDEN);
            memberConnection.sendMessage(general, "the next message");
            assertThat(memberEvents.nextMessage().text()).isEqualTo("news for everyone");
            assertThat(memberEvents.nextMessage().text()).isEqualTo("the next message");
            assertThat(guestEvents.nextMessage().text()).isEqualTo("the next message");
        }

        assertCode(ErrorCodes.FORBIDDEN, () -> guest.api().users(""));
        assertCode(ErrorCodes.FORBIDDEN, () -> guest.api().users("g1"));
        assertCode(ErrorCodes.FORBIDDEN, () -> guest.api().openDirect("g1-member"));
        // The same answer for a name that does not exist: a guest cannot find out who is here.
        assertCode(ErrorCodes.FORBIDDEN, () -> guest.api().openDirect("no-such-user"));
        assertCode(ErrorCodes.FORBIDDEN, () -> guest.api().createGroup("Guests only", List.of()));
        assertCode(ErrorCodes.FORBIDDEN, () -> guest.api().createGroup("Guests only", List.of("g1-member")));
        assertCode(ErrorCodes.FORBIDDEN, () -> guest.api().createGroup("", List.of("no-such-user")));

        assertThat(count("chats")).as("no chat was created").isEqualTo(chatsBefore);
        assertThat(count("messages")).as("only the member's two messages were stored").isEqualTo(messagesBefore + 2);
        assertThat(guest.api().chats()).extracting(ChatSummary::kind).containsExactly(ChatKinds.GENERAL);
        assertThat(member.api().chats()).extracting(ChatSummary::kind).containsExactly(ChatKinds.GENERAL);
    }

    @Test
    void guestTakesPartInTheChatsOthersBringThemInto() throws Exception {
        TestUser member = register("g2-member");
        TestUser guest = withRole("g2-guest", Roles.GUEST);
        long direct = member.api().openDirect("g2-guest").id();
        long group = member.api().createGroup("With a guest", List.of("g2-guest")).id();

        // The dialog exists already: the guest opens it, which creates nothing.
        assertThat(guest.api().openDirect("g2-member").id()).isEqualTo(direct);
        RecordingListener events = new RecordingListener();
        try (ChatConnection connection = guest.connect(events)) {
            connection.sendMessage(direct, "thank you");
            connection.sendMessage(group, "hello, group");
            events.nextAck();
            events.nextAck();
        }
        assertThat(texts(member.api().messages(direct, null, null, 50))).containsExactly("thank you");
        assertThat(texts(member.api().messages(group, null, null, 50))).containsExactly("hello, group");

        // But a guest does not decide who else is in a group.
        assertCode(ErrorCodes.FORBIDDEN, () -> guest.api().addMember(group, owner.name()));
        assertThat(find(member.api().chats(), group).members()).containsExactly("g2-guest", "g2-member");
    }

    @Test
    void aRoleOnTheServerOpensNoChatAndStaffManagesAGroupOnlyAsItsMember() throws Exception {
        TestUser admin = withRole("s-admin", Roles.ADMIN);
        TestUser creator = register("s-creator");
        TestUser member = register("s-member");
        register("s-newcomer");
        long group = creator.api().createGroup("Project", List.of("s-member")).id();
        long direct = creator.api().openDirect("s-member").id();
        RecordingListener events = new RecordingListener();
        try (ChatConnection connection = creator.connect(events)) {
            connection.sendMessage(group, "internal");
            connection.sendMessage(direct, "personal");
            events.nextAck();
            events.nextAck();
        }
        int messagesBefore = count("messages");

        // Neither the administrator nor the owner of the server is a member of these chats.
        for (TestUser staff : List.of(admin, owner)) {
            for (long chat : new long[] {group, direct}) {
                assertCode(ErrorCodes.FORBIDDEN, () -> staff.api().messages(chat, null, null, 50));
                assertCode(ErrorCodes.FORBIDDEN, () -> staff.api().markRead(chat, 1));
                assertCode(ErrorCodes.FORBIDDEN, () -> staff.api().addMember(chat, staff.name()));
                assertCode(ErrorCodes.FORBIDDEN, () -> staff.api().addMember(chat, "s-newcomer"));
            }
            assertThat(staff.api().chats()).extracting(ChatSummary::id).doesNotContain(group, direct);
            RecordingListener staffEvents = new RecordingListener();
            try (ChatConnection connection = staff.connect(staffEvents)) {
                connection.sendMessage(group, "let me in");
                assertThat(staffEvents.nextError().code()).isEqualTo(ErrorCodes.FORBIDDEN);
            }
        }
        // A plain member of the group does not add anyone.
        assertCode(ErrorCodes.FORBIDDEN, () -> member.api().addMember(group, "s-newcomer"));
        assertThat(find(creator.api().chats(), group).members()).containsExactly("s-creator", "s-member");
        assertThat(count("messages")).isEqualTo(messagesBefore);

        // Once the administrator has been added, they manage the group like its owner does.
        creator.api().addMember(group, "s-admin");
        assertThat(admin.api().addMember(group, "s-newcomer").members())
                .containsExactly("s-admin", "s-creator", "s-member", "s-newcomer");

        // The creator of a group who has become a guest no longer adds members, and is not
        // told whether a name exists.
        admin.api().setRole("s-creator", Roles.GUEST);
        assertCode(ErrorCodes.FORBIDDEN, () -> creator.api().addMember(group, owner.name()));
        assertCode(ErrorCodes.FORBIDDEN, () -> creator.api().addMember(group, "no-such-user"));
        assertThat(find(member.api().chats(), group).memberCount()).isEqualTo(4);
    }

    @Test
    void groupManagementRequiresMembershipAndProtectsTheOwner() throws Exception {
        var creator = register("manage-creator");
        var member = register("manage-member");
        var guest = register("manage-guest");
        owner.api().setRole(guest.name(), Roles.GUEST);
        long id = creator.api().createGroup("Team", List.of(member.name(), guest.name())).id();
        var before = find(creator.api().chats(), id);
        var events = new RecordingListener();
        try (var observer = creator.connect(events)) {
            assertCode(ErrorCodes.FORBIDDEN, () -> owner.api().renameGroup(id, "Outside"));
            assertCode(ErrorCodes.FORBIDDEN, () -> owner.api().removeMember(id, member.name()));
            assertCode(ErrorCodes.FORBIDDEN, () -> member.api().renameGroup(id, "Mine"));
            assertCode(ErrorCodes.FORBIDDEN, () -> member.api().removeMember(id, guest.name()));
            assertCode(ErrorCodes.FORBIDDEN, () -> creator.api().removeMember(id, creator.name()));
            assertCode(ErrorCodes.BAD_REQUEST, () -> creator.api().transferOwnership(id, "MANAGE-CREATOR"));
            assertCode(ErrorCodes.BAD_REQUEST, () -> creator.api().transferOwnership(id, guest.name()));
            assertCode(ErrorCodes.BAD_REQUEST, () -> creator.api().transferOwnership(id, owner.name()));
            assertCode(ErrorCodes.BAD_REQUEST, () -> creator.api().renameGroup(id, "   "));
            assertCode(ErrorCodes.BAD_REQUEST, () -> creator.api().renameGroup(creator.generalChat(), "Other"));
            assertThat(find(creator.api().chats(), id)).isEqualTo(before);
            observer.sendMessage(id, "still a member");
            events.nextAck();
            assertThat(events.removed).isEmpty();
            assertThat(events.chats).isEmpty();
        }
        long direct = creator.api().openDirect(member.name()).id();
        assertCode(ErrorCodes.BAD_REQUEST, () -> creator.api().removeMember(direct, member.name()));
        assertThat(find(creator.api().chats(), id).title()).isEqualTo("Team");
        creator.api().addMember(id, owner.name());
        assertCode(ErrorCodes.FORBIDDEN, () -> owner.api().removeMember(id, creator.name()));
        assertCode(ErrorCodes.FORBIDDEN, () -> owner.api().transferOwnership(id, member.name()));
        assertThat(owner.api().renameGroup(id, "  New title ").title()).isEqualTo("New title");
        guest.api().removeMember(id, guest.name());
        assertThat(find(owner.api().chats(), id).members()).doesNotContain(guest.name());
        owner.api().removeMember(id, member.name());
        assertThat(find(creator.api().chats(), id).members()).containsExactlyInAnyOrder(creator.name(), owner.name());
    }

    @Test
    void aNewRoleAppliesAtOnceAlsoOnOpenConnections() throws Exception {
        TestUser user = register("live-user");
        TestUser other = register("live-other");
        long general = user.generalChat();
        RecordingListener events = new RecordingListener();
        RecordingListener otherEvents = new RecordingListener();

        try (ChatConnection connection = user.connect(events);
             ChatConnection otherConnection = other.connect(otherEvents)) {
            connection.sendMessage(general, "as a member");
            events.nextAck();

            // Made a guest: the user's devices are told, and the open connection may no longer write.
            owner.api().setRole("live-user", Roles.GUEST);
            assertThat(events.nextUser()).isEqualTo(new UserSummary("live-user", Roles.GUEST));
            connection.sendMessage(general, "as a guest");
            assertThat(events.nextError().code()).isEqualTo(ErrorCodes.FORBIDDEN);
            assertCode(ErrorCodes.FORBIDDEN, () -> user.api().users(""));
            assertThat(user.api().me().role()).isEqualTo(Roles.GUEST);

            // Made a member again: writing works on the same connection, with the same token.
            owner.api().setRole("live-user", Roles.MEMBER);
            assertThat(events.nextUser().role()).isEqualTo(Roles.MEMBER);
            connection.sendMessage(general, "a member again");
            events.nextAck();
            assertThat(user.api().users("live-other")).hasSize(1);

            // Giving a user the role they have is not news; and only the user concerned is told.
            owner.api().setRole("live-user", Roles.MEMBER);
            owner.api().setRole("live-other", Roles.ADMIN);
            assertThat(otherEvents.nextUser()).isEqualTo(new UserSummary("live-other", Roles.ADMIN));
            connection.sendMessage(general, "everything before this has arrived");
            events.nextAck();
            assertThat(events.users).isEmpty();
            assertThat(otherEvents.users).isEmpty();
            assertThat(otherConnection.isOpen()).isTrue();
        }

        assertThat(texts(user.api().messages(general, null, null, 3)))
                .containsExactly("as a member", "a member again", "everything before this has arrived");
    }

    private TestUser register(String name) throws Exception {
        return TestUser.register(transport, server, name);
    }

    /** Registers a user and lets the owner give them a role. */
    private TestUser withRole(String name, String role) throws Exception {
        TestUser user = register(name);
        owner.api().setRole(name, role);
        return user;
    }

    private String storedRole(String username) {
        return jdbc.sql("SELECT role FROM users WHERE username = ?").param(username).query(String.class).single();
    }

    /** Puts a user back into the role a test starts from; the owner is left alone. */
    private void storeRole(String username, String role) {
        if (!Roles.OWNER.equals(role)) {
            jdbc.sql("UPDATE users SET role = ? WHERE username = ?").params(role, username).update();
        }
    }

    private int count(String table) {
        return jdbc.sql("SELECT COUNT(*) FROM " + table).query(Integer.class).single();
    }
}
