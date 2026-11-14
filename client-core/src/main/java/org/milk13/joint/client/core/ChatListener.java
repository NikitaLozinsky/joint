package org.milk13.joint.client.core;

import org.milk13.joint.protocol.message.AckPayload;
import org.milk13.joint.protocol.message.ChatMessagePayload;
import org.milk13.joint.protocol.message.ErrorPayload;

/**
 * Receives events of a {@link ChatConnection}.
 *
 * <p>Methods are called one at a time, on a background thread of the HTTP client, never on the
 * UI thread. A UI client must switch to its UI thread before touching the UI (JavaFX:
 * {@code Platform.runLater}; Android: {@code runOnUiThread} or a {@code Handler}).
 */
public interface ChatListener {

    /** A chat message: first the room history (oldest first), then new messages as they arrive. */
    void onMessage(ChatMessagePayload message);

    /** The server confirms that a message sent with {@link ChatConnection#sendMessage} was stored. */
    default void onAck(AckPayload ack) {
    }

    /** The server rejected a message (for example: empty text, unknown room). */
    void onError(ErrorPayload error);

    /** The connection is closed (by either side) or broken. No more events follow. */
    void onDisconnected(String reason);
}
