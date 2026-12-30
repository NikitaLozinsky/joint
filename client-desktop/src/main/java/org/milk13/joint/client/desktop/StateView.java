package org.milk13.joint.client.desktop;

import javafx.animation.Animation;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.text.TextAlignment;

/**
 * Unified placeholder view for the four screen states (card 9.4): empty, loading, offline and
 * error. Keeps the detail label's id stable so tests and MCP can inspect the state directly.
 */
public final class StateView extends VBox {

    public enum Kind { EMPTY, LOADING, OFFLINE, ERROR }

    private final Ui ui;
    private final StackPane badge = new StackPane();
    private final Label title = new Label();
    private final Label detail = new Label();
    private final Button action = new Button();
    private Animation pulse;
    private Kind current;

    public StateView(Ui ui, String detailId, String actionId) {
        this.ui = ui;
        getStyleClass().add("joint-state");
        setAlignment(Pos.CENTER);
        setSpacing(8);
        setMaxWidth(340);

        badge.getStyleClass().add("joint-state-badge");

        title.getStyleClass().add("joint-state-title");
        title.setWrapText(true);
        title.setTextAlignment(TextAlignment.CENTER);
        if (detailId != null) {
            title.setId(detailId + "Title");
        }

        detail.getStyleClass().add("joint-state-body");
        detail.setWrapText(true);
        detail.setTextAlignment(TextAlignment.CENTER);
        if (detailId != null) {
            detail.setId(detailId);
        }

        if (actionId != null) {
            action.setId(actionId);
        }
        action.setVisible(false);
        action.setManaged(false);

        sceneProperty().addListener((obs, oldScene, newScene) -> {
            if (newScene == null) {
                stop();
            }
        });

        getChildren().addAll(badge, title, detail, action);
    }

    public Label detailLabel() {
        return detail;
    }

    public void show(Kind kind, String detailText) {
        show(kind, defaultTitle(kind), detailText, null, null);
    }

    public void show(Kind kind, String titleText, String detailText, String actionText, Runnable onAction) {
        if (current != kind) {
            current = kind;
            getStyleClass().removeAll("joint-state-empty", "joint-state-loading", "joint-state-offline", "joint-state-error");
            getStyleClass().add("joint-state-" + kind.name().toLowerCase(java.util.Locale.ROOT));
            badge.getChildren().setAll(iconFor(kind));
            Motion.stop(pulse, badge);
            pulse = kind == Kind.LOADING ? Motion.pulse(badge, ui.lessMotion()) : null;
        }
        title.setText(titleText == null || titleText.isBlank() ? defaultTitle(kind) : titleText);
        detail.setText(detailText == null ? "" : detailText);
        boolean hasDetail = detailText != null && !detailText.isBlank();
        detail.setVisible(hasDetail);
        detail.setManaged(hasDetail);
        boolean hasAction = actionText != null && !actionText.isBlank() && onAction != null;
        action.setText(hasAction ? actionText : "");
        action.setOnAction(hasAction ? event -> onAction.run() : null);
        action.setVisible(hasAction);
        action.setManaged(hasAction);
    }

    public void stop() {
        Motion.stop(pulse, badge);
        pulse = null;
    }

    private String defaultTitle(Kind kind) {
        return switch (kind) {
            case EMPTY -> ui.t("state.title.empty");
            case LOADING -> ui.t("state.title.loading");
            case OFFLINE -> ui.t("state.title.offline");
            case ERROR -> ui.t("state.title.error");
        };
    }

    private static Node iconFor(Kind kind) {
        return switch (kind) {
            case EMPTY -> Ui.icon(Ui.ICON_CHAT, 18);
            case LOADING -> Ui.icon(Ui.ICON_LOADING, 18);
            case OFFLINE -> Ui.icon(Ui.ICON_OFFLINE, 18);
            case ERROR -> Ui.icon(Ui.ICON_ERROR, 18);
        };
    }

    /** Styles an inline status label so loading, offline, error and notice states are visibly distinct. */
    public static void showInline(Label label, Kind kind, String text) {
        label.getStyleClass().removeAll("error-text", "notice", "joint-inline-state",
                "joint-state-empty", "joint-state-loading", "joint-state-offline", "joint-state-error");
        if (text == null || text.isBlank()) {
            label.setText("");
            label.setVisible(false);
            label.setManaged(false);
            return;
        }
        label.setText(text);
        label.setVisible(true);
        label.setManaged(true);
        if (kind == null) {
            label.getStyleClass().add("notice");
            return;
        }
        label.getStyleClass().addAll("joint-inline-state", "joint-state-" + kind.name().toLowerCase(java.util.Locale.ROOT));
        if (kind == Kind.ERROR || kind == Kind.OFFLINE) {
            label.getStyleClass().add("error-text");
        }
    }
}
