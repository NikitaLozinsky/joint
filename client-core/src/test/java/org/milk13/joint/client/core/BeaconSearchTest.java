package org.milk13.joint.client.core;

import static org.assertj.core.api.Assertions.assertThat;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetAddress;
import java.time.Duration;
import java.util.Set;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.milk13.joint.protocol.BeaconCodec;

class BeaconSearchTest {
    @Test void sweepIsPrivateBoundedAndExcludesOwnNetworkAndBroadcast() throws Exception {
        for (int prefix : new int[] {16, 22, 24}) {
            var targets = BeaconSearch.sweepTargets(InetAddress.getByName("10.2.3.10"), prefix);
            assertThat(targets).hasSize(253).allMatch(ip -> ip.getHostAddress().startsWith("10.2.3."));
            assertThat(targets).doesNotContain(InetAddress.getByName("10.2.3.10"), InetAddress.getByName("10.2.3.0"), InetAddress.getByName("10.2.3.255"));
        }
        assertThat(BeaconSearch.sweepTargets(InetAddress.getByName("192.168.2.1"), 23)).hasSize(509);
        assertThat(BeaconSearch.sweepTargets(InetAddress.getByName("172.16.0.1"), 30)).extracting(InetAddress::getHostAddress).containsExactly("172.16.0.2");
        assertThat(BeaconSearch.sweepTargets(InetAddress.getByName("169.254.1.10"), 24)).hasSize(253);
        for (String address : new String[] {"8.8.8.8", "100.64.0.1", "172.15.0.1", "172.32.0.1", "127.0.0.1"})
            assertThat(BeaconSearch.sweepTargets(InetAddress.getByName(address), 24)).isEmpty();
        assertThat(BeaconSearch.sweepTargets(InetAddress.getByName("10.2.3.10"), 31))
                .extracting(InetAddress::getHostAddress).containsExactly("10.2.3.11");
        assertThat(BeaconSearch.sweepTargets(InetAddress.getByName("10.2.3.10"), 32)).isEmpty();
    }

    @Tag("integration") @Test void directedProbeUsesEphemeralSocketAndIgnoresForeignNonce() throws Exception {
        var executor = Executors.newSingleThreadExecutor();
        try (var responder = new DatagramSocket(0, InetAddress.getLoopbackAddress())) {
            var task = executor.submit(() -> {
                byte[] bytes = new byte[513];
                DatagramPacket packet = new DatagramPacket(bytes, bytes.length);
                responder.receive(packet);
                assertThat(packet.getPort()).isNotEqualTo(responder.getLocalPort());
                BeaconCodec.Probe probe = BeaconCodec.readProbe(bytes, packet.getLength());
                for (String nonce : new String[] {"1111111111111111", probe.nonce()}) {
                    byte[] reply = BeaconCodec.reply(new BeaconCodec.Reply(nonce, "05b1bfb8-1e99-43ba-84d3-38222b5e0ca1", "Lab", 4321, false, null, 3, "1", "open"));
                    responder.send(new DatagramPacket(reply, reply.length, packet.getSocketAddress()));
                }
                return null;
            });
            AtomicBoolean bound = new AtomicBoolean();
            var result = new BeaconSearch(responder.getLocalPort(), socket -> bound.set(true))
                    .probe(InetAddress.getLoopbackAddress(), Duration.ofMillis(350), null);
            task.get(2, TimeUnit.SECONDS);
            assertThat(bound).isTrue();
            assertThat(result).hasSize(1);
            assertThat(result.get(0).address().port()).isEqualTo(4321);
            assertThat(result.get(0).foundBy()).containsExactly("probe");
        } finally { executor.shutdownNow(); }
    }

