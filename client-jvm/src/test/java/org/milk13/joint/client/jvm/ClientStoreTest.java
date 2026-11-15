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
import org.milk13.joint.client.jvm.ClientStore.SavedServer;
import org.milk13.joint.client.jvm.ClientStore.SavedSession;
import org.milk13.joint.client.jvm.ClientStore.Settings;

class ClientStoreTest {

    private static final Instant LATER = Instant.now().plus(30, ChronoUnit.DAYS).truncatedTo(ChronoUnit.MILLIS);

    @TempDir
    Path directory;

    @Test
    void startsWithDefaultsAndKeepsWhatIsSaved() {
        ClientStore store = new ClientStore(directory.resolve("not-created-yet"));
        assertThat(store.settings()).isEqualTo(Settings.defaults());
        assertThat(store.session()).isEmpty();

        store.saveSettings(store.settings().withLanguage("ru").withTheme("dark"));
        SavedSession session = new SavedSession(new SavedServer("Lab 3", "192.168.1.10", 8080), "alice", "secret-token", LATER);
        store.saveSession(session);

        ClientStore reopened = new ClientStore(store.directory());
        assertThat(reopened.settings().language()).isEqualTo("ru");
        assertThat(reopened.settings().theme()).isEqualTo("dark");
        assertThat(reopened.session()).contains(session);
        assertThat(reopened.session().orElseThrow().server().address())
                .isEqualTo(new ServerAddress("Lab 3", "192.168.1.10", 8080));

        reopened.clearSession();
        assertThat(store.session()).isEmpty();
        assertThat(store.settings().language()).as("logging out keeps the settings").isEqualTo("ru");
    }

    @Test
    @DisabledOnOs(OS.WINDOWS) // no POSIX permissions there; the file is in the user's profile
    void sessionFileIsReadableByItsOwnerOnlyAndNeverContainsAPassword() throws Exception {
        ClientStore store = new ClientStore(directory);
        store.saveSession(new SavedSession(new SavedServer("s", "localhost", 8080), "alice", "secret-token", LATER));
        store.saveSession(new SavedSession(new SavedServer("s", "localhost", 8080), "alice", "newer-token", LATER));

        Path file = directory.resolve("session.json");
        assertThat(PosixFilePermissions.toString(Files.getPosixFilePermissions(file))).isEqualTo("rw-------");
        assertThat(Files.readString(file)).contains("newer-token").doesNotContain("secret-token").doesNotContain("password");
        assertThat(directory.resolve("session.json.tmp")).doesNotExist();
        assertThat(store.session().orElseThrow().toString()).doesNotContain("newer-token");
    }

    @Test
    void expiredOrBrokenSessionCountsAsNoSession() throws Exception {
        ClientStore store = new ClientStore(directory);
        store.saveSession(new SavedSession(new SavedServer("s", "localhost", 8080), "alice", "t",
                Instant.now().minusSeconds(1)));
        assertThat(store.session()).as("expired").isEmpty();
        assertThat(directory.resolve("session.json")).as("an expired session is removed").doesNotExist();

        Files.writeString(directory.resolve("session.json"), "{ this is not JSON");
        assertThat(store.session()).as("unreadable file").isEmpty();
        Files.writeString(directory.resolve("session.json"), "{\"username\":\"alice\"}");
        assertThat(store.session()).as("incomplete").isEmpty();
        Files.writeString(directory.resolve("settings.json"), "[]");
        assertThat(store.settings()).as("unreadable settings").isEqualTo(Settings.defaults());
    }

    @Test
    void remembersRecentServersNewestFirstWithoutDuplicates() {
        ClientStore store = new ClientStore(directory);
        store.rememberServer(new ServerAddress("Lab", "10.0.0.1", 8080));
        store.rememberServer(new ServerAddress("Home", "localhost", 8080));
        store.rememberServer(new ServerAddress("Lab renamed", "10.0.0.1", 8080));
        store.rememberServer(new ServerAddress("Other port", "10.0.0.1", 9000));

        assertThat(store.settings().servers()).extracting(SavedServer::name)
                .containsExactly("Other port", "Lab renamed", "Home");

        for (int i = 0; i < 20; i++) {
            store.rememberServer(new ServerAddress("n" + i, "host" + i, 8080));
        }
        assertThat(store.settings().servers()).hasSize(ClientStore.MAX_SERVERS);
        assertThat(store.settings().servers().get(0).name()).isEqualTo("n19");
    }
}
