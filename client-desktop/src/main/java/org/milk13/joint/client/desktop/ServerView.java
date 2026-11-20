package org.milk13.joint.client.desktop;

import java.io.IOException;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import org.milk13.joint.client.core.ApiException;
import org.milk13.joint.client.core.JointApi;
import org.milk13.joint.client.core.ServerAddress;
import org.milk13.joint.client.core.ServerDiscovery;
import org.milk13.joint.client.jvm.ClientStore.SavedServer;
import org.milk13.joint.protocol.ProtocolConstants;
import org.milk13.joint.protocol.api.ServerInfo;

/**
 * First screen: pick a server found in the local network (mDNS) or used before, or type its
 * address. The address is checked before the next screen: it must be a Joint server that
 * speaks this client's protocol version.
 */
final class ServerView extends StackPane {

    private static final Duration DISCOVERY_TIMEOUT = Duration.ofSeconds(3);

    /** A server in the list, and how the client knows about it. */
    private record Entry(ServerAddress server, boolean discovered) {
    }

    private final Ui ui;
    private final Consumer<ServerAddress> onChosen;
    private final ListView<Entry> servers = new ListView<>();
    private final Label placeholder = new Label();
    private final TextArea details = new TextArea();
    private final Button connectSelected = new Button();
    private final Button searchAgain = new Button();
    private final TextField address = new TextField();
    private final Button connectManual = new Button();
    private final Label error = new Label();
    private boolean busy;

    /** @param onSavedAccounts back to the saved accounts (the button is shown only when there are some) */
    ServerView(Ui ui, Consumer<ServerAddress> onChosen, Runnable onLanguageChanged, Runnable onSavedAccounts) {
        this.ui = ui;
        this.onChosen = onChosen;

        Label title = new Label(ui.t("server.title"));
        title.getStyleClass().add("title");
        Label subtitle = new Label(ui.t("server.subtitle"));
        subtitle.getStyleClass().add("muted");
        subtitle.setWrapText(true);
        VBox titles = new VBox(4, title, subtitle);
        HBox.setHgrow(titles, Priority.ALWAYS);
        HBox header = new HBox(16, Branding.logoView(92), titles);
        header.setAlignment(Pos.CENTER_LEFT);

        servers.setId("servers");
        servers.getStyleClass().add("rows");
        placeholder.getStyleClass().add("muted");
        placeholder.setWrapText(true);
        servers.setPlaceholder(placeholder);
        servers.setPrefHeight(150);
        servers.setCellFactory(list -> new ListCell<>() {
            @Override
            protected void updateItem(Entry entry, boolean empty) {
                super.updateItem(entry, empty);
                if (empty || entry == null) {
                    setGraphic(null);
                    return;
                }
                Label name = new Label(entry.server().name());
                name.getStyleClass().add("heading");
                Label where = new Label(entry.server().authority() + "  ·  "
                        + ui.t(entry.discovered() ? "server.found" : "server.usedBefore"));
                where.getStyleClass().addAll("muted", "small");
                VBox texts = new VBox(1, name, where);
                texts.setMinWidth(0);
                HBox row = new HBox(10, Ui.avatar(entry.server().name(), false, 34), texts);
                row.getStyleClass().add("row");
                row.setAlignment(Pos.CENTER_LEFT);
                setGraphic(row);
                setPrefWidth(0); // the row takes the width of the list instead of widening it
            }
        });
        servers.setOnMouseClicked(event -> {
            if (event.getClickCount() == 2) {
                chooseSelected();
            }
        });
        connectSelected.setText(ui.t("server.connect"));
        connectSelected.setId("connectSelected");
        connectSelected.getStyleClass().add("primary");
        connectSelected.setOnAction(event -> chooseSelected());
        searchAgain.setText(ui.t("server.searchAgain"));
        searchAgain.setId("searchAgain");
        searchAgain.setOnAction(event -> search());

        // Shown when nothing was found: what happened on each network interface.
        details.setId("discoveryDetails");
        details.getStyleClass().add("details");
        details.setEditable(false);
        details.setPrefRowCount(5);
        details.setVisible(false);
        details.setManaged(false);

        Label manual = new Label(ui.t("server.manual"));
        manual.getStyleClass().add("heading");
        address.setId("address");
        address.setPromptText(ui.t("server.addressPrompt"));
        address.setOnAction(event -> chooseManual());
        HBox.setHgrow(address, Priority.ALWAYS);
        connectManual.setText(ui.t("server.connect"));
        connectManual.setId("connectManual");
        connectManual.getStyleClass().add("primary");
        connectManual.setOnAction(event -> chooseManual());

        error.setId("serverError");
        error.getStyleClass().add("error-text");
        error.setWrapText(true);

        Button savedAccounts = new Button(ui.t("server.savedAccounts"));
        savedAccounts.setId("savedAccounts");
        savedAccounts.getStyleClass().add("ghost");
        savedAccounts.setOnAction(event -> onSavedAccounts.run());
        boolean hasAccounts = !ui.store.accounts().isEmpty();
        savedAccounts.setVisible(hasAccounts);
        savedAccounts.setManaged(hasAccounts);
        for (Button button : new Button[] {connectSelected, searchAgain, connectManual, savedAccounts}) {
            button.setMinWidth(Region.USE_PREF_SIZE); // the whole label, never "..."
        }

        Label found = new Label(ui.t("server.list"));
        found.getStyleClass().add("heading");
        StartScreen.arrange(this, ui, onLanguageChanged,
                header,
                found,
                servers,
                new HBox(8, connectSelected, searchAgain),
                details,
                manual,
                new HBox(8, address, connectManual),
                error,
                // Back to the saved accounts, in a row of its own (narrow windows).
                savedAccounts);
        showServers(List.of());
        updateButtons();
        servers.getSelectionModel().selectedItemProperty().addListener((observable, before, now) -> updateButtons());
    }

