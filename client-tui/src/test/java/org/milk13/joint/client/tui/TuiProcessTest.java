package org.milk13.joint.client.tui;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Path;
import java.time.Duration;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.milk13.joint.client.jvm.ServerProcess;

/**
 * The server and two terminal clients as three separate processes (like on three computers,
 * but on localhost): chat, server restart, /reconnect, /quit. Runs on Linux and Windows; the
 * same scenario across simulated machines with mDNS is scripts/lan-sim.sh (Linux only).
 */
@Tag("integration")
class TuiProcessTest {

    @TempDir
    Path dataDir;

    @Test
    void twoClientsChatAndReconnectAfterServerRestart() throws Exception {
        int port = ServerProcess.freePort();
        String address = "localhost:" + port;
        ServerProcess server = ServerProcess.start(port, dataDir);
        TuiProcess alice = TuiProcess.start(address);
        TuiProcess bob = TuiProcess.start(address);
        try {
            alice.type("r", "alice", "password-1");
            alice.waitFor("[connected]");
            bob.type("r", "bob", "password-1");
            bob.waitFor("[connected]");

            alice.type("Hello from alice");
            bob.waitFor("alice: Hello from alice");
            bob.type("Hi alice, bob here");
            alice.waitFor("bob: Hi alice, bob here");

            // Reconnecting while still online closes the old socket intentionally.
            alice.type("/reconnect");
            alice.waitForCount("[connected]", 2);
            bob.type("Still here");
            alice.waitFor("bob: Still here");
            assertThat(alice.output()).as("intentional reconnect should not look like a lost connection")
                    .doesNotContain("[disconnected]");

            // The server stops: both clients notice it and keep running.
            server.stop();
            alice.waitFor("[disconnected]");
            bob.waitFor("[disconnected]");
            bob.type("typed while offline");
            bob.waitFor("Not connected");

            // The server is back: /reconnect with the same session, history not shown twice.
            server = ServerProcess.start(port, dataDir);
            alice.type("/reconnect");
            alice.waitForCount("[connected]", 3);
            alice.type("After the restart");
            bob.type("/reconnect");
            bob.waitFor("alice: After the restart");
            assertThat(alice.count("alice: Hello from alice")).as("history not repeated").isEqualTo(1);
            assertThat(bob.count("bob: Hi alice, bob here")).as("history not repeated").isEqualTo(1);

            alice.type("/quit");
            bob.type("/quit");
            assertThat(alice.waitForExit(Duration.ofSeconds(15))).as("alice exit code").isZero();
            assertThat(bob.waitForExit(Duration.ofSeconds(15))).as("bob exit code").isZero();
        } finally {
            alice.kill();
            bob.kill();
            server.stop();
        }
    }
}
