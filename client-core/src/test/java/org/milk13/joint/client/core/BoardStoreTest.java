package org.milk13.joint.client.core;

import static org.assertj.core.api.Assertions.*;

import java.net.URI;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.milk13.joint.client.core.transport.WebSocketChannel;
import org.milk13.joint.protocol.JsonCodec;
import org.milk13.joint.protocol.api.*;
import org.milk13.joint.protocol.message.BoardChangedPayload;
import org.milk13.joint.protocol.message.ChatRemovedPayload;
import org.milk13.joint.protocol.message.Envelope;

class BoardStoreTest {
    private final JsonCodec codec = new JsonCodec();
    private final FakeServer server = new FakeServer();
    private int changes;
    private int lists;
    private final Messenger session = new Messenger(server, new ServerAddress("test", "localhost", 80),
            "writer", "test", new Messenger.Listener() {
                @Override public void onBoardChanged(long id) { changes++; }
                @Override public void onBoardsChanged() { lists++; }
            });
    private final BoardStore store = session.boards();

    @AfterEach
    void stop() {
        session.closeAndWait(5000);
    }

    private static BoardSummary summary(long version) {
        return new BoardSummary(2, 1, "Plan", "empty", version, 1, 0, Instant.ofEpochSecond(version));
    }

    private static BoardColumn column(long id, int position) {
        return new BoardColumn(id, 2, "Column", position, false);
    }

    private static Card card(long id, long column, long position) {
        return new Card(id, 2, column, position, "Task", "", null, "writer", Instant.EPOCH, Instant.EPOCH);
    }

    private static Board snapshot(long version) {
        return new Board(summary(version), List.of(column(1, 0)), List.of(card(1, 1, 1024)));
    }

    private static BoardPatch patch(long version, boolean resync) {
        return new BoardPatch(2, 1, version, "writer", summary(version), false, resync, null, null, null, null);
    }

    private void drain() throws Exception {
        session.users("").get(5, TimeUnit.SECONDS);
    }

    private void send(BoardPatch patch) throws Exception {
        server.socket.onText(codec.encode(Envelope.of(new BoardChangedPayload(patch))));
        drain();
    }

    private void open() throws Exception {
        session.start();
        assertThat(store.openBoard(2).get(5, TimeUnit.SECONDS)).isEqualTo(snapshot(1));
    }

    @Test
    void mergeAndDeleteOnceEvenIfEventsRepeat() throws Exception {
        open();
        var old = store.board(2).orElseThrow();
        var update = new BoardPatch(2, 1, 2, "writer", summary(2), false, false,
                List.of(column(1, 1), column(3, 0)),
                List.of(card(5, 3, 1), card(4, 1, 1), card(1, 1, 2)), null, null);
        send(update);
        send(update);
        send(patch(1, true));
        assertThat(changes).isEqualTo(2);
        assertThat(lists).isEqualTo(2);
        assertThat(server.reads).isOne();
        assertThat(old).isEqualTo(snapshot(1));
        var merged = store.board(2).orElseThrow();
        assertThat(merged.columns()).extracting(BoardColumn::id).containsExactly(3L, 1L);
        assertThat(merged.cards()).extracting(Card::id).containsExactly(4L, 5L, 1L);
        assertThatThrownBy(() -> merged.cards().clear()).isInstanceOf(UnsupportedOperationException.class);
        assertThatThrownBy(() -> store.list().clear()).isInstanceOf(UnsupportedOperationException.class);
        send(new BoardPatch(2, 1, 3, "writer", summary(3), false, false, null, null, List.of(3L), List.of(4L)));
        assertThat(store.board(2).orElseThrow().cards()).containsExactly(card(1, 1, 2));
        send(new BoardPatch(2, 1, 4, "writer", null, true, false, null, null, null, null));
        send(update);
        assertThat(changes).isEqualTo(4);
        assertThat(store.list()).isEmpty();
        assertThat(store.board(2)).isEmpty();
    }

    @Test
    void gapAndExplicitResyncReadSnapshotButClosedBoardOnlyUpdatesList() throws Exception {
        open();
        server.value = snapshot(5);
        send(patch(4, false));
        assertThat(store.board(2)).contains(snapshot(5));
        send(patch(5, false));
        server.value = snapshot(6);
        send(patch(6, true));
        assertThat(store.board(2)).contains(snapshot(6));
        assertThat(server.reads).isEqualTo(3);
        store.closeBoard(2);
        send(patch(9, true));
        assertThat(store.list()).containsExactly(summary(9));
        assertThat(store.board(2)).isEmpty();
        assertThat(server.reads).isEqualTo(3);
    }

