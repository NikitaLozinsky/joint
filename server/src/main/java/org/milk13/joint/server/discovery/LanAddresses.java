package org.milk13.joint.server.discovery;

import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.NetworkInterface;
import java.net.SocketException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Finds the IPv4 addresses of this machine's local network interfaces, where mDNS can work.
 * (client-core has the same helper; the server does not depend on client-core.)
 */
final class LanAddresses {

    private LanAddresses() {
    }

    /**
     * Addresses of interfaces that are up and support multicast. Loopback and point-to-point
     * interfaces (typically VPN tunnels) are skipped. Only IPv4 is used to keep things simple.
     */
    static List<InetAddress> find() throws SocketException {
        List<InetAddress> result = new ArrayList<>();
        for (NetworkInterface networkInterface : Collections.list(NetworkInterface.getNetworkInterfaces())) {
            if (!networkInterface.isUp() || networkInterface.isLoopback()
                    || networkInterface.isPointToPoint() || !networkInterface.supportsMulticast()) {
                continue;
            }
            for (InetAddress address : Collections.list(networkInterface.getInetAddresses())) {
                if (address instanceof Inet4Address) {
                    result.add(address);
                }
            }
        }
        return result;
    }
}
