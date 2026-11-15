package org.milk13.joint.server;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Path;
import java.time.Duration;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.milk13.joint.client.core.AuthClient;
import org.milk13.joint.client.core.ChatConnection;
import org.milk13.joint.client.core.ServerAddress;
import org.milk13.joint.client.jvm.JdkTransport;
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
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = "joint.mdns-enabled=false")
@Import(SlowReceiverTest.SmallSendBuffer.class)
@DirtiesContext
class SlowReceiverTest {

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
        JdkTransport transport = new JdkTransport();
        ServerAddress server = new ServerAddress("test", "localhost", port);
        String aliceToken = new AuthClient(transport, server).register("alice", "password-1").token();
        String bobToken = new AuthClient(transport, server).register("bob", "password-1").token();
        String stalledToken = new AuthClient(transport, server).register("stalled", "password-1").token();
        RecordingListener bobEvents = new RecordingListener();
        String filler = "x".repeat(1_900); // about 2 KB per message

        try (StalledClient stalled = StalledClient.connect(port, stalledToken);
             ChatConnection alice = ChatConnection.open(transport, server, aliceToken, new RecordingListener());
             ChatConnection bob = ChatConnection.open(transport, server, bobToken, bobEvents)) {
            assertThat(bob.isOpen()).isTrue();

            long start = System.nanoTime();
            for (int i = 0; i < MESSAGES; i++) {
                alice.sendMessage(i + " " + filler);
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
        JdkTransport transport = new JdkTransport();
        ServerAddress server = new ServerAddress("test", "localhost", port);
        String aliceToken = new AuthClient(transport, server).register("alice2", "password-1").token();
        String stalledToken = new AuthClient(transport, server).register("stalled2", "password-1").token();
        RecordingListener aliceEvents = new RecordingListener();

        try (StalledClient stalled = StalledClient.connect(port, stalledToken);
             ChatConnection alice = ChatConnection.open(transport, server, aliceToken, aliceEvents)) {
            // More messages than the outbox limit (500); the stalled client cannot take them.
            for (int i = 0; i < 520; i++) {
                alice.sendMessage("message " + i + " " + "y".repeat(1_000));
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
