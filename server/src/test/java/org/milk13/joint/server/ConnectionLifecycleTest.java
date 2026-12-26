package org.milk13.joint.server;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.time.Duration;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.milk13.joint.client.core.ChatConnection;
import org.milk13.joint.client.core.ServerAddress;
import org.milk13.joint.client.jvm.TransportTestSupport;
import org.milk13.joint.client.core.transport.Transport;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.web.server.context.WebServerApplicationContext;
import org.springframework.context.ConfigurableApplicationContext;

@Tag("integration")
class ConnectionLifecycleTest extends TransportTestSupport {

    @TempDir
    Path dataDir;

    @Test
    void idleHandshakeExpiresWithPolicyViolation() throws Exception {
        try (var context = startServer();
             var idle = StalledClient.connect(port(context), null)) {
            long start = System.nanoTime();
            assertClose(idle.nextFrame(Duration.ofSeconds(15)), 1008, "authentication timeout");
            assertThat(Duration.ofNanos(System.nanoTime() - start)).isGreaterThan(Duration.ofSeconds(9));
        }
    }

    @Test
    void unansweredPingsExpireWhileARespondingClientCanStillChat() throws Exception {
        try (var context = startServer()) {
            var address = new ServerAddress("test", "localhost", port(context));
            TestUser user = TestUser.register(newTransport(), address, "alice");
            var events = new RecordingListener();
            try (ChatConnection healthy = user.connect(events);
                 var silent = StalledClient.connect(port(context), user.token())) {
                assertThat(silent.nextFrame(Duration.ofSeconds(5)).opcode()).isEqualTo(1); // auth ack
                assertThat(silent.nextFrame(Duration.ofSeconds(40)).opcode()).isEqualTo(9);
                long firstPing = System.nanoTime();
                assertThat(silent.nextFrame(Duration.ofSeconds(40)).opcode()).isEqualTo(9);
                assertThat(Duration.ofNanos(System.nanoTime() - firstPing)).isGreaterThan(Duration.ofSeconds(25));
                var frame = silent.nextFrame(Duration.ofSeconds(40));
                if (frame.opcode() == 9) { // Third periodic ping and the reply deadline coincide.
                    frame = silent.nextFrame(Duration.ofSeconds(5));
                }
                assertClose(frame, 1011, "pong timeout");
                assertThat(Duration.ofNanos(System.nanoTime() - firstPing)).isBetween(
                        Duration.ofSeconds(55), Duration.ofSeconds(70));
                String ref = healthy.sendMessage(user.generalChat(), "still connected");
                assertThat(events.nextAck().ref()).isEqualTo(ref);
            }
        }
    }

    @Test
    @SuppressWarnings("try") // Observe the close frames while the test clients are still connected.
    void shutdownSendsGoingAwayBeforeTomcatStops() throws Exception {
        try (var context = startServer()) {
            TestUser user = TestUser.register(newTransport(),
                    new ServerAddress("test", "localhost", port(context)), "alice");
            try (var active = StalledClient.connect(port(context), user.token());
                 var idle = StalledClient.connect(port(context), null)) {
                assertThat(active.nextFrame(Duration.ofSeconds(5)).opcode()).isEqualTo(1);
                context.close();
                assertClose(active.nextFrame(Duration.ofSeconds(5)), 1001, "server shutdown");
                assertClose(idle.nextFrame(Duration.ofSeconds(5)), 1001, "server shutdown");
            }
        }
    }

    private static void assertClose(StalledClient.Frame frame, int code, String reason) {
        assertThat(frame.opcode()).isEqualTo(8);
        ByteBuffer payload = ByteBuffer.wrap(frame.payload());
        assertThat((int) payload.getShort()).isEqualTo(code);
        assertThat(StandardCharsets.UTF_8.decode(payload).toString()).isEqualTo(reason);
    }

    private ConfigurableApplicationContext startServer() {
        return new SpringApplicationBuilder(JointServerApplication.class)
                .run("--server.port=0", "--joint.mdns-enabled=false", "--joint.beacon.enabled=false", "--joint.data-dir=" + dataDir);
    }

    private static int port(ConfigurableApplicationContext context) {
        return ((WebServerApplicationContext) context).getWebServer().getPort();
    }
}
