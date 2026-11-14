package org.milk13.joint.client.core;

import java.net.http.HttpClient;
import java.time.Duration;

/** Creates the HTTP client shared by {@link AuthClient} and {@link ChatConnection}. */
final class Http {

    private Http() {
    }

    static HttpClient newClient() {
        return HttpClient.newBuilder()
                // Plain HTTP/1.1: the server speaks it, and WebSocket upgrades require it anyway.
                .version(HttpClient.Version.HTTP_1_1)
                .connectTimeout(Duration.ofSeconds(5))
                .build();
    }
}
