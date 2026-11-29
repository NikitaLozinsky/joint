package org.milk13.joint.client.core.transport;

import java.io.IOException;
import java.net.URI;
import java.time.Duration;
import java.util.Collections;
import java.util.Map;

/**
 * Network access used by the client library ({@link org.milk13.joint.client.core.AuthClient},
 * {@link org.milk13.joint.client.core.JointApi},
 * {@link org.milk13.joint.client.core.ChatConnection}).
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

    /**
     * Sends an HTTP request and returns the response, whatever its status code.
     *
     * @param method   {@code GET} or {@code POST}
     * @param headers  additional request headers (for example {@code Authorization})
     * @param jsonBody the request body, sent as {@code application/json}; {@code null} for none
     */
    HttpResult request(String method, URI uri, Map<String, String> headers, String jsonBody, Duration timeout)
            throws IOException, InterruptedException;

    /** Sends {@code POST uri} with a JSON body and returns the response, whatever its status code. */
    default HttpResult postJson(URI uri, String json, Duration timeout) throws IOException, InterruptedException {
        return request("POST", uri, Collections.emptyMap(), json, timeout);
    }

    /**
     * Opens a WebSocket connection and blocks until it is open.
     *
     * @param listener receives the events of the connection, one at a time (never concurrently)
     */
    WebSocketChannel openWebSocket(URI uri, Duration timeout, WebSocketChannel.Listener listener)
            throws IOException, InterruptedException;
}
