package org.milk13.joint.client.desktop;

import java.io.IOException;
import java.util.function.Consumer;
import java.util.regex.Pattern;
import javafx.application.Platform;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import org.milk13.joint.client.core.AuthClient;
import org.milk13.joint.client.core.JointApi;
import org.milk13.joint.client.core.ServerAddress;
import org.milk13.joint.protocol.ProtocolConstants.RegistrationModes;
import org.milk13.joint.protocol.api.AuthResponse;

/** Second screen: log in or register on the chosen server. */
final class LoginView extends StackPane {

    /** The server's rule for user names, checked here first to explain it in the user's language. */
    private static final Pattern USERNAME = Pattern.compile("[A-Za-z0-9._-]{3,32}");
    private static final int MIN_PASSWORD_LENGTH = 8;

    private final Ui ui;
    private final AuthClient auth;
    private final Consumer<AuthResponse> onLoggedIn;
    private final TextField username = new TextField();
    private final PasswordField password = new PasswordField();
    private final TextField inviteCode = new TextField();
    private final VBox inviteBox = new VBox(5);
    private final Label registrationNote = new Label();
    private final Button login = new Button();
    private final Button register = new Button();
    private final Label message = new Label();

    /**
     * @param knownUser the user name to fill in (a saved account whose session has ended), or {@code null}
     * @param notice    why the login is shown (session ended), or {@code null}
     */
    LoginView(Ui ui, ServerAddress server, String knownUser, String notice, Consumer<AuthResponse> onLoggedIn,
              Runnable onOtherServer, Runnable onLanguageChanged) {
        this.ui = ui;
        this.auth = new AuthClient(ui.transport, server);
        this.onLoggedIn = onLoggedIn;

        var title = Ui.screenTitle(ui.t("login.title"));
        Label where = new Label(server.toString());
        where.setId("loginServer");
        where.getStyleClass().add("muted");
        where.setWrapText(true);
        VBox titles = new VBox(4, title, where);
        HBox.setHgrow(titles, Priority.ALWAYS);
        HBox header = new HBox(16, Branding.logoView(92), titles);
        header.setAlignment(Pos.CENTER_LEFT);

        username.setId("username");
        username.setPromptText(ui.t("login.usernameRule"));
        password.setId("password");
        password.setPromptText(ui.t("login.passwordRule"));
        inviteCode.setId("inviteCode");
        inviteCode.setPromptText(ui.t("login.invitePrompt"));
        Label usernameLabel = Ui.caption(ui.t("login.username"));
        Label passwordLabel = Ui.caption(ui.t("login.password"));
        inviteBox.getChildren().setAll(Ui.caption(ui.t("login.inviteCode")), inviteCode);
        inviteBox.setVisible(false);
        inviteBox.setManaged(false);
        registrationNote.setId("registrationNote");
        registrationNote.setText(ui.t("login.registrationClosed"));
        registrationNote.getStyleClass().addAll("muted", "small");
        registrationNote.setWrapText(true);
        registrationNote.setVisible(false);
        registrationNote.setManaged(false);

        login.setText(ui.t("login.logIn"));
        login.setId("login");
        login.getStyleClass().add("primary");
        login.setDefaultButton(true);
        login.setOnAction(event -> submit(false));
        register.setText(ui.t("login.register"));
        register.setId("register");
        register.setOnAction(event -> submit(true));
        Button back = new Button(ui.t("login.otherServer"));
        back.setId("back");
        back.getStyleClass().add("ghost");
        back.setOnAction(event -> onOtherServer.run());
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Label hint = new Label(ui.t("login.hint"));
        hint.getStyleClass().addAll("muted", "small");
        hint.setWrapText(true);
        Label unencrypted = new Label(ui.t("login.unencrypted"));
        unencrypted.getStyleClass().addAll("notice", "small");
        unencrypted.setWrapText(true);
        unencrypted.setMaxWidth(Double.MAX_VALUE);
        unencrypted.setVisible(!server.secure());
        unencrypted.setManaged(!server.secure());

        message.setId("loginError");
        message.setWrapText(true);
        message.setMaxWidth(Double.MAX_VALUE);
        StateView.showInline(message, null, notice);

        StartScreen.arrange(this, ui, onLanguageChanged,
                header,
                new VBox(5, usernameLabel, username),
                new VBox(5, passwordLabel, password),
                inviteBox,
                registrationNote,
                new HBox(8, login, register, spacer, back),
                hint,
                message,
                unencrypted);
        ui.background.run(() -> new JointApi(ui.transport, server, null).serverInfo(),
                info -> applyRegistrationMode(info.registration()),
                ignored -> { });
        if (knownUser != null) {
            username.setText(knownUser);
            Platform.runLater(password::requestFocus);
        } else {
            Platform.runLater(username::requestFocus);
        }
    }

    private void submit(boolean isRegistration) {
        String name = username.getText().strip();
        String secret = password.getText();
        // The same rules as on the server, explained before the request is sent.
        if (isRegistration && !USERNAME.matcher(name).matches()) {
            showError(StateView.Kind.ERROR, ui.t("login.username") + ": " + ui.t("login.usernameRule"));
            return;
        }
        if (isRegistration && secret.length() < MIN_PASSWORD_LENGTH) {
            showError(StateView.Kind.ERROR, ui.t("login.password") + ": " + ui.t("login.passwordRule"));
            return;
        }
        if (name.isEmpty() || secret.isEmpty()) {
            showError(StateView.Kind.ERROR, ui.t("login.empty"));
            return;
        }
        setBusy(true);
        StateView.showInline(message, StateView.Kind.LOADING, ui.t("login.wait"));
        String invite = inviteCode.getText().strip();
        ui.background.run(() -> isRegistration ? auth.register(name, secret, invite) : auth.login(name, secret),
                response -> {
                    setBusy(false);
                    StateView.showInline(message, null, null);
                    onLoggedIn.accept(response);
                },
                failure -> {
                    setBusy(false);
                    StateView.Kind kind = failure instanceof IOException ? StateView.Kind.OFFLINE : StateView.Kind.ERROR;
                    showError(kind, ui.messages().error(failure));
                });
    }

    private void applyRegistrationMode(String mode) {
        boolean closed = RegistrationModes.CLOSED.equals(mode);
        boolean invite = RegistrationModes.INVITE.equals(mode);
        register.setVisible(!closed);
        register.setManaged(!closed);
        registrationNote.setVisible(closed);
        registrationNote.setManaged(closed);
        inviteBox.setVisible(invite);
        inviteBox.setManaged(invite);
    }

    private void showError(StateView.Kind kind, String text) {
        StateView.showInline(message, kind, text);
    }

    private void setBusy(boolean busy) {
        login.setDisable(busy);
        register.setDisable(busy);
    }
}
