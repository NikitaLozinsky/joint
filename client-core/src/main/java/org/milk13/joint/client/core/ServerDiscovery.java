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
import java.util.function.Consumer;
import java.util.stream.Collectors;
import javax.jmdns.JmDNS;
import javax.jmdns.ServiceEvent;
import javax.jmdns.ServiceInfo;
import javax.jmdns.ServiceListener;
import org.milk13.joint.protocol.BeaconCodec;
import org.milk13.joint.protocol.ProtocolConstants;

/** Concurrent mDNS and UDP discovery. Discovery hints never establish trust (D19, C8). */
public final class ServerDiscovery implements DiscoverySearch {
    // Initialize SLF4J before starting JmDNS workers.
    private static final org.slf4j.Logger LOG = org.slf4j.LoggerFactory.getLogger(ServerDiscovery.class);
    private final BeaconSearch beacon;

    public ServerDiscovery() { this(new BeaconSearch()); }
    public ServerDiscovery(BeaconSearch beacon) { this.beacon = beacon; }

    public record InterfaceReport(String interfaceName, String address, List<String> seen,
                                  List<ServerAddress> resolved, String error) {
        @Override public String toString() {
            return interfaceName + " (" + address + "): " + (error == null
                    ? seen.size() + " seen, " + resolved.size() + " resolved " + seen : "ERROR " + error);
        }
    }

    public record Result(List<DiscoveredServer> servers, List<InterfaceReport> interfaces, List<String> skipped,
                         List<MulticastSelfTest.Check> selfTest, List<String> stages) {
        public Result {
            servers = immutable(servers);
            interfaces = immutable(interfaces);
            skipped = immutable(skipped);
            selfTest = immutable(selfTest);
            stages = immutable(stages);
        }
        public Result(List<DiscoveredServer> servers, List<InterfaceReport> interfaces, List<String> skipped,
                      List<MulticastSelfTest.Check> selfTest) {
            this(servers, interfaces, skipped, selfTest, Collections.emptyList());
        }
        public String describe() {
            StringBuilder text = new StringBuilder("Servers found: ")
                    .append(servers.isEmpty() ? "none" : servers).append('\n');
            for (InterfaceReport report : interfaces) text.append("  mdns ").append(report).append('\n');
            for (String stage : stages) text.append("  ").append(stage).append('\n');
            for (String reason : skipped) text.append("  skipped ").append(reason).append('\n');
            if (interfaces.isEmpty()) text.append("No usable local IPv4 interface\n");
            for (MulticastSelfTest.Check check : selfTest) text.append("  multicast self-test: ").append(check).append('\n');
            for (String line : MulticastSelfTest.interpret(selfTest)) text.append("  => ").append(line).append('\n');
            if (servers.isEmpty()) text.append("Check that the server is running on the same network and permits UDP ")
                    .append(ProtocolConstants.BEACON_PORT).append(". Enter its address manually, e.g. localhost:")
                    .append(ProtocolConstants.DEFAULT_PORT).append(" on the server's own computer.\n");
            return text.toString();
        }
        private static <T> List<T> immutable(List<T> values) {
            return Collections.unmodifiableList(new ArrayList<>(values));
        }
    }

    public List<ServerAddress> discover(Duration timeout) throws IOException, InterruptedException {
        return search(timeout).servers().stream().map(DiscoveredServer::address).collect(Collectors.toList());
    }

    public Result search(Duration timeout) throws IOException, InterruptedException {
        return search(timeout, true, false, result -> { });
    }

    /** Progress arrives on workers; callers marshal it to their UI thread. Sweep starts after 1.5 s. */
    public Result search(Duration timeout, boolean sweep, boolean thorough, Consumer<Result> progress)
            throws IOException, InterruptedException {
        return search(timeout, sweep, thorough, progress, null, null);
    }

    /** Keep distinct addresses for a claimed identity until TLS can authenticate them. */
    public List<DiscoveredServer> find(String id, String fingerprint, boolean sweep)
            throws IOException, InterruptedException {
        return search(Duration.ofSeconds(3), sweep, true, ignored -> { }, id, fingerprint).servers();
    }

    private Result search(Duration timeout, boolean sweep, boolean thorough, Consumer<Result> progress,
                          String id, String fingerprint) throws IOException, InterruptedException {
        LanAddresses.Scan scan = LanAddresses.scan();
        Accumulator results = new Accumulator(scan.usable(), scan.skipped(), progress, id != null);
        Consumer<DiscoveredServer> found = server -> {
            if (id == null || (id.equals(server.serverId()) && server.tls()
                    && fingerprint.equals(server.shortFingerprint()))) results.add(server);
        };
        progress.accept(results.snapshot());
        if (scan.usable().isEmpty()) return results.snapshot();
        ExecutorService executor = Executors.newFixedThreadPool(scan.usable().size() * 2);
        List<Future<?>> searches = new ArrayList<>();
        try {
            for (LanAddresses.LanAddress address : scan.usable()) {
                searches.add(executor.submit(() -> {
                    try { results.report(searchOn(address, timeout, found)); }
                    catch (IOException e) {
                        results.report(new InterfaceReport(address.interfaceName(), address.address().getHostAddress(),
                                Collections.emptyList(), Collections.emptyList(), e.toString()));
                    }
                }));
            }
            // One UDP socket and one bounded sweep per interface, even when it has IPv4 aliases.
            for (LanAddresses.LanAddress address : beaconInterfaces(scan.usable())) {
                searches.add(executor.submit(() -> {
                    try {
                        beacon.search(address, timeout, sweep, thorough, id,
                                scan.usable().stream().map(LanAddresses.LanAddress::address).collect(Collectors.toSet()),
                                results::anyFound, found,
                                line -> results.stage(address.interfaceName() + " " + line));
                    } catch (IOException e) { results.stage(address.interfaceName() + " beacon: " + e.getMessage()); }
                    catch (InterruptedException e) { Thread.currentThread().interrupt(); }
                }));
            }
            for (Future<?> search : searches) {
                try { search.get(); }
                catch (ExecutionException e) { throw new IOException("Discovery worker failed", e.getCause()); }
            }
            Result result = results.snapshot();
            return id == null && result.servers().isEmpty() ? new Result(result.servers(), result.interfaces(), result.skipped(),
                    MulticastSelfTest.run(), result.stages()) : result;
        } finally {
            for (Future<?> search : searches) search.cancel(true);
            executor.shutdownNow();
        }
    }

