package org.milk13.joint.protocol.message;

import com.fasterxml.jackson.annotation.JsonProperty;
import org.milk13.joint.protocol.api.UserSummary;

/**
 * Server to client: something about the user of this connection has changed, at present their
 * role. Carries the user as they are now; the client adjusts what it offers (a guest, for
 * example, cannot write to the general chat).
 */
public record UserUpdatedPayload(@JsonProperty("user") UserSummary user) implements Payload {
}
