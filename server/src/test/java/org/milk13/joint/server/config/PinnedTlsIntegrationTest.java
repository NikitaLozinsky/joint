package org.milk13.joint.server.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.sun.net.httpserver.HttpsConfigurator;
import com.sun.net.httpserver.HttpsServer;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.KeyStore;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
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
import org.milk13.joint.client.core.ProbeResult.Decision;
import org.milk13.joint.client.core.ServerAddress;
import org.milk13.joint.client.jvm.ClientStore;
import org.milk13.joint.client.jvm.ClientTransports;
import org.milk13.joint.client.okhttp.OkHttpTransport;
import org.milk13.joint.protocol.Fingerprints;
import org.milk13.joint.protocol.message.ChatMessagePayload;
import org.milk13.joint.protocol.message.ErrorPayload;
import org.milk13.joint.server.JointServerApplication;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.web.server.context.WebServerApplicationContext;
import org.springframework.context.ConfigurableApplicationContext;

@Tag("integration")
class PinnedTlsIntegrationTest {
    @TempDir Path data;

    private ConfigurableApplicationContext start(int port, boolean tls) {
        return new SpringApplicationBuilder(JointServerApplication.class).run("--server.address=127.0.0.1",
                "--server.port=" + port, "--joint.data-dir=" + data, "--joint.tls.enabled=" + tls,
                "--joint.mdns-enabled=false", "--joint.beacon.enabled=false");
    }

    private static int port(ConfigurableApplicationContext app) {
        return ((WebServerApplicationContext) app).getWebServer().getPort();
    }

    @Test void refusedConnectionDoesNotTryHttp() throws Exception {
        int unused;
        try (var socket = new java.net.ServerSocket(0, 1, java.net.InetAddress.getByName("127.0.0.1"))) {
            unused = socket.getLocalPort();
        }
        var probe = OkHttpTransport.probe("127.0.0.1:" + unused);
        assertThat(probe.decision(null, null)).isEqualTo(Decision.UNREACHABLE);
        assertThat(probe.scheme()).isEqualTo("https");
    }

    @Test void anonymousProbeThenPinnedLoginAndReconnectWithoutASan() throws Exception {
        Path profile = data.resolve("profile");
        ClientStore store = new ClientStore(profile);
        ServerAddress address;
        String token;
        String pin;
        try (var app = start(0, true)) {
            address = new ServerAddress("test", "127.0.0.1", port(app), "https");
            var probe = OkHttpTransport.probe(address.authority());
            assertThat(probe.decision(null, null)).isEqualTo(Decision.CONFIRM_CERTIFICATE);
            assertThat(probe.decision("http", null)).isEqualTo(Decision.TLS_AVAILABLE);
            assertThat(probe.decision("https", "00".repeat(32))).isEqualTo(Decision.CERTIFICATE_CHANGED);
            assertThat(probe.certNotAfter()).isNotNull();
            pin = probe.certSha256();
            try (var untrusted = ClientTransports.create(store)) {
                assertThatThrownBy(() -> new JointApi(untrusted, address, null).serverInfo()).isInstanceOf(IOException.class);
            }
            store.confirmFingerprint(address, null, pin);
            try (var client = ClientTransports.create(store)) {
                var auth = new AuthClient(client, address).register("member", "test-only-password");
                token = auth.token();
                store.saveAccount(address, auth.username(), token, auth.expiresAt());
                exchange(client, address, token);
            }
        }
        var saved = new ClientStore(profile);
        assertThat(saved.servers().getFirst().certSha256()).isEqualTo(pin);
        try (var app = start(address.port(), true); var client = ClientTransports.create(saved)) {
            assertThat(port(app)).isEqualTo(address.port());
            assertThat(OkHttpTransport.probe(address.typed()).decision("https", pin)).isEqualTo(Decision.TRUSTED);
            exchange(client, address, token);
            var moved = new ServerAddress("same server", "localhost", address.port(), "https");
            var afterMove = OkHttpTransport.probe(moved.authority());
            assertThat(afterMove.decision("https", pin)).isEqualTo(Decision.TRUSTED);
            saved.confirmFingerprint(moved, null, pin);
            exchange(client, moved, token);
        }
        try (var app = start(address.port(), false); var client = ClientTransports.create(saved)) {
            var clear = ServerAddress.parse(address.authority());
            assertThat(port(app)).isEqualTo(clear.port());
            var plain = OkHttpTransport.probe(clear.authority());
            assertThat(plain.decision(null, null)).as(plain.toString()).isEqualTo(Decision.CONFIRM_HTTP);
            assertThat(plain.decision("https", pin)).isEqualTo(Decision.DOWNGRADE);
            assertThat(OkHttpTransport.probe(address.typed()).reachable()).isFalse();
            assertThatThrownBy(() -> new JointApi(client, clear, token).me()).isInstanceOf(IOException.class);
            assertThatThrownBy(() -> ChatConnection.open(client, clear, token, new Listener()))
                    .isInstanceOf(IOException.class);
        }
    }