    static List<LanAddresses.LanAddress> beaconInterfaces(List<LanAddresses.LanAddress> addresses) {
        java.util.Map<String, LanAddresses.LanAddress> interfaces = new java.util.LinkedHashMap<>();
        for (LanAddresses.LanAddress address : addresses) {
            LanAddresses.LanAddress before = interfaces.get(address.interfaceName());
            if (before == null || (!privateAddress(before.address()) && privateAddress(address.address())))
                interfaces.put(address.interfaceName(), address);
        }
        return new ArrayList<>(interfaces.values());
    }

    private static boolean privateAddress(java.net.InetAddress address) {
        return address.isSiteLocalAddress() || address.isLinkLocalAddress();
    }

    private static final class Accumulator {
        private final List<DiscoveredServer> servers = new ArrayList<>();
        private final List<InterfaceReport> reports = new ArrayList<>();
        private final List<String> stages = new ArrayList<>();
        private final List<String> skipped;
        private final Consumer<Result> progress;
        private final boolean byAddress;
        Accumulator(List<LanAddresses.LanAddress> addresses, List<String> skipped, Consumer<Result> progress, boolean byAddress) {
            this.byAddress = byAddress;
            this.skipped = skipped;
            this.progress = progress;
            for (LanAddresses.LanAddress address : addresses) reports.add(new InterfaceReport(address.interfaceName(),
                    address.address().getHostAddress(), Collections.emptyList(), Collections.emptyList(), null));
        }
        synchronized boolean anyFound() { return !servers.isEmpty(); }
        synchronized Result snapshot() { return new Result(servers, reports, skipped, Collections.emptyList(), stages); }
        synchronized void add(DiscoveredServer server) {
            for (int i = 0; i < servers.size(); i++) {
                if (byAddress ? servers.get(i).address().sameServer(server.address()) : servers.get(i).sameServer(server)) {
                    servers.set(i, servers.get(i).merge(server));
                    progress.accept(snapshot());
                    return;
                }
            }
            servers.add(server);
            progress.accept(snapshot());
        }
        synchronized void report(InterfaceReport report) {
            reports.removeIf(before -> before.interfaceName().equals(report.interfaceName()) && before.address().equals(report.address()));
            reports.add(report);
            progress.accept(snapshot());
        }
        synchronized void stage(String stage) { stages.add(stage); progress.accept(snapshot()); }
    }

    private static InterfaceReport searchOn(LanAddresses.LanAddress local, Duration timeout,
                                             Consumer<DiscoveredServer> found) throws IOException {
        if (!local.multicast()) return new InterfaceReport(local.interfaceName(), local.address().getHostAddress(),
                Collections.emptyList(), Collections.emptyList(), "interface does not support multicast");
        try (JmDNS jmdns = JmDNS.create(local.address(), "joint-client")) {
            Set<String> seen = Collections.newSetFromMap(new ConcurrentHashMap<>());
            List<ServerAddress> resolved = Collections.synchronizedList(new ArrayList<>());
            Consumer<ServiceInfo> accept = info -> {
                String host = hostOf(info);
                if (host == null || info.getPort() < 1 || info.getPort() > 65535) return;
                String name = BeaconCodec.cleanName(info.getName());
                boolean tls = "1".equals(info.getPropertyString("tls")) || "true".equals(info.getPropertyString("tls"));
                ServerAddress address = new ServerAddress(name, host, info.getPort(), tls ? "https" : "http");
                resolved.add(address);
                found.accept(new DiscoveredServer(address, info.getPropertyString("id"), name, tls,
                        info.getPropertyString("fp"), info.getPropertyString("reg"), Collections.singleton("mdns")));
            };
            jmdns.addServiceListener(ProtocolConstants.MDNS_SERVICE_TYPE, new ServiceListener() {
                @Override public void serviceAdded(ServiceEvent event) {
                    seen.add(BeaconCodec.cleanName(event.getName()));
                    jmdns.requestServiceInfo(event.getType(), event.getName());
                }
                @Override public void serviceRemoved(ServiceEvent event) { }
                @Override public void serviceResolved(ServiceEvent event) { accept.accept(event.getInfo()); }
            });
            for (ServiceInfo info : jmdns.list(ProtocolConstants.MDNS_SERVICE_TYPE, timeout.toMillis())) accept.accept(info);
            return new InterfaceReport(local.interfaceName(), local.address().getHostAddress(), new ArrayList<>(seen),
                    new ArrayList<>(new LinkedHashSet<>(resolved)), null);
        }
    }

    private static String hostOf(ServiceInfo info) {
        for (var address : info.getInetAddresses()) {
            if (address instanceof Inet4Address) return address.getHostAddress();
        }
        return null;
    }
}
