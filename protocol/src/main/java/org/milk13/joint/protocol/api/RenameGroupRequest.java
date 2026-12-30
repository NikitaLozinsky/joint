package org.milk13.joint.protocol.api;

import com.fasterxml.jackson.annotation.JsonProperty;

public record RenameGroupRequest(@JsonProperty("title") String title) {
}
