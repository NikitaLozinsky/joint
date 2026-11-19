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
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.milk13.joint.client.core.ServerAddress;
import org.milk13.joint.protocol.JsonCodec;
import org.milk13.joint.protocol.ProtocolException;

/**
 * What a desktop or terminal client remembers between runs, in the user's configuration
 * directory (version 2 of the format, decision D10 of docs/plan):
 *
 * <ul>
 *   <li>{@code settings.json}: language and colour theme;</li>
 *   <li>{@code servers.json}: the servers used, each with an id, address, scheme and, for later
 *       stages, the certificate fingerprint and the route (only stored for now);</li>
 *   <li>{@code accounts.json}: the saved accounts, several per server possible: server id, user
 *       name, session token, its expiry and when the account was used last. With these the user
 *       switches between accounts without typing a password.</li>
 * </ul>
 *
 * <p><b>Security of the saved accounts.</b> Passwords are never stored. The tokens are stored as
 * plain text in a file that only the user's account may read (permissions {@code rw-------} on
 * Linux and macOS; on Windows the file is in the user's profile). Other programs running as
 * the same user can read it, as with SSH keys or browser profiles; an operating system
 * keyring would be stricter and is not used yet. Logging out removes that one account and
 * revokes its token on the server; a token expires by itself after 30 days.
 *
 * <p><b>Files of version 1.</b> Before version 2 the servers were a list in {@code settings.json}
 * and there was one session in {@code session.json}. They are taken over the first time the new
 * files are read: the servers get ids, the session becomes an account. {@code session.json} is
 * then renamed to {@code session.json.bak} (keeping its permissions) and {@code settings.json}
 * is copied to {@code settings.json.bak}, so nothing disappears without a trace; the
 * {@code .bak} files are not read again.
 *
 * <p>The directory is, in this order: the system property {@code joint.configDir}, the
 * environment variable {@code JOINT_CONFIG_DIR}, {@code %APPDATA%\Joint} on Windows,
 * {@code ~/Library/Application Support/Joint} on macOS, otherwise {@code $XDG_CONFIG_HOME/joint}
 * or {@code ~/.config/joint}.
 *
 * <p>Problems with these files never stop the client: an unreadable file counts as empty (it is
 * kept as {@code NAME.broken} for a look later), a failed write is logged.
 */
public final class ClientStore {

    /** How many servers without a saved account are remembered. */
    public static final int MAX_SERVERS = 8;

    /** {@link Settings#language()} and {@link Settings#theme()}: follow the operating system. */
    public static final String SYSTEM = "system";

    static final String SETTINGS = "settings.json";
    static final String SERVERS = "servers.json";
    static final String ACCOUNTS = "accounts.json";
    static final String LEGACY_SESSION = "session.json";
    private static final int FORMAT = 2;

    /**
     * A server the user has connected to.
     *
     * @param id         stays the same when the server is renamed; accounts refer to it
     * @param scheme     {@code http} or {@code https}
     * @param certSha256 the fingerprint of the server's certificate once it is trusted (TLS,
     *                   stage 11), otherwise {@code null}
     * @param route      how the server is reached (direct, VPN, proxy: stage 14), {@code null} = direct
     */
    public record SavedServer(UUID id, String name, String host, int port, String scheme, String certSha256, String route) {

        public SavedServer {
            scheme = scheme == null ? ServerAddress.HTTP : scheme;
        }

        /** A new server with a new id. */
        public static SavedServer of(ServerAddress address) {
            return new SavedServer(UUID.randomUUID(), address.name(), address.host(), address.port(), address.scheme(),
                    null, null);
        }

        public ServerAddress address() {
            return new ServerAddress(name, host, port, scheme);
        }

        boolean sameServer(ServerAddress address) {
            return address().sameServer(address);
        }
    }

    /**
     * An account on a server: what continues a session without the password.
     *
     * @param token      {@code null} once the server no longer accepts it (a new login is needed)
     * @param lastUsedAt when the account was last logged in or continued; the list is ordered by it
     */
    public record SavedAccount(UUID serverId, String username, String token, Instant expiresAt, Instant lastUsedAt) {

