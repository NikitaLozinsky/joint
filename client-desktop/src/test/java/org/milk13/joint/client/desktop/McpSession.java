package org.milk13.joint.client.desktop;

import static com.fasterxml.jackson.databind.node.JsonNodeFactory.instance;
import static org.milk13.joint.client.desktop.McpClient.error;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import java.util.regex.Pattern;
import javafx.scene.control.TextField;
import org.milk13.joint.client.core.ApiException;
import org.milk13.joint.client.core.AuthClient;
import org.milk13.joint.client.core.JointApi;
import org.milk13.joint.client.core.Messenger;
import org.milk13.joint.client.core.ProbeResult;
import org.milk13.joint.client.core.ServerAddress;
import org.milk13.joint.client.desktop.mcp.JointJson;
import org.milk13.joint.client.desktop.mcp.McpServer;
import org.milk13.joint.client.jvm.ClientStore;
import org.milk13.joint.client.jvm.ControlledDiscovery;
import org.milk13.joint.client.jvm.ServerProcess;
import org.milk13.joint.client.okhttp.OkHttpTransport;
import org.milk13.joint.protocol.api.AuthResponse;
import org.milk13.joint.protocol.api.Board;
import org.milk13.joint.protocol.api.BoardPatch;
import org.milk13.joint.protocol.api.BoardSummary;
import org.milk13.joint.protocol.api.CardRef;
import org.milk13.joint.protocol.api.ChatSummary;
import org.milk13.joint.protocol.api.CreateBoardRequest;
import org.milk13.joint.protocol.api.CreateCardRequest;
import org.milk13.joint.protocol.api.CreateColumnRequest;
import org.milk13.joint.protocol.api.MoveCardRequest;
import org.milk13.joint.protocol.api.MoveColumnRequest;
import org.milk13.joint.protocol.api.UpdateBoardRequest;
import org.milk13.joint.protocol.api.UpdateCardRequest;
import org.milk13.joint.protocol.api.UpdateColumnRequest;
import org.milk13.joint.protocol.api.UserSummary;
import org.milk13.joint.protocol.message.ChatMessagePayload;

/** Serialized operations, with bounded polling off the JavaFX thread. */
final class McpSession {

    private static final Pattern SAFE_PROFILE = Pattern.compile("[A-Za-z0-9._-]{1,64}");

    private record ClientEntry(JointDesktopApp app, ClientStore store, String profile) {
    }

    private static final class HeadlessActor {
        final String username;
        final String token;
        final JointApi api;
        Messenger messenger;

        HeadlessActor(String username, String token, JointApi api) {
            this.username = username;
            this.token = token;
            this.api = api;
        }

        void close() {
            if (messenger != null) {
                messenger.closeAndWait(3_000);
                messenger = null;
            }
        }
    }

    private final Map<String, ClientEntry> clients = new LinkedHashMap<>();
    private final Map<String, HeadlessActor> actors = new LinkedHashMap<>();
    private final ArrayDeque<String> events = new ArrayDeque<>();
    private String session;
    private Path dir;
    private int port;
    private McpTestServer.Options options = McpTestServer.Options.DEFAULT;
    private String certSha256;
    private ServerProcess server;
    private boolean serverPaused;
    private OkHttpTransport headlessTransport;
    private boolean fxStarted;
    volatile boolean cancelled;

    McpServer.ToolResult execute(String tool, JsonNode args) throws Exception {
        if (tool.equals("snapshot")) {
            return snapshot(args);
        }
        return McpServer.ToolResult.of(call(tool, args));
    }