    @Test void discoveriesMergeByIdentityOrAddressAndPreserveMethods() {
        var address = new ServerAddress("Lab", "10.0.0.1", 3210);
        var first = new DiscoveredServer(address, "05b1bfb8-1e99-43ba-84d3-38222b5e0ca1", "Lab", false, null, "open", Set.of("probe"));
        var second = new DiscoveredServer(new ServerAddress("Lab", "10.0.0.2", 3210), first.serverId(), "Lab", false, null, "open", Set.of("sweep"));
        assertThat(first.sameServer(second)).isTrue();
        assertThat(first.merge(second).foundBy()).containsExactlyInAnyOrder("probe", "sweep");
        var mdns = new DiscoveredServer(address, null, "Lab\n\u202e", false, null, null, Set.of("mdns"));
        assertThat(first.sameServer(mdns)).isTrue();
        assertThat(first.merge(mdns).serverId()).isEqualTo(first.serverId());
        assertThat(mdns.name()).isEqualTo("Lab");
        assertThat(mdns.sameServer(new DiscoveredServer(new ServerAddress("Lab", "10.0.0.1", 3210, "https"),
                null, "Lab", true, null, null, Set.of("mdns")))).isTrue();
    }
    @Test void onlyOneUdpSweepIsScheduledForAnInterfaceWithAliases() throws Exception {
        var first = new LanAddresses.LanAddress("eth0", InetAddress.getByName("10.0.0.1"), 24, null, true);
        var alias = new LanAddresses.LanAddress("eth0", InetAddress.getByName("10.0.1.1"), 24, null, true);
        var second = new LanAddresses.LanAddress("eth1", InetAddress.getByName("10.0.2.1"), 24, null, true);
        assertThat(ServerDiscovery.beaconInterfaces(java.util.List.of(first, alias, second))).containsExactly(first, second);
    }

    @Tag("integration") @Test void broadcastAndOneUnicastFailureDoNotCancelTheRemainingSweep() throws Exception {
        var local = new LanAddresses.LanAddress("fake", InetAddress.getByName("10.1.1.1"), 29, null, false);
        java.util.List<String> destinations = new java.util.concurrent.CopyOnWriteArrayList<>();
        var search = new BeaconSearch(12345, socket -> {
            try { socket.bind(new java.net.InetSocketAddress(InetAddress.getLoopbackAddress(), 0)); }
            catch (java.io.IOException e) { throw new java.io.UncheckedIOException(e); }
        }, (socket, packet) -> {
            destinations.add(packet.getAddress().getHostAddress());
            throw new java.io.IOException("simulated send failure");
        });
        java.util.List<String> reports = new java.util.concurrent.CopyOnWriteArrayList<>();
        search.search(local, Duration.ofMillis(900), true, true, null, Set.of(local.address(), InetAddress.getByName("10.1.1.2")),
                () -> false, server -> { }, reports::add);
        assertThat(destinations).containsExactly("255.255.255.255", "255.255.255.255", "255.255.255.255",
                "10.1.1.3", "10.1.1.4", "10.1.1.5", "10.1.1.6", "10.1.1.3", "10.1.1.4", "10.1.1.5", "10.1.1.6");
        assertThat(reports).anyMatch(line -> line.contains("probe: 0"));
        assertThat(reports).contains("sweep: 4 private addresses, two passes; sent=0, failed=8");
    }

    @Tag("integration") @Test void disabledSweepStillAllowsBroadcastAndNeverQueriesIndividualAddresses() throws Exception {
        var local = new LanAddresses.LanAddress("fake", InetAddress.getByName("10.1.1.1"), 29, null, false);
        java.util.List<String> destinations = new java.util.concurrent.CopyOnWriteArrayList<>();
        var search = new BeaconSearch(12345, socket -> {
            try { socket.bind(new java.net.InetSocketAddress(InetAddress.getLoopbackAddress(), 0)); }
            catch (java.io.IOException e) { throw new java.io.UncheckedIOException(e); }
        }, (socket, packet) -> {
            assertThat(BeaconCodec.readProbe(packet.getData(), packet.getLength()).serverId())
                    .isEqualTo("05b1bfb8-1e99-43ba-84d3-38222b5e0ca1");
            destinations.add(packet.getAddress().getHostAddress());
        });
        java.util.List<String> reports = new java.util.concurrent.CopyOnWriteArrayList<>();
        search.search(local, Duration.ofMillis(900), false, true, "05b1bfb8-1e99-43ba-84d3-38222b5e0ca1",
                Set.of(local.address()), () -> false, server -> { }, reports::add);
        assertThat(destinations).containsExactly("255.255.255.255", "255.255.255.255", "255.255.255.255");
        assertThat(reports).contains("sweep: disabled");
    }

}
