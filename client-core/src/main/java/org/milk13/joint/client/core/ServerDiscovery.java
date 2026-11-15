package org.milk13.joint.client.core;

import java.io.IOException;
import java.net.Inet4Address;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import javax.jmdns.JmDNS;
import javax.jmdns.ServiceEvent;
import javax.jmdns.ServiceInfo;
import javax.jmdns.ServiceListener;
import org.milk13.joint.protocol.ProtocolConstants;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Finds Joint servers in the local network via mDNS (service type {@code _joint._tcp}).
 *
 * <p>If nothing is found (multicast blocked by the network, a firewall or Docker), the user
 * enters the address manually, see {@link ServerAddress#parse(String)}. {@link #search} also
 * reports what happened on each network interface, to find out why nothing was found.
 *
 * <p>On Android, the app must hold a {@code WifiManager.MulticastLock} while discovering,
 * otherwise the system drops incoming multicast packets.
 */
public final class ServerDiscovery {

    /**
     * JmDNS logs through SLF4J. Creating a logger here initializes SLF4J once, before the
     * search threads start; otherwise SLF4J prints a warning about logging calls made by several
     * threads during its initialization.
     */
    private static final Logger log = LoggerFactory.getLogger(ServerDiscovery.class);

    /**
     * What happened on one network interface.
     *
     * @param seen     service names whose announcement arrived (multicast reached us)
     * @param resolved servers whose address and port are known
     * @param error    the exception, if mDNS could not be used on this interface; otherwise null
     */
    public record InterfaceReport(String interfaceName, String address, List<String> seen,
                                  List<ServerAddress> resolved, String error) {

        @Override
        public String toString() {
            String where = interfaceName + " (" + address + "): ";
            if (error != null) {
                return where + "ERROR " + error;
            }
            return where + seen.size() + " seen, " + resolved.size() + " resolved"
                    + (seen.isEmpty() ? "" : " " + seen);
        }
    }

    /**
     * The servers found, plus the details of each interface.
     *
     * @param selfTest when nothing was found: whether this computer receives its own multicast
     *                 packets (see {@link MulticastSelfTest}); empty otherwise
     */
    public record Result(List<ServerAddress> servers, List<InterfaceReport> interfaces, List<String> skipped,
                         List<MulticastSelfTest.Check> selfTest) {

        /** A multi-line description for diagnostics (TUI {@code --discover}, test failures). */
        public String describe() {
            StringBuilder text = new StringBuilder();
            text.append("Servers found: ").append(servers.isEmpty() ? "none" : servers).append('\n');
            if (interfaces.isEmpty()) {
                text.append("No usable network interface (up, multicast, IPv4, not loopback)\n");
            }
            for (InterfaceReport report : interfaces) {
                text.append("  searched ").append(report).append('\n');
            }
            for (String reason : skipped) {
                text.append("  skipped  ").append(reason).append('\n');
            }
            boolean anyError = interfaces.stream().anyMatch(report -> report.error() != null);
            if (servers.isEmpty() && anyError) {
                text.append("Hint: 'Address already in use' means another program holds UDP port 5353 without\n"
                        + "      sharing it (check: ss -ulpn 'sport = :5353').\n");
            }
            if (!selfTest.isEmpty()) {
                text.append("Multicast self-test (this computer sends a packet to itself on each interface):\n");
                for (MulticastSelfTest.Check check : selfTest) {
                    text.append("  ").append(check).append('\n');
                }
                for (String line : MulticastSelfTest.interpret(selfTest)) {
                    text.append("  => ").append(line).append('\n');
                }
            }
            if (servers.isEmpty()) {
                text.append("Without discovery, connect with the server's address, e.g. localhost:8080 on the\n"
                        + "server's own computer.\n");
            }
            return text.toString();
        }
    }

    /** Like {@link #search}, but returns only the servers. */
    public List<ServerAddress> discover(Duration timeout) throws IOException, InterruptedException {
        return search(timeout).servers();
    }

    /**
     * Searches on every local network interface at the same time and blocks for about
     * {@code timeout} (plus 1-2 s for starting and stopping JmDNS).
     */
    public Result search(Duration timeout) throws IOException, InterruptedException {
        LanAddresses.Scan scan = LanAddresses.scan();
        List<LanAddresses.LanAddress> addresses = scan.usable();
        if (addresses.isEmpty()) {
            return new Result(List.of(), List.of(), scan.skipped(), List.of());
        }
        ExecutorService executor = Executors.newFixedThreadPool(addresses.size());
        try {
            List<Future<InterfaceReport>> searches = new ArrayList<>();
            for (LanAddresses.LanAddress address : addresses) {
                searches.add(executor.submit(() -> searchOn(address, timeout)));
            }
            Set<ServerAddress> found = new LinkedHashSet<>();
            List<InterfaceReport> reports = new ArrayList<>();
            for (int i = 0; i < searches.size(); i++) {
                InterfaceReport report;
                try {
                    report = searches.get(i).get();
                } catch (ExecutionException e) {
                    log.debug("mDNS search failed on {}", addresses.get(i), e.getCause());
                    LanAddresses.LanAddress address = addresses.get(i);
                    report = new InterfaceReport(address.interfaceName(), address.address().getHostAddress(),
                            List.of(), List.of(), e.getCause().toString());
                }
                reports.add(report);
                found.addAll(report.resolved());
            }
            // Nothing found: check whether multicast works on this computer at all.
            List<MulticastSelfTest.Check> selfTest = found.isEmpty() ? MulticastSelfTest.run() : List.of();
            return new Result(new ArrayList<>(found), reports, scan.skipped(), selfTest);
        } finally {
            executor.shutdownNow();
        }
    }

    private static InterfaceReport searchOn(LanAddresses.LanAddress lanAddress, Duration timeout) throws IOException {
        try (JmDNS jmdns = JmDNS.create(lanAddress.address(), "joint-client")) {
            // Records every announcement that arrives, even if it cannot be resolved.
            Set<String> seen = Collections.newSetFromMap(new ConcurrentHashMap<>());
            jmdns.addServiceListener(ProtocolConstants.MDNS_SERVICE_TYPE, new ServiceListener() {
                @Override
                public void serviceAdded(ServiceEvent event) {
                    seen.add(event.getName());
                }

                @Override
                public void serviceRemoved(ServiceEvent event) {
                }

                @Override
                public void serviceResolved(ServiceEvent event) {
                    seen.add(event.getName());
                }
            });
            List<ServerAddress> servers = new ArrayList<>();
            for (ServiceInfo info : jmdns.list(ProtocolConstants.MDNS_SERVICE_TYPE, timeout.toMillis())) {
                String host = hostOf(info);
                if (host != null && info.getPort() > 0) {
                    servers.add(new ServerAddress(info.getName(), host, info.getPort()));
                }
            }
            return new InterfaceReport(lanAddress.interfaceName(), lanAddress.address().getHostAddress(),
                    new ArrayList<>(seen), servers, null);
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