    ObjectNode call(String tool, JsonNode args) throws Exception {
        ObjectNode result = instance.objectNode().put("ok", true);
        if (tool.equals("start")) {
            if (dir != null) return error("already_started", "A test session is already running. Call stop first.");
            if (!fxStarted) {
                if (!"Monocle".equals(System.getProperty("glass.platform"))
                        || !"Headless".equals(System.getProperty("monocle.platform"))) {
                    return error("monocle_required", "Launch Java with the Monocle headless properties from prepareMcp.");
                }
                try {
                    Class.forName("com.sun.glass.ui.monocle.MonoclePlatformFactory");
                    FxHarness.start();
                    fxStarted = true;
                } catch (Exception | LinkageError failure) {
                    return error("monocle_unavailable", "OpenJFX Monocle is not available on the classpath.");
                }
            }
            String defaultRole = args.path("defaultRole").asText("member");
            boolean tls = args.path("tls").asBoolean(false);
            String serverName = args.path("serverName").asText("Joint Test Server").trim();
            if (serverName.isEmpty()) serverName = "Joint Test Server";
            options = new McpTestServer.Options(defaultRole, tls, serverName);
            session = UUID.randomUUID().toString();
            port = ServerProcess.freePort();
            dir = Files.createTempDirectory("joint-mcp-");
            Files.createFile(dir.resolve(".test-session"));
            serverPaused = false;
            certSha256 = null;
            server = McpTestServer.start(dir, port, options);
            if (tls) {
                ProbeResult probe = OkHttpTransport.probe("https://127.0.0.1:" + port);
                if (!probe.reachable() || probe.certSha256() == null) {
                    stop();
                    return error("tls_probe_failed", "Could not read test server certificate fingerprint.");
                }
                certSha256 = probe.certSha256();
                headlessTransport = OkHttpTransport.withPins(uri -> certSha256);
            } else {
                headlessTransport = new OkHttpTransport();
            }
            recordEvent(tool);
            result.put("session", session)
                    .put("address", address())
                    .put("port", port)
                    .put("tls", tls)
                    .put("defaultRole", defaultRole);
            return result;
        }
        if (!args.path("session").asText().equals(session)) {
            return error("unknown_session", "Pass the exact session ID returned by start.");
        }
        if (tool.equals("stop")) {
            stop();
            return result;
        }
        if (dir == null) return error("stopped", "Session is already stopped. Call start to begin a new session.");
        recordEvent(tool);
        if (tool.equals("diagnostics")) {
            return diagnostics(args);
        }
        if (tool.equals("stop_test_server")) {
            if (server != null) {
                server.stop();
                server = null;
            }
            serverPaused = true;
            return result.put("running", false).put("serverState", "paused");
        }
        if (tool.equals("start_test_server")) {
            if (server == null || !server.running()) {
                server = McpTestServer.start(dir, port, options);
            }
            serverPaused = false;
            return result.put("running", true).put("serverState", "running").put("address", address());
        }
        if (tool.equals("restart_test_server")) {
            if (server != null) server.stop();
            server = McpTestServer.start(dir, port, options);
            serverPaused = false;
            return result.put("running", true).put("serverState", "running");
        }
        boolean serverAlive = server != null && server.running();
        if (!serverAlive && !serverPaused && !tool.equals("inspect") && !tool.equals("close_client") && !tool.equals("client_state")) {
            return error("server_down", "Test server exited unexpectedly. Inspect diagnostics(includeLogs=true) or restart_test_server.");
        }
        if (tool.equals("batch")) {
            return runBatch(args);
        }
        if (tool.equals("server_action")) {
            if (!serverAlive) return error("server_down", "Test server is stopped. Call start_test_server first.");
            return runServerAction(args);
        }
        if (tool.equals("open_client")) {
            return openClient(args);
        }
        if (tool.equals("close_client")) {
            String clientId = args.get("client").asText();
            ClientEntry entry = clients.remove(clientId);
            if (entry == null) return error("unknown_client", "No open client with that ID.");
            if (entry.app().stage() != null) FxHarness.close(entry.app(), entry.app().stage());
            return result.put("client", clientId).put("profile", entry.profile());
        }
        ClientEntry entry = clients.get(args.path("client").asText());
        if (entry == null) return error("unknown_client", "No open client with that ID. Call open_client or diagnostics.");
        if (tool.equals("client_state")) {
            return FxHarness.onFx(() -> new McpClient(entry.app()).clientState(entry.profile(), entry.store()));
        }
        if (tool.equals("resize_window")) {
            return resizeAndAwait(entry.app(), args.get("width").asInt(), args.get("height").asInt());
        }
        long deadline = System.nanoTime() + TimeUnit.MILLISECONDS.toNanos(args.path("timeoutMs").asInt(10000));
        while (true) {
            if (cancelled) return error("cancelled");
            ObjectNode reply = FxHarness.onFx(() -> {
                // Also lock a rebuilt server screen (back, language change or logout).
                if (entry.app().scene().lookup("#address") instanceof TextField field) {
                    field.setEditable(false);
                    field.setText(address());
                }
                return new McpClient(entry.app()).perform(tool, args);
            });
            if (!tool.equals("wait_for") || !"mismatch".equals(reply.path("error").asText())) return reply;
            if (System.nanoTime() >= deadline) return reply.put("error", "timeout");
            Thread.sleep(50);
        }
    }

