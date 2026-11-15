package org.milk13.joint.client.core;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.net.DatagramPacket;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.MulticastSocket;
import java.net.NetworkInterface;
import java.net.SocketTimeoutException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

/**
 * Checks whether this computer can send a multicast packet on a network interface and receive
 * it back itself.
 *
 * <p>The kernel delivers ("loops back") multicast packets to listeners on the same computer.
 * So a discovery between two programs on one computer does not involve the Wi-Fi, the switch or
 * the router at all: if this check fails, the cause is on this computer. Each interface is
 * checked twice: on the mDNS group and port (224.0.0.251, UDP 5353) and on a group and port that
 * no other program uses, to tell a problem with port 5353 from a general one.
 *
 * <p>The packet sent is a valid mDNS query for a random name that nobody owns, with TTL 1 (it
 * does not leave the local network); other mDNS programs simply do not answer it. No special
 * rights are needed and nothing on the system is changed.
 */
public final class MulticastSelfTest {

    private static final String MDNS_GROUP = "224.0.0.251";
    private static final int MDNS_PORT = 5353;
    /** Administratively scoped group and a port no common program uses. */
    private static final String COMPARISON_GROUP = "239.255.77.77";
    private static final int COMPARISON_PORT = 45353;
    private static final long WAIT_MILLIS = 1_500;

    /** The outcome on one interface for one group and port. */
    public record Check(String interfaceName, String target, Outcome outcome, String detail) {
        @Override
        public String toString() {
            return interfaceName + " " + target + ": " + outcome.text + (detail.isEmpty() ? "" : " (" + detail + ")");
        }
    }

    public enum Outcome {
        RECEIVED("received"),
        NOT_RECEIVED("sent, but NOT received within " + WAIT_MILLIS + " ms"),
        SEND_FAILED("SEND FAILED"),
        CANNOT_LISTEN("cannot listen on the port"),
        ERROR("error");

        private final String text;

        Outcome(String text) {
            this.text = text;
        }
    }

    private MulticastSelfTest() {
    }

    /** Runs the checks for all usable interfaces at the same time (takes about 1.5 s). */
    public static List<Check> run() throws IOException, InterruptedException {
        List<LanAddresses.LanAddress> addresses = LanAddresses.scan().usable();
        if (addresses.isEmpty()) {
            return List.of();
        }
        ExecutorService executor = Executors.newFixedThreadPool(addresses.size() * 2);
        try {
            List<Future<Check>> checks = new ArrayList<>();
            for (LanAddresses.LanAddress address : addresses) {
                checks.add(executor.submit(() -> check(address, MDNS_GROUP, MDNS_PORT)));
                checks.add(executor.submit(() -> check(address, COMPARISON_GROUP, COMPARISON_PORT)));
            }
            List<Check> results = new ArrayList<>();
            for (Future<Check> check : checks) {
                try {
                    results.add(check.get());
                } catch (ExecutionException e) {
                    throw new IOException("Multicast self-test failed", e.getCause());
                }
            }
            return results;
        } finally {
            executor.shutdownNow();
        }
    }

