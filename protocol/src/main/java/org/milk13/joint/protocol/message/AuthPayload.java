package org.milk13.joint.protocol.message;

import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Client to server, first message on every WebSocket connection: authenticates the connection
 * with the session token obtained from the REST login or register endpoint.
 */
public record AuthPayload(@JsonProperty("token") String token) implements Payload {

    /** Never print the token itself, for example in logs. */
    @Override
    public String toString() {
        return "AuthPayload[token=***]";
    }
}
