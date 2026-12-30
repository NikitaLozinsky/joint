package org.milk13.joint.client.desktop.settings;

import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ChoiceBox;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import org.milk13.joint.client.desktop.StartScreen;
import org.milk13.joint.client.desktop.Ui;
import org.milk13.joint.client.desktop.shell.MainView;
import org.milk13.joint.protocol.Fingerprints;

/** The settings, shown over the main window: language, theme, the account and "Switch account", "Log out". */
public final class SettingsSheet extends VBox {

    public SettingsSheet(MainView main) {
        Ui ui = main.ui();
        setId("settingsSheet");
        getStyleClass().add("overlay-sheet");
        setSpacing(14);
        setMaxWidth(440);
        setMaxHeight(USE_PREF_SIZE);

        var title = Ui.screenTitle(ui.t("settings.title"));

        Label languageLabel = Ui.caption(ui.t("settings.language"));
        ChoiceBox<String> language = StartScreen.languageChoice(ui, main::languageChanged);
        Region languageGap = new Region();
        HBox.setHgrow(languageGap, Priority.ALWAYS);
        HBox languageRow = new HBox(10, languageLabel, languageGap, language);
        languageRow.setAlignment(Pos.CENTER_LEFT);

        CheckBox dark = new CheckBox(ui.t("settings.dark"));
        dark.setId("darkTheme");
        dark.setSelected(ui.isDark());
        dark.selectedProperty().addListener((observable, before, selected) -> main.themeChanged(selected));

        CheckBox lessMotion = new CheckBox(ui.t("settings.lessMotion"));
        lessMotion.setId("lessMotion");
        lessMotion.setSelected(ui.lessMotion());
        lessMotion.selectedProperty().addListener((observable, before, selected) -> main.motionChanged(selected));

        Label accountLabel = Ui.caption(ui.t("settings.account"));
        Label account = new Label(ui.t("settings.accountLine", main.username(), main.server()));
        account.setId("account");
        account.setWrapText(true);
        Label hint = new Label(ui.t("settings.logoutHint"));
        hint.getStyleClass().addAll("muted", "small");
        hint.setWrapText(true);

        Label versionLabel = Ui.caption(ui.t("settings.version"));
        Label version = new Label(ui.messages().buildText());
        version.setId("settingsVersion");
        version.getStyleClass().addAll("muted", "small");

        Label fpLabel = Ui.caption(ui.t("trust.settings.title"));
        String fp = main.serverFingerprint();
        Label fpValue = new Label(fp != null ? Fingerprints.display(fp) : ui.t("trust.settings.none"));
        fpValue.setId("settingsFingerprint");
        fpValue.setWrapText(true);
        if (fp != null) {
            fpValue.getStyleClass().add("joint-fingerprint");
        } else {
            fpValue.getStyleClass().addAll("joint-pill", "joint-pill-warn");
        }

        Button logout = new Button(ui.t("settings.logout"));
        logout.setId("logout");
        logout.getStyleClass().add("danger");
        logout.setOnAction(event -> main.logOut());
        Button switchAccount = new Button(ui.t("settings.switchAccount"));
        switchAccount.setId("switchAccount");
        switchAccount.setOnAction(event -> main.switchAccount());
        Button close = new Button(ui.t("settings.close"));
        close.setId("closeSettings");
        close.getStyleClass().add("primary");
        close.setOnAction(event -> main.closeSheet());
        Region gap = new Region();
        HBox.setHgrow(gap, Priority.ALWAYS);

        getChildren().addAll(title, languageRow, dark, lessMotion, new VBox(4, accountLabel, account, hint),
                new VBox(4, fpLabel, fpValue),
                new VBox(4, versionLabel, version),
                new HBox(8, logout, switchAccount, gap, close));
    }
}
