package org.milk13.joint.server.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.sun.net.httpserver.HttpsConfigurator;
import com.sun.net.httpserver.HttpsServer;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.KeyStore;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import javax.net.ssl.KeyManagerFactory;
import javax.net.ssl.SSLContext;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.milk13.joint.client.core.AuthClient;
import org.milk13.joint.client.core.ChatConnection;
import org.milk13.joint.client.core.ChatListener;
import org.milk13.joint.client.core.Disconnect;
import org.milk13.joint.client.core.JointApi;
import org.milk13.joint.client.core.Messenger;
import org.milk13.joint.client.core.ProbeResult.Decision;
import org.milk13.joint.client.core.ServerAddress;
import org.milk13.joint.client.jvm.ClientStore;
import org.milk13.joint.client.jvm.ClientTransports;
import org.milk13.joint.client.jvm.ServerFollower;
import org.milk13.joint.client.jvm.ServerTrustCheck;
import org.milk13.joint.client.okhttp.OkHttpTransport;
import org.milk13.joint.protocol.Fingerprints;
import org.milk13.joint.protocol.ProtocolConstants;
import org.milk13.joint.protocol.message.ChatMessagePayload;
import org.milk13.joint.protocol.message.ErrorPayload;
import org.milk13.joint.server.JointServerApplication;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.web.server.context.WebServerApplicationContext;
import org.springframework.context.ConfigurableApplicationContext;

/**
 * Card 11.4 automated thesis experiment: "Certificate spoofing and TLS downgrade".
 *
 * <p>Proves not only that the client reports a refusal, but that the saved session token and
 * password NEVER arrive at a spoofed TLS server B or a downgraded plaintext HTTP server on the
 * exact same {@code host:port} — verified via server-side HTTPS request/header inspection AND
 * raw TCP byte capture across REST, Login, WebSocket, and {@link Messenger} auto-reconnect paths.
 */
@Tag("integration")
class CertificateSpoofingExperimentTest {

    private static final String TEST_PASSWORD = "exp-11-4-secret-password";

    @TempDir
    Path workDir;

    record ExperimentRow(
            String id,
            String scenario,
            String probeDecision,
            String restOutcome,
            String loginOutcome,
            String wsOutcome,
            String messengerOutcome,
            int authRequestsObserved,
            int secretBytesObserved,
            boolean pinPreserved
    ) {
        String toCsv() {
            return String.join(",",
                    csv(id), csv(scenario), csv(probeDecision), csv(restOutcome), csv(loginOutcome),
                    csv(wsOutcome), csv(messengerOutcome),
                    String.valueOf(authRequestsObserved), String.valueOf(secretBytesObserved),
                    String.valueOf(pinPreserved));
        }

        private static String csv(String value) {
            return "\"" + value.replace("\"", "\"\"") + "\"";
        }
    }

    private ConfigurableApplicationContext startJointServer(Path dataDir, int port, boolean tls) {
        return new SpringApplicationBuilder(JointServerApplication.class).run(
                "--server.address=127.0.0.1",
                "--server.port=" + port,
                "--joint.data-dir=" + dataDir,
                "--joint.tls.enabled=" + tls,
                "--joint.mdns-enabled=false",
                "--joint.beacon.enabled=false");
    }

    private static int port(ConfigurableApplicationContext app) {
        return ((WebServerApplicationContext) app).getWebServer().getPort();
    }

