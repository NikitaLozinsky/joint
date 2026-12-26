package org.milk13.joint.client.desktop;

import java.util.List;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.ChoiceBox;
import javafx.scene.control.Label;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.util.StringConverter;
import org.milk13.joint.client.texts.Messages;

/** Layout shared by the screens before the main window: a card in the middle, the language choice in a corner. */
public final class StartScreen {

    private StartScreen() {
    }

    /** Puts the card in the middle of the pane, with the language choice at the top right. */
    static void arrange(StackPane pane, Ui ui, Runnable onLanguageChanged, Node... content) {
        VBox card = new VBox(14, content);
        card.getStyleClass().add("card");
        card.setMaxWidth(520);
        card.setMaxHeight(VBox.USE_PREF_SIZE);
        ChoiceBox<String> language = languageChoice(ui, onLanguageChanged);
        StackPane.setAlignment(language, Pos.TOP_RIGHT);
        StackPane.setMargin(language, new Insets(14));
        Label version = new Label(ui.messages().buildVersion());
        version.setId("version");
        version.getStyleClass().addAll("muted", "small");
        StackPane.setAlignment(version, Pos.BOTTOM_RIGHT);
        StackPane.setMargin(version, new Insets(8, 14, 8, 14));
        pane.setPadding(new Insets(20));
        pane.getStyleClass().add("backdrop");
        Node aurora = Motion.aurora(ui.lessMotion());
        StackPane.setMargin(aurora, new Insets(-20)); // to the edges of the window, past the padding
        pane.getChildren().setAll(aurora, card, language, version);
    }

    /** "System language", English or Russian; the choice is saved and the screen is rebuilt. */
    public static ChoiceBox<String> languageChoice(Ui ui, Runnable onChanged) {
        ChoiceBox<String> choice = new ChoiceBox<>();
        choice.setId("language");
        choice.getItems().setAll(List.of(Messages.SYSTEM, "en", "ru"));
        choice.setConverter(new StringConverter<>() {
            @Override
            public String toString(String code) {
                if ("en".equals(code)) {
                    return "English";
                }
                return "ru".equals(code) ? "Русский" : ui.t("settings.language.system");
            }

            @Override
            public String fromString(String label) {
                return label;
            }
        });
        String saved = ui.store.settings().language();
        choice.setValue(choice.getItems().contains(saved) ? saved : Messages.SYSTEM);
        choice.valueProperty().addListener((observable, before, chosen) -> {
            ui.setLanguage(chosen);
            onChanged.run();
        });
        return choice;
    }
}