        /** Whether the account can be continued without the password: it has a token that has not expired. */
        public boolean usable(Instant now) {
            return token != null && !token.isEmpty() && (expiresAt == null || expiresAt.isAfter(now));
        }

        boolean belongsTo(UUID server, String name) {
            return serverId.equals(server) && username.equalsIgnoreCase(name); // the server ignores case
        }

        /** Never print the token itself, for example in logs. */
        @Override
        public String toString() {
            return "SavedAccount[serverId=" + serverId + ", username=" + username + ", token=" + (token == null ? "none" : "***")
                    + ", expiresAt=" + expiresAt + ", lastUsedAt=" + lastUsedAt + "]";
        }
    }

    /** An account together with its server, as the account list shows it: "server · user". */
    public record Profile(SavedServer server, SavedAccount account) {

        public String username() {
            return account.username();
        }

        public ServerAddress address() {
            return server.address();
        }

        public String token() {
            return account.token();
        }

        public boolean usable() {
            return account.usable(Instant.now());
        }
    }

    /**
     * @param language {@code "system"}, {@code "en"} or {@code "ru"}
     * @param theme    {@code "system"}, {@code "light"} or {@code "dark"}
     */
    public record Settings(String language, String theme) {

        public Settings {
            language = language == null ? SYSTEM : language;
            theme = theme == null ? SYSTEM : theme;
        }

        public static Settings defaults() {
            return new Settings(SYSTEM, SYSTEM);
        }

        public Settings withLanguage(String newLanguage) {
            return new Settings(newLanguage, theme);
        }

        public Settings withTheme(String newTheme) {
            return new Settings(language, newTheme);
        }
    }

    /** {@code servers.json}. */
    record ServersFile(int version, List<SavedServer> servers) {
        ServersFile {
            servers = servers == null ? List.of() : servers.stream().filter(ServersFile::valid).toList();
        }

        private static boolean valid(SavedServer server) {
            if (server == null || server.id() == null) {
                return false;
            }
            try {
                server.address();
                return true;
            } catch (RuntimeException e) {
                return false; // edited by hand: no host, a port out of range, an unknown scheme
            }
        }
    }

    /** {@code accounts.json}. */
    record AccountsFile(int version, List<SavedAccount> accounts) {
        AccountsFile {
            accounts = accounts == null ? List.of()
                    : accounts.stream().filter(a -> a != null && a.serverId() != null && a.username() != null).toList();
        }
    }

    /** Version 1: {@code settings.json} with the recently used servers. */
    record LegacySettings(List<LegacyServer> servers) {
    }

    record LegacyServer(String name, String host, int port) {
    }

    /** Version 1: {@code session.json}. */
    record LegacySession(LegacyServer server, String username, String token, Instant expiresAt) {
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
        return read(SETTINGS, Settings.class, false).orElseGet(Settings::defaults);
    }

    public synchronized void saveSettings(Settings settings) {
        migrate(); // the servers of version 1 are still in settings.json until they are taken over
        write(SETTINGS, settings, false);
    }

    // --- servers -------------------------------------------------------------------------------

    /** The servers used, the most recently used first. */
    public synchronized List<SavedServer> servers() {
        migrate();
        return read(SERVERS, ServersFile.class, true).map(ServersFile::servers).orElse(List.of());
    }

    /**
     * Puts a server at the top of the servers used, under the name given; returns it with its id
     * (a server already known keeps its id and stored fingerprint and route).
     */
    public synchronized SavedServer rememberServer(ServerAddress address) {
        List<SavedServer> known = servers();
        SavedServer existing = known.stream().filter(server -> server.sameServer(address)).findFirst().orElse(null);
        SavedServer saved = existing == null ? SavedServer.of(address)
                : new SavedServer(existing.id(), address.name(), address.host(), address.port(), address.scheme(),
                        existing.certSha256(), existing.route());
        List<SavedServer> servers = new ArrayList<>();
        servers.add(saved);
        List<SavedAccount> accounts = rawAccounts();
        int withoutAccount = 1;
        for (SavedServer server : known) {
            if (server.id().equals(saved.id())) {
                continue;
            }
            boolean hasAccount = accounts.stream().anyMatch(account -> account.serverId().equals(server.id()));
            if (hasAccount || withoutAccount < MAX_SERVERS) {
                servers.add(server);
                withoutAccount += hasAccount ? 0 : 1;
            }
        }
        write(SERVERS, new ServersFile(FORMAT, servers), false);
        return saved;
    }

