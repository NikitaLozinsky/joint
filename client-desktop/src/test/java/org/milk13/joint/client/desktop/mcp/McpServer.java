package org.milk13.joint.client.desktop.mcp;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Reusable JSON-RPC 2.0 / MCP 2025-11-25 stdio server loop.
 * Supports tools (with structuredContent and optional multimedia content), resources, prompts,
 * ping, and cancellation while keeping stdout strictly reserved for protocol frames.
 */
public final class McpServer {

    public static final ObjectMapper JSON = new ObjectMapper()
            .enable(DeserializationFeature.FAIL_ON_TRAILING_TOKENS);
    public static final String LATEST_VERSION = "2025-11-25";
    private static final Set<String> SUPPORTED_VERSIONS = Set.of(
            "2024-11-05", "2025-03-26", "2025-06-18", LATEST_VERSION);

    public record ToolResult(ObjectNode structured, List<Map<String, Object>> extraContent) {
        public static ToolResult of(ObjectNode structured) {
            return new ToolResult(structured, List.of());
        }

        public static ToolResult withImage(ObjectNode structured, String mimeType, String base64Data) {
            return new ToolResult(structured, List.of(Map.of(
                    "type", "image",
                    "mimeType", mimeType,
                    "data", base64Data)));
        }
    }

    public record ResourceContent(String uri, String mimeType, String text) {
    }

    public record PromptResult(String description, String userMessage) {
    }

    public interface Handler {
        String serverName();
        String serverVersion();
        default String instructions() { return ""; }

        Collection<ObjectNode> tools();
        boolean validToolCall(String name, JsonNode args);
        ToolResult callTool(String name, JsonNode args) throws Exception;

        default Collection<ObjectNode> resources() { return List.of(); }
        default ResourceContent readResource(String uri) throws Exception { return null; }

        default Collection<ObjectNode> prompts() { return List.of(); }
        default PromptResult getPrompt(String name, JsonNode args) throws Exception { return null; }

        default void onToolStart() { }
        default void onCancelRequested() { }
        default boolean onToolCancelled() { return true; }
        default ObjectNode onToolException(Throwable error) {
            return McpSchema.error("internal_error");
        }
        default void shutdown() { }
    }

    private final Handler handler;
    private final PrintStream output;
    private final Object writeLock = new Object();
    private boolean initialized;
    private JsonNode active;
    private volatile boolean cancelled;
    private Thread worker;

    public McpServer(Handler handler, PrintStream output) {
        this.handler = handler;
        this.output = output;
    }

