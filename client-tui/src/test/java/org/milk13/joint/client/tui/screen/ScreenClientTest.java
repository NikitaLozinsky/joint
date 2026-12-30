package org.milk13.joint.client.tui.screen;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.googlecode.lanterna.input.KeyStroke;
import com.googlecode.lanterna.input.KeyType;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.milk13.joint.client.core.ApiException;
import org.milk13.joint.client.core.AuthClient;
import org.milk13.joint.client.core.JointApi;
import org.milk13.joint.client.core.Messenger;
import org.milk13.joint.client.core.ServerAddress;
import org.milk13.joint.client.jvm.ClientStore;
import org.milk13.joint.client.jvm.TransportTestSupport;
import org.milk13.joint.client.core.transport.Transport;
import org.milk13.joint.client.jvm.ServerProcess;
import org.milk13.joint.client.jvm.TickingClock;
import org.milk13.joint.protocol.BuildInfo;
import org.milk13.joint.protocol.ChatKinds;
import org.milk13.joint.protocol.Roles;
import org.milk13.joint.protocol.api.AuthResponse;
import org.milk13.joint.protocol.api.ChatSummary;

/**
 * The full-screen client against a real server (the server JAR as a separate process): the
 * test presses keys on a virtual terminal and checks what is drawn. The other users are driven
 * through the client library, as another device would.
 */
@Tag("integration")
class ScreenClientTest extends TransportTestSupport {

    /** On a 110-column terminal the chat list takes 30 columns (28 %); the chat starts there. */
    private static final int CHAT_AREA = 30;
    private static final int WIDTH = 110;

    @TempDir
    Path dataDir;

    @TempDir
    Path aliceConfig;

    @TempDir
    Path carolConfig;

    private final Transport transport = newTransport();

    @Test
    void discoveryStreamsOneAndSeveralSpacesAndFitsTheSmallTerminal() throws Exception {
        var discovery = new org.milk13.joint.client.jvm.ControlledDiscovery();
        var first = org.milk13.joint.client.jvm.ControlledDiscovery.server("Local team", "10.77.0.1", false, "open");
        var second = org.milk13.joint.client.jvm.ControlledDiscovery.server("Second team", "10.77.0.2", true, "approval");
        new ClientStore(aliceConfig).rememberServer(first.address());
        try (VirtualScreen screen = VirtualScreen.discovery(aliceConfig, "en", discovery)) {
            var call = discovery.next();
            screen.waitFor("Local team");
            screen.press(KeyType.ArrowDown);
            screen.waitFor("▸ Local team");
            call.publish(second);
            screen.waitFor("Second team");
            screen.waitFor("▸ Local team");
            call.publish(first);
            screen.waitFor("Local team");
            screen.waitFor("No encryption · Open entry");
            screen.waitFor("Been here before");
            assertThat(call.finished().isDone()).isFalse();
            screen.save("17-2-one-live");
            call.publish(first, second);
            screen.waitFor("Second team");
            screen.waitFor("Encrypted · Approval required");
            screen.press(KeyType.ArrowDown, 2);
            screen.waitFor("▸ Second team");
            call.finish(first, second);
            screen.waitFor("Nearby and saved spaces");
            screen.waitFor("▸ Second team");
            screen.save("17-2-several-live");
            screen.resize(44, 12);
            screen.waitUntil(text -> text.lines().findFirst().orElse("").contains("─ Find a space ─"), "discovery redrawn at 44x12");
            screen.waitFor("Server address:");
            screen.waitFor("Encrypted · Approval required");
            screen.waitFor("F7 Why is nothing found?");
            screen.waitFor("F8");
            screen.save("17-2-several-small");
        }
    }

