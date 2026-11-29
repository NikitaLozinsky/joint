package org.milk13.joint.client.core.transport;

import java.io.IOException;

/**
 * Passed to {@link WebSocketChannel.Listener#onFailure} when the server did not answer the
 * transport's heartbeat (ping) in time: the connection is treated as dead although the network
 * reported nothing, for example after a pulled cable.
 */
public class HeartbeatTimeoutException extends IOException {

    public HeartbeatTimeoutException(String message) {
        super(message);
    }
}
