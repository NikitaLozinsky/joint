package org.milk13.joint.server;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Path;
import java.time.Duration;
import java.util.*;
import java.util.concurrent.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;
import org.milk13.joint.client.core.ServerAddress;
import org.milk13.joint.client.jvm.TransportTestSupport;
import org.milk13.joint.protocol.JsonCodec;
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
class BoardApiTest extends TransportTestSupport {
    private static final JsonCodec JSON = new JsonCodec();

    @TempDir
    static Path dataDir;

    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry registry) {
        registry.add("joint.data-dir", dataDir::toString);
    }

    @LocalServerPort
    int port;
    TestUser user;
    TestUser peer;
    long chat;
    final RecordingListener first = new RecordingListener();
    final RecordingListener second = new RecordingListener();
    long version;

    @BeforeEach
    void setup() throws Exception {
        var server = new ServerAddress("test", "localhost", port);
        var transport = newTransport();
        user = TestUser.owner(transport, server);
        peer = TestUser.register(transport, server, "user" + UUID.randomUUID().toString().substring(0, 8));
        chat = user.api().createGroup("Team", List.of(peer.name())).id();
    }

    static String call(TestUser actor, String method, String path, Object body, int status) throws Exception {
        var response = actor.transport().request(method, actor.server().httpUri("/api/" + path),
                Map.of("Authorization", "Bearer " + actor.token()), body == null ? null : JSON.toJson(body),
                Duration.ofSeconds(10));
        assertThat(response.statusCode()).as("%s %s %s %s", actor.name(), method, path, response.body())
                .isEqualTo(status);
        if (status == 403) assertThat(response.body()).contains("forbidden");
        if (status == 400) assertThat(response.body()).contains("bad_request");
        return response.body();
    }

    static BoardPatch post(TestUser actor, String path, Object body) throws Exception {
        return JSON.fromJson(call(actor, "POST", path, body, 200), BoardPatch.class);
    }

    static Board get(TestUser actor, long id) throws Exception {
        return JSON.fromJson(call(actor, "GET", "boards/" + id, null, 200), Board.class);
    }

    private BoardPatch change(String method, String path, Object body) throws Exception {
        var patch = JSON.fromJson(call(user, method, path, body, 200), BoardPatch.class);
        assertThat(patch.version()).isEqualTo(++version);
        assertThat(first.nextBoard()).isEqualTo(patch);
        assertThat(second.nextBoard()).isEqualTo(patch);
        if (!patch.deleted()) assertThat(get(peer, patch.boardId()).summary()).isEqualTo(patch.summary());
        return patch;
    }

    @Test
    void lifecycle() throws Exception {
        try (var a = user.connect(first); var b = peer.connect(second)) {
            assertThat(a.isOpen() && b.isOpen()).isTrue();
            for (var entry : Map.of("kanban", 3, "scrum", 5, "waterfall", 5, "empty", 0).entrySet()) {
                version = 0;
                var created = change("POST", "boards", new CreateBoardRequest(chat, "Plan", entry.getKey(), null));
                assertThat(created.columns()).hasSize(entry.getValue());
                assertThat(created.columns().stream().filter(BoardColumn::done).count())
                        .isEqualTo(Set.of("kanban", "scrum").contains(entry.getKey()) ? 1 : 0);
                assertThat(change("DELETE", "boards/" + created.boardId(), null).deleted()).isTrue();
            }
            version = 0;
            var names = List.of("Новые", "В работе", "Готово");
            var board = change("POST", "boards", new CreateBoardRequest(chat, "Board", "kanban", names));
            assertThat(board.columns()).extracting(BoardColumn::title).isEqualTo(names);
            long id = board.boardId();
            String path = "boards/" + id;
            long todo = board.columns().getFirst().id();
            long done = board.columns().getLast().id();
            change("PATCH", path, new UpdateBoardRequest("Edited"));
            long col = change("POST", path + "/columns", new CreateColumnRequest("Extra", null)).columns().getFirst().id();
            change("PATCH", "columns/" + col, new UpdateColumnRequest("End", true));
            assertThat(change("POST", "columns/" + col + "/move", new MoveColumnRequest(todo)).columns().getFirst().id())
                    .isEqualTo(col);
            change("DELETE", "columns/" + col, null);
            List<Long> ids = new ArrayList<>();
            for (String name : List.of("a", "b", "c")) {
                ids.add(change("POST", path + "/cards", new CreateCardRequest(todo, name, "", peer.name()))
                        .cards().getFirst().id());
            }
            String last = "cards/" + ids.getLast();
            change("POST", last + "/move", new MoveCardRequest(todo, ids.getFirst()));
            assertThat(get(peer, id).cards()).extracting(Card::title).containsExactly("c", "a", "b");
            change("POST", last + "/move", new MoveCardRequest(todo, ids.get(1)));
            assertThat(get(peer, id).cards()).extracting(Card::title).containsExactly("a", "c", "b");
            for (Long anchor : Arrays.asList(-1L, null)) {
                change("POST", last + "/move", new MoveCardRequest(todo, anchor));
                assertThat(get(peer, id).cards()).extracting(Card::title).containsExactly("a", "b", "c");
            }
            assertThat(change("POST", last + "/move", new MoveCardRequest(done, null)).summary().doneCount()).isOne();
            var refs = JSON.listFromJson(call(peer, "GET", "cards?assignee=me", null, 200), CardRef.class);
            assertThat(refs).extracting(CardRef::done).containsExactly(false, false, true);
            assertThat(call(user, "DELETE", "columns/" + done, null, 409)).contains("conflict");
            var edited = change("PATCH", last, new UpdateCardRequest(null, "Details", "")).cards().getFirst();
            assertThat(edited.assignee()).isNull();
            assertThat(edited.title()).isEqualTo("c");
            change("DELETE", last, null);
            change("DELETE", path, null);
            call(peer, "GET", path, null, 404);
            assertThat(first.boards).isEmpty();
            assertThat(second.boards).isEmpty();
        }
    }

    @Test
    void parallelMovesDeliverConsecutiveVersions() throws Exception {
        var board = post(user, "boards", new CreateBoardRequest(chat, "Race", "kanban", null));
        long from = board.columns().getFirst().id();
        long to = board.columns().getLast().id();
        List<Long> ids = new ArrayList<>();
        for (int i = 0; i < 8; i++) {
            ids.add(post(user, "boards/" + board.boardId() + "/cards",
                    new CreateCardRequest(from, "Task " + i, "", null)).cards().getFirst().id());
        }
        try (var a = user.connect(first); var b = peer.connect(second); var pool = Executors.newFixedThreadPool(8)) {
            assertThat(a.isOpen() && b.isOpen()).isTrue();
            CyclicBarrier start = new CyclicBarrier(8);
            List<Future<BoardPatch>> moves = new ArrayList<>();
            for (long id : ids) {
                moves.add(pool.submit(() -> {
                    start.await(5, TimeUnit.SECONDS);
                    return post(peer, "cards/" + id + "/move", new MoveCardRequest(to, null));
                }));
            }
            Map<Long, BoardPatch> results = new HashMap<>();
            for (var move : moves) {
                var result = move.get(10, TimeUnit.SECONDS);
                results.put(result.version(), result);
            }
            List<Card> live = new ArrayList<>();
            for (long v = 10; v <= 17; v++) {
                BoardPatch event = first.nextBoard();
                assertThat(event).isEqualTo(results.get(v)).isEqualTo(second.nextBoard());
                live.add(event.cards().getFirst());
            }
            Board snapshot = get(user, board.boardId());
            assertThat(snapshot).isEqualTo(get(peer, board.boardId()));
            assertThat(snapshot.cards()).isEqualTo(live);
            assertThat(snapshot.summary()).isEqualTo(results.get(17L).summary());
            assertThat(first.boards).isEmpty();
            assertThat(second.boards).isEmpty();
        }
    }

    @Test
    void limitsAndRenumbering() throws Exception {
        var request = new CreateBoardRequest(chat, "x".repeat(64), "kanban", null);
        var board = post(user, "boards", request);
        String path = "boards/" + board.boardId();
        String cards = path + "/cards";
        long column = board.columns().getFirst().id();
        var other = post(user, "boards", request);
        long foreign = other.columns().getFirst().id();
        call(user, "POST", "boards", new CreateBoardRequest(chat, "x".repeat(65), "empty", null), 400);
        call(user, "POST", "boards", new CreateBoardRequest(chat, "X", "unknown", null), 400);
        call(user, "POST", path + "/columns", new CreateColumnRequest(" ", null), 400);
        call(user, "POST", cards, new CreateCardRequest(column, "x".repeat(201), null, null), 400);
        call(user, "POST", cards, new CreateCardRequest(column, "x", "x".repeat(4001), null), 400);
        call(user, "POST", cards, new CreateCardRequest(column, "x", null, "missing"), 400);
        call(user, "POST", cards, new CreateCardRequest(foreign, "x", null, null), 400);
        assertThat(get(user, board.boardId()).summary()).isEqualTo(board.summary());
        var initial = post(user, cards, new CreateCardRequest(column, "x".repeat(200), "x".repeat(4000), null));
        long anchor = initial.cards().getFirst().id();
        call(user, "POST", "cards/" + anchor + "/move", new MoveCardRequest(foreign, null), 400);
        List<Long> expected = new ArrayList<>(List.of(anchor));
        boolean renumbered = false;
        boolean resync = false;
        for (int i = 1; i <= 230; i++) {
            long id = post(user, cards, new CreateCardRequest(column, "Item " + i, "", null)).cards().getFirst().id();
            var move = post(user, "cards/" + id + "/move", new MoveCardRequest(column, anchor));
            expected.add(expected.size() - 1, id);
            if (move.resync()) {
                assertThat(move.cards()).isEmpty();
                resync = true;
            } else if (move.cards().size() > 1) {
                assertThat(move.cards()).extracting(Card::id).isEqualTo(expected);
                renumbered = true;
            }
        }
        assertThat(renumbered && resync).isTrue();
        var snapshot = get(peer, board.boardId());
        assertThat(snapshot.cards()).extracting(Card::id).isEqualTo(expected);
        assertThat(snapshot.cards()).extracting(Card::position).isSorted().doesNotHaveDuplicates();
        for (int i = expected.size(); i < 1000; i++) {
            post(user, cards, new CreateCardRequest(column, "Item", null, null));
        }
        assertThat(call(user, "POST", cards, new CreateCardRequest(column, "Extra", "", null), 409))
                .contains("limit_reached");
        for (int i = 3; i < 20; i++) post(user, path + "/columns", new CreateColumnRequest("X", null));
        assertThat(call(user, "POST", path + "/columns", new CreateColumnRequest("X", null), 409))
                .contains("limit_reached");
        for (int i = 2; i < 20; i++) post(user, "boards", request);
        assertThat(call(user, "POST", "boards", request, 409)).contains("limit_reached");
    }
}