    @Test
    void emptyDiscoveryExplainsSearchAndSavesTheDisabledSubnetSetting() throws Exception {
        var discovery = new org.milk13.joint.client.jvm.ControlledDiscovery();
        try (VirtualScreen screen = VirtualScreen.discovery(carolConfig, "ru", discovery)) {
            var first = discovery.next();
            first.publish();
            screen.waitFor("F6 Искать тщательнее");
            assertThat(first.finished().isDone()).isFalse();
            screen.press(KeyType.F7);
            screen.waitFor("Оставьте пространство");
            screen.save("17-2-empty-help-ru");
            screen.press(KeyType.Escape);
            screen.press(KeyType.F6);
            var thorough = discovery.next();
            assertThat(thorough.thorough()).isTrue();
            assertThat(first.cancelled().await(5, TimeUnit.SECONDS)).isTrue();
            screen.press(KeyType.F8);
            var disabled = discovery.next();
            assertThat(disabled.subnetScan()).isFalse();
            assertThat(thorough.cancelled().await(5, TimeUnit.SECONDS)).isTrue();
            first.publish(org.milk13.joint.client.jvm.ControlledDiscovery.server("Stale space", "10.77.0.9", false, "open"));
            disabled.publish();
            disabled.finish();
            screen.waitFor("Опрос адресов выключен");
            assertThat(screen.text()).doesNotContain("Stale space");
            assertThat(new ClientStore(carolConfig).settings().subnetScan()).isFalse();
            screen.resize(44, 12);
            screen.waitUntil(text -> text.lines().findFirst().orElse("").contains("─ Найти пространство ─"), "discovery redrawn at 44x12");
            screen.waitFor("Адрес сервера:");
            screen.waitFor("[x]");
            screen.save("17-2-disabled-small-ru");
            screen.press(KeyType.F7);
            screen.waitFor("Оставьте пространство");
            screen.save("17-2-help-small-ru");
        }
    }

