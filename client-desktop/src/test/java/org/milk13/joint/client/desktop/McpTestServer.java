package org.milk13.joint.client.desktop;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import org.milk13.joint.client.jvm.ServerProcess;

/** The child loads only the boot JAR and this test class. No inherited Spring settings or LAN listeners. */
public final class McpTestServer {
    static ServerProcess start(Path dir, int port) throws Exception {
        String java = Path.of(System.getProperty("java.home"), "bin", "java").toString();
        Path classes = Path.of(McpTestServer.class.getProtectionDomain().getCodeSource().getLocation().toURI());
        String cp = classes + File.pathSeparator + System.getProperty("joint.serverJar");
        ProcessBuilder builder = new ProcessBuilder(java, "-Xmx256m", "-XX:+UseSerialGC", "-cp", cp,
                McpTestServer.class.getName(), Long.toString(ProcessHandle.current().pid()), "--server.address=127.0.0.1", "--server.port=" + port,
                "--joint.data-dir=" + dir, "--joint.mdns-enabled=false", "--joint.beacon.enabled=false",
                "--spring.config.location=classpath:/application.yml");
        builder.environment().clear();
        return ServerProcess.awaitStartup(builder.directory(dir.toFile()).redirectErrorStream(true).start(), dir);
    }

    public static void main(String[] args) throws Exception {
        Path dir = Path.of("").toAbsolutePath();
        if (!dir.getFileName().toString().startsWith("joint-mcp-") || !Files.isRegularFile(dir.resolve(".test-session")))
            throw new IllegalStateException("Missing test session");
        // The parent handles normal stops. Its death (including SIGKILL) must not leave a server.
        ProcessHandle parent = ProcessHandle.current().parent().orElseThrow();
        if (parent.pid() != Long.parseLong(args[0])) throw new IllegalStateException("Missing MCP parent");
        parent.onExit().thenRun(() -> {
            try {
                remove(dir);
            } catch (IOException e) {
                System.err.println("Cannot clean abandoned test directory");
            }
            System.exit(1);
        });
        Class.forName("org.springframework.boot.loader.launch.JarLauncher")
                .getMethod("main", String[].class).invoke(null, (Object) java.util.Arrays.copyOfRange(args, 1, args.length));
    }

    static void remove(Path dir) throws IOException {
        try (var paths = Files.walk(dir)) {
            for (Path path : paths.sorted(Comparator.reverseOrder()).toList()) Files.deleteIfExists(path);
        }
    }
}
