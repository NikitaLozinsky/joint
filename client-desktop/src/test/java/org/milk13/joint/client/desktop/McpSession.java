package org.milk13.joint.client.desktop;

import static com.fasterxml.jackson.databind.node.JsonNodeFactory.instance;
import static org.milk13.joint.client.desktop.McpClient.error;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import javafx.scene.control.TextField;
import org.milk13.joint.client.jvm.ClientStore;
import org.milk13.joint.client.jvm.ControlledDiscovery;
import org.milk13.joint.client.jvm.ServerProcess;

/** Serialized operations, with bounded polling off the JavaFX thread. */
final class McpSession {
    private final Map<String, JointDesktopApp> clients = new LinkedHashMap<>();
    private final ArrayDeque<String> events = new ArrayDeque<>();
    private String session;
    private Path dir;
    private int port;
    private ServerProcess server;
    private boolean fxStarted;
    volatile boolean cancelled;

    ObjectNode call(String tool, JsonNode args) throws Exception {
        ObjectNode result = instance.objectNode().put("ok", true);
        if (tool.equals("start")) {
            if (dir != null) return error("already_started");
            if (!fxStarted) {
                if (!"Monocle".equals(System.getProperty("glass.platform"))
                        || !"Headless".equals(System.getProperty("monocle.platform"))) return error("monocle_required");
                try {
                    Class.forName("com.sun.glass.ui.monocle.MonoclePlatformFactory");
                    FxHarness.start();
                    fxStarted = true;
                } catch (Exception | LinkageError failure) {
                    return error("monocle_unavailable");
                }
            }
            session = UUID.randomUUID().toString();
            port = ServerProcess.freePort();
            dir = Files.createTempDirectory("joint-mcp-");
            Files.createFile(dir.resolve(".test-session"));
            server = McpTestServer.start(dir, port);
            events.add(tool);
            return result.put("session", session).put("address", address());
        }
        if (!args.path("session").asText().equals(session)) return error("unknown_session");
        if (tool.equals("stop")) {
            stop();
            return result;
        }
        if (dir == null) return error("stopped");
        if (events.size() == 32) events.removeFirst();
        events.add(tool);
        if (tool.equals("diagnostics")) {
            result.put("running", server.running());
            clients.keySet().forEach(result.putArray("clients")::add);
            events.forEach(result.putArray("events")::add);
            return result;
        }
        if (tool.equals("restart_test_server")) {
            server.stop();
            server = McpTestServer.start(dir, port);
            return result;
        }
        if (!server.running() && !tool.equals("inspect")) return error("server_down");
        if (tool.equals("open_client")) {
            if (clients.size() >= 8) return error("client_limit");
            String id = UUID.randomUUID().toString();
            ClientStore store = FxHarness.quiet(new ClientStore(Files.createDirectory(dir.resolve(id))));
            JointDesktopApp app = new JointDesktopApp(store, (timeout, scan, thorough, progress) -> ControlledDiscovery.report());
            clients.put(id, app);
            FxHarness.open(app);
            return result.put("session", session).put("client", id);
        }
        JointDesktopApp app = clients.get(args.path("client").asText());
        if (app == null) return error("unknown_client");
        long deadline = System.nanoTime() + TimeUnit.MILLISECONDS.toNanos(args.path("timeoutMs").asInt(10000));
        while (true) {
            if (cancelled) return error("cancelled");
            ObjectNode reply = FxHarness.onFx(() -> {
                // Also lock a rebuilt server screen (back, language change or logout).
                if (app.scene().lookup("#address") instanceof TextField field) {
                    field.setEditable(false);
                    field.setText(address());
                }
                return new McpClient(app).perform(tool, args);
            });
            if (!tool.equals("wait_for") || !"mismatch".equals(reply.path("error").asText())) return reply;
            if (System.nanoTime() >= deadline) return reply.put("error", "timeout");
            Thread.sleep(50);
        }
    }

    private String address() {
        return "127.0.0.1:" + port;
    }

    void stop() throws Exception {
        if (dir == null) return;
        try {
            for (JointDesktopApp app : clients.values()) {
                if (app.stage() != null) FxHarness.close(app, app.stage());
            }
        } finally {
            clients.clear();
            events.clear();
            if (server != null) server.stop();
            server = null;
            McpTestServer.remove(dir);
            dir = null;
        }
    }
}