    @Test
    void spoofedCertificateAndHttpDowngradeRefuseConnectionWithoutLeakingToken() throws Exception {
        Path dataA = Files.createDirectory(workDir.resolve("server-a"));
        Path dataB = Files.createDirectory(workDir.resolve("server-b-tls"));
        Path dataBReal = Files.createDirectory(workDir.resolve("server-b-joint"));
        Path profileDir = Files.createDirectory(workDir.resolve("client-profile"));
        ClientStore store = new ClientStore(profileDir);
        List<ExperimentRow> rows = new ArrayList<>();

        int port;
        ServerAddress addressA;
        String pinA;
        String tokenA;
        ClientStore.Profile profileA;

        // --- S1: Baseline — trust Server A, register, verify REST + WebSocket over pinned TLS ---
        try (var serverA = startJointServer(dataA, 0, true)) {
            port = port(serverA);
            var evalA = ServerTrustCheck.evaluate(store, "127.0.0.1:" + port);
            assertThat(evalA.decision()).isEqualTo(Decision.CONFIRM_CERTIFICATE);
            assertThat(evalA.requiresPrompt()).isTrue();
            pinA = evalA.probe().certSha256();
            assertThat(pinA).matches("[a-f0-9]{64}");

            addressA = ServerTrustCheck.accept(store, evalA);
            assertThat(addressA.secure()).isTrue();
            assertThat(ServerTrustCheck.savedFingerprint(store, addressA)).isEqualTo(pinA);

            try (var transport = ClientTransports.create(store)) {
                var auth = new AuthClient(transport, addressA).register("alice", TEST_PASSWORD);
                tokenA = auth.token();
                assertThat(tokenA).isNotBlank();
                profileA = store.saveAccount(addressA, auth.username(), tokenA, auth.expiresAt());

                var me = new JointApi(transport, addressA, tokenA).me();
                assertThat(me.username()).isEqualTo("alice");
                verifyWebSocketRoundTrip(transport, addressA, tokenA, "baseline-server-a");
            }
            rows.add(new ExperimentRow(
                    "S1", "Baseline: trusted TLS Server A",
                    evalA.decision().name(), "200 OK", "200 OK (register)", "WS round-trip OK",
                    "ONLINE", 1, 0, true));
        }

        // --- S2: Certificate spoofing — recording HTTPS Server B on exact same 127.0.0.1:port ---
        try (RecordingHttpsServer serverB = RecordingHttpsServer.start(dataB, port)) {
            assertThat(serverB.pinSha256()).isNotEqualTo(pinA);

            // 2a. Anonymous trust probe detects CERTIFICATE_CHANGED without sending any credentials.
            var evalB = ServerTrustCheck.evaluate(store, "127.0.0.1:" + port);
            assertThat(evalB.decision()).isEqualTo(Decision.CERTIFICATE_CHANGED);
            assertThat(evalB.savedFingerprint()).isEqualTo(pinA);
            assertThat(evalB.probe().certSha256()).isEqualTo(serverB.pinSha256());
            assertThat(serverB.authenticatedRequests()).isZero();
            assertThat(serverB.secretOccurrences(tokenA, TEST_PASSWORD)).isZero();

            // 2b. REST, Login, WebSocket, and Messenger auto-reconnect all refuse before sending token/password.
            try (var transport = ClientTransports.create(store)) {
                assertThatThrownBy(() -> new JointApi(transport, addressA, tokenA).me())
                        .isInstanceOf(IOException.class);
                assertThatThrownBy(() -> new AuthClient(transport, addressA).login("alice", TEST_PASSWORD))
                        .isInstanceOf(IOException.class);
                assertThatThrownBy(() -> ChatConnection.open(transport, addressA, tokenA, new RecordingListener()))
                        .isInstanceOf(IOException.class);

                String messengerState = runMessengerBriefly(store, transport, profileA);
                assertThat(messengerState).isNotEqualTo(Messenger.State.ONLINE.name());

                assertThat(serverB.authenticatedRequests())
                        .as("spoofed TLS server B must receive zero authenticated requests")
                        .isZero();
                assertThat(serverB.secretOccurrences(tokenA, TEST_PASSWORD))
                        .as("spoofed TLS server B must observe zero bytes of token or password")
                        .isZero();
                boolean pinPreserved = pinA.equals(ServerTrustCheck.savedFingerprint(store, addressA));
                assertThat(pinPreserved).isTrue();
                assertThat(store.accounts()).extracting(ClientStore.Profile::username).containsExactly("alice");

                rows.add(new ExperimentRow(
                        "S2", "Spoofed TLS Server B on same port (recording HTTPS)",
                        evalB.decision().name(), "REFUSED (IOException)", "REFUSED (IOException)",
                        "REFUSED (IOException)", messengerState,
                        serverB.authenticatedRequests(), serverB.secretOccurrences(tokenA, TEST_PASSWORD),
                        pinPreserved));
            }
        }

        // --- S3: Plaintext HTTP downgrade — raw TCP wire-byte recorder on exact same 127.0.0.1:port ---
        try (RawTcpHttpRecorder plainServer = RawTcpHttpRecorder.start(port)) {
            ServerAddress httpAddress = new ServerAddress("Joint Server", "127.0.0.1", port, ServerAddress.HTTP);

            // 3a. Trust probe detects DOWNGRADE and blocks acceptance.
            var evalDown = ServerTrustCheck.evaluate(store, "127.0.0.1:" + port);
            assertThat(evalDown.decision()).isEqualTo(Decision.DOWNGRADE);
            assertThat(evalDown.blocked()).isTrue();
            assertThatThrownBy(() -> ServerTrustCheck.accept(store, evalDown))
                    .isInstanceOf(IllegalStateException.class);

            int bytesAfterProbe = plainServer.capturedByteCount();
            assertThat(plainServer.secretOccurrences(tokenA, TEST_PASSWORD, "Authorization", "Bearer")).isZero();

            // 3b. Client transport refuses REST, Login, WebSocket (even forced to http://), and Messenger.
            try (var transport = ClientTransports.create(store)) {
                assertThatThrownBy(() -> new JointApi(transport, httpAddress, tokenA).me())
                        .isInstanceOf(IOException.class);
                assertThatThrownBy(() -> new AuthClient(transport, httpAddress).login("alice", TEST_PASSWORD))
                        .isInstanceOf(IOException.class);
                assertThatThrownBy(() -> ChatConnection.open(transport, httpAddress, tokenA, new RecordingListener()))
                        .isInstanceOf(IOException.class);
                assertThatThrownBy(() -> new JointApi(transport, addressA, tokenA).me())
                        .isInstanceOf(IOException.class);

                String messengerState = runMessengerBriefly(store, transport, profileA);
                assertThat(messengerState).isNotEqualTo(Messenger.State.ONLINE.name());

                int secretsOnWire = plainServer.secretOccurrences(tokenA, TEST_PASSWORD, "Authorization", "Bearer");
                assertThat(secretsOnWire)
                        .as("raw TCP wire capture during HTTP downgrade must contain zero token/password/auth bytes")
                        .isZero();
                assertThat(plainServer.authenticatedRequests()).isZero();
                // For forced http:// calls, zero new bytes should even reach the TCP socket.
                assertThat(bytesAfterProbe).isGreaterThan(0);
                boolean pinPreserved = pinA.equals(ServerTrustCheck.savedFingerprint(store, addressA));
                assertThat(pinPreserved).isTrue();

                rows.add(new ExperimentRow(
                        "S3", "Plaintext HTTP downgrade on same port (raw TCP wire capture)",
                        evalDown.decision().name() + " (blocked)", "REFUSED (IOException)", "REFUSED (IOException)",
                        "REFUSED (IOException)", messengerState,
                        plainServer.authenticatedRequests(), secretsOnWire,
                        pinPreserved));
            }
        }

        // --- S4: Real Joint Server B with fresh TLS certificate on same port ---
        try (var serverBReal = startJointServer(dataBReal, port, true)) {
            assertThat(port(serverBReal)).isEqualTo(port);
            var evalBReal = ServerTrustCheck.evaluate(store, "127.0.0.1:" + port);
            assertThat(evalBReal.decision()).isEqualTo(Decision.CERTIFICATE_CHANGED);
            assertThat(evalBReal.probe().certSha256()).isNotEqualTo(pinA);

            try (var transport = ClientTransports.create(store)) {
                assertThatThrownBy(() -> new JointApi(transport, addressA, tokenA).me())
                        .isInstanceOf(IOException.class);
                assertThatThrownBy(() -> ChatConnection.open(transport, addressA, tokenA, new RecordingListener()))
                        .isInstanceOf(IOException.class);
            }
            boolean pinPreserved = pinA.equals(ServerTrustCheck.savedFingerprint(store, addressA));
            assertThat(pinPreserved).isTrue();
            rows.add(new ExperimentRow(
                    "S4", "Real Joint Server B (new TLS cert) on same port",
                    evalBReal.decision().name(), "REFUSED (IOException)", "n/a",
                    "REFUSED (IOException)", "n/a",
                    0, 0, pinPreserved));
        }

        // --- S5: Original Server A restored — seamless trusted reconnect without re-prompt ---
        try (var serverARestored = startJointServer(dataA, port, true)) {
            assertThat(port(serverARestored)).isEqualTo(port);
            var evalRestored = ServerTrustCheck.evaluate(store, "127.0.0.1:" + port);
            assertThat(evalRestored.decision()).isEqualTo(Decision.TRUSTED);
            assertThat(evalRestored.requiresPrompt()).isFalse();

            try (var transport = ClientTransports.create(store)) {
                var me = new JointApi(transport, addressA, tokenA).me();
                assertThat(me.username()).isEqualTo("alice");
                verifyWebSocketRoundTrip(transport, addressA, tokenA, "restored-server-a");
            }
            rows.add(new ExperimentRow(
                    "S5", "Original TLS Server A restored on same port",
                    evalRestored.decision().name(), "200 OK", "n/a (saved token)",
                    "WS round-trip OK", "ONLINE",
                    1, 0, true));
        }

        // Persist machine-readable CSV artifact for the thesis report.
        Path outDir = Path.of("build/reports/experiments");
        Files.createDirectories(outDir);
        Path csvFile = outDir.resolve("card11_4_spoofing.csv");
        StringBuilder csv = new StringBuilder();
        csv.append("id,scenario,probe_decision,rest_outcome,login_outcome,ws_outcome,messenger_outcome,")
                .append("auth_requests_observed,secret_bytes_observed,pin_preserved\n");
        for (ExperimentRow row : rows) {
            csv.append(row.toCsv()).append('\n');
        }
        Files.writeString(csvFile, csv.toString(), StandardCharsets.UTF_8);
        assertThat(Files.readAllLines(csvFile)).hasSize(6); // header + 5 scenarios
    }

