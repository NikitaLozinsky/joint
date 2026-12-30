package org.milk13.joint.client.jvm;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.URI;
import java.nio.channels.FileChannel;
import java.nio.channels.FileLock;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.FileSystems;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.nio.file.attribute.FileAttribute;
import java.nio.file.attribute.PosixFilePermissions;
import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.locks.ReentrantLock;
import java.util.function.Supplier;
import java.util.function.UnaryOperator;
import org.milk13.joint.client.core.ServerAddress;
import org.milk13.joint.client.core.transport.PinnedTrust;
import org.milk13.joint.client.texts.Messages;
import org.milk13.joint.protocol.JsonCodec;
import org.milk13.joint.protocol.ProtocolException;

/**
 * What a desktop or terminal client remembers between runs, in the user's configuration
 * directory (version 2 of the format, decision D10 of docs/plan):
 *
 * <ul>
 *   <li>{@code settings.json}: language, colour theme and amount of animation;</li>
 *   <li>{@code servers.json}: the servers used, each with an id, address, scheme, certificate
 *       fingerprint and route;</li>
 *   <li>{@code accounts.json}: the saved accounts, several per server possible: server id, user
 *       name, session token, its expiry and when the account was used last. With these the user
 *       switches between accounts without typing a password.</li>
 * </ul>
 *
 * <p><b>Security of the saved accounts.</b> Passwords are never stored. The tokens are stored as
 * plain text in a file that only the user's account may read (permissions {@code rw-------} on
 * Linux and macOS, in a directory with {@code rwx------} when the store creates it; on Windows
 * the file is in the user's profile). Other programs running as the same user can read it, as
 * with SSH keys or browser profiles; an operating system keyring would be stricter and is not
 * used yet. Logging out removes that one account and revokes its token on the server; a token
 * expires by itself after 30 days.
 *
 * <p><b>Several clients at once.</b> A desktop and a terminal client (or several of them) may use
 * the same directory at the same time. Every public method works under a lock: inside this
 * process a {@link ReentrantLock} per directory, between processes a file lock on {@code .lock}
 * in the directory. Under the lock the files are read again, changed and written; each file is written
 * to a temporary file of its own (created with {@code rw-------}) and moved over the old one, so
 * a reader never sees half a file and no change of another client is lost.
 *
 * <p><b>Files of version 1.</b> Before version 2 the servers were a list in {@code settings.json}
 * and there was one session in {@code session.json}. They are taken over the first time the new
 * files are read: the servers get ids, the session becomes an account. Then {@code settings.json}
 * is written again without the servers (the old file is kept as {@code settings.json.bak}), and
 * {@code session.json} is replaced by {@code session.json.bak}: the same content without the
 * token, which now lives in {@code accounts.json} only. The {@code .bak} files are not read again.
 *
 * <p>The directory is, in this order: the system property {@code joint.configDir}, the
 * environment variable {@code JOINT_CONFIG_DIR}, {@code %APPDATA%\Joint} on Windows,
 * {@code ~/Library/Application Support/Joint} on macOS, otherwise {@code $XDG_CONFIG_HOME/joint}
 * or {@code ~/.config/joint}.
 *
 * <p>Profile lists can open with defaults. Writes and trust checks require the file lock.
 * A damaged server registry blocks connections even after it is moved to {@code servers.json.broken}.
 */
public final class ClientStore {

    /** How many servers without a saved account are remembered. */
    public static final int MAX_SERVERS = 8;

    /** {@link Settings#theme()}: follow the operating system. */
    public static final String SYSTEM = "system";

    static final String SETTINGS = "settings.json";
    static final String SERVERS = "servers.json";
    static final String ACCOUNTS = "accounts.json";
    static final String LEGACY_SESSION = "session.json";
    static final String LOCK = ".lock";
    private static final int FORMAT = 2;

