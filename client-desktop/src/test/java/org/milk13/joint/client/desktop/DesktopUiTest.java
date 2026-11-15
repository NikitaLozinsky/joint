package org.milk13.joint.client.desktop;

import static org.assertj.core.api.Assertions.assertThat;

import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.Callable;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import javafx.application.Platform;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.TextField;
import javafx.scene.image.PixelReader;
import javafx.scene.image.ImageView;
import javafx.scene.image.WritableImage;
import javafx.stage.Stage;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.junit.jupiter.api.io.TempDir;
import org.milk13.joint.client.core.AuthClient;
import org.milk13.joint.client.core.ChatConnection;
import org.milk13.joint.client.core.ChatListener;
import org.milk13.joint.client.core.ServerAddress;
import org.milk13.joint.client.jvm.JdkTransport;
import org.milk13.joint.client.jvm.ServerProcess;
import org.milk13.joint.protocol.message.ChatMessagePayload;
import org.milk13.joint.protocol.message.ErrorPayload;

/**
 * End-to-end test of the desktop client: the real JavaFX views against the real server JAR
 * (separate process), driven through the controls' ids. Saves a screenshot of each step.
 *
 * <p>Needs a display; on a Linux machine without one: {@code xvfb-run ./gradlew :client-desktop:guiTest}.
 * Only runs with {@code JOINT_GUI_TEST=1}, which the guiTest task sets.
 */
@EnabledIfEnvironmentVariable(named = "JOINT_GUI_TEST", matches = "1")
class DesktopUiTest {

    private static final Duration WAIT = Duration.ofSeconds(20);

    @TempDir
    static Path dataDir;

    private static Path screenshots;

    @BeforeAll
    static void startJavaFx() throws Exception {
        screenshots = Path.of(System.getProperty("joint.screenshotDir", "build/reports/gui-screenshots"));
        Files.createDirectories(screenshots);
        CompletableFuture<Void> started = new CompletableFuture<>();
        Platform.startup(() -> started.complete(null));
        started.get(30, TimeUnit.SECONDS);
        Platform.setImplicitExit(false);
    }

    @AfterAll
    static void stopJavaFx() {
        Platform.exit();
    }

