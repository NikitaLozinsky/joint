package org.milk13.joint.client.desktop;

import java.util.function.Consumer;
import javafx.geometry.Pos;
import javafx.geometry.Insets;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import org.milk13.joint.client.core.ApiException;
import org.milk13.joint.client.core.AuthClient;
import org.milk13.joint.client.core.ServerAddress;
import org.milk13.joint.client.core.transport.Transport;
import org.milk13.joint.protocol.api.AuthResponse;

/** Second screen: log in or register on the chosen server. */
final class LoginView extends VBox {

    private final AuthClient auth;
    private final Background background;
    private final Consumer<AuthResponse> onLoggedIn;
    private final TextField username = new TextField();
    private final PasswordField password = new PasswordField();
    private final Button login = new Button("Log in");
    private final Button register = new Button("Register");
    private final Label message = new Label();

    LoginView(Transport transport, Background background, ServerAddress server,
              Consumer<AuthResponse> onLoggedIn, Runnable onBack) {
        this.auth = new AuthClient(transport, server);
        this.background = background;
        this.onLoggedIn = onLoggedIn;

        Label title = new Label("Log in to " + server);
        title.setStyle("-fx-font-size: 18px; -fx-font-weight: bold;");
        HBox header = new HBox(16, Branding.logoView(180), title);
        header.setAlignment(Pos.CENTER_LEFT);

        username.setId("username");
        username.setPromptText("3-32 characters: letters, digits, . _ -");
        password.setId("password");
        password.setPromptText("at least 8 characters");
        GridPane form = new GridPane();
        form.setHgap(8);
        form.setVgap(8);
        form.addRow(0, new Label("Username"), username);
        form.addRow(1, new Label("Password"), password);

        login.setId("login");
        login.setDefaultButton(true);
        login.setOnAction(event -> submit(false));
        register.setId("register");
        register.setOnAction(event -> submit(true));
        Button back = new Button("Other server");
        back.setId("back");
        back.setOnAction(event -> onBack.run());

        message.setId("loginError");
        message.setStyle("-fx-text-fill: #b00020;");
        message.setWrapText(true);

        setSpacing(12);
        setPadding(new Insets(16));
        getChildren().addAll(header, form, new HBox(8, login, register, back),
                new Label("New here? Choose a name and a password and press Register."), message);
    }

    private void submit(boolean isRegistration) {
        String name = username.getText().trim();
        String secret = password.getText();
        setBusy(true);
        message.setText("Please wait ...");
        background.run(() -> isRegistration ? auth.register(name, secret) : auth.login(name, secret),
                response -> {
                    setBusy(false);
                    onLoggedIn.accept(response);
                },
                failure -> {
                    setBusy(false);
                    message.setText(failure instanceof ApiException
                            ? failure.getMessage()
                            : "Cannot reach the server: " + Background.describe(failure));
                });
    }

    private void setBusy(boolean busy) {
        login.setDisable(busy);
        register.setDisable(busy);
    }
}