    @Test
    void chatsLikeInAMessengerAndKeepsTheSession() throws Exception {
        int port = ServerProcess.freePort();
        ServerProcess server = ServerProcess.start(port, dataDir);
        ServerAddress address = ServerAddress.parse("localhost:" + port);
        Messenger bob = null;
        try {
            try (VirtualScreen alice = VirtualScreen.start(aliceConfig, "en", address)) {
                // C6: HTTP test mode requires explicit confirmation before login.
                alice.waitFor("Unencrypted test mode");
                alice.press(KeyType.Enter);
                // Login screen: register with the keyboard only.
                alice.waitFor("User name:");
                // The running build at the bottom right, below the card.
                alice.waitFor("Version " + BuildInfo.current().version());
                alice.type("alice");
                alice.press(KeyType.Tab);
                alice.type("password-1");
                alice.press(KeyType.Tab, 2);
                alice.waitFor("[ Register ]");
                alice.save("01-login");
                alice.press(KeyType.Enter);
                alice.waitFor("owner · online");
                alice.waitFor("# general");
                assertThat(alice.text()).contains("● alice", "─ Chats ─", "─ Message ─",
                        "Joint " + BuildInfo.current().version());
                assertThat(alice.bottomLine()).contains("Tab panel", "Enter send", "Ctrl+N new chat", "Ctrl+L log out",
                        "F3 accounts", "F1 help", "Esc quit");

                // A message of someone else: at the left, with the name in its frame.
                bob = connect(address, "bob");
                long general = chatOf(bob, ChatKinds.GENERAL);
                bob.send(general, "Hello from bob");
                alice.waitFor("│ Hello from bob");
                VirtualScreen.Position others = alice.find("Hello from bob", CHAT_AREA);
                assertThat(others.column()).as("left edge of the chat").isLessThan(CHAT_AREA + 6);
                assertThat(alice.right(others.row() - 1, CHAT_AREA)).contains("┌─ bob ─");

                // The user's own message: at the right, with the time and a check mark.
                alice.type("Hi bob, alice here");
                alice.press(KeyType.Enter);
                alice.waitFor("│ Hi bob, alice here");
                VirtualScreen.Position mine = alice.find("Hi bob, alice here", CHAT_AREA);
                assertThat(mine.column()).as("right half of the chat").isGreaterThan(WIDTH / 2 + 10);
                assertThat(alice.lines().get(mine.row()).stripTrailing()).endsWith("│ │");
                alice.waitUntil(screen -> alice.right(mine.row() + 1, CHAT_AREA).contains("✓ ─┘"), "the delivery mark");

                // Shift+Enter (kitty keyboard protocol) and Alt+Enter: a new line, not "send".
                alice.type("Two lines:");
                alice.press(new KeyStroke(KeyType.Enter, false, false, true));
                alice.type("second");
                alice.press(new KeyStroke(KeyType.Enter, false, true));
                alice.type("third");
                assertThat(alice.text()).doesNotContain("│ Two lines:");
                alice.press(KeyType.Enter);
                alice.waitFor("│ Two lines:");
                VirtualScreen.Position two = alice.find("Two lines:", CHAT_AREA);
                assertThat(alice.lines().get(two.row() + 1)).contains("second");
                assertThat(alice.lines().get(two.row() + 2)).contains("third");

                // A long message is wrapped at spaces inside its frame.
                String longText = "This is a long message from bob that has to be wrapped inside its frame, at spaces"
                        + " and never in the middle of a word, the way a messenger does it.";
                bob.send(general, longText);
                alice.waitFor("way a messenger does it.");
                alice.save("02-general-chat");
                String chat = alice.region(CHAT_AREA);
                for (String word : longText.split(" ")) {
                    assertThat(chat).as("the word '" + word + "' is not cut").contains(word);
                }

                // Isolation: a direct message does not appear in the open chat, only as a counter.
                long direct = bob.openDirect("alice").get(10, TimeUnit.SECONDS).id();
                bob.send(direct, "Private hello");
                alice.waitFor("[+1]");
                assertThat(alice.region(CHAT_AREA)).doesNotContain("Private hello");
                VirtualScreen.Position badge = alice.find("[+1]", 0);
                assertThat(badge.column()).as("in the chat list").isLessThan(CHAT_AREA);
                assertThat(alice.lines().get(badge.row())).contains("@ bob");
                alice.save("03-unread-direct-chat");

                // Tab to the chat list, up to the direct chat, Enter opens it.
                alice.press(KeyType.Tab);
                alice.press(KeyType.ArrowUp);
                alice.press(KeyType.Enter);
                alice.waitUntil(screen -> alice.region(CHAT_AREA).contains("│ Private hello"), "the direct chat");
                alice.waitUntilGone("[+1]");
                assertThat(alice.text()).contains("@ bob  direct chat");

                // A new group with the dialog: name, Tab to the list, Space marks bob, Enter.
                alice.ctrl('g');
                alice.waitFor("─ New group ─");
                alice.type("Team");
                alice.press(KeyType.Tab);
                alice.waitFor("[ ] bob");
                alice.type(" ");
                alice.waitFor("[x] bob");
                alice.save("04-new-group-dialog");
                alice.press(KeyType.Enter);
                alice.waitFor("◆ Team  2 members: alice, bob");

                alice.type("/rename Team B");
                alice.press(KeyType.Enter);
                alice.waitFor("◆ Team B  2 members");
                alice.type("/rename Team");
                alice.press(KeyType.Enter);
                alice.waitFor("◆ Team  2 members");

                // Ctrl+N lists the users for a new direct chat; Esc closes the dialog.
                alice.ctrl('n');
                alice.waitFor("─ New chat ─");
                alice.waitFor("▸ bob");
                alice.press(KeyType.Escape);
                alice.waitUntilGone("─ New chat ─");

                // A long history scrolls: PgUp shows the first messages, PgDn the newest again.
                long team = waitForChat(bob, "Team");
                for (int i = 1; i <= 40; i++) {
                    bob.send(team, String.format("line %02d", i));
                }
                alice.waitFor("│ line 40");
                assertThat(alice.text()).doesNotContain("line 01");
                alice.press(KeyType.PageUp, 12);
                alice.waitFor("│ line 01");
                alice.waitFor("Start of the chat");
                alice.save("05-scrolled-to-the-start");
                alice.press(KeyType.PageDown, 12);
                alice.waitFor("│ line 40");

                // Esc leaves; the session is kept.
                alice.press(KeyType.Escape);
                assertThat(alice.ended(Duration.ofSeconds(10))).isTrue();
                assertThat(alice.client().farewell()).contains("session is kept", "alice");
            }

            // The next start opens the chats without asking for the password.
            try (VirtualScreen alice = VirtualScreen.start(aliceConfig, "en", null)) {
                alice.waitFor("owner · online");
                assertThat(alice.text()).doesNotContain("User name:").contains("◆ Team", "@ bob", "# general");

                // Ctrl+L asks, Enter logs out: the login screen, and no saved session.
                alice.ctrl('l');
                alice.waitFor("─ Log out ─");
                alice.press(KeyType.Enter);
                alice.waitFor("User name:");
                alice.waitFor("Logged out.");
                assertThat(new ClientStore(aliceConfig).accounts()).isEmpty();
                assertThat(Files.readString(aliceConfig.resolve("accounts.json"))).doesNotContain("alice");
            }
        } finally {
            if (bob != null) {
                bob.closeAndWait(3_000);
            }
            server.stop();
        }
    }

