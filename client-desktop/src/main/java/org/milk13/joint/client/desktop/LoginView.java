package org.milk13.joint.client.desktop;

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
import org.milk13.joint.client.core.ServerAddress;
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

        Label title = new Label(ui.t("login.title"));
        title.getStyleClass().add("title");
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
        Label usernameLabel = new Label(ui.t("login.username"));
        usernameLabel.getStyleClass().add("heading");
        Label passwordLabel = new Label(ui.t("login.password"));
        passwordLabel.getStyleClass().add("heading");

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

        message.setId("loginError");
        message.setWrapText(true);
        if (notice != null) {
            message.setText(notice);
        }

        StartScreen.arrange(this, ui, onLanguageChanged,
                header,
                new VBox(5, usernameLabel, username),
                new VBox(5, passwordLabel, password),
                new HBox(8, login, register, spacer, back),
                hint,
                message,
                unencrypted);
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
            showError(ui.t("login.username") + ": " + ui.t("login.usernameRule"));
            return;
        }
        if (isRegistration && secret.length() < MIN_PASSWORD_LENGTH) {
            showError(ui.t("login.password") + ": " + ui.t("login.passwordRule"));
            return;
        }
        if (name.isEmpty() || secret.isEmpty()) {
            showError(ui.t("login.empty"));
            return;
        }
        setBusy(true);
        message.getStyleClass().remove("error-text");
        message.setText(ui.t("login.wait"));
        ui.background.run(() -> isRegistration ? auth.register(name, secret) : auth.login(name, secret),
                response -> {
                    setBusy(false);
                    onLoggedIn.accept(response);
                },
                failure -> {
                    setBusy(false);
                    showError(ui.messages().error(failure));
                });
    }

    private void showError(String text) {
        if (!message.getStyleClass().contains("error-text")) {
            message.getStyleClass().add("error-text");
        }
        message.setText(text);
    }

    private void setBusy(boolean busy) {
        login.setDisable(busy);
        register.setDisable(busy);
    }
}