    private McpServer.ToolResult snapshot(JsonNode args) throws Exception {
        if (!args.path("session").asText().equals(session)) return McpServer.ToolResult.of(error("unknown_session"));
        if (dir == null) return McpServer.ToolResult.of(error("stopped"));
        ClientEntry entry = clients.get(args.path("client").asText());
        if (entry == null) return McpServer.ToolResult.of(error("unknown_client"));
        recordEvent("snapshot");
        McpClient.SnapshotData snap = FxHarness.onFx(() -> new McpClient(entry.app()).captureSnapshot());
        return McpServer.ToolResult.withImage(snap.meta(), "image/png", snap.base64Png());
    }

    private ObjectNode openClient(JsonNode args) throws Exception {
        if (clients.size() >= 8) return error("client_limit", "Maximum of 8 simultaneous JavaFX clients reached. Close one with close_client.");
        String id = UUID.randomUUID().toString();
        String profile = args.path("profile").asText("").trim();
        Path profileDir;
        if (!profile.isEmpty()) {
            if (!SAFE_PROFILE.matcher(profile).matches()) {
                return error("invalid_profile", "Profile name must match [A-Za-z0-9._-]{1,64}.");
            }
            profileDir = dir.resolve("profile-" + profile);
            Files.createDirectories(profileDir);
        } else {
            profile = id;
            profileDir = Files.createDirectory(dir.resolve(id));
        }
        ClientStore store = new ClientStore(profileDir);
        boolean lessMotion = args.path("lessMotion").asBoolean(true);
        ClientStore.Settings settings = store.settings().withLessMotion(lessMotion);
        if (args.has("language")) settings = settings.withLanguage(args.get("language").asText());
        if (args.has("theme")) settings = settings.withTheme(args.get("theme").asText());
        store.saveSettings(settings);
        if (options.tls() && certSha256 != null) {
            ServerAddress srv = serverAddress();
            String previous = store.servers().stream()
                    .filter(s -> s.address().sameServer(srv))
                    .map(ClientStore.SavedServer::certSha256)
                    .findFirst().orElse(null);
            if (!certSha256.equals(previous)) {
                store.confirmFingerprint(srv, previous, certSha256);
            }
        }
        JointDesktopApp app = new JointDesktopApp(store, (timeout, scan, thorough, progress) -> ControlledDiscovery.report());
        clients.put(id, new ClientEntry(app, store, profile));
        FxHarness.open(app);
        if (args.has("width") || args.has("height")) {
            int w = args.path("width").asInt(1020);
            int h = args.path("height").asInt(700);
            resizeAndAwait(app, w, h);
        }
        return instance.objectNode()
                .put("ok", true)
                .put("session", session)
                .put("client", id)
                .put("profile", profile);
    }

