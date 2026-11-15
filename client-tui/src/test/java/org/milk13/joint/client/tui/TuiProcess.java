package org.milk13.joint.client.tui;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.time.Duration;
import java.util.concurrent.TimeUnit;

/** One terminal client running as a separate process; the test types lines and reads its output. */
final class TuiProcess {

    private final Process process;
    private final Writer input;
    private final StringBuilder output = new StringBuilder();

    private TuiProcess(Process process) {
        this.process = process;
        this.input = new OutputStreamWriter(process.getOutputStream(), StandardCharsets.UTF_8);
        Thread reader = new Thread(() -> {
            try (BufferedReader lines = new BufferedReader(
                    new InputStreamReader(process.getInputStream(), StandardCharsets.UTF_8))) {
                int c;
                while ((c = lines.read()) != -1) {
                    synchronized (output) {
                        output.append((char) c);
                    }
                }
            } catch (IOException e) {
                // process ended
            }
        }, "tui-output");
        reader.setDaemon(true);
        reader.start();
    }

    /** Starts {@code joint-tui <address>} with the same classpath as this test JVM. */
    static TuiProcess start(String address) throws IOException {
        String java = Path.of(System.getProperty("java.home"), "bin", "java").toString();
        Process process = new ProcessBuilder(java, "-Dstdout.encoding=UTF-8",
                "-cp", System.getProperty("java.class.path"), JointTui.class.getName(), address)
                .redirectErrorStream(true)
                .start();
        return new TuiProcess(process);
    }

    /** Types lines as if the user pressed Enter after each. */
    void type(String... lines) throws IOException {
        for (String line : lines) {
            input.write(line + "\n");
        }
        input.flush();
    }

    void waitFor(String text) throws InterruptedException {
        waitForCount(text, 1);
    }

    void waitForCount(String text, int times) throws InterruptedException {
        long deadline = System.nanoTime() + Duration.ofSeconds(30).toNanos();
        while (count(text) < times) {
            if (System.nanoTime() > deadline) {
                throw new AssertionError("'" + text + "' did not appear " + times + " time(s). Output:\n" + output());
            }
            Thread.sleep(50);
        }
    }

    int count(String text) {
        String all = output();
        int count = 0;
        for (int i = all.indexOf(text); i >= 0; i = all.indexOf(text, i + text.length())) {
            count++;
        }
        return count;
    }

    String output() {
        synchronized (output) {
            return output.toString();
        }
    }

    /** Waits for the process to exit; returns its exit code, or -1 if it did not exit in time. */
    int waitForExit(Duration timeout) throws InterruptedException {
        return process.waitFor(timeout.toMillis(), TimeUnit.MILLISECONDS) ? process.exitValue() : -1;
    }

    void kill() {
        process.destroyForcibly();
    }
}
