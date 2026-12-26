package org.milk13.joint.server;

import static org.assertj.core.api.Assertions.assertThat;
import static org.milk13.joint.server.BoardApiTest.*;

import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.milk13.joint.client.core.ServerAddress;
import org.milk13.joint.client.jvm.TransportTestSupport;
import org.milk13.joint.protocol.Roles;
import org.milk13.joint.protocol.api.*;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

@Tag("integration")
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {"joint.mdns-enabled=false", "joint.beacon.enabled=false"})
@DirtiesContext
class BoardPermissionTest extends TransportTestSupport {
    @TempDir
    static Path dataDir;

    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry registry) {
        registry.add("joint.data-dir", dataDir::toString);
    }

    @LocalServerPort
    int port;

    @Test
    void membershipBeforeRoleForEveryRoute() throws Exception {
        var transport = newTransport();
        var server = new ServerAddress("test", "localhost", port);
        var root = TestUser.owner(transport, server);
        var owner = TestUser.register(transport, server, "owner");
        var member = TestUser.register(transport, server, "member");
        var guest = TestUser.register(transport, server, "guest");
        var admin = TestUser.register(transport, server, "admin");
        var outside = TestUser.register(transport, server, "outside");
        var staff = TestUser.register(transport, server, "staff");
        root.api().setRole("admin", Roles.ADMIN);
        root.api().setRole("staff", Roles.ADMIN);
        root.api().setRole("guest", Roles.GUEST);
        long chat = owner.api().createGroup("Team", List.of("member", "admin", "guest")).id();
        var create = new CreateBoardRequest(chat, "Plan", "kanban", null);
        var events = new RecordingListener();
        var other = new RecordingListener();
        try (var watch = owner.connect(events); var outsider = root.connect(other)) {
            assertThat(watch.isOpen() && outsider.isOpen()).isTrue();
            for (var actor : List.of(outside, guest, member, owner, admin, staff, root)) {
                boolean read = List.of(guest, member, owner, admin).contains(actor);
                boolean edit = read && actor != guest;
                boolean manage = actor == owner || actor == admin;
                var board = post(owner, "boards", create);
                String path = "boards/" + board.boardId();
                long column = board.columns().getFirst().id();
                String col = "columns/" + board.columns().getLast().id();
                var add = new CreateCardRequest(column, "Title", null, "member");
                String card = "cards/" + post(owner, path + "/cards", add).cards().getFirst().id();
                events.nextBoard();
                events.nextBoard();
                var before = get(owner, board.boardId());
                for (String query : List.of("boards", "cards?assignee=me")) {
                    String result = call(actor, "GET", query, null, 200);
                    if (!read) assertThat(result).isEqualTo("[]");
                }
                call(actor, "GET", "boards?chatId=" + chat, null, read ? 200 : 403);
                call(actor, "GET", path, null, read ? 200 : 403);
                int management = manage ? 200 : 403;
                int editing = edit ? 200 : 403;
                call(actor, "POST", "boards", create, management);
                call(actor, "PATCH", path, new UpdateBoardRequest("Next"), management);
                call(actor, "POST", path + "/columns", new CreateColumnRequest("New", true), management);
                call(actor, "PATCH", col, new UpdateColumnRequest("Closed", false), management);
                call(actor, "POST", col + "/move", new MoveColumnRequest(column), management);
                call(actor, "DELETE", col, null, management);
                if (manage) {
                    for (int i = 0; i < 6; i++) events.nextBoard();
                } else {
                    assertThat(get(owner, board.boardId())).isEqualTo(before);
                }
                assertThat(events.boards).isEmpty();
                call(actor, "POST", path + "/cards", add, editing);
                call(actor, "PATCH", card, new UpdateCardRequest("Edited", null, ""), editing);
                call(actor, "POST", card + "/move", new MoveCardRequest(column, null), editing);
                call(actor, "DELETE", card, null, editing);
                if (edit) {
                    for (int i = 0; i < 4; i++) events.nextBoard();
                } else {
                    assertThat(get(owner, board.boardId())).isEqualTo(before);
                }
                assertThat(events.boards).isEmpty();
                call(actor, "DELETE", path, null, management);
                if (manage) assertThat(events.nextBoard().deleted()).isTrue();
                else assertThat(get(owner, board.boardId()).summary().version()).isEqualTo(edit ? 6 : 2);
            }
            assertThat(other.boards.poll(200, TimeUnit.MILLISECONDS)).isNull();
        }
        long direct = owner.api().openDirect(member.name()).id();
        call(owner, "POST", "boards", new CreateBoardRequest(direct, "No", "empty", null), 400);
        long general = root.generalChat();
        var common = new CreateBoardRequest(general, "All", "scrum", null);
        call(member, "POST", "boards", common, 403);
        var shared = post(admin, "boards", common);
        get(guest, shared.boardId());
        var task = new CreateCardRequest(shared.columns().getFirst().id(), "Do", "", "outside");
        call(guest, "POST", "boards/" + shared.boardId() + "/cards", task, 403);
        post(member, "boards/" + shared.boardId() + "/cards", task);
        call(root, "DELETE", "boards/" + shared.boardId(), null, 200);
    }
}
