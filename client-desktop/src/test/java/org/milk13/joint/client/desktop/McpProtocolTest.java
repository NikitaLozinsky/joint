package org.milk13.joint.client.desktop;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.Collection;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.milk13.joint.client.desktop.mcp.McpSchema;
import org.milk13.joint.client.desktop.mcp.McpServer;

class McpProtocolTest {

    @Test
    void testToolsExposeAnnotationsAndEnforceStrictValidation() {
        assertThat(McpTools.TOOLS).hasSize(21);
        for (ObjectNode tool : McpTools.TOOLS.values()) {
            assertThat(tool.path("name").asText()).isNotBlank();
            assertThat(tool.path("description").asText()).isNotBlank();
            assertThat(tool.has("inputSchema")).isTrue();
            assertThat(tool.has("outputSchema")).isTrue();
            JsonNode ann = tool.get("annotations");
            assertThat(ann).isNotNull();
            assertThat(ann.has("readOnlyHint")).isTrue();
            assertThat(ann.has("destructiveHint")).isTrue();
            assertThat(ann.has("idempotentHint")).isTrue();
            assertThat(ann.has("openWorldHint")).isTrue();
        }

        // start rejects unknown fields
        assertThat(McpTools.valid("start", McpServer.JSON.createObjectNode())).isTrue();
        assertThat(McpTools.valid("start", McpServer.JSON.createObjectNode().put("defaultRole", "guest"))).isTrue();
        assertThat(McpTools.valid("start", McpServer.JSON.createObjectNode().put("address", "192.0.2.1"))).isFalse();

        // select requires exactly one of index or value
        ObjectNode selectBase = McpServer.JSON.createObjectNode().put("session", "s").put("client", "c").put("id", "chatList");
        assertThat(McpTools.valid("select", selectBase)).isFalse();
        assertThat(McpTools.valid("select", selectBase.deepCopy().put("index", 0))).isTrue();
        assertThat(McpTools.valid("select", selectBase.deepCopy().put("value", "#general"))).isTrue();
        assertThat(McpTools.valid("select", selectBase.deepCopy().put("index", 0).put("value", "#general"))).isFalse();

        // wait_for allows scene-level window/dialog without id, requires id for control states
        ObjectNode waitScene = McpServer.JSON.createObjectNode()
                .put("session", "s").put("client", "c").put("state", "window").put("value", "MainView");
        assertThat(McpTools.valid("wait_for", waitScene)).isTrue();
        assertThat(McpTools.valid("wait_for", McpServer.JSON.createObjectNode()
                .put("session", "s").put("client", "c").put("state", "visible"))).isFalse();
        assertThat(McpTools.valid("wait_for", McpServer.JSON.createObjectNode()
                .put("session", "s").put("client", "c").put("id", "messages").put("state", "count").put("value", "3"))).isTrue();
        assertThat(McpTools.valid("wait_for", McpServer.JSON.createObjectNode()
                .put("session", "s").put("client", "c").put("id", "messages").put("state", "count").put("value", "abc"))).isFalse();

        // batch forbids start/stop/batch/snapshot and empty steps
        ObjectNode emptyBatch = McpServer.JSON.createObjectNode().put("session", "s");
        emptyBatch.putArray("steps");
        assertThat(McpTools.valid("batch", emptyBatch)).isFalse();

        ObjectNode nestedBatch = McpServer.JSON.createObjectNode().put("session", "s");
        nestedBatch.putArray("steps").addObject().put("tool", "stop");
        assertThat(McpTools.valid("batch", nestedBatch)).isFalse();

        ObjectNode goodBatch = McpServer.JSON.createObjectNode().put("session", "s");
        goodBatch.putArray("steps").addObject().put("tool", "open_client");
        assertThat(McpTools.valid("batch", goodBatch)).isTrue();
    }

