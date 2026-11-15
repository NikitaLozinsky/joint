package org.milk13.joint.client.desktop;

import java.time.Duration;
import java.util.function.Consumer;
import javafx.geometry.Pos;
import javafx.geometry.Insets;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import org.milk13.joint.client.core.ServerAddress;
import org.milk13.joint.client.core.ServerDiscovery;

/** First screen: pick a server found in the local network (mDNS), or type its address. */
final class ServerView extends VBox {

    private static final Duration DISCOVERY_TIMEOUT = Duration.ofSeconds(3);

    private final Background background;
    private final Consumer<ServerAddress> onChosen;
    private final ListView<ServerAddress> servers = new ListView<>();
    private final Label placeholder = new Label();
    private final TextArea details = new TextArea();
    private final Button searchAgain = new Button("Search again");
    private final TextField address = new TextField();
    private final Label error = new Label();

    ServerView(Background background, Consumer<ServerAddress> onChosen) {
        this.background = background;
        this.onChosen = onChosen;

        Label title = new Label("Choose a Joint server");
        title.setStyle("-fx-font-size: 18px; -fx-font-weight: bold;");
        HBox header = new HBox(14, Branding.logoView(96), title);
        header.setAlignment(Pos.CENTER_LEFT);

        servers.setId("servers");
        servers.setPlaceholder(placeholder);
        servers.setPrefHeight(160);
        servers.setOnMouseClicked(event -> {
            if (event.getClickCount() == 2) {
                chooseSelected();
            }
        });
        Button connectSelected = new Button("Connect");
        connectSelected.setId("connectSelected");
        connectSelected.disableProperty().bind(servers.getSelectionModel().selectedItemProperty().isNull());
        connectSelected.setOnAction(event -> chooseSelected());
        searchAgain.setId("searchAgain");
        searchAgain.setOnAction(event -> search());

        // Shown when nothing was found: what happened on each network interface.
        details.setId("discoveryDetails");
        details.setEditable(false);
        details.setPrefRowCount(6);
        details.setStyle("-fx-font-family: monospace;");
        details.setVisible(false);
        details.setManaged(false);

        address.setId("address");
        address.setPromptText("host or host:port, e.g. localhost:8080 or 192.168.1.10");
        address.setOnAction(event -> chooseManual());
        HBox.setHgrow(address, Priority.ALWAYS);
        Button connectManual = new Button("Connect");
        connectManual.setId("connectManual");
        connectManual.setOnAction(event -> chooseManual());

        error.setId("serverError");
        error.setStyle("-fx-text-fill: #b00020;");
        error.setWrapText(true);

        setSpacing(10);
        setPadding(new Insets(16));
        getChildren().addAll(
                header,
                new Label("Servers in the local network:"),
                servers,
                new HBox(8, connectSelected, searchAgain),
                details,
                new Label("Or enter the address manually:"),
                new HBox(8, address, connectManual),
                error);
    }

    /** Searches the local network in the background (takes a few seconds). */
    void search() {
        searchAgain.setDisable(true);
        servers.getItems().clear();
        placeholder.setText("Searching the local network ...");
        details.setVisible(false);
        details.setManaged(false);
        background.run(() -> new ServerDiscovery().search(DISCOVERY_TIMEOUT),
                result -> {
                    searchAgain.setDisable(false);
                    servers.getItems().setAll(result.servers());
                    if (result.servers().isEmpty()) {
                        placeholder.setText("No server found. Search again, or enter the address below.");
                        details.setText(result.describe());
                        details.setVisible(true);
                        details.setManaged(true);
                    } else {
                        servers.getSelectionModel().selectFirst();
                    }
                },
                failure -> {
                    searchAgain.setDisable(false);
                    placeholder.setText("Search failed: " + Background.describe(failure));
                });
    }

    private void chooseSelected() {
        ServerAddress selected = servers.getSelectionModel().getSelectedItem();
        if (selected != null) {
            onChosen.accept(selected);
        }
    }

    private void chooseManual() {
        try {
            onChosen.accept(ServerAddress.parse(address.getText()));
        } catch (IllegalArgumentException e) {
            error.setText(e.getMessage());
        }
    }
}
