package org.milk13.joint.client.jvm;

import com.sun.nio.file.ExtendedOpenOption;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.ServerSocket;
import java.nio.channels.FileChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.FileSystemException;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

/**
 * The real Joint server JAR, started as a separate process for end-to-end tests (TUI and
 * desktop). The JAR path comes from the system property {@code joint.serverJar}, which the
 * Gradle test tasks set.
 */
public final class ServerProcess {

    private final Process process;
    private final Path dataDir;
    private final List<String> output = new ArrayList<>();

    private ServerProcess(Process process, Path dataDir) {
        this.process = process;
        this.dataDir = dataDir;
    }

    public static int freePort() throws IOException {
        try (ServerSocket socket = new ServerSocket(0)) {
            return socket.getLocalPort();
        }
    }

    /** Starts {@code java -jar <joint.serverJar>} over plain HTTP and waits until it accepts connections. */
    public static ServerProcess start(int port, Path dataDir) throws IOException, InterruptedException {
        return start(port, dataDir, false);
    }

    /** Starts {@code java -jar <joint.serverJar>} with automatic TLS enabled and waits until ready. */
    public static ServerProcess startTls(int port, Path dataDir) throws IOException, InterruptedException {
        return start(port, dataDir, true);
    }

    public static ServerProcess start(int port, Path dataDir, boolean tls) throws IOException, InterruptedException {
        String jar = System.getProperty("joint.serverJar");
        if (jar == null) {
            throw new IllegalStateException("System property joint.serverJar is not set (run the test through Gradle)");
        }
        String java = Path.of(System.getProperty("java.home"), "bin", "java").toString();
        // A modest heap is plenty for a test server and keeps the tests light on small machines.
        Process process = new ProcessBuilder(java, "-Xmx256m", "-XX:+UseSerialGC", "-jar", jar, "--server.port=" + port,
                "--joint.data-dir=" + dataDir, "--joint.tls.enabled=" + tls, "--joint.mdns-enabled=false", "--joint.beacon.enabled=false")
                .redirectErrorStream(true)
                .start();
        return awaitStartup(process, dataDir);
    }

    public boolean running() {
        return process.isAlive();
    }

    public static ServerProcess awaitStartup(Process process, Path dataDir) throws IOException, InterruptedException {
        ServerProcess server = new ServerProcess(process, dataDir);
        CountDownLatch started = new CountDownLatch(1);
        Thread reader = new Thread(() -> {
            try (BufferedReader lines = new BufferedReader(
                    new InputStreamReader(process.getInputStream(), StandardCharsets.UTF_8))) {
                String line;
                while ((line = lines.readLine()) != null) {
                    synchronized (server.output) {
                        server.output.add(line);
                    }
                    if (line.contains("Started JointServerApplication")) {
                        started.countDown();
                    }
                }
            } catch (IOException e) {
                // process ended
            } finally {
                started.countDown();
            }
        }, "server-output");
        reader.setDaemon(true);
        reader.start();
        try {
            if (started.await(60, TimeUnit.SECONDS) && process.isAlive()
                    && server.output().contains("Started JointServerApplication")) return server;
        } catch (InterruptedException e) {
            server.stop();
            throw e;
        }
        server.stop();
        throw new IllegalStateException("Server did not start:\n" + server.output());
    }

    public String output() {
        synchronized (output) {
            return String.join("\n", output);
        }
    }

    /** Stops the server like Ctrl+C (SIGTERM on Linux) and waits until it has exited. */
    public void stop() throws IOException, InterruptedException {
        process.destroy();
        if (!process.waitFor(20, TimeUnit.SECONDS)) {
            process.destroyForcibly().waitFor();
        }
        if (!process.supportsNormalTermination()) {
            // Windows signals process exit before SQLite's file handles have finished closing.
            long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(5);
            for (String name : List.of("joint.db", "joint.db-shm", "joint.db-wal")) {
                while (true) {
                    try (var ignored = FileChannel.open(dataDir.resolve(name), StandardOpenOption.READ,
                            StandardOpenOption.WRITE, ExtendedOpenOption.NOSHARE_READ,
                            ExtendedOpenOption.NOSHARE_WRITE, ExtendedOpenOption.NOSHARE_DELETE)) {
                        break;
                    } catch (NoSuchFileException e) {
                        break;
                    } catch (FileSystemException e) {
                        if (System.nanoTime() >= deadline) throw e;
                        Thread.sleep(20);
                    }
                }
            }
        }
    }
}
