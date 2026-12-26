package org.milk13.joint.client.core;

import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.NetworkInterface;
import java.net.SocketException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Finds IPv4 addresses and subnet metadata for local discovery.
 * (The server has the same helper; it does not depend on client-core.)
 */
final class LanAddresses {

    /** An IPv4 address of a usable interface. */
    record LanAddress(String interfaceName, InetAddress address, int prefix, InetAddress broadcast, boolean multicast) {
        @Override
        public String toString() {
            return interfaceName + " " + address.getHostAddress();
        }
    }

    /** The result of looking at all interfaces: usable addresses, and why the others were skipped. */
    record Scan(List<LanAddress> usable, List<String> skipped) {
    }

    private LanAddresses() {
    }

    /**
     * Interfaces that are up (UDP discovery also works without multicast). Loopback and point-to-point interfaces
     * (typically VPN tunnels) are skipped. Only IPv4 is used to keep things simple.
     */
    static Scan scan() throws SocketException {
        List<LanAddress> usable = new ArrayList<>();
        List<String> skipped = new ArrayList<>();
        for (NetworkInterface networkInterface : Collections.list(NetworkInterface.getNetworkInterfaces())) {
            String name = networkInterface.getName();
            if (!networkInterface.isUp()) {
                skipped.add(name + ": down");
            } else if (networkInterface.isLoopback()) {
                skipped.add(name + ": loopback");
            } else if (networkInterface.isPointToPoint()) {
                skipped.add(name + ": point-to-point (VPN?)");
            } else {
                int before = usable.size();
                for (var address : networkInterface.getInterfaceAddresses()) {
                    if (address.getAddress() instanceof Inet4Address) {
                        usable.add(new LanAddress(name, address.getAddress(), address.getNetworkPrefixLength(),
                                address.getBroadcast(), networkInterface.supportsMulticast()));
                    }
                }
                if (usable.size() == before) {
                    skipped.add(name + ": no IPv4 address");
                }
            }
        }
        return new Scan(usable, skipped);
    }

    static List<InetAddress> find() throws SocketException {
        List<InetAddress> addresses = new ArrayList<>();
        for (LanAddress lanAddress : scan().usable()) {
            if (lanAddress.multicast()) addresses.add(lanAddress.address());
        }
        return addresses;
    }
}
