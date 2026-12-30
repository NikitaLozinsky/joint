package org.milk13.joint.protocol;

/**
 * Machine-readable error codes used in {@code error} messages and in REST error responses.
 * Clients branch on the code (and translate it for the user); the accompanying English text
 * message is meant for logs and as a fallback.
 */
public final class ErrorCodes {

    /** The request is malformed or fails validation (bad JSON, unknown type, empty text, ...). */
    public static final String BAD_REQUEST = "bad_request";

    /** Missing, invalid, expired or revoked token, or wrong username/password. */
    public static final String UNAUTHORIZED = "unauthorized";

    /**
     * The user is known but may not do this: not a member of the chat, not the group's owner,
     * or the user's role does not allow it (see {@link Roles}).
     */
    public static final String FORBIDDEN = "forbidden";

    /** The chat or user does not exist. */
    public static final String NOT_FOUND = "not_found";

    /** Registration with a username that already exists. */
    public static final String USERNAME_TAKEN = "username_taken";
    /** Registration is closed or requires an active invitation code (C5, C9.2). */
    public static final String REGISTRATION_CLOSED = "registration_closed";
    public static final String RATE_LIMITED = "rate_limited";
    public static final String TOO_LARGE = "too_large";

    /** Unexpected failure on the server. */
    public static final String INTERNAL_ERROR = "internal_error";

    public static final String CONFLICT = "conflict";
    public static final String LIMIT_REACHED = "limit_reached";

    private ErrorCodes() {
    }
}
