package org.milk13.joint.client.jvm;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.UncheckedIOException;
import java.net.URI;
import java.nio.channels.FileChannel;
import java.nio.file.Files;
import java.nio.file.StandardOpenOption;
import java.nio.file.Path;
import java.nio.file.attribute.PosixFilePermissions;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.DisabledOnOs;
import org.junit.jupiter.api.condition.OS;
import org.junit.jupiter.api.io.TempDir;
import org.milk13.joint.client.core.ServerAddress;
import org.milk13.joint.client.jvm.ClientStore.Profile;
import org.milk13.joint.client.jvm.ClientStore.SavedAccount;
import org.milk13.joint.client.jvm.ClientStore.SavedServer;
import org.milk13.joint.client.jvm.ClientStore.Settings;

class ClientStoreTest {

    private static final Instant LATER = Instant.now().plus(30, ChronoUnit.DAYS).truncatedTo(ChronoUnit.MILLIS);
    private static final ServerAddress LAB = new ServerAddress("Lab 3", "192.168.1.10", 27346);

    @TempDir
    Path directory;

    @Test
    void staleDiscoveryCannotOverwriteAnotherProfileOrANewTrustDecision() {
        var store = new ClientStore(directory);
        var old = ServerAddress.parse("https://192.0.2.1");
        var target = ServerAddress.parse("https://192.0.2.2");
        String id = java.util.UUID.randomUUID().toString();
        String pin = "ab".repeat(32);
        var original = store.confirmFingerprint(old, null, pin);
        var saved = store.updateIdentity(original, id, old);
        var occupied = store.confirmFingerprint(target, null, "cd".repeat(32));
        assertThat(store.updateIdentity(saved, id, target)).isNull();
        assertThat(store.servers()).containsExactly(occupied, saved);
        store.removeServer(occupied.id());
        var changed = store.confirmFingerprint(old, pin, "ef".repeat(32));
        assertThat(changed.serverId()).isNull();
        assertThat(store.updateIdentity(saved, id, target)).isNull();
        assertThat(store.servers()).containsExactly(changed);
        store.removeServer(changed.id());
        assertThat(store.updateIdentity(changed, id, target)).isNull();
        assertThat(store.servers()).isEmpty();
    }

    @Test
    void checksTheEffectivePortForAllFourSchemes() {
        var store = new ClientStore(directory);
        for (int port : List.of(80, 443)) {
            String pin = port == 443 ? "aa".repeat(32) : "bb".repeat(32);
            store.confirmFingerprint(new ServerAddress(null, "localhost", port, "https"), null, pin);
            for (String scheme : port == 443 ? List.of("https", "wss") : List.of("http", "ws")) {
                assertThat(store.fingerprintFor(URI.create(scheme + "://LOCALHOST/path"))).isEqualTo(pin);
            }
        }
    }

    @Test
    void trustDecisionsRequireTheFileLockAndAnIntactRegistry() throws Exception {
        var store = new ClientStore(directory);
        var address = ServerAddress.parse("https://localhost");
        String pin = "aa".repeat(32);
        store.confirmFingerprint(address, null, pin);
        try (var channel = FileChannel.open(directory.resolve(ClientStore.LOCK), StandardOpenOption.WRITE);
             var lock = channel.lock()) {
            assertThat(lock.isValid()).isTrue();
            assertThatThrownBy(() -> store.rememberServer(LAB)).isInstanceOf(UncheckedIOException.class);
            assertThatThrownBy(() -> store.saveAccount(LAB, "test", "fake", LATER)).isInstanceOf(UncheckedIOException.class);
            assertThat(store.servers()).isEmpty();
            assertThatThrownBy(() -> store.confirmFingerprint(address, pin, "bb".repeat(32)))
                    .isInstanceOf(UncheckedIOException.class);
            assertThatThrownBy(() -> store.fingerprintFor(address.webSocketUri())).isInstanceOf(UncheckedIOException.class);
        }
        assertThat(store.fingerprintFor(address.webSocketUri())).isEqualTo(pin);
        assertThat(store.servers()).hasSize(1);
        var registry = directory.resolve("servers.json");
        String original = Files.readString(registry);
        for (String invalid : List.of("null", "{}", original.replace(pin, "bad"))) {
            Files.writeString(registry, invalid);
            assertThatThrownBy(() -> store.fingerprintFor(address.webSocketUri())).isInstanceOf(UncheckedIOException.class);
            assertThatThrownBy(() -> store.confirmFingerprint(address, null, pin)).isInstanceOf(UncheckedIOException.class);
            assertThat(Files.readString(registry)).isEqualTo(invalid);
        }
    }