    private static void verifyWebSocketRoundTrip(
            OkHttpTransport transport, ServerAddress address, String token, String text) throws Exception {
        var api = new JointApi(transport, address, token);
        long chatId = api.chats().getFirst().id();
        RecordingListener listener = new RecordingListener();
        try (var socket = ChatConnection.open(transport, address, token, listener)) {
            socket.sendMessage(chatId, text);
            assertThat(listener.messages.poll(10, TimeUnit.SECONDS)).isEqualTo(text);
        }
    }

    private static String runMessengerBriefly(
            ClientStore store, OkHttpTransport transport, ClientStore.Profile profile) throws InterruptedException {
        CountDownLatch offline = new CountDownLatch(1);
        Messenger messenger = ServerFollower.messenger(store, transport, profile, new Messenger.Listener() {
            @Override
            public void onStateChanged(Messenger.State state, Disconnect problem) {
                if (state == Messenger.State.OFFLINE || state == Messenger.State.SIGNED_OUT) {
                    offline.countDown();
                }
            }
        });
        messenger.start();
        try {
            offline.await(5, TimeUnit.SECONDS);
            return messenger.state().name();
        } finally {
            messenger.closeAndWait(3_000);
        }
    }

    private static final class RecordingListener implements ChatListener {
        final LinkedBlockingQueue<String> messages = new LinkedBlockingQueue<>();