    private ObjectNode resizeAndAwait(JointDesktopApp app, int width, int height) throws Exception {
        ObjectNode initial = FxHarness.onFx(() -> new McpClient(app).perform("resize_window",
                instance.objectNode().put("width", width).put("height", height)));
        if (!initial.path("ok").asBoolean()) return initial;
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(3);
        ObjectNode latest = initial;
        while (System.nanoTime() < deadline) {
            if (Math.abs(latest.path("windowWidth").asInt() - width) <= 4
                    && Math.abs(latest.path("windowHeight").asInt() - height) <= 4) {
                return latest;
            }
            Thread.sleep(20);
            latest = FxHarness.onFx(() -> {
                var root = app.scene().getRoot();
                root.applyCss();
                root.layout();
                int actualW = (int) Math.round(app.scene().getWidth());
                int actualH = (int) Math.round(app.scene().getHeight());
                return instance.objectNode()
                        .put("ok", true)
                        .put("window", root.getClass().getSimpleName())
                        .put("windowWidth", actualW)
                        .put("windowHeight", actualH)
                        .put("narrow", actualW > 0 && actualW < 640);
            });
        }
        return latest;
    }

    private ObjectNode runBatch(JsonNode args) throws Exception {
        JsonNode steps = args.get("steps");
        boolean stopOnError = args.path("stopOnError").asBoolean(true);
        ObjectNode out = instance.objectNode().put("ok", true).put("total", steps.size());
        ArrayNode results = out.putArray("results");
        String lastClient = null;
        int completed = 0;
        for (int i = 0; i < steps.size(); i++) {
            if (cancelled) return error("cancelled");
            JsonNode step = steps.get(i);
            String stepTool = step.get("tool").asText();
            ObjectNode stepArgs = step.has("arguments") && step.get("arguments").isObject()
                    ? step.get("arguments").deepCopy()
                    : instance.objectNode();
            stepArgs.put("session", session);
            if (stepArgs.has("client") && "$client".equals(stepArgs.get("client").asText())) {
                if (lastClient == null) {
                    ObjectNode fail = error("unknown_client", "Step " + i + " used '$client' before any client was opened in this batch.");
                    fail.put("failedStep", i).put("failedTool", stepTool).put("completed", completed).put("total", steps.size());
                    fail.set("results", results);
                    return fail;
                }
                stepArgs.put("client", lastClient);
            }
            if (!McpTools.valid(stepTool, stepArgs)) {
                ObjectNode fail = error("invalid_step_args", "Step " + i + " (" + stepTool + ") failed argument validation.");
                fail.put("failedStep", i).put("failedTool", stepTool).put("completed", completed).put("total", steps.size());
                fail.set("results", results);
                return fail;
            }
            ObjectNode stepRes = call(stepTool, stepArgs);
            if (stepTool.equals("open_client") && stepRes.path("ok").asBoolean() && stepRes.has("client")) {
                lastClient = stepRes.get("client").asText();
            } else if (stepArgs.has("client") && !stepTool.equals("close_client")) {
                lastClient = stepArgs.get("client").asText();
            }
            ObjectNode entry = instance.objectNode().put("step", i).put("tool", stepTool);
            entry.set("result", stepRes);
            results.add(entry);
            if (stepRes.path("ok").asBoolean()) {
                completed++;
            } else if (stopOnError) {
                ObjectNode fail = instance.objectNode()
                        .put("ok", false)
                        .put("error", stepRes.path("error").asText("step_failed"))
                        .put("failedStep", i)
                        .put("failedTool", stepTool)
                        .put("completed", completed)
                        .put("total", steps.size());
                if (stepRes.has("hint")) fail.put("hint", stepRes.get("hint").asText());
                if (lastClient != null) fail.put("client", lastClient);
                fail.set("results", results);
                return fail;
            }
        }
        out.put("completed", completed);
        if (lastClient != null) out.put("client", lastClient);
        return out;
    }

