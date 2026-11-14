package org.milk13.joint.protocol.api;

/**
 * Body of every REST error response (HTTP status 4xx or 5xx).
 *
 * @param code    one of the constants in {@link org.milk13.joint.protocol.ErrorCodes}
 * @param message human-readable description
 */
public record ApiError(String code, String message) {
}
