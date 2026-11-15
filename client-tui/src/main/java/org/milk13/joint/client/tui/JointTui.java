package org.milk13.joint.client.tui;

import java.io.IOException;
import java.time.Duration;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import org.milk13.joint.client.core.ApiException;
import org.milk13.joint.client.core.AuthClient;
import org.milk13.joint.client.core.ChatConnection;
import org.milk13.joint.client.core.ChatListener;
import org.milk13.joint.client.core.ServerAddress;
import org.milk13.joint.client.core.ServerDiscovery;
import org.milk13.joint.client.jvm.JdkTransport;
import org.milk13.joint.protocol.api.AuthResponse;
import org.milk13.joint.protocol.message.ChatMessagePayload;
import org.milk13.joint.protocol.message.ErrorPayload;

/**
 * Terminal client: find a server (or enter its address), register or log in, then chat in the
 * room {@code general}. After a lost connection, {@code /reconnect} connects again with the same
 * session.
 *
 * <pre>
 * joint-tui                 search the local network, then choose a server
 * joint-tui host[:port]     connect to this server directly
 * joint-tui --discover      only search and print what happened on each network interface
 * </pre>
 */
public final class JointTui {

    private static final Duration DISCOVERY_TIMEOUT = Duration.ofSeconds(3);
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm").withZone(ZoneId.systemDefault());
    private static final String LOGO = """
               o----[::]----o
                \\   [::]   /
                 \\  (  )  /
                  .------.
                  |      |)
                  '------'
             _  ___ ___ _  _ _____
            | |/ _ \\_ _| \\| |_   _|
            | | (_) | || .` | | |
            |___\\___/___|_|\\_| |_|
            """;
    private static final String USAGE = """
            Usage: joint-tui [host[:port]]   chat (without an address: search the local network first)
                   joint-tui --discover      search for servers and show details per network interface
                   joint-tui --help
            In the chat: /reconnect reopens the connection, /quit leaves.""";

    private final Terminal terminal;
    private final JdkTransport transport = new JdkTransport();
    /** Highest message id shown, so that the history is not repeated after a reconnect. */
    private volatile long lastShownMessageId;

    private JointTui(Terminal terminal) {
        this.terminal = terminal;
    }

    public static void main(String[] args) throws IOException, InterruptedException {
        Terminal terminal = Terminal.create();
        if (args.length > 1 || (args.length == 1 && (args[0].equals("--help") || args[0].equals("-h")))) {
            terminal.println(USAGE);
            System.exit(args.length > 1 ? 2 : 0);
        }
        if (args.length == 1 && args[0].equals("--discover")) {
            ServerDiscovery.Result result = new ServerDiscovery().search(DISCOVERY_TIMEOUT);
            terminal.println(result.describe().stripTrailing());
            System.exit(result.servers().isEmpty() ? 1 : 0);
        }
        ServerAddress server = null;
        if (args.length == 1) {
            try {
                server = ServerAddress.parse(args[0]);
            } catch (IllegalArgumentException e) {
                terminal.println(e.getMessage());
                terminal.println(USAGE);
                System.exit(2);
            }
        }
        new JointTui(terminal).run(server);
        // HTTP client threads may still be alive; the user has left, so end the program now.
        System.exit(0);
    }

    private void run(ServerAddress givenServer) throws IOException, InterruptedException {
        terminal.println(LOGO);
        terminal.println("Joint terminal client");
        ServerAddress server = givenServer != null ? givenServer : chooseServer();
        if (server == null) {
            return;
        }
        AuthResponse session = logIn(server);
        while (session != null) {
            boolean sessionRejected = chat(server, session);
            session = sessionRejected ? logIn(server) : null;
        }
    }

    /** Lets the user pick a discovered server or type an address; {@code null} at end of input. */
    private ServerAddress chooseServer() throws IOException, InterruptedException {
        while (true) {
            terminal.println("Searching for Joint servers in the local network (" + DISCOVERY_TIMEOUT.toSeconds() + " s) ...");
            List<ServerAddress> servers;
            try {
                ServerDiscovery.Result result = new ServerDiscovery().search(DISCOVERY_TIMEOUT);
                servers = result.servers();
                if (servers.isEmpty()) {
                    terminal.println("No server found. Details:");
                    terminal.println(result.describe().stripTrailing().indent(2).stripTrailing());
                }
            } catch (IOException e) {
                terminal.println("! Discovery failed: " + describe(e));
                servers = List.of();
            }
            for (int i = 0; i < servers.size(); i++) {
                terminal.println("  " + (i + 1) + ") " + servers.get(i));
            }
            terminal.println("  s) search again");
            terminal.println("  m) enter the address manually (host or host:port, e.g. localhost:8080)");

            String choice = terminal.readLine("Choice: ");
            if (choice == null) {
                return null;
            }
            choice = choice.strip();
            if (choice.equalsIgnoreCase("s")) {
                continue;
            }
            if (choice.equalsIgnoreCase("m")) {
                String address = terminal.readLine("Server address: ");
                if (address == null) {
                    return null;
                }
                try {
                    return ServerAddress.parse(address);
                } catch (IllegalArgumentException e) {
                    terminal.println("! " + e.getMessage());
                    continue;
                }
            }
            try {
                int number = Integer.parseInt(choice);
                if (number >= 1 && number <= servers.size()) {
                    return servers.get(number - 1);
                }
            } catch (NumberFormatException e) {
                // handled below
            }
            terminal.println("! Unknown choice: " + choice);
        }
    }

