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
import org.milk13.joint.client.core.ProbeResult.Decision;
import org.milk13.joint.client.core.ServerAddress;
import org.milk13.joint.client.core.ServerDiscovery;
import org.milk13.joint.client.jvm.ClientStore.SavedServer;
import org.milk13.joint.client.jvm.ServerTrustCheck;
import org.milk13.joint.protocol.ProtocolConstants;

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
    private final StateView placeholder;
    private final TextArea details = new TextArea();
    private final Button connectSelected = new Button();
    private final Button searchAgain = new Button();
    private final TextField address = new TextField();
    private final Button connectManual = new Button();
    private final Label error = new Label();
    private final StackPane trustOverlay = new StackPane();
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
        this.placeholder = new StateView(ui, "serversPlaceholder", null);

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
        servers.setPlaceholder(placeholder);
        servers.setPrefHeight(160);
        servers.setMinHeight(110);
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
        error.setWrapText(true);
        error.setMaxWidth(Double.MAX_VALUE);
        StateView.showInline(error, null, null);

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
        trustOverlay.setId("trustOverlay");
        trustOverlay.getStyleClass().add("shade");
        trustOverlay.setVisible(false);
        trustOverlay.setManaged(false);
        trustOverlay.setPadding(new javafx.geometry.Insets(16));
        trustOverlay.setOnMouseClicked(event -> {
            if (event.getTarget() == trustOverlay) {
                closeTrustOverlay();
            }
        });
        addEventFilter(javafx.scene.input.KeyEvent.KEY_PRESSED, event -> {
            if (event.getCode() == javafx.scene.input.KeyCode.ESCAPE && trustOverlay.isVisible()) {
                closeTrustOverlay();
                event.consume();
            }
        });
        getChildren().add(trustOverlay);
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
        placeholder.show(StateView.Kind.LOADING, ui.t("server.searching"));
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
                    if (found.isEmpty()) placeholder.show(StateView.Kind.EMPTY, ui.t("server.noneFound"));
                }, failure -> {
                    if (request != generation) return;
                    searchAgain.setDisable(false);
                    searchFailure = Background.describe(failure);
                    StateView.Kind kind = failure instanceof IOException ? StateView.Kind.OFFLINE : StateView.Kind.ERROR;
                    placeholder.show(kind, ui.t("server.searchFailed", searchFailure));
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
        placeholder.stop();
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
            checkSelected(selected.server());
        }
    }

    private void chooseManual() {
        String raw = address.getText().strip();
        try {
            ServerAddress parsed = ServerAddress.parse(raw);
            checkManual(raw, parsed);
        } catch (IllegalArgumentException e) {
            showError(StateView.Kind.ERROR, ui.t("server.badAddress", raw));
        }
    }

    private void checkSelected(ServerAddress server) {
        runProbe(server.authority(), () -> ServerTrustCheck.evaluate(ui.store, server));
    }

    private void checkManual(String rawInput, ServerAddress parsed) {
        runProbe(parsed.authority(), () -> ServerTrustCheck.evaluate(ui.store, rawInput));
    }

    /** Probes the server anonymously per C6 and shows a confirmation sheet whenever trust is not yet pinned. */
    private void runProbe(String authority, java.util.concurrent.Callable<ServerTrustCheck.Evaluation> probeTask) {
        if (busy) {
            return;
        }
        busy = true;
        updateButtons();
        StateView.showInline(error, StateView.Kind.LOADING, ui.t("server.checking", authority));
        ui.background.run(probeTask::call,
                eval -> {
                    busy = false;
                    updateButtons();
                    if (eval.decision() == Decision.UNREACHABLE) {
                        String failure = eval.probe().failure();
                        if (ApiException.class.getSimpleName().equals(failure)) {
                            showError(StateView.Kind.ERROR, ui.t("server.notJoint", authority));
                        } else {
                            showError(StateView.Kind.OFFLINE, ui.t("server.unreachable", authority,
                                    failure == null ? "" : failure));
                        }
                        return;
                    }
                    if (eval.protocolMismatch()) {
                        showError(StateView.Kind.ERROR, ui.t("server.version", authority,
                                eval.probe().info().protocolVersion(), ProtocolConstants.PROTOCOL_VERSION));
                        return;
                    }
                    StateView.showInline(error, null, null);
                    if (!eval.requiresPrompt()) {
                        onChosen.accept(eval.resolved());
                    } else {
                        showTrustSheet(eval);
                    }
                },
                failure -> {
                    busy = false;
                    updateButtons();
                    if (failure instanceof ApiException) {
                        showError(StateView.Kind.ERROR, ui.t("server.notJoint", authority));
                    } else if (failure instanceof IOException) {
                        showError(StateView.Kind.OFFLINE, ui.t("server.unreachable", authority, Background.describe(failure)));
                    } else {
                        showError(StateView.Kind.ERROR, Background.describe(failure));
                    }
                });
    }

    void showTrustSheet(ServerTrustCheck.Evaluation eval) {
        TrustSheet sheet = new TrustSheet(ui, eval, () -> {
            try {
                ServerAddress accepted = ServerTrustCheck.accept(ui.store, eval);
                closeTrustOverlay();
                onChosen.accept(accepted);
            } catch (RuntimeException e) {
                closeTrustOverlay();
                showError(StateView.Kind.ERROR, Background.describe(e));
            }
        }, this::closeTrustOverlay);
        trustOverlay.getChildren().setAll(sheet);
        trustOverlay.setVisible(true);
        trustOverlay.setManaged(true);
    }

    private void closeTrustOverlay() {
        trustOverlay.getChildren().clear();
        trustOverlay.setVisible(false);
        trustOverlay.setManaged(false);
    }

    private void showError(StateView.Kind kind, String text) {
        StateView.showInline(error, kind, text);
    }

    private void updateButtons() {
        connectSelected.setDisable(busy || servers.getSelectionModel().getSelectedItem() == null);
        connectManual.setDisable(busy);
    }
}
