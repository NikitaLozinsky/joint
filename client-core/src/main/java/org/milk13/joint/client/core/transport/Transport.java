package org.milk13.joint.client.core.transport;

import java.io.IOException;
import java.net.URI;
import java.time.Duration;

/**
 * Network access used by {@link org.milk13.joint.client.core.AuthClient} and
 * {@link org.milk13.joint.client.core.ChatConnection}.
 *
 * <p>client-core does not do HTTP or WebSocket itself, because the platforms have different
 * libraries for it: desktop JVMs have {@code java.net.http} (see module client-jvm), Android does
 * not have that package and will use another library (for example OkHttp). Everything above the
 * transport (protocol, authentication, message handling) is shared.
 */
public interface Transport {

    /** The status code and body of an HTTP response. */
    record HttpResult(int statusCode, String body) {
    }

    /** Sends {@code POST uri} with a JSON body and returns the response, whatever its status code. */
    HttpResult postJson(URI uri, String json, Duration timeout) throws IOException, InterruptedException;

    /**
     * Opens a WebSocket connection and blocks until it is open.
     *
     * @param listener receives the events of the connection, one at a time (never concurrently)
     */
    WebSocketChannel openWebSocket(URI uri, Duration timeout, WebSocketChannel.Listener listener)
            throws IOException, InterruptedException;
}
