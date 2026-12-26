package org.milk13.joint.client.desktop;

import static org.milk13.joint.client.desktop.McpClient.error;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import javafx.application.Platform;

/** One stdio connection, one private test session. The reader stays available for cancellation and ping. */
public final class JointMcp {
    private static final ObjectMapper JSON = new ObjectMapper().enable(DeserializationFeature.FAIL_ON_TRAILING_TOKENS);
    private static final String VERSION = "2025-11-25";
    private final PrintStream output = new PrintStream(System.out, true, StandardCharsets.UTF_8);
    private final McpSession session = new McpSession();
    private boolean initialized;
    private JsonNode active;
    private Thread worker;

    public static void main(String[] args) throws Exception {
        JointMcp mcp = new JointMcp();
        System.setOut(System.err);
        Locale.setDefault(Locale.ENGLISH);
        Runtime.getRuntime().addShutdownHook(new Thread(mcp::shutdown));
        try (var input = new BufferedReader(new InputStreamReader(System.in, StandardCharsets.UTF_8))) {
            for (String line; (line = input.readLine()) != null; ) {
                try {
                    mcp.receive(JSON.readTree(line));
                } catch (com.fasterxml.jackson.core.JsonProcessingException badJson) {
                    mcp.failure(JSON.nullNode(), -32700, "Parse error");
                }
            }
        } finally {
            mcp.shutdown();
            Platform.exit();
        }
    }

    private synchronized void receive(JsonNode message) throws Exception {
        JsonNode id = message.get("id");
        String method = message.path("method").asText();
        JsonNode params = message.path("params");
        if (!"2.0".equals(message.path("jsonrpc").asText()) || method.isEmpty()
                || id != null && !id.isTextual() && !id.isIntegralNumber()) {
            failure(JSON.nullNode(), -32600, "Invalid request");
            return;
        }
        if (id == null) {
            if (method.equals("notifications/cancelled") && active != null && active.equals(params.get("requestId")))
                session.cancelled = true;
            return;
        }
        switch (method) {
            case "initialize" -> {
                String version = params.path("protocolVersion").asText();
                if (!Set.of("2024-11-05", "2025-03-26", "2025-06-18", VERSION).contains(version)) version = VERSION;
                initialized = true;
                reply(id, Map.of("protocolVersion", version, "capabilities", Map.of("tools", Map.of()),
                        "serverInfo", Map.of("name", "joint-test", "version", "1.0")));
            }
            case "ping" -> reply(id, Map.of());
            case "tools/list", "tools/call" -> {
                if (!initialized) {
                    failure(id, -32600, "Initialize first");
                } else if (method.equals("tools/list")) {
                    reply(id, Map.of("tools", McpTools.TOOLS.values()));
                } else {
                    String tool = params.path("name").asText();
                    JsonNode args = params.has("arguments") ? params.get("arguments") : JSON.createObjectNode();
                    if (!McpTools.valid(tool, args)) {
                        failure(id, -32602, "Unknown tool or invalid arguments");
                    } else if (active != null) {
                        failure(id, -32000, "Busy. Cancel the active request first.");
                    } else {
                        active = id;
                        session.cancelled = false;
                        worker = Thread.ofPlatform().start(() -> call(id, tool, args));
                    }
                }
            }
            default -> failure(id, -32601, "Method not found");
        }
    }

    private void call(JsonNode id, String tool, JsonNode args) {
        ObjectNode result;
        try {
            result = session.call(tool, args);
        } catch (Exception | LinkageError e) {
            // Never forward exceptions: they can contain input data, local paths or server logs.
            result = cleanup() ? error("session_failed") : error("cleanup_failed");
        }
        synchronized (this) {
            if (!session.cancelled) {
                active = null;
                try {
                    reply(id, Map.of("isError", !result.path("ok").asBoolean(), "structuredContent", result,
                            "content", List.of(Map.of("type", "text", "text", JSON.writeValueAsString(result)))));
                } catch (Exception e) {
                    System.err.println("Cannot write tool result");
                }
                return;
            }
        }
        cleanup();
        synchronized (this) {
            active = null;
        }
    }

    private void reply(JsonNode id, Object result) throws Exception {
        output.println(JSON.writeValueAsString(Map.of("jsonrpc", "2.0", "id", id, "result", result)));
    }

    private void failure(JsonNode id, int code, String message) throws Exception {
        output.println(JSON.writeValueAsString(Map.of("jsonrpc", "2.0", "id", id,
                "error", Map.of("code", code, "message", message))));
    }

    private boolean cleanup() {
        try {
            session.stop();
            return true;
        } catch (Exception e) {
            System.err.println("Test session cleanup failed");
            return false;
        }
    }

    private void shutdown() {
        Thread current;
        synchronized (this) {
            session.cancelled = true;
            current = worker;
        }
        try {
            if (current != null) current.join();
            cleanup();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
