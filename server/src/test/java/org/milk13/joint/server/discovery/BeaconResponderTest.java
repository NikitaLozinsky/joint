package org.milk13.joint.server.discovery;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import java.net.InetAddress;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class BeaconResponderTest {
    @TempDir Path directory;
    @Test void identitySurvivesRestartAndCorruptionIsNotReplaced() throws Exception {
        String id = ServerIdentity.load(directory);
        assertThat(ServerIdentity.load(directory)).isEqualTo(id);
        Files.writeString(directory.resolve("server-id"), "broken");
        assertThatThrownBy(() -> ServerIdentity.load(directory)).isInstanceOf(java.io.IOException.class);
        assertThat(Files.readString(directory.resolve("server-id"))).isEqualTo("broken");
    }
    @Test void rateLimitIsSlidingPerSenderAndGloballyBounded() throws Exception {
        var limit = new BeaconResponder.RateLimit();
        var ip = InetAddress.getByName("10.1.1.1");
        for (int i = 0; i < 5; i++) assertThat(limit.allow(ip, i)).isTrue();
        assertThat(limit.allow(ip, 900_000_000L)).isFalse();
        assertThat(limit.allow(ip, 1_000_000_000L)).isTrue();
        limit = new BeaconResponder.RateLimit();
        for (int i = 0; i < 100; i++) assertThat(limit.allow(InetAddress.getByName("10.1.0." + i), i)).isTrue();
        for (int i = 0; i < 1000; i++) assertThat(limit.allow(InetAddress.getByName("10.2." + (i / 256) + "." + (i % 256)), 100)).isFalse();
        assertThat(limit.addressCount()).isEqualTo(100);
        assertThat(limit.allow(ip, 1_000_000_100L)).isTrue();
        assertThat(limit.addressCount()).isEqualTo(1);
    }
    @Test void handlerRefusesForeignSubnetAndIdentityWithoutConsumingQuota() throws Exception {
        String id = "05b1bfb8-1e99-43ba-84d3-38222b5e0ca1";
        var probe = new org.milk13.joint.protocol.BeaconCodec.Probe("0123456789abcdef", null);
        var limit = new BeaconResponder.RateLimit();
        assertThat(BeaconResponder.accepts(probe, InetAddress.getByName("8.8.8.8"), id, limit, 0)).isFalse();
        assertThat(BeaconResponder.accepts(new org.milk13.joint.protocol.BeaconCodec.Probe(probe.nonce(),
                "05b1bfb8-1e99-43ba-84d3-38222b5e0ca2"), InetAddress.getLoopbackAddress(), id, limit, 0)).isFalse();
        assertThat(limit.addressCount()).isZero();
        assertThat(BeaconResponder.accepts(probe, InetAddress.getLoopbackAddress(), id, limit, 0)).isTrue();
        assertThat(limit.addressCount()).isEqualTo(1);
    }

    @Test void onlyOwnSubnetAndLoopbackAreAllowed() throws Exception {
        var local = InetAddress.getByName("192.168.1.10");
        assertThat(BeaconResponder.sameSubnet(InetAddress.getByName("192.168.1.20"), local, 24)).isTrue();
        assertThat(BeaconResponder.sameSubnet(InetAddress.getByName("192.168.2.20"), local, 24)).isFalse();
        assertThat(BeaconResponder.sameSubnet(InetAddress.getByName("8.8.8.8"), local, 24)).isFalse();
        assertThat(BeaconResponder.sameSubnet(InetAddress.getByName("::1"), local, 24)).isFalse();
        assertThat(BeaconResponder.localSender(InetAddress.getByName("127.0.0.1"))).isTrue();
        assertThat(BeaconResponder.localSender(InetAddress.getByName("224.0.0.251"))).isFalse();
        assertThat(BeaconResponder.localSender(InetAddress.getByName("0.0.0.0"))).isFalse();
    }
}