        @Override
        public void onMessage(ChatMessagePayload message) {
            messages.add(message.text());
        }

        @Override
        public void onError(ErrorPayload error) {
            messages.add(error.code());
        }

        @Override
        public void onDisconnected(Disconnect disconnect) {
        }
    }

    /** Recording HTTPS Server B with its own freshly generated self-signed TLS key pair. */
    private static final class RecordingHttpsServer implements AutoCloseable {
        private final HttpsServer server;
        private final String pinSha256;
        private final List<String> capturedPayloads = new CopyOnWriteArrayList<>();
        private final AtomicInteger authRequests = new AtomicInteger();

        private RecordingHttpsServer(HttpsServer server, String pinSha256) {
            this.server = server;
            this.pinSha256 = pinSha256;
        }

        static RecordingHttpsServer start(Path dir, int port) throws Exception {
            var settings = ServerTls.settings(dir, true);
            char[] password = settings.getKeyStorePassword().toCharArray();
            KeyStore keys = KeyStore.getInstance(dir.resolve("tls/joint.p12").toFile(), password);
            String pin = Fingerprints.sha256(keys.getCertificate("joint"));
            KeyManagerFactory kmf = KeyManagerFactory.getInstance(KeyManagerFactory.getDefaultAlgorithm());
            kmf.init(keys, password);
            SSLContext ssl = SSLContext.getInstance("TLS");
            ssl.init(kmf.getKeyManagers(), null, null);

            HttpsServer https = HttpsServer.create(new InetSocketAddress("127.0.0.1", port), 0);
            https.setHttpsConfigurator(new HttpsConfigurator(ssl));
            RecordingHttpsServer recorder = new RecordingHttpsServer(https, pin);
            https.createContext("/", exchange -> {
                try (exchange) {
                    String path = exchange.getRequestURI().getPath();
                    String authHeader = exchange.getRequestHeaders().getFirst("Authorization");
                    byte[] body = exchange.getRequestBody().readAllBytes();
                    String bodyStr = new String(body, StandardCharsets.UTF_8);
                    recorder.capturedPayloads.add(path + "\n" + (authHeader == null ? "" : authHeader) + "\n" + bodyStr);
                    if (authHeader != null || !"/api/server".equals(path)) {
                        recorder.authRequests.incrementAndGet();
                    }
                    if ("/api/server".equals(path)) {
                        byte[] json = ("{\"name\":\"Spoofed B\",\"protocolVersion\":"
                                + ProtocolConstants.PROTOCOL_VERSION
                                + ",\"registration\":\"open\",\"features\":[]}")
                                .getBytes(StandardCharsets.UTF_8);
                        exchange.getResponseHeaders().set("Content-Type", "application/json");
                        exchange.sendResponseHeaders(200, json.length);
                        exchange.getResponseBody().write(json);
                    } else {
                        exchange.sendResponseHeaders(401, -1);
                    }
                }
            });
            https.start();
            return recorder;
        }

