package org.milk13.joint.client.tui;

import java.io.IOException;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import org.milk13.joint.client.core.ApiException;
import org.milk13.joint.client.core.AuthClient;
import org.milk13.joint.client.core.Disconnect;
import org.milk13.joint.client.core.Messenger;
import org.milk13.joint.client.core.Messenger.Conversation;
import org.milk13.joint.client.core.Messenger.Delivery;
import org.milk13.joint.client.core.Messenger.Line;
import org.milk13.joint.client.core.Messenger.State;
import org.milk13.joint.client.core.ProbeResult.Decision;
import org.milk13.joint.client.core.ServerAddress;
import org.milk13.joint.client.core.ServerDiscovery;
import org.milk13.joint.client.jvm.ClientStore.Profile;
import org.milk13.joint.client.jvm.ClientStore.SavedServer;
import org.milk13.joint.client.jvm.ClientStore;
import org.milk13.joint.client.jvm.ClientTransports;
import org.milk13.joint.client.jvm.ServerFollower;
import org.milk13.joint.client.jvm.ServerTrustCheck;
import org.milk13.joint.client.okhttp.OkHttpTransport;
import org.milk13.joint.client.texts.Messages;
import org.milk13.joint.protocol.ChatKinds;
import org.milk13.joint.protocol.Fingerprints;
import org.milk13.joint.protocol.ProtocolConstants;
import org.milk13.joint.protocol.Roles;
import org.milk13.joint.protocol.api.AuthResponse;
import org.milk13.joint.protocol.api.ChatSummary;
import org.milk13.joint.protocol.api.UserSummary;

/**
 * The terminal client in line mode: everything is typed and printed line by line, so it works
 * in any terminal, through a pipe, in scripts and with a screen reader. Messages of the chat
 * that is open are printed as they arrive; commands start with a slash ({@code /help}).
 *
 * <p>The state (chat list, messages, connection, reconnecting) is kept by {@link Messenger};
 * this class only prints its changes and passes on what the user types.
 */
final class PlainClient {

    /** How a chat session ended. */
    private enum Outcome { QUIT, LOG_IN_AGAIN, SWITCH }

    private record Session(Profile profile) {

        ServerAddress server() {
            return profile.address();
        }
    }

    private static final Duration DISCOVERY_TIMEOUT = Duration.ofSeconds(3);
    /** How many messages are printed when a chat is opened, and per {@code /older}. */
    private static final int SCREENFUL = 20;
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm");
    private static final DateTimeFormatter DAY_AND_TIME = DateTimeFormatter.ofPattern("dd.MM HH:mm");

    private final Terminal terminal;
    private final ClientStore store;
    private final OkHttpTransport transport;
    private volatile Messages m;

    /** Guards the fields below: they are used by the input thread and by the messenger's thread. */
    private final Object lock = new Object();
    private Messenger messenger;
    private Long currentChat;
    /** The current chat was chosen, but its heading and newest messages are not printed yet. */
    private boolean headingPending;
    private boolean olderPending;
    /** Ids of the oldest and newest message of the current chat that have been printed. */
    private long shownFrom;
    private long shownUpTo;
    /** Other chats: the id of the newest message the user has been told about. */
    private final Map<Long, Long> announced = new HashMap<>();
    /** Whether the chat list of this session has arrived: chats that appear later are announced as new. */
    private boolean firstListSeen;
    /** The user has asked for a new chat and is waiting for it. */
    private boolean creating;
    /** The list printed by the last {@code /chats}, for {@code /open NUMBER}. */
    private List<Long> numbered = List.of();
    /** Whether "disconnected" has been printed for the current outage (the retries stay quiet). */
    private boolean outageAnnounced;
    /** The role the user has been told about; a different one later is announced. */
    private String knownRole;
    /** The list printed by the last {@code /accounts}, for {@code /switch NUMBER}. */
    private List<Profile> numberedAccounts = List.of();
    /** The account chosen with {@code /switch} (input thread only). */
    private Profile switchTo;

    PlainClient(Terminal terminal, ClientStore store, Messages messages) {
        this.terminal = terminal;
        this.store = store;
        this.transport = ClientTransports.create(store);
        this.m = messages;
    }

