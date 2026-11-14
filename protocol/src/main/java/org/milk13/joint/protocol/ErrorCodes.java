package org.milk13.joint.protocol;

/**
 * Machine-readable error codes used in {@code error} messages and in REST error responses.
 * Clients branch on the code; the accompanying text message is meant for humans.
 */
public final class ErrorCodes {

    /** The request is malformed or fails validation (bad JSON, unknown type, empty text, ...). */
    public static final String BAD_REQUEST = "bad_request";

    /** Missing, invalid or expired token, or wrong username/password. */
    public static final String UNAUTHORIZED = "unauthorized";

    /** Registration with a username that already exists. */
    public static final String USERNAME_TAKEN = "username_taken";

    /** A chat message addressed to a room that does not exist. */
    public static final String UNKNOWN_ROOM = "unknown_room";

    /** Unexpected failure on the server. */
    public static final String INTERNAL_ERROR = "internal_error";

    private ErrorCodes() {
    }
}