    @Test
    void russianGuestReadsOnlyAndTheScreenFitsItsSize() throws Exception {
        int port = ServerProcess.freePort();
        ServerProcess server = ServerProcess.start(port, dataDir);
        ServerAddress address = ServerAddress.parse("localhost:" + port);
        Messenger boss = null;
        try {
            // The first user is the owner of the server.
            boss = connect(address, "boss");
            new ClientStore(carolConfig).rememberServer(address);
            try (VirtualScreen carol = VirtualScreen.start(carolConfig, "ru", null)) {
                // No session, no address: the server choice, with the server used before.
                carol.waitFor("─ Найти пространство ─");
                carol.waitFor("Уже были здесь");
                carol.waitFor("Версия " + BuildInfo.current().version());
                // A small terminal: the version gives way to the card, never covers its frame.
                carol.resize(44, 12);
                carol.waitUntil(screen -> !screen.contains("Версия "), "the version gone on 44x12");
                carol.resize(WIDTH, 32);
                carol.waitFor("Версия " + BuildInfo.current().version());
                carol.save("06-server-choice-ru");
                carol.press(KeyType.ArrowDown);
                carol.press(KeyType.Enter);
                carol.waitFor("Тестовый режим без шифрования");
                carol.press(KeyType.Enter);
                carol.waitFor("Имя пользователя:");
                carol.type("carol");
                carol.press(KeyType.Tab);
                carol.type("password-3");
                carol.press(KeyType.Tab, 2);
                carol.press(KeyType.Enter);
                carol.waitFor("участник · в сети");

                // Made a guest: told at once, the input field is read-only, new chats are refused.
                boss.setRole("carol", Roles.GUEST).get(10, TimeUnit.SECONDS);
                carol.waitFor("Ваша роль на этом сервере теперь: гость");
                carol.waitFor("─ Только чтение ─");
                carol.waitFor("гость · в сети");
                carol.type("x");
                carol.waitUntil(screen -> carol.bottomLine().contains("Гость может читать этот чат"), "the refusal");
                carol.ctrl('n');
                carol.waitUntil(screen -> carol.bottomLine().contains("Гость не может начинать чаты"), "no new chat");
                boss.send(chatOf(boss, ChatKinds.GENERAL), "Объявление для всех");
                carol.waitFor("│ Объявление для всех");
                carol.save("07-guest-read-only-ru");

                // A narrow terminal shows one side at a time; Tab goes to the chat list.
                carol.resize(60, 20);
                carol.waitUntilGone("● carol");
                carol.waitFor("# general");
                carol.press(KeyType.Tab);
                carol.waitFor("● carol");
                carol.waitUntilGone("Объявление для всех │");
                carol.save("08-narrow-chat-list-ru");

                // Too small for anything: a note instead of a broken picture.
                carol.resize(30, 8);
                carol.waitFor("Терминал слишком мал");
                carol.resize(WIDTH, 32);

                // F1: the help in Russian; Esc closes it, the next Esc leaves.
                carol.press(KeyType.F1);
                carol.waitFor("─ Клавиши и команды ─");
                carol.waitFor("Ctrl+N");
                carol.press(KeyType.Escape);
                carol.waitUntilGone("─ Клавиши и команды ─");
                carol.press(KeyType.Escape);
                assertThat(carol.ended(Duration.ofSeconds(10))).isTrue();
            }
        } finally {
            if (boss != null) {
                boss.closeAndWait(3_000);
            }
            server.stop();
        }
    }

