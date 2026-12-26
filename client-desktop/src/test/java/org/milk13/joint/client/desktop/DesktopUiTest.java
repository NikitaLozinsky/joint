package org.milk13.joint.client.desktop;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.within;
import static org.milk13.joint.client.desktop.FxHarness.close;
import static org.milk13.joint.client.desktop.FxHarness.onFx;
import static org.milk13.joint.client.desktop.FxHarness.open;
import static org.milk13.joint.client.desktop.FxHarness.quiet;

import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import javafx.application.Platform;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ChoiceBox;
import javafx.scene.control.Hyperlink;
import javafx.scene.control.IndexedCell;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.TextInputControl;
import javafx.scene.control.skin.VirtualFlow;
import javafx.scene.image.ImageView;
import javafx.scene.image.PixelReader;
import javafx.scene.image.WritableImage;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import javafx.stage.Stage;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.junit.jupiter.api.io.TempDir;
import org.milk13.joint.client.core.ApiException;
import org.milk13.joint.client.core.AuthClient;
import org.milk13.joint.client.core.ChatConnection;
import org.milk13.joint.client.core.ChatListener;
import org.milk13.joint.client.core.Disconnect;
import org.milk13.joint.client.core.JointApi;
import org.milk13.joint.client.core.Messenger;
import org.milk13.joint.client.core.ServerAddress;
import org.milk13.joint.client.desktop.chat.ChatView;
import org.milk13.joint.client.desktop.chat.UserSheet;
import org.milk13.joint.client.jvm.ClientStore;
import org.milk13.joint.client.jvm.TransportTestSupport;
import org.milk13.joint.client.core.transport.Transport;
import org.milk13.joint.client.jvm.ServerProcess;
import org.milk13.joint.client.jvm.TickingClock;
import org.milk13.joint.protocol.BuildInfo;
import org.milk13.joint.protocol.ChatKinds;
import org.milk13.joint.protocol.ProtocolConstants;
import org.milk13.joint.protocol.Roles;
import org.milk13.joint.protocol.api.ChatSummary;
import org.milk13.joint.protocol.message.ChatMessagePayload;
import org.milk13.joint.protocol.message.ErrorPayload;

/**
 * End-to-end test of the desktop client: the real JavaFX views against the real server JAR
 * (separate process), driven through the controls' ids. A second user takes part through the
 * client library. Saves a screenshot of each step. The second test does the same for the roles:
 * what the window offers a member, a guest and an administrator.
 *
 * <p>Runs without a display ({@code ./gradlew :client-desktop:guiTest}) or in real windows
 * ({@code -Pjoint.gui.display}). Only runs with {@code JOINT_GUI_TEST=1}, which the guiTest task sets.
 */
@EnabledIfEnvironmentVariable(named = "JOINT_GUI_TEST", matches = "1")
class DesktopUiTest extends TransportTestSupport {

    private static final Duration WAIT = Duration.ofSeconds(30);

    @TempDir
    static Path dataDir;

    /** Settings and session of the client under test: never the developer's real ones. */
    @TempDir
    static Path configDir;

    private static Path screenshots;
    private static Locale systemLocale;

    @BeforeAll
    static void startJavaFx() throws Exception {
        // "System language" must mean English here, whatever the developer's computer uses.
        systemLocale = Locale.getDefault();
        Locale.setDefault(Locale.ENGLISH);
        screenshots = Path.of(System.getProperty("joint.screenshotDir", "build/reports/gui-screenshots"));
        Files.createDirectories(screenshots);
        FxHarness.start();
    }

    @AfterAll
    static void stopJavaFx() {
        Platform.exit();
        Locale.setDefault(systemLocale);
    }

    @Test
    void discoveryStreamsOneAndSeveralSpacesBeforeCompletionAndPreservesSelection() throws Exception {
        var discovery = new org.milk13.joint.client.jvm.ControlledDiscovery();
        var first = org.milk13.joint.client.jvm.ControlledDiscovery.server("Local team", "10.77.0.1", false, "open");
        var second = org.milk13.joint.client.jvm.ControlledDiscovery.server("Second team", "10.77.0.2", true, "approval");
        ClientStore store = quiet(new ClientStore(Files.createDirectory(configDir.resolve("discovery-live"))));
        store.rememberServer(first.address());
        JointDesktopApp app = new JointDesktopApp(store, discovery);
        Stage stage = open(app);
        try {
            var call = discovery.next();
            assertThat(call.subnetScan()).isTrue();
            call.publish(first);
            waitUntil(app, "one streamed result", () -> ((ListView<?>) node(app, "servers")).getItems().size() == 1
                    && app.scene().getRoot().lookupAll(".label").stream().anyMatch(n -> n instanceof Label label && label.getText().contains("Open entry")));
            assertThat(onFx(() -> button(app, "searchAgain").isDisabled())).isTrue();
            List<String> rowTexts = onFx(() -> app.scene().getRoot().lookupAll(".label").stream().filter(Label.class::isInstance)
                    .map(n -> ((Label) n).getText()).toList());
            assertThat(rowTexts).anyMatch(text -> text.contains("No encryption")).anyMatch(text -> text.contains("Been here before"));
            screenshot(app, "17-2-one-live");
            call.publish(first, second);
            waitUntil(app, "several streamed results", () -> ((ListView<?>) node(app, "servers")).getItems().size() == 2
                    && app.scene().getRoot().lookupAll(".label").stream().anyMatch(n -> n instanceof Label label
                    && label.getText().equals("Second team") && label.isVisible() && label.getWidth() > 0));
            onFx(() -> { ((ListView<?>) node(app, "servers")).getSelectionModel().select(1); return null; });
            screenshot(app, "17-2-several-live");
            call.finish(first, second);
            waitUntil(app, "search completed", () -> !button(app, "searchAgain").isDisabled());
            assertThat(onFx(() -> ((ListView<?>) node(app, "servers")).getSelectionModel().getSelectedIndex())).isEqualTo(1);
            assertThat(onFx(() -> whole(app, "discoveryWhy"))).as("diagnostics remain reachable with results").isTrue();
            onFx(() -> { button(app, "discoveryWhy").fire(); return null; });
            assertThat(onFx(() -> ((javafx.scene.control.TextArea) node(app, "discoveryDetails")).getText()))
                    .contains("Found spaces: 2");
            onFx(() -> { stage.setWidth(420); stage.setHeight(520); return null; });
            waitUntil(app, "manual connection fits narrow discovery", () -> app.scene().getWidth() <= 420
                    && app.scene().getHeight() <= 520 && whole(app, "address", "connectManual", "discoveryWhy"));
            screenshot(app, "17-2-several-narrow");
        } finally { onFx(() -> { app.stop(); stage.close(); return null; }); }
    }