    void run(ServerAddress givenServer) throws IOException, InterruptedException {
        try (transport) {
            terminal.println(Logo.PLAIN);
            terminal.println(m.get("tui.welcome"));
            Session session = savedSession(givenServer);
            ServerAddress server = session != null ? session.server() : null;
            while (true) {
                if (session == null) {
                    if (server == null) {
                        server = chooseServer(givenServer);
                        if (server == null) {
                            return;
                        }
                    }
                    session = logIn(server);
                    if (session == null) {
                        return;
                    }
                }
                Outcome outcome = chat(session);
                if (outcome == Outcome.QUIT) {
                    return;
                }
                server = messenger.server();
                session = null;
                if (outcome == Outcome.SWITCH && switchTo != null) {
                    Profile next = switchTo;
                    switchTo = null;
                    server = next.address();
                    if (next.usable()) {
                        store.touch(next);
                        session = new Session(next);
                    } else {
                        terminal.println("! " + m.get("login.sessionEnded"));
                    }
                }
            }
        }
    }

    // --- session and server ----------------------------------------------------------------------

    /**
     * The account used last that can be continued without the password (on the server asked
     * for, if one was given); {@code null} if there is none. More saved accounts are mentioned.
     */
    private Session savedSession(ServerAddress givenServer) {
        List<Profile> accounts = givenServer == null ? store.accounts() : store.accountsOn(givenServer);
        Profile usable = accounts.stream().filter(Profile::usable).findFirst().orElse(null);
        if (usable == null) {
            return null;
        }
        store.touch(usable);
        terminal.println(m.get("tui.resuming", usable.username(), usable.address()));
        if (store.accounts().size() > 1) {
            terminal.println(m.get("tui.savedAccounts", store.accounts().size()));
        }
        return new Session(usable);
    }

    /** Lets the user pick a server; {@code null} at end of input. */
    private ServerAddress chooseServer(ServerAddress givenServer) throws IOException, InterruptedException {
        if (givenServer != null) {
            ServerAddress checked = check(givenServer);
            if (checked != null) {
                return checked;
            }
        }
        while (true) {
            terminal.println(m.get("tui.searching", DISCOVERY_TIMEOUT.toSeconds()));
            List<ServerAddress> servers = new ArrayList<>();
            try {
                ServerDiscovery.Result result = new ServerDiscovery().search(DISCOVERY_TIMEOUT, store.settings().subnetScan(), false, ignored -> { });
                servers.addAll(result.servers().stream().map(org.milk13.joint.client.core.DiscoveredServer::address).collect(java.util.stream.Collectors.toList()));
                if (servers.isEmpty()) {
                    terminal.println(m.get("tui.noServerFound"));
                    terminal.println(result.describe().stripTrailing().indent(2).stripTrailing());
                }
            } catch (IOException e) {
                terminal.println("! " + m.get("tui.discoveryFailed", describe(e)));
            }
            int discovered = servers.size();
            for (SavedServer recent : store.servers()) {
                boolean listed = servers.stream().anyMatch(known -> known.sameServer(recent.address()));
                if (!listed) {
                    servers.add(recent.address());
                }
            }
            for (int i = 0; i < servers.size(); i++) {
                terminal.println("  " + (i + 1) + ") " + servers.get(i)
                        + (i >= discovered ? "  " + m.get("tui.usedBefore") : ""));
            }
            terminal.println("  s) " + m.get("tui.searchAgain"));
            terminal.println("  m) " + m.get("tui.enterAddress"));

            String choice = terminal.readLine(m.get("tui.choice") + " ");
            if (choice == null) {
                return null;
            }
            choice = choice.strip();
            ServerAddress chosen = null;
            String rawManual = null;
            if (choice.equalsIgnoreCase("s")) {
                continue;
            }
            if (choice.equalsIgnoreCase("m")) {
                String address = terminal.readLine(m.get("tui.address") + " ");
                if (address == null) {
                    return null;
                }
                try {
                    rawManual = address.strip();
                    chosen = ServerAddress.parse(rawManual);
                } catch (IllegalArgumentException e) {
                    terminal.println("! " + m.get("server.badAddress", address.strip()));
                    continue;
                }
            } else {
                try {
                    int number = Integer.parseInt(choice);
                    if (number >= 1 && number <= servers.size()) {
                        chosen = servers.get(number - 1);
                    }
                } catch (NumberFormatException e) {
                    // handled below
                }
            }
            if (chosen == null) {
                terminal.println("! " + m.get("tui.unknownChoice", choice));
                continue;
            }
            ServerAddress checked = rawManual != null ? check(rawManual, chosen) : check(chosen);
            if (checked != null) {
                return checked;
            }
        }
    }

