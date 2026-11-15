package org.milk13.joint.client.desktop;

import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.TextField;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import org.milk13.joint.client.core.ApiException;
import org.milk13.joint.client.core.ChatConnection;
import org.milk13.joint.client.core.ChatListener;
import org.milk13.joint.client.core.ServerAddress;
import org.milk13.joint.client.core.transport.Transport;
import org.milk13.joint.protocol.api.AuthResponse;
import org.milk13.joint.protocol.message.ChatMessagePayload;
import org.milk13.joint.protocol.message.ErrorPayload;

/** Third screen: the room #general with its history, the input line and the connection state. */
final class ChatView extends BorderPane {

    /** What the user sees at the top: connecting, connected, or disconnected (with a reason). */
    enum State { CONNECTING, CONNECTED, DISCONNECTED }

    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm").withZone(ZoneId.systemDefault());

    private final Transport transport;
    private final Background background;
    private final ServerAddress server;
    private final AuthResponse session;
    private final Runnable onLogout;

    private final ListView<ChatMessagePayload> messages = new ListView<>();
    private final Label status = new Label();
    private final Label error = new Label();
    private final TextField input = new TextField();
    private final Button send = new Button("Send");
    private final Button reconnect = new Button("Reconnect");

    /** The current connection; written on the UI thread, read by background tasks. */
    private volatile ChatConnection connection;
    /**
     * Counts connection attempts. Events of an older connection (for example its late
     * "disconnected") are ignored, so they cannot change the state of the current one.
     */
    private int generation;
    /** Highest message id shown, so that the history is not repeated after a reconnect. */
    private long lastShownMessageId;
    private State state = State.DISCONNECTED;

    ChatView(Transport transport, Background background, ServerAddress server, AuthResponse session, Runnable onLogout) {
        this.transport = transport;
        this.background = background;
        this.server = server;
        this.session = session;
        this.onLogout = onLogout;

        Label room = new Label("#general");
        room.setStyle("-fx-font-size: 18px; -fx-font-weight: bold;");
        status.setId("status");
        reconnect.setId("reconnect");
        reconnect.setOnAction(event -> connect());
        Button logout = new Button("Log out");
        logout.setId("logout");
        logout.setOnAction(event -> {
            close();
            onLogout.run();
        });
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox header = new HBox(10, room, status, spacer, reconnect, logout);
        header.setAlignment(Pos.CENTER_LEFT);

        messages.setId("messages");
        messages.setPlaceholder(new Label("No messages yet. Say hello!"));
        messages.setCellFactory(list -> new ListCell<>() {
            @Override
            protected void updateItem(ChatMessagePayload message, boolean empty) {
                super.updateItem(message, empty);
                setText(empty || message == null ? null
                        : "[" + TIME.format(message.sentAt()) + "] " + message.author() + ": " + message.text());
                setWrapText(true);
                setPrefWidth(0); // lets long messages wrap instead of widening the list
            }
        });

        input.setId("messageInput");
        input.setPromptText("Message to #general");
        input.setOnAction(event -> sendMessage());
        HBox.setHgrow(input, Priority.ALWAYS);
        send.setId("send");
        send.setOnAction(event -> sendMessage());
        error.setId("chatError");
        error.setStyle("-fx-text-fill: #b00020;");
        error.setWrapText(true);

        setPadding(new Insets(12));
        setTop(header);
        setCenter(messages);
        setBottom(new VBox(6, new HBox(8, input, send), error));
        BorderPane.setMargin(messages, new Insets(8, 0, 8, 0));
        showState(State.DISCONNECTED, "");
    }

    /** Opens (or re-opens) the chat connection in the background. */
    void connect() {
        int attempt = ++generation;
        closeConnection();
        error.setText("");
        showState(State.CONNECTING, "");
        background.run(() -> ChatConnection.open(transport, server, session.token(), new Listener(attempt)),
                opened -> {
                    if (attempt != generation) {
                        opened.close(); // the user meanwhile reconnected or logged out
                        return;
                    }
                    connection = opened;
                    showState(State.CONNECTED, "");
                    input.requestFocus();
                },
                failure -> {
                    if (attempt != generation) {
                        return;
                    }
                    if (failure instanceof ApiException) {
                        showState(State.DISCONNECTED, "the server rejected the session");
                        error.setText(failure.getMessage() + " - please log out and log in again.");
                    } else {
                        showState(State.DISCONNECTED, Background.describe(failure));
                    }
                });
    }

    /** Closes the connection in the background (log out). */
    void close() {
        generation++;
        closeConnection();
    }

    /** Closes the connection and waits until the close message is sent (window closed, app exits). */
    void closeAndWait() {
        generation++;
        ChatConnection old = connection;
        connection = null;
        if (old != null) {
            old.close();
        }
    }

    State state() {
        return state;
    }

    private void closeConnection() {
        ChatConnection old = connection;
        connection = null;
        if (old != null) {
            background.run(() -> {
                old.close();
                return null;
            }, ignored -> { }, ignored -> { });
        }
    }

    private void sendMessage() {
        String text = input.getText();
        ChatConnection current = connection;
        if (text.isBlank() || current == null) {
            return;
        }
        input.clear();
        // The message appears in the list when the server sends it back to everyone.
        background.run(() -> current.sendMessage(text), id -> { },
                failure -> error.setText("Could not send: " + Background.describe(failure)));
    }

    private void showState(State newState, String reason) {
        state = newState;
        switch (newState) {
            case CONNECTING -> status.setText("Connecting to " + server + " ...");
            case CONNECTED -> status.setText("Connected as " + session.username() + " to " + server);
            case DISCONNECTED -> status.setText(reason.isEmpty() ? "Not connected" : "Disconnected: " + reason);
        }
        status.setStyle(newState == State.CONNECTED ? "-fx-text-fill: #1b7e1b;" : "-fx-text-fill: #b00020;");
        boolean connected = newState == State.CONNECTED;
        input.setDisable(!connected);
        send.setDisable(!connected);
        reconnect.setVisible(newState == State.DISCONNECTED);
        reconnect.setManaged(newState == State.DISCONNECTED);
    }

    /** Receives events of one connection attempt; hands them to the UI thread. */
    private final class Listener implements ChatListener {

        private final int attempt;

        Listener(int attempt) {
            this.attempt = attempt;
        }

        @Override
        public void onMessage(ChatMessagePayload message) {
            Platform.runLater(() -> {
                // After a reconnect the server sends the history again; skip what is already shown.
                if (attempt != generation || (message.messageId() != null && message.messageId() <= lastShownMessageId)) {
                    return;
                }
                if (message.messageId() != null) {
                    lastShownMessageId = message.messageId();
                }
                messages.getItems().add(message);
                messages.scrollTo(messages.getItems().size() - 1);
            });
        }

        @Override
        public void onError(ErrorPayload payload) {
            Platform.runLater(() -> {
                if (attempt == generation) {
                    error.setText(payload.message());
                }
            });
        }

        @Override
        public void onDisconnected(String reason) {
            Platform.runLater(() -> {
                if (attempt == generation) {
                    connection = null;
                    showState(State.DISCONNECTED, reason);
                }
            });
        }
    }
}
