package org.milk13.joint.client.desktop;

import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;
import javafx.application.Platform;

/**
 * Runs network work off the JavaFX application thread. The UI must never wait for the network
 * (it would freeze); results are handed back to the UI thread with {@link Platform#runLater}.
 */
final class Background {

    private final ExecutorService executor = Executors.newCachedThreadPool(task -> {
        Thread thread = new Thread(task, "joint-desktop-worker");
        thread.setDaemon(true);
        return thread;
    });

    /** Runs {@code work} in the background, then {@code onSuccess} or {@code onError} on the UI thread. */
    <T> java.util.concurrent.Future<?> run(Callable<T> work, Consumer<T> onSuccess, Consumer<Exception> onError) {
        return executor.submit(() -> {
            try {
                T result = work.call();
                Platform.runLater(() -> onSuccess.accept(result));
            } catch (Exception e) {
                Platform.runLater(() -> onError.accept(e));
            }
        });
    }

    void shutdown() {
        executor.shutdownNow();
    }

    static String describe(Exception e) {
        return e.getMessage() != null ? e.getMessage() : e.getClass().getSimpleName();
    }
}
