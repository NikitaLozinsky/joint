package org.milk13.joint.client.desktop;

import java.util.concurrent.Callable;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import javafx.application.Platform;
import javafx.stage.Stage;
import org.milk13.joint.client.jvm.ClientStore;

final class FxHarness {
    static void start() throws Exception {
        CompletableFuture<Void> started = new CompletableFuture<>();
        Platform.startup(() -> started.complete(null));
        started.get(30, TimeUnit.SECONDS);
        Platform.setImplicitExit(false);
    }

    static Stage open(JointDesktopApp app) throws Exception {
        return onFx(() -> {
            Stage window = new Stage();
            app.start(window);
            return window;
        });
    }

    static void close(JointDesktopApp app, Stage stage) throws Exception {
        onFx(() -> {
            if (stage.isShowing()) {
                stage.close();
                app.stop();
            }
            return null;
        });
    }

    /** Runs code on the JavaFX application thread and returns its result. */
    static <T> T onFx(Callable<T> code) throws Exception {
        if (Platform.isFxApplicationThread()) {
            return code.call(); // already there (a helper used inside a waitUntil condition)
        }
        CompletableFuture<T> result = new CompletableFuture<>();
        Platform.runLater(() -> {
            try {
                result.complete(code.call());
            } catch (Throwable t) {
                result.completeExceptionally(t);
            }
        });
        try {
            return result.get(30, TimeUnit.SECONDS);
        } catch (TimeoutException e) {
            // The JavaFX thread is busy or blocked: show where, the timeout alone says nothing.
            Thread.getAllStackTraces().forEach((thread, stack) -> {
                if (thread.getName().contains("JavaFX Application Thread") || thread.getName().startsWith("joint-")) {
                    System.err.println("--- " + thread.getName() + " (" + thread.getState() + ")");
                    for (StackTraceElement frame : stack) {
                        System.err.println("    at " + frame);
                    }
                }
            });
            throw e;
        }
    }

    /** Transitions off (U9), unless the run asked for them: {@code -Pjoint.gui.motion}. */
    static ClientStore quiet(ClientStore store) {
        if (!Boolean.getBoolean("joint.gui.motion")) {
            store.saveSettings(store.settings().withLessMotion(true));
        }
        return store;
    }
}