    /** What the results mean, in a few lines (for the discovery report). */
    public static List<String> interpret(List<Check> checks) {
        List<String> lines = new ArrayList<>();
        if (checks.isEmpty()) {
            return lines;
        }
        boolean anySendFailed = checks.stream().anyMatch(c -> c.outcome() == Outcome.SEND_FAILED);
        boolean anyReceived = checks.stream().anyMatch(c -> c.outcome() == Outcome.RECEIVED);
        boolean mdnsReceived = checks.stream()
                .anyMatch(c -> c.target().endsWith(":" + MDNS_PORT) && c.outcome() == Outcome.RECEIVED);
        boolean comparisonReceived = checks.stream()
                .anyMatch(c -> c.target().endsWith(":" + COMPARISON_PORT) && c.outcome() == Outcome.RECEIVED);
        boolean cannotListenOnMdns = checks.stream()
                .anyMatch(c -> c.target().endsWith(":" + MDNS_PORT) && c.outcome() == Outcome.CANNOT_LISTEN);

        if (anySendFailed) {
            lines.add("Sending multicast fails on this computer. Usually a packet filter rule for outgoing");
            lines.add("traffic does that, for example the 'kill switch' of a VPN client.");
        } else if (!anyReceived) {
            lines.add("This computer does not receive its own multicast packets, on any interface and port.");
            lines.add("This happens on this computer, before the Wi-Fi or the router is involved: incoming");
            lines.add("multicast is dropped here, typically by packet filter rules (also rules loaded by VPN");
            lines.add("or container software without a firewall service).");
        } else if (comparisonReceived && !mdnsReceived) {
            lines.add("Multicast works on this computer, but not on UDP port 5353 (mDNS): a rule for this port,");
            lines.add("or another program on port 5353 interferes (check: ss -ulpn 'sport = :5353').");
            if (cannotListenOnMdns) {
                lines.add("Another program holds UDP port 5353 exclusively.");
            }
        } else {
            lines.add("Multicast works on this computer, also on the mDNS port. If no server is found, the server");
            lines.add("is not running or not announced yet here, or (other computers) the network does not pass");
            lines.add("multicast between devices (Wi-Fi client isolation, different networks, Docker bridge).");
        }
        return lines;
    }

    private static Check check(LanAddresses.LanAddress address, String group, int port) {
        String target = group + ":" + port;
        String name = address.interfaceName();
        try {
            NetworkInterface networkInterface = NetworkInterface.getByInetAddress(address.address());
            InetAddress groupAddress = InetAddress.getByName(group);
            byte[] probe = probeQuery();
            try (MulticastSocket receiver = new MulticastSocket(null)) {
                // Share the port with other programs (mDNS responders do the same).
                receiver.setReuseAddress(true);
                try {
                    receiver.bind(new InetSocketAddress(port));
                } catch (IOException e) {
                    return new Check(name, target, Outcome.CANNOT_LISTEN, String.valueOf(e.getMessage()));
                }
                receiver.joinGroup(new InetSocketAddress(groupAddress, port), networkInterface);
                receiver.setSoTimeout(200);

                try (MulticastSocket sender = new MulticastSocket(0)) {
                    sender.setNetworkInterface(networkInterface);
                    sender.setTimeToLive(1);
                    sender.send(new DatagramPacket(probe, probe.length, groupAddress, port));
                } catch (IOException e) {
                    return new Check(name, target, Outcome.SEND_FAILED, String.valueOf(e.getMessage()));
                }

                byte[] buffer = new byte[1500];
                long deadline = System.nanoTime() + WAIT_MILLIS * 1_000_000;
                while (System.nanoTime() < deadline) {
                    DatagramPacket packet = new DatagramPacket(buffer, buffer.length);
                    try {
                        receiver.receive(packet);
                    } catch (SocketTimeoutException e) {
                        continue;
                    }
                    // Other mDNS traffic may arrive too; only our own probe counts.
                    if (Arrays.equals(Arrays.copyOf(packet.getData(), packet.getLength()), probe)) {
                        return new Check(name, target, Outcome.RECEIVED, "");
                    }
                }
                return new Check(name, target, Outcome.NOT_RECEIVED, "");
            }
        } catch (IOException e) {
            return new Check(name, target, Outcome.ERROR, e.toString());
        }
    }

    /** A DNS query (RFC 1035) for the A record of "joint-selftest-<random>.local". */
    private static byte[] probeQuery() {
        String label = "joint-selftest-" + Long.toHexString(new Random().nextLong() & 0xffffffffL);
        ByteArrayOutputStream query = new ByteArrayOutputStream();
        byte[] header = {0, 0, 0, 0, 0, 1, 0, 0, 0, 0, 0, 0}; // id 0, flags 0, one question
        query.write(header, 0, header.length);
        for (String part : new String[] {label, "local"}) {
            byte[] bytes = part.getBytes(StandardCharsets.US_ASCII);
            query.write(bytes.length);
            query.write(bytes, 0, bytes.length);
        }
        query.write(0);
        byte[] typeAndClass = {0, 1, 0, 1}; // type A, class IN
        query.write(typeAndClass, 0, typeAndClass.length);
        return query.toByteArray();
    }
}
