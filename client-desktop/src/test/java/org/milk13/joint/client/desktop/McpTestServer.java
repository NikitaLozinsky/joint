package org.milk13.joint.client.desktop;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.regex.Pattern;
import org.milk13.joint.client.jvm.ServerProcess;

/** The child loads only the boot JAR and this test class. No inherited Spring settings or LAN listeners. */
public final class McpTestServer {

    private static final Pattern BEARER = Pattern.compile("(?i)(Bearer\\s+)[A-Za-z0-9._~+/=-]+");
    private static final Pattern SECRET_KV = Pattern.compile("(?i)(password|token|secret)(\\s*[:=]\\s*\"?)[^\\s\",}]+");

    record Options(String defaultRole, boolean tls, String serverName) {
        static final Options DEFAULT = new Options("member", false, "Joint Test Server");
    }

    static ServerProcess start(Path dir, int port) throws Exception {
        return start(dir, port, Options.DEFAULT);
    }

    static ServerProcess start(Path dir, int port, Options options) throws Exception {
        String java = Path.of(System.getProperty("java.home"), "bin", "java").toString();
        Path classes = Path.of(McpTestServer.class.getProtectionDomain().getCodeSource().getLocation().toURI());
        String cp = classes + File.pathSeparator + System.getProperty("joint.serverJar");
        List<String> command = new ArrayList<>();
        command.add(java);
        command.add("-Xmx256m");
        command.add("-XX:+UseSerialGC");
        command.add("-cp");
        command.add(cp);
        command.add(McpTestServer.class.getName());
        command.add(Long.toString(ProcessHandle.current().pid()));
        command.add("--server.address=127.0.0.1");
        command.add("--server.port=" + port);
        command.add("--joint.data-dir=" + dir);
        command.add("--joint.tls.enabled=" + options.tls());
        command.add("--joint.default-role=" + options.defaultRole());
        command.add("--joint.server-name=" + options.serverName());
        command.add("--joint.mdns-enabled=false");
        command.add("--joint.beacon.enabled=false");
        command.add("--spring.config.location=classpath:/application.yml");
        ProcessBuilder builder = new ProcessBuilder(command);
        builder.environment().clear();
        return ServerProcess.awaitStartup(builder.directory(dir.toFile()).redirectErrorStream(true).start(), dir);
    }

    /** Returns the tail of the test server logs with paths and potential credentials redacted. */
    static List<String> sanitizedLogs(ServerProcess server, Path dir, int maxLines) {
        if (server == null || maxLines <= 0) return List.of();
        String raw = server.output();
        if (raw.isEmpty()) return List.of();
        String[] lines = raw.split("\\R");
        int start = Math.max(0, lines.length - maxLines);
        String dirText = dir == null ? null : dir.toAbsolutePath().normalize().toString();
        String home = System.getProperty("user.home", "");
        List<String> clean = new ArrayList<>(lines.length - start);
        for (int i = start; i < lines.length; i++) {
            String line = lines[i];
            if (dirText != null && !dirText.isEmpty()) line = line.replace(dirText, "<session-dir>");
            if (!home.isEmpty()) line = line.replace(home, "<home>");
            line = BEARER.matcher(line).replaceAll("$1<redacted>");
            line = SECRET_KV.matcher(line).replaceAll("$1$2<redacted>");
            if (line.length() > 400) line = line.substring(0, 400) + "...";
            clean.add(line);
        }
        return clean;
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
        if (dir == null || !Files.exists(dir)) return;
        try (var paths = Files.walk(dir)) {
            for (Path path : paths.sorted(Comparator.reverseOrder()).toList()) Files.deleteIfExists(path);
        }
    }
}
