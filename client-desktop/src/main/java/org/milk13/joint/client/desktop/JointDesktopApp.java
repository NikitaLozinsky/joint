package org.milk13.joint.client.desktop;

import java.util.List;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.layout.StackPane;
import javafx.stage.Stage;
import org.milk13.joint.client.core.ServerAddress;
import org.milk13.joint.client.desktop.shell.MainView;
import org.milk13.joint.client.jvm.ClientStore.Profile;
import org.milk13.joint.client.jvm.ClientStore;
import org.milk13.joint.client.jvm.ClientTransports;
import org.milk13.joint.client.okhttp.OkHttpTransport;
import org.milk13.joint.protocol.api.AuthResponse;

/**
 * JavaFX desktop client: choose a server, log in or register, then chat (general chat, direct
 * chats, groups). The accounts are saved (decision D10): with one saved account the next start
 * continues it without asking again, with several the start shows them to choose from, and the
 * settings switch to another one ("Switch account").
 *
 * <p>All network work runs in the background; the views only change the UI on the JavaFX
 * application thread.
 */
public class JointDesktopApp extends Application {

    private final OkHttpTransport transport;
    private final Background background = new Background();
    private final ClientStore store;
    private final org.milk13.joint.client.core.DiscoverySearch discovery;
    private Ui ui;
    private Scene scene;
    private Stage stage;
    private MainView mainView;

    public JointDesktopApp() {
        this(ClientStore.standard());
    }

    /** For tests: settings and session in a directory of their own. */
    JointDesktopApp(ClientStore store) {
        this(store, new org.milk13.joint.client.core.ServerDiscovery());
    }

    JointDesktopApp(ClientStore store, org.milk13.joint.client.core.DiscoverySearch discovery) {
        this.store = store;
        this.transport = ClientTransports.create(store);
        this.discovery = discovery;
    }

    @Override
    public void start(Stage stage) {
        try {
            openWindow(stage);
        } catch (RuntimeException | Error failure) {
            // JavaFX does not call stop() if start() fails.
            stop();
            throw failure;
        }
    }

    private void openWindow(Stage stage) {
        this.stage = stage;
        ui = new Ui(store, transport, background, discovery);
        scene = new Scene(new StackPane(), 1000, 680);
        Motion.hoverGlow(scene, () -> ui.lessMotion());
        stage.setTitle(Ui.TITLE);
        stage.getIcons().add(Branding.icon());
        stage.setScene(scene);
        stage.setMinWidth(420);
        stage.setMinHeight(520);

        List<Profile> accounts = store.accounts();
        if (accounts.isEmpty()) {
            showServers();
        } else if (accounts.size() == 1) {
            continueWith(accounts.get(0));
        } else {
            showAccounts(null);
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
        try (transport) {
            if (scene != null && scene.getRoot() instanceof ServerView servers) servers.closed();
            closeMain();
        } finally {
            background.shutdown();
        }
    }

    Scene scene() {
        return scene;
    }

    Stage stage() {
        return stage;
    }

    private void show(Parent view) {
        if (scene.getRoot() instanceof ServerView servers) servers.closed();
        scene.setRoot(view);
        ui.applyTheme(scene);
        Motion.rise(view, ui.lessMotion());
    }

    private void showServers() {
        closeMain();
        ServerView view = new ServerView(ui, server -> showLogin(server, null, null), this::showServers,
                () -> showAccounts(null));
        show(view);
        view.search();
    }

    /** The saved accounts to choose from; with none left, the server choice. */
    private void showAccounts(String notice) {
        closeMain();
        if (store.accounts().isEmpty()) {
            showServers();
            return;
        }
        show(new AccountsView(ui, notice, new AccountsView.Choice() {
            @Override
            public void continueWith(Profile profile) {
                JointDesktopApp.this.continueWith(profile);
            }

            @Override
            public void otherAccount(ServerAddress server) {
                showLogin(server, null, null);
            }

            @Override
            public void otherServer() {
                showServers();
            }

            @Override
            public void noAccountsLeft() {
                showServers();
            }
        }, () -> showAccounts(notice)));
    }

    /**
     * @param username the name to fill in (an account whose session has ended), or {@code null}
     */
    private void showLogin(ServerAddress server, String username, String notice) {
        closeMain();
        show(new LoginView(ui, server, username, notice, session -> loggedIn(server, session), this::showServers,
                () -> showLogin(server, username, notice)));
    }

    /** A saved account: on without the password, or to the login with its name if its session has ended. */
    private void continueWith(Profile profile) {
        if (!profile.usable()) {
            showLogin(profile.address(), profile.username(), ui.t("login.sessionEnded"));
            return;
        }
        store.touch(profile);
        showMain(profile);
    }

    private void loggedIn(ServerAddress server, AuthResponse session) {
        showMain(store.saveAccount(server, session.username(), session.token(), session.expiresAt()));
    }

    private void showMain(Profile profile) {
        closeMain();
        ServerAddress server = profile.address();
        mainView = new MainView(ui, stage, server, profile.username(), profile.token(), new MainView.Exit() {
            @Override
            public void loggedOut() {
                // Only this account is removed; with others left, they are offered.
                store.removeAccount(profile);
                if (store.accounts().isEmpty()) {
                    showLogin(server, null, null);
                } else {
                    showAccounts(ui.t("accounts.loggedOut", ui.t("accounts.row", server.name(), profile.username())));
                }
            }

            @Override
            public void sessionEnded() {
                store.forgetToken(profile);
                showLogin(server, profile.username(), ui.t("login.sessionEnded"));
            }

            @Override
            public void switchAccount() {
                showAccounts(null);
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