    @Test
    void mcpServerHandlesInitializeToolsResourcesPromptsAndErrors() throws Exception {
        ObjectNode echoIn = McpSchema.objectSchema(false);
        McpSchema.stringProp(echoIn, "msg", "Message", true, 64, null);
        ObjectNode echoTool = McpSchema.tool("echo", "Echo", "Echo text", echoIn, null, true, false, true, false);

        McpServer.Handler handler = new McpServer.Handler() {
            @Override public String serverName() { return "unit-mcp"; }
            @Override public String serverVersion() { return "1.0"; }
            @Override public String instructions() { return "Use echo."; }
            @Override public Collection<ObjectNode> tools() { return List.of(echoTool); }
            @Override public boolean validToolCall(String name, JsonNode args) {
                return "echo".equals(name) && McpSchema.validObject(echoIn, args);
            }
            @Override public McpServer.ToolResult callTool(String name, JsonNode args) {
                return McpServer.ToolResult.of(McpSchema.ok().put("echo", args.get("msg").asText()));
            }
            @Override public Collection<ObjectNode> resources() {
                return List.of(McpSchema.resource("unit://info", "Info", "Unit info", "text/plain"));
            }
            @Override public McpServer.ResourceContent readResource(String uri) {
                return "unit://info".equals(uri) ? new McpServer.ResourceContent(uri, "text/plain", "hello") : null;
            }
            @Override public Collection<ObjectNode> prompts() {
                return List.of(McpSchema.prompt("greet", "Greeting", List.of()));
            }
            @Override public McpServer.PromptResult getPrompt(String name, JsonNode args) {
                return "greet".equals(name) ? new McpServer.PromptResult("Greeting", "Say hello") : null;
            }
        };

        List<String> requests = List.of(
                "{bad json",
                "{\"jsonrpc\":\"2.0\",\"id\":1,\"method\":\"tools/list\"}",
                "{\"jsonrpc\":\"2.0\",\"id\":2,\"method\":\"initialize\",\"params\":{\"protocolVersion\":\"2025-11-25\"}}",
                "{\"jsonrpc\":\"2.0\",\"id\":3,\"method\":\"ping\"}",
                "{\"jsonrpc\":\"2.0\",\"id\":4,\"method\":\"tools/list\"}",
                "{\"jsonrpc\":\"2.0\",\"id\":5,\"method\":\"resources/list\"}",
                "{\"jsonrpc\":\"2.0\",\"id\":6,\"method\":\"resources/read\",\"params\":{\"uri\":\"unit://info\"}}",
                "{\"jsonrpc\":\"2.0\",\"id\":7,\"method\":\"prompts/list\"}",
                "{\"jsonrpc\":\"2.0\",\"id\":8,\"method\":\"prompts/get\",\"params\":{\"name\":\"greet\"}}",
                "{\"jsonrpc\":\"2.0\",\"id\":9,\"method\":\"tools/call\",\"params\":{\"name\":\"echo\",\"arguments\":{\"msg\":\"hi\"}}}",
                "{\"jsonrpc\":\"2.0\",\"id\":10,\"method\":\"unknown/method\"}"
        );

        java.io.PipedOutputStream toServer = new java.io.PipedOutputStream();
        java.io.PipedInputStream serverIn = new java.io.PipedInputStream(toServer);
        var queue = new java.util.concurrent.LinkedBlockingQueue<String>();
        var lineOut = new java.io.OutputStream() {
            private final java.io.ByteArrayOutputStream buf = new java.io.ByteArrayOutputStream();
            @Override public synchronized void write(int b) {
                if (b == '\n') {
                    queue.add(buf.toString(StandardCharsets.UTF_8));
                    buf.reset();
                } else if (b != '\r') {
                    buf.write(b);
                }
            }
        };

        McpServer server = new McpServer(handler, new PrintStream(lineOut, true, StandardCharsets.UTF_8));
        Thread runner = Thread.ofPlatform().start(() -> {
            try {
                server.serve(serverIn);
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        });

        List<JsonNode> replies = new java.util.ArrayList<>();
        try (var writer = new PrintStream(toServer, true, StandardCharsets.UTF_8)) {
            for (String req : requests) {
                writer.println(req);
                String line = queue.poll(5, java.util.concurrent.TimeUnit.SECONDS);
                assertThat(line).isNotNull();
                replies.add(McpServer.JSON.readTree(line));
            }
        }
        runner.join(5_000);
        assertThat(runner.isAlive()).isFalse();

        assertThat(replies).hasSize(11);
        assertThat(replies.get(0).path("error").path("code").asInt()).isEqualTo(-32700);
        assertThat(replies.get(1).path("error").path("code").asInt()).isEqualTo(-32600);
        assertThat(replies.get(2).path("result").path("protocolVersion").asText()).isEqualTo("2025-11-25");
        assertThat(replies.get(2).path("result").path("instructions").asText()).isEqualTo("Use echo.");
        assertThat(replies.get(2).path("result").path("capabilities").has("resources")).isTrue();
        assertThat(replies.get(2).path("result").path("capabilities").has("prompts")).isTrue();
        assertThat(replies.get(3).path("result").isObject()).isTrue();
        assertThat(replies.get(4).path("result").path("tools").get(0).path("name").asText()).isEqualTo("echo");
        assertThat(replies.get(5).path("result").path("resources").get(0).path("uri").asText()).isEqualTo("unit://info");
        assertThat(replies.get(6).path("result").path("contents").get(0).path("text").asText()).isEqualTo("hello");
        assertThat(replies.get(7).path("result").path("prompts").get(0).path("name").asText()).isEqualTo("greet");
        assertThat(replies.get(8).path("result").path("messages").get(0).path("content").path("text").asText()).isEqualTo("Say hello");
        assertThat(replies.get(9).path("result").path("structuredContent").path("echo").asText()).isEqualTo("hi");
        assertThat(replies.get(10).path("error").path("code").asInt()).isEqualTo(-32601);
    }
}
