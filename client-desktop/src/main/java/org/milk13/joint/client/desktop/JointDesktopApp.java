package org.milk13.joint.client.desktop;

import javafx.application.Application;
import javafx.application.Platform;
import javafx.scene.Scene;
import javafx.scene.layout.StackPane;
import javafx.stage.Stage;
import org.milk13.joint.client.core.ServerAddress;
import org.milk13.joint.client.jvm.JdkTransport;
import org.milk13.joint.protocol.api.AuthResponse;

/**
 * JavaFX desktop client: choose a server, log in or register, chat in #general.
 *
 * <p>All network work runs in the background ({@link Background}); the views only change the
 * UI on the JavaFX application thread.
 */
public class JointDesktopApp extends Application {

    private final JdkTransport transport = new JdkTransport();
    private final Background background = new Background();
    private Scene scene;
    private ChatView chatView;

    @Override
    public void start(Stage stage) {
        scene = new Scene(new StackPane(), 760, 540);
        stage.setTitle("Joint");
        stage.getIcons().add(Branding.icon());
        stage.setScene(scene);
        stage.setMinWidth(520);
        stage.setMinHeight(400);
        showServerSelection();
        stage.show();
        // Some window managers (seen with openbox) ignore the size requested before the window
        // is shown and open it at its minimum size; setting the size again afterwards works.
        Platform.runLater(() -> {
            stage.setWidth(780);
            stage.setHeight(580);
        });
    }

    /** Called by JavaFX when the window is closed: close the connection properly. */
    @Override
    public void stop() {
        if (chatView != null) {
            chatView.closeAndWait();
        }
        background.shutdown();
    }

    Scene scene() {
        return scene;
    }

    private void showServerSelection() {
        ServerView view = new ServerView(background, this::showLogin);
        scene.setRoot(view);
        view.search();
    }

    private void showLogin(ServerAddress server) {
        scene.setRoot(new LoginView(transport, background, server,
                session -> showChat(server, session), this::showServerSelection));
    }

    private void showChat(ServerAddress server, AuthResponse session) {
        chatView = new ChatView(transport, background, server, session, () -> {
            chatView = null;
            showServerSelection();
        });
        scene.setRoot(chatView);
        chatView.connect();
    }
}