    @Test
    void trustSurvivesAccountChangesAndCannotBeOverwrittenByAStalePrompt() {
        var store = new ClientStore(directory);
        var tls = new ServerAddress("test", "localhost", 27346, "https");
        String pin = "ab".repeat(32);
        assertThatThrownBy(() -> store.confirmFingerprint(tls, null, "too short"))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> store.confirmFingerprint(LAB, null, pin))
                .isInstanceOf(IllegalArgumentException.class);
        assertThat(store.servers()).isEmpty();
        var server = store.confirmFingerprint(tls, null, pin.toUpperCase(java.util.Locale.ROOT));
        assertThat(store.rememberServer(tls.withName("renamed")).id()).isEqualTo(server.id());
        assertThat(store.fingerprintFor(tls.webSocketUri())).isEqualTo(pin);
        assertThat(store.fingerprintFor(LAB.webSocketUri())).isNull();
        assertThat(store.fingerprintFor(ServerAddress.parse("localhost:27346").webSocketUri())).isEqualTo(pin);
        for (int i = 0; i < 20; i++) store.rememberServer(new ServerAddress(null, "host" + i, 27346));
        var another = new ClientStore(directory);
        assertThat(another.fingerprintFor(tls.httpUri("/"))).isEqualTo(pin);
        assertThatThrownBy(() -> another.confirmFingerprint(tls, null, "00".repeat(32)))
                .isInstanceOf(IllegalStateException.class);
        assertThat(store.fingerprintFor(tls.httpUri("/"))).isEqualTo(pin);
    }

    @Test
    void startsWithDefaultsAndKeepsWhatIsSaved() {
        ClientStore store = new ClientStore(directory.resolve("not-created-yet"));
        assertThat(store.settings()).isEqualTo(Settings.defaults());
        assertThat(store.accounts()).isEmpty();
        assertThat(store.lastAccount()).isEmpty();
        assertThat(store.servers()).isEmpty();
        assertThat(store.directory()).as("reading creates nothing").doesNotExist();

        assertThat(store.settings().lessMotion()).as("animation is on by default").isFalse();
        store.saveSettings(store.settings().withLanguage("ru").withTheme("dark").withLessMotion(true));
        Profile saved = store.saveAccount(LAB, "alice", "secret-token", LATER);

        ClientStore reopened = new ClientStore(store.directory());
        assertThat(reopened.settings().language()).isEqualTo("ru");
        assertThat(reopened.settings().theme()).isEqualTo("dark");
        assertThat(reopened.settings().lessMotion()).isTrue();
        Profile last = reopened.lastAccount().orElseThrow();
        assertThat(last).isEqualTo(saved);
        assertThat(last.address()).isEqualTo(LAB);
        assertThat(last.token()).isEqualTo("secret-token");
        assertThat(last.usable()).isTrue();

        reopened.removeAccount(last);
        assertThat(store.accounts()).isEmpty();
        assertThat(store.servers()).as("the server is still known").extracting(SavedServer::name).containsExactly("Lab 3");
        assertThat(store.settings().language()).as("logging out keeps the settings").isEqualTo("ru");
    }

    @Test
    void twoAccountsOnOneServerAreKeptApartAndOrderedByLastUse() {
        TestClock clock = new TestClock();
        ClientStore store = new ClientStore(directory, clock);
        Profile alice = store.saveAccount(LAB, "alice", "token-a", LATER);
        clock.advance();
        Profile bob = store.saveAccount(LAB.withName("Lab renamed"), "bob", "token-b", LATER);
        clock.advance();
        store.saveAccount(new ServerAddress("Home", "localhost", 9000), "alice", "token-home", LATER);

        assertThat(store.servers()).as("one entry per server, renamed in place").extracting(SavedServer::name)
                .containsExactly("Home", "Lab renamed");
        assertThat(alice.server().id()).isEqualTo(bob.server().id());
        assertThat(store.accounts()).extracting(p -> p.username() + "@" + p.address().port() + "=" + p.token())
                .containsExactly("alice@9000=token-home", "bob@27346=token-b", "alice@27346=token-a");
        assertThat(store.accountsOn(LAB)).extracting(Profile::username).containsExactly("bob", "alice");

        // Continuing alice moves her to the top; a new login of "ALICE" replaces her token (names ignore case).
        clock.advance();
        store.touch(store.accountsOn(LAB).get(1));
        assertThat(store.lastAccount().orElseThrow().username()).isEqualTo("alice");
        assertThat(store.lastAccount().orElseThrow().address().port()).isEqualTo(27346);
        store.saveAccount(LAB, "ALICE", "token-a2", LATER);
        assertThat(store.accountsOn(LAB)).extracting(Profile::token).containsExactly("token-a2", "token-b");

        // Logging out of one account keeps the other one on the same server.
        store.removeAccount(store.accountsOn(LAB).get(0));
        assertThat(store.accountsOn(LAB)).extracting(Profile::username).containsExactly("bob");
        assertThat(store.accounts()).hasSize(2);

        // A token the server no longer accepts: the account stays, without the token.
        store.forgetToken(store.accountsOn(LAB).get(0));
        Profile bobAgain = store.accountsOn(LAB).get(0);
        assertThat(bobAgain.token()).isNull();
        assertThat(bobAgain.usable()).isFalse();

        // Removing a server removes its accounts only.
        store.removeServer(bobAgain.server().id());
        assertThat(store.accounts()).extracting(Profile::username).containsExactly("alice");
        assertThat(store.servers()).extracting(SavedServer::name).containsExactly("Home");
    }

    @Test
    @DisabledOnOs(OS.WINDOWS) // no POSIX permissions there; the file is in the user's profile
    void accountsFileIsReadableByItsOwnerOnlyAndNeverContainsAPassword() throws Exception {
        ClientStore store = new ClientStore(directory);
        store.saveAccount(LAB, "alice", "secret-token", LATER);
        store.saveAccount(LAB, "alice", "newer-token", LATER);

        Path file = directory.resolve("accounts.json");
        assertThat(PosixFilePermissions.toString(Files.getPosixFilePermissions(file))).isEqualTo("rw-------");
        assertThat(Files.readString(file)).contains("newer-token").doesNotContain("secret-token").doesNotContain("password");
        assertThat(Files.readString(directory.resolve("servers.json"))).doesNotContain("token");
        assertThat(directory.resolve("accounts.json.tmp")).doesNotExist();
        Profile profile = store.lastAccount().orElseThrow();
        assertThat(profile.toString()).doesNotContain("newer-token");
        assertThat(profile.account().toString()).doesNotContain("newer-token").contains("***");
    }

    @Test
    void takesOverTheFilesOfVersionOne() throws Exception {
        Files.writeString(directory.resolve("settings.json"), """
                {"language":"ru","theme":"dark","servers":[
                  {"name":"Home","host":"localhost","port":9000},
                  {"name":"Lab 3","host":"192.168.1.10","port":27346},
                  {"name":"broken","host":"x","port":0}]}""");
        Files.writeString(directory.resolve("session.json"), """
                {"server":{"name":"Lab 3","host":"192.168.1.10","port":27346},
                 "username":"alice","token":"old-token","expiresAt":"%s"}""".formatted(LATER));

        ClientStore store = new ClientStore(directory);
        Profile alice = store.lastAccount().orElseThrow();
        assertThat(alice.username()).isEqualTo("alice");
        assertThat(alice.token()).isEqualTo("old-token");
        assertThat(alice.account().expiresAt()).isEqualTo(LATER);
        assertThat(alice.address()).isEqualTo(LAB);
        assertThat(alice.usable()).isTrue();
        assertThat(store.servers()).extracting(SavedServer::name).containsExactly("Home", "Lab 3");
        assertThat(store.settings().language()).isEqualTo("ru");
        assertThat(store.settings().theme()).isEqualTo("dark");

        // The old files are kept aside, not read again; the session file keeps its token out of sight.
        assertThat(directory.resolve("session.json")).doesNotExist();
        assertThat(directory.resolve("session.json.bak")).content().contains("alice").doesNotContain("old-token");
        assertThat(directory.resolve("settings.json.bak")).content().contains("Lab 3");
        assertThat(Files.readString(directory.resolve("settings.json"))).as("rewritten without the servers")
                .doesNotContain("servers").contains("dark");
        store.removeAccount(alice);
        assertThat(new ClientStore(directory).accounts()).as("not taken over twice").isEmpty();
        store.saveSettings(store.settings().withLanguage("en"));
        assertThat(new ClientStore(directory).servers()).hasSize(2);
        assertThat(Files.readString(directory.resolve("settings.json"))).doesNotContain("servers");
    }

    @Test
    void nothingToTakeOverWritesNothingAndALostServersFileDoesNotBringBackOldServers() throws Exception {
        Files.writeString(directory.resolve("settings.json"), "{\"language\":\"ru\"}");
        ClientStore store = new ClientStore(directory);
        assertThat(store.accounts()).isEmpty();
        assertThat(store.servers()).isEmpty();
        try (var files = Files.list(directory)) {
            assertThat(files.map(file -> file.getFileName().toString()).filter(name -> !name.equals(".lock")))
                    .containsExactly("settings.json");
        }

        Files.writeString(directory.resolve("settings.json"), """
                {"language":"ru","servers":[{"name":"Lab 3","host":"192.168.1.10","port":27346}]}""");
        assertThat(store.servers()).hasSize(1);
        store.saveAccount(LAB, "alice", "t", LATER);
        Files.delete(directory.resolve("servers.json"));
        assertThat(store.servers()).as("the old servers were taken over once").isEmpty();
        assertThat(store.accounts()).isEmpty();
        store.rememberServer(new ServerAddress("Home", "localhost", 9000));
        assertThat(Files.readString(directory.resolve("accounts.json"))).as("orphaned accounts are not kept")
                .doesNotContain("alice");
    }

    @Test
    void aStaleProfileDoesNotRemoveOrForgetANewerToken() {
        ClientStore store = new ClientStore(directory);
        Profile old = store.saveAccount(LAB, "alice", "old-token", LATER);
        store.saveAccount(LAB, "alice", "new-token", LATER); // another client logged in again
        store.forgetToken(old);
        store.removeAccount(old);
        assertThat(store.accounts()).singleElement().satisfies(profile -> assertThat(profile.token()).isEqualTo("new-token"));
        store.removeAccount(store.lastAccount().orElseThrow());
        assertThat(store.accounts()).isEmpty();
    }

    @Test
    @DisabledOnOs(OS.WINDOWS)
    void severalClientsWritingAtOnceLoseNothingAndKeepTheFilePrivate() throws Exception {
        Path shared = directory.resolve("shared");
        int perWriter = 40;
        // Two other processes (the file lock) and, in this one, two stores with two threads each.
        List<Process> processes = new ArrayList<>();
        for (String name : List.of("p1", "p2")) {
            processes.add(new ProcessBuilder(Path.of(System.getProperty("java.home"), "bin", "java").toString(), "-Xmx96m",
                    "-cp", System.getProperty("java.class.path"), ConcurrentWriter.class.getName(), shared.toString(), name,
                    String.valueOf(perWriter)).inheritIO().start());
        }
        List<Thread> threads = new ArrayList<>();
        for (String name : List.of("a", "b", "c", "d")) {
            ClientStore store = new ClientStore(shared);
            Thread thread = new Thread(() -> ConcurrentWriter.write(store, name, perWriter));
            threads.add(thread);
            thread.start();
        }
        for (Thread thread : threads) {
            thread.join(60_000);
        }
        for (Process process : processes) {
            assertThat(process.waitFor(60, TimeUnit.SECONDS)).isTrue();
            assertThat(process.exitValue()).isZero();
        }
        assertThat(new ClientStore(shared).accounts()).hasSize(6 * perWriter);
        assertThat(PosixFilePermissions.toString(Files.getPosixFilePermissions(shared.resolve("accounts.json"))))
                .isEqualTo("rw-------");
        assertThat(PosixFilePermissions.toString(Files.getPosixFilePermissions(shared))).isEqualTo("rwx------");
        try (var files = Files.list(shared)) {
            assertThat(files.map(file -> file.getFileName().toString())).noneMatch(name -> name.endsWith(".tmp"));
        }
    }

    /** Saves accounts one by one, as many clients logging in would; also run as a separate process. */
    static final class ConcurrentWriter {

        public static void main(String[] args) {
            write(new ClientStore(Path.of(args[0])), args[1], Integer.parseInt(args[2]));
        }

        static void write(ClientStore store, String name, int count) {
            for (int i = 0; i < count; i++) {
                store.saveAccount(new ServerAddress("s" + (i % 3), "host" + (i % 3), 27346), name + "-" + i, "token-" + name + i, LATER);
            }
        }
    }

    /** A clock that moves only when told to. */
    private static final class TestClock extends Clock {

        private Instant now = Instant.parse("2026-11-01T10:00:00Z");

        void advance() {
            now = now.plusSeconds(1);
        }

        @Override
        public ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return this;
        }

        @Override
        public Instant instant() {
            return now;
        }
    }

    @Test
    void anExpiredSessionOfVersionOneBecomesAnAccountThatNeedsThePassword() throws Exception {
        Files.writeString(directory.resolve("session.json"), """
                {"server":{"name":"Lab 3","host":"192.168.1.10","port":27346},
                 "username":"alice","token":"old","expiresAt":"2020-01-01T00:00:00Z"}""");
        ClientStore store = new ClientStore(directory);
        assertThat(store.accounts()).singleElement().satisfies(profile -> {
            assertThat(profile.username()).isEqualTo("alice");
            assertThat(profile.usable()).isFalse();
        });
    }

    @Test
    void brokenFilesDoNotStopTheClientAndAreKeptAside() throws Exception {
        Files.writeString(directory.resolve("accounts.json"), "{ this is not JSON");
        Files.writeString(directory.resolve("servers.json"), "[1, 2");
        Files.writeString(directory.resolve("settings.json"), "[]");
        ClientStore store = new ClientStore(directory);
        assertThat(store.accounts()).isEmpty();
        assertThat(store.servers()).isEmpty();
        assertThat(store.settings()).isEqualTo(Settings.defaults());
        assertThat(directory.resolve("accounts.json.broken")).hasContent("{ this is not JSON");
        assertThat(directory.resolve("servers.json.broken")).exists();

        // Usable again after the next login.
        store.saveAccount(LAB, "alice", "t", LATER);
        assertThat(store.accounts()).extracting(Profile::username).containsExactly("alice");

        // Entries that make no sense are skipped, the rest is read.
        Files.writeString(directory.resolve("accounts.json"), """
                {"version":2,"accounts":[{"username":"no-server"},null,
                 {"serverId":"%s","username":"bob","token":"t2"}]}""".formatted(store.servers().get(0).id()));
        assertThat(store.accounts()).extracting(Profile::username).containsExactly("bob");
        Files.writeString(directory.resolve("session.json"), "{ broken");
        assertThat(store.accounts()).as("a broken old session is ignored once accounts exist").hasSize(1);
    }

    @Test
    void remembersServersWithoutAccountsUpToALimitAndNeverDropsOnesWithAccounts() {
        ClientStore store = new ClientStore(directory);
        store.saveAccount(LAB, "alice", "t", LATER);
        for (int i = 0; i < 20; i++) {
            store.rememberServer(new ServerAddress("n" + i, "host" + i, 27346));
        }
        assertThat(store.servers()).hasSize(ClientStore.MAX_SERVERS + 1);
        assertThat(store.servers().get(0).name()).isEqualTo("n19");
        assertThat(store.servers()).extracting(SavedServer::name).contains("Lab 3");
        assertThat(store.accounts()).hasSize(1);

        SavedServer secure = store.rememberServer(ServerAddress.parse("https://192.168.1.10:27346"));
        assertThat(secure.scheme()).isEqualTo("https");
        assertThat(secure.id()).as("https is another server than http").isNotEqualTo(store.lastAccount().orElseThrow().server().id());
        assertThat(new SavedAccount(secure.id(), "x", "t", null, null).usable(Instant.now())).isTrue();
    }
    @org.junit.jupiter.api.Test
    void subnetScanDefaultsOnAndSurvivesOtherSettingsAndReload() throws Exception {
        ClientStore store = new ClientStore(directory);
        assertThat(store.settings().subnetScan()).isTrue();
        store.saveSettings(store.settings().withSubnetScan(false).withLanguage("ru").withTheme("dark").withLessMotion(true));
        var saved = new ClientStore(directory).settings();
        assertThat(saved.subnetScan()).isFalse();
        assertThat(saved.language()).isEqualTo("ru");
        assertThat(saved.theme()).isEqualTo("dark");
        assertThat(saved.lessMotion()).isTrue();
        assertThat(new ClientStore.Settings("en", "light", null).subnetScan()).isTrue();
    }

}
