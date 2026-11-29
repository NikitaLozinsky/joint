package org.milk13.joint.protocol.api;

import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Response of {@code GET /api/server}, which needs no token. Lets a client check that an address
 * belongs to a Joint server it can talk to, before the user types a password.
 *
 * @param name            the server name chosen by its administrator
 * @param protocolVersion see {@link org.milk13.joint.protocol.ProtocolConstants#PROTOCOL_VERSION}
 * @param version         version of the server program, or {@code null} if unknown
 */
public record ServerInfo(
        @JsonProperty("name") String name,
        @JsonProperty("protocolVersion") int protocolVersion,
        @JsonProperty("version") String version) {
}