    @Test
    void emptyDiscoveryOffersHelpAndThoroughSearchAndPersistsDisabledSweep() throws Exception {
        var discovery = new org.milk13.joint.client.jvm.ControlledDiscovery();
        Path discoveryConfig = Files.createDirectory(configDir.resolve("discovery-empty"));
        ClientStore store = quiet(new ClientStore(discoveryConfig));
        store.saveSettings(store.settings().withLanguage("ru"));
        JointDesktopApp app = new JointDesktopApp(store, discovery);
        Stage stage = open(app);
        try {
            var first = discovery.next();
            first.publish();
            waitUntil(app, "thorough retry after three seconds without waiting for completion", () -> button(app, "searchThoroughly").getParent().isVisible());
            assertThat(onFx(() -> button(app, "searchAgain").isDisabled())).isTrue();
            onFx(() -> { button(app, "discoveryWhy").fire(); return null; });
            assertThat(onFx(() -> ((javafx.scene.control.TextArea) node(app, "discoveryDetails")).getText()))
                    .contains("Оставьте пространство", "Найдено пространств: 0");
            screenshot(app, "17-2-empty-help-ru");
            onFx(() -> { button(app, "searchThoroughly").fire(); return null; });
            var thorough = discovery.next();
            assertThat(thorough.thorough()).isTrue();
            assertThat(first.cancelled().await(5, TimeUnit.SECONDS)).isTrue();
            onFx(() -> { ((CheckBox) node(app, "disableSubnetScan")).fire(); return null; });
            var disabled = discovery.next();
            disabled.publish();
            assertThat(disabled.subnetScan()).isFalse();
            assertThat(thorough.cancelled().await(5, TimeUnit.SECONDS)).isTrue();
            // A late answer from a cancelled search must not overwrite the new list.
            first.publish(org.milk13.joint.client.jvm.ControlledDiscovery.server("Stale space", "10.77.0.9", false, "open"));
            disabled.finish();
            waitUntil(app, "disabled scan completed", () -> !button(app, "searchAgain").isDisabled()
                    && ((ListView<?>) node(app, "servers")).getItems().isEmpty());
            assertThat(new ClientStore(discoveryConfig).settings().subnetScan()).isFalse();
            waitUntil(app, "thorough search disabled", () -> button(app, "searchThoroughly").getParent().isVisible()
                    && button(app, "searchThoroughly").isDisabled());
            onFx(() -> { button(app, "discoveryWhy").fire(); stage.setWidth(420); stage.setHeight(520); return null; });
            waitUntil(app, "manual controls fit with explanation", () -> app.scene().getWidth() <= 420
                    && app.scene().getHeight() <= 520 && whole(app, "address", "connectManual", "discoveryWhy"));
            screenshot(app, "17-2-scan-disabled-narrow-ru");
        } finally { onFx(() -> { app.stop(); stage.close(); return null; }); }
    }

