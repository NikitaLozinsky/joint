package org.milk13.joint.client.jvm;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.catchThrowable;
import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;

import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Map;
import java.util.AbstractMap;
import java.util.Set;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Executors;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.milk13.joint.client.core.transport.HeartbeatTimeoutException;
import org.milk13.joint.client.core.transport.Transport;
import org.milk13.joint.client.core.transport.WebSocketChannel;

class TransportContractTest extends TransportTestSupport {
    private static final Duration TIMEOUT = Duration.ofSeconds(3);

    @Test
    void httpPreservesMethodHeadersJsonAndErrorBody() throws Exception {
        var transport = newTransport();
        BlockingQueue<String> requests = new LinkedBlockingQueue<>();
        HttpServer server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        server.createContext("/request", exchange -> {
            String contentType = exchange.getRequestHeaders().getFirst("Content-Type");
            requests.add(exchange.getRequestMethod() + "|" + exchange.getRequestHeaders().getFirst("Authorization")
                    + "|" + (contentType == null ? null : contentType.split(";")[0]) + "|"
                    + new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            byte[] body = "ошибка".getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().set("Content-Type", "application/json; charset=utf-8");
            exchange.sendResponseHeaders(422, body.length);
            try (var out = exchange.getResponseBody()) {
                out.write(body);
            }
        });
        server.start();
        try {
            Transport.HttpResult result = transport.request("POST", httpUri(server, "/request"),
                    Map.of("Authorization", "Bearer contract"), "{\"text\":\"Привет\"}", TIMEOUT);
            assertThat(result.statusCode()).isEqualTo(422);
            assertThat(result.body()).isEqualTo("ошибка");
            assertThat(requests.poll(3, TimeUnit.SECONDS))
                    .isEqualTo("POST|Bearer contract|application/json|{\"text\":\"Привет\"}");
            transport.request("GET", httpUri(server, "/request"), Map.of(), null, TIMEOUT);
            assertThat(requests.poll(3, TimeUnit.SECONDS)).isEqualTo("GET|null|null|");
        } finally {
            server.stop(0);
        }
    }

    @Test
    void httpDoesNotFollowRedirects() throws Exception {
        var transport = newTransport();
        AtomicBoolean followed = new AtomicBoolean();
        HttpServer server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        server.createContext("/redirect", exchange -> {
            exchange.getResponseHeaders().set("Location", "/target");
            exchange.sendResponseHeaders(302, -1);
            exchange.close();
        });
        server.createContext("/target", exchange -> {
            followed.set(true);
            exchange.sendResponseHeaders(200, -1);
            exchange.close();
        });
        server.start();
        try {
            assertThat(transport.request("GET", httpUri(server, "/redirect"), Map.of(), null, TIMEOUT).statusCode())
                    .isEqualTo(302);
            assertThat(followed).isFalse();
        } finally {
            server.stop(0);
        }
    }

    @Test
    void httpTimesOutWhileWaitingForResponse() throws Exception {
        var transport = newTransport();
        CountDownLatch release = new CountDownLatch(1);
        HttpServer server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        server.createContext("/silent", exchange -> {
            try {
                release.await(3, TimeUnit.SECONDS);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            } finally {
                exchange.close();
            }
        });
        server.start();
        try {
            assertTimeoutPreemptively(TIMEOUT, () -> assertThatThrownBy(() -> transport.request("GET",
                    httpUri(server, "/silent"), Map.of(), null, Duration.ofMillis(150)))
                    .isInstanceOf(IOException.class));
        } finally {
            release.countDown();
            server.stop(0);
        }
    }

    @ParameterizedTest
    @ValueSource(ints = {1000, 1001, 1008, 1011})
    void serverCloseStatusesArriveOnceAndRejectFurtherSends(int code) throws Exception {
        var transport = newTransport();
        Events events = new Events();
        try (FakeWebSocketServer server = new FakeWebSocketServer(connection -> {
            connection.readText();
            connection.sendClose(code);
            connection.waitForClientToClose();
        })) {
            WebSocketChannel channel = transport.openWebSocket(server.address().webSocketUri(), TIMEOUT, events);
            try {
                channel.send("ready");
                assertThat(events.terminals.poll(3, TimeUnit.SECONDS)).isEqualTo(code);
                assertThat(channel.isOpen()).isFalse();
                assertThatThrownBy(() -> channel.send("after close")).isInstanceOf(IOException.class);
                assertThat(events.terminals.poll(200, TimeUnit.MILLISECONDS)).isNull();
                assertThat(events.concurrentCallbacks).isFalse();
            } finally {
                channel.abort();
            }
        }
    }

    @Test
    void emptyServerCloseReportsSyntheticStatusOnce() throws Exception {
        var transport = newTransport();
        Events events = new Events();
        try (FakeWebSocketServer server = new FakeWebSocketServer(connection -> {
            connection.readText();
            connection.sendEmptyClose();
            connection.waitForClientToClose();
        })) {
            WebSocketChannel channel = transport.openWebSocket(server.address().webSocketUri(), TIMEOUT, events);
            try {
                channel.send("ready");
                assertThat(events.terminals.poll(3, TimeUnit.SECONDS)).isEqualTo(1005);
                assertThat(channel.isOpen()).isFalse();
                assertThat(events.terminals.poll(300, TimeUnit.MILLISECONDS)).isNull();
            } finally {
                channel.abort();
            }
        }
    }

    @Test
    void deliversFragmentedAndSixtyKiBMessagesInOrder() throws Exception {
        var transport = newTransport();
        Events events = new Events();
        String large = "x".repeat(60 * 1024);
        try (FakeWebSocketServer server = new FakeWebSocketServer(connection -> {
            connection.sendFragmentedText("первая ", "строка");
            connection.sendText(large);
            assertThat(connection.readText()).isEqualTo(large);
            connection.sendText("echo received");
            connection.waitForClientToClose();
        })) {
            WebSocketChannel channel = transport.openWebSocket(server.address().webSocketUri(), TIMEOUT, events);
            try {
                assertThat(events.messages.poll(3, TimeUnit.SECONDS)).isEqualTo("первая строка");
                assertThat(events.messages.poll(3, TimeUnit.SECONDS)).isEqualTo(large);
                channel.send(large);
                assertThat(events.messages.poll(3, TimeUnit.SECONDS)).isEqualTo("echo received");
                assertThat(events.concurrentCallbacks).isFalse();
            } finally {
                channel.abort();
            }
        }
    }

    @Test
    void missingPongIsReportedAsHeartbeatTimeoutOnce() throws Exception {
        var transport = newFastHeartbeatTransport();
        Events events = new Events();
        try (FakeWebSocketServer server = new FakeWebSocketServer(connection -> connection.waitForClientToClose())) {
            WebSocketChannel channel = transport.openWebSocket(server.address().webSocketUri(), TIMEOUT, events);
            try {
                assertThat(events.terminals.poll(3, TimeUnit.SECONDS)).isInstanceOf(HeartbeatTimeoutException.class);
                assertThat(channel.isOpen()).isFalse();
                assertThat(events.terminals.poll(300, TimeUnit.MILLISECONDS)).isNull();
                assertThat(events.concurrentCallbacks).isFalse();
            } finally {
                channel.abort();
            }
        }
    }

    @Test
    void abruptTcpCloseReportsOneFailure() throws Exception {
        var transport = newFastHeartbeatTransport();
        Events events = new Events();
        try (FakeWebSocketServer server = new FakeWebSocketServer(connection -> {
            connection.readText();
            connection.closeSocket();
        })) {
            WebSocketChannel channel = transport.openWebSocket(server.address().webSocketUri(), TIMEOUT, events);
            try {
                channel.send("ready");
                Object terminal = events.terminals.poll(3, TimeUnit.SECONDS);
                assertThat(terminal instanceof Throwable || Integer.valueOf(1006).equals(terminal))
                        .as("network failure or abnormal-close status 1006: %s", terminal).isTrue();
                assertThat(channel.isOpen()).isFalse();
                assertThat(events.terminals.poll(300, TimeUnit.MILLISECONDS)).isNull();
            } finally {
                channel.abort();
            }
        }
    }

    @Test
    void closedPortFailsDuringOpenWithinTimeout() throws Exception {
        var transport = newTransport();
        int port;
        try (ServerSocket socket = new ServerSocket(0, 1, InetAddress.getLoopbackAddress())) {
            port = socket.getLocalPort();
        }
        URI uri = URI.create("ws://127.0.0.1:" + port + "/ws");
        assertTimeoutPreemptively(TIMEOUT, () -> assertThatThrownBy(() ->
                transport.openWebSocket(uri, Duration.ofMillis(500), new Events())).isInstanceOf(IOException.class));
    }

    @Test
    void closingTransportReleasesConnectionsAndRejectsNewWork() throws Exception {
        var transport = newTransport();
        CountDownLatch disconnected = new CountDownLatch(1);
        try (FakeWebSocketServer server = new FakeWebSocketServer(connection -> {
            connection.waitForClientToClose();
            disconnected.countDown();
        })) {
            WebSocketChannel channel = transport.openWebSocket(server.address().webSocketUri(), TIMEOUT, new Events());
            assertTimeoutPreemptively(TIMEOUT, transport::close);
            assertThat(disconnected.await(3, TimeUnit.SECONDS)).isTrue();
            assertThat(channel.isOpen()).isFalse();
            assertThatThrownBy(() -> channel.send("after transport close")).isInstanceOf(IOException.class);
            assertThatThrownBy(() -> transport.openWebSocket(server.address().webSocketUri(), TIMEOUT, new Events()))
                    .isInstanceOf(IOException.class);
            assertThatThrownBy(() -> transport.request("GET", server.address().httpUri("/"), Map.of(), null, TIMEOUT))
                    .isInstanceOf(IOException.class);
        }
    }

    @Test
    void requestPausedBeforeCallCreationCannotSendAfterTransportClose() throws Exception {
        var transport = newTransport();
        CountDownLatch readingHeaders = new CountDownLatch(1);
        CountDownLatch releaseHeaders = new CountDownLatch(1);
        Map<String, String> headers = new AbstractMap<>() {
            @Override
            public Set<Entry<String, String>> entrySet() {
                readingHeaders.countDown();
                try {
                    if (!releaseHeaders.await(3, TimeUnit.SECONDS)) {
                        throw new AssertionError("Test did not release request headers");
                    }
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    throw new AssertionError("Interrupted reading request headers", e);
                }
                return Set.of();
            }
        };
        AtomicInteger requests = new AtomicInteger();
        HttpServer server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        server.createContext("/after-close", exchange -> {
            requests.incrementAndGet();
            exchange.sendResponseHeaders(200, -1);
            exchange.close();
        });
        var executor = Executors.newSingleThreadExecutor();
        server.start();
        try {
            var request = executor.submit(() -> transport.request("GET", httpUri(server, "/after-close"),
                    headers, null, TIMEOUT));
            assertThat(readingHeaders.await(3, TimeUnit.SECONDS)).isTrue();
            transport.close();
            releaseHeaders.countDown();
            Throwable failure = catchThrowable(() -> request.get(3, TimeUnit.SECONDS));
            assertAll(
                    () -> assertThat(failure).isInstanceOf(ExecutionException.class).hasCauseInstanceOf(IOException.class),
                    () -> assertThat(requests.get()).as("no HTTP request after close").isZero());
        } finally {
            releaseHeaders.countDown();
            server.stop(0);
            executor.shutdownNow();
            assertThat(executor.awaitTermination(3, TimeUnit.SECONDS)).isTrue();
        }
    }

    private static URI httpUri(HttpServer server, String path) {
        return URI.create("http://127.0.0.1:" + server.getAddress().getPort() + path);
    }

    private static final class Events implements WebSocketChannel.Listener {
        final BlockingQueue<String> messages = new LinkedBlockingQueue<>();
        final BlockingQueue<Object> terminals = new LinkedBlockingQueue<>();
        private final AtomicBoolean inCallback = new AtomicBoolean();
        volatile boolean concurrentCallbacks;

        private void record(Runnable callback) {
            if (!inCallback.compareAndSet(false, true)) {
                concurrentCallbacks = true;
            }
            try {
                callback.run();
            } finally {
                inCallback.set(false);
            }
        }

        @Override
        public void onText(String message) {
            record(() -> messages.add(message));
        }

        @Override
        public void onClosed(int statusCode, String reason) {
            record(() -> terminals.add(statusCode));
        }

        @Override
        public void onFailure(Throwable error) {
            record(() -> terminals.add(error));
        }
    }
}
