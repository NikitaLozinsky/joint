package org.milk13.joint.protocol.api;

import com.fasterxml.jackson.annotation.JsonProperty;

public record UpdateColumnRequest(
        @JsonProperty("title") String title,
        @JsonProperty("done") Boolean done) {
}