    @Test
    void registerChatInDirectChatsAndGroupsReconnectAndLogOut() throws Exception {
        int port = ServerProcess.freePort();
        ServerProcess server = ServerProcess.start(port, dataDir);
        ClientStore store = quiet(new ClientStore(configDir));
        JointDesktopApp app = new JointDesktopApp(store);
        Stage stage = open(app);
        JointDesktopApp secondRun = null;
        Stage secondStage = null;
        try {
            // 1. Server selection: mDNS is off for this server, so the search finds nothing.
            waitUntil(app, "search finished", () -> !button(app, "searchAgain").isDisabled());
            assertThat(onFx(() -> stage.getIcons().getFirst().getWidth())).isEqualTo(256);
            assertThat(onFx(() -> ((ImageView) node(app, "jointLogo")).getImage().isError())).isFalse();
            screenshot(app, "01-server-selection");
            // The running build is named on the start screens and in the title.
            assertThat(onFx(() -> label(app, "version").getText())).startsWith("Version " + BuildInfo.current().version() + " · build ");
            assertThat(onFx(() -> app.stage().getTitle())).isEqualTo("Joint " + BuildInfo.current().version());
            onFx(() -> {
                text(app, "address").setText("not an address!");
                button(app, "connectManual").fire();
                return null;
            });
            waitUntil(app, "bad address explained", () -> label(app, "serverError").getText().startsWith("Expected host"));
            onFx(() -> {
                text(app, "address").setText("localhost:" + port);
                button(app, "connectManual").fire();
                return null;
            });

            // 2. Login screen (the server was asked for its name): register a new user.
            waitUntil(app, "login screen", () -> node(app, "username") != null);
            assertThat(onFx(() -> label(app, "loginServer").getText())).isEqualTo("Joint Server (localhost:" + port + ")");
            onFx(() -> {
                text(app, "username").setText("x");
                text(app, "password").setText("password-1");
                button(app, "register").fire();
                return null;
            });
            waitUntil(app, "name rule explained", () -> label(app, "loginError").getText().startsWith("User name: 3 to 32"));
            onFx(() -> {
                text(app, "username").setText("desktop-user");
                return null;
            });
            screenshot(app, "02-login");
            onFx(() -> {
                button(app, "register").fire();
                return null;
            });
            waitUntil(app, "online", () -> statusText(app).equals("online"));
            assertThat(onFx(() -> ((javafx.scene.layout.FlowPane) node(app, "navigation")).getOrientation()))
                    .isEqualTo(javafx.geometry.Orientation.VERTICAL);
            assertThat(onFx(() -> button(app, "navChats").getAccessibleText())).isEqualTo("Chats");
            assertThat(onFx(() -> button(app, "navBoards").isVisible())).isTrue();
            assertThat(onFx(() -> button(app, "navBoards").isDisabled())).isTrue();
            assertThat(store.lastAccount()).as("the account is saved").isPresent();
            assertThat(Files.readString(configDir.resolve("accounts.json"))).doesNotContain("password-1");
            assertThat(onFx(() -> label(app, "nothingSelected").isVisible())).isTrue();
            screenshot(app, "03-main-no-chat-selected");

            // 3. The general chat, with a second user (the client library, as the TUI uses it).
            ServerAddress address = new ServerAddress("test", "localhost", port);
            Transport transport = newTransport();
            String otherToken = new AuthClient(transport, address).register("other-user", "password-1").token();
            JointApi otherApi = new JointApi(transport, address, otherToken);
            long general = otherApi.chats().get(0).id();
            BlockingQueue<ChatMessagePayload> otherReceived = new LinkedBlockingQueue<>();
            try (ChatConnection other = ChatConnection.open(transport, address, otherToken, new Collecting(otherReceived))) {
                waitUntil(app, "general chat listed", () -> chats(app).size() == 1);
                onFx(() -> {
                    chatList(app).getSelectionModel().select(0);
                    return null;
                });
                waitUntil(app, "general chat open", () -> label(app, "chatTitle").getText().equals("#general"));
                other.sendMessage(general, "Hello from another client");
                waitUntil(app, "message of the other user shown", () -> shownTexts(app).contains("Hello from another client"));
                send(app, "Hello from the desktop client");
                waitUntil(app, "own message shown", () -> shownTexts(app).contains("Hello from the desktop client"));
                waitFor(otherReceived, "Hello from the desktop client");
                // The other user registered after this client had loaded its chat list.
                waitUntil(app, "member count follows", () -> label(app, "chatSubtitle").getText().equals("2 members"));

                // 4. The other user opens a direct chat: it appears with an unread counter.
                long direct = otherApi.openDirect("desktop-user").id();
                other.sendMessage(direct, "A private hello");
                waitUntil(app, "direct chat with one unread message", () -> chats(app).stream()
                        .anyMatch(chat -> chat.id() == direct && chat.unreadCount() == 1));
                assertThat(onFx(() -> chats(app).get(0).title())).as("newest chat first").isEqualTo("other-user");
                assertThat(onFx(stage::getTitle)).isEqualTo("Joint " + BuildInfo.current().version() + " (1)");
                screenshot(app, "04-general-chat-and-unread-direct-chat");
                onFx(() -> {
                    chatList(app).getSelectionModel().select(0);
                    return null;
                });
                waitUntil(app, "direct chat read", () -> shownTexts(app).equals(List.of("A private hello"))
                        && chats(app).get(0).unreadCount() == 0);
                assertThat(onFx(() -> label(app, "chatSubtitle").getText())).isEqualTo("direct chat");
                assertThat(onFx(stage::getTitle)).isEqualTo("Joint " + BuildInfo.current().version());
                send(app, "A private answer");
                waitFor(otherReceived, "A private answer");
                screenshot(app, "05-direct-chat");

                // 5. A new group with the other user, created in the sheet over the window.
                onFx(() -> {
                    button(app, "newGroup").fire();
                    return null;
                });
                waitUntil(app, "user list loaded", () -> userList(app).getItems().contains("other-user"));
                onFx(() -> {
                    button(app, "createGroup").fire(); // no name yet
                    return null;
                });
                waitUntil(app, "group name required", () -> label(app, "sheetError").getText().startsWith("Enter a group name"));
                onFx(() -> {
                    text(app, "groupTitle").setText("Team A");
                    ((UserSheet) node(app, "userSheet")).choose("other-user");
                    return null;
                });
                screenshot(app, "06-new-group-sheet");
                onFx(() -> {
                    button(app, "createGroup").fire();
                    return null;
                });
                waitUntil(app, "group open", () -> node(app, "userSheet") == null
                        && label(app, "chatTitle").getText().equals("Team A"));
                assertThat(onFx(() -> label(app, "chatSubtitle").getText())).isEqualTo("2 members: desktop-user, other-user");
                assertThat(onFx(() -> button(app, "addMember").isVisible())).as("the owner may add members").isTrue();
                send(app, "Hello team");
                waitFor(otherReceived, "Hello team");
                assertThat(otherApi.chats()).extracting(ChatSummary::title).contains("Team A");

                // The sheet for a new direct chat lists the users; choosing one opens the existing dialog.
                onFx(() -> {
                    button(app, "newChat").fire();
                    return null;
                });
                waitUntil(app, "user list loaded", () -> userList(app).getItems().contains("other-user"));
                onFx(() -> {
                    ((UserSheet) node(app, "userSheet")).choose("other-user");
                    return null;
                });
                waitUntil(app, "direct chat open again", () -> node(app, "userSheet") == null
                        && label(app, "chatTitle").getText().equals("other-user"));
                assertThat(onFx(() -> chats(app).size())).as("no second dialog was created").isEqualTo(3);
            }

            // 6. Russian and the dark theme, chosen in the settings and saved.
            onFx(() -> {
                button(app, "settings").fire();
                return null;
            });
            waitUntil(app, "settings shown", () -> node(app, "settingsSheet") != null);
            screenshot(app, "07-settings");
            onFx(() -> {
                languageChoice(app).setValue("ru");
                return null;
            });
            waitUntil(app, "Russian texts", () -> text(app, "chatFilter").getPromptText().equals("Поиск по чатам"));
            assertThat(onFx(() -> button(app, "navChats").getAccessibleText())).isEqualTo("Чаты");
            assertThat(statusText(app)).isEqualTo("в сети");
            assertThat(onFx(() -> label(app, "chatSubtitle").getText())).isEqualTo("личный чат");
            assertThat(store.settings().language()).isEqualTo("ru");
            onFx(() -> {
                button(app, "settings").fire();
                ((CheckBox) node(app, "darkTheme")).setSelected(true);
                return null;
            });
            // The switch for less animation shows the saved choice and saves a new one.
            boolean less = store.settings().lessMotion();
            assertThat(onFx(() -> ((CheckBox) node(app, "lessMotion")).isSelected())).isEqualTo(less);
            onFx(() -> {
                ((CheckBox) node(app, "lessMotion")).setSelected(!less);
                return null;
            });
            assertThat(store.settings().lessMotion()).isEqualTo(!less);
            onFx(() -> {
                ((CheckBox) node(app, "lessMotion")).setSelected(less);
                return null;
            });
            assertThat(onFx(() -> label(app, "settingsVersion").getText())).startsWith(BuildInfo.current().version() + " · сборка ");
            onFx(() -> {
                button(app, "closeSettings").fire();
                return null;
            });
            assertThat(onFx(() -> app.scene().getRoot().getStyleClass().contains("dark"))).isTrue();
            assertThat(store.settings().theme()).isEqualTo("dark");
            onFx(() -> {
                chatList(app).getSelectionModel().select(0); // the group has the newest message
                return null;
            });
            waitUntil(app, "group open", () -> label(app, "chatTitle").getText().equals("Team A"));
            assertThat(onFx(() -> label(app, "chatSubtitle").getText())).isEqualTo("2 участника: desktop-user, other-user");
            screenshot(app, "08-russian-dark");
            onFx(() -> {
                button(app, "settings").fire();
                ((CheckBox) node(app, "darkTheme")).setSelected(false);
                languageChoice(app).setValue("en");
                return null;
            });
            waitUntil(app, "English again", () -> statusText(app).equals("online"));
            assertThat(onFx(() -> button(app, "navChats").getAccessibleText())).isEqualTo("Chats");

            // 7. The server stops: the client says so and offers to reconnect.
            onFx(() -> {
                chatList(app).getSelectionModel().select(2);
                return null;
            });
            waitUntil(app, "general chat open", () -> label(app, "chatTitle").getText().equals("#general"));
            server.stop();
            waitUntil(app, "offline", () -> statusText(app).equals("no connection"));
            assertThat(onFx(() -> button(app, "send").isDisabled())).as("send disabled while disconnected").isTrue();
            assertThat(onFx(() -> label(app, "banner").getText())).containsAnyOf("Connection lost", "Cannot reach the server",
                    "The server is shutting down");
            assertThat(onFx(() -> button(app, "reconnect").isVisible())).isTrue();
            screenshot(app, "09-disconnected");

            // 8. The server is back: reconnect; the history is not shown twice.
            server = ServerProcess.start(port, dataDir);
            int messagesBefore = onFx(() -> shownTexts(app).size());
            onFx(() -> {
                button(app, "reconnect").fire();
                return null;
            });
            waitUntil(app, "online again", () -> statusText(app).equals("online"));
            send(app, "Back after the restart");
            waitUntil(app, "message after restart shown", () -> shownTexts(app).contains("Back after the restart"));
            // Appearance includes the pending line; count after the server acknowledgement replaces it.
            waitUntil(app, "message after restart delivered", () -> messageList(app).getItems().stream()
                    .filter(row -> !row.isEarlierLink() && row.line().text().equals("Back after the restart"))
                    .map(row -> row.line().delivery()).toList().equals(List.of(Messenger.Delivery.DELIVERED)));
            assertThat(onFx(() -> shownTexts(app).size())).as("no duplicated history").isEqualTo(messagesBefore + 1);
            assertThat(onFx(() -> node(app, "banner").getParent().isVisible())).as("banner hidden when online").isFalse();

            // 9. A narrow window shows the conversation or the chat list, not both.
            onFx(() -> {
                stage.setWidth(460);
                return null;
            });
            waitUntil(app, "only the conversation", () -> !chatList(app).getParent().isVisible() && button(app, "back").isVisible());
            assertThat(onFx(() -> ((javafx.scene.layout.FlowPane) node(app, "navigation")).getOrientation()))
                    .isEqualTo(javafx.geometry.Orientation.HORIZONTAL);
            assertThat(onFx(() -> ((javafx.scene.layout.BorderPane) node(app, "navigation").getParent()).getBottom()))
                    .isEqualTo(onFx(() -> node(app, "navigation")));
            screenshot(app, "10-narrow-conversation");
            onFx(() -> {
                text(app, "messageInput").setText("keep this draft");
                button(app, "navChats").fire();
                return null;
            });
            waitUntil(app, "navigation returns to the list", () -> chatList(app).getParent().isVisible());
            onFx(() -> {
                chatList(app).getSelectionModel().clearSelection();
                chatList(app).getSelectionModel().select(0);
                return null;
            });
            waitUntil(app, "navigation kept the chat draft", () -> !chatList(app).getParent().isVisible()
                    && text(app, "messageInput").getText().equals("keep this draft"));
            onFx(() -> {
                text(app, "messageInput").clear();
                return null;
            });
            onFx(() -> {
                button(app, "back").fire();
                return null;
            });
            waitUntil(app, "only the chat list", () -> chatList(app).getParent().isVisible() && !node(app, "messages").getParent().isVisible());
            screenshot(app, "11-narrow-chat-list");
            onFx(() -> {
                stage.setWidth(1020);
                return null;
            });

            // 10. Closing the window keeps the session: the next start needs no password.
            close(app, stage);
            JointDesktopApp again = new JointDesktopApp(store);
            secondRun = again;
            secondStage = open(again);
            waitUntil(again, "continued without logging in", () -> statusText(again).equals("online"));
            assertThat(onFx(() -> label(again, "currentUser").getText())).isEqualTo("desktop-user");
            waitUntil(again, "chats listed", () -> chats(again).size() == 3);
            assertThat(onFx(() -> chats(again).get(0).title())).as("the chat with the newest message").isEqualTo("general");

            // 11. Log out: back to the login screen; the session is gone, here and on the server.
            String savedToken = store.lastAccount().orElseThrow().token();
            onFx(() -> {
                button(again, "settings").fire();
                button(again, "logout").fire();
                return null;
            });
            waitUntil(again, "login screen after logout", () -> node(again, "username") != null);
            assertThat(store.accounts()).isEmpty();
            assertThatThrownBy(() -> new JointApi(transport, address, savedToken).me())
                    .isInstanceOfSatisfying(ApiException.class, e -> assertThat(e.code()).isEqualTo("unauthorized"));
            onFx(() -> {
                text(again, "username").setText("desktop-user");
                text(again, "password").setText("wrong-password");
                button(again, "login").fire();
                return null;
            });
            waitUntil(again, "wrong password explained", () -> label(again, "loginError").getText().equals("Wrong user name or password"));
            screenshot(again, "12-login-error");
        } finally {
            close(app, stage);
            if (secondRun != null) {
                close(secondRun, secondStage);
            }
            server.stop();
        }
    }

