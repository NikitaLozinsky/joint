package org.milk13.joint.client.core;

import java.net.URI;
import java.net.URISyntaxException;
import org.milk13.joint.protocol.ProtocolConstants;

/**
 * Where a Joint server can be reached: found via mDNS discovery or entered by the user.
 *
 * @param name display name (the server name for discovered servers, the host for manual entries)
 * @param host host name or IP address (IPv6 without brackets)
 * @param port HTTP/WebSocket port
 */
public record ServerAddress(String name, String host, int port) {

    public ServerAddress {
        if (host == null || host.trim().isEmpty()) {
            throw new IllegalArgumentException("Host must not be empty");
        }
        if (port < 1 || port > 65535) {
            throw new IllegalArgumentException("Port must be between 1 and 65535, got " + port);
        }
        if (name == null || name.trim().isEmpty()) {
            name = host;
        }
    }

    /**
     * Parses an address typed by the user: {@code host}, {@code host:port} or {@code [ipv6]:port}.
     * Without a port, {@link ProtocolConstants#DEFAULT_PORT} is used.
     *
     * @throws IllegalArgumentException if the text is not a valid address
     */
    public static ServerAddress parse(String text) {
        String input = text == null ? "" : text.trim();
        // "host:" has a colon but no port number; java.net.URI would silently treat it as "no port".
        if (input.isEmpty() || input.endsWith(":") || input.contains("/") || input.contains("@") || input.contains(" ")) {
            throw invalid(text);
        }
        URI uri;
        try {
            // Let java.net.URI do the parsing of host and port, including IPv6 in brackets.
            uri = new URI("http://" + input);
        } catch (URISyntaxException e) {
            throw invalid(text);
        }
        String host = uri.getHost();
        if (host == null || uri.getRawQuery() != null || uri.getRawFragment() != null) {
            throw invalid(text);
        }
        if (host.startsWith("[") && host.endsWith("]")) {
            host = host.substring(1, host.length() - 1);
        }
        int port = uri.getPort() == -1 ? ProtocolConstants.DEFAULT_PORT : uri.getPort();
        return new ServerAddress(host, host, port);
    }

    /** For example {@code http://192.168.1.10:8080/api/auth/login}. */
    public URI httpUri(String path) {
        return URI.create("http://" + authority() + path);
    }

    /** For example {@code ws://192.168.1.10:8080/ws}. */
    public URI webSocketUri() {
        return URI.create("ws://" + authority() + ProtocolConstants.WEBSOCKET_PATH);
    }

    /** {@code host:port}, with brackets around IPv6 addresses. */
    public String authority() {
        return (host.contains(":") ? "[" + host + "]" : host) + ":" + port;
    }

    @Override
    public String toString() {
        return name.equals(host) ? authority() : name + " (" + authority() + ")";
    }

    private static IllegalArgumentException invalid(String text) {
        return new IllegalArgumentException("Expected host or host:port, got '" + text + "'");
    }
}