    /** Forgets a server and all its accounts (their tokens stay valid on the server until they expire). */
    public synchronized void removeServer(UUID serverId) {
        List<SavedServer> servers = new ArrayList<>(servers());
        servers.removeIf(server -> server.id().equals(serverId));
        List<SavedAccount> accounts = new ArrayList<>(rawAccounts());
        accounts.removeIf(account -> account.serverId().equals(serverId));
        write(ACCOUNTS, new AccountsFile(FORMAT, accounts), true);
        write(SERVERS, new ServersFile(FORMAT, servers), false);
    }

    // --- accounts ------------------------------------------------------------------------------

    /** The saved accounts with their servers, the most recently used first (also those that need the password again). */
    public synchronized List<Profile> accounts() {
        List<SavedServer> servers = servers();
        List<Profile> profiles = new ArrayList<>();
        for (SavedAccount account : rawAccounts()) {
            servers.stream().filter(server -> server.id().equals(account.serverId())).findFirst()
                    .ifPresent(server -> profiles.add(new Profile(server, account)));
        }
        profiles.sort(Comparator.comparing((Profile profile) -> profile.account().lastUsedAt(),
                Comparator.nullsLast(Comparator.reverseOrder())));
        return profiles;
    }

    /** The account used last, if any (it may need the password again: see {@link Profile#usable()}). */
    public Optional<Profile> lastAccount() {
        return accounts().stream().findFirst();
    }

    /** The saved accounts on one server, the most recently used first. */
    public List<Profile> accountsOn(ServerAddress address) {
        return accounts().stream().filter(profile -> profile.server().sameServer(address)).toList();
    }

    /**
     * Saves an account after a login or registration (replacing the one with the same name on
     * that server) and marks it as used now; the server is remembered too.
     */
    public synchronized Profile saveAccount(ServerAddress address, String username, String token, Instant expiresAt) {
        SavedServer server = rememberServer(address);
        SavedAccount account = new SavedAccount(server.id(), username, token, expiresAt, Instant.now());
        List<SavedAccount> accounts = new ArrayList<>(rawAccounts());
        accounts.removeIf(known -> known.belongsTo(server.id(), username));
        accounts.add(0, account);
        write(ACCOUNTS, new AccountsFile(FORMAT, accounts), true);
        return new Profile(server, account);
    }

    /** Marks an account as used now (it was continued without the password); its server moves to the top. */
    public synchronized void touch(Profile profile) {
        rememberServer(profile.address());
        replace(profile, account -> new SavedAccount(account.serverId(), account.username(), account.token(),
                account.expiresAt(), Instant.now()));
    }

    /**
     * The server no longer accepts the account's token: the account stays in the list (with its
     * name, for the next login), but without the token.
     */
    public synchronized void forgetToken(Profile profile) {
        replace(profile, account -> new SavedAccount(account.serverId(), account.username(), null, account.expiresAt(),
                account.lastUsedAt()));
    }

    /** Removes one account (logging out, or "remove" in the list); the other accounts stay. */
    public synchronized void removeAccount(Profile profile) {
        List<SavedAccount> accounts = new ArrayList<>(rawAccounts());
        if (accounts.removeIf(account -> account.belongsTo(profile.server().id(), profile.username()))) {
            write(ACCOUNTS, new AccountsFile(FORMAT, accounts), true);
        }
    }

    private void replace(Profile profile, java.util.function.UnaryOperator<SavedAccount> change) {
        List<SavedAccount> accounts = new ArrayList<>(rawAccounts());
        boolean changed = false;
        for (int i = 0; i < accounts.size(); i++) {
            if (accounts.get(i).belongsTo(profile.server().id(), profile.username())) {
                accounts.set(i, change.apply(accounts.get(i)));
                changed = true;
            }
        }
        if (changed) {
            write(ACCOUNTS, new AccountsFile(FORMAT, accounts), true);
        }
    }

