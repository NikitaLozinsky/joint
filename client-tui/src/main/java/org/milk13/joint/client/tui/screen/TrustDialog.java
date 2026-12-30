package org.milk13.joint.client.tui.screen;

import com.googlecode.lanterna.input.KeyStroke;
import com.googlecode.lanterna.input.KeyType;
import java.util.ArrayList;
import java.util.List;
import org.milk13.joint.client.core.ProbeResult.Decision;
import org.milk13.joint.client.jvm.ServerTrustCheck.Evaluation;
import org.milk13.joint.protocol.Fingerprints;

/**
 * C6 trust confirmation dialog for the full-screen terminal client (card 11.3): shows the short
 * fingerprint on first connection or TLS upgrade, shows both previous and new fingerprints on a
 * certificate change, warns on expiry, confirms unencrypted HTTP test mode, and blocks downgrade.
 */
final class TrustDialog extends Dialog {

    private record Line(String text, Paint paint) { }

    private final Evaluation eval;
    private final Runnable onConfirm;
    private int scroll;

    TrustDialog(ScreenClient app, Evaluation eval, Runnable onConfirm) {
        super(app);
        this.eval = eval;
        this.onConfirm = onConfirm;
    }

    @Override
    void render(Canvas c, int rows) {
        int width = Math.min(72, c.width() - 4);
        int innerWidth = Math.max(16, width - 4);
        String target = eval.resolved().authority();
        Decision decision = eval.decision();

        String title = m().get(switch (decision) {
            case CONFIRM_CERTIFICATE, TRUSTED -> "trust.confirm.title";
            case TLS_AVAILABLE -> "trust.tlsAvailable.title";
            case CERTIFICATE_CHANGED -> "trust.changed.title";
            case CONFIRM_HTTP -> "trust.http.title";
            case DOWNGRADE -> "trust.downgrade.title";
            case UNREACHABLE -> "trust.confirm.title";
        });
        String body = m().get(switch (decision) {
            case CONFIRM_CERTIFICATE, TRUSTED -> "trust.confirm.body";
            case TLS_AVAILABLE -> "trust.tlsAvailable.body";
            case CERTIFICATE_CHANGED -> "trust.changed.body";
            case CONFIRM_HTTP -> "trust.http.body";
            case DOWNGRADE -> "trust.downgrade.body";
            case UNREACHABLE -> "trust.confirm.body";
        }, target);

        List<Line> lines = new ArrayList<>();
        boolean compact = rows <= 15;
        Paint bodyPaint = decision == Decision.DOWNGRADE || decision == Decision.CERTIFICATE_CHANGED
                ? Paint.ERROR
                : decision == Decision.CONFIRM_HTTP ? Paint.WARNING : Paint.TEXT;

        if (eval.expired()) {
            for (String line : Cells.wrap(m().get("trust.expired", eval.expiredDateUtc()), innerWidth)) {
                lines.add(new Line(line, Paint.ERROR.bold()));
            }
            if (!compact) lines.add(new Line("", Paint.TEXT));
        }

        if (decision == Decision.CERTIFICATE_CHANGED && eval.savedFingerprint() != null) {
            lines.add(new Line(Cells.fit(m().get("trust.fingerprint.previous") + ":", innerWidth), Paint.MUTED));
            lines.add(new Line(Cells.fit(Fingerprints.display(eval.savedFingerprint()), innerWidth), Paint.TEXT.bold()));
            if (!compact) lines.add(new Line("", Paint.TEXT));
        }

        if (eval.probe().certSha256() != null) {
            lines.add(new Line(Cells.fit(m().get("trust.fingerprint.current") + ":", innerWidth), Paint.MUTED));
            lines.add(new Line(Cells.fit(Fingerprints.display(eval.probe().certSha256()), innerWidth), Paint.ACCENT.bold()));
            if (!compact) lines.add(new Line("", Paint.TEXT));
        }

        for (String line : Cells.wrap(body, innerWidth)) {
            lines.add(new Line(line, bodyPaint));
        }

        Area area = frame(c, rows, width, lines.size() + 4, title);
        int textRows = Math.max(1, area.height() - 2);
        scroll = Math.max(0, Math.min(scroll, Math.max(0, lines.size() - textRows)));
        for (int i = 0; i < textRows && scroll + i < lines.size(); i++) {
            Line line = lines.get(scroll + i);
            c.text(area.x(), area.y() + i, line.text(), line.paint(), area.width());
        }

        String buttons;
        if (eval.blocked()) {
            buttons = "[ Esc: " + m().get("action.cancel") + " ]";
        } else {
            String accept = m().get(switch (decision) {
                case CERTIFICATE_CHANGED -> "trust.acceptChanged";
                case CONFIRM_HTTP -> "trust.acceptHttp";
                default -> "trust.accept";
            });
            buttons = "[ Enter: " + accept + " ]  [ Esc: " + m().get("action.cancel") + " ]";
            if (Cells.width(buttons) > area.width()) {
                buttons = "[ Enter: " + m().get("trust.hint.accept") + " ]  [ Esc: " + m().get("trust.hint.cancel") + " ]";
            }
        }
        c.textCentered(area.x(), area.bottom() - 1, area.width(), Cells.fit(buttons, area.width()),
                eval.blocked() ? Paint.ERROR.bold() : Paint.ACCENT.bold());
    }

    @Override
    void handle(KeyStroke key, boolean more) {
        if (key.getKeyType() == KeyType.ArrowUp) {
            scroll = Math.max(0, scroll - 1);
            return;
        }
        if (key.getKeyType() == KeyType.ArrowDown) {
            scroll++;
            return;
        }
        if (Keys.typed(key)) {
            String typed = String.valueOf(Character.toLowerCase(key.getCharacter()));
            if (typed.equals("n") || typed.equalsIgnoreCase(m().get("trust.key.no"))) {
                app.close(this);
                return;
            }
            if (!eval.blocked() && (typed.equals("y") || typed.equalsIgnoreCase(m().get("trust.key.yes")))) {
                app.close(this);
                onConfirm.run();
                return;
            }
        }
        if (!eval.blocked() && key.getKeyType() == KeyType.Enter) {
            app.close(this);
            onConfirm.run();
        }
    }

    @Override
    List<Hint> hints() {
        if (eval.blocked()) {
            return hints(escape());
        }
        return hints(new Hint("Enter", m().get("trust.hint.accept")), new Hint("Esc", m().get("trust.hint.cancel")));
    }
}