    private static void exchange(OkHttpTransport client, ServerAddress address, String token) throws Exception {
        var api = new JointApi(client, address, token);
        var chatId = api.chats().getFirst().id();
        var listener = new Listener();
        try (var socket = ChatConnection.open(client, address, token, listener)) {
            socket.sendMessage(chatId, "pinned");
            assertThat(listener.messages.poll(10, TimeUnit.SECONDS)).isEqualTo("pinned");
        }
    }

    private static class Listener implements ChatListener {
        final LinkedBlockingQueue<String> messages = new LinkedBlockingQueue<>();
        @Override public void onMessage(ChatMessagePayload message) { messages.add(message.text()); }
        @Override public void onError(ErrorPayload error) { messages.add(error.code()); }
        @Override public void onDisconnected(Disconnect disconnect) { }
    }

    @Test void wrongPinSendsNoRequestAndRedirectsCannotForwardCredentials() throws Exception {
        var settings = ServerTls.settings(data, true);
        var password = settings.getKeyStorePassword().toCharArray();
        var keys = KeyStore.getInstance(data.resolve("tls/joint.p12").toFile(), password);
        String pin = Fingerprints.sha256(keys.getCertificate("joint"));
        var managers = KeyManagerFactory.getInstance(KeyManagerFactory.getDefaultAlgorithm());
        managers.init(keys, password);
        var ssl = SSLContext.getInstance("TLS");
        ssl.init(managers.getKeyManagers(), null, null);
        var server = HttpsServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.setHttpsConfigurator(new HttpsConfigurator(ssl));
        List<String> requests = new CopyOnWriteArrayList<>();
        server.createContext("/", exchange -> {
            try (exchange) {
                requests.add(exchange.getRequestURI().getPath() + " auth=" + exchange.getRequestHeaders().containsKey("Authorization"));
                exchange.getResponseHeaders().set("Location", "/sink");
                exchange.sendResponseHeaders(307, -1);
            }
        });
        server.start();
        try {
            var address = new ServerAddress("test", "127.0.0.1", server.getAddress().getPort(), "https");
            var store = new ClientStore(data.resolve("client"));
            String wrong = "00".repeat(32);
            store.confirmFingerprint(address, null, wrong);
            try (var client = ClientTransports.create(store)) {
                for (int i = 0; i < 2; i++) {
                    assertThatThrownBy(() -> new JointApi(client, address, "never-send").me()).isInstanceOf(IOException.class);
                    assertThatThrownBy(() -> new AuthClient(client, address).login("test", "never-send")).isInstanceOf(IOException.class);
                    assertThatThrownBy(() -> ChatConnection.open(client, address, "never-send", new Listener()))
                            .isInstanceOf(IOException.class);
                }
                assertThat(requests).isEmpty();
                assertThat(OkHttpTransport.probe(address.authority()).reachable()).isFalse();
                assertThat(requests).containsExactly("/api/server auth=false");
                store.confirmFingerprint(address, wrong, pin);
                assertThatThrownBy(() -> new JointApi(client, address, "test-token").me())
                        .isInstanceOf(org.milk13.joint.client.core.ApiException.class);
                assertThat(requests).containsExactly("/api/server auth=false", "/api/me auth=true");
                Files.writeString(data.resolve("client/servers.json"), "{");
                for (int i = 0; i < 2; i++) {
                    assertThatThrownBy(() -> new JointApi(client, address, "never-send").me())
                            .isInstanceOf(IOException.class).hasMessageContaining("server registry");
                    assertThatThrownBy(() -> ChatConnection.open(client, address, "never-send", new Listener()))
                            .isInstanceOf(IOException.class).hasMessageContaining("server registry");
                    assertThat(store.servers()).isEmpty(); // moves the file aside on the first read
                }
                assertThat(requests).hasSize(2);
            }
        } finally {
            server.stop(0);
        }
    }
}
