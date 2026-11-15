package org.milk13.joint.client.jvm;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.FileSystems;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.attribute.PosixFilePermissions;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.milk13.joint.client.core.ServerAddress;
import org.milk13.joint.protocol.JsonCodec;
import org.milk13.joint.protocol.ProtocolException;

/**
 * What a desktop or terminal client remembers between runs, in the user's configuration
 * directory:
 *
 * <ul>
 *   <li>{@code settings.json}: language, colour theme and the servers used recently;</li>
 *   <li>{@code session.json}: the last session (server, user name, session token and its expiry),
 *       so that the user does not have to log in again after a restart.</li>
 * </ul>
 *
 * <p><b>Security of the saved session.</b> The password is never stored. The token is stored as
 * plain text in a file that only the user's account may read (permissions {@code rw-------} on
 * Linux and macOS; on Windows the file is in the user's profile). Other programs running as
 * the same user can read it, as with SSH keys or browser profiles; an operating system
 * keyring would be stricter and is not used yet. Logging out deletes the file and revokes the
 * token on the server; a token expires by itself after 30 days.
 *
 * <p>The directory is, in this order: the system property {@code joint.configDir}, the
 * environment variable {@code JOINT_CONFIG_DIR}, {@code %APPDATA%\Joint} on Windows,
 * {@code ~/Library/Application Support/Joint} on macOS, otherwise {@code $XDG_CONFIG_HOME/joint}
 * or {@code ~/.config/joint}.
 *
 * <p>Problems with these files never stop the client: an unreadable file counts as missing, a
 * failed write is logged.
 */
public final class ClientStore {

    /** How many recently used servers are remembered. */
    public static final int MAX_SERVERS = 8;

    /** {@link Settings#language()} and {@link Settings#theme()}: follow the operating system. */
    public static final String SYSTEM = "system";

    /** A server the user has connected to. */
    public record SavedServer(String name, String host, int port) {

        public static SavedServer of(ServerAddress address) {
            return new SavedServer(address.name(), address.host(), address.port());
        }

        public ServerAddress address() {
            return new ServerAddress(name, host, port);
        }
    }

    /**
     * @param language {@code "system"}, {@code "en"} or {@code "ru"}
     * @param theme    {@code "system"}, {@code "light"} or {@code "dark"}
     * @param servers  recently used servers, the last one first
     */
    public record Settings(String language, String theme, List<SavedServer> servers) {

        public Settings {
            language = language == null ? SYSTEM : language;
            theme = theme == null ? SYSTEM : theme;
            servers = servers == null ? List.of() : List.copyOf(servers);
        }

        public static Settings defaults() {
            return new Settings(SYSTEM, SYSTEM, List.of());
        }

        public Settings withLanguage(String newLanguage) {
            return new Settings(newLanguage, theme, servers);
        }

        public Settings withTheme(String newTheme) {
            return new Settings(language, newTheme, servers);
        }
    }

    /** A session that can be continued without the password. */
    public record SavedSession(SavedServer server, String username, String token, Instant expiresAt) {

        /** Never print the token itself, for example in logs. */
        @Override
        public String toString() {
            return "SavedSession[server=" + server + ", username=" + username + ", token=***, expiresAt=" + expiresAt + "]";
        }
    }

    private static final System.Logger log = System.getLogger(ClientStore.class.getName());

    private final Path directory;
    private final JsonCodec codec = new JsonCodec();

    public ClientStore(Path directory) {
        this.directory = directory;
    }

    /** The store in the user's configuration directory (see the class description). */
    public static ClientStore standard() {
        return new ClientStore(standardDirectory());
    }

