package org.milk13.joint.protocol.api;

import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Body of every REST error response (HTTP status 4xx or 5xx).
 *
 * @param code    one of the constants in {@link org.milk13.joint.protocol.ErrorCodes}
 * @param message human-readable description
 */
public record ApiError(
        @JsonProperty("code") String code,
        @JsonProperty("message") String message) {
}
