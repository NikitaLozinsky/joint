package org.milk13.joint.client.tui;

import java.io.IOException;
import java.time.Duration;
import org.milk13.joint.client.core.ServerAddress;
import org.milk13.joint.client.core.ServerDiscovery;
import org.milk13.joint.client.jvm.ClientStore;
import org.milk13.joint.client.jvm.i18n.Messages;

/**
 * Terminal client: find a server (or enter its address), register or log in, then chat: the
 * general chat, direct chats and groups. The session is remembered, so the next start continues
 * where the last one ended.
 *
 * <pre>
 * joint-tui                 continue the saved session, or search the local network for a server
 * joint-tui host[:port]     use this server
 * joint-tui --discover      only search and print what happened on each network interface
 * joint-tui --lang ru       Russian (or "en"); the choice is remembered
 * </pre>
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
        boolean help = false;
        String address = null;
        String problem = null;
        for (int i = 0; i < args.length && problem == null; i++) {
            String arg = args[i];
            if (arg.equals("--help") || arg.equals("-h")) {
                help = true;
            } else if (arg.equals("--discover")) {
                discover = true;
            } else if (arg.equals("--plain")) {
                // Line mode is the only mode of this version; the option is accepted for scripts.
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
        if (discover) {
            ServerDiscovery.Result result = new ServerDiscovery().search(DISCOVERY_TIMEOUT);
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
        new PlainClient(terminal, store, messages).run(server);
        // HTTP client threads may still be alive; the user has left, so end the program now.
        System.exit(0);
    }
}
