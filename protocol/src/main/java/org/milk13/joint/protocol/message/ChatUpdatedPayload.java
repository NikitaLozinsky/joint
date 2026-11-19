package org.milk13.joint.protocol.message;

import com.fasterxml.jackson.annotation.JsonProperty;
import org.milk13.joint.protocol.api.ChatSummary;

/**
 * Server to client: a chat the user is a member of was created or changed (a direct chat was
 * opened with the user, the user was added to a group, a group got a new member). Carries the
 * chat as this user sees it; the client adds it to its chat list or replaces the entry.
 */
public record ChatUpdatedPayload(@JsonProperty("chat") ChatSummary chat) implements Payload {
}
