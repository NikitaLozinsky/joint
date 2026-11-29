package org.milk13.joint.client.jvm;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.WebSocket;
import java.nio.ByteBuffer;
import java.time.Duration;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicBoolean;
import org.milk13.joint.client.core.transport.HeartbeatTimeoutException;
import org.milk13.joint.client.core.transport.Transport;
import org.milk13.joint.client.core.transport.WebSocketChannel;

/**
 * {@link Transport} for desktop JVMs, based on {@code java.net.http} (HttpClient and WebSocket).
 *
 * <p><b>Heartbeat.</b> Every open WebSocket sends a ping every {@code pingInterval}; if no pong
 * arrives within {@code pongTimeout}, the connection is treated as dead and the listener gets
 * {@code onFailure}. This is needed because a dead connection is not always reported by the
 * network stack: a cable or Wi-Fi that disappears sends nothing at all, and java.net.http (JDK
 * 21) does not report a server that closes the TCP connection right after sending a message
 * (observed in tests: the close is lost when it arrives together with the last frame).
 */
public final class JdkTransport implements Transport {

    public static final Duration DEFAULT_PING_INTERVAL = Duration.ofSeconds(15);
    public static final Duration DEFAULT_PONG_TIMEOUT = Duration.ofSeconds(10);
    private static final Duration SEND_TIMEOUT = Duration.ofSeconds(10);

    /** One daemon thread for the heartbeats of all connections of this transport. */
    private static final ScheduledExecutorService HEARTBEAT = Executors.newSingleThreadScheduledExecutor(task -> {
        Thread thread = new Thread(task, "joint-websocket-heartbeat");
        thread.setDaemon(true);
        return thread;
    });

    private final HttpClient http;
    private final Duration pingInterval;
    private final Duration pongTimeout;

    public JdkTransport() {
        this(DEFAULT_PING_INTERVAL, DEFAULT_PONG_TIMEOUT);
    }

    /** Shorter intervals are useful in tests. */
    public JdkTransport(Duration pingInterval, Duration pongTimeout) {
        this.http = HttpClient.newBuilder()
                // Plain HTTP/1.1: the server speaks it, and WebSocket upgrades require it anyway.
                .version(HttpClient.Version.HTTP_1_1)
                .connectTimeout(Duration.ofSeconds(5))
                .build();
        this.pingInterval = pingInterval;
        this.pongTimeout = pongTimeout;
    }

    @Override
    public HttpResult request(String method, URI uri, Map<String, String> headers, String jsonBody, Duration timeout)
            throws IOException, InterruptedException {
        HttpRequest.Builder request = HttpRequest.newBuilder(uri).timeout(timeout);
        headers.forEach(request::header);
        if (jsonBody == null) {
            request.method(method, HttpRequest.BodyPublishers.noBody());
        } else {
            request.header("Content-Type", "application/json")
                    .method(method, HttpRequest.BodyPublishers.ofString(jsonBody));
        }
        HttpResponse<String> response = http.send(request.build(), HttpResponse.BodyHandlers.ofString());
        return new HttpResult(response.statusCode(), response.body());
    }

    @Override
    public WebSocketChannel openWebSocket(URI uri, Duration timeout, WebSocketChannel.Listener listener)
            throws IOException, InterruptedException {
        Channel channel = new Channel(listener);
        WebSocket webSocket = await(http.newWebSocketBuilder()
                .connectTimeout(timeout)
                .buildAsync(uri, channel.adapter), timeout, "connect to " + uri);
        channel.start(webSocket);
        return channel;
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

    /** One open connection: sending, closing and the heartbeat. */
    private final class Channel implements WebSocketChannel {

        private final WebSocketChannel.Listener listener;
        private final ListenerAdapter adapter = new ListenerAdapter();
        /** Makes sure the listener gets exactly one final event (onClosed or onFailure). */
        private final AtomicBoolean finished = new AtomicBoolean();
        private volatile WebSocket webSocket;
        private volatile ScheduledFuture<?> heartbeat;
        /** System.nanoTime() of the unanswered ping, or 0 if no ping is outstanding. */
        private volatile long pingSentAt;

        Channel(WebSocketChannel.Listener listener) {
            this.listener = listener;
        }

        void start(WebSocket webSocket) {
            this.webSocket = webSocket;
            long period = pingInterval.toMillis();
            heartbeat = HEARTBEAT.scheduleAtFixedRate(this::checkHeartbeat, period, period, TimeUnit.MILLISECONDS);
        }

        private void checkHeartbeat() {
            long sentAt = pingSentAt;
            if (sentAt != 0) {
                if (System.nanoTime() - sentAt > pongTimeout.toNanos()) {
                    webSocket.abort();
                    finish(() -> listener.onFailure(new HeartbeatTimeoutException(
                            "no pong for " + pongTimeout.toSeconds() + " s")));
                }
                return; // still waiting for the pong of the previous ping
            }
            pingSentAt = System.nanoTime();
            webSocket.sendPing(ByteBuffer.allocate(0)).whenComplete((ws, error) -> {
                if (error != null) {
                    webSocket.abort();
                    finish(() -> listener.onFailure(error));
                }
            });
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
                abort();
            } catch (ExecutionException | TimeoutException e) {
                abort();
            }
        }

        @Override
        public void abort() {
            stopHeartbeat();
            webSocket.abort();
        }

        @Override
        public boolean isOpen() {
            return !finished.get() && !webSocket.isInputClosed() && !webSocket.isOutputClosed();
        }

        private void finish(Runnable finalEvent) {
            if (finished.compareAndSet(false, true)) {
                stopHeartbeat();
                finalEvent.run();
            }
        }

        private void stopHeartbeat() {
            ScheduledFuture<?> task = heartbeat;
            if (task != null) {
                task.cancel(false);
            }
        }

        /**
         * Receives events from java.net.http. The JDK calls these methods one at a time and
         * delivers the next part only after {@code request(1)}. A long message can arrive in
         * several parts; they are collected in {@code buffer}.
         */
        private final class ListenerAdapter implements WebSocket.Listener {

            private final StringBuilder buffer = new StringBuilder();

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
            public CompletionStage<?> onPong(WebSocket webSocket, ByteBuffer message) {
                pingSentAt = 0;
                webSocket.request(1);
                return null;
            }

            @Override
            public CompletionStage<?> onClose(WebSocket webSocket, int statusCode, String reason) {
                finish(() -> listener.onClosed(statusCode, reason == null ? "" : reason));
                return null;
            }

            @Override
            public void onError(WebSocket webSocket, Throwable error) {
                finish(() -> listener.onFailure(error));
            }
        }
    }
}
