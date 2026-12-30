package org.milk13.joint.protocol.api;

import com.fasterxml.jackson.annotation.JsonProperty;

/** Username for adding a member or transferring group ownership. */
public record AddMemberRequest(@JsonProperty("username") String username) {
}