    private ObjectNode runServerAction(JsonNode args) throws Exception {
        String action = args.get("action").asText();
        ServerAddress srv = serverAddress();
        try {
            ObjectNode out = instance.objectNode().put("ok", true);
            ObjectNode data = out.putObject("data");
            if (action.equals("server_info")) {
                data.set("server", JointJson.serverInfo(new JointApi(headlessTransport, srv, null).serverInfo()));
                return out;
            }
            if (action.equals("register") || action.equals("login")) {
                String username = args.path("username").asText("");
                String password = args.path("password").asText("");
                if (username.isEmpty() || password.isEmpty()) {
                    return error("missing_args", action + " requires username and password.");
                }
                String actorAlias = args.path("actor").asText(username);
                AuthClient auth = new AuthClient(headlessTransport, srv);
                AuthResponse resp = action.equals("register")
                        ? auth.register(username, password)
                        : auth.login(username, password);
                HeadlessActor previous = actors.remove(actorAlias);
                if (previous != null) previous.close();
                JointApi api = new JointApi(headlessTransport, srv, resp.token());
                actors.put(actorAlias, new HeadlessActor(resp.username(), resp.token(), api));
                UserSummary me = api.me();
                data.put("actor", actorAlias)
                        .put("username", me.username())
                        .put("role", me.role());
                if (resp.expiresAt() != null) data.put("expiresAt", resp.expiresAt().toString());
                return out;
            }
            String actorAlias = args.path("actor").asText("");
            HeadlessActor actor = actors.get(actorAlias);
            if (actor == null) {
                return error("unknown_actor", "Unknown headless actor '" + actorAlias + "'. Register or login first with server_action.");
            }
            JointApi api = actor.api;
            switch (action) {
                case "logout" -> {
                    api.logout();
                    actor.close();
                    actors.remove(actorAlias);
                    data.put("actor", actorAlias).put("loggedOut", true);
                }
                case "me" -> data.set("user", JointJson.user(api.me()));
                case "users" -> {
                    ArrayNode arr = data.putArray("users");
                    for (UserSummary u : api.users(args.path("query").asText(""))) arr.add(JointJson.user(u));
                }
                case "set_role" -> {
                    String target = args.path("username").asText("");
                    String role = args.path("role").asText("");
                    if (target.isEmpty() || role.isEmpty()) return error("missing_args", "set_role requires username and role.");
                    data.set("user", JointJson.user(api.setRole(target, role)));
                }
                case "chats" -> {
                    ArrayNode arr = data.putArray("chats");
                    for (ChatSummary c : api.chats()) arr.add(JointJson.chat(c));
                }
                case "open_direct" -> {
                    String target = args.path("username").asText("");
                    if (target.isEmpty()) return error("missing_args", "open_direct requires username.");
                    data.set("chat", JointJson.chat(api.openDirect(target)));
                }
                case "create_group" -> {
                    String title = args.path("title").asText("");
                    if (title.isEmpty()) return error("missing_args", "create_group requires title.");
                    List<String> members = stringList(args.get("members"));
                    data.set("chat", JointJson.chat(api.createGroup(title, members)));
                }
                case "add_member" -> {
                    if (!args.has("chatId") || !args.has("username")) return error("missing_args", "add_member requires chatId and username.");
                    data.set("chat", JointJson.chat(api.addMember(args.get("chatId").asLong(), args.get("username").asText())));
                }
                case "messages" -> {
                    if (!args.has("chatId")) return error("missing_args", "messages requires chatId.");
                    Long before = args.has("before") ? args.get("before").asLong() : null;
                    Long after = args.has("after") ? args.get("after").asLong() : null;
                    int limit = args.path("limit").asInt(50);
                    ArrayNode arr = data.putArray("messages");
                    for (ChatMessagePayload m : api.messages(args.get("chatId").asLong(), before, after, limit)) {
                        arr.add(JointJson.message(m));
                    }
                }
                case "send_message" -> {
                    if (!args.has("chatId") || !args.has("text")) return error("missing_args", "send_message requires chatId and text.");
                    Messenger.Line sent = sendViaActor(actor, args.get("chatId").asLong(), args.get("text").asText());
                    data.set("message", JointJson.line(sent));
                    if (sent.delivery() == Messenger.Delivery.FAILED) {
                        ObjectNode fail = error(sent.failureCode() == null ? "send_failed" : sent.failureCode(),
                                sent.failureMessage());
                        fail.set("data", data);
                        return fail;
                    }
                }
                case "mark_read" -> {
                    if (!args.has("chatId") || !args.has("messageId")) return error("missing_args", "mark_read requires chatId and messageId.");
                    api.markRead(args.get("chatId").asLong(), args.get("messageId").asLong());
                    data.put("marked", true);
                }
                case "list_boards" -> {
                    Long chatId = args.has("chatId") ? args.get("chatId").asLong() : null;
                    ArrayNode arr = data.putArray("boards");
                    for (BoardSummary b : api.boards(chatId)) arr.add(JointJson.boardSummary(b));
                }
                case "get_board" -> {
                    if (!args.has("boardId")) return error("missing_args", "get_board requires boardId.");
                    Board board = api.board(args.get("boardId").asLong());
                    data.set("board", JointJson.board(board));
                }
                case "assigned_cards" -> {
                    ArrayNode arr = data.putArray("cards");
                    for (CardRef ref : api.assignedCards()) arr.add(JointJson.cardRef(ref));
                }
                case "create_board" -> {
                    if (!args.has("chatId") || !args.has("title")) return error("missing_args", "create_board requires chatId and title.");
                    List<String> cols = args.has("columns") ? stringList(args.get("columns")) : List.of();
                    String template = args.has("template") ? args.get("template").asText() : (cols.isEmpty() ? "kanban" : "empty");
                    BoardPatch patch = api.createBoard(new CreateBoardRequest(
                            args.get("chatId").asLong(), args.get("title").asText(), template, cols));
                    data.set("patch", JointJson.boardPatch(patch));
                }
                case "update_board" -> {
                    if (!args.has("boardId") || !args.has("title")) return error("missing_args", "update_board requires boardId and title.");
                    data.set("patch", JointJson.boardPatch(api.updateBoard(
                            args.get("boardId").asLong(), new UpdateBoardRequest(args.get("title").asText()))));
                }
                case "delete_board" -> {
                    if (!args.has("boardId")) return error("missing_args", "delete_board requires boardId.");
                    data.set("patch", JointJson.boardPatch(api.deleteBoard(args.get("boardId").asLong())));
                }
                case "create_column" -> {
                    if (!args.has("boardId") || !args.has("title")) return error("missing_args", "create_column requires boardId and title.");
                    Boolean done = args.has("done") ? args.get("done").asBoolean() : null;
                    data.set("patch", JointJson.boardPatch(api.createColumn(
                            args.get("boardId").asLong(), new CreateColumnRequest(args.get("title").asText(), done))));
                }
                case "update_column" -> {
                    if (!args.has("columnId")) return error("missing_args", "update_column requires columnId.");
                    String title = args.has("title") ? args.get("title").asText() : null;
                    Boolean done = args.has("done") ? args.get("done").asBoolean() : null;
                    data.set("patch", JointJson.boardPatch(api.updateColumn(
                            args.get("columnId").asLong(), new UpdateColumnRequest(title, done))));
                }
                case "move_column" -> {
                    if (!args.has("columnId")) return error("missing_args", "move_column requires columnId.");
                    Long beforeCol = args.has("beforeColumnId") ? args.get("beforeColumnId").asLong() : null;
                    data.set("patch", JointJson.boardPatch(api.moveColumn(
                            args.get("columnId").asLong(), new MoveColumnRequest(beforeCol))));
                }
                case "delete_column" -> {
                    if (!args.has("columnId")) return error("missing_args", "delete_column requires columnId.");
                    data.set("patch", JointJson.boardPatch(api.deleteColumn(args.get("columnId").asLong())));
                }
                case "create_card" -> {
                    if (!args.has("boardId") || !args.has("columnId") || !args.has("title")) {
                        return error("missing_args", "create_card requires boardId, columnId and title.");
                    }
                    String desc = args.has("description") ? args.get("description").asText() : null;
                    String assignee = args.has("assignee") ? args.get("assignee").asText() : null;
                    data.set("patch", JointJson.boardPatch(api.createCard(
                            args.get("boardId").asLong(),
                            new CreateCardRequest(args.get("columnId").asLong(), args.get("title").asText(), desc, assignee))));
                }
                case "update_card" -> {
                    if (!args.has("cardId")) return error("missing_args", "update_card requires cardId.");
                    String title = args.has("title") ? args.get("title").asText() : null;
                    String desc = args.has("description") ? args.get("description").asText() : null;
                    String assignee = args.has("assignee") ? args.get("assignee").asText() : null;
                    data.set("patch", JointJson.boardPatch(api.updateCard(
                            args.get("cardId").asLong(), new UpdateCardRequest(title, desc, assignee))));
                }
                case "move_card" -> {
                    if (!args.has("cardId") || !args.has("columnId")) {
                        return error("missing_args", "move_card requires cardId and columnId.");
                    }
                    Long beforeCard = args.has("beforeCardId") ? args.get("beforeCardId").asLong() : null;
                    data.set("patch", JointJson.boardPatch(api.moveCard(
                            args.get("cardId").asLong(), new MoveCardRequest(args.get("columnId").asLong(), beforeCard))));
                }
                case "delete_card" -> {
                    if (!args.has("cardId")) return error("missing_args", "delete_card requires cardId.");
                    data.set("patch", JointJson.boardPatch(api.deleteCard(args.get("cardId").asLong())));
                }
                default -> {
                    return error("unknown_action", "Unsupported server_action: " + action);
                }
            }
            return out;
        } catch (ApiException e) {
            return error(e.code() == null ? "api_error" : e.code(), e.getMessage());
        } catch (IOException e) {
            return error("io_error", "Could not reach test server.");
        }
    }

