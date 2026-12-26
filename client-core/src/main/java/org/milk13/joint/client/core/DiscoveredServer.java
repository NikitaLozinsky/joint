package org.milk13.joint.client.core;

import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Set;
import org.milk13.joint.protocol.BeaconCodec;

/** Untrusted discovery hints, never evidence of a server's identity. */
public record DiscoveredServer(ServerAddress address, String serverId, String name, boolean tls,
                               String shortFingerprint, String registration, Set<String> foundBy) {
    public DiscoveredServer {
        name = BeaconCodec.cleanName(name);
        address = new ServerAddress(name, address.host(), address.port(), address.scheme());
        serverId = BeaconCodec.id(serverId) ? serverId : null;
        foundBy = Collections.unmodifiableSet(new LinkedHashSet<>(foundBy));
    }

    boolean sameServer(DiscoveredServer other) {
        return serverId != null && other.serverId != null ? serverId.equals(other.serverId)
                : address.host().equalsIgnoreCase(other.address.host()) && address.port() == other.address.port();
    }

    DiscoveredServer merge(DiscoveredServer other) {
        Set<String> methods = new LinkedHashSet<>(foundBy);
        methods.addAll(other.foundBy);
        DiscoveredServer preferred = other.serverId != null ? other : this;
        return new DiscoveredServer(preferred.address, preferred.serverId, preferred.name, preferred.tls,
                preferred.shortFingerprint, preferred.registration, methods);
    }

    @Override public String toString() { return address + " [" + String.join(", ", foundBy) + "]"; }
}
