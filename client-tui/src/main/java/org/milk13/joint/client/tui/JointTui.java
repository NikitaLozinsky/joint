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
import org.milk13.joint.client.jvm.JdkTransport;
import org.milk13.joint.client.core.ServerDiscovery;
import org.milk13.joint.protocol.api.AuthResponse;
import org.milk13.joint.protocol.message.ChatMessagePayload;
import org.milk13.joint.protocol.message.ErrorPayload;

/**
 * Minimal terminal client, mainly for debugging: find a server (or enter its address),
 * register or log in, then chat in the room {@code general}.
 *
 * <p>Usage: {@code joint-tui [host[:port]]}. Without an argument the client searches the local
 * network via mDNS first.
 */
public final class JointTui {

    private static final Duration DISCOVERY_TIMEOUT = Duration.ofSeconds(3);
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm").withZone(ZoneId.systemDefault());

    private final Terminal terminal;
    private final JdkTransport transport = new JdkTransport();
    /** Set when the user leaves, so that the closed connection is not reported as an error. */
    private volatile boolean quitting;

    private JointTui(Terminal terminal) {
        this.terminal = terminal;
    }

    public static void main(String[] args) throws IOException, InterruptedException {
        Terminal terminal = Terminal.create();
        ServerAddress server;
        if (args.length > 0) {
            try {
                server = ServerAddress.parse(args[0]);
            } catch (IllegalArgumentException e) {
                terminal.println(e.getMessage());
                System.exit(2);
                return;
            }
        } else {
            server = null;
        }
        new JointTui(terminal).run(server);
    }

    private void run(ServerAddress givenServer) throws IOException, InterruptedException {
        terminal.println("Joint terminal client");
        ServerAddress server = givenServer != null ? givenServer : chooseServer();
        if (server == null) {
            return;
        }
        AuthResponse session = logIn(server);
        if (session == null) {
            return;
        }
        chat(server, session);
    }

    /** Lets the user pick a discovered server or type an address; {@code null} at end of input. */
    private ServerAddress chooseServer() throws IOException, InterruptedException {
        while (true) {
            terminal.println("Searching for Joint servers in the local network (" + DISCOVERY_TIMEOUT.toSeconds() + " s) ...");
            List<ServerAddress> servers;
            try {
                servers = new ServerDiscovery().discover(DISCOVERY_TIMEOUT);
            } catch (IOException e) {
                terminal.println("! Discovery failed: " + describe(e));
                servers = List.of();
            }
            if (servers.isEmpty()) {
                terminal.println("No server found.");
            }
            for (int i = 0; i < servers.size(); i++) {
                terminal.println("  " + (i + 1) + ") " + servers.get(i));
            }
            terminal.println("  s) search again");
            terminal.println("  m) enter the address manually");

            String choice = terminal.readLine("Choice: ");
            if (choice == null) {
                return null;
            }
            choice = choice.strip();
            if (choice.equalsIgnoreCase("s")) {
                continue;
            }
            if (choice.equalsIgnoreCase("m")) {
                String address = terminal.readLine("Server address (host or host:port): ");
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

    private void chat(ServerAddress server, AuthResponse session) throws IOException, InterruptedException {
        terminal.println("Connecting to " + server + " ...");
        try (ChatConnection chat = ChatConnection.open(transport, server, session.token(), new PrintingListener())) {
            terminal.println("You are in #general as " + session.username() + ". Type a message and press Enter; /quit to leave.");
            String line;
            while ((line = terminal.readLine("")) != null && chat.isOpen()) {
                if (line.strip().equals("/quit")) {
                    break;
                }
                if (!line.isBlank()) {
                    chat.sendMessage(line);
                }
            }
            quitting = true;
        } catch (ApiException e) {
            terminal.println("! The server rejected the connection: " + e.getMessage());
        } catch (IOException e) {
            terminal.println("! " + describe(e));
        }
    }

    /** Prints what arrives from the server. */
    private final class PrintingListener implements ChatListener {

        @Override
        public void onMessage(ChatMessagePayload message) {
            terminal.println("[" + TIME.format(message.sentAt()) + "] " + message.author() + ": " + message.text());
        }

        @Override
        public void onError(ErrorPayload error) {
            terminal.println("! " + error.message());
        }

        @Override
        public void onDisconnected(String reason) {
            if (!quitting) {
                terminal.println("! " + reason + ". Press Enter to exit.");
            }
        }
    }

    private static String describe(Exception e) {
        return e.getMessage() != null ? e.getMessage() : e.getClass().getSimpleName();
    }
}
