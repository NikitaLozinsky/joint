package org.milk13.joint.server.config;

import static org.assertj.core.api.Assertions.assertThat;
import java.net.ServerSocket;
import org.junit.jupiter.api.Test;

class DefaultPortTest {
    @Test void skipsOccupiedTcpPort() throws Exception {
        try (ServerSocket first = new ServerSocket(0)) {
            int selected = DefaultPort.available(first.getLocalPort(), null);
            assertThat(selected).isBetween(first.getLocalPort() + 1, first.getLocalPort() + 9);
        }
    }
}