    @Test
    void roleIsShownAGuestIsLimitedAndAnAdministratorChangesRoles(@TempDir Path roleData, @TempDir Path roleConfig)
            throws Exception {
        int port = ServerProcess.freePort();
        ServerProcess server = ServerProcess.start(port, roleData);
        ServerAddress address = new ServerAddress("test", "localhost", port);
        Transport transport = newTransport();
        // The first user of a server owns it. Here the owner acts through the client library,
        // and the window belongs to a user who registers later.
        String bossToken = new AuthClient(transport, address).register("boss", "password-1").token();
        JointApi boss = new JointApi(transport, address, bossToken);
        new AuthClient(transport, address).register("newbie", "password-1");
        long general = boss.chats().stream().filter(chat -> ChatKinds.GENERAL.equals(chat.kind())).findFirst().orElseThrow().id();
        JointDesktopApp app = new JointDesktopApp(quiet(new ClientStore(roleConfig)));
        Stage stage = open(app);
        try {
            waitUntil(app, "search finished", () -> !button(app, "searchAgain").isDisabled());
            onFx(() -> {
                text(app, "address").setText("localhost:" + port);
                button(app, "connectManual").fire();
                return null;
            });
            waitUntil(app, "login screen", () -> node(app, "username") != null);
            onFx(() -> {
                text(app, "username").setText("ui-user");
                text(app, "password").setText("password-1");
                button(app, "register").fire();
                return null;
            });

            // 1. A member: the role is shown, everything is offered.
            waitUntil(app, "online as a member", () -> statusText(app).equals("online")
                    && label(app, "role").getText().endsWith("member"));
            assertThat(onFx(() -> shown(app, "people") && shown(app, "newChat") && shown(app, "newGroup"))).isTrue();
            waitUntil(app, "general chat listed", () -> chats(app).size() == 1);
            onFx(() -> {
                chatList(app).getSelectionModel().select(0);
                return null;
            });
            waitUntil(app, "general chat open", () -> label(app, "chatTitle").getText().equals("#general"));
            send(app, "written as a member");
            waitUntil(app, "own message shown", () -> shownTexts(app).contains("written as a member"));

            // 2. The owner makes this user a guest: the window says so at once, the general chat
            // can still be read but not written to, and nothing a guest may not do is offered.
            boss.setRole("ui-user", Roles.GUEST);
            waitUntil(app, "shown as a guest", () -> label(app, "role").getText().endsWith("guest"));
            assertThat(onFx(() -> label(app, "toast").getText())).isEqualTo("Your role on this server is now: guest");
            assertThat(onFx(() -> text(app, "messageInput").isDisabled() && button(app, "send").isDisabled())).isTrue();
            assertThat(onFx(() -> text(app, "messageInput").getPromptText()))
                    .isEqualTo("Guests can read this chat, but not write to it.");
            assertThat(onFx(() -> shown(app, "people") || shown(app, "newChat") || shown(app, "newGroup")))
                    .as("nothing a guest may not do is offered").isFalse();
            BlockingQueue<ChatMessagePayload> bossReceived = new LinkedBlockingQueue<>();
            try (ChatConnection bossConnection = ChatConnection.open(transport, address, bossToken, new Collecting(bossReceived))) {
                bossConnection.sendMessage(general, "News for everyone");
                waitUntil(app, "a guest still reads", () -> shownTexts(app).contains("News for everyone"));
                screenshot(app, "13-guest-reads-only");

                // A dialog that someone else has started: there the guest writes.
                long direct = boss.openDirect("ui-user").id();
                waitUntil(app, "dialog listed", () -> chats(app).stream().anyMatch(chat -> chat.id() == direct));
                onFx(() -> {
                    for (ChatSummary chat : chatList(app).getItems()) {
                        if (chat.id() == direct) {
                            chatList(app).getSelectionModel().select(chat);
                        }
                    }
                    return null;
                });
                waitUntil(app, "dialog open", () -> label(app, "chatTitle").getText().equals("boss"));
                assertThat(onFx(() -> text(app, "messageInput").isDisabled())).isFalse();
                send(app, "Thank you");
                waitFor(bossReceived, "Thank you");
            }

            // 3. Made an administrator: the list of people shows the roles and offers what an
            // administrator may change, which is not the owner's role and not "administrator".
            boss.setRole("ui-user", Roles.ADMIN);
            waitUntil(app, "shown as an administrator", () -> label(app, "role").getText().endsWith("administrator")
                    && shown(app, "people") && shown(app, "newChat"));
            onFx(() -> {
                button(app, "people").fire();
                return null;
            });
            waitUntil(app, "people listed", () -> node(app, "roleOf-boss") != null && node(app, "roleOf-newbie") != null);
            assertThat(onFx(() -> label(app, "ownRole").getText())).isEqualTo("administrator");
            assertThat(onFx(() -> label(app, "roleOf-boss").getText())).as("shown, not offered for change").isEqualTo("owner");
            assertThat(onFx(() -> List.copyOf(roleChoice(app, "newbie").getItems()))).containsExactly("member", "guest");
            screenshot(app, "14-people-and-roles");
            onFx(() -> {
                roleChoice(app, "newbie").setValue("guest");
                return null;
            });
            waitForRole(boss, "newbie", Roles.GUEST);
            waitUntil(app, "new role shown", () -> node(app, "roleOf-newbie") instanceof ChoiceBox<?> choice
                    && "guest".equals(choice.getValue()) && label(app, "toast").getText().equals("newbie is now: guest"));
            screenshot(app, "15-role-changed");

            // 4. No longer an administrator while the list is open: the choice is gone.
            boss.setRole("ui-user", Roles.MEMBER);
            waitUntil(app, "roles are only shown", () -> node(app, "roleOf-newbie") instanceof Label
                    && label(app, "ownRole").getText().equals("member"));
            assertThat(boss.users("newbie").get(0).role()).isEqualTo(Roles.GUEST);
        } finally {
            close(app, stage);
            server.stop();
        }
    }