    @Test
    void switchesBetweenSavedAccountsWithoutThePassword() throws Exception {
        int port = ServerProcess.freePort();
        ServerProcess server = ServerProcess.start(port, dataDir);
        ServerAddress address = ServerAddress.parse("localhost:" + port);
        try {
            // Two accounts on one server, saved by earlier logins (bob the latest).
            // (The test's clock is an hour behind: what the client does later is newer.)
            ClientStore store = new ClientStore(aliceConfig, new TickingClock());
            AuthResponse alice = new AuthClient(transport, address).register("alice", "password-1");
            store.saveAccount(address.withName("Joint Server"), alice.username(), alice.token(), alice.expiresAt());
            AuthResponse bob = new AuthClient(transport, address).register("bob", "password-2");
            store.saveAccount(address.withName("Joint Server"), bob.username(), bob.token(), bob.expiresAt());

            try (VirtualScreen screen = VirtualScreen.start(aliceConfig, "en", null)) {
                // Several accounts: the start offers them, the latest first.
                screen.waitFor("─ Saved accounts ─");
                VirtualScreen.Position first = screen.find("bob · Joint Server", 0);
                assertThat(screen.find("alice · Joint Server", 0).row()).isEqualTo(first.row() + 1);
                assertThat(screen.bottomLine()).contains("Enter Log in", "Del remove", "Esc quit");
                screen.save("09-saved-accounts");

                // Alice without the password.
                screen.press(KeyType.ArrowDown);
                screen.press(KeyType.Enter);
                screen.waitFor("owner · online");
                screen.waitFor("● alice");

                // F3: the accounts again (alice first now); bob, again without the password.
                screen.press(KeyType.F3);
                screen.waitFor("─ Saved accounts ─");
                assertThat(screen.find("alice · Joint Server", 0).row()).isLessThan(screen.find("bob · Joint Server", 0).row());
                screen.press(KeyType.ArrowDown);
                screen.press(KeyType.Enter);
                screen.waitFor("member · online");
                screen.waitFor("● bob");
                assertThat(new JointApi(transport, address, alice.token()).me().username())
                        .as("switching kept alice's session").isEqualTo("alice");

                // Bob logs out: only his account is gone (also on the server); alice is offered.
                screen.ctrl('l');
                screen.waitFor("─ Log out ─");
                screen.press(KeyType.Enter);
                screen.waitFor("Logged out of Joint Server · bob");
                screen.waitFor("alice · Joint Server");
                assertThat(screen.text()).doesNotContain("bob · Joint Server");
                assertThat(store.accounts()).extracting(ClientStore.Profile::username).containsExactly("alice");
                assertThatThrownBy(() -> new JointApi(transport, address, bob.token()).me())
                        .isInstanceOfSatisfying(ApiException.class, e -> assertThat(e.code()).isEqualTo("unauthorized"));
                assertThat(new JointApi(transport, address, alice.token()).me().username()).isEqualTo("alice");
                screen.save("10-after-logout-one-account-left");

                // Alice's session was ended elsewhere: choosing her leads to the login with her name.
                new JointApi(transport, address, alice.token()).logout();
                screen.press(KeyType.Enter);
                screen.waitFor("Your session has ended. Please log in again.");
                screen.waitFor("User name: [alice");
                assertThat(store.accounts()).singleElement().satisfies(profile -> assertThat(profile.usable()).isFalse());
                screen.save("11-session-ended-name-filled-in");
                // The cursor is in the password field already.
                screen.type("password-1");
                screen.press(KeyType.Enter);
                screen.waitFor("owner · online");
                assertThat(store.lastAccount().orElseThrow().usable()).isTrue();

                // An account whose token has expired here (the server would still accept it).
                AuthResponse carol = new AuthClient(transport, address).register("carol", "password-3");
                store.saveAccount(address.withName("Joint Server"), carol.username(), carol.token(),
                        java.time.Instant.now().minusSeconds(60));

                // /accounts in the input field does what F3 does.
                screen.type("/accounts");
                screen.press(KeyType.Enter);
                screen.waitFor("─ Saved accounts ─");
                screen.waitFor("carol · Joint Server");
                assertThat(screen.lines().get(screen.find("carol · Joint Server", 0).row())).contains("password needed");

                // A small terminal: the buttons wrap inside the frame, the names stay readable.
                screen.resize(44, 12);
                screen.waitFor("[ Other server ]");
                assertThat(screen.text()).contains("alice · Joint", "carol · Joint", "[ Log in ]");
                VirtualScreen.Position otherServer = screen.find("[ Other server ]", 0);
                assertThat(otherServer.column() + "[ Other server ]".length()).as("inside the frame").isLessThan(43);
                screen.save("12-saved-accounts-44x12");
                screen.resize(WIDTH, 32);

                // Choosing carol: the login with her name, without asking the server.
                screen.press(KeyType.ArrowDown);
                screen.press(KeyType.Enter);
                screen.waitFor("User name: [carol");
                screen.waitFor("Your session has ended. Please log in again.");

                // F3 back; Del twice removes one account only (nothing is chosen after the first).
                screen.press(KeyType.F3);
                screen.waitFor("─ Saved accounts ─");
                screen.press(KeyType.ArrowDown);
                screen.press(KeyType.Delete);
                screen.press(KeyType.Delete);
                screen.waitFor("Joint Server · carol was removed");
                assertThat(store.accounts()).extracting(ClientStore.Profile::username).containsExactly("alice");
                waitUntilRefused(address, carol.token());

                // The last one removed: the server choice.
                screen.press(KeyType.ArrowDown);
                screen.press(KeyType.Delete);
                screen.waitFor("─ Find a space ─");
                assertThat(store.accounts()).isEmpty();
                waitUntilRefused(address, alice.token());
                screen.press(KeyType.Escape);
                assertThat(screen.ended(Duration.ofSeconds(10))).isTrue();
            }
        } finally {
            server.stop();
        }
    }

