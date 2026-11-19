package org.milk13.joint.client.desktop;

import java.util.function.Consumer;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import org.milk13.joint.client.core.JointApi;
import org.milk13.joint.client.core.ServerAddress;
import org.milk13.joint.client.jvm.ClientStore.Profile;

/**
 * The saved accounts ("server · user"): continue one without the password, remove one, log in
 * with another account on the same server, or choose another server. Shown at the start when
 * there are several accounts, and from the settings ("Switch account").
 */
final class AccountsView extends StackPane {

    /** What the user chose on this screen. */
    interface Choice {

        void continueWith(Profile profile);

        /** Log in with another account on this server. */
        void otherAccount(ServerAddress server);

        void otherServer();

        /** The last account was removed. */
        void noAccountsLeft();
    }

    private final Ui ui;
    private final Choice choice;
    private final ListView<Profile> accounts = new ListView<>();
    private final Button continueButton = new Button();
    private final Button remove = new Button();
    private final Button otherAccount = new Button();
    private final Label message = new Label();

    AccountsView(Ui ui, String notice, Choice choice, Runnable onLanguageChanged) {
        this.ui = ui;
        this.choice = choice;

        Label title = new Label(ui.t("accounts.title"));
        title.getStyleClass().add("title");
        title.setWrapText(true); // "Сохранённые аккаунты" is long for a window of 420 pixels
        Label subtitle = new Label(ui.t("accounts.subtitle"));
        subtitle.getStyleClass().add("muted");
        subtitle.setWrapText(true);
        VBox titles = new VBox(4, title, subtitle);
        HBox.setHgrow(titles, Priority.ALWAYS);
        HBox header = new HBox(16, Branding.logoView(92), titles);
        header.setAlignment(Pos.CENTER_LEFT);

        accounts.setId("accounts");
        accounts.getStyleClass().add("rows");
        accounts.setPrefHeight(200);
        Label empty = new Label(ui.t("accounts.none"));
        empty.getStyleClass().add("muted");
        accounts.setPlaceholder(empty);
        accounts.setCellFactory(list -> new ListCell<>() {
            {
                // As wide as the list, never wider: long names end in "..." instead of a scroll bar.
                setPrefWidth(0);
            }

            @Override
            protected void updateItem(Profile profile, boolean isEmpty) {
                super.updateItem(profile, isEmpty);
                if (isEmpty || profile == null) {
                    setGraphic(null);
                    return;
                }
                // The user name first (it tells the accounts apart), then server and address.
                Label name = new Label(profile.username());
                name.getStyleClass().add("heading");
                name.setMinWidth(0);
                String where = profile.server().name() + "  ·  " + profile.address().typed();
                Label details = new Label(profile.usable() ? where : where + "  ·  " + ui.t("accounts.needsPassword"));
                details.getStyleClass().addAll("muted", "small");
                details.setMinWidth(0);
                VBox text = new VBox(1, name, details);
                text.setMinWidth(0);
                HBox.setHgrow(text, Priority.ALWAYS);
                HBox row = new HBox(10, Ui.avatar(profile.username(), false, 34), text);
                row.getStyleClass().add("row");
                row.setAlignment(Pos.CENTER_LEFT);
                row.setMinWidth(0);
                setGraphic(row);
            }
        });
        accounts.setOnMouseClicked(event -> {
            if (event.getClickCount() == 2) {
                continueSelected();
            }
        });

        continueButton.setText(ui.t("accounts.continue"));
        continueButton.setId("continueAccount");
        continueButton.getStyleClass().add("primary");
        continueButton.setDefaultButton(true);
        continueButton.setOnAction(event -> continueSelected());
        remove.setText(ui.t("accounts.remove"));
        remove.setId("removeAccount");
        remove.setOnAction(event -> removeSelected());
        otherAccount.setText(ui.t("accounts.otherAccount"));
        otherAccount.setId("otherAccount");
        otherAccount.setOnAction(event -> {
            Profile selected = accounts.getSelectionModel().getSelectedItem();
            if (selected != null) {
                choice.otherAccount(selected.address());
            }
        });
        Button otherServer = new Button(ui.t("accounts.otherServer"));
        otherServer.setId("otherServer");
        otherServer.getStyleClass().add("ghost");
        otherServer.setOnAction(event -> choice.otherServer());
        for (Button button : new Button[] {continueButton, remove, otherAccount, otherServer}) {
            button.setMinWidth(Region.USE_PREF_SIZE); // the whole label, never "..."
        }
        // The actions on the chosen account, and below them the ways to another one: two rows
        // that also fit a window of 420 pixels.
        HBox chosenActions = new HBox(8, continueButton, remove);
        HBox otherActions = new HBox(8, otherAccount, otherServer);

        message.setId("accountsMessage");
        message.setWrapText(true);
        if (notice != null) {
            message.setText(notice);
        }

        StartScreen.arrange(this, ui, onLanguageChanged,
                header,
                accounts,
                chosenActions,
                otherActions,
                message);
        accounts.getSelectionModel().selectedItemProperty().addListener((observable, before, now) -> updateButtons());
        refresh(true);
    }

    /** Shows the saved accounts; the first is chosen unless {@code chooseFirst} is false. */
    private void refresh(boolean chooseFirst) {
        accounts.getItems().setAll(ui.store.accounts());
        accounts.getSelectionModel().clearSelection();
        if (chooseFirst && !accounts.getItems().isEmpty()) {
            accounts.getSelectionModel().selectFirst();
        }
        updateButtons();
    }

    private void continueSelected() {
        Profile selected = accounts.getSelectionModel().getSelectedItem();
        if (selected != null) {
            choice.continueWith(selected);
        }
    }

    /**
     * Forgets the account on this computer and, if the server can be reached, ends its session
     * there too (in the background; a failure changes nothing here).
     */
    private void removeSelected() {
        Profile selected = accounts.getSelectionModel().getSelectedItem();
        if (selected == null) {
            return;
        }
        ui.store.removeAccount(selected);
        if (selected.token() != null) {
            ui.background.run(() -> {
                new JointApi(ui.transport, selected.address(), selected.token()).logout();
                return null;
            }, done -> { }, failure -> { });
        }
        message.setText(ui.t("accounts.removed", ui.t("accounts.row", selected.server().name(), selected.username())));
        // Nothing is chosen afterwards: a second press of "Remove" must not remove the next account.
        refresh(false);
        if (accounts.getItems().isEmpty()) {
            choice.noAccountsLeft();
        }
    }

    private void updateButtons() {
        boolean none = accounts.getSelectionModel().getSelectedItem() == null;
        continueButton.setDisable(none);
        remove.setDisable(none);
        otherAccount.setDisable(none);
    }
}
