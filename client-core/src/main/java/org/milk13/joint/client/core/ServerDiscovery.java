package org.milk13.joint.client.core;

import java.io.IOException;
import java.net.Inet4Address;
import java.net.InetAddress;
import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import javax.jmdns.JmDNS;
import javax.jmdns.ServiceInfo;
import org.milk13.joint.protocol.ProtocolConstants;

/**
 * Finds Joint servers in the local network via mDNS (service type {@code _joint._tcp}).
 *
 * <p>If nothing is found (multicast blocked by the network, a firewall or Docker), the user
 * enters the address manually, see {@link ServerAddress#parse(String)}.
 *
 * <p>On Android, the app must hold a {@code WifiManager.MulticastLock} while discovering,
 * otherwise the system drops incoming multicast packets.
 */
public final class ServerDiscovery {

    /**
     * Searches on every local network interface at the same time and blocks for about
     * {@code timeout}.
     *
     * @return the servers found, without duplicates; empty if none answered
     */
    public List<ServerAddress> discover(Duration timeout) throws IOException, InterruptedException {
        List<InetAddress> addresses = LanAddresses.find();
        if (addresses.isEmpty()) {
            return List.of();
        }
        ExecutorService executor = Executors.newFixedThreadPool(addresses.size());
        try {
            List<Future<List<ServerAddress>>> searches = new ArrayList<>();
            for (InetAddress address : addresses) {
                searches.add(executor.submit(() -> discoverOn(address, timeout)));
            }
            Set<ServerAddress> found = new LinkedHashSet<>();
            for (Future<List<ServerAddress>> search : searches) {
                try {
                    found.addAll(search.get());
                } catch (ExecutionException e) {
                    // mDNS does not work on this interface; the others may still find servers.
                }
            }
            return new ArrayList<>(found);
        } finally {
            executor.shutdownNow();
        }
    }

    private static List<ServerAddress> discoverOn(InetAddress address, Duration timeout) throws IOException {
        try (JmDNS jmdns = JmDNS.create(address, "joint-client")) {
            List<ServerAddress> servers = new ArrayList<>();
            for (ServiceInfo info : jmdns.list(ProtocolConstants.MDNS_SERVICE_TYPE, timeout.toMillis())) {
                String host = hostOf(info);
                if (host != null && info.getPort() > 0) {
                    servers.add(new ServerAddress(info.getName(), host, info.getPort()));
                }
            }
            return servers;
        }
    }

    /** Prefers an IPv4 address, because that is what the server advertises. */
    private static String hostOf(ServiceInfo info) {
        Inet4Address[] ipv4 = info.getInet4Addresses();
        if (ipv4.length > 0) {
            return ipv4[0].getHostAddress();
        }
        String[] any = info.getHostAddresses();
        return any.length > 0 ? any[0] : null;
    }
}