    /**
     * Probes the address per C6 and runs the interactive trust confirmation when needed.
     * Returns the confirmed address with the server's own name, or {@code null} when blocked,
     * unreachable, or cancelled.
     */
    private ServerAddress check(ServerAddress server) throws IOException, InterruptedException {
        return confirmTrust(ServerTrustCheck.evaluate(store, server), server.authority());
    }

    private ServerAddress check(String rawInput, ServerAddress parsed) throws IOException, InterruptedException {
        return confirmTrust(ServerTrustCheck.evaluate(store, rawInput), parsed.authority());
    }

    private ServerAddress confirmTrust(ServerTrustCheck.Evaluation eval, String authority) throws IOException {
        if (eval.decision() == Decision.UNREACHABLE) {
            String failure = eval.probe().failure();
            if (ApiException.class.getSimpleName().equals(failure)) {
                terminal.println("! " + m.get("server.notJoint", authority));
            } else {
                terminal.println("! " + m.get("server.unreachable", authority, failure == null ? "" : failure));
            }
            return null;
        }
        if (eval.protocolMismatch()) {
            terminal.println("! " + m.get("server.version", authority, eval.probe().info().protocolVersion(),
                    ProtocolConstants.PROTOCOL_VERSION));
            return null;
        }
        if (eval.blocked()) {
            terminal.println("! " + m.get("trust.downgrade.title"));
            terminal.println("! " + m.get("trust.downgrade.body", eval.resolved().authority()));
            return null;
        }
        if (!eval.requiresPrompt()) {
            return eval.resolved();
        }
        Decision decision = eval.decision();
        String target = eval.resolved().authority();
        String titleKey = switch (decision) {
            case CONFIRM_CERTIFICATE, TRUSTED -> "trust.confirm.title";
            case TLS_AVAILABLE -> "trust.tlsAvailable.title";
            case CERTIFICATE_CHANGED -> "trust.changed.title";
            case CONFIRM_HTTP -> "trust.http.title";
            case DOWNGRADE -> "trust.downgrade.title";
            case UNREACHABLE -> "trust.confirm.title";
        };
        String bodyKey = switch (decision) {
            case CONFIRM_CERTIFICATE, TRUSTED -> "trust.confirm.body";
            case TLS_AVAILABLE -> "trust.tlsAvailable.body";
            case CERTIFICATE_CHANGED -> "trust.changed.body";
            case CONFIRM_HTTP -> "trust.http.body";
            case DOWNGRADE -> "trust.downgrade.body";
            case UNREACHABLE -> "trust.confirm.body";
        };
        terminal.println(m.get(titleKey));
        terminal.println(m.get(bodyKey, target));
        if (decision == Decision.CERTIFICATE_CHANGED && eval.savedFingerprint() != null) {
            terminal.println("  " + m.get("trust.fingerprint.previous") + ": " + Fingerprints.display(eval.savedFingerprint()));
        }
        if (eval.probe().certSha256() != null) {
            terminal.println("  " + m.get("trust.fingerprint.current") + ": " + Fingerprints.display(eval.probe().certSha256()));
        }
        if (eval.expired()) {
            terminal.println("! " + m.get("trust.expired", eval.expiredDateUtc()));
        }
        boolean requireTrustWord = decision == Decision.CERTIFICATE_CHANGED;
        String prompt = m.get(requireTrustWord ? "trust.prompt.changed" : "trust.prompt.yesNo");
        String answer = terminal.readLine(prompt + " ");
        if (answer == null) {
            terminal.println(m.get("trust.cancelled"));
            return null;
        }
        String normalized = answer.strip().toLowerCase(java.util.Locale.ROOT);
        boolean accepted = requireTrustWord
                ? normalized.equals("trust") || normalized.equals(m.get("trust.answer.trust").toLowerCase(java.util.Locale.ROOT))
                : normalized.equals("yes") || normalized.equals("y")
                        || normalized.equals(m.get("trust.answer.yes").toLowerCase(java.util.Locale.ROOT));
        if (!accepted) {
            terminal.println(m.get("trust.cancelled"));
            return null;
        }
        return ServerTrustCheck.accept(store, eval);
    }

