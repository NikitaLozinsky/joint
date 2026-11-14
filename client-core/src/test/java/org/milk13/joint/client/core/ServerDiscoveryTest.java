package org.milk13.joint.client.core;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.InetAddress;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import javax.jmdns.JmDNS;
import javax.jmdns.ServiceInfo;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.milk13.joint.protocol.ProtocolConstants;

/**
 * Advertises a fake server with JmDNS and discovers it with {@link ServerDiscovery}.
 *
 * <p>Needs a network interface with working multicast, which CI machines do not always have,
 * so it only runs when the environment variable {@code JOINT_MDNS_TEST=1} is set:
 * <pre>JOINT_MDNS_TEST=1 ./gradlew :client-core:test --tests '*ServerDiscoveryTest'</pre>
 */
@EnabledIfEnvironmentVariable(named = "JOINT_MDNS_TEST", matches = "1")
class ServerDiscoveryTest {

    @Test
    void findsAdvertisedServer() throws Exception {
        List<InetAddress> addresses = LanAddresses.find();
        assertThat(addresses).as("local network interfaces with multicast").isNotEmpty();
        String name = "Test Server " + UUID.randomUUID().toString().substring(0, 8);

        try (JmDNS advertiser = JmDNS.create(addresses.get(0), "joint-test-server")) {
            advertiser.registerService(ServiceInfo.create(ProtocolConstants.MDNS_SERVICE_TYPE, name, 18080, 0, 0,
                    Map.of(ProtocolConstants.TXT_WEBSOCKET_PATH, ProtocolConstants.WEBSOCKET_PATH)));
            // registerService returns before JmDNS has finished probing the network (about 1 s);
            // until then the service is not announced.
            Thread.sleep(2_000);

            List<ServerAddress> found = new ServerDiscovery().discover(Duration.ofSeconds(3));

            assertThat(found).anySatisfy(server -> {
                assertThat(server.name()).isEqualTo(name);
                assertThat(server.port()).isEqualTo(18080);
            });
        }
    }
}
