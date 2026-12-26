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
 * <p>JVM and Android clients share the implementation in client-okhttp. The client owns
 * its transport and closes it on exit. Individual connections only close their channel.
 */
public interface Transport {

    /** The status code and body of an HTTP response. */
    record HttpResult(int statusCode, String body) {
    }

    /**
     * Sends an HTTP request and returns the response, whatever its status code.
     *
     * @param method   HTTP verb, including PATCH and DELETE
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