    static Path standardDirectory() {
        String override = System.getProperty("joint.configDir", System.getenv("JOINT_CONFIG_DIR"));
        if (override != null && !override.isBlank()) {
            return Path.of(override);
        }
        String os = System.getProperty("os.name", "").toLowerCase();
        String home = System.getProperty("user.home");
        if (os.contains("win")) {
            String appData = System.getenv("APPDATA");
            return appData != null && !appData.isBlank() ? Path.of(appData, "Joint") : Path.of(home, "AppData", "Roaming", "Joint");
        }
        if (os.contains("mac")) {
            return Path.of(home, "Library", "Application Support", "Joint");
        }
        String xdg = System.getenv("XDG_CONFIG_HOME");
        return xdg != null && !xdg.isBlank() ? Path.of(xdg, "joint") : Path.of(home, ".config", "joint");
    }

    public Path directory() {
        return directory;
    }

    // --- settings ------------------------------------------------------------------------------

    public Settings settings() {
        return read("settings.json", Settings.class).orElseGet(Settings::defaults);
    }

    public void saveSettings(Settings settings) {
        write("settings.json", settings, false);
    }

    /** Puts a server at the top of the recently used servers. */
    public void rememberServer(ServerAddress address) {
        Settings settings = settings();
        List<SavedServer> servers = new ArrayList<>();
        servers.add(SavedServer.of(address));
        for (SavedServer known : settings.servers()) {
            boolean same = known.host().equalsIgnoreCase(address.host()) && known.port() == address.port();
            if (!same && servers.size() < MAX_SERVERS) {
                servers.add(known);
            }
        }
        saveSettings(new Settings(settings.language(), settings.theme(), servers));
    }

    // --- session -------------------------------------------------------------------------------

    /** The saved session, unless there is none, it is incomplete or its token has expired. */
    public Optional<SavedSession> session() {
        Optional<SavedSession> saved = read("session.json", SavedSession.class);
        if (saved.isEmpty()) {
            return saved;
        }
        SavedSession session = saved.get();
        boolean complete = session.server() != null && session.server().host() != null
                && session.username() != null && session.token() != null;
        boolean expired = session.expiresAt() != null && !session.expiresAt().isAfter(Instant.now());
        if (!complete || expired) {
            clearSession();
            return Optional.empty();
        }
        return saved;
    }

    public void saveSession(SavedSession session) {
        write("session.json", session, true);
    }

    public void clearSession() {
        try {
            Files.deleteIfExists(directory.resolve("session.json"));
        } catch (IOException e) {
            log.log(System.Logger.Level.WARNING, "Could not delete the saved session in " + directory, e);
        }
    }

    // --- files ---------------------------------------------------------------------------------

    private <T> Optional<T> read(String name, Class<T> type) {
        Path file = directory.resolve(name);
        if (!Files.isRegularFile(file)) {
            return Optional.empty();
        }
        try {
            return Optional.ofNullable(codec.fromJson(Files.readString(file, StandardCharsets.UTF_8), type));
        } catch (IOException | ProtocolException | RuntimeException e) {
            log.log(System.Logger.Level.WARNING, "Ignoring unreadable " + file + ": " + e);
            return Optional.empty();
        }
    }

    /** Writes a new file and moves it over the old one, so that a crash never leaves half a file. */
    private void write(String name, Object value, boolean secret) {
        try {
            Files.createDirectories(directory);
            Path target = directory.resolve(name);
            Path temporary = directory.resolve(name + ".tmp");
            Files.deleteIfExists(temporary);
            boolean posix = FileSystems.getDefault().supportedFileAttributeViews().contains("posix");
            if (secret && posix) {
                // Created with its final permissions: the token is never readable by others.
                Files.createFile(temporary, PosixFilePermissions.asFileAttribute(PosixFilePermissions.fromString("rw-------")));
            }
            Files.writeString(temporary, codec.toJson(value), StandardCharsets.UTF_8);
            try {
                Files.move(temporary, target, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(temporary, target, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException | RuntimeException e) {
            log.log(System.Logger.Level.WARNING, "Could not save " + name + " in " + directory, e);
        }
    }
}
