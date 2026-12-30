package org.milk13.joint.client.core;

import java.io.IOException;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.SocketTimeoutException;
import java.security.SecureRandom;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import org.milk13.joint.protocol.BeaconCodec;
import org.milk13.joint.protocol.ProtocolConstants;

/** IPv4 discovery with ephemeral, interface-bound sockets. No TCP scans or public subnet scans. */
public final class BeaconSearch {
    private static final SecureRandom RANDOM = new SecureRandom();
    private final int port;
    private final Consumer<DatagramSocket> binder;
    @FunctionalInterface interface Sender { void send(DatagramSocket socket, DatagramPacket packet) throws IOException; }
    private final Sender sender;

    public BeaconSearch() { this(ProtocolConstants.BEACON_PORT, socket -> { }); }
    public BeaconSearch(int port, Consumer<DatagramSocket> binder) {
        this(port, binder, DatagramSocket::send);
    }
    BeaconSearch(int port, Consumer<DatagramSocket> binder, Sender sender) {
        this.sender = sender;
        if (port < 1 || port > 65535) throw new IllegalArgumentException("Invalid beacon port");
        this.port = port;
        this.binder = binder;
    }

    public List<DiscoveredServer> probe(InetAddress target, Duration timeout, String expectedId)
            throws IOException, InterruptedException {
        List<DiscoveredServer> found = Collections.synchronizedList(new ArrayList<>());
        try (DatagramSocket socket = socket(null)) {
            Map<String, Request> requests = new java.util.concurrent.ConcurrentHashMap<>();
            send(socket, requests, target, "probe", expectedId);
            receiveUntil(socket, requests, System.nanoTime() + timeout.toNanos(), expectedId, found::add);
        }
        return new ArrayList<>(found);
    }

    void search(LanAddresses.LanAddress local, Duration timeout, boolean sweep, boolean thorough, String expectedId, Set<InetAddress> ownAddresses,
                BooleanSupplier anyFound, Consumer<DiscoveredServer> found, Consumer<String> report)
            throws IOException, InterruptedException {
        long start = System.nanoTime();
        long end = start + Math.max(timeout.toNanos(), sweep ? Duration.ofSeconds(6).toNanos() : 0);
        Map<String, Request> requests = new java.util.concurrent.ConcurrentHashMap<>();
        try (DatagramSocket socket = socket(local.address())) {
            Thread receiver = new Thread(() -> {
                try { receiveUntil(socket, requests, end, expectedId, found); }
                catch (IOException e) { if (!socket.isClosed()) report.accept("receive: " + e.getMessage()); }
                catch (InterruptedException e) { Thread.currentThread().interrupt(); }
            }, "joint-beacon-receive");
            receiver.setDaemon(true);
            receiver.start();
            try {
                int sent = 0;
                for (int i = 0; i < 3; i++) {
                    if (local.broadcast() != null) {
                        if (trySend(socket, requests, local.broadcast(), "probe", expectedId, true)) sent++;
                    }
                    if (trySend(socket, requests, InetAddress.getByName("255.255.255.255"), "probe", expectedId, true)) sent++;
                    if (i < 2) Thread.sleep(300);
                }
                report.accept("probe: " + sent + " broadcasts sent (individual send failures do not stop sweep)");
                if (sweep) {
                    long delay = 1500 - (System.nanoTime() - start) / 1_000_000;
                    if (delay > 0) Thread.sleep(delay);
                    List<InetAddress> targets = new ArrayList<>(sweepTargets(local.address(), local.prefix()));
                    targets.removeAll(ownAddresses);
                    if (thorough || !anyFound.getAsBoolean()) {
                        int sweepSent = 0;
                        for (int pass = 0; pass < 2; pass++) {
                            for (int i = 0; i < targets.size(); i++) {
                                if (Thread.currentThread().isInterrupted()) throw new InterruptedException();
                                if (trySend(socket, requests, targets.get(i), "sweep", expectedId, false)) sweepSent++;
                                if ((i + 1) % 32 == 0) Thread.sleep(50);
                            }
                            if (pass == 0) Thread.sleep(700);
                        }
                        report.accept("sweep: " + targets.size() + " private addresses, two passes; sent=" + sweepSent
                                + ", failed=" + (targets.size() * 2 - sweepSent));
                    } else report.accept("sweep: skipped (server already found)");
                } else report.accept("sweep: disabled");
                long remaining = (end - System.nanoTime()) / 1_000_000;
                if (remaining > 0) receiver.join(remaining);
            } finally {
                socket.close();
                receiver.interrupt();
                receiver.join(1000);
            }
        }
    }

