package org.milk13.joint.client.desktop;

import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import org.milk13.joint.client.core.ProbeResult.Decision;
import org.milk13.joint.client.jvm.ServerTrustCheck.Evaluation;
import org.milk13.joint.protocol.Fingerprints;

/**
 * C6 trust confirmation overlay (card 11.3): displays the server's short fingerprint on first
 * connection or TLS upgrade, warns with previous and new fingerprints when the certificate
 * changes, warns when expired, confirms unencrypted HTTP test mode, and blocks TLS downgrade.
 */
final class TrustSheet extends VBox {

    TrustSheet(Ui ui, Evaluation eval, Runnable onConfirm, Runnable onCancel) {
        setId("trustSheet");
        getStyleClass().add("overlay-sheet");
        setSpacing(12);
        setMaxWidth(460);
        setMaxHeight(USE_PREF_SIZE);

        String target = eval.resolved().authority();
        Decision decision = eval.decision();

        String titleKey = switch (decision) {
            case CONFIRM_CERTIFICATE, TRUSTED -> "trust.confirm.title";
            case TLS_AVAILABLE -> "trust.tlsAvailable.title";
            case CERTIFICATE_CHANGED -> "trust.changed.title";
            case CONFIRM_HTTP -> "trust.http.title";
            case DOWNGRADE -> "trust.downgrade.title";
            case UNREACHABLE -> "trust.confirm.title";
        };
        String bodyKey = switch (decision) {
            case CONFIRM_CERTIFICATE, TRUSTED -> "trust.confirm.body";
            case TLS_AVAILABLE -> "trust.tlsAvailable.body";
            case CERTIFICATE_CHANGED -> "trust.changed.body";
            case CONFIRM_HTTP -> "trust.http.body";
            case DOWNGRADE -> "trust.downgrade.body";
            case UNREACHABLE -> "trust.confirm.body";
        };

        Label title = new Label(ui.t(titleKey));
        title.setId("trustTitle");
        title.getStyleClass().add("heading");
        title.setWrapText(true);

        Label body = new Label(ui.t(bodyKey, target));
        body.setId("trustBody");
        body.setWrapText(true);

        getChildren().addAll(title, body);

        if (decision == Decision.CERTIFICATE_CHANGED && eval.savedFingerprint() != null) {
            Label prevCap = Ui.caption(ui.t("trust.fingerprint.previous"));
            Label prevFp = new Label(Fingerprints.display(eval.savedFingerprint()));
            prevFp.setId("trustPreviousFp");
            prevFp.getStyleClass().add("joint-fingerprint");
            prevFp.setWrapText(true);
            getChildren().add(new VBox(3, prevCap, prevFp));
        }

        if (eval.probe().certSha256() != null) {
            Label curCap = Ui.caption(ui.t("trust.fingerprint.current"));
            Label curFp = new Label(Fingerprints.display(eval.probe().certSha256()));
            curFp.setId("trustCurrentFp");
            curFp.getStyleClass().add("joint-fingerprint");
            curFp.setWrapText(true);
            getChildren().add(new VBox(3, curCap, curFp));
        }

        if (eval.expired()) {
            Label expired = new Label(ui.t("trust.expired", eval.expiredDateUtc()));
            expired.setId("trustExpired");
            expired.getStyleClass().addAll("joint-pill", "joint-pill-warn");
            expired.setWrapText(true);
            expired.setMaxWidth(Double.MAX_VALUE);
            getChildren().add(expired);
        }

        Button cancel = new Button(ui.t("action.cancel"));
        cancel.setId("trustCancel");
        cancel.setMinWidth(Region.USE_PREF_SIZE);
        cancel.setOnAction(event -> onCancel.run());

        FlowPane actions = new FlowPane(8, 8);
        actions.setAlignment(Pos.CENTER_RIGHT);

        if (!eval.blocked()) {
            String confirmKey = switch (decision) {
                case CERTIFICATE_CHANGED -> "trust.acceptChanged";
                case CONFIRM_HTTP -> "trust.acceptHttp";
                default -> "trust.accept";
            };
            Button confirm = new Button(ui.t(confirmKey));
            confirm.setId("trustConfirm");
            confirm.setMinWidth(Region.USE_PREF_SIZE);
            confirm.getStyleClass().add(decision == Decision.CERTIFICATE_CHANGED ? "danger" : "primary");
            confirm.setOnAction(event -> onConfirm.run());
            actions.getChildren().addAll(cancel, confirm);
        } else {
            cancel.getStyleClass().add("primary");
            actions.getChildren().add(cancel);
        }

        getChildren().add(actions);
    }
}