    @Test
    void membershipLossAndOldSocketCannotBringDataBack() throws Exception {
        open();
        var stale = server.socket;
        server.member = false;
        session.reconnectNow();
        drain();
        stale.onText(codec.encode(Envelope.of(new BoardChangedPayload(patch(3, false)))));
        send(patch(4, false));
        assertThat(store.list()).isEmpty();
        assertThat(store.board(2)).isEmpty();
        server.member = true;
        server.value = snapshot(6);
        session.reconnectNow();
        drain();
        assertThat(store.list()).containsExactly(summary(6));
        assertThat(store.board(2)).isEmpty();
        server.supported = false;
        session.reconnectNow();
        drain();
        assertThat(store.list()).isEmpty();
        assertThat(server.listReads).isEqualTo(3);
    }

    @Test
    void forbiddenReloadEvictsBoard() throws Exception {
        open();
        server.failure = 403;
        send(patch(4, false));
        send(patch(5, false));
        assertThat(store.list()).isEmpty();
        assertThat(store.board(2)).isEmpty();
    }

    @Test
    void missingSnapshotRemovesBoardAndExpiredSessionClearsAll() throws Exception {
        open();
        server.failure = 404;
        send(patch(3, true));
        send(patch(4, false));
        assertThat(store.list()).isEmpty();
        assertThat(store.board(2)).isEmpty();
        server.failure = 0;
        session.reconnectNow();
        drain();
        assertThat(store.openBoard(2).get(5, TimeUnit.SECONDS)).isEqualTo(snapshot(1));
        server.failure = 401;
        send(patch(2, true));
        assertThat(session.state()).isEqualTo(Messenger.State.SIGNED_OUT);
        assertThat(store.list()).isEmpty();
        assertThat(store.board(2)).isEmpty();
    }

    @Test
    void removalDuringGetRejectsTheReplyAndLatePatches() throws Exception {
        open();
        server.block = true;
        var pending = store.openBoard(2);
        try {
            assertThat(server.started.await(5, TimeUnit.SECONDS)).isTrue();
            server.socket.onText(codec.encode(Envelope.of(new ChatRemovedPayload(1))));
            assertThat(store.list()).isEmpty();
            assertThat(session.chats()).isEmpty();
            assertThat(store.board(2)).isEmpty();
        } finally {
            server.release.countDown();
        }
        assertThatThrownBy(() -> pending.get(5, TimeUnit.SECONDS)).hasCauseInstanceOf(ApiException.class);
        send(patch(5, false));
        assertThat(session.chat(1)).isEmpty();
        assertThat(store.list()).isEmpty();
        assertThat(store.board(2)).isEmpty();
        assertThatThrownBy(() -> store.openBoard(2).get(5, TimeUnit.SECONDS)).hasCauseInstanceOf(ApiException.class);
        assertThat(store.board(2)).isEmpty();
    }

    @Test
    void closeDuringGetDiscardsReply() throws Exception {
        open();
        server.block = true;
        var pending = store.openBoard(2);
        try {
            assertThat(server.started.await(5, TimeUnit.SECONDS)).isTrue();
            session.close();
        } finally {
            server.release.countDown();
        }
        assertThatThrownBy(() -> pending.get(5, TimeUnit.SECONDS)).hasCauseInstanceOf(ApiException.class);
        assertThat(store.list()).isEmpty();
        assertThat(store.board(2)).isEmpty();
    }

    private final class FakeServer extends MessengerTest.LocalTransport {
        Board value = snapshot(1);
        WebSocketChannel.Listener socket;
        int reads;
        int listReads;
        boolean supported = true;
        boolean member = true;
        int failure;
        boolean block;
        final CountDownLatch started = new CountDownLatch(1);
        final CountDownLatch release = new CountDownLatch(1);

        @Override public WebSocketChannel openWebSocket(URI uri, Duration timeout, WebSocketChannel.Listener receiver) {
            socket = receiver;
            return super.openWebSocket(uri, timeout, receiver);
        }

        @Override public HttpResult request(String method, URI uri, Map<String, String> headers, String body,
                                            Duration timeout) {
            switch (uri.getPath()) {
                case "/api/server":
                    if (supported) return new HttpResult(200, "{\"protocolVersion\":3,\"features\":[\"boards\"]}");
                    break;
                case "/api/chats":
                    if (!member) return new HttpResult(200, "[]");
                    break;
                case "/api/boards":
                    listReads++;
                    return new HttpResult(200, codec.toJson(List.of(value.summary())));
                case "/api/boards/2":
                    reads++;
                    if (failure != 0) {
                        String code = Map.of(401, "unauthorized", 403, "forbidden", 404, "not_found").get(failure);
                        return new HttpResult(failure, "{\"code\":\"" + code + "\"}");
                    }
                    if (block) {
                        started.countDown();
                        try {
                            if (!release.await(5, TimeUnit.SECONDS)) throw new AssertionError("Blocked GET");
                        } catch (InterruptedException e) {
                            throw new AssertionError(e);
                        }
                    }
                    return new HttpResult(200, codec.toJson(value));
            }
            return super.request(method, uri, headers, body, timeout);
        }
    }
}