    /** Registers or logs in and saves the session; returns {@code null} at end of input. */
    private Session logIn(ServerAddress server) throws IOException, InterruptedException {
        AuthClient auth = new AuthClient(transport, server);
        terminal.println(m.get("tui.server", server));
        while (true) {
            String action = terminal.readLine(m.get("tui.loginOrRegister") + " ");
            if (action == null) {
                return null;
            }
            action = action.strip().toLowerCase();
            boolean register = action.equals("r") || action.equals("р");
            if (!register && !action.equals("l") && !action.equals("в")) {
                terminal.println("! " + m.get("tui.typeLOrR"));
                continue;
            }
            String username = terminal.readLine(m.get("login.username") + ": ");
            String password = username == null ? null : terminal.readPassword(m.get("login.password") + ": ", m.get("tui.passwordVisible"));
            if (password == null) {
                return null;
            }
            try {
                AuthResponse response = register
                        ? auth.register(username.strip(), password)
                        : auth.login(username.strip(), password);
                return new Session(store.saveAccount(server, response.username(), response.token(), response.expiresAt()));
            } catch (ApiException e) {
                terminal.println("! " + m.error(e));
            } catch (IOException e) {
                terminal.println("! " + m.get("server.unreachable", server.authority(), describe(e)));
            }
        }
    }

    // --- chatting ----------------------------------------------------------------------------------

    private Outcome chat(Session session) throws IOException, InterruptedException {
        Profile profile = session.profile();
        Messenger current = ServerFollower.messenger(store, transport, profile, new Events());
        synchronized (lock) {
            messenger = current;
            currentChat = null;
            headingPending = false;
            olderPending = false;
            announced.clear();
            firstListSeen = false;
            creating = false;
            numbered = List.of();
            outageAnnounced = false;
            knownRole = null;
        }
        terminal.println(m.get("tui.connecting", session.server()));
        if (!session.server().secure()) {
            terminal.println("! " + m.get("trust.badge.http"));
        }
        current.start();
        boolean loggedOut = false;
        try {
            String line;
            while ((line = terminal.readLine("")) != null) {
                if (current.state() == State.SIGNED_OUT) {
                    store.forgetToken(profile);
                    return Outcome.LOG_IN_AGAIN;
                }
                String text = line.strip();
                if (text.isEmpty()) {
                    continue;
                }
                if (!text.startsWith("/")) {
                    send(current, line);
                } else if (text.equals("/quit") || text.equals("/q")) {
                    return Outcome.QUIT;
                } else if (text.equals("/logout")) {
                    waitFor(current.logout());
                    loggedOut = true;
                    store.removeAccount(profile);
                    terminal.println(m.get("tui.loggedOut"));
                    return Outcome.LOG_IN_AGAIN;
                } else if (text.equals("/accounts")) {
                    printAccounts(profile);
                } else if (text.equals("/switch") || text.startsWith("/switch ")) {
                    if (chooseAccount(text.substring("/switch".length()).strip())) {
                        return Outcome.SWITCH;
                    }
                } else {
                    command(current, text);
                }
            }
            return Outcome.QUIT;
        } finally {
            if (!loggedOut) {
                current.closeAndWait(3_000);
            }
        }
    }

    /** {@code /accounts}: the saved accounts, numbered for {@code /switch}. */
    private void printAccounts(Profile current) {
        List<Profile> accounts = store.accounts();
        numberedAccounts = accounts;
        terminal.println(m.get("tui.accountsTitle"));
        for (int i = 0; i < accounts.size(); i++) {
            Profile account = accounts.get(i);
            boolean isCurrent = account.server().id().equals(current.server().id())
                    && account.username().equalsIgnoreCase(current.username());
            terminal.println("  " + (i + 1) + ") " + m.get("accounts.row", account.server().name(), account.username())
                    + "  " + account.address().typed()
                    + (isCurrent ? "  " + m.get("tui.currentAccount") : "")
                    + (account.usable() ? "" : "  (" + m.get("accounts.needsPassword") + ")"));
        }
    }

    /** {@code /switch NUMBER}: remembers the account to change to; false (after saying why) if there is none. */
    private boolean chooseAccount(String argument) {
        List<Profile> accounts = numberedAccounts.isEmpty() ? store.accounts() : numberedAccounts;
        int number;
        try {
            number = Integer.parseInt(argument);
        } catch (NumberFormatException e) {
            terminal.println("! " + m.get("tui.usage", "/switch NUMBER"));
            return false;
        }
        if (number < 1 || number > accounts.size()) {
            terminal.println("! " + m.get("tui.noSuchAccount", argument));
            return false;
        }
        switchTo = accounts.get(number - 1);
        terminal.println(m.get("tui.switching", switchTo.username(), switchTo.address()));
        return true;
    }

