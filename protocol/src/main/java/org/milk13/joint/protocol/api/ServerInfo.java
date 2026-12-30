package org.milk13.joint.protocol.api;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Response of {@code GET /api/server}, which needs no token. Lets a client check that an address
 * belongs to a Joint server it can talk to, before the user types a password.
 *
 * @param name            the server name chosen by its administrator
 * @param protocolVersion see {@link org.milk13.joint.protocol.ProtocolConstants#PROTOCOL_VERSION}
 * @param version         version of the server program, or {@code null} if unknown
 * @param features        capability names advertised by the server, empty if absent
 * @param serverId        persistent UUID of this server, null for older servers
 */
public record ServerInfo(
        @JsonProperty("name") String name,
        @JsonProperty("protocolVersion") int protocolVersion,
        @JsonProperty("version") String version,
        @JsonProperty("features") List<String> features,
        @JsonProperty("serverId") String serverId,
        @JsonProperty("registration") String registration) {

    public ServerInfo {
        features = features == null ? Collections.emptyList() : Collections.unmodifiableList(new ArrayList<>(features));
    }

    public ServerInfo(String name, int protocolVersion, String version, List<String> features, String serverId) {
        this(name, protocolVersion, version, features, serverId, null);
    }

    public ServerInfo(String name, int protocolVersion, String version, List<String> features) {
        this(name, protocolVersion, version, features, null, null);
    }

    public ServerInfo(String name, int protocolVersion, String version) {
        this(name, protocolVersion, version, null, null, null);
    }
}
