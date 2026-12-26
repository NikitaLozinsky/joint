package org.milk13.joint.client.desktop;

import java.io.IOException;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import javafx.geometry.Pos;
import javafx.application.Platform;
import javafx.animation.PauseTransition;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.FlowPane;
import org.milk13.joint.client.core.DiscoveredServer;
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
    private record Entry(ServerAddress server, DiscoveredServer discovery, boolean known) {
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
    private final Button thorough = new Button();
    private final Button why = new Button();
    private final FlowPane rescue = new FlowPane(8, 8);
    private final CheckBox noScan = new CheckBox();
    private final PauseTransition retryDelay = new PauseTransition(javafx.util.Duration.seconds(3));
    private java.util.concurrent.Future<?> searchTask;
    private int generation;
    private List<DiscoveredServer> found = List.of();
    private List<SavedServer> recents;
    private ServerDiscovery.Result latest;
    private String searchFailure;

    /** @param onSavedAccounts back to the saved accounts (the button is shown only when there are some) */
    ServerView(Ui ui, Consumer<ServerAddress> onChosen, Runnable onLanguageChanged, Runnable onSavedAccounts) {
        this.ui = ui;
        this.onChosen = onChosen;
        this.recents = ui.store.servers();

        var title = Ui.screenTitle(ui.t("server.title"));
        Label subtitle = new Label(ui.t("server.subtitle"));
        subtitle.getStyleClass().add("muted");
        subtitle.setWrapText(true);
        VBox titles = new VBox(4, title, subtitle);
        HBox.setHgrow(titles, Priority.ALWAYS);
        HBox header = new HBox(16, Branding.logoView(72), titles);
        header.setAlignment(Pos.CENTER_LEFT);

        servers.setId("servers");
        servers.getStyleClass().add("rows");
        placeholder.getStyleClass().add("muted");
        placeholder.setWrapText(true);
        servers.setPlaceholder(placeholder);
        servers.setPrefHeight(160);
        servers.setMinHeight(90);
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
                Label where = new Label(entry.server().authority() + (entry.known() ? "  ·  " + ui.t("server.usedBefore") : ""));
                where.getStyleClass().addAll("muted", "small");
                where.setWrapText(true);
                String registration = entry.discovery() == null ? null : entry.discovery().registration();
                Label metadata = new Label(ui.t(entry.server().secure() ? "discovery.tls" : "discovery.plain")
                        + "  ·  " + ui.messages().discoveryRegistration(registration));
                metadata.getStyleClass().addAll("muted", "small");
                metadata.setWrapText(true);
                VBox texts = new VBox(1, name, where, metadata);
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
        details.setPrefRowCount(4);
        details.setWrapText(true);
        details.setVisible(false);
        details.setManaged(false);

        noScan.setId("disableSubnetScan");
        noScan.setText(ui.t("discovery.disableScan"));
        noScan.setWrapText(true);
        noScan.setSelected(!ui.store.settings().subnetScan());
        noScan.setOnAction(event -> {
            ui.store.saveSettings(ui.store.settings().withSubnetScan(!noScan.isSelected()));
            search();
        });
        thorough.setId("searchThoroughly");
        thorough.setText(ui.t("discovery.thorough"));
        thorough.setOnAction(event -> search(true));
        why.setId("discoveryWhy");
        why.setText(ui.t("discovery.why"));
        why.setOnAction(event -> {
            boolean show = !details.isVisible();
            details.setVisible(show);
            details.setManaged(show);
            explain();
        });
        rescue.getChildren().setAll(thorough);
        rescue.setVisible(false);
        rescue.setManaged(false);

        Label manual = Ui.caption(ui.t("server.manual"));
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

        Label found = Ui.caption(ui.t("server.list"));
        FlowPane actions = new FlowPane(8, 8, connectSelected, searchAgain);
        VBox network = new VBox(10, found, servers, actions, noScan, rescue);
        ScrollPane networkScroll = new ScrollPane(network);
        networkScroll.setFitToWidth(true);
        networkScroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        networkScroll.setStyle("-fx-background-color: transparent; -fx-background: transparent;");
        networkScroll.setMinHeight(60);
        // Keep the manual address reachable, including at the minimum window size.
        VBox bottom = new VBox(8, why, details, manual, new HBox(8, address, connectManual), error, savedAccounts);
        BorderPane form = new BorderPane(networkScroll, header, null, bottom, null);
        BorderPane.setMargin(header, new javafx.geometry.Insets(0, 0, 12, 0));
        BorderPane.setMargin(bottom, new javafx.geometry.Insets(12, 0, 0, 0));
        form.prefHeightProperty().bind(javafx.beans.binding.Bindings.max(300, heightProperty().subtract(160)));
        StartScreen.arrange(this, ui, onLanguageChanged, form);
        showServers(List.of());
        updateButtons();
        servers.getSelectionModel().selectedItemProperty().addListener((observable, before, now) -> updateButtons());
    }

    void search() { search(false); }

    private void search(boolean thoroughSearch) {
        closed();
        int request = generation;
        recents = ui.store.servers();
        found = List.of();
        latest = null;
        searchFailure = null;
        showServers(found);
        searchAgain.setDisable(true);
        placeholder.setText(ui.t("server.searching"));
        details.setVisible(false);
        details.setManaged(false);
        rescue.setVisible(false);
        rescue.setManaged(false);
        thorough.setDisable(noScan.isSelected());
        retryDelay.setOnFinished(event -> {
            if (request == generation && found.isEmpty()) {
                rescue.setVisible(true);
                rescue.setManaged(true);
            }
        });
        retryDelay.playFromStart();
        boolean scan = !noScan.isSelected();
        searchTask = ui.background.run(() -> ui.discovery.search(DISCOVERY_TIMEOUT, scan, thoroughSearch,
                        result -> Platform.runLater(() -> { if (request == generation) received(result); })),
                result -> {
                    if (request != generation) return;
                    searchAgain.setDisable(false);
                    received(result);
                    if (found.isEmpty()) placeholder.setText(ui.t("server.noneFound"));
                }, failure -> {
                    if (request != generation) return;
                    searchAgain.setDisable(false);
                    searchFailure = Background.describe(failure);
                    placeholder.setText(ui.t("server.searchFailed", searchFailure));
                    explain();
                });
    }

    private void received(ServerDiscovery.Result result) {
        latest = result;
        found = result.servers();
        showServers(found);
        if (!found.isEmpty()) {
            retryDelay.stop();
            rescue.setVisible(false);
            rescue.setManaged(false);
        }
        explain();
    }

    private void explain() {
        details.setText(ui.messages().discoverySummary(latest, !noScan.isSelected()) + "\n\n"
                + ui.t("discovery.technical") + "\n" + (searchFailure != null ? searchFailure : latest == null ? "" : latest.describe()));
    }

    void closed() {
        generation++;
        retryDelay.stop();
        if (searchTask != null) searchTask.cancel(true);
    }

    /** Live metadata updates preserve the user's selected row. */
    private void showServers(List<DiscoveredServer> discovered) {
        Entry selected = servers.getSelectionModel().getSelectedItem();
        List<Entry> entries = new ArrayList<>();
        for (DiscoveredServer server : discovered) {
            boolean known = recents.stream().anyMatch(recent -> recent.address().sameServer(server.address()));
            entries.add(new Entry(server.address(), server, known));
        }
        for (SavedServer recent : recents) {
            if (entries.stream().noneMatch(entry -> entry.server().sameServer(recent.address())))
                entries.add(new Entry(recent.address(), null, true));
        }
        servers.getItems().setAll(entries);
        Entry keep = selected == null ? null : entries.stream()
                .filter(entry -> entry.server().sameServer(selected.server())).findFirst().orElse(null);
        if (keep != null) servers.getSelectionModel().select(keep);
        else if (!entries.isEmpty()) servers.getSelectionModel().selectFirst();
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