    private Messenger.Line sendViaActor(HeadlessActor actor, long chatId, String text) throws Exception {
        if (actor.messenger == null) {
            actor.messenger = new Messenger(headlessTransport, serverAddress(), actor.username, actor.token,
                    new Messenger.Listener() {});
            actor.messenger.start();
        }
        return sendWithMessenger(actor.messenger, chatId, text);
    }

    private ObjectNode diagnostics(JsonNode args) throws Exception {
        boolean alive = server != null && server.running();
        String serverState = alive ? "running" : (serverPaused ? "paused" : "crashed");
        ObjectNode result = instance.objectNode()
                .put("ok", true)
                .put("session", session)
                .put("address", address())
                .put("port", port)
                .put("tls", options.tls())
                .put("defaultRole", options.defaultRole())
                .put("running", alive)
                .put("serverState", serverState);
        clients.keySet().forEach(result.putArray("clients")::add);
        actors.keySet().forEach(result.putArray("actors")::add);
        events.forEach(result.putArray("events")::add);
        ArrayNode summaries = result.putArray("clientSummaries");
        for (Map.Entry<String, ClientEntry> entry : clients.entrySet()) {
            ObjectNode summary = FxHarness.onFx(() -> new McpClient(entry.getValue().app())
                    .summary(entry.getKey(), entry.getValue().profile()));
            summaries.add(summary);
        }
        if (args.path("includeLogs").asBoolean(false)) {
            int maxLines = args.path("logLines").asInt(40);
            ArrayNode logs = result.putArray("serverLogs");
            for (String line : McpTestServer.sanitizedLogs(server, dir, maxLines)) logs.add(line);
        }
        return result;
    }