    private void send(Messenger current, String text) {
        Long chat;
        synchronized (lock) {
            chat = currentChat;
        }
        if (chat == null) {
            terminal.println(m.get("tui.chatsHint"));
        } else if (current.state() != State.ONLINE) {
            terminal.println("! " + m.get("tui.notConnected"));
        } else if (!Roles.canWriteTo(current.role(), current.chat(chat).map(ChatSummary::kind).orElse(null))) {
            // The server would refuse it as well; this only saves the round trip.
            terminal.println("! " + m.get("tui.guestReadOnly"));
        } else {
            current.send(chat, text);
        }
    }

    /** Whether the user's role allows starting chats; prints the explanation for a guest. */
    private boolean mayStartChats(Messenger current) {
        if (Roles.canStartChats(current.role())) {
            return true;
        }
        terminal.println("! " + m.get("tui.guestNoChats"));
        return false;
    }

    private void command(Messenger current, String text) throws InterruptedException {
        String[] parts = text.split("\\s+", 2);
        String name = parts[0];
        String argument = parts.length > 1 ? parts[1].strip() : "";
        switch (name) {
            case "/help", "/h", "/?" -> terminal.println(m.get("tui.help"));
            case "/chats", "/c" -> printChats(current);
            case "/open", "/o" -> open(current, argument);
            case "/dm" -> {
                if (argument.isEmpty()) {
                    terminal.println("! " + m.get("tui.usage", "/dm " + m.get("tui.arg.user")));
                } else if (current.chats().stream().anyMatch(chat -> argument.equalsIgnoreCase(chat.peer()))
                        || mayStartChats(current)) {
                    // (A guest may open a dialog that someone has started with them.)
                    startCreating();
                    openWhenReady(current, current.openDirect(argument));
                }
            }
            case "/group", "/g" -> {
                List<String> words = words(argument);
                if (words.isEmpty()) {
                    terminal.println("! " + m.get("tui.usage", "/group " + m.get("tui.arg.group")));
                } else if (mayStartChats(current)) {
                    startCreating();
                    openWhenReady(current, current.createGroup(words.get(0), words.subList(1, words.size())));
                }
            }
            case "/rename", "/remove", "/owner", "/leave" -> {
                Long id;
                synchronized (lock) { id = currentChat; }
                var chat = id == null ? null : current.chat(id).orElse(null);
                String result = waitFor(GroupCommands.run(current, chat, name, Words.split(argument), m));
                if (result != null) terminal.println(result);
            }
            case "/add" -> addMember(current, argument);
            case "/users", "/u" -> {
                if (mayStartChats(current)) {
                    printUsers(current, argument);
                }
            }
            case "/role" -> changeRole(current, argument);
            case "/whoami" -> {
                terminal.println(m.get("tui.whoami", current.username(), current.server(),
                        roleName(current.role())));
                String fp = current.server().secure()
                        ? ServerTrustCheck.savedFingerprint(store, current.server())
                        : null;
                terminal.println(m.get("trust.settings.title") + ": "
                        + (fp != null ? Fingerprints.display(fp) : m.get("trust.settings.none")));
            }
            case "/older" -> older(current);
            case "/reconnect" -> current.reconnectNow();
            case "/lang" -> language(argument);
            default -> terminal.println("! " + m.get("tui.unknownCommand", name));
        }
    }

    private void printChats(Messenger current) {
        List<ChatSummary> chats = current.chats();
        synchronized (lock) {
            numbered = chats.stream().map(ChatSummary::id).toList();
            if (chats.isEmpty()) {
                terminal.println(m.get("tui.noChats"));
                return;
            }
            terminal.println(m.get("tui.chats"));
            for (int i = 0; i < chats.size(); i++) {
                ChatSummary chat = chats.get(i);
                String marker = currentChat != null && currentChat == chat.id() ? "*" : " ";
                String unread = chat.unreadCount() > 0 ? "  [" + m.plural("unread", chat.unreadCount()) + "]" : "";
                String last = chat.lastMessage() == null ? ""
                        : "  " + chat.lastMessage().author() + ": " + shorten(chat.lastMessage().text(), 40);
                terminal.println(String.format("%s%2d) %s%s%s", marker, i + 1, label(chat), unread, last));
            }
            terminal.println(m.get("tui.chatsHint"));
        }
    }

    /** The user is opening or creating a chat: it is opened when it arrives, not announced as "new". */
    private void startCreating() {
        synchronized (lock) {
            creating = true;
        }
    }

