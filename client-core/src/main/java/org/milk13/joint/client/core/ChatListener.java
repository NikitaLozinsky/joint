package org.milk13.joint.client.core;

import org.milk13.joint.protocol.api.BoardPatch;
import org.milk13.joint.protocol.api.ChatSummary;
import org.milk13.joint.protocol.api.UserSummary;
import org.milk13.joint.protocol.message.AckPayload;
import org.milk13.joint.protocol.message.ChatMessagePayload;
import org.milk13.joint.protocol.message.ErrorPayload;

/**
 * Receives events of a {@link ChatConnection}.
 *
 * <p>Methods are called one at a time, on a background thread of the HTTP client, never on the
 * UI thread. A UI client must switch to its UI thread before touching the UI (JavaFX:
 * {@code Platform.runLater}; Android: {@code runOnUiThread} or a {@code Handler}).
 *
 * <p>Most clients do not implement this interface themselves but use {@link Messenger}, which
 * keeps the chat list and the messages up to date.
 */
public interface ChatListener {

    /**
     * A new message in one of the user's chats, as soon as the server has stored it; this
     * includes the user's own messages. Older messages are read with {@link JointApi#messages}.
     */
    void onMessage(ChatMessagePayload message);

    default void onBoardChanged(BoardPatch patch) {
    }

    default void onChatRemoved(long chatId) {
    }

    /** A chat of the user is new or has changed (see {@code chat.updated} in docs/protocol.md). */
    default void onChatUpdated(ChatSummary chat) {
    }

    /** Something about this user has changed, at present the role (see {@code user.updated} in docs/protocol.md). */
    default void onUserUpdated(UserSummary user) {
    }

    /** The server confirms that a message sent with {@link ChatConnection#sendMessage} was stored. */
    default void onAck(AckPayload ack) {
    }

    /** The server rejected a message (for example: empty text, not a member of the chat). */
    void onError(ErrorPayload error);

    /** The connection is closed (by either side) or broken. No more events follow. */
    void onDisconnected(Disconnect disconnect);
}
