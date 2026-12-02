package org.milk13.joint.client.core;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.net.URI;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class ServerAddressTest {

    @Test
    void usesDefaultPortWhenNoneIsGiven() {
        ServerAddress address = ServerAddress.parse("192.168.1.10");

        assertThat(address.host()).isEqualTo("192.168.1.10");
        assertThat(address.port()).isEqualTo(27346);
    }

    @Test
    void parsesHostAndPort() {
        ServerAddress address = ServerAddress.parse("  joint-server.local:9000 ");

        assertThat(address.host()).isEqualTo("joint-server.local");
        assertThat(address.port()).isEqualTo(9000);
        assertThat(address.name()).isEqualTo("joint-server.local");
    }

    @Test
    void parsesIpv6InBrackets() {
        ServerAddress address = ServerAddress.parse("[fe80::1]:9000");

        assertThat(address.host()).isEqualTo("fe80::1");
        assertThat(address.webSocketUri()).isEqualTo(URI.create("ws://[fe80::1]:9000/ws"));
    }

    @Test
    void buildsUris() {
        ServerAddress address = new ServerAddress("Joint Server", "10.0.0.5", 27346);

        assertThat(address.httpUri("/api/auth/login")).isEqualTo(URI.create("http://10.0.0.5:27346/api/auth/login"));
        assertThat(address.webSocketUri()).isEqualTo(URI.create("ws://10.0.0.5:27346/ws"));
        assertThat(address).hasToString("Joint Server (10.0.0.5:27346)");
    }

    @Test
    void schemeIsHttpUnlessHttpsIsGiven() {
        assertThat(new ServerAddress("Lab", "10.0.0.5", 27346).scheme()).isEqualTo("http");
        assertThat(ServerAddress.parse("10.0.0.5:9000")).isEqualTo(new ServerAddress("10.0.0.5", "10.0.0.5", 9000));
        assertThat(ServerAddress.parse("http://10.0.0.5:9000/")).isEqualTo(new ServerAddress("10.0.0.5", "10.0.0.5", 9000));
        assertThat(ServerAddress.parse("HTTP://10.0.0.5:9000")).isEqualTo(new ServerAddress("10.0.0.5", "10.0.0.5", 9000));

        ServerAddress secure = ServerAddress.parse(" https://joint.lan:8443 ");
        assertThat(secure.scheme()).isEqualTo("https");
        assertThat(secure.host()).isEqualTo("joint.lan");
        assertThat(secure.httpUri("/api/server")).isEqualTo(URI.create("https://joint.lan:8443/api/server"));
        assertThat(secure.webSocketUri()).isEqualTo(URI.create("wss://joint.lan:8443/ws"));
        assertThat(secure).hasToString("https://joint.lan:8443");
        assertThat(ServerAddress.parse("https://[fe80::1]").webSocketUri()).isEqualTo(URI.create("wss://[fe80::1]:27346/ws"));

        assertThat(secure.sameServer(secure.withName("Other name"))).isTrue();
        assertThat(secure.sameServer(new ServerAddress("joint.lan", "JOINT.lan", 8443))).as("http is another server").isFalse();
        assertThatThrownBy(() -> new ServerAddress("x", "host", 1, "ftp")).isInstanceOf(IllegalArgumentException.class);
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "   ", "ftp://host", "https://", "http://host/path", "host//", "/", "https://user@host", "host/path", "user@host", "host:abc", "host:0", "host:70000",
            "two words", "host?x=1", "host:", "[::1]:", "host:#"})
    void rejectsInvalidInput(String input) {
        assertThatThrownBy(() -> ServerAddress.parse(input)).isInstanceOf(IllegalArgumentException.class);
    }
}