    /** {@code /open}: by the number in the last {@code /chats} list, or by the chat's name. */
    private void open(Messenger current, String argument) {
        if (argument.isEmpty()) {
            terminal.println("! " + m.get("tui.usage", "/open " + m.get("tui.arg.chat")));
            return;
        }
        synchronized (lock) {
            ChatSummary target = null;
            try {
                int number = Integer.parseInt(argument);
                List<ChatSummary> chats = current.chats();
                if (number >= 1 && numbered.isEmpty() && number <= chats.size()) {
                    target = chats.get(number - 1);
                } else if (number >= 1 && number <= numbered.size()) {
                    target = current.chat(numbered.get(number - 1)).orElse(null);
                }
            } catch (NumberFormatException e) {
                String wanted = argument.startsWith("#") || argument.startsWith("@") ? argument.substring(1) : argument;
                for (ChatSummary chat : current.chats()) {
                    if (chat.title() != null && chat.title().equalsIgnoreCase(wanted)) {
                        target = chat;
                        break;
                    }
                }
            }
            if (target == null) {
                terminal.println("! " + m.get("tui.noSuchChat", argument));
            } else {
                select(current, target.id());
                if (current.state() != State.ONLINE) {
                    terminal.println(m.get("tui.openWhenOnline"));
                }
            }
        }
    }

    /** Waits for a chat that is being opened or created on the server, then makes it the current chat. */
    private void openWhenReady(Messenger current, CompletableFuture<ChatSummary> request) throws InterruptedException {
        ChatSummary chat = waitFor(request);
        synchronized (lock) {
            creating = false;
            if (chat != null) {
                select(current, chat.id());
            }
        }
    }

    private void addMember(Messenger current, String username) throws InterruptedException {
        Long chat;
        synchronized (lock) {
            chat = currentChat;
        }
        if (username.isEmpty() || chat == null) {
            terminal.println("! " + m.get("tui.usage", "/add " + m.get("tui.arg.user")));
            return;
        }
        ChatSummary updated = waitFor(current.addMember(chat, username));
        if (updated != null) {
            terminal.println(m.get("tui.memberAdded", username, label(updated), String.join(", ", updated.members())));
        }
    }

    private void printUsers(Messenger current, String query) throws InterruptedException {
        List<UserSummary> users = waitFor(current.users(query));
        if (users == null) {
            return;
        }
        if (users.isEmpty()) {
            terminal.println(m.get("tui.noUsers"));
            return;
        }
        terminal.println(m.get("tui.users"));
        StringBuilder names = new StringBuilder();
        for (UserSummary user : users) {
            names.append(names.length() == 0 ? "  " : ", ").append(user.username());
            // Most users are members: only the other roles are written out.
            if (!Roles.MEMBER.equals(user.role())) {
                names.append(" (").append(roleName(user.role())).append(")");
            }
        }
        terminal.println(names.toString());
        terminal.println(m.get("tui.usersHint"));
        if (Roles.isStaff(current.role())) {
            terminal.println(m.get("tui.usersHintStaff"));
        }
    }

    /** {@code /role USER ROLE}: the role is given by its name in the protocol or in the current language. */
    private void changeRole(Messenger current, String argument) throws InterruptedException {
        List<String> words = words(argument);
        if (words.size() != 2) {
            terminal.println("! " + m.get("tui.usage", "/role " + m.get("tui.arg.role")));
            return;
        }
        String role = null;
        for (String known : Roles.ALL) {
            if (known.equalsIgnoreCase(words.get(1)) || roleName(known).equalsIgnoreCase(words.get(1))) {
                role = known;
            }
        }
        if (role == null) {
            terminal.println("! " + m.get("tui.unknownRole", words.get(1)));
            return;
        }
        UserSummary changed = waitFor(current.setRole(words.get(0), role));
        if (changed != null) {
            terminal.println(m.get("tui.roleSet", changed.username(), roleName(changed.role())));
        }
    }

    /** The name of a role in the current language. */
    private String roleName(String role) {
        return role != null && m.has("role." + role) ? m.get("role." + role) : String.valueOf(role);
    }

    private void older(Messenger current) {
        synchronized (lock) {
            if (currentChat == null || headingPending) {
                terminal.println("! " + m.get("tui.notConnected"));
                return;
            }
            Conversation conversation = current.conversation(currentChat);
            if (!printEarlier(conversation)) {
                if (conversation.hasOlder()) {
                    olderPending = true;
                    current.loadOlder(currentChat);
                } else {
                    terminal.println(m.get("tui.noOlder"));
                }
            }
        }
    }

