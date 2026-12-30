package org.milk13.joint.server;

import static org.assertj.core.api.Assertions.fail;

import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import org.milk13.joint.client.core.ChatListener;
import org.milk13.joint.client.core.Disconnect;
import org.milk13.joint.protocol.api.BoardPatch;
import org.milk13.joint.protocol.api.ChatSummary;
import org.milk13.joint.protocol.api.UserSummary;
import org.milk13.joint.protocol.message.AckPayload;
import org.milk13.joint.protocol.message.ChatMessagePayload;
import org.milk13.joint.protocol.message.ErrorPayload;

/** Collects everything a {@link ChatListener} receives, so tests can wait for it. */
class RecordingListener implements ChatListener {

    private static final long TIMEOUT_SECONDS = 10;

    final BlockingQueue<Long> removed = new LinkedBlockingQueue<>();

    @Override
    public void onChatRemoved(long id) {
        removed.add(id);
    }

    final BlockingQueue<BoardPatch> boards = new LinkedBlockingQueue<>();

    @Override
    public void onBoardChanged(BoardPatch patch) {
        boards.add(patch);
    }

    BoardPatch nextBoard() throws InterruptedException {
        return next(boards, "board.changed");
    }

    final BlockingQueue<ChatMessagePayload> messages = new LinkedBlockingQueue<>();
    final BlockingQueue<ChatSummary> chats = new LinkedBlockingQueue<>();
    final BlockingQueue<UserSummary> users = new LinkedBlockingQueue<>();
    final BlockingQueue<AckPayload> acks = new LinkedBlockingQueue<>();
    final BlockingQueue<ErrorPayload> errors = new LinkedBlockingQueue<>();
    final BlockingQueue<Disconnect> disconnects = new LinkedBlockingQueue<>();

    @Override
    public void onMessage(ChatMessagePayload message) {
        messages.add(message);
    }

    @Override
    public void onChatUpdated(ChatSummary chat) {
        chats.add(chat);
    }

    @Override
    public void onUserUpdated(UserSummary user) {
        users.add(user);
    }

    @Override
    public void onAck(AckPayload ack) {
        acks.add(ack);
    }

    @Override
    public void onError(ErrorPayload error) {
        errors.add(error);
    }

    @Override
    public void onDisconnected(Disconnect disconnect) {
        disconnects.add(disconnect);
    }

    ChatMessagePayload nextMessage() throws InterruptedException {
        return next(messages, "chat message");
    }

    ChatSummary nextChat() throws InterruptedException {
        return next(chats, "chat.updated");
    }

    UserSummary nextUser() throws InterruptedException {
        return next(users, "user.updated");
    }

    AckPayload nextAck() throws InterruptedException {
        return next(acks, "ack");
    }

    ErrorPayload nextError() throws InterruptedException {
        return next(errors, "error");
    }

    Disconnect nextDisconnect() throws InterruptedException {
        return next(disconnects, "disconnect");
    }

    private static <T> T next(BlockingQueue<T> queue, String what) throws InterruptedException {
        T item = queue.poll(TIMEOUT_SECONDS, TimeUnit.SECONDS);
        if (item == null) {
            fail("No " + what + " received within " + TIMEOUT_SECONDS + " seconds");
        }
        return item;
    }
}