    /**
     * The conversation keeps the newest message in view like a messenger: it opens at the end, an
     * own message and a message that arrives while the user is at the end scroll down, and reading
     * the history (scrolled up, or loading earlier messages) is not interrupted. The bubbles have
     * different heights, which is where a list view scrolls inexactly.
     */
    @Test
    void conversationOpensAtTheEndAndFollowsNewMessages(@TempDir Path scrollData, @TempDir Path scrollConfig)
            throws Exception {
        int port = ServerProcess.freePort();
        ServerProcess server = ServerProcess.start(port, scrollData);
        ServerAddress address = new ServerAddress("test", "localhost", port);
        Transport transport = newTransport();
        String chatterToken = new AuthClient(transport, address).register("chatter", "password-1").token();
        JointApi chatter = new JointApi(transport, address, chatterToken);
        long general = chatter.chats().get(0).id();
        // More than one page of history (50), so that an "earlier messages" link is shown too.
        int written = ProtocolConstants.DEFAULT_HISTORY_PAGE + 12;
        BlockingQueue<ChatMessagePayload> chatterReceived = new LinkedBlockingQueue<>();
        JointDesktopApp app = new JointDesktopApp(quiet(new ClientStore(scrollConfig)));
        Stage stage = open(app);
        try (ChatConnection other = ChatConnection.open(transport, address, chatterToken, new Collecting(chatterReceived))) {
            for (int i = 1; i <= written; i++) {
                other.sendMessage(general, historyText(i));
            }
            waitFor(chatterReceived, historyText(written));

            waitUntil(app, "search finished", () -> !button(app, "searchAgain").isDisabled());
            onFx(() -> {
                text(app, "address").setText("localhost:" + port);
                button(app, "connectManual").fire();
                return null;
            });
            waitUntil(app, "login screen", () -> node(app, "username") != null);
            onFx(() -> {
                text(app, "username").setText("scroll-user");
                text(app, "password").setText("password-1");
                button(app, "register").fire();
                return null;
            });
            waitUntil(app, "online", () -> statusText(app).equals("online"));
            waitUntil(app, "general chat listed", () -> chats(app).size() == 1);

            // 1. Opening the chat shows its end, and it stays there.
            onFx(() -> {
                chatList(app).getSelectionModel().select(0);
                return null;
            });
            waitUntil(app, "history loaded", () -> shownTexts(app).contains(historyText(written)));
            waitUntil(app, "opened at the newest message", () -> newestInView(app));
            afterPulses(app, 5);
            assertThat(onFx(() -> newestInView(app))).as("still at the newest message after opening").isTrue();
            assertThat(onFx(() -> messageFlow(app).getFirstVisibleCell().getIndex())).as("the history is longer than the window")
                    .isGreaterThan(5);
            screenshot(app, "16-chat-opened-at-the-end");

            // 2. An own message scrolls down, also after the server confirmed it.
            send(app, "My own message");
            waitUntil(app, "own message delivered", () -> delivered(app, "My own message"));
            waitFor(chatterReceived, "My own message");
            waitUntil(app, "own message in view", () -> newestInView(app));
            afterPulses(app, 5);
            assertThat(onFx(() -> newestInView(app))).as("still at the own message").isTrue();

            // A message taller than the view: its end is shown in every frame, while it is sent,
            // confirmed and the chat is updated (not first its top and then its end).
            String tall = "A tall message" + "\nwith one more line".repeat(45);
            try (PulseWatch watch = PulseWatch.start(app, () -> !shownTexts(app).contains(tall) || newestInView(app))) {
                send(app, tall);
                waitUntil(app, "tall message delivered", () -> delivered(app, tall));
                waitFor(chatterReceived, tall);
                afterPulses(app, 5);
                assertThat(watch.failedFrames()).as("frames that did not show the end of the tall message").isZero();
                assertThat(watch.frames()).isGreaterThan(5);
            }
            assertThat(onFx(() -> messageFlow(app).getLastVisibleCell().getHeight()))
                    .as("the message is taller than the view").isGreaterThan(onFx(() -> messageFlow(app).getHeight()));

            // 3. A message of the other user while the user is at the end: scrolls down.
            other.sendMessage(general, historyText(written + 1));
            waitUntil(app, "incoming message shown", () -> shownTexts(app).contains(historyText(written + 1)));
            waitUntil(app, "incoming message in view", () -> newestInView(app));
            afterPulses(app, 5);
            assertThat(onFx(() -> newestInView(app))).as("still at the incoming message").isTrue();
            screenshot(app, "17-incoming-message-at-the-end");

            // 4. The user reads the history: a new message does not move the view.
            onFx(() -> {
                messageList(app).scrollTo(10);
                return null;
            });
            afterPulses(app, 3);
            String reading = onFx(() -> firstShown(app));
            assertThat(reading).isNotNull();
            double readingAt = onFx(() -> shownAt(app, reading));
            assertThat(onFx(() -> newestInView(app))).isFalse();
            other.sendMessage(general, historyText(written + 2));
            waitUntil(app, "message while reading shown", () -> shownTexts(app).contains(historyText(written + 2)));
            afterPulses(app, 5);
            assertThat(onFx(() -> shownAt(app, reading))).as("the view stays where the user reads")
                    .isCloseTo(readingAt, within(1.0));
            assertThat(onFx(() -> newestInView(app))).isFalse();

            // A click on the chat that is open already does not interrupt the reading either.
            onFx(() -> {
                chatList(app).fireEvent(new MouseEvent(MouseEvent.MOUSE_CLICKED, 10, 10, 10, 10, MouseButton.PRIMARY, 1,
                        false, false, false, false, false, false, false, false, false, true, null));
                return null;
            });
            afterPulses(app, 5);
            assertThat(onFx(() -> shownAt(app, reading))).as("the view stays after a click on the open chat")
                    .isCloseTo(readingAt, within(1.0));

            // An own message while reading the history: the view goes to it.
            send(app, "Own message while reading");
            waitUntil(app, "own message while reading delivered", () -> delivered(app, "Own message while reading"));
            waitUntil(app, "own message while reading in view", () -> newestInView(app));
            afterPulses(app, 5);
            assertThat(onFx(() -> newestInView(app))).as("still at the own message").isTrue();

            // 5. Loading earlier messages keeps the message that was at the top in place.
            onFx(() -> {
                messageList(app).scrollTo(0);
                return null;
            });
            afterPulses(app, 3);
            String top = onFx(() -> firstShown(app));
            double topAt = onFx(() -> shownAt(app, top));
            int before = shownTexts(app).size();
            onFx(() -> {
                ((Hyperlink) node(app, "earlier")).fire();
                return null;
            });
            waitUntil(app, "earlier messages loaded", () -> shownTexts(app).contains(historyText(1)));
            afterPulses(app, 5);
            assertThat(shownTexts(app).size()).isGreaterThan(before);
            // The link above it is gone (no more history), the message stays where it was on the screen.
            assertThat(onFx(() -> shownAt(app, top))).as("the view stays at the message that was at the top")
                    .isCloseTo(topAt, within(1.0));
            screenshot(app, "18-earlier-messages-loaded");
        } finally {
            close(app, stage);
            server.stop();
        }
    }

