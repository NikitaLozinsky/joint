package org.milk13.joint.client.core;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import javax.jmdns.JmDNS;
import javax.jmdns.ServiceInfo;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.milk13.joint.protocol.ProtocolConstants;

/**
 * Advertises a fake server with JmDNS (like the real server: on every usable interface) and
 * discovers it with {@link ServerDiscovery}.
 *
 * <p>Needs a network interface with working multicast, which CI machines do not always have,
 * so it only runs when the environment variable {@code JOINT_MDNS_TEST=1} is set:
 * <pre>JOINT_MDNS_TEST=1 ./gradlew :client-core:test --tests '*ServerDiscoveryTest' --rerun</pre>
 * If it fails, the message contains what happened on each interface (see ServerDiscovery.Result).
 */
@EnabledIfEnvironmentVariable(named = "JOINT_MDNS_TEST", matches = "1")
class ServerDiscoveryTest {

    /** JmDNS answers only after probing the network (about 1-2 s); allow a few searches. */
    private static final Duration GIVE_UP_AFTER = Duration.ofSeconds(15);

    @Test
    void findsAdvertisedServer() throws Exception {
        LanAddresses.Scan scan = LanAddresses.scan();
        assertThat(scan.usable()).as("usable network interfaces (skipped: %s)", scan.skipped()).isNotEmpty();
        String name = "Test Server " + UUID.randomUUID().toString().substring(0, 8);

        List<JmDNS> advertisers = new ArrayList<>();
        try {
            for (LanAddresses.LanAddress address : scan.usable()) {
                JmDNS advertiser = JmDNS.create(address.address(), "joint-test-server");
                advertisers.add(advertiser);
                advertiser.registerService(ServiceInfo.create(ProtocolConstants.MDNS_SERVICE_TYPE, name, 18080, 0, 0,
                        Map.of(ProtocolConstants.TXT_WEBSOCKET_PATH, ProtocolConstants.WEBSOCKET_PATH)));
            }

            ServerDiscovery.Result result;
            long deadline = System.nanoTime() + GIVE_UP_AFTER.toNanos();
            do {
                result = new ServerDiscovery().search(Duration.ofSeconds(3));
            } while (!containsServer(result, name) && System.nanoTime() < deadline);

            assertThat(containsServer(result, name))
                    .as("'%s' advertised on %s, but not discovered within %s.%n%s",
                            name, scan.usable(), GIVE_UP_AFTER, result.describe())
                    .isTrue();
        } finally {
            for (JmDNS advertiser : advertisers) {
                advertiser.close();
            }
        }
    }

    /**
     * Several JmDNS instances on one machine may rename the service on a name conflict
     * ("Name (2)"), so only the start of the name is compared.
     */
    private static boolean containsServer(ServerDiscovery.Result result, String name) {
        return result.servers().stream().anyMatch(server -> server.name().startsWith(name) && server.port() == 18080);
    }
}