    @Test
    void registerChatSurviveServerRestartAndLogOut() throws Exception {
        int port = ServerProcess.freePort();
        ServerProcess server = ServerProcess.start(port, dataDir);
        JointDesktopApp app = new JointDesktopApp();
        Stage stage = onFx(() -> {
            Stage window = new Stage();
            app.start(window);
            return window;
        });
        try {
            // 1. Server selection: mDNS is off for this server, so the search finds nothing.
            waitUntil("search finished", () -> !button(app, "searchAgain").isDisabled());
            assertThat(onFx(() -> stage.getIcons().getFirst().getWidth())).isEqualTo(256);
            assertThat(onFx(() -> ((ImageView) node(app, "jointLogo")).getImage().isError())).isFalse();
            screenshot(app, "1-server-selection");
            onFx(() -> {
                ((TextField) node(app, "address")).setText("localhost:" + port);
                button(app, "connectManual").fire();
                return null;
            });

            // 2. Login screen: register a new user.
            waitUntil("login screen", () -> node(app, "username") != null);
            assertThat(onFx(() -> ((ImageView) node(app, "jointLogo")).getImage().isError())).isFalse();
            onFx(() -> {
                ((TextField) node(app, "username")).setText("desktop-user");
                ((TextField) node(app, "password")).setText("password-1");
                return null;
            });
            screenshot(app, "2-login");
            onFx(() -> {
                button(app, "register").fire();
                return null;
            });
            waitUntil("connected", () -> statusText(app).startsWith("Connected as desktop-user"));

            // 3. Chat with a second client (the client library, as the TUI uses it).
            ServerAddress address = new ServerAddress("test", "localhost", port);
            JdkTransport transport = new JdkTransport();
            String otherToken = new AuthClient(transport, address).register("other-user", "password-1").token();
            BlockingQueue<ChatMessagePayload> otherReceived = new LinkedBlockingQueue<>();
            try (ChatConnection other = ChatConnection.open(transport, address, otherToken, new Collecting(otherReceived))) {
                other.sendMessage("Hello from another client");
                waitUntil("message from the other client shown", () -> shownTexts(app).contains("Hello from another client"));

                onFx(() -> {
                    ((TextField) node(app, "messageInput")).setText("Hello from the desktop client");
                    button(app, "send").fire();
                    return null;
                });
                waitUntil("own message shown", () -> shownTexts(app).contains("Hello from the desktop client"));
                assertThat(textsOf(otherReceived)).contains("Hello from the desktop client");
            }
            screenshot(app, "3-chat");

            // 4. The server stops: the client shows it and offers Reconnect.
            server.stop();
            waitUntil("disconnected", () -> statusText(app).startsWith("Disconnected"));
            assertThat(onFx(() -> button(app, "send").isDisabled())).as("send disabled while disconnected").isTrue();
            screenshot(app, "4-disconnected");

            // 5. The server is back: Reconnect, the history is not shown twice.
            server = ServerProcess.start(port, dataDir);
            int messagesBefore = onFx(() -> shownTexts(app).size());
            onFx(() -> {
                button(app, "reconnect").fire();
                return null;
            });
            waitUntil("reconnected", () -> statusText(app).startsWith("Connected"));
            Thread.sleep(500); // the history arrives right after connecting
            assertThat(onFx(() -> shownTexts(app).size())).as("no duplicated history").isEqualTo(messagesBefore);
            onFx(() -> {
                ((TextField) node(app, "messageInput")).setText("Back after the restart");
                button(app, "send").fire();
                return null;
            });
            waitUntil("message after restart shown", () -> shownTexts(app).contains("Back after the restart"));
            screenshot(app, "5-reconnected");

            // 6. Log out: back to the server selection.
            onFx(() -> {
                button(app, "logout").fire();
                return null;
            });
            waitUntil("server selection after logout", () -> node(app, "servers") != null);
        } finally {
            onFx(() -> {
                stage.close();
                app.stop();
                return null;
            });
            server.stop();
        }
    }

    // --- helpers ----------------------------------------------------------------------------

    private static Node node(JointDesktopApp app, String id) {
        return app.scene().lookup("#" + id);
    }

    private static Button button(JointDesktopApp app, String id) {
        return (Button) node(app, id);
    }

    private static String statusText(JointDesktopApp app) {
        Node status = node(app, "status");
        return status == null ? "" : ((Label) status).getText();
    }

    @SuppressWarnings("unchecked")
    private static List<String> shownTexts(JointDesktopApp app) {
        ListView<ChatMessagePayload> list = (ListView<ChatMessagePayload>) node(app, "messages");
        return list == null ? List.of() : list.getItems().stream().map(ChatMessagePayload::text).toList();
    }

    private static List<String> textsOf(BlockingQueue<ChatMessagePayload> queue) throws InterruptedException {
        // Wait briefly for messages that are still on the way.
        long deadline = System.nanoTime() + WAIT.toNanos();
        while (queue.stream().noneMatch(m -> m.text().equals("Hello from the desktop client")) && System.nanoTime() < deadline) {
            Thread.sleep(50);
        }
        return queue.stream().map(ChatMessagePayload::text).toList();
    }

    /** Waits until a condition, evaluated on the JavaFX thread, is true. */
    private void waitUntil(String what, Callable<Boolean> condition) throws Exception {
        long deadline = System.nanoTime() + WAIT.toNanos();
        while (!onFx(condition)) {
            if (System.nanoTime() > deadline) {
                throw new AssertionError("Timed out waiting for: " + what);
            }
            Thread.sleep(100);
        }
    }

    /** Runs code on the JavaFX application thread and returns its result. */
    private static <T> T onFx(Callable<T> code) throws Exception {
        CompletableFuture<T> result = new CompletableFuture<>();
        Platform.runLater(() -> {
            try {
                result.complete(code.call());
            } catch (Throwable t) {
                result.completeExceptionally(t);
            }
        });
        return result.get(WAIT.toSeconds(), TimeUnit.SECONDS);
    }

    private static void screenshot(JointDesktopApp app, String name) throws Exception {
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
        public void onDisconnected(String reason) {
        }
    }
}