    @Test
    void trustDialogConfirmsTlsWarnsOnChangeBlocksDowngradeWarnsOnExpiryAndMarksHttp(
            @TempDir Path dataA, @TempDir Path dataB, @TempDir Path dataHttp,
            @TempDir Path tlsConfig, @TempDir Path httpConfig) throws Exception {
        int port = ServerProcess.freePort();
        ServerAddress given = ServerAddress.parse("localhost:" + port);
        ServerProcess serverA = ServerProcess.startTls(port, dataA);
        ServerProcess serverB = null;
        ServerProcess serverHttp = null;
        try {
            // 1. First TLS connection shows short fingerprint; confirm, register, verify /whoami shows fingerprint.
            try (VirtualScreen screen = VirtualScreen.start(tlsConfig, "en", given)) {
                screen.waitFor("Verify server certificate");
                screen.waitFor("Presented fingerprint:");
                screen.save("11-3-tui-first-tls");
                screen.press(KeyType.Enter);
                screen.waitFor("User name:");
                screen.type("alice");
                screen.press(KeyType.Tab);
                screen.type("password-1");
                screen.press(KeyType.Tab, 2);
                screen.press(KeyType.Enter);
                screen.waitFor("owner · online");
                assertThat(screen.text()).doesNotContain("No encryption (test mode)");

                String pinA = org.milk13.joint.client.jvm.ServerTrustCheck.savedFingerprint(new ClientStore(tlsConfig),
                        new ServerAddress("Joint Server", "localhost", port, ServerAddress.HTTPS));
                assertThat(pinA).isNotNull();
                String shortA = org.milk13.joint.protocol.Fingerprints.display(pinA);

                screen.type("/whoami");
                screen.press(KeyType.Enter);
                screen.waitFor(shortA);
                screen.press(KeyType.Escape);
                assertThat(screen.ended(Duration.ofSeconds(10))).isTrue();
            }

            ClientStore tlsStore = new ClientStore(tlsConfig);
            String pinA = org.milk13.joint.client.jvm.ServerTrustCheck.savedFingerprint(
                    tlsStore, new ServerAddress("Joint Server", "localhost", port, ServerAddress.HTTPS));
            String shortA = org.milk13.joint.protocol.Fingerprints.display(pinA);

            // 2. Certificate change: cancel keeps old pin and alice's profile untouched; confirm updates pin.
            serverA.stop();
            serverA = null;
            serverB = ServerProcess.startTls(port, dataB);
            try (VirtualScreen screen = VirtualScreen.start(tlsConfig, "en", null)) {
                // Single account opens ChatView (offline due to pin mismatch); F3 -> Other server.
                screen.waitFor("● alice");
                screen.press(KeyType.F3);
                screen.waitFor("─ Saved accounts ─");
                screen.press(KeyType.ReverseTab);
                screen.press(KeyType.Enter);
                screen.waitFor("─ Find a space ─");
                screen.type("localhost:" + port);
                screen.press(KeyType.Enter);
                screen.waitFor("Server certificate changed");
                screen.waitFor("Previously trusted:");
                screen.waitFor(shortA);
                screen.save("11-3-tui-cert-changed");

                // Esc cancels without touching saved pin or profile.
                screen.press(KeyType.Escape);
                screen.waitUntilGone("Server certificate changed");
                assertThat(org.milk13.joint.client.jvm.ServerTrustCheck.savedFingerprint(
                        tlsStore, new ServerAddress("Joint Server", "localhost", port, ServerAddress.HTTPS)))
                        .isEqualTo(pinA);
                assertThat(tlsStore.accounts()).extracting(ClientStore.Profile::username).containsExactly("alice");

                // Confirming replaces the pin and proceeds to LoginView.
                screen.press(KeyType.Enter);
                screen.waitFor("Server certificate changed");
                screen.press(KeyType.Enter);
                screen.waitFor("User name:");
                String pinB = org.milk13.joint.client.jvm.ServerTrustCheck.savedFingerprint(
                        tlsStore, new ServerAddress("Joint Server", "localhost", port, ServerAddress.HTTPS));
                assertThat(pinB).isNotNull().isNotEqualTo(pinA);

                // Go back to ServerView via F3 -> Other server and test downgrade block + expired dialog.
                screen.press(KeyType.F3);
                screen.waitFor("─ Saved accounts ─");
                screen.press(KeyType.ReverseTab);
                screen.press(KeyType.Enter);
                screen.waitFor("─ Find a space ─");

                // 3. TLS downgrade blocked: Enter cannot dismiss/bypass, Esc closes, pinB stays intact.
                serverB.stop();
                serverB = null;
                serverHttp = ServerProcess.start(port, dataHttp);
                screen.type("localhost:" + port);
                screen.press(KeyType.Enter);
                screen.waitFor("Encryption removed — blocked");
                screen.save("11-3-tui-downgrade");
                screen.press(KeyType.Enter);
                assertThat(screen.text()).contains("Encryption removed — blocked");
                screen.press(KeyType.Escape);
                screen.waitUntilGone("Encryption removed — blocked");
                assertThat(org.milk13.joint.client.jvm.ServerTrustCheck.savedFingerprint(
                        tlsStore, new ServerAddress("Joint Server", "localhost", port, ServerAddress.HTTPS)))
                        .isEqualTo(pinB);

                // 4. Expired certificate dialog shows expiry date even on 44x12 terminal.
                var expiredProbe = new org.milk13.joint.client.core.ProbeResult(
                        true, ServerAddress.HTTPS, pinB,
                        java.time.Instant.parse("2025-01-15T00:00:00Z"),
                        new org.milk13.joint.protocol.api.ServerInfo("Joint Server",
                                org.milk13.joint.protocol.ProtocolConstants.PROTOCOL_VERSION, "open", List.of()),
                        null);
                var expiredEval = new org.milk13.joint.client.jvm.ServerTrustCheck.Evaluation(
                        new ServerAddress("Joint Server", "localhost", port, ServerAddress.HTTPS),
                        expiredProbe,
                        org.milk13.joint.client.core.ProbeResult.Decision.TRUSTED,
                        pinB, true, false);
                screen.client().post(() -> screen.client().open(new TrustDialog(screen.client(), expiredEval, () -> { })));
                screen.waitFor("2025-01-15");
                screen.resize(44, 12);
                screen.waitFor("2025-01-15");
                screen.save("11-3-tui-expired-44x12");
                screen.press(KeyType.Escape);
                screen.press(KeyType.Escape);
                assertThat(screen.ended(Duration.ofSeconds(10))).isTrue();
            }

            // 5. Explicit HTTP test mode displays permanent badge in ChatView.
            try (VirtualScreen httpScreen = VirtualScreen.start(httpConfig, "en", given)) {
                httpScreen.waitFor("Unencrypted test mode");
                httpScreen.press(KeyType.Enter);
                httpScreen.waitFor("User name:");
                httpScreen.type("http-user");
                httpScreen.press(KeyType.Tab);
                httpScreen.type("password-1");
                httpScreen.press(KeyType.Tab, 2);
                httpScreen.press(KeyType.Enter);
                httpScreen.waitFor("owner · online");
                httpScreen.waitFor("No encryption (test mode)");
                httpScreen.save("11-3-tui-http-badge");
                httpScreen.press(KeyType.Escape);
                assertThat(httpScreen.ended(Duration.ofSeconds(10))).isTrue();
            }
        } finally {
            if (serverHttp != null) serverHttp.stop();
            if (serverB != null) serverB.stop();
            if (serverA != null) serverA.stop();
        }
    }

