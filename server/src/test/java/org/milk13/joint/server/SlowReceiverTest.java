package org.milk13.joint.server;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Path;
import java.time.Duration;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.milk13.joint.client.core.ChatConnection;
import org.milk13.joint.client.core.ServerAddress;
import org.milk13.joint.client.jvm.TransportTestSupport;
import org.milk13.joint.client.core.transport.Transport;
import org.milk13.joint.protocol.message.ChatMessagePayload;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.boot.tomcat.servlet.TomcatServletWebServerFactory;
import org.springframework.boot.web.server.WebServerFactoryCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

/**
 * One client stops reading (frozen device, stalled network). The others must still get every
 * message promptly and in order.
 */
@Tag("integration")
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {"joint.mdns-enabled=false", "joint.beacon.enabled=false"})
@Import(SlowReceiverTest.SmallSendBuffer.class)
@DirtiesContext
class SlowReceiverTest extends TransportTestSupport {

    private static final int MESSAGES = 40;
    /** Without the problem, 40 messages arrive in well under a second on localhost. */
    private static final Duration DEADLINE = Duration.ofSeconds(5);

    @TempDir
    static Path dataDir;

    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry registry) {
        registry.add("joint.data-dir", dataDir::toString);
    }

    /** A small socket send buffer on the server, so that a client that does not read blocks writes after a few KB. */
    @TestConfiguration
    static class SmallSendBuffer {
        @Bean
        WebServerFactoryCustomizer<TomcatServletWebServerFactory> smallSendBuffer() {
            return factory -> factory.addConnectorCustomizers(connector -> connector.setProperty("socket.txBufSize", "4096"));
        }
    }

    @LocalServerPort
    int port;

    @Test
    @SuppressWarnings("try") // the stalled client only has to be connected; it is never used
    void stalledClientDoesNotDelayTheOthers() throws Exception {
        Transport transport = newTransport();
        ServerAddress server = new ServerAddress("test", "localhost", port);
        TestUser aliceUser = TestUser.register(transport, server, "alice");
        TestUser bobUser = TestUser.register(transport, server, "bob");
        TestUser stalledUser = TestUser.register(transport, server, "stalled");
        long general = aliceUser.generalChat();
        RecordingListener bobEvents = new RecordingListener();
        String filler = "x".repeat(1_900); // about 2 KB per message

        try (StalledClient stalled = StalledClient.connect(port, stalledUser.token());
             ChatConnection alice = aliceUser.connect(new RecordingListener());
             ChatConnection bob = bobUser.connect(bobEvents)) {
            assertThat(bob.isOpen()).isTrue();

            long start = System.nanoTime();
            for (int i = 0; i < MESSAGES; i++) {
                alice.sendMessage(general, i + " " + filler);
            }
            for (int i = 0; i < MESSAGES; i++) {
                long left = DEADLINE.toNanos() - (System.nanoTime() - start);
                ChatMessagePayload message = bobEvents.messages.poll(Math.max(left, 0), TimeUnit.NANOSECONDS);
                assertThat(message)
                        .as("message %d of %d within %s", i + 1, MESSAGES, DEADLINE)
                        .isNotNull();
                assertThat(message.text()).as("order").startsWith(i + " ");
            }
        }
    }

    @Test
    void clientThatFallsTooFarBehindIsDisconnected() throws Exception {
        Transport transport = newTransport();
        ServerAddress server = new ServerAddress("test", "localhost", port);
        TestUser aliceUser = TestUser.register(transport, server, "alice2");
        TestUser stalledUser = TestUser.register(transport, server, "stalled2");
        long general = aliceUser.generalChat();
        RecordingListener aliceEvents = new RecordingListener();

        try (StalledClient stalled = StalledClient.connect(port, stalledUser.token());
             ChatConnection alice = aliceUser.connect(aliceEvents)) {
            // More messages than the outbox limit (500); the stalled client cannot take them.
            for (int i = 0; i < 520; i++) {
                alice.sendMessage(general, "message " + i + " " + "y".repeat(1_000));
            }
            for (int i = 0; i < 520; i++) {
                aliceEvents.nextAck();
            }
            assertThat(stalled.serverClosedWithin(Duration.ofSeconds(10)))
                    .as("server closed the connection of the stalled client")
                    .isTrue();
        }
    }
}