    private void language(String choice) {
        if (!choice.equals("en") && !choice.equals("ru")) {
            terminal.println("! " + m.get("tui.usage", "/lang en|ru"));
            return;
        }
        store.saveSettings(store.settings().withLanguage(choice));
        m = Messages.forChoice(choice);
        terminal.println(m.get("tui.languageChanged"));
    }

    /** Waits for the answer of a request; prints why it failed and returns {@code null} then. */
    private <T> T waitFor(CompletableFuture<T> request) throws InterruptedException {
        try {
            return request.get(15, TimeUnit.SECONDS);
        } catch (ExecutionException e) {
            terminal.println("! " + m.error(e.getCause()));
        } catch (TimeoutException e) {
            terminal.println("! " + m.get("error.offline"));
        }
        return null;
    }

    // --- printing the current chat (call with the lock held) -------------------------------------

    /** Makes a chat the current one; its heading and newest messages are printed when they are loaded. */
    private void select(Messenger current, long chatId) {
        currentChat = chatId;
        headingPending = true;
        olderPending = false;
        current.openChat(chatId);
    }

    private void printCurrentChat(Messenger current) {
        Conversation conversation = current.conversation(currentChat);
        if (headingPending) {
            if (!conversation.loaded()) {
                return;
            }
            headingPending = false;
            ChatSummary chat = current.chat(currentChat).orElse(null);
            terminal.println("--- " + (chat == null ? "" : label(chat) + "  " + describeMembers(chat)) + " ---");
            List<Line> delivered = delivered(conversation);
            List<Line> newest = delivered.subList(Math.max(0, delivered.size() - SCREENFUL), delivered.size());
            if (delivered.size() > newest.size() || conversation.hasOlder()) {
                terminal.println(m.get("tui.olderHint"));
            }
            newest.forEach(line -> terminal.println(format(line)));
            shownFrom = newest.isEmpty() ? Long.MAX_VALUE : newest.get(0).messageId();
            shownUpTo = delivered.isEmpty() ? 0 : delivered.get(delivered.size() - 1).messageId();
            if (delivered.isEmpty()) {
                terminal.println(m.get("tui.emptyChat"));
            }
        } else {
            if (olderPending) {
                olderPending = false;
                if (!printEarlier(conversation)) {
                    terminal.println(m.get("tui.noOlder"));
                }
            }
            for (Line line : delivered(conversation)) {
                if (line.messageId() > shownUpTo) {
                    terminal.println(format(line));
                    shownUpTo = line.messageId();
                }
            }
        }
        for (Line line : conversation.lines()) {
            if (line.delivery() == Delivery.FAILED) {
                terminal.println("! " + m.get("tui.notSent", shorten(line.text(), 40),
                        m.error(line.failureCode(), line.failureMessage())));
                current.dismiss(line.localId());
            }
        }
    }

    /** Prints the loaded messages just before the oldest printed one; {@code false} if there are none. */
    private boolean printEarlier(Conversation conversation) {
        List<Line> earlier = new ArrayList<>();
        for (Line line : delivered(conversation)) {
            if (line.messageId() < shownFrom) {
                earlier.add(line);
            }
        }
        if (earlier.isEmpty()) {
            return false;
        }
        List<Line> page = earlier.subList(Math.max(0, earlier.size() - SCREENFUL), earlier.size());
        terminal.println(m.get("tui.earlier"));
        page.forEach(line -> terminal.println(format(line)));
        terminal.println(m.get("tui.earlierEnd"));
        shownFrom = page.get(0).messageId();
        return true;
    }

    private static List<Line> delivered(Conversation conversation) {
        List<Line> delivered = new ArrayList<>();
        for (Line line : conversation.lines()) {
            if (line.delivery() == Delivery.DELIVERED) {
                delivered.add(line);
            }
        }
        return delivered;
    }

    // --- events of the messenger (its background thread) -------------------------------------------

    private final class Events implements Messenger.Listener {

        @Override
        public void onStateChanged(State state, Disconnect problem) {
            synchronized (lock) {
                Messenger current = messenger;
                switch (state) {
                    case ONLINE -> {
                        outageAnnounced = false;
                        terminal.println(m.get("tui.connected", current.username(), current.server(),
                                roleName(current.role())));
                    }
                    case OFFLINE -> {
                        // Printed once per outage; the automatic retries that fail stay quiet.
                        if (!outageAnnounced) {
                            outageAnnounced = true;
                            terminal.println("! " + m.get("tui.disconnected", m.problem(problem)));
                        }
                    }
                    case SIGNED_OUT -> terminal.println("! " + m.get("tui.sessionEnded"));
                    default -> { }
                }
            }
        }