    ObjectNode sessionResourceSnapshot() {
        if (dir == null || session == null) {
            return instance.objectNode().put("active", false);
        }
        boolean alive = server != null && server.running();
        ObjectNode out = instance.objectNode()
                .put("active", true)
                .put("session", session)
                .put("address", address())
                .put("port", port)
                .put("tls", options.tls())
                .put("defaultRole", options.defaultRole())
                .put("running", alive)
                .put("serverState", alive ? "running" : (serverPaused ? "paused" : "crashed"));
        clients.keySet().forEach(out.putArray("clients")::add);
        actors.keySet().forEach(out.putArray("actors")::add);
        return out;
    }

    private void recordEvent(String tool) {
        if (events.size() == 32) events.removeFirst();
        events.add(tool);
    }

    private ServerAddress serverAddress() {
        return new ServerAddress(options.serverName(), "127.0.0.1", port,
                options.tls() ? ServerAddress.HTTPS : ServerAddress.HTTP);
    }

    private String address() {
        return options.tls() ? "https://127.0.0.1:" + port : "127.0.0.1:" + port;
    }

    private static List<String> stringList(JsonNode node) {
        if (node == null || !node.isArray()) return List.of();
        List<String> list = new ArrayList<>(node.size());
        node.forEach(item -> list.add(item.asText()));
        return list;
    }

