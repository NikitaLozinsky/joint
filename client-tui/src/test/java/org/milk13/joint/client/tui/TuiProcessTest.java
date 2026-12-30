package org.milk13.joint.client.tui;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.milk13.joint.client.jvm.ClientStore;
import org.milk13.joint.client.jvm.ServerProcess;
import org.milk13.joint.protocol.BuildInfo;

/**
 * The server and terminal clients as separate processes (like on several computers, but on
 * localhost). Runs on Linux and Windows; the same kind of scenario across simulated machines
 * with mDNS is scripts/lan-sim.sh (Linux only).
 */
@Tag("integration")
class TuiProcessTest {

    @TempDir
    Path dataDir;

    /** Each client has its own configuration directory, like each user on their own computer. */
    @TempDir
    Path aliceConfig;

    @TempDir
    Path bobConfig;

    @TempDir
    Path carolConfig;

    @Test
    void stoppedServerReleasesItsDatabaseFiles() throws Exception {
        ServerProcess server = ServerProcess.start(ServerProcess.freePort(), dataDir);
        server.stop();
        Path database = dataDir.resolve("joint.db");
        Path moved = dataDir.resolve("stopped.db");
        Files.move(database, moved);
        Files.delete(moved);
    }

    @Test
    void twoClientsChatAndReconnectAfterServerRestart() throws Exception {
        int port = ServerProcess.freePort();
        String address = "localhost:" + port;
        ServerProcess server = ServerProcess.start(port, dataDir);
        TuiProcess alice = TuiProcess.startEnglish(aliceConfig, address);
        TuiProcess bob = TuiProcess.startEnglish(bobConfig, address);
        try {
            alice.type("yes", "r", "alice", "password-1");
            alice.waitFor("[connected]");
            alice.waitFor("--- #general");
            bob.type("yes", "r", "bob", "password-1");
            bob.waitFor("[connected]");
            bob.waitFor("--- #general");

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

            // The server is back: both clients reconnect on their own, history is not shown twice.
            // (A client that has failed a few times waits up to 30 s before its next attempt.)
            server = ServerProcess.start(port, dataDir);
            alice.waitForCount("[connected]", 3, Duration.ofSeconds(75));
            bob.waitForCount("[connected]", 2, Duration.ofSeconds(75));
            alice.type("After the restart");
            bob.waitFor("alice: After the restart");
            assertThat(alice.count("alice: Hello from alice")).as("history not repeated").isEqualTo(1);
            assertThat(bob.count("bob: Hi alice, bob here")).as("history not repeated").isEqualTo(1);
            assertThat(alice.count("[disconnected]")).as("one notice per outage, the retries are quiet").isEqualTo(1);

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

    @Test
    void directChatsGroupsAndTheSavedSession() throws Exception {
        int port = ServerProcess.freePort();
        String address = "localhost:" + port;
        ServerProcess server = ServerProcess.start(port, dataDir);
        TuiProcess alice = TuiProcess.startEnglish(aliceConfig, address);
        TuiProcess bob = TuiProcess.startEnglish(bobConfig, address);
        TuiProcess carol = TuiProcess.startEnglish(carolConfig, address);
        TuiProcess aliceAgain = null;
        try {
            // Alice registers first and with that owns the server; bob and carol are members.
            alice.type("yes", "r", "alice", "password-1");
            alice.waitFor("--- #general");
            bob.type("yes", "r", "bob", "password-1");
            carol.type("yes", "r", "carol", "password-1");
            for (TuiProcess client : new TuiProcess[] {bob, carol}) {
                client.waitFor("--- #general");
            }

            // A direct chat: bob is told about it and about its first message; carol is not.
            alice.type("/users");
            alice.waitFor("bob, carol");
            alice.type("/dm bob");
            alice.waitFor("--- @bob");
            bob.waitFor("New chat: @alice");
            alice.type("just between us");
            bob.waitFor("(@alice) alice: just between us");
            bob.type("/chats");
            bob.waitFor("@alice  [1 unread message]");
            bob.type("/open @alice");
            bob.waitFor("--- @alice");
            bob.waitFor("] alice: just between us");
            bob.type("got it");
            alice.waitFor("bob: got it");

            // A group with a title of two words; carol is added later by its owner.
            alice.type("/group \"Team A\" bob");
            alice.waitFor("--- Team A  2 members: alice, bob");
            bob.waitFor("New chat: Team A");
            alice.type("hello team");
            bob.waitFor("(Team A) alice: hello team");
            bob.type("/open Team A", "/add carol");
            bob.waitFor("You do not have permission");
            alice.type("/add carol");
            alice.waitFor("carol was added to Team A. Members: alice, bob, carol");
            carol.waitFor("New chat: Team A");
            alice.type("welcome carol");
            carol.waitFor("(Team A) alice: welcome carol");

            // What was said in the direct chat and the group never reached carol's general chat.
            carol.type("/open 1", "/chats");
            carol.waitFor("Your chats");
            assertThat(carol.output()).doesNotContain("just between us").doesNotContain("got it");

            alice.type("/rename Project A", "/owner bob");
            alice.waitFor("Group renamed to Project A.");
            alice.waitFor("Group owner: bob");
            bob.type("/remove carol");
            bob.waitFor("carol is no longer in Project A.");
            alice.type("/leave");
            alice.waitFor("alice is no longer in Project A.");

            // Unknown input is explained, not sent.
            alice.type("/nonsense", "/open 99", "/dm nobody-here");
            alice.waitFor("Unknown command /nonsense");
            alice.waitFor("No chat \"99\"");
            alice.waitFor("Not found");

            // Leaving keeps the session: the next start continues without a password ...
            alice.type("/quit");
            assertThat(alice.waitForExit(Duration.ofSeconds(15))).isZero();
            assertThat(Files.readString(aliceConfig.resolve("accounts.json"))).contains("\"username\":\"alice\"")
                    .doesNotContain("password-1");
            // A second account on this computer (bob's, as if he had logged in here later).
            ClientStore.Profile bobsAccount = new ClientStore(bobConfig).lastAccount().orElseThrow();
            new ClientStore(aliceConfig).saveAccount(bobsAccount.address(), "bob", bobsAccount.token(),
                    bobsAccount.account().expiresAt());
            aliceAgain = TuiProcess.startEnglish(aliceConfig);
            aliceAgain.waitFor("Continuing as bob on");
            aliceAgain.waitFor("2 saved accounts: /accounts lists them");
            aliceAgain.waitFor("[connected] You are bob");
            aliceAgain.type("/accounts");
            aliceAgain.waitFor("  2) Joint Server · alice");
            assertThat(aliceAgain.output()).contains("  1) Joint Server · bob  " + address + "  (current)");
            aliceAgain.type("/switch 3");
            aliceAgain.waitFor("No saved account \"3\"");
            aliceAgain.type("/switch 2");
            aliceAgain.waitFor("Switching to alice");
            aliceAgain.waitFor("[connected] You are alice");
            aliceAgain.type("/chats");
            aliceAgain.waitFor("Your chats");
            aliceAgain.type("/open Project A");
            aliceAgain.waitFor("No chat \"Project A\"");
            assertThat(aliceAgain.output()).doesNotContain("(l)og in or (r)egister?");

            // ... and logging out ends it, here and on the server; bob's account stays.
            aliceAgain.type("/logout");
            aliceAgain.waitFor("Logged out");
            aliceAgain.waitFor("(l)og in or (r)egister?");
            assertThat(new ClientStore(aliceConfig).accounts()).extracting(ClientStore.Profile::username).containsExactly("bob");
            aliceAgain.type("l", "alice", "wrong-password");
            aliceAgain.waitFor("Wrong user name or password");
        } finally {
            alice.kill();
            bob.kill();
            carol.kill();
            if (aliceAgain != null) {
                aliceAgain.kill();
            }
            server.stop();
        }
    }

    @Test
    void rolesAreShownChangedAndRespected() throws Exception {
        int port = ServerProcess.freePort();
        String address = "localhost:" + port;
        ServerProcess server = ServerProcess.start(port, dataDir);
        TuiProcess alice = TuiProcess.startEnglish(aliceConfig, address);
        TuiProcess bob = TuiProcess.startEnglish(bobConfig, address);
        TuiProcess bobAgain = null;
        try {
            // The first user of a server is its owner, the next one a member.
            alice.type("yes", "r", "alice", "password-1");
            alice.waitFor("[connected] You are alice (owner) on");
            alice.waitFor("--- #general");
            bob.type("yes", "r", "bob", "password-1");
            bob.waitFor("[connected] You are bob (member) on");
            bob.waitFor("--- #general");
            alice.type("/users");
            alice.waitFor("/role USER admin|member|guest changes the role");
            bob.type("/users", "/whoami");
            bob.waitFor("alice (owner)");
            bob.waitForCount("You are bob (member) on", 2);
            assertThat(bob.output()).as("a member is not offered what only the staff may do")
                    .doesNotContain("/role USER admin|member|guest changes the role");

            // A member cannot change roles: the server refuses.
            bob.type("/role alice guest");
            bob.waitFor("You do not have permission");

            // The owner makes bob a guest; bob is told at once and can no longer write to #general.
            alice.type("/role bob guest");
            alice.waitFor("bob is now: guest.");
            bob.waitFor("[role] Your role on this server is now: guest.");
            bob.type("hello from a guest");
            bob.waitFor("Not sent: guests can read this chat");
            alice.type("the owner writes");
            bob.waitFor("] alice: the owner writes");
            bob.type("/users", "/dm alice", "/group Guests alice");
            bob.waitForCount("Guests cannot start chats", 4); // once with the new role, once per command

            // A guest takes part in a dialog that someone else has started.
            alice.type("/dm bob");
            alice.waitFor("--- @bob");
            bob.waitFor("New chat: @alice");
            bob.type("/dm alice");
            bob.waitFor("--- @alice");
            bob.type("thank you");
            alice.waitFor("bob: thank you");

            // Made an administrator (the role is named in the language of the client): bob may
            // write to #general again and change roles, but not the owner's.
            alice.type("/role bob administrator");
            alice.waitFor("bob is now: administrator.");
            bob.waitFor("[role] Your role on this server is now: administrator.");
            bob.type("/open #general", "now I may write");
            alice.waitFor("(#general) bob: now I may write");
            bob.type("/role alice member");
            bob.waitForCount("You do not have permission", 2);
            alice.type("/role bob boss", "/role bob");
            alice.waitFor("Unknown role \"boss\"");
            alice.waitFor("Usage: /role USER admin|member|guest");
            assertThat(alice.output()).doesNotContain("hello from a guest");

            // The role belongs to the account, not to the running program.
            bob.type("/quit");
            assertThat(bob.waitForExit(Duration.ofSeconds(15))).isZero();
            bobAgain = TuiProcess.startEnglish(bobConfig);
            bobAgain.waitFor("[connected] You are bob (administrator) on");
        } finally {
            alice.kill();
            bob.kill();
            if (bobAgain != null) {
                bobAgain.kill();
            }
            server.stop();
        }
    }

    @Test
    void languageCanBeChosenAndIsRemembered() throws Exception {
        int port = ServerProcess.freePort();
        ServerProcess server = ServerProcess.start(port, dataDir);
        TuiProcess first = TuiProcess.start(aliceConfig, "--lang", "ru", "localhost:" + port);
        TuiProcess second = null;
        try {
            first.waitFor("Тестовый режим без шифрования");
            first.type("да");
            first.waitFor("(l) войти или (r) зарегистрироваться?");
            first.type("r", "alice", "short");
            first.waitFor("Запрос отклонён");
            first.type("r", "alice", "password-1");
            first.waitFor("[подключено] Вы — alice (владелец) на");
            first.type("/lang en");
            first.waitFor("Language: English.");
            first.type("/lang ru");
            first.waitFor("Язык: русский.");
            first.type("/quit");
            assertThat(first.waitForExit(Duration.ofSeconds(15))).isZero();

            // The next start needs neither the option nor a password.
            second = TuiProcess.start(aliceConfig);
            second.waitFor("Продолжаем как alice");
            second.waitFor("[подключено] Вы — alice");
            second.type("/help");
            second.waitFor("Команды:");
            second.type("/chats");
            second.waitFor("Ваши чаты");
        } finally {
            first.kill();
            if (second != null) {
                second.kill();
            }
            server.stop();
        }
    }

    @Test
    void lineModeConfirmsHttpAndTlsBlocksDowngradeAndRejectsUnconfirmedHttp(
            @TempDir Path httpData, @TempDir Path tlsDataA, @TempDir Path tlsDataB,
            @TempDir Path httpRejectConfig, @TempDir Path tlsConfig) throws Exception {
        int port = ServerProcess.freePort();
        String address = "localhost:" + port;
        ServerProcess httpServer = ServerProcess.start(port, httpData);
        ServerProcess tlsA = null;
        ServerProcess tlsB = null;
        TuiProcess rejectHttp = null;
        TuiProcess firstTls = null;
        TuiProcess changedReject = null;
        TuiProcess changedAccept = null;
        TuiProcess downgrade = null;
        try {
            // 1. Declining HTTP test mode does NOT advance to login.
            rejectHttp = TuiProcess.startEnglish(httpRejectConfig, address);
            rejectHttp.waitFor("Unencrypted test mode");
            rejectHttp.type("no");
            rejectHttp.waitFor("Connection cancelled; saved trust settings were not changed.");
            rejectHttp.waitFor("m) enter the address manually");
            assertThat(rejectHttp.output()).doesNotContain("(l)og in or (r)egister?");
            rejectHttp.kill();
            rejectHttp = null;
            httpServer.stop();
            httpServer = null;

            // 2. First TLS connection shows short fingerprint, requires yes, /whoami prints fingerprint.
            tlsA = ServerProcess.startTls(port, tlsDataA);
            firstTls = TuiProcess.startEnglish(tlsConfig, address);
            firstTls.waitFor("Verify server certificate");
            firstTls.waitFor("Presented fingerprint:");
            firstTls.type("yes", "r", "alice", "password-1");
            firstTls.waitFor("[connected] You are alice (owner) on");
            firstTls.type("/whoami");
            ClientStore store = new ClientStore(tlsConfig);
            String pinA = org.milk13.joint.client.jvm.ServerTrustCheck.savedFingerprint(store,
                    new org.milk13.joint.client.core.ServerAddress(
                            "Joint Server", "localhost", port, org.milk13.joint.client.core.ServerAddress.HTTPS));
            assertThat(pinA).isNotNull();
            String shortA = org.milk13.joint.protocol.Fingerprints.display(pinA);
            firstTls.waitFor("Server certificate: " + shortA);
            firstTls.type("/quit");
            assertThat(firstTls.waitForExit(Duration.ofSeconds(15))).isZero();
            firstTls = null;

            // Remove only the account token so line mode re-checks the server against pinA.
            ClientStore.Profile aliceProfile = store.lastAccount().orElseThrow();
            store.forgetToken(aliceProfile);

            // 3. Certificate change rejects plain "yes" (keeping pinA) and accepts explicit "trust".
            tlsA.stop();
            tlsA = null;
            tlsB = ServerProcess.startTls(port, tlsDataB);

            changedReject = TuiProcess.startEnglish(tlsConfig, address);
            changedReject.waitFor("Server certificate changed");
            changedReject.waitFor("Previously trusted: " + shortA);
            changedReject.type("yes");
            changedReject.waitFor("Connection cancelled; saved trust settings were not changed.");
            assertThat(org.milk13.joint.client.jvm.ServerTrustCheck.savedFingerprint(store, aliceProfile.address())).isEqualTo(pinA);
            changedReject.kill();
            changedReject = null;

            changedAccept = TuiProcess.startEnglish(tlsConfig, address);
            changedAccept.waitFor("Server certificate changed");
            changedAccept.type("trust");
            changedAccept.waitFor("(l)og in or (r)egister?");
            String pinB = org.milk13.joint.client.jvm.ServerTrustCheck.savedFingerprint(store, aliceProfile.address());
            assertThat(pinB).isNotNull().isNotEqualTo(pinA);
            changedAccept.kill();
            changedAccept = null;

            // 4. Plain HTTP on previously TLS-pinned host:port is blocked with no prompt.
            tlsB.stop();
            tlsB = null;
            httpServer = ServerProcess.start(port, httpData);
            downgrade = TuiProcess.startEnglish(tlsConfig, address);
            downgrade.waitFor("Encryption removed — blocked");
            downgrade.waitFor("m) enter the address manually");
            assertThat(downgrade.output()).doesNotContain("(l)og in or (r)egister?");
            assertThat(org.milk13.joint.client.jvm.ServerTrustCheck.savedFingerprint(store, aliceProfile.address())).isEqualTo(pinB);
        } finally {
            for (TuiProcess proc : new TuiProcess[] {rejectHttp, firstTls, changedReject, changedAccept, downgrade}) {
                if (proc != null) proc.kill();
            }
            if (httpServer != null) httpServer.stop();
            if (tlsB != null) tlsB.stop();
            if (tlsA != null) tlsA.stop();
        }
    }

    @Test
    void explainsWrongArgumentsAndUnreachableServers() throws Exception {
        TuiProcess wrongOption = TuiProcess.startEnglish(aliceConfig, "--no-such-option");
        TuiProcess help = TuiProcess.startEnglish(aliceConfig, "--help");
        TuiProcess version = TuiProcess.startEnglish(aliceConfig, "--version");
        TuiProcess nobodyThere = TuiProcess.startEnglish(aliceConfig, "localhost:" + ServerProcess.freePort());
        try {
            wrongOption.waitFor("Usage: joint-tui");
            assertThat(wrongOption.waitForExit(Duration.ofSeconds(15))).isEqualTo(2);
            help.waitFor("Usage: joint-tui");
            assertThat(help.waitForExit(Duration.ofSeconds(15))).isZero();
            version.waitFor(BuildInfo.current().toString());
            assertThat(version.waitForExit(Duration.ofSeconds(15))).isZero();
            // Nothing listens on that port: the reason is printed and the server list is offered.
            nobodyThere.waitFor("! Cannot reach localhost:");
            nobodyThere.waitFor("m) enter the address manually");
        } finally {
            wrongOption.kill();
            help.kill();
            version.kill();
            nobodyThere.kill();
        }
    }
}
