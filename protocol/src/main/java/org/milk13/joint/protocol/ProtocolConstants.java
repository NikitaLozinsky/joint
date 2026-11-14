package org.milk13.joint.protocol;

/**
 * Values that the server and every client must agree on.
 * See {@code docs/protocol.md} for the full protocol description.
 */
public final class ProtocolConstants {

    /** Version of the message format; also advertised in the mDNS TXT record. */
    public static final int PROTOCOL_VERSION = 1;

    /** DNS-SD service type the server advertises via mDNS. */
    public static final String MDNS_SERVICE_TYPE = "_joint._tcp.local.";

    /** mDNS TXT record keys. */
    public static final String TXT_PROTOCOL_VERSION = "version";
    public static final String TXT_WEBSOCKET_PATH = "ws";

    /** Port used when a manually entered address has no port. */
    public static final int DEFAULT_PORT = 8080;

    public static final String WEBSOCKET_PATH = "/ws";
    public static final String REGISTER_PATH = "/api/auth/register";
    public static final String LOGIN_PATH = "/api/auth/login";

    /** The single chat room that exists in this version. */
    public static final String DEFAULT_ROOM = "general";

    /** Maximum length of a chat message text, in Java characters. */
    public static final int MAX_MESSAGE_LENGTH = 2000;

    private ProtocolConstants() {
    }
}