    public void serve(InputStream in) throws Exception {
        Runtime.getRuntime().addShutdownHook(new Thread(this::shutdown));
        try (var input = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))) {
            for (String line; (line = input.readLine()) != null; ) {
                if (line.isBlank()) continue;
                try {
                    receive(JSON.readTree(line));
                } catch (JsonProcessingException badJson) {
                    failure(JSON.nullNode(), -32700, "Parse error");
                }
            }
        } finally {
            shutdown();
        }
    }

    public synchronized void receive(JsonNode message) throws Exception {
        JsonNode id = message.get("id");
        String method = message.path("method").asText();
        JsonNode params = message.path("params");
        if (!"2.0".equals(message.path("jsonrpc").asText()) || method.isEmpty()
                || (id != null && !id.isTextual() && !id.isIntegralNumber())) {
            failure(JSON.nullNode(), -32600, "Invalid request");
            return;
        }
        if (id == null) {
            if ("notifications/cancelled".equals(method) && active != null && active.equals(params.get("requestId"))) {
                cancelled = true;
                handler.onCancelRequested();
            }
            return;
        }
        switch (method) {
            case "initialize" -> {
                String version = params.path("protocolVersion").asText();
                if (!SUPPORTED_VERSIONS.contains(version)) version = LATEST_VERSION;
                initialized = true;
                Map<String, Object> capabilities = new LinkedHashMap<>();
                capabilities.put("tools", Map.of());
                if (!handler.resources().isEmpty()) capabilities.put("resources", Map.of());
                if (!handler.prompts().isEmpty()) capabilities.put("prompts", Map.of());
                Map<String, Object> payload = new LinkedHashMap<>();
                payload.put("protocolVersion", version);
                payload.put("capabilities", capabilities);
                payload.put("serverInfo", Map.of("name", handler.serverName(), "version", handler.serverVersion()));
                if (handler.instructions() != null && !handler.instructions().isBlank()) {
                    payload.put("instructions", handler.instructions());
                }
                reply(id, payload);
            }
            case "ping" -> reply(id, Map.of());
            case "tools/list" -> {
                if (!requireInitialized(id)) return;
                reply(id, Map.of("tools", handler.tools()));
            }
            case "resources/list" -> {
                if (!requireInitialized(id)) return;
                reply(id, Map.of("resources", handler.resources()));
            }
            case "resources/read" -> {
                if (!requireInitialized(id)) return;
                String uri = params.path("uri").asText();
                if (uri.isEmpty()) {
                    failure(id, -32602, "Missing resource uri");
                    return;
                }
                try {
                    ResourceContent content = handler.readResource(uri);
                    if (content == null) {
                        failure(id, -32002, "Resource not found");
                    } else {
                        reply(id, Map.of("contents", List.of(Map.of(
                                "uri", content.uri(),
                                "mimeType", content.mimeType(),
                                "text", content.text()))));
                    }
                } catch (Exception e) {
                    failure(id, -32603, "Cannot read resource");
                }
            }
            case "prompts/list" -> {
                if (!requireInitialized(id)) return;
                reply(id, Map.of("prompts", handler.prompts()));
            }
            case "prompts/get" -> {
                if (!requireInitialized(id)) return;
                String name = params.path("name").asText();
                JsonNode args = params.has("arguments") && params.get("arguments").isObject()
                        ? params.get("arguments") : JSON.createObjectNode();
                if (name.isEmpty()) {
                    failure(id, -32602, "Missing prompt name");
                    return;
                }
                try {
                    PromptResult prompt = handler.getPrompt(name, args);
                    if (prompt == null) {
                        failure(id, -32602, "Unknown prompt");
                    } else {
                        reply(id, Map.of(
                                "description", prompt.description(),
                                "messages", List.of(Map.of(
                                        "role", "user",
                                        "content", Map.of("type", "text", "text", prompt.userMessage())))));
                    }
                } catch (Exception e) {
                    failure(id, -32603, "Cannot build prompt");
                }
            }
            case "tools/call" -> {
                if (!requireInitialized(id)) return;
                String tool = params.path("name").asText();
                JsonNode args = params.has("arguments") ? params.get("arguments") : JSON.createObjectNode();
                if (!handler.validToolCall(tool, args)) {
                    failure(id, -32602, "Unknown tool or invalid arguments");
                } else if (active != null) {
                    failure(id, -32000, "Busy. Cancel the active request first.");
                } else {
                    active = id;
                    cancelled = false;
                    handler.onToolStart();
                    worker = Thread.ofPlatform().name("joint-mcp-worker").start(() -> runTool(id, tool, args));
                }
            }
            default -> failure(id, -32601, "Method not found");
        }
    }

    private boolean requireInitialized(JsonNode id) throws Exception {
        if (!initialized) {
            failure(id, -32600, "Initialize first");
            return false;
        }
        return true;
    }

    private void runTool(JsonNode id, String tool, JsonNode args) {
        ToolResult result;
        try {
            result = handler.callTool(tool, args);
        } catch (Exception | LinkageError e) {
            result = ToolResult.of(handler.onToolException(e));
        }
        synchronized (this) {
            if (!cancelled) {
                active = null;
                try {
                    ObjectNode structured = result.structured();
                    List<Map<String, Object>> content = new ArrayList<>();
                    content.add(Map.of("type", "text", "text", JSON.writeValueAsString(structured)));
                    if (result.extraContent() != null) content.addAll(result.extraContent());
                    reply(id, Map.of(
                            "isError", !structured.path("ok").asBoolean(),
                            "structuredContent", structured,
                            "content", content));
                } catch (Exception e) {
                    System.err.println("Cannot write tool result");
                }
                return;
            }
        }
        handler.onToolCancelled();
        synchronized (this) {
            active = null;
        }
    }

    private void reply(JsonNode id, Object result) throws Exception {
        String payload = JSON.writeValueAsString(Map.of("jsonrpc", "2.0", "id", id, "result", result));
        synchronized (writeLock) {
            output.println(payload);
        }
    }

    private void failure(JsonNode id, int code, String message) throws Exception {
        String payload = JSON.writeValueAsString(Map.of("jsonrpc", "2.0", "id", id,
                "error", Map.of("code", code, "message", message)));
        synchronized (writeLock) {
            output.println(payload);
        }
    }

    public void shutdown() {
        Thread current;
        synchronized (this) {
            cancelled = true;
            handler.onCancelRequested();
            current = worker;
        }
        try {
            if (current != null && current != Thread.currentThread()) current.join(15_000);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        handler.shutdown();
    }
}
