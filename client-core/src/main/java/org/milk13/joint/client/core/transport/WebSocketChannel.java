package org.milk13.joint.client.core.transport;

import java.io.IOException;

/** An open WebSocket connection that exchanges complete text messages. */
public interface WebSocketChannel {

    /** Events of a connection. Implementations call these methods one at a time. */
    interface Listener {

        /** A complete text message (a message split into several frames arrives assembled). */
        void onText(String message);

        /** The connection was closed with a WebSocket close status (for example 1000 = normal). */
        void onClosed(int statusCode, String reason);

        /** The connection broke (network error, protocol error). */
        void onFailure(Throwable error);
    }

    /** Sends one text message; may be called from any thread, sends are never interleaved. */
    void send(String text) throws IOException, InterruptedException;

    /** Starts a normal close (status 1000). */
    void close();

    /** Drops the connection at once, without the closing handshake. */
    void abort();

    boolean isOpen();
}
