package org.milk13.joint.client.tui;

import java.io.IOException;
import java.time.Duration;
import org.milk13.joint.client.core.ServerAddress;
import org.milk13.joint.client.core.ServerDiscovery;
import org.milk13.joint.client.jvm.ClientStore;
import org.milk13.joint.client.texts.Messages;
import org.milk13.joint.client.tui.screen.ScreenClient;
import org.milk13.joint.protocol.BuildInfo;

/**
 * Terminal client: find a server (or enter its address), register or log in, then chat: the
 * general chat, direct chats and groups. The session is remembered, so the next start continues
 * where the last one ended.
 *
 * <pre>
 * joint-tui                 continue the saved session, or search the local network for a server
 * joint-tui host[:port]     use this server
 * joint-tui --plain         line mode instead of the full screen
 * joint-tui --discover      only search and print what happened on each network interface
 * joint-tui --lang ru       Russian (or "en"); the choice is remembered
 * </pre>
 *
 * <p>In a terminal the client uses the whole screen ({@link ScreenClient}: chat list, chat,
 * input field). Without a terminal (input from a pipe, a script, {@code ./gradlew run}), on
 * Windows, with {@code TERM=dumb} or with {@code --plain} it works line by line
 * ({@link PlainClient}), which also suits screen readers.
 *
 * <p>The texts are in {@link Messages} (English and Russian). The details printed by
 * {@code --discover} are diagnostics for administrators and stay in English.
 */
public final class JointTui {

    private static final Duration DISCOVERY_TIMEOUT = Duration.ofSeconds(3);

    private JointTui() {
    }

    public static void main(String[] args) throws IOException, InterruptedException {
        Terminal terminal = Terminal.create();
        ClientStore store = ClientStore.standard();
        String language = store.settings().language();
        boolean languageGiven = false;
        boolean discover = false;
        boolean probe = false;
        boolean help = false;
        boolean plain = false;
        String address = null;
        String problem = null;
        for (int i = 0; i < args.length && problem == null; i++) {
            String arg = args[i];
            if (arg.equals("--help") || arg.equals("-h")) {
                help = true;
            } else if (arg.equals("--version")) {
                terminal.println(BuildInfo.current().toString());
                System.exit(0);
            } else if (arg.equals("--discover")) {
                discover = true;
            } else if (arg.equals("--probe")) {
                probe = true;
            } else if (arg.equals("--plain")) {
                plain = true;
            } else if (arg.equals("--lang") || arg.startsWith("--lang=")) {
                String value = arg.startsWith("--lang=") ? arg.substring("--lang=".length())
                        : i + 1 < args.length ? args[++i] : "";
                if (value.equals("en") || value.equals("ru")) {
                    language = value;
                    languageGiven = true;
                } else {
                    problem = "--lang: en | ru";
                }
            } else if (arg.startsWith("-")) {
                problem = arg + "?";
            } else if (address != null) {
                problem = arg + "?";
            } else {
                address = arg;
            }
        }
        Messages messages = Messages.forChoice(language);
        if (problem != null) {
            terminal.println(problem);
            terminal.println(messages.get("tui.usageText"));
            System.exit(2);
        }
        if (help) {
            terminal.println(messages.get("tui.usageText"));
            System.exit(0);
        }
        if (probe) {
            if (address == null) { terminal.println(messages.get("tui.usageText")); System.exit(2); }
            try {
                ServerAddress target = ServerAddress.parse(address);
                var found = new org.milk13.joint.client.core.BeaconSearch(target.port(), socket -> { })
                        .probe(java.net.InetAddress.getByName(target.host()), DISCOVERY_TIMEOUT, null);
                terminal.println(found.toString());
                System.exit(found.isEmpty() ? 1 : 0);
            } catch (IllegalArgumentException e) {
                terminal.println(messages.get("server.badAddress", address));
                System.exit(2);
            } catch (IOException e) {
                terminal.println(messages.get("server.unreachable", address, e.getMessage()));
                System.exit(1);
            }
        }

        if (discover) {
            ServerDiscovery.Result result = new ServerDiscovery().search(DISCOVERY_TIMEOUT, store.settings().subnetScan(), false, ignored -> { });
            terminal.println(result.describe().stripTrailing());
            System.exit(result.servers().isEmpty() ? 1 : 0);
        }
        ServerAddress server = null;
        if (address != null) {
            try {
                server = ServerAddress.parse(address);
            } catch (IllegalArgumentException e) {
                terminal.println(messages.get("server.badAddress", address));
                terminal.println(messages.get("tui.usageText"));
                System.exit(2);
            }
        }
        if (languageGiven) {
            store.saveSettings(store.settings().withLanguage(language));
        }
        if (!plain && ScreenClient.available()) {
            ScreenClient screen;
            try {
                screen = new ScreenClient(ScreenClient.openTerminal(), store, messages, true);
            } catch (IOException e) {
                terminal.println(messages.get("tui.noFullScreen", e.getMessage()));
                screen = null;
            }
            if (screen != null) {
                screen.run(server);
                terminal.println(screen.farewell());
                System.exit(0);
            }
        }
        new PlainClient(terminal, store, messages).run(server);
        // HTTP client threads may still be alive; the user has left, so end the program now.
        System.exit(0);
    }
}
