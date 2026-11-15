package org.milk13.joint.client.jvm;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.WebSocket;
import java.time.Duration;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import org.milk13.joint.client.core.transport.Transport;
import org.milk13.joint.client.core.transport.WebSocketChannel;

/** {@link Transport} for desktop JVMs, based on {@code java.net.http} (HttpClient and WebSocket). */
public final class JdkTransport implements Transport {

    private static final Duration SEND_TIMEOUT = Duration.ofSeconds(10);

    private final HttpClient http;

    public JdkTransport() {
        this(HttpClient.newBuilder()
                // Plain HTTP/1.1: the server speaks it, and WebSocket upgrades require it anyway.
                .version(HttpClient.Version.HTTP_1_1)
                .connectTimeout(Duration.ofSeconds(5))
                .build());
    }

    public JdkTransport(HttpClient http) {
        this.http = http;
    }

    @Override
    public HttpResult postJson(URI uri, String json, Duration timeout) throws IOException, InterruptedException {
        HttpRequest request = HttpRequest.newBuilder(uri)
                .timeout(timeout)
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(json))
                .build();
        HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString());
        return new HttpResult(response.statusCode(), response.body());
    }

    @Override
    public WebSocketChannel openWebSocket(URI uri, Duration timeout, WebSocketChannel.Listener listener)
            throws IOException, InterruptedException {
        CompletableFuture<WebSocket> connecting = http.newWebSocketBuilder()
                .connectTimeout(timeout)
                .buildAsync(uri, new ListenerAdapter(listener));
        return new Channel(await(connecting, timeout, "connect to " + uri));
    }

    private static <T> T await(CompletableFuture<T> future, Duration timeout, String action)
            throws IOException, InterruptedException {
        try {
            return future.get(timeout.toMillis(), TimeUnit.MILLISECONDS);
        } catch (TimeoutException e) {
            future.cancel(true);
            throw new IOException("Timed out trying to " + action);
        } catch (ExecutionException e) {
            throw new IOException("Could not " + action + ": " + e.getCause().getMessage(), e.getCause());
        }
    }

    /** Wraps an open java.net.http WebSocket. */
    private static final class Channel implements WebSocketChannel {

        private final WebSocket webSocket;

        Channel(WebSocket webSocket) {
            this.webSocket = webSocket;
        }

        /**
         * java.net.http allows only one outstanding send at a time, so sending is synchronized
         * and waits until the message has been handed to the network.
         */
        @Override
        public synchronized void send(String text) throws IOException, InterruptedException {
            await(webSocket.sendText(text, true), SEND_TIMEOUT, "send a message");
        }

        @Override
        public void close() {
            if (webSocket.isOutputClosed()) {
                return;
            }
            try {
                webSocket.sendClose(WebSocket.NORMAL_CLOSURE, "bye").get(SEND_TIMEOUT.toMillis(), TimeUnit.MILLISECONDS);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                webSocket.abort();
            } catch (ExecutionException | TimeoutException e) {
                webSocket.abort();
            }
        }

        @Override
        public void abort() {
            webSocket.abort();
        }

        @Override
        public boolean isOpen() {
            return !webSocket.isInputClosed() && !webSocket.isOutputClosed();
        }
    }

    /**
     * Receives events from java.net.http. The JDK calls these methods one at a time and delivers
     * the next part only after {@code request(1)}. A long message can arrive in several parts.
     */
    private static final class ListenerAdapter implements WebSocket.Listener {

        private final WebSocketChannel.Listener listener;
        private final StringBuilder buffer = new StringBuilder();

        ListenerAdapter(WebSocketChannel.Listener listener) {
            this.listener = listener;
        }

        @Override
        public void onOpen(WebSocket webSocket) {
            webSocket.request(1);
        }

        @Override
        public CompletionStage<?> onText(WebSocket webSocket, CharSequence data, boolean last) {
            buffer.append(data);
            if (last) {
                String message = buffer.toString();
                buffer.setLength(0);
                listener.onText(message);
            }
            webSocket.request(1);
            return null;
        }

        @Override
        public CompletionStage<?> onClose(WebSocket webSocket, int statusCode, String reason) {
            listener.onClosed(statusCode, reason);
            return null;
        }

        @Override
        public void onError(WebSocket webSocket, Throwable error) {
            listener.onFailure(error);
        }
    }
}
