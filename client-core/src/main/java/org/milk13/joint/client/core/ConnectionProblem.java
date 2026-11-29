package org.milk13.joint.client.core;

/**
 * Why there is no connection to the server. User interfaces translate the constant; the English
 * detail text that comes with it ({@link Disconnect#detail()}) is for logs and diagnostics.
 */
public enum ConnectionProblem {

    /** The connection was closed in the normal way (WebSocket status 1000). */
    CLOSED,

    /** The server is shutting down (status 1001). */
    SERVER_STOPPED,

    /** The connection broke without a closing message (status 1006, network error). */
    CONNECTION_LOST,

    /** The server did not answer the heartbeat: dead connection, for example a pulled cable. */
    NO_ANSWER,

    /** The server closed the connection because the session is no longer valid (status 1008). */
    REJECTED,

    /** The server reported an error, or this client was reading too slowly (status 1011). */
    SERVER_ERROR,

    /** The server could not be reached at all: wrong address, server not running, no route. */
    UNREACHABLE
}
