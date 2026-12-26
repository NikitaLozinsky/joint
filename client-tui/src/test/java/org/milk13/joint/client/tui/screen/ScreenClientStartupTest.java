package org.milk13.joint.client.tui.screen;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.googlecode.lanterna.terminal.virtual.DefaultVirtualTerminal;
import java.io.IOException;
import java.net.URI;
import java.nio.file.Path;
import java.time.Duration;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.milk13.joint.client.jvm.ClientStore;
import org.milk13.joint.client.jvm.ControlledDiscovery;
import org.milk13.joint.client.texts.Messages;

class ScreenClientStartupTest {
    @Test
    void failedTerminalStartupRestoresStderrAndClosesTransport(@TempDir Path config) throws Exception {
        var terminal = new DefaultVirtualTerminal() {
            @Override public void enterPrivateMode() {
                throw new IllegalStateException("Terminal unavailable");
            }
        };
        var client = new ScreenClient(terminal, new ClientStore(config), Messages.forChoice("en"), true,
                (timeout, scan, thorough, progress) -> ControlledDiscovery.report());
        var original = System.err;
        try {
            assertThatThrownBy(() -> client.run(null)).isInstanceOf(IllegalStateException.class)
                    .hasMessage("Terminal unavailable");
            assertThat(System.err).isSameAs(original);
            assertThatThrownBy(() -> client.transport().request("GET", URI.create("http://127.0.0.1/"),
                    Map.of(), null, Duration.ofSeconds(1))).isInstanceOf(IOException.class).hasMessage("Transport is closed");
        } finally {
            System.setErr(original);
        }
    }
}
