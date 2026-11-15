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
        assertThat(address.port()).isEqualTo(8080);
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
        ServerAddress address = new ServerAddress("Joint Server", "10.0.0.5", 8080);

        assertThat(address.httpUri("/api/auth/login")).isEqualTo(URI.create("http://10.0.0.5:8080/api/auth/login"));
        assertThat(address.webSocketUri()).isEqualTo(URI.create("ws://10.0.0.5:8080/ws"));
        assertThat(address).hasToString("Joint Server (10.0.0.5:8080)");
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "   ", "http://host", "host/path", "user@host", "host:abc", "host:0", "host:70000",
            "two words", "host?x=1", "host:", "[::1]:", "host:#"})
    void rejectsInvalidInput(String input) {
        assertThatThrownBy(() -> ServerAddress.parse(input)).isInstanceOf(IllegalArgumentException.class);
    }
}
