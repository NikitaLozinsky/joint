package org.milk13.joint.client.desktop;

import javafx.animation.Animation;
import javafx.animation.FadeTransition;
import javafx.animation.Interpolator;
import javafx.animation.KeyFrame;
import javafx.animation.KeyValue;
import javafx.animation.ParallelTransition;
import javafx.animation.ScaleTransition;
import javafx.animation.Timeline;
import javafx.animation.TranslateTransition;
import javafx.scene.Node;
import javafx.scene.layout.Pane;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Rectangle;
import javafx.util.Duration;

/**
 * The transitions of the desktop client (card 9.3). Each one is skipped when the user asked for
 * less animation: then the node simply is in its final state, which is also what the UI tests use.
 */
final class Motion {

    private static final Duration IN = Duration.millis(200);
    private static final Duration OUT = Duration.millis(150);
    private static final Interpolator EASE = Interpolator.SPLINE(0.22, 1, 0.36, 1); // jrnl's ease-out

    private Motion() {
    }

    /** A new screen or a toast: fades in while rising a few pixels. */
    static void rise(Node node, boolean less) {
        node.setOpacity(1);
        node.setTranslateY(0);
        if (less) {
            return;
        }
        FadeTransition fade = new FadeTransition(IN, node);
        fade.setFromValue(0);
        fade.setToValue(1);
        TranslateTransition move = new TranslateTransition(IN, node);
        move.setFromY(10);
        move.setToY(0);
        move.setInterpolator(EASE);
        new ParallelTransition(fade, move).play();
    }

    /** A sheet over the shade: the shade fades in, the sheet grows from 96 % and rises. */
    static void sheetIn(Node shade, Node sheet, boolean less) {
        rise(shade, less);
        sheet.setScaleX(1);
        sheet.setScaleY(1);
        rise(sheet, less);
        if (!less) {
            ScaleTransition grow = new ScaleTransition(IN, sheet);
            grow.setFromX(0.96);
            grow.setFromY(0.96);
            grow.setToX(1);
            grow.setToY(1);
            grow.setInterpolator(EASE);
            grow.play();
        }
    }

    /** Fades the node out, then runs {@code done}; at once with less animation. */
    static void fadeOut(Node node, boolean less, Runnable done) {
        if (less) {
            done.run();
            return;
        }
        FadeTransition fade = new FadeTransition(OUT, node);
        fade.setToValue(0);
        fade.setOnFinished(event -> done.run());
        fade.play();
    }

    /** Pulses a status dot (fades and shrinks a little, over and over); null with less animation. */
    static Animation pulse(Node dot, boolean less) {
        if (less) {
            return null;
        }
        FadeTransition fade = new FadeTransition(Duration.millis(700), dot);
        fade.setFromValue(1);
        fade.setToValue(0.25);
        ScaleTransition shrink = new ScaleTransition(Duration.millis(700), dot);
        shrink.setFromX(1.2);
        shrink.setFromY(1.2);
        shrink.setToX(0.8);
        shrink.setToY(0.8);
        ParallelTransition pulse = new ParallelTransition(fade, shrink);
        pulse.setAutoReverse(true);
        pulse.setCycleCount(Animation.INDEFINITE);
        pulse.play();
        dot.sceneProperty().addListener((observable, before, scene) -> {
            if (scene == null) {
                pulse.stop(); // the window was rebuilt or left
            }
        });
        return pulse;
    }

    /** Stops a pulse and leaves the dot as it is without one. */
    static void stop(Animation pulse, Node dot) {
        if (pulse != null) {
            pulse.stop();
        }
        dot.setOpacity(1);
        dot.setScaleX(1);
        dot.setScaleY(1);
    }

    /**
     * The "aurora" of jrnl: two large soft spots of colour (lavender and pink, see {@code .aurora}
     * in joint.css) that drift slowly behind the content. The pane never asks for room of its own
     * and clips the spots to its size; with less animation the spots stand still.
     */
    static Pane aurora(boolean less) {
        Pane pane = new Pane();
        pane.setMouseTransparent(true);
        pane.setMinSize(0, 0);
        pane.setPrefSize(0, 0);
        Rectangle clip = new Rectangle();
        clip.widthProperty().bind(pane.widthProperty());
        clip.heightProperty().bind(pane.heightProperty());
        pane.setClip(clip);
        Circle first = spot(pane, "aurora-1", 0.18, 0.2, 300);
        Circle second = spot(pane, "aurora-2", 0.82, 0.72, 260);
        if (!less) {
            Timeline one = drift(first, 90, 60, 11);
            Timeline two = drift(second, -80, -70, 14);
            // a screen that was replaced must not keep running its endless timelines
            pane.sceneProperty().addListener((observable, before, scene) -> {
                if (scene == null) {
                    one.stop();
                    two.stop();
                } else {
                    one.play();
                    two.play();
                }
            });
        }
        return pane;
    }

    private static Circle spot(Pane pane, String style, double x, double y, double radius) {
        Circle circle = new Circle(radius);
        circle.getStyleClass().addAll("aurora", style);
        circle.setManaged(false);
        circle.centerXProperty().bind(pane.widthProperty().multiply(x));
        circle.centerYProperty().bind(pane.heightProperty().multiply(y));
        pane.getChildren().add(circle);
        return circle;
    }

    private static Timeline drift(Node node, double dx, double dy, double seconds) {
        Timeline drift = new Timeline(new KeyFrame(Duration.seconds(seconds),
                new KeyValue(node.translateXProperty(), dx, Interpolator.EASE_BOTH),
                new KeyValue(node.translateYProperty(), dy, Interpolator.EASE_BOTH)));
        drift.setAutoReverse(true);
        drift.setCycleCount(Animation.INDEFINITE);
        return drift; // started when the pane is shown
    }
}
