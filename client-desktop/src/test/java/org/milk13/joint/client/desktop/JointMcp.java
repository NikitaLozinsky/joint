package org.milk13.joint.client.desktop;

import static org.milk13.joint.client.desktop.McpClient.error;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.Collection;
import java.util.Locale;
import javafx.application.Platform;
import org.milk13.joint.client.desktop.mcp.McpServer;

/**
 * Isolated Joint development, UI testing and debugging MCP server over stdio.
 * One stdio connection owns one private loopback server, temporary database, JavaFX Monocle clients,
 * and optional lightweight headless API actors.
 */
public final class JointMcp implements McpServer.Handler {

    private static final String INSTRUCTIONS = """
            Joint isolated test & development MCP (joint-test).
            Call start() once to launch a private loopback Joint server with a temporary database, then pass
            the returned session ID to all subsequent tools. Always call stop(session) when done.
            For speed, use batch() with "$client" to combine open_client + login/register + chat selection in one call.
            Use select(value=...) instead of guessing indices, resize_window + inspect(includeBounds=true) + snapshot
            for layout checks, stop_test_server/start_test_server for offline scenarios, client_state for Messenger/BoardStore
            inspection, and server_action for fast headless users and Kanban board API operations.
            Read resource joint-test://ui-ids for the complete map of stable JavaFX control IDs.
            """;

    private final McpSession session = new McpSession();

    public static void main(String[] args) throws Exception {
        PrintStream protocolOut = new PrintStream(System.out, true, StandardCharsets.UTF_8);
        System.setOut(System.err);
        Locale.setDefault(Locale.ENGLISH);
        JointMcp handler = new JointMcp();
        McpServer server = new McpServer(handler, protocolOut);
        try {
            server.serve(System.in);
        } finally {
            Platform.exit();
        }
    }

    @Override
    public String serverName() {
        return "joint-test";
    }

    @Override
    public String serverVersion() {
        return "2.0";
    }

    @Override
    public String instructions() {
        return INSTRUCTIONS;
    }

    @Override
    public Collection<ObjectNode> tools() {
        return McpTools.TOOLS.values();
    }

    @Override
    public boolean validToolCall(String name, JsonNode args) {
        return McpTools.valid(name, args);
    }

    @Override
    public void onToolStart() {
        session.cancelled = false;
    }

    @Override
    public McpServer.ToolResult callTool(String name, JsonNode args) throws Exception {
        return session.execute(name, args);
    }

    @Override
    public Collection<ObjectNode> resources() {
        return McpTools.RESOURCES;
    }

    @Override
    public McpServer.ResourceContent readResource(String uri) throws Exception {
        return switch (uri) {
            case "joint-test://ui-ids" -> new McpServer.ResourceContent(uri, "text/markdown", McpTools.uiIdsGuide());
            case "joint-test://session" -> new McpServer.ResourceContent(uri, "application/json",
                    McpServer.JSON.writerWithDefaultPrettyPrinter().writeValueAsString(session.sessionResourceSnapshot()));
            default -> null;
        };
    }

    @Override
    public Collection<ObjectNode> prompts() {
        return McpTools.PROMPTS;
    }

    @Override
    public McpServer.PromptResult getPrompt(String name, JsonNode args) {
        return switch (name) {
            case "smoke-two-clients" -> new McpServer.PromptResult(
                    "Fast two-client smoke check using batch, UTF-8 chat, language toggle and server restart.",
                    """
                    Run an isolated Joint desktop smoke test using joint-test MCP:
                    1. Call start().
                    2. Use batch() twice to register two clients (alice and bob) and open #general.
                    3. Exchange UTF-8 messages using Enter and the send button; verify exact delivery via wait_for(state="item").
                    4. Switch alice's language to Russian via settingsSheet and select(id="language", value="ru"), verify status="в сети", close with Escape.
                    5. Call restart_test_server(), verify both clients reconnect with intact history, check diagnostics(includeLogs=true), and call stop().
                    """);
            case "check-narrow-layout" -> {
                String lang = args.path("language").asText("en");
                yield new McpServer.PromptResult(
                        "Verify responsive 420x520 narrow layout and control bounds.",
                        "Verify Joint Desktop narrow layout in language='" + lang + "': "
                                + "start(), open_client(language='" + lang + "', width=420, height=520), "
                                + "inspect(includeBounds=true) on ServerView, LoginView and MainView (both chat list and open chat), "
                                + "verify every visible primary button has bounds.inViewport=true, capture snapshot() to inspect visually, and call stop().");
            }
            case "check-roles-and-boards" -> new McpServer.PromptResult(
                    "Verify PeopleSheet role changes and Kanban board synchronization.",
                    """
                    Verify roles and Kanban boards in an isolated Joint session:
                    1. Call start() and open an owner JavaFX client via batch(); register a second member via server_action(action="register").
                    2. Open peopleSheet on the owner client, inspect(id="peopleSheet"), change the member's role via select(id="roleOf-<user>", value="guest"), and verify the member is refused on send_message.
                    3. Restore member role, create a group and board via server_action(action="create_board"), add columns and cards, move a card, and verify board summaries in client_state().
                    4. Call stop().
                    """);
            default -> null;
        };
    }

    @Override
    public void onCancelRequested() {
        session.cancelled = true;
    }

    @Override
    public boolean onToolCancelled() {
        return cleanup();
    }

    @Override
    public ObjectNode onToolException(Throwable e) {
        // Never forward arbitrary exception text: it can contain input data, local paths or server logs.
        String kind = e.getClass().getSimpleName();
        return cleanup()
                ? error("session_failed", "Unexpected " + kind + " terminated the test session cleanly.")
                : error("cleanup_failed", "Unexpected " + kind + " and test session cleanup failed.");
    }

    @Override
    public void shutdown() {
        cleanup();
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
}
