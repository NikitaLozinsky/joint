package org.milk13.joint.server.discovery;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.IOException;
import java.net.DatagramSocket;
import java.net.InetAddress;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.KeyStore;
import java.security.SecureRandom;
import java.time.Duration;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import javax.net.ssl.SSLContext;
import javax.net.ssl.TrustManagerFactory;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.milk13.joint.client.core.AuthClient;
import org.milk13.joint.client.core.BeaconSearch;
import org.milk13.joint.client.core.ChatConnection;
import org.milk13.joint.client.core.ChatListener;
import org.milk13.joint.client.core.Disconnect;
import org.milk13.joint.client.core.JointApi;
import org.milk13.joint.client.core.ServerAddress;
import org.milk13.joint.client.jvm.TransportTestSupport;
import org.milk13.joint.client.core.transport.Transport;
import org.milk13.joint.protocol.message.ChatMessagePayload;
import org.milk13.joint.protocol.message.ErrorPayload;
import org.milk13.joint.server.JointServerApplication;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.web.server.context.WebServerApplicationContext;
import org.springframework.test.util.ReflectionTestUtils;

/** External server.ssl.* material must work with strict JVM trust and both discovery methods. */
@Tag("integration")
class ExternalTlsIntegrationTest extends TransportTestSupport {
    @TempDir Path directory;

    @Test void advertisesHttpsAndUsesStrictTrustForRestAndWebSocket() throws Exception {
        Path store = directory.resolve("server.p12");
        Path keytool = Path.of(System.getProperty("java.home"), "bin",
                System.getProperty("os.name").startsWith("Windows") ? "keytool.exe" : "keytool");
        Path keytoolLog = directory.resolve("keytool.log");
        Process generate = new ProcessBuilder(keytool.toString(), "-genkeypair", "-alias", "joint", "-keyalg", "EC",
                "-groupname", "secp256r1", "-dname", "CN=Joint test", "-ext", "SAN=IP:127.0.0.1",
                "-validity", "2", "-storetype", "PKCS12", "-keystore", store.toString(),
                "-storepass", "test-only-password", "-noprompt").redirectErrorStream(true)
                .redirectOutput(keytoolLog.toFile()).start();
        try {
            assertThat(generate.waitFor(30, TimeUnit.SECONDS)).isTrue();
            assertThat(generate.exitValue()).as(Files.readString(keytoolLog)).isZero();
        } finally {
            if (generate.isAlive()) generate.destroyForcibly().waitFor();
        }
        byte[] originalStore = Files.readAllBytes(store);
        int beaconPort;
        try (var reserve = new DatagramSocket(0)) { beaconPort = reserve.getLocalPort(); }
        SSLContext original = SSLContext.getDefault();
        Map<String, String> originalTrustProperties = new HashMap<>();
        for (String property : new String[] {"javax.net.ssl.trustStore", "javax.net.ssl.trustStorePassword",
                "javax.net.ssl.trustStoreType"}) {
            originalTrustProperties.put(property, System.getProperty(property));
        }
        try (var context = new SpringApplicationBuilder(JointServerApplication.class).run("--server.port=0",
                "--joint.tls.enabled=true", "--joint.mdns-enabled=false", "--joint.beacon.port=" + beaconPort,
                "--joint.data-dir=" + directory.resolve("data"), "--server.ssl.key-store=" + store.toUri(),
                "--server.ssl.key-store-password=test-only-password", "--server.ssl.key-store-type=PKCS12")) {
            assertThat(directory.resolve("data/tls")).doesNotExist();
            assertThat(Files.readAllBytes(store)).isEqualTo(originalStore);
            int port = ((WebServerApplicationContext) context).getWebServer().getPort();
            var found = new BeaconSearch(beaconPort, socket -> { }).probe(
                    InetAddress.getByName("127.0.0.1"), Duration.ofMillis(500), null);
            assertThat(found).hasSize(1);
            assertThat(found.getFirst().tls()).isTrue();
            ServerAddress address = found.getFirst().address();
            assertThat(address.scheme()).isEqualTo("https");
            assertThat(address.port()).isEqualTo(port);
            javax.jmdns.ServiceInfo mdns = ReflectionTestUtils.invokeMethod(
                    context.getBean(MdnsAdvertiser.class), "serviceInfo", port);
            assertThat(mdns.getPropertyString("tls")).isEqualTo("1");

            assertThatThrownBy(() -> new JointApi(newTransport(), address, null).serverInfo())
                    .isInstanceOf(IOException.class);
            KeyStore keys = KeyStore.getInstance("PKCS12");
            try (var input = Files.newInputStream(store)) { keys.load(input, "test-only-password".toCharArray()); }
            var trust = TrustManagerFactory.getInstance(TrustManagerFactory.getDefaultAlgorithm());
            trust.init(keys);
            SSLContext trusted = SSLContext.getInstance("TLS");
            trusted.init(null, trust.getTrustManagers(), new SecureRandom());
            SSLContext.setDefault(trusted);
            // OkHttp builds its own trust manager; JDK HttpClient uses the default SSLContext.
            System.setProperty("javax.net.ssl.trustStore", store.toString());
            System.setProperty("javax.net.ssl.trustStorePassword", "test-only-password");
            System.setProperty("javax.net.ssl.trustStoreType", "PKCS12");
            Transport transport = newTransport();
            var auth = new AuthClient(transport, address).register("tls-user", "test-only-password");
            JointApi api = new JointApi(transport, address, auth.token());
            long general = api.chats().getFirst().id();
            var messages = new LinkedBlockingQueue<String>();
            try (var chat = ChatConnection.open(transport, address, auth.token(), new ChatListener() {
                @Override public void onMessage(ChatMessagePayload message) { messages.add(message.text()); }
                @Override public void onError(ErrorPayload error) { messages.add("ERROR: " + error.code()); }
                @Override public void onDisconnected(Disconnect disconnect) { }
            })) {
                chat.sendMessage(general, "Привет по HTTPS и WSS");
                assertThat(messages.poll(10, TimeUnit.SECONDS)).isEqualTo("Привет по HTTPS и WSS");
            }
            assertThatThrownBy(() -> new JointApi(transport,
                    new ServerAddress("wrong SAN", "127.0.0.2", port, "https"), null).serverInfo())
                    .isInstanceOf(IOException.class);
        } finally {
            SSLContext.setDefault(original);
            originalTrustProperties.forEach((property, value) -> {
                if (value == null) System.clearProperty(property);
                else System.setProperty(property, value);
            });
        }
    }
}