    @Test
    void savedAccountsSwitchWithoutThePasswordAndLoggingOutRemovesOnlyOne(@TempDir Path accountsData,
            @TempDir Path accountsConfig) throws Exception {
        int port = ServerProcess.freePort();
        ServerProcess server = ServerProcess.start(port, accountsData);
        ServerAddress address = new ServerAddress("Joint Server", "localhost", port);
        Transport transport = newTransport();
        // Two accounts on one server, saved by earlier logins on this computer (bob the latest).
        ClientStore store = quiet(new ClientStore(accountsConfig, new TickingClock()));
        var alice = new AuthClient(transport, address).register("alice", "password-1");
        store.saveAccount(address, alice.username(), alice.token(), alice.expiresAt());
        var bob = new AuthClient(transport, address).register("bob", "password-2");
        store.saveAccount(address, bob.username(), bob.token(), bob.expiresAt());
        JointDesktopApp app = new JointDesktopApp(store);
        Stage stage = open(app);
        try {
            // 1. Several accounts: the start offers them, the latest first.
            waitUntil(app, "saved accounts", () -> node(app, "accounts") != null);
            assertThat(onFx(() -> accountNames(app))).containsExactly("bob", "alice");
            screenshot(app, "20-saved-accounts");

            // A window of 420 pixels, in Russian: every button keeps its whole label (U7).
            onFx(() -> {
                stage.setWidth(420);
                startLanguage(app).setValue("ru");
                return null;
            });
            waitUntil(app, "narrow accounts in Russian", () -> node(app, "accounts") != null
                    && button(app, "continueAccount").getText().equals("Войти")
                    && whole(app, "continueAccount", "removeAccount", "otherAccount", "otherServer"));
            screenshot(app, "24-saved-accounts-420-ru");
            onFx(() -> {
                button(app, "otherServer").fire();
                return null;
            });
            waitUntil(app, "narrow server choice", () -> node(app, "address") != null
                    && whole(app, "connectSelected", "searchAgain", "connectManual", "savedAccounts"));
            screenshot(app, "25-server-choice-420-ru");
            onFx(() -> {
                button(app, "savedAccounts").fire();
                return null;
            });
            waitUntil(app, "saved accounts again", () -> node(app, "accounts") != null);
            onFx(() -> {
                startLanguage(app).setValue("en");
                stage.setWidth(1020);
                return null;
            });
            waitUntil(app, "wide and English again", () -> button(app, "continueAccount").getText().equals("Log in"));

            // 2. Alice without the password.
            onFx(() -> {
                accountList(app).getSelectionModel().select(1);
                button(app, "continueAccount").fire();
                return null;
            });
            waitUntil(app, "online as alice", () -> statusText(app).equals("online")
                    && label(app, "currentUser").getText().equals("alice"));
            assertThat(store.lastAccount().orElseThrow().username()).isEqualTo("alice");

            // 3. Switch account in the settings: back to the list, then bob, again without the password.
            onFx(() -> {
                button(app, "settings").fire();
                return null;
            });
            waitUntil(app, "settings shown", () -> node(app, "switchAccount") != null);
            screenshot(app, "21-settings-switch-account");
            onFx(() -> {
                button(app, "switchAccount").fire();
                return null;
            });
            waitUntil(app, "saved accounts again", () -> node(app, "accounts") != null);
            assertThat(onFx(() -> accountNames(app))).containsExactly("alice", "bob");
            onFx(() -> {
                accountList(app).getSelectionModel().select(1);
                button(app, "continueAccount").fire();
                return null;
            });
            waitUntil(app, "online as bob", () -> statusText(app).equals("online")
                    && label(app, "currentUser").getText().equals("bob"));
            assertThat(new JointApi(transport, address, alice.token()).me().username())
                    .as("switching kept alice's session").isEqualTo("alice");

            // 4. Bob logs out: only his account is gone, here and on the server; alice is offered.
            onFx(() -> {
                button(app, "settings").fire();
                button(app, "logout").fire();
                return null;
            });
            waitUntil(app, "saved accounts after logout", () -> node(app, "accounts") != null
                    && label(app, "accountsMessage").getText().startsWith("Logged out of Joint Server · bob"));
            assertThat(onFx(() -> accountNames(app))).containsExactly("alice");
            assertThat(store.accounts()).extracting(ClientStore.Profile::username).containsExactly("alice");
            assertThatThrownBy(() -> new JointApi(transport, address, bob.token()).me())
                    .isInstanceOfSatisfying(ApiException.class, e -> assertThat(e.code()).isEqualTo("unauthorized"));
            assertThat(new JointApi(transport, address, alice.token()).me().username()).isEqualTo("alice");
            screenshot(app, "22-after-logout-one-account-left");

            // 5. Alice's session was ended elsewhere: choosing her leads to the login with her name.
            new JointApi(transport, address, alice.token()).logout();
            onFx(() -> {
                button(app, "continueAccount").fire();
                return null;
            });
            waitUntil(app, "login with the name filled in", () -> node(app, "username") != null
                    && text(app, "username").getText().equals("alice")
                    && label(app, "loginError").getText().equals("Your session has ended. Please log in again."));
            assertThat(store.accounts()).singleElement().satisfies(profile -> assertThat(profile.usable()).isFalse());
            screenshot(app, "23-session-ended-name-filled-in");
            onFx(() -> {
                text(app, "password").setText("password-1");
                button(app, "login").fire();
                return null;
            });
            waitUntil(app, "online as alice again", () -> statusText(app).equals("online")
                    && label(app, "currentUser").getText().equals("alice"));
            assertThat(store.lastAccount().orElseThrow().usable()).isTrue();

            // 6. An account whose token has expired here: the login with its name, without asking the
            // server (the token itself would still be accepted there).
            var carol = new AuthClient(transport, address).register("carol", "password-3");
            store.saveAccount(address, carol.username(), carol.token(), java.time.Instant.now().minusSeconds(60));
            onFx(() -> {
                button(app, "settings").fire();
                button(app, "switchAccount").fire();
                return null;
            });
            waitUntil(app, "saved accounts", () -> node(app, "accounts") != null);
            assertThat(onFx(() -> accountNames(app))).containsExactly("carol", "alice");
            onFx(() -> {
                button(app, "continueAccount").fire();
                return null;
            });
            waitUntil(app, "login with carol's name", () -> node(app, "username") != null
                    && text(app, "username").getText().equals("carol")
                    && label(app, "loginError").getText().equals("Your session has ended. Please log in again."));

            // 7. "Other account" leads to an empty login on the same server.
            onFx(() -> {
                button(app, "back").fire();
                return null;
            });
            waitUntil(app, "server choice", () -> node(app, "savedAccounts") != null && node(app, "savedAccounts").isVisible());
            onFx(() -> {
                button(app, "savedAccounts").fire();
                return null;
            });
            waitUntil(app, "saved accounts", () -> node(app, "accounts") != null);
            onFx(() -> {
                button(app, "otherAccount").fire();
                return null;
            });
            waitUntil(app, "empty login", () -> node(app, "username") != null && text(app, "username").getText().isEmpty());
            assertThat(onFx(() -> label(app, "loginServer").getText())).isEqualTo("Joint Server (localhost:" + port + ")");
            onFx(() -> {
                button(app, "back").fire();
                return null;
            });
            waitUntil(app, "server choice", () -> node(app, "savedAccounts") != null && node(app, "savedAccounts").isVisible());
            onFx(() -> {
                button(app, "savedAccounts").fire();
                return null;
            });
            waitUntil(app, "saved accounts", () -> node(app, "accounts") != null);

            // 8. "Remove" pressed twice removes one account: nothing is chosen after the first.
            onFx(() -> {
                button(app, "removeAccount").fire();
                button(app, "removeAccount").fire();
                return null;
            });
            assertThat(store.accounts()).extracting(ClientStore.Profile::username).containsExactly("alice");
            assertThat(onFx(() -> button(app, "removeAccount").isDisabled() && button(app, "continueAccount").isDisabled()))
                    .as("nothing chosen after removing").isTrue();
            // Removing ends the session on the server too (in the background).
            waitUntilRefused(transport, address, carol.token());
            // (alice logged in again in step 5: her token is the one saved then)
            assertThat(new JointApi(transport, address, store.accounts().get(0).token()).me().username()).isEqualTo("alice");

            // 9. The last account removed: the server choice, without the way back to accounts.
            onFx(() -> {
                accountList(app).getSelectionModel().select(0);
                button(app, "removeAccount").fire();
                return null;
            });
            waitUntil(app, "server choice after removing the last account", () -> node(app, "address") != null);
            assertThat(store.accounts()).isEmpty();
            assertThat(onFx(() -> node(app, "savedAccounts").isVisible())).isFalse();
        } finally {
            close(app, stage);
            server.stop();
        }
    }