    private List<SavedAccount> rawAccounts() {
        migrate();
        return read(ACCOUNTS, AccountsFile.class, true).map(AccountsFile::accounts).orElse(List.of());
    }

    // --- version 1 -----------------------------------------------------------------------------

    /** Takes over the files of version 1 once: see the class description. */
    private void migrate() {
        Path servers = directory.resolve(SERVERS);
        Path accounts = directory.resolve(ACCOUNTS);
        Path session = directory.resolve(LEGACY_SESSION);
        boolean takeServers = !Files.exists(servers);
        boolean takeSession = !Files.exists(accounts) && Files.isRegularFile(session);
        if (!takeServers && !takeSession) {
            return;
        }
        List<SavedServer> known = new ArrayList<>();
        if (!takeServers) {
            read(SERVERS, ServersFile.class, true).ifPresent(file -> known.addAll(file.servers()));
        } else {
            Optional<LegacySettings> legacy = read(SETTINGS, LegacySettings.class, false);
            if (legacy.isPresent() && legacy.get().servers() != null && !legacy.get().servers().isEmpty()) {
                for (LegacyServer old : legacy.get().servers()) {
                    ServerAddress address = legacyAddress(old);
                    if (address != null && known.stream().noneMatch(server -> server.sameServer(address))) {
                        known.add(SavedServer.of(address));
                    }
                }
                copy(SETTINGS, SETTINGS + ".bak");
            }
        }
        List<SavedAccount> taken = new ArrayList<>();
        if (takeSession) {
            Optional<LegacySession> old = read(LEGACY_SESSION, LegacySession.class, false);
            ServerAddress address = old.map(s -> legacyAddress(s.server())).orElse(null);
            if (address != null && old.get().username() != null && old.get().token() != null) {
                SavedServer server = known.stream().filter(s -> s.sameServer(address)).findFirst().orElse(null);
                if (server == null) {
                    server = SavedServer.of(address);
                    known.add(0, server);
                }
                taken.add(new SavedAccount(server.id(), old.get().username(), old.get().token(), old.get().expiresAt(),
                        Instant.now()));
            }
        }
        if (!known.isEmpty()) {
            write(SERVERS, new ServersFile(FORMAT, known), false);
        }
        if (takeSession) {
            write(ACCOUNTS, new AccountsFile(FORMAT, taken), true);
            move(LEGACY_SESSION, LEGACY_SESSION + ".bak");
        }
        log.log(System.Logger.Level.INFO, "Took over the client files of version 1 in " + directory);
    }

    private static ServerAddress legacyAddress(LegacyServer old) {
        if (old == null) {
            return null;
        }
        try {
            return new ServerAddress(old.name(), old.host(), old.port());
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    // --- files ---------------------------------------------------------------------------------

    /**
     * Reads a file; a missing one is empty. An unreadable one is empty too; with {@code keepBroken}
     * it is moved aside to {@code NAME.broken}, so that the next write does not destroy it unseen.
     */
    private <T> Optional<T> read(String name, Class<T> type, boolean keepBroken) {
        Path file = directory.resolve(name);
        if (!Files.isRegularFile(file)) {
            return Optional.empty();
        }
        try {
            return Optional.ofNullable(codec.fromJson(Files.readString(file, StandardCharsets.UTF_8), type));
        } catch (IOException | ProtocolException | RuntimeException e) {
            log.log(System.Logger.Level.WARNING, "Ignoring unreadable " + file + ": " + e);
            if (keepBroken) {
                move(name, name + ".broken");
            }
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
                // Created with its final permissions: the tokens are never readable by others.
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

    private void move(String from, String to) {
        try {
            Files.move(directory.resolve(from), directory.resolve(to), StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            log.log(System.Logger.Level.WARNING, "Could not rename " + from + " in " + directory, e);
        }
    }

    private void copy(String from, String to) {
        try {
            Files.copy(directory.resolve(from), directory.resolve(to), StandardCopyOption.REPLACE_EXISTING,
                    StandardCopyOption.COPY_ATTRIBUTES);
        } catch (IOException e) {
            log.log(System.Logger.Level.WARNING, "Could not copy " + from + " in " + directory, e);
        }
    }
}
