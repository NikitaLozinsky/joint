package org.milk13.joint.server.discovery;

import static org.assertj.core.api.Assertions.assertThat;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetAddress;
import java.net.SocketTimeoutException;
import java.nio.file.Path;
import java.time.Duration;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.milk13.joint.client.core.BeaconSearch;
import org.milk13.joint.client.core.JointApi;
import org.milk13.joint.client.core.ServerAddress;
import org.milk13.joint.client.jvm.TransportTestSupport;
import org.milk13.joint.client.core.transport.Transport;
import org.milk13.joint.protocol.BeaconCodec;
import org.milk13.joint.server.JointServerApplication;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.web.server.context.WebServerApplicationContext;

@Tag("integration")
class BeaconIntegrationTest extends TransportTestSupport {
    @TempDir Path directory;

    @Test void loopbackProbeAdvertisesActualHttpPortAndStableIdentityAndWrongIdIsSilent() throws Exception {
        int beaconPort;
        try (var reserve = new DatagramSocket(0)) { beaconPort = reserve.getLocalPort(); }
        try (var context = new SpringApplicationBuilder(JointServerApplication.class).run("--server.port=0",
                "--joint.mdns-enabled=false", "--joint.beacon.port=" + beaconPort, "--joint.data-dir=" + directory)) {
            int httpPort = ((WebServerApplicationContext) context).getWebServer().getPort();
            var info = new JointApi(newTransport(), new ServerAddress("test", "127.0.0.1", httpPort), null).serverInfo();
            var found = new BeaconSearch(beaconPort, socket -> { }).probe(InetAddress.getByName("127.0.0.1"), Duration.ofMillis(400), info.serverId());
            assertThat(found).hasSize(1);
            assertThat(found.get(0).serverId()).isEqualTo(info.serverId());
            assertThat(found.get(0).address().port()).isEqualTo(httpPort);
            assertThat(found.get(0).tls()).isFalse();
            assertThat(found.get(0).registration()).isEqualTo("open");
            try (var socket = new DatagramSocket()) {
                socket.setSoTimeout(250);
                for (byte[] invalid : new byte[][] {new byte[513], "garbage".getBytes(java.nio.charset.StandardCharsets.UTF_8),
                        BeaconCodec.probe("0123456789abcdef", "05b1bfb8-1e99-43ba-84d3-38222b5e0ca2")}) {
                    socket.send(new DatagramPacket(invalid, invalid.length, InetAddress.getLoopbackAddress(), beaconPort));
                    org.assertj.core.api.Assertions.assertThatThrownBy(() -> socket.receive(new DatagramPacket(new byte[1025], 1025)))
                            .isInstanceOf(SocketTimeoutException.class);
                }
            }
            assertThat(new JointApi(newTransport(), new ServerAddress("test", "127.0.0.1", httpPort), null).serverInfo().serverId())
                    .isEqualTo(info.serverId());
        }
        try (var released = new DatagramSocket(beaconPort)) { assertThat(released.isBound()).isTrue(); }
    }

    @Test void occupiedBeaconDoesNotPreventHttpStartup() throws Exception {
        try (var occupied = new DatagramSocket(0);
             var context = new SpringApplicationBuilder(JointServerApplication.class).run("--server.port=0",
                     "--joint.mdns-enabled=false", "--joint.beacon.port=" + occupied.getLocalPort(), "--joint.data-dir=" + directory)) {
            int httpPort = ((WebServerApplicationContext) context).getWebServer().getPort();
            assertThat(new JointApi(newTransport(), new ServerAddress("test", "127.0.0.1", httpPort), null).serverInfo().serverId()).isNotBlank();
        }
    }
}