    /**
     * A server the user has connected to.
     *
     * @param id         stays the same when the server is renamed; accounts refer to it
     * @param scheme     {@code http} or {@code https}
     * @param certSha256 the fingerprint of the server's certificate once it is trusted (TLS,
     *                   stage 11), otherwise {@code null}
     * @param serverId   remote UUID learned over pinned TLS, absent in older registries
     * @param route      how the server is reached (direct, VPN, proxy: stage 14), {@code null} = direct
     */
    public record SavedServer(UUID id, String name, String host, int port, String scheme, String certSha256, String route,
                              String serverId) {

        public SavedServer {
            scheme = scheme == null ? ServerAddress.HTTP : scheme;
        }

        /** A new server with a new id. */
        public static SavedServer of(ServerAddress address) {
            return new SavedServer(UUID.randomUUID(), address.name(), address.host(), address.port(), address.scheme(),
                    null, null, null);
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
     * @param motion   {@code "full"} or {@code "less"} (transitions are switched off); missing in
     *                 files written before version 0.9.3, which means {@code "full"}
     */
    public record Settings(String language, String theme, String motion, Boolean subnetScan) {

        public static final String LESS_MOTION = "less";

        public Settings {
            language = language == null ? Messages.SYSTEM : language;
            theme = theme == null ? SYSTEM : theme;
            motion = LESS_MOTION.equals(motion) ? LESS_MOTION : "full";
            subnetScan = subnetScan == null ? Boolean.TRUE : subnetScan;
        }

        public Settings(String language, String theme, String motion) {
            this(language, theme, motion, null);
        }

        public Settings withSubnetScan(boolean enabled) {
            return new Settings(language, theme, motion, enabled);
        }

        public static Settings defaults() {
            return new Settings(Messages.SYSTEM, SYSTEM, null);
        }

        public Settings withLanguage(String newLanguage) {
            return new Settings(newLanguage, theme, motion, subnetScan);
        }

        public Settings withTheme(String newTheme) {
            return new Settings(language, newTheme, motion, subnetScan);
        }

        public Settings withLessMotion(boolean less) {
            return new Settings(language, theme, less ? LESS_MOTION : null, subnetScan);
        }

        public boolean lessMotion() {
            return LESS_MOTION.equals(motion);
        }
    }

    /** {@code servers.json}. */
    record ServersFile(int version, List<SavedServer> servers) {
        ServersFile {
            // Dropping a single broken row could silently remove a certificate pin.
            if (version != FORMAT || servers == null || !servers.stream().allMatch(ServersFile::valid)) {
                throw new IllegalArgumentException("Invalid server registry");
            }
            servers = List.copyOf(servers);
        }

        private static boolean valid(SavedServer server) {
            if (server == null || server.id() == null) {
                return false;
            }
            try {
                var address = server.address();
                if (address.httpUri("/").getHost() == null) return false;
                if (server.certSha256() != null) {
                    if (!address.secure()) return false;
                    new PinnedTrust(server.certSha256());
                }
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
    private final Clock clock;
    private final JsonCodec codec = new JsonCodec();
    /**
     * Inside this process, one lock per directory, shared by all stores of that directory: the
     * file lock belongs to the whole process (a second one would fail with
     * OverlappingFileLockException), so it is taken only by the outermost call holding this lock.
     */
    private static final ConcurrentMap<Path, ReentrantLock> LOCKS = new ConcurrentHashMap<>();
    private final ReentrantLock lock;

    public ClientStore(Path directory) {
        this(directory, Clock.systemUTC());
    }

    /** For tests: the clock that stamps {@link SavedAccount#lastUsedAt()}. */
    public ClientStore(Path directory, Clock clock) {
        this.directory = directory;
        this.clock = clock;
        this.lock = LOCKS.computeIfAbsent(directory.toAbsolutePath().normalize(), key -> new ReentrantLock());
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
        return locked(Settings.defaults(), this::readSettings);
    }

    public void saveSettings(Settings settings) {
        locked(() -> {
            migrate(); // the servers of version 1 are still in settings.json until they are taken over
            write(SETTINGS, settings);
            return null;
        });
    }

    // --- servers -------------------------------------------------------------------------------

    /** The servers used, the most recently used first. */
    public List<SavedServer> servers() {
        return locked(List.of(), () -> {
            migrate();
            return readServers();
        });
    }

    /**
     * Puts a server at the top of the servers used, under the name given; returns it with its id
     * (a server already known keeps its id and stored fingerprint and route).
     */
    public SavedServer rememberServer(ServerAddress address) {
        return locked(() -> {
            migrate();
            return remember(address);
        });
    }

    /** Call only after explicit confirmation. A stale prompt cannot overwrite a newer decision. */
    public SavedServer confirmFingerprint(ServerAddress address, String previous, String fingerprint) {
        if (!address.secure()) throw new IllegalArgumentException("A certificate requires HTTPS");
        String pin = new PinnedTrust(fingerprint).sha256Hex();
        return locked(() -> {
            trustedServers();
            migrate();
            var known = trustedServers();
            var current = known.stream().filter(server -> server.sameServer(address)).findFirst().orElse(null);
            if (!Objects.equals(current == null ? null : current.certSha256(), previous)) {
                throw new IllegalStateException("The saved certificate changed while awaiting confirmation");
            }
            SavedServer result = remember(address, pin, known);
            if (!trustedServers().contains(result)) throw new IllegalStateException("Could not save certificate");
            return result;
        });
    }

    /** Compare under the file lock so a late search cannot undo removal or a new trust decision. */
    SavedServer updateIdentity(SavedServer expected, String serverId, ServerAddress address) {
        return locked(() -> {
            var servers = new ArrayList<>(trustedServers());
            var updated = new SavedServer(expected.id(), expected.name(), address.host(), address.port(),
                    expected.scheme(), expected.certSha256(), expected.route(), serverId);
            if (servers.contains(updated)) return updated;
            int index = servers.indexOf(expected);
            if (index < 0 || !address.secure() || expected.certSha256() == null
                    || servers.stream().anyMatch(other -> !other.id().equals(expected.id())
                        && other.port() == address.port() && other.host().equalsIgnoreCase(address.host()))) return null;
            servers.set(index, updated);
            write(SERVERS, new ServersFile(FORMAT, servers));
            return trustedServers().contains(updated) ? updated : null;
        });
    }

    /** Match both HTTP(S) and WS(S) by authority so cleartext cannot bypass a saved pin. */
    String fingerprintFor(URI uri) {
        boolean tls = "https".equalsIgnoreCase(uri.getScheme()) || "wss".equalsIgnoreCase(uri.getScheme());
        int port = uri.getPort() == -1 ? (tls ? 443 : 80) : uri.getPort();
        if (uri.getHost() == null) throw new UncheckedIOException(new IOException("Missing server host"));
        return locked(() -> {
            for (var server : trustedServers()) {
                if (server.certSha256() != null && server.port() == port
                        && server.address().httpUri("/").getHost().equalsIgnoreCase(uri.getHost())) {
                    return server.certSha256();
                }
            }
            return null;
        });
    }

    /** Forgets a server and all its accounts (their tokens stay valid on the server until they expire). */
    public void removeServer(UUID serverId) {
        locked(() -> {
            migrate();
            List<SavedServer> servers = new ArrayList<>(readServers());
            servers.removeIf(server -> server.id().equals(serverId));
            write(SERVERS, new ServersFile(FORMAT, servers));
            writeAccounts(readAccounts(), servers);
            return null;
        });
    }

    // --- accounts ------------------------------------------------------------------------------

    /** The saved accounts with their servers, the most recently used first (also those that need the password again). */
    public List<Profile> accounts() {
        return locked(List.of(), () -> {
            migrate();
            List<SavedServer> servers = readServers();
            List<Profile> profiles = new ArrayList<>();
            for (SavedAccount account : readAccounts()) {
                servers.stream().filter(server -> server.id().equals(account.serverId())).findFirst()
                        .ifPresent(server -> profiles.add(new Profile(server, account)));
            }
            profiles.sort(Comparator.comparing((Profile profile) -> profile.account().lastUsedAt(),
                    Comparator.nullsLast(Comparator.reverseOrder())));
            return profiles;
        });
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
    public Profile saveAccount(ServerAddress address, String username, String token, Instant expiresAt) {
        return locked(() -> {
            migrate();
            SavedServer server = remember(address);
            SavedAccount account = new SavedAccount(server.id(), username, token, expiresAt, clock.instant());
            List<SavedAccount> accounts = new ArrayList<>(readAccounts());
            accounts.removeIf(known -> known.belongsTo(server.id(), username));
            accounts.add(0, account);
            writeAccounts(accounts, readServers());
            return new Profile(server, account);
        });
    }

    /** Marks an account as used now (it was continued without the password); its server moves to the top. */
    public void touch(Profile profile) {
        locked(() -> {
            migrate();
            remember(profile.address());
            replace(profile, false, account -> new SavedAccount(account.serverId(), account.username(), account.token(),
                    account.expiresAt(), clock.instant()));
            return null;
        });
    }

    /**
     * The server no longer accepts the account's token: the account stays in the list (with its
     * name, for the next login), but without the token. A newer token saved meanwhile (another
     * client logged in again) is kept.
     */
    public void forgetToken(Profile profile) {
        locked(() -> {
            migrate();
            replace(profile, true, account -> new SavedAccount(account.serverId(), account.username(), null,
                    account.expiresAt(), account.lastUsedAt()));
            return null;
        });
    }

    /**
     * Removes one account (logging out, or "remove" in the list); the other accounts stay. An
     * account that was logged in again meanwhile with a new token (another client) is kept.
     */
    public void removeAccount(Profile profile) {
        locked(() -> {
            migrate();
            List<SavedAccount> accounts = new ArrayList<>(readAccounts());
            if (accounts.removeIf(account -> same(account, profile, true))) {
                writeAccounts(accounts, readServers());
            }
            return null;
        });
    }

    // --- under the lock --------------------------------------------------------------------------

    private static boolean same(SavedAccount account, Profile profile, boolean sameToken) {
        return account.belongsTo(profile.server().id(), profile.username())
                && (!sameToken || Objects.equals(account.token(), profile.token()));
    }

    private void replace(Profile profile, boolean sameToken, UnaryOperator<SavedAccount> change) {
        List<SavedAccount> accounts = new ArrayList<>(readAccounts());
        boolean changed = false;
        for (int i = 0; i < accounts.size(); i++) {
            if (same(accounts.get(i), profile, sameToken)) {
                accounts.set(i, change.apply(accounts.get(i)));
                changed = true;
            }
        }
        if (changed) {
            writeAccounts(accounts, readServers());
        }
    }

    private SavedServer remember(ServerAddress address) {
        return remember(address, null, readServers());
    }

    private SavedServer remember(ServerAddress address, String confirmedPin, List<SavedServer> known) {
        SavedServer existing = known.stream().filter(server -> server.sameServer(address)).findFirst()
                .orElseGet(() -> SavedServer.of(address));
        SavedServer saved = new SavedServer(existing.id(), address.name(), address.host(), address.port(), address.scheme(),
                confirmedPin == null ? existing.certSha256() : confirmedPin, existing.route(),
                confirmedPin == null || confirmedPin.equals(existing.certSha256()) ? existing.serverId() : null);
        List<SavedServer> servers = new ArrayList<>();
        servers.add(saved);
        List<SavedAccount> accounts = readAccounts();
        int withoutAccount = 1;
        for (SavedServer server : known) {
            if (server.id().equals(saved.id())) {
                continue;
            }
            boolean hasAccount = accounts.stream().anyMatch(account -> account.serverId().equals(server.id()));
            if (hasAccount || server.certSha256() != null || withoutAccount < MAX_SERVERS) {
                servers.add(server);
                withoutAccount += hasAccount ? 0 : 1;
            }
        }
        write(SERVERS, new ServersFile(FORMAT, servers));
        boolean orphans = accounts.stream()
                .anyMatch(account -> servers.stream().noneMatch(server -> server.id().equals(account.serverId())));
        if (orphans) {
            writeAccounts(accounts, servers);
        }
        return saved;
    }

    /** Writes the accounts, leaving out those whose server is no longer known (their tokens would be invisible). */
    private void writeAccounts(List<SavedAccount> accounts, List<SavedServer> servers) {
        List<SavedAccount> kept = accounts.stream()
                .filter(account -> servers.stream().anyMatch(server -> server.id().equals(account.serverId()))).toList();
        write(ACCOUNTS, new AccountsFile(FORMAT, kept));
    }

    private Settings readSettings() {
        return read(SETTINGS, Settings.class, false).orElseGet(Settings::defaults);
    }

    /** Unlike the profile list, a trust decision cannot recover by forgetting unreadable data. */
    private List<SavedServer> trustedServers() {
        Path file = directory.resolve(SERVERS);
        if (Files.notExists(directory.resolve(SERVERS + ".broken"), LinkOption.NOFOLLOW_LINKS)) {
            if (Files.notExists(file, LinkOption.NOFOLLOW_LINKS)
                    && Files.notExists(directory.resolve(ACCOUNTS), LinkOption.NOFOLLOW_LINKS)) return List.of();
            if (Files.isRegularFile(file, LinkOption.NOFOLLOW_LINKS)) {
                var registry = read(SERVERS, ServersFile.class, false);
                if (registry.isPresent()) return registry.get().servers();
            }
        }
        throw new UncheckedIOException(new IOException("Restore the server registry before connecting: " + file));
    }

    private List<SavedServer> readServers() {
        return read(SERVERS, ServersFile.class, true).map(ServersFile::servers).orElse(List.of());
    }

    private List<SavedAccount> readAccounts() {
        return read(ACCOUNTS, AccountsFile.class, true).map(AccountsFile::accounts).orElse(List.of());
    }

    // --- version 1 -----------------------------------------------------------------------------

    /** Takes over the files of version 1 once: see the class description. Does nothing when there is nothing to take over. */
    private void migrate() {
        boolean takeServers = !Files.exists(directory.resolve(SERVERS));
        boolean takeSession = !Files.exists(directory.resolve(ACCOUNTS)) && Files.isRegularFile(directory.resolve(LEGACY_SESSION));
        List<ServerAddress> oldServers = new ArrayList<>();
        if (takeServers) {
            read(SETTINGS, LegacySettings.class, false).map(LegacySettings::servers).ifPresent(list -> list.stream()
                    .map(ClientStore::legacyAddress).filter(Objects::nonNull).forEach(oldServers::add));
        }
        if (oldServers.isEmpty() && !takeSession) {
            return;
        }
        List<SavedServer> known = new ArrayList<>(takeServers ? List.of() : readServers());
        for (ServerAddress address : oldServers) {
            if (known.stream().noneMatch(server -> server.sameServer(address))) {
                known.add(SavedServer.of(address));
            }
        }
        List<SavedAccount> taken = new ArrayList<>();
        Optional<LegacySession> session = takeSession ? read(LEGACY_SESSION, LegacySession.class, false) : Optional.empty();
        ServerAddress sessionServer = session.map(old -> legacyAddress(old.server())).orElse(null);
        if (sessionServer != null && session.get().username() != null && session.get().token() != null) {
            SavedServer server = known.stream().filter(s -> s.sameServer(sessionServer)).findFirst().orElse(null);
            if (server == null) {
                server = SavedServer.of(sessionServer);
                known.add(0, server);
            }
            taken.add(new SavedAccount(server.id(), session.get().username(), session.get().token(), session.get().expiresAt(),
                    clock.instant()));
        }
        if (!known.isEmpty()) {
            write(SERVERS, new ServersFile(FORMAT, known));
        }
        if (!oldServers.isEmpty()) {
            // The servers live in servers.json now: settings.json without them, the old one kept aside.
            copy(SETTINGS, SETTINGS + ".bak");
            write(SETTINGS, readSettings());
        }
        if (takeSession) {
            writeAccounts(taken, known);
            // The token lives in accounts.json only; the old file is kept without it.
            session.ifPresent(old -> write(LEGACY_SESSION + ".bak",
                    new LegacySession(old.server(), old.username(), null, old.expiresAt())));
            delete(LEGACY_SESSION);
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

    // --- locks and files -------------------------------------------------------------------------

    /**
     * Runs a public operation under the lock of this process and, for the outermost call, the file
     * lock shared with other processes. Without the directory (nothing saved yet) a read needs no
     * file lock and creates nothing; a write creates the directory first.
     */
    private <T> T locked(Supplier<T> operation) {
        return locked(null, operation);
    }

    // Even listing accounts may migrate old files. Never execute the operation without the lock.
    private <T> T locked(T readFallback, Supplier<T> operation) {
        lock.lock();
        FileChannel channel = null;
        FileLock fileLock = null;
        try {
            if (lock.getHoldCount() == 1) {
                if (readFallback != null && Files.notExists(directory)) return readFallback;
                try {
                    createDirectory();
                    channel = FileChannel.open(directory.resolve(LOCK), StandardOpenOption.CREATE, StandardOpenOption.WRITE);
                    fileLock = channel.lock();
                } catch (IOException | RuntimeException e) {
                    if (readFallback == null) throw new UncheckedIOException(new IOException("Cannot lock server registry", e));
                    log.log(System.Logger.Level.WARNING, "Cannot lock " + directory, e);
                    return readFallback;
                }
            }
            return operation.get();
        } finally {
            try {
                if (fileLock != null) {
                    fileLock.release();
                }
                if (channel != null) {
                    channel.close();
                }
            } catch (IOException e) {
                log.log(System.Logger.Level.WARNING, "Could not release the file lock in " + directory, e);
            } finally {
                lock.unlock();
            }
        }
    }

    /** Creates the directory, readable by its owner only on POSIX systems. */
    private void createDirectory() throws IOException {
        if (Files.isDirectory(directory)) {
            return;
        }
        if (posix()) {
            Files.createDirectories(directory, PosixFilePermissions.asFileAttribute(PosixFilePermissions.fromString("rwx------")));
        } else {
            Files.createDirectories(directory);
        }
    }

    private static boolean posix() {
        return FileSystems.getDefault().supportedFileAttributeViews().contains("posix");
    }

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
            return Optional.of(codec.fromJson(Files.readString(file, StandardCharsets.UTF_8), type));
        } catch (IOException | ProtocolException | RuntimeException e) {
            log.log(System.Logger.Level.WARNING, "Ignoring unreadable " + file + ": " + e);
            if (keepBroken) {
                move(name, name + ".broken");
            }
            return Optional.empty();
        }
    }

    /**
     * Writes a temporary file of its own ({@code rw-------} from the start) and moves it over the
     * old one, so that a crash never leaves half a file and no other writer's file is touched.
     */
    private void write(String name, Object value) {
        Path temporary = null;
        try {
            createDirectory();
            Path target = directory.resolve(name);
            FileAttribute<?>[] ownerOnly = posix()
                    ? new FileAttribute<?>[] {PosixFilePermissions.asFileAttribute(PosixFilePermissions.fromString("rw-------"))}
                    : new FileAttribute<?>[0];
            temporary = Files.createTempFile(directory, name + ".", ".tmp", ownerOnly);
            Files.writeString(temporary, codec.toJson(value), StandardCharsets.UTF_8);
            try {
                Files.move(temporary, target, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(temporary, target, StandardCopyOption.REPLACE_EXISTING);
            }
            temporary = null;
        } catch (IOException | RuntimeException e) {
            log.log(System.Logger.Level.WARNING, "Could not save " + name + " in " + directory, e);
        } finally {
            if (temporary != null) {
                try {
                    Files.deleteIfExists(temporary);
                } catch (IOException e) {
                    log.log(System.Logger.Level.WARNING, "Could not delete " + temporary, e);
                }
            }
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

    private void delete(String name) {
        try {
            Files.deleteIfExists(directory.resolve(name));
        } catch (IOException e) {
            log.log(System.Logger.Level.WARNING, "Could not delete " + name + " in " + directory, e);
        }
    }
}