    /** Messages of different heights: some wrap, some have several lines. */
    private static String historyText(int number) {
        if (number % 4 == 0) {
            return "History " + number + "\nwith a second line\nand a third one";
        }
        if (number % 7 == 0) {
            return "History " + number + " is long enough to wrap over several lines in the bubble, "
                    + "because it goes on and on about nothing in particular, ".repeat(3);
        }
        return "History " + number;
    }

    // --- helpers ----------------------------------------------------------------------------

    @SuppressWarnings("unchecked")
    private static ListView<ChatView.Row> messageList(JointDesktopApp app) {
        return (ListView<ChatView.Row>) node(app, "messages");
    }

    private static VirtualFlow<?> messageFlow(JointDesktopApp app) {
        ListView<ChatView.Row> list = messageList(app);
        return list == null ? null : (VirtualFlow<?>) list.lookup(".virtual-flow");
    }

    /** Whether the newest message is shown in full at the bottom of the conversation. */
    private static boolean newestInView(JointDesktopApp app) {
        VirtualFlow<?> flow = messageFlow(app);
        if (flow == null) {
            return false;
        }
        int count = messageList(app).getItems().size();
        IndexedCell<?> last = flow.getLastVisibleCell();
        return count > 0 && last != null && last.getIndex() == count - 1
                && last.getLayoutY() + last.getHeight() <= flow.getHeight() + 1;
    }

    /** The text of the first message at least partly shown at the top of the conversation. */
    private static String firstShown(JointDesktopApp app) {
        VirtualFlow<?> flow = messageFlow(app);
        IndexedCell<?> first = flow == null ? null : flow.getFirstVisibleCell();
        if (first == null) {
            return null;
        }
        List<ChatView.Row> items = messageList(app).getItems();
        for (int i = first.getIndex(); i < items.size(); i++) {
            if (!items.get(i).isEarlierLink()) {
                return items.get(i).line().text();
            }
        }
        return null;
    }

    /** How far below the top of the conversation a message is shown; NaN if it is not shown. */
    private static double shownAt(JointDesktopApp app, String text) {
        VirtualFlow<?> flow = messageFlow(app);
        IndexedCell<?> first = flow == null ? null : flow.getFirstVisibleCell();
        IndexedCell<?> last = flow == null ? null : flow.getLastVisibleCell();
        if (first == null || last == null) {
            return Double.NaN;
        }
        for (int i = first.getIndex(); i <= last.getIndex(); i++) {
            IndexedCell<?> cell = flow.getVisibleCell(i);
            if (cell != null && cell.getItem() instanceof ChatView.Row row && !row.isEarlierLink()
                    && row.line().text().equals(text)) {
                return cell.getLayoutY();
            }
        }
        return Double.NaN;
    }

    /** Whether a message is shown once, confirmed by the server (it has its id). */
    private static boolean delivered(JointDesktopApp app, String text) {
        List<ChatView.Row> rows = messageList(app).getItems().stream()
                .filter(row -> !row.isEarlierLink() && row.line().text().equals(text)).toList();
        return rows.size() == 1 && rows.get(0).line().messageId() != null
                && rows.get(0).line().delivery() == Messenger.Delivery.DELIVERED;
    }

    /** Checks a condition after the layout of every frame (after the window has done its scrolling). */
    private static final class PulseWatch implements AutoCloseable {
        private final JointDesktopApp app;
        private final Runnable listener;
        private final AtomicInteger frames = new AtomicInteger();
        private final AtomicInteger failed = new AtomicInteger();

        private PulseWatch(JointDesktopApp app, Callable<Boolean> condition) {
            this.app = app;
            this.listener = () -> {
                frames.incrementAndGet();
                try {
                    if (!condition.call()) {
                        failed.incrementAndGet();
                    }
                } catch (Exception e) {
                    failed.incrementAndGet();
                }
                Platform.requestNextPulse();
            };
        }

        static PulseWatch start(JointDesktopApp app, Callable<Boolean> condition) throws Exception {
            PulseWatch watch = new PulseWatch(app, condition);
            onFx(() -> {
                app.scene().addPostLayoutPulseListener(watch.listener);
                Platform.requestNextPulse();
                return null;
            });
            return watch;
        }

        int frames() {
            return frames.get();
        }

        int failedFrames() {
            return failed.get();
        }

        @Override
        public void close() {
            Platform.runLater(() -> app.scene().removePostLayoutPulseListener(listener));
        }
    }

