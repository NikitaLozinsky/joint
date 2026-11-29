package org.milk13.joint.client.core;

import java.net.URI;
import java.net.URISyntaxException;
import java.util.Locale;
import org.milk13.joint.protocol.ProtocolConstants;

/**
 * Where a Joint server can be reached: found via mDNS discovery or entered by the user.
 *
 * @param name   display name (the server name for discovered servers, the host for manual entries)
 * @param host   host name or IP address (IPv6 without brackets)
 * @param port   HTTP/WebSocket port
 * @param scheme {@code "http"} or {@code "https"}; WebSocket connections use {@code ws} or {@code wss} to match
 */
public record ServerAddress(String name, String host, int port, String scheme) {

    public static final String HTTP = "http";
    public static final String HTTPS = "https";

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
        scheme = scheme == null ? HTTP : scheme.toLowerCase(Locale.ROOT);
        if (!scheme.equals(HTTP) && !scheme.equals(HTTPS)) {
            throw new IllegalArgumentException("Scheme must be http or https, got '" + scheme + "'");
        }
    }

    /** An address without TLS ({@code http}), as all addresses were before the scheme was added. */
    public ServerAddress(String name, String host, int port) {
        this(name, host, port, HTTP);
    }

    /**
     * Parses an address typed by the user: {@code host}, {@code host:port} or {@code [ipv6]:port},
     * optionally with {@code http://} or {@code https://} in front and one {@code /} at the end. Without a port,
     * {@link ProtocolConstants#DEFAULT_PORT} is used; without a scheme, {@code http}.
     *
     * @throws IllegalArgumentException if the text is not a valid address
     */
    public static ServerAddress parse(String text) {
        String input = text == null ? "" : text.trim();
        String scheme = HTTP;
        String lower = input.toLowerCase(Locale.ROOT);
        if (lower.startsWith(HTTPS + "://")) {
            scheme = HTTPS;
            input = input.substring(HTTPS.length() + 3);
        } else if (lower.startsWith(HTTP + "://")) {
            input = input.substring(HTTP.length() + 3);
        }
        if (input.endsWith("/") && input.indexOf('/') == input.length() - 1) {
            input = input.substring(0, input.length() - 1); // "http://host:8080/", as copied from a browser
        }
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
        return new ServerAddress(host, host, port, scheme);
    }

    /** The same address under another display name. */
    public ServerAddress withName(String newName) {
        return new ServerAddress(newName, host, port, scheme);
    }

    /** Whether TLS is used ({@code https}). */
    public boolean secure() {
        return scheme.equals(HTTPS);
    }

    /** Whether both name the same server: the same scheme, host (ignoring case) and port; the name does not count. */
    public boolean sameServer(ServerAddress other) {
        return other != null && scheme.equals(other.scheme) && host.equalsIgnoreCase(other.host) && port == other.port;
    }

    /** For example {@code http://192.168.1.10:8080/api/auth/login}. */
    public URI httpUri(String path) {
        return URI.create(scheme + "://" + authority() + path);
    }

    /** For example {@code ws://192.168.1.10:8080/ws} ({@code wss://} with https). */
    public URI webSocketUri() {
        return URI.create((secure() ? "wss" : "ws") + "://" + authority() + ProtocolConstants.WEBSOCKET_PATH);
    }

    /** {@code host:port}, with brackets around IPv6 addresses. */
    public String authority() {
        return (host.contains(":") ? "[" + host + "]" : host) + ":" + port;
    }

    /** {@code host:port}, or {@code https://host:port} with TLS: what the user would type. */
    public String typed() {
        return secure() ? HTTPS + "://" + authority() : authority();
    }

    @Override
    public String toString() {
        return name.equals(host) ? typed() : name + " (" + typed() + ")";
    }

    private static IllegalArgumentException invalid(String text) {
        return new IllegalArgumentException("Expected host or host:port, got '" + text + "'");
    }
}