    /** Searches the local network in the background (takes a few seconds). */
    void search() {
        searchAgain.setDisable(true);
        placeholder.setText(ui.t("server.searching"));
        details.setVisible(false);
        details.setManaged(false);
        ui.background.run(() -> new ServerDiscovery().search(DISCOVERY_TIMEOUT),
                result -> {
                    searchAgain.setDisable(false);
                    showServers(result.servers());
                    if (result.servers().isEmpty()) {
                        placeholder.setText(ui.t("server.noneFound"));
                        details.setText(result.describe());
                        details.setVisible(true);
                        details.setManaged(true);
                    }
                },
                failure -> {
                    searchAgain.setDisable(false);
                    placeholder.setText(ui.t("server.searchFailed", Background.describe(failure)));
                });
    }

    /** The servers found in the network, then the ones used before that were not found again. */
    private void showServers(List<ServerAddress> discovered) {
        List<Entry> entries = new ArrayList<>();
        discovered.forEach(server -> entries.add(new Entry(server, true)));
        for (SavedServer recent : ui.store.servers()) {
            boolean listed = entries.stream().anyMatch(entry -> entry.server().sameServer(recent.address()));
            if (!listed) {
                entries.add(new Entry(recent.address(), false));
            }
        }
        servers.getItems().setAll(entries);
        if (!entries.isEmpty()) {
            servers.getSelectionModel().selectFirst();
        }
    }

    private void chooseSelected() {
        Entry selected = servers.getSelectionModel().getSelectedItem();
        if (selected != null) {
            check(selected.server());
        }
    }

    private void chooseManual() {
        try {
            check(ServerAddress.parse(address.getText()));
        } catch (IllegalArgumentException e) {
            error.setText(ui.t("server.badAddress", address.getText().strip()));
        }
    }

    /** Asks the address whether it is a Joint server this client can talk to; continues if so. */
    private void check(ServerAddress server) {
        if (busy) {
            return;
        }
        busy = true;
        updateButtons();
        error.getStyleClass().remove("error-text");
        error.setText(ui.t("server.checking", server.authority()));
        ui.background.run(() -> new JointApi(ui.transport, server, null).serverInfo(),
                info -> {
                    busy = false;
                    updateButtons();
                    if (info.protocolVersion() != ProtocolConstants.PROTOCOL_VERSION) {
                        showError(ui.t("server.version", server.authority(), info.protocolVersion(),
                                ProtocolConstants.PROTOCOL_VERSION));
                    } else {
                        onChosen.accept(server.withName(nameOf(info, server)));
                    }
                },
                failure -> {
                    busy = false;
                    updateButtons();
                    if (failure instanceof ApiException) {
                        showError(ui.t("server.notJoint", server.authority()));
                    } else if (failure instanceof IOException) {
                        showError(ui.t("server.unreachable", server.authority(), Background.describe(failure)));
                    } else {
                        showError(Background.describe(failure));
                    }
                });
    }

    private static String nameOf(ServerInfo info, ServerAddress server) {
        return info.name() == null || info.name().isBlank() ? server.name() : info.name();
    }

    private void showError(String text) {
        if (!error.getStyleClass().contains("error-text")) {
            error.getStyleClass().add("error-text");
        }
        error.setText(text);
    }

    private void updateButtons() {
        connectSelected.setDisable(busy || servers.getSelectionModel().getSelectedItem() == null);
        connectManual.setDisable(busy);
    }
}