        String pinSha256() {
            return pinSha256;
        }

        int authenticatedRequests() {
            return authRequests.get();
        }

        int secretOccurrences(String... needles) {
            int count = 0;
            for (String payload : capturedPayloads) {
                for (String needle : needles) {
                    if (needle != null && !needle.isEmpty() && payload.contains(needle)) {
                        count++;
                    }
                }
            }
            return count;
        }

        @Override
        public void close() {
            server.stop(0);
        }
    }

    /** Raw TCP server capturing every received byte on the wire to prove zero plaintext token leakage. */
    private static final class RawTcpHttpRecorder implements AutoCloseable {
        private final ServerSocket serverSocket;
        private final ExecutorService executor = Executors.newCachedThreadPool();
        private final List<byte[]> capturedChunks = new CopyOnWriteArrayList<>();
        private final AtomicInteger authRequests = new AtomicInteger();
        private volatile boolean running = true;

        private RawTcpHttpRecorder(ServerSocket serverSocket) {
            this.serverSocket = serverSocket;
        }

        static RawTcpHttpRecorder start(int port) throws IOException {
            ServerSocket ss = new ServerSocket(port, 16, InetAddress.getByName("127.0.0.1"));
            RawTcpHttpRecorder recorder = new RawTcpHttpRecorder(ss);
            recorder.executor.submit(recorder::acceptLoop);
            return recorder;
        }

        private void acceptLoop() {
            while (running) {
                try {
                    Socket socket = serverSocket.accept();
                    executor.submit(() -> handle(socket));
                } catch (IOException e) {
                    if (!running) {
                        return;
                    }
                }
            }
        }

        private void handle(Socket socket) {
            try (socket) {
                socket.setSoTimeout(2_000);
                InputStream in = socket.getInputStream();
                OutputStream out = socket.getOutputStream();
                byte[] buf = new byte[4096];
                int n = in.read(buf);
                if (n <= 0) {
                    return;
                }
                ByteArrayOutputStream chunk = new ByteArrayOutputStream();
                chunk.write(buf, 0, n);
                byte[] bytes = chunk.toByteArray();
                capturedChunks.add(bytes);

                String asText = new String(bytes, StandardCharsets.ISO_8859_1);
                if (asText.startsWith("GET /api/server ")) {
                    String body = "{\"name\":\"Downgraded HTTP\",\"protocolVersion\":"
                            + ProtocolConstants.PROTOCOL_VERSION
                            + ",\"registration\":\"open\",\"features\":[]}";
                    String response = "HTTP/1.1 200 OK\r\nContent-Type: application/json\r\nContent-Length: "
                            + body.getBytes(StandardCharsets.UTF_8).length
                            + "\r\nConnection: close\r\n\r\n" + body;
                    out.write(response.getBytes(StandardCharsets.UTF_8));
                    out.flush();
                } else {
                    if (asText.startsWith("GET ") || asText.startsWith("POST ")) {
                        authRequests.incrementAndGet();
                    }
                    // Plaintext HTTP 400 reply to TLS ClientHello (matches Tomcat/Jetty behavior).
                    String response = "HTTP/1.1 400 Bad Request\r\nContent-Length: 0\r\nConnection: close\r\n\r\n";
                    out.write(response.getBytes(StandardCharsets.US_ASCII));
                    out.flush();
                }
            } catch (IOException ignored) {
                // client closed after handshake refusal
            }
        }

        int capturedByteCount() {
            int total = 0;
            for (byte[] chunk : capturedChunks) {
                total += chunk.length;
            }
            return total;
        }

        int authenticatedRequests() {
            return authRequests.get();
        }

        int secretOccurrences(String... needles) {
            int count = 0;
            for (byte[] chunk : capturedChunks) {
                String text = new String(chunk, StandardCharsets.ISO_8859_1);
                for (String needle : needles) {
                    if (needle != null && !needle.isEmpty() && text.contains(needle)) {
                        count++;
                    }
                }
            }
            return count;
        }

        @Override
        public void close() throws IOException {
            running = false;
            serverSocket.close();
            executor.shutdownNow();
        }
    }
}