    /** Waits until the window has been laid out a number of times (pending scrolling has happened). */
    private static void afterPulses(JointDesktopApp app, int count) throws Exception {
        CountDownLatch done = new CountDownLatch(count);
        Runnable listener = () -> {
            done.countDown();
            Platform.requestNextPulse();
        };
        onFx(() -> {
            app.scene().addPostLayoutPulseListener(listener);
            Platform.requestNextPulse();
            return null;
        });
        try {
            assertThat(done.await(WAIT.toSeconds(), TimeUnit.SECONDS)).as("layout pulses").isTrue();
        } finally {
            onFx(() -> {
                app.scene().removePostLayoutPulseListener(listener);
                return null;
            });
        }
    }

    /** Whether the user can see a control: it and everything it is inside of are visible. */
    private static boolean shown(JointDesktopApp app, String id) {
        for (Node node = node(app, id); node != null; node = node.getParent()) {
            if (!node.isVisible()) {
                return false;
            }
        }
        return node(app, id) != null;
    }

    @SuppressWarnings("unchecked")
    private static ChoiceBox<String> roleChoice(JointDesktopApp app, String user) {
        return (ChoiceBox<String>) node(app, "roleOf-" + user);
    }

    /** Waits until the server says that a user has a role (asked by another user who may see the list). */
    private static void waitForRole(JointApi asker, String user, String role) throws Exception {
        long deadline = System.nanoTime() + WAIT.toNanos();
        while (!role.equals(asker.users(user).get(0).role())) {
            if (System.nanoTime() > deadline) {
                throw new AssertionError(user + " did not become " + role);
            }
            Thread.sleep(100);
        }
    }

    private static Node node(JointDesktopApp app, String id) {
        return app.scene().lookup("#" + id);
    }

    private static Button button(JointDesktopApp app, String id) {
        return (Button) node(app, id);
    }

    private static Label label(JointDesktopApp app, String id) {
        return (Label) node(app, id);
    }

    private static TextInputControl text(JointDesktopApp app, String id) {
        return (TextInputControl) node(app, id);
    }

    @SuppressWarnings("unchecked")
    private static ChoiceBox<String> languageChoice(JointDesktopApp app) {
        // In the settings sheet; the start screens have one with the same id.
        return (ChoiceBox<String>) node(app, "settingsSheet").lookup("#language");
    }

    @SuppressWarnings("unchecked")
    private static ListView<ChatSummary> chatList(JointDesktopApp app) {
        return (ListView<ChatSummary>) node(app, "chatList");
    }

    /** The language choice of a start screen (the settings sheet has its own). */
    @SuppressWarnings("unchecked")
    private static ChoiceBox<String> startLanguage(JointDesktopApp app) {
        return (ChoiceBox<String>) node(app, "language");
    }

    /**
     * Whether each button shows its whole label (it got at least the width it asked for) and lies
     * inside its containers, at least 16 pixels from the edges of the window.
     */
    private static boolean whole(JointDesktopApp app, String... ids) {
        for (String id : ids) {
            Node control = node(app, id);
            if (control == null || !shown(app, id)
                    || control instanceof Button button && button.getWidth() + 0.5 < button.prefWidth(-1)) {
                return false;
            }
            // Inside every container, and the card keeps its margin to the window (a row too wide
            // for the card pushes it to the edges of the window).
            // The box of the button without its effect: the glow may reach past the container.
            var bounds = control.localToScene(control.getLayoutBounds());
            double right = bounds.getMaxX();
            if (bounds.getMinX() < 16 || right > app.scene().getWidth() - 16
                    || bounds.getMinY() < 16 || bounds.getMaxY() > app.scene().getHeight() - 16) {
                return false;
            }
            for (javafx.scene.Parent parent = control.getParent(); parent != null; parent = parent.getParent()) {
                if (right > parent.localToScene(parent.getLayoutBounds()).getMaxX() + 0.5) {
                    return false;
                }
            }
        }
        return true;
    }

    /** Waits until the server refuses a token (it was revoked in the background). */
    private static void waitUntilRefused(Transport transport, ServerAddress address, String token) throws Exception {
        long deadline = System.nanoTime() + WAIT.toNanos();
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

    @SuppressWarnings("unchecked")
    private static ListView<ClientStore.Profile> accountList(JointDesktopApp app) {
        return (ListView<ClientStore.Profile>) node(app, "accounts");
    }

    private static List<String> accountNames(JointDesktopApp app) {
        return accountList(app).getItems().stream().map(ClientStore.Profile::username).toList();
    }

    @SuppressWarnings("unchecked")
    private static ListView<String> userList(JointDesktopApp app) {
        return (ListView<String>) node(app, "userList");
    }

    private static List<ChatSummary> chats(JointDesktopApp app) {
        ListView<ChatSummary> list = chatList(app);
        return list == null ? List.of() : List.copyOf(list.getItems());
    }

    private static String statusText(JointDesktopApp app) throws Exception {
        return onFx(() -> {
            Node status = node(app, "status");
            return status == null ? "" : ((Label) status).getText();
        });
    }

    /** The texts of the messages in the open conversation, in the order they are shown. */
    @SuppressWarnings("unchecked")
    private static List<String> shownTexts(JointDesktopApp app) {
        ListView<ChatView.Row> list = (ListView<ChatView.Row>) node(app, "messages");
        return list == null ? List.of() : list.getItems().stream().filter(row -> !row.isEarlierLink())
                .map(row -> row.line().text()).toList();
    }

    /** Types a message into the input line and presses the send button. */
    private static void send(JointDesktopApp app, String message) throws Exception {
        onFx(() -> {
            text(app, "messageInput").setText(message);
            button(app, "send").fire();
            return null;
        });
    }

    private static void waitFor(BlockingQueue<ChatMessagePayload> received, String text) throws InterruptedException {
        long deadline = System.nanoTime() + WAIT.toNanos();
        while (received.stream().noneMatch(message -> message.text().equals(text))) {
            if (System.nanoTime() > deadline) {
                throw new AssertionError("The other client did not receive: " + text);
            }
            Thread.sleep(50);
        }
    }

    /** Waits until a condition, evaluated on the JavaFX thread, is true; saves a screenshot if it never is. */
    private void waitUntil(JointDesktopApp app, String what, Callable<Boolean> condition) throws Exception {
        long deadline = System.nanoTime() + WAIT.toNanos();
        while (!onFx(condition)) {
            if (System.nanoTime() > deadline) {
                screenshot(app, "failed-" + what.replaceAll("[^A-Za-z0-9]+", "-"));
                throw new AssertionError("Timed out waiting for: " + what);
            }
            Thread.sleep(100);
        }
    }

    private static void screenshot(JointDesktopApp app, String name) throws Exception {
        afterPulses(app, 2); // virtualized cells settle after language changes and narrow-window navigation
        WritableImage image = onFx(() -> app.scene().snapshot(null));
        int width = (int) image.getWidth();
        int height = (int) image.getHeight();
        BufferedImage png = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        PixelReader pixels = image.getPixelReader();
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                png.setRGB(x, y, pixels.getArgb(x, y));
            }
        }
        ImageIO.write(png, "png", screenshots.resolve(name + ".png").toFile());
    }

    /** Collects the messages the second client receives. */
    private record Collecting(BlockingQueue<ChatMessagePayload> received) implements ChatListener {
        @Override
        public void onMessage(ChatMessagePayload message) {
            received.add(message);
        }

        @Override
        public void onError(ErrorPayload error) {
        }

        @Override
        public void onDisconnected(Disconnect disconnect) {
        }
    }
}