    /** Waits until the server refuses a token (it was revoked in the background). */
    private void waitUntilRefused(ServerAddress address, String token) throws Exception {
        long deadline = System.nanoTime() + Duration.ofSeconds(20).toNanos();
        while (true) {
            try {
                new JointApi(transport, address, token).me();
            } catch (ApiException e) {
                assertThat(e.code()).isEqualTo("unauthorized");
                return;
            }
            if (System.nanoTime() > deadline) {
                throw new AssertionError("The token was not revoked on the server");
            }
            Thread.sleep(100);
        }
    }

    // --- the other users, through the client library -----------------------------------------------

    private Messenger connect(ServerAddress address, String name) throws Exception {
        AuthResponse account = new AuthClient(transport, address).register(name, "password-9");
        Messenger messenger = new Messenger(transport, address, account.username(), account.token(), new Messenger.Listener() { });
        messenger.start();
        long deadline = System.nanoTime() + Duration.ofSeconds(20).toNanos();
        while (messenger.state() != Messenger.State.ONLINE || messenger.chats().isEmpty()) {
            if (System.nanoTime() > deadline) {
                throw new AssertionError(name + " did not connect: " + messenger.state());
            }
            Thread.sleep(50);
        }
        return messenger;
    }

    private static long chatOf(Messenger messenger, String kind) {
        for (ChatSummary chat : messenger.chats()) {
            if (kind.equals(chat.kind())) {
                return chat.id();
            }
        }
        throw new AssertionError("No chat of kind " + kind + " in " + messenger.chats());
    }

    private static long waitForChat(Messenger messenger, String title) throws InterruptedException {
        long deadline = System.nanoTime() + Duration.ofSeconds(20).toNanos();
        while (System.nanoTime() < deadline) {
            List<ChatSummary> chats = messenger.chats();
            for (ChatSummary chat : chats) {
                if (title.equals(chat.title())) {
                    return chat.id();
                }
            }
            Thread.sleep(50);
        }
        throw new AssertionError("No chat " + title + " for " + messenger.username());
    }
}
