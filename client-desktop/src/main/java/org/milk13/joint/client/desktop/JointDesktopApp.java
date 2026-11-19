package org.milk13.joint.client.desktop;

import java.util.Optional;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.layout.StackPane;
import javafx.stage.Stage;
import org.milk13.joint.client.core.ServerAddress;
import org.milk13.joint.client.jvm.ClientStore;
import org.milk13.joint.client.jvm.ClientStore.SavedServer;
import org.milk13.joint.client.jvm.ClientStore.SavedSession;
import org.milk13.joint.client.jvm.JdkTransport;
import org.milk13.joint.protocol.api.AuthResponse;

/**
 * JavaFX desktop client: choose a server, log in or register, then chat (general chat, direct
 * chats, groups). A saved session is continued at the next start without asking again.
 *
 * <p>All network work runs in the background; the views only change the UI on the JavaFX
 * application thread.
 */
public class JointDesktopApp extends Application {

    private final JdkTransport transport = new JdkTransport();
    private final Background background = new Background();
    private final ClientStore store;
    private Ui ui;
    private Scene scene;
    private Stage stage;
    private MainView mainView;

    public JointDesktopApp() {
        this(ClientStore.standard());
    }

    /** For tests: settings and session in a directory of their own. */
    JointDesktopApp(ClientStore store) {
        this.store = store;
    }

    @Override
    public void start(Stage stage) {
        this.stage = stage;
        ui = new Ui(store, transport, background);
        scene = new Scene(new StackPane(), 1000, 680);
        stage.setTitle(Ui.TITLE);
        stage.getIcons().add(Branding.icon());
        stage.setScene(scene);
        stage.setMinWidth(420);
        stage.setMinHeight(520);

        Optional<SavedSession> saved = store.session();
        if (saved.isPresent()) {
            showMain(saved.get().server().address(), saved.get().username(), saved.get().token());
        } else {
            showServers();
        }
        stage.show();
        // Some window managers (seen with openbox) ignore the size requested before the window
        // is shown and open it at its minimum size; setting the size again afterwards works.
        Platform.runLater(() -> {
            stage.setWidth(1020);
            stage.setHeight(700);
        });
    }

    /** Called by JavaFX when the window is closed: close the connection properly. */
    @Override
    public void stop() {
        closeMain();
        background.shutdown();
    }

    Scene scene() {
        return scene;
    }

    Stage stage() {
        return stage;
    }

    private void show(Parent view) {
        scene.setRoot(view);
        ui.applyTheme(scene);
    }

    private void showServers() {
        closeMain();
        ServerView view = new ServerView(ui, server -> showLogin(server, null), this::showServers);
        show(view);
        view.search();
    }

    private void showLogin(ServerAddress server, String notice) {
        closeMain();
        show(new LoginView(ui, server, notice, session -> loggedIn(server, session), this::showServers,
                () -> showLogin(server, notice)));
    }

    private void loggedIn(ServerAddress server, AuthResponse session) {
        store.rememberServer(server);
        store.saveSession(new SavedSession(SavedServer.of(server), session.username(), session.token(), session.expiresAt()));
        showMain(server, session.username(), session.token());
    }

    private void showMain(ServerAddress server, String username, String token) {
        closeMain();
        mainView = new MainView(ui, stage, server, username, token, new MainView.Exit() {
            @Override
            public void loggedOut() {
                store.clearSession();
                showLogin(server, null);
            }

            @Override
            public void sessionEnded() {
                store.clearSession();
                showLogin(server, ui.t("login.sessionEnded"));
            }
        });
        show(mainView);
        mainView.start();
    }

    private void closeMain() {
        if (mainView != null) {
            mainView.shutDown();
            mainView = null;
        }
    }
}