    /** Registers or logs in; returns {@code null} at end of input. */
    private AuthResponse logIn(ServerAddress server) throws IOException, InterruptedException {
        AuthClient auth = new AuthClient(transport, server);
        while (true) {
            String action = terminal.readLine("(l)og in or (r)egister? ");
            if (action == null) {
                return null;
            }
            action = action.strip().toLowerCase();
            if (!action.equals("l") && !action.equals("r")) {
                terminal.println("! Please type l or r.");
                continue;
            }
            String username = terminal.readLine("Username: ");
            String password = username == null ? null : terminal.readPassword("Password: ");
            if (password == null) {
                return null;
            }
            try {
                return action.equals("r")
                        ? auth.register(username.strip(), password)
                        : auth.login(username.strip(), password);
            } catch (ApiException e) {
                terminal.println("! " + e.getMessage());
            } catch (IOException e) {
                terminal.println("! Cannot reach " + server + ": " + describe(e));
            }
        }
    }

    /**
     * The chat loop. Returns {@code true} if the server rejected the session token (log in
     * again), {@code false} when the user left.
     */
    private boolean chat(ServerAddress server, AuthResponse session) throws IOException, InterruptedException {
        terminal.println("Commands: /reconnect (reopen the connection), /quit");
        ConnectedChat chat;
        try {
            chat = connect(server, session);
        } catch (ApiException e) {
            terminal.println("! The server rejected the session: " + e.getMessage());
            return true;
        }
        try {
            String line;
            while ((line = terminal.readLine("")) != null) {
                String command = line.strip();
                if (command.equals("/quit")) {
                    break;
                }
                if (command.equals("/reconnect")) {
                    closeQuietly(chat);
                    try {
                        chat = connect(server, session);
                    } catch (ApiException e) {
                        terminal.println("! The server rejected the session: " + e.getMessage());
                        return true;
                    }
                    continue;
                }
                if (line.isBlank()) {
                    continue;
                }
                if (chat == null || !chat.connection().isOpen()) {
                    terminal.println("! Not connected. Type /reconnect to connect again or /quit to leave.");
                    continue;
                }
                try {
                    chat.connection().sendMessage(line);
                } catch (IOException e) {
                    terminal.println("! Could not send: " + describe(e));
                }
            }
            return false;
        } finally {
            closeQuietly(chat);
        }
    }

    /** Opens the chat connection; returns {@code null} (after printing why) if the server is unreachable. */
    private ConnectedChat connect(ServerAddress server, AuthResponse session)
            throws ApiException, InterruptedException {
        terminal.println("Connecting to " + server + " ...");
        try {
            PrintingListener listener = new PrintingListener();
            ChatConnection chat = ChatConnection.open(transport, server, session.token(), listener);
            terminal.println("[connected] You are in #general as " + session.username()
                    + ". Type a message and press Enter.");
            return new ConnectedChat(chat, listener);
        } catch (IOException e) {
            terminal.println("! Cannot connect: " + describe(e) + ". Type /reconnect to try again or /quit to leave.");
            return null;
        }
    }

    private record ConnectedChat(ChatConnection connection, PrintingListener listener) { }

    private static void closeQuietly(ConnectedChat chat) {
        if (chat != null) {
            chat.listener().intentionalClose = true;
            chat.connection().close();
        }
    }

    /** Prints what arrives from the server. */
    private final class PrintingListener implements ChatListener {

        /** A local /reconnect or /quit may deliver onDisconnected after the next connection opens. */
        private volatile boolean intentionalClose;

        @Override
        public void onMessage(ChatMessagePayload message) {
            // After a reconnect the server sends the history again; skip what was already shown.
            if (message.messageId() != null) {
                if (message.messageId() <= lastShownMessageId) {
                    return;
                }
                lastShownMessageId = message.messageId();
            }
            terminal.println("[" + TIME.format(message.sentAt()) + "] " + message.author() + ": " + message.text());
        }

        @Override
        public void onError(ErrorPayload error) {
            terminal.println("! " + error.message());
        }

        @Override
        public void onDisconnected(String reason) {
            if (!intentionalClose) {
                terminal.println("! [disconnected] " + reason
                        + ". Type /reconnect to connect again or /quit to leave.");
            }
        }
    }

    private static String describe(Exception e) {
        return e.getMessage() != null ? e.getMessage() : e.getClass().getSimpleName();
    }
}