    private static Messenger.Line sendWithMessenger(Messenger messenger, long chatId, String text) throws Exception {
        long onlineDeadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(10);
        while (messenger.state() != Messenger.State.ONLINE && System.nanoTime() < onlineDeadline) {
            if (messenger.state() == Messenger.State.SIGNED_OUT || messenger.state() == Messenger.State.CLOSED) {
                throw new ApiException("unauthorized", "Session is no longer active");
            }
            Thread.sleep(25);
        }
        if (messenger.state() != Messenger.State.ONLINE) {
            throw new IOException("Messenger did not connect in time");
        }
        messenger.openChat(chatId);
        long loadDeadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(5);
        while (!messenger.conversation(chatId).loaded() && System.nanoTime() < loadDeadline) {
            Thread.sleep(20);
        }
        long maxIdBefore = 0;
        int failedBefore = 0;
        for (Messenger.Line line : messenger.conversation(chatId).lines()) {
            if (line.messageId() != null && line.messageId() > maxIdBefore) maxIdBefore = line.messageId();
            if (line.delivery() == Messenger.Delivery.FAILED) failedBefore++;
        }
        messenger.send(chatId, text);
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(10);
        while (System.nanoTime() < deadline) {
            List<Messenger.Line> lines = messenger.conversation(chatId).lines();
            int failedNow = 0;
            Messenger.Line lastFailed = null;
            for (Messenger.Line line : lines) {
                if (line.delivery() == Messenger.Delivery.FAILED) {
                    failedNow++;
                    if (line.text().equals(text)) lastFailed = line;
                }
                if (line.delivery() == Messenger.Delivery.DELIVERED
                        && line.messageId() != null && line.messageId() > maxIdBefore
                        && line.author().equalsIgnoreCase(messenger.username())
                        && line.text().equals(text)) {
                    return line;
                }
            }
            if (failedNow > failedBefore && lastFailed != null) return lastFailed;
            Thread.sleep(25);
        }
        throw new IOException("Timed out waiting for message acknowledgement");
    }

    void stop() throws Exception {
        if (dir == null) return;
        try {
            for (ClientEntry entry : clients.values()) {
                if (entry.app().stage() != null) FxHarness.close(entry.app(), entry.app().stage());
            }
            for (HeadlessActor actor : actors.values()) {
                actor.close();
            }
            if (headlessTransport != null) {
                headlessTransport.close();
                headlessTransport = null;
            }
        } finally {
            clients.clear();
            actors.clear();
            events.clear();
            serverPaused = false;
            certSha256 = null;
            if (server != null) server.stop();
            server = null;
            McpTestServer.remove(dir);
            dir = null;
        }
    }
}