    private DatagramSocket socket(InetAddress local) throws IOException {
        DatagramSocket socket = new DatagramSocket(null);
        try {
            binder.accept(socket);
            if (!socket.isBound()) socket.bind(new InetSocketAddress(local, 0));
            socket.setBroadcast(true);
            socket.setSoTimeout(100);
            return socket;
        } catch (IOException | RuntimeException e) { socket.close(); throw e; }
    }

    private boolean trySend(DatagramSocket socket, Map<String, Request> requests, InetAddress target,
                            String method, String expectedId, boolean broadcast) throws IOException {
        try { send(socket, requests, target, method, expectedId, broadcast); return true; }
        catch (IOException e) {
            if (socket.isClosed()) throw e;
            return false;
        }
    }

    private record Request(InetAddress target, String method, boolean broadcast) { }

    private void send(DatagramSocket socket, Map<String, Request> requests, InetAddress target,
                      String method, String expectedId) throws IOException {
        send(socket, requests, target, method, expectedId, false);
    }

    private void send(DatagramSocket socket, Map<String, Request> requests, InetAddress target,
                      String method, String expectedId, boolean broadcast) throws IOException {
        byte[] random = new byte[8];
        RANDOM.nextBytes(random);
        StringBuilder nonce = new StringBuilder();
        for (byte value : random) nonce.append(String.format(java.util.Locale.ROOT, "%02x", value & 0xff));
        String n = nonce.toString();
        byte[] data = BeaconCodec.probe(n, expectedId);
        requests.put(n, new Request(target, method, broadcast));
        try { sender.send(socket, new DatagramPacket(data, data.length, target, port)); }
        catch (IOException e) { requests.remove(n); throw e; }
    }

    private void receiveUntil(DatagramSocket socket, Map<String, Request> requests, long end,
                              String expectedId, Consumer<DiscoveredServer> found)
            throws IOException, InterruptedException {
        byte[] data = new byte[BeaconCodec.MAX_REPLY + 1];
        while (System.nanoTime() < end && !socket.isClosed()) {
            if (Thread.currentThread().isInterrupted()) throw new InterruptedException();
            DatagramPacket packet = new DatagramPacket(data, data.length);
            try { socket.receive(packet); } catch (SocketTimeoutException e) { continue; }
            if (packet.getPort() != port) continue;
            String nonce = BeaconCodec.replyNonce(data, packet.getLength());
            Request request = nonce == null ? null : requests.get(nonce);
            if (request == null || (!request.broadcast() && !request.target().equals(packet.getAddress()))) continue;
            BeaconCodec.Reply reply = BeaconCodec.readReply(data, packet.getLength(), nonce, expectedId);
            if (reply == null) continue;
            ServerAddress address = new ServerAddress(reply.name(), packet.getAddress().getHostAddress(), reply.port(),
                    reply.tls() ? ServerAddress.HTTPS : ServerAddress.HTTP);
            found.accept(new DiscoveredServer(address, reply.serverId(), reply.name(), reply.tls(),
                    reply.fingerprint(), reply.registration(), Collections.singleton(request.method())));
        }
    }

    public static List<InetAddress> sweepTargets(InetAddress local, int prefix) throws IOException {
        byte[] bytes = local.getAddress();
        if (bytes.length != 4 || prefix < 1 || prefix > 32) return Collections.emptyList();
        long ip = 0;
        for (byte b : bytes) ip = (ip << 8) | (b & 0xff);
        boolean privateIp = (ip >>> 24) == 10 || (ip >>> 20) == 0xac1
                || (ip >>> 16) == 0xc0a8 || (ip >>> 16) == 0xa9fe;
        if (!privateIp) return Collections.emptyList();
        int boundedPrefix = Math.max(prefix, 24);
        if (prefix == 23) boundedPrefix = 23;
        long mask = (0xffffffffL << (32 - boundedPrefix)) & 0xffffffffL;
        long first = ip & mask, last = first | (~mask & 0xffffffffL);
        List<InetAddress> targets = new ArrayList<>();
        for (long host = first + (boundedPrefix >= 31 ? 0 : 1);
                host <= last - (boundedPrefix >= 31 ? 0 : 1); host++) {
            if (host != ip) targets.add(InetAddress.getByAddress(new byte[] {
                    (byte) (host >>> 24), (byte) (host >>> 16), (byte) (host >>> 8), (byte) host }));
        }
        return targets;
    }
}
