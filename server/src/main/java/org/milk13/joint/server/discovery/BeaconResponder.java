package org.milk13.joint.server.discovery;

import java.io.IOException;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.NetworkInterface;
import java.net.SocketException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.milk13.joint.protocol.BeaconCodec;
import org.milk13.joint.protocol.BuildInfo;
import org.milk13.joint.protocol.ProtocolConstants;
import org.milk13.joint.server.admin.ServerSettingsService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.DisposableBean;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.web.server.context.WebServerInitializedEvent;
import org.springframework.context.ApplicationListener;
import org.springframework.stereotype.Component;

/** UDP request/reply only: never announces, and never prevents HTTP from starting. */
@Component
public final class BeaconResponder implements ApplicationListener<WebServerInitializedEvent>, DisposableBean {
    private static final Logger log = LoggerFactory.getLogger(BeaconResponder.class);
    private final ServerSettingsService settings;
    private final ServerIdentity identity;
    private final boolean enabled;
    private final int port;
    private final TlsAdvertisement tls;
    private DatagramSocket socket;
    private Thread worker;

    public BeaconResponder(ServerSettingsService settings, ServerIdentity identity, TlsAdvertisement tls,
                           @Value("${joint.beacon.enabled:true}") boolean enabled,
                           @Value("${joint.beacon.port:" + ProtocolConstants.BEACON_PORT + "}") int port) {
        this.settings = settings;
        this.identity = identity;
        this.enabled = enabled;
        this.port = port;
        this.tls = tls;
    }

    @Override
    public synchronized void onApplicationEvent(WebServerInitializedEvent event) {
        if (!enabled || socket != null) return;
        try {
            socket = new DatagramSocket(null);
            socket.setReuseAddress(true);
            socket.bind(new InetSocketAddress(port));
            int httpPort = event.getWebServer().getPort();
            DatagramSocket bound = socket;
            worker = new Thread(() -> serve(bound, httpPort), "joint-beacon");
            worker.setDaemon(true);
            worker.start();
            log.info("UDP beacon listening on {} (HTTP {})", socket.getLocalPort(), httpPort);
        } catch (IOException | IllegalArgumentException e) {
            if (socket != null) socket.close();
            socket = null;
            log.warn("Cannot bind UDP beacon on {}: {}; HTTP is still available", port, e.toString());
        }
    }

    private void serve(DatagramSocket bound, int httpPort) {
        RateLimit limit = new RateLimit();
        byte[] buffer = new byte[BeaconCodec.MAX_PROBE + 1];
        while (!bound.isClosed()) {
            DatagramPacket packet = new DatagramPacket(buffer, buffer.length);
            try {
                bound.receive(packet);
                BeaconCodec.Probe probe = BeaconCodec.readProbe(buffer, packet.getLength());
                if (!accepts(probe, packet.getAddress(), identity.id(), limit, System.nanoTime())) continue;
                var current = settings.current();
                byte[] reply = BeaconCodec.reply(new BeaconCodec.Reply(probe.nonce(), identity.id(),
                        current.serverName(), httpPort, tls.enabled(), tls.fingerprint(), ProtocolConstants.PROTOCOL_VERSION,
                        BuildInfo.current().full(), current.registration()));
                bound.send(new DatagramPacket(reply, reply.length, packet.getSocketAddress()));
            } catch (IOException e) {
                if (!bound.isClosed()) log.debug("UDP beacon I/O failed", e);
            }
        }
    }

    static boolean accepts(BeaconCodec.Probe probe, InetAddress sender, String serverId, RateLimit limit, long now)
            throws SocketException {
        return probe != null && (probe.serverId() == null || probe.serverId().equals(serverId))
                && localSender(sender) && limit.allow(sender, now);
    }

    static boolean localSender(InetAddress sender) throws SocketException {
        if (sender.isLoopbackAddress()) return true;
        if (!(sender instanceof Inet4Address) || sender.isMulticastAddress() || sender.isAnyLocalAddress()) return false;
        for (NetworkInterface network : Collections.list(NetworkInterface.getNetworkInterfaces())) {
            if (!network.isUp()) continue;
            for (var address : network.getInterfaceAddresses()) {
                if (sameSubnet(sender, address.getAddress(), address.getNetworkPrefixLength())) return true;
            }
        }
        return false;
    }

    static boolean sameSubnet(InetAddress sender, InetAddress local, int prefix) {
        byte[] a = sender.getAddress(), b = local.getAddress();
        if (a.length != 4 || b.length != 4 || prefix < 1 || prefix > 32) return false;
        int left = prefix;
        for (int i = 0; i < 4; i++) {
            int bits = Math.min(8, left), mask = (0xff << (8 - bits)) & 0xff;
            if ((a[i] & mask) != (b[i] & mask)) return false;
            left -= bits;
        }
        return true;
    }

    /** Sliding windows; at most 100 addresses are retained because the global limit is applied first. */
    static final class RateLimit {
        private final List<Long> total = new ArrayList<>();
        private final Map<InetAddress, List<Long>> byAddress = new HashMap<>();

        boolean allow(InetAddress address, long now) {
            total.removeIf(time -> now - time >= 1_000_000_000L);
            byAddress.values().forEach(times -> times.removeIf(time -> now - time >= 1_000_000_000L));
            byAddress.values().removeIf(List::isEmpty);
            if (total.size() >= 100) return false;
            List<Long> times = byAddress.computeIfAbsent(address, key -> new ArrayList<>());
            if (times.size() >= 5) return false;
            times.add(now);
            total.add(now);
            return true;
        }
        int addressCount() { return byAddress.size(); }
    }

    @Override
    public synchronized void destroy() throws InterruptedException {
        if (socket != null) socket.close();
        if (worker != null) worker.join(2000);
        socket = null;
    }
}