        @Override
        public void onChatsChanged() {
            synchronized (lock) {
                Messenger current = messenger;
                List<ChatSummary> chats = current.chats();
                if (currentChat != null && current.chat(currentChat).isEmpty()) {
                    currentChat = null;
                    terminal.println(m.get("group.removed"));
                }
                announced.keySet().retainAll(chats.stream().map(ChatSummary::id).collect(java.util.stream.Collectors.toSet()));
                if (!firstListSeen && currentChat == null) {
                    // First chat list of this session: start in the chat everyone is in.
                    for (ChatSummary chat : chats) {
                        if (ChatKinds.GENERAL.equals(chat.kind())) {
                            select(current, chat.id());
                            break;
                        }
                    }
                }
                for (ChatSummary chat : chats) {
                    long newest = chat.lastMessage() == null ? 0 : chat.lastMessage().messageId();
                    Long told = announced.put(chat.id(), newest);
                    if (currentChat != null && currentChat == chat.id()) {
                        continue; // its messages are printed in full, see printCurrentChat
                    }
                    if (told == null) {
                        if (!firstListSeen) {
                            // The chats the user already had: only say where something is unread.
                            if (chat.unreadCount() > 0) {
                                terminal.println(m.get("tui.unreadIn", m.plural("unread", chat.unreadCount()), label(chat)));
                            }
                        } else if (!creating) {
                            // Someone opened a dialog with the user or added the user to a group.
                            terminal.println(m.get("tui.newChat", label(chat)));
                        }
                    } else if (newest > told && !current.username().equalsIgnoreCase(chat.lastMessage().author())) {
                        terminal.println("[" + time(chat.lastMessage().sentAt()) + "] (" + label(chat) + ") "
                                + chat.lastMessage().author() + ": " + chat.lastMessage().text());
                    }
                }
                firstListSeen = true;
            }
        }

        @Override
        public void onMessagesChanged(long chatId) {
            synchronized (lock) {
                if (currentChat != null && currentChat == chatId) {
                    printCurrentChat(messenger);
                }
            }
        }

        @Override
        public void onRoleChanged() {
            synchronized (lock) {
                String role = messenger.role();
                // The first role of a session is part of the "connected" line.
                if (knownRole != null && !knownRole.equals(role)) {
                    terminal.println(m.get("tui.roleChanged", roleName(role)));
                    if (Roles.GUEST.equals(role)) {
                        terminal.println(m.get("tui.guestNoChats"));
                    }
                }
                knownRole = role;
            }
        }

        @Override
        public void onProblem(String code, String message) {
            terminal.println("! " + m.error(code, message));
        }
    }

    // --- formatting ----------------------------------------------------------------------------------

    private String format(Line line) {
        return "[" + time(line.sentAt()) + "] " + line.author() + ": " + line.text();
    }

    /** Hours and minutes; with the day for messages that were not written today. */
    private static String time(Instant instant) {
        ZonedDateTime local = instant.atZone(ZoneId.systemDefault());
        return (local.toLocalDate().equals(LocalDate.now()) ? TIME : DAY_AND_TIME).format(local);
    }

    /** How a chat is named in lists: {@code #general}, {@code @user} for a direct chat, the title of a group. */
    static String label(ChatSummary chat) {
        if (ChatKinds.GENERAL.equals(chat.kind())) {
            return "#" + chat.title();
        }
        return ChatKinds.DIRECT.equals(chat.kind()) ? "@" + chat.title() : chat.title();
    }

    private String describeMembers(ChatSummary chat) {
        if (ChatKinds.DIRECT.equals(chat.kind())) {
            return m.get("tui.directChat");
        }
        String count = m.plural("members", chat.memberCount());
        return chat.members().isEmpty() ? count : count + ": " + String.join(", ", chat.members());
    }

    private static String shorten(String text, int limit) {
        String oneLine = text.replace('\n', ' ');
        return oneLine.length() <= limit ? oneLine : oneLine.substring(0, limit - 3) + "...";
    }

    /** Splits an argument into words; a part in double quotes is one word ({@code "Team A" bob}). */
    static List<String> words(String text) {
        return Words.split(text);
    }

    private static String describe(Exception e) {
        return e.getMessage() != null ? e.getMessage() : e.getClass().getSimpleName();
    }
}
