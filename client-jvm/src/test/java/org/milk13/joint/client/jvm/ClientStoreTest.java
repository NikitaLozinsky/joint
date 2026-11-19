package org.milk13.joint.client.jvm;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.PosixFilePermissions;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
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
    private static final ServerAddress LAB = new ServerAddress("Lab 3", "192.168.1.10", 8080);

    @TempDir
    Path directory;

    @Test
    void startsWithDefaultsAndKeepsWhatIsSaved() {
        ClientStore store = new ClientStore(directory.resolve("not-created-yet"));
        assertThat(store.settings()).isEqualTo(Settings.defaults());
        assertThat(store.accounts()).isEmpty();
        assertThat(store.lastAccount()).isEmpty();
        assertThat(store.servers()).isEmpty();
        assertThat(store.directory()).as("reading creates nothing").doesNotExist();

        store.saveSettings(store.settings().withLanguage("ru").withTheme("dark"));
        Profile saved = store.saveAccount(LAB, "alice", "secret-token", LATER);

        ClientStore reopened = new ClientStore(store.directory());
        assertThat(reopened.settings().language()).isEqualTo("ru");
        assertThat(reopened.settings().theme()).isEqualTo("dark");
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
    void twoAccountsOnOneServerAreKeptApartAndOrderedByLastUse() throws Exception {
        ClientStore store = new ClientStore(directory);
        Profile alice = store.saveAccount(LAB, "alice", "token-a", LATER);
        Thread.sleep(5);
        Profile bob = store.saveAccount(LAB.withName("Lab renamed"), "bob", "token-b", LATER);
        Thread.sleep(5);
        store.saveAccount(new ServerAddress("Home", "localhost", 9000), "alice", "token-home", LATER);

        assertThat(store.servers()).as("one entry per server, renamed in place").extracting(SavedServer::name)
                .containsExactly("Home", "Lab renamed");
        assertThat(alice.server().id()).isEqualTo(bob.server().id());
        assertThat(store.accounts()).extracting(p -> p.username() + "@" + p.address().port() + "=" + p.token())
                .containsExactly("alice@9000=token-home", "bob@8080=token-b", "alice@8080=token-a");
        assertThat(store.accountsOn(LAB)).extracting(Profile::username).containsExactly("bob", "alice");

        // Continuing alice moves her to the top; a new login of "ALICE" replaces her token (names ignore case).
        Thread.sleep(5);
        store.touch(store.accountsOn(LAB).get(1));
        assertThat(store.lastAccount().orElseThrow().username()).isEqualTo("alice");
        assertThat(store.lastAccount().orElseThrow().address().port()).isEqualTo(8080);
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
                  {"name":"Lab 3","host":"192.168.1.10","port":8080},
                  {"name":"broken","host":"x","port":0}]}""");
        Files.writeString(directory.resolve("session.json"), """
                {"server":{"name":"Lab 3","host":"192.168.1.10","port":8080},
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
        assertThat(directory.resolve("session.json.bak")).exists();
        assertThat(directory.resolve("settings.json.bak")).exists();
        store.removeAccount(alice);
        assertThat(new ClientStore(directory).accounts()).as("not taken over twice").isEmpty();
        store.saveSettings(store.settings().withLanguage("en"));
        assertThat(new ClientStore(directory).servers()).hasSize(2);
        assertThat(Files.readString(directory.resolve("settings.json"))).doesNotContain("servers");
    }

    @Test
    void anExpiredSessionOfVersionOneBecomesAnAccountThatNeedsThePassword() throws Exception {
        Files.writeString(directory.resolve("session.json"), """
                {"server":{"name":"Lab 3","host":"192.168.1.10","port":8080},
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
            store.rememberServer(new ServerAddress("n" + i, "host" + i, 8080));
        }
        assertThat(store.servers()).hasSize(ClientStore.MAX_SERVERS + 1);
        assertThat(store.servers().get(0).name()).isEqualTo("n19");
        assertThat(store.servers()).extracting(SavedServer::name).contains("Lab 3");
        assertThat(store.accounts()).hasSize(1);

        SavedServer secure = store.rememberServer(ServerAddress.parse("https://192.168.1.10:8080"));
        assertThat(secure.scheme()).isEqualTo("https");
        assertThat(secure.id()).as("https is another server than http").isNotEqualTo(store.lastAccount().orElseThrow().server().id());
        assertThat(new SavedAccount(secure.id(), "x", "t", null, null).usable(Instant.now())).isTrue();
    }
}
