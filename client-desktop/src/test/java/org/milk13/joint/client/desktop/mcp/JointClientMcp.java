package org.milk13.joint.client.desktop.mcp;

import static com.fasterxml.jackson.databind.node.JsonNodeFactory.instance;
import static org.milk13.joint.client.desktop.mcp.McpSchema.error;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.TimeUnit;
import org.milk13.joint.client.core.ApiException;
import org.milk13.joint.client.core.AuthClient;
import org.milk13.joint.client.core.Disconnect;
import org.milk13.joint.client.core.JointApi;
import org.milk13.joint.client.core.Messenger;
import org.milk13.joint.client.core.ProbeResult;
import org.milk13.joint.client.core.ServerAddress;
import org.milk13.joint.client.jvm.ClientStore;
import org.milk13.joint.client.jvm.ClientTransports;
import org.milk13.joint.client.okhttp.OkHttpTransport;
import org.milk13.joint.protocol.ProtocolConstants.Features;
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
import org.milk13.joint.protocol.api.ServerInfo;
import org.milk13.joint.protocol.api.UpdateBoardRequest;
import org.milk13.joint.protocol.api.UpdateCardRequest;
import org.milk13.joint.protocol.api.UpdateColumnRequest;
import org.milk13.joint.protocol.api.UserSummary;
import org.milk13.joint.protocol.message.ChatMessagePayload;

/**
 * Direct-usage MCP server for Joint (joint-client): connects an AI agent to a real Joint server
 * through ClientStore, pinned TLS transport, Messenger (live WebSocket + catch-up), JointApi and
 * BoardStore for messaging, user/role administration, and Kanban board workflows.
 */
public final class JointClientMcp implements McpServer.Handler {

    private static final String INSTRUCTIONS = """
            Joint direct-usage MCP server (joint-client).
            Start with list_profiles() to see saved accounts, or probe_server(address) + connect(...) to connect
            to a Joint server. Never echo or store passwords/tokens.
            Once connected, use list_chats / get_messages / send_message / mark_read / wait_events for live messaging,
            list_users / set_user_role for team management, and list_boards / get_board / my_cards / manage_board /
            manage_column / manage_card for Kanban boards.
            """;

    private record LiveEvent(long seq, String type, Long chatId, Long boardId, String detail, String at) {
        ObjectNode toJson() {
            ObjectNode n = instance.objectNode()
                    .put("seq", seq)
                    .put("type", type)
                    .put("at", at);
            if (chatId != null) n.put("chatId", chatId);
            if (boardId != null) n.put("boardId", boardId);
            if (detail != null && !detail.isEmpty()) n.put("detail", detail);
            return n;
        }
    }

    private final ClientStore store;
    private final OkHttpTransport transport;
    private final Object eventLock = new Object();
    private final ArrayDeque<LiveEvent> eventBuffer = new ArrayDeque<>();
    private final java.util.Map<Long, Long> lastSeenMessageByChat = new java.util.concurrent.ConcurrentHashMap<>();
    private long eventSeq;
    private volatile boolean readyForLiveDiff;
    private Messenger messenger;
    private JointApi api;
    private ServerAddress currentServer;
    private ServerInfo currentServerInfo;
    private volatile boolean waitCancelled;

    public JointClientMcp(ClientStore store) {
        this.store = store;
        this.transport = ClientTransports.create(store);
    }

    public static void main(String[] args) throws Exception {
        PrintStream protocolOut = new PrintStream(System.out, true, StandardCharsets.UTF_8);
        System.setOut(System.err);
        Locale.setDefault(Locale.ENGLISH);
        JointClientMcp handler = new JointClientMcp(ClientStore.standard());
        McpServer server = new McpServer(handler, protocolOut);
        server.serve(System.in);
    }

    @Override
    public String serverName() {
        return "joint-client";
    }

    @Override
    public String serverVersion() {
        return "1.0";
    }

    @Override
    public String instructions() {
        return INSTRUCTIONS;
    }

    @Override
    public Collection<ObjectNode> tools() {
        return JointClientTools.TOOLS.values();
    }

    @Override
    public boolean validToolCall(String name, JsonNode args) {
        return JointClientTools.valid(name, args);
    }

    @Override
    public Collection<ObjectNode> resources() {
        return JointClientTools.RESOURCES;
    }

    @Override
    public Collection<ObjectNode> prompts() {
        return JointClientTools.PROMPTS;
    }

    @Override
    public McpServer.ResourceContent readResource(String uri) throws Exception {
        ObjectNode node = switch (uri) {
            case "joint://status" -> statusData();
            case "joint://chats" -> {
                if (messenger == null) yield error("not_connected", "Call connect first.");
                ObjectNode d = instance.objectNode().put("ok", true);
                ArrayNode arr = d.putArray("chats");
                for (ChatSummary c : messenger.chats()) arr.add(JointJson.chat(c));
                yield d;
            }
            case "joint://boards" -> {
                if (messenger == null) yield error("not_connected", "Call connect first.");
                ObjectNode d = instance.objectNode().put("ok", true);
                ArrayNode arr = d.putArray("boards");
                for (BoardSummary b : messenger.boards().list()) arr.add(JointJson.boardSummary(b));
                yield d;
            }
            case "joint://cards/assigned" -> {
                if (api == null) yield error("not_connected", "Call connect first.");
                ObjectNode d = instance.objectNode().put("ok", true);
                ArrayNode arr = d.putArray("cards");
                for (CardRef ref : api.assignedCards()) arr.add(JointJson.cardRef(ref));
                yield d;
            }
            default -> null;
        };
        if (node == null) return null;
        return new McpServer.ResourceContent(uri, "application/json",
                McpServer.JSON.writerWithDefaultPrettyPrinter().writeValueAsString(node));
    }

    @Override
    public McpServer.PromptResult getPrompt(String name, JsonNode args) {
        return switch (name) {
            case "unread-digest" -> new McpServer.PromptResult(
                    "Summarize all unread messages across Joint chats.",
                    "Call list_chats(unreadOnly=true). For each unread chat, fetch the newest messages via get_messages(chatId, limit=20) and produce a concise digest grouped by chat with action items. Do not mark chats read unless asked.");
            case "my-tasks" -> new McpServer.PromptResult(
                    "Summarize Kanban cards assigned to the connected user.",
                    "Call my_cards() and list_boards(). Group assigned cards by board and done/open status, highlighting any cards without descriptions.");
            case "triage-board" -> {
                String boardId = args.path("boardId").asText("");
                yield new McpServer.PromptResult(
                        "Inspect and triage a Joint Kanban board.",
                        "Call get_board(boardId=" + boardId + "). Summarize column counts, unassigned cards, and suggest concrete card moves or assignments.");
            }
            default -> null;
        };
    }

    @Override
    public void onCancelRequested() {
        waitCancelled = true;
        synchronized (eventLock) {
            eventLock.notifyAll();
        }
    }

    @Override
    public ObjectNode onToolException(Throwable e) {
        return error("internal_error", "Operation failed (" + e.getClass().getSimpleName() + ").");
    }

    @Override
    public void shutdown() {
        disconnectInternal();
        transport.close();
    }

    private static final class NotConnectedException extends RuntimeException {
        NotConnectedException() {
            super("Not connected. Call connect() first.");
        }
    }

    @Override
    public void onToolStart() {
        waitCancelled = false;
    }

    @Override
    public McpServer.ToolResult callTool(String name, JsonNode args) throws Exception {
        try {
            return McpServer.ToolResult.of(dispatch(name, args));
        } catch (NotConnectedException e) {
            return McpServer.ToolResult.of(error("not_connected", e.getMessage()));
        } catch (ApiException e) {
            return McpServer.ToolResult.of(error(e.code() == null ? "api_error" : e.code(), e.getMessage()));
        } catch (IllegalArgumentException e) {
            return McpServer.ToolResult.of(error("bad_request", e.getMessage()));
        } catch (IOException e) {
            return McpServer.ToolResult.of(error("network_error", safeMessage(e)));
        }
    }

    private ObjectNode dispatch(String name, JsonNode args) throws Exception {
        return switch (name) {
            case "list_profiles" -> listProfiles();
            case "probe_server" -> probeServer(args.get("address").asText());
            case "trust_server" -> trustServer(args.get("address").asText(), args.get("fingerprint").asText());
            case "connect" -> connect(args);
            case "disconnect" -> {
                disconnectInternal();
                ObjectNode out = ok();
                out.putObject("data").put("connected", false);
                yield out;
            }
            case "status" -> {
                ObjectNode out = ok();
                out.set("data", statusData());
                yield out;
            }
            case "list_users" -> {
                JointApi activeApi = requireConnectedApi();
                ObjectNode out = ok();
                ArrayNode arr = out.putObject("data").putArray("users");
                for (UserSummary u : activeApi.users(args.path("query").asText(""))) arr.add(JointJson.user(u));
                yield out;
            }
            case "set_user_role" -> {
                JointApi activeApi = requireConnectedApi();
                UserSummary updated = activeApi.setRole(args.get("username").asText(), args.get("role").asText());
                ObjectNode out = ok();
                out.putObject("data").set("user", JointJson.user(updated));
                yield out;
            }
            case "list_chats" -> listChats(args);
            case "get_messages" -> getMessages(args);
            case "send_message" -> sendMessage(args.get("chatId").asLong(), args.get("text").asText());
            case "mark_read" -> markRead(args);
            case "wait_events" -> waitEvents(args.path("sinceSeq").asLong(0), args.path("timeoutMs").asInt(10_000));
            case "open_direct_chat" -> {
                Messenger m = requireConnectedMessenger();
                ChatSummary chat = unwrapFuture(m.openDirect(args.get("username").asText()));
                ObjectNode out = ok();
                out.putObject("data").set("chat", JointJson.chat(chat));
                yield out;
            }
            case "create_group" -> {
                Messenger m = requireConnectedMessenger();
                ChatSummary chat = unwrapFuture(m.createGroup(args.get("title").asText(), stringList(args.get("members"))));
                ObjectNode out = ok();
                out.putObject("data").set("chat", JointJson.chat(chat));
                yield out;
            }
            case "add_group_member" -> {
                Messenger m = requireConnectedMessenger();
                ChatSummary chat = unwrapFuture(m.addMember(args.get("chatId").asLong(), args.get("username").asText()));
                ObjectNode out = ok();
                out.putObject("data").set("chat", JointJson.chat(chat));
                yield out;
            }
            case "list_boards" -> {
                JointApi activeApi = requireConnectedApi();
                Long chatId = args.has("chatId") ? args.get("chatId").asLong() : null;
                ObjectNode out = ok();
                ArrayNode arr = out.putObject("data").putArray("boards");
                for (BoardSummary b : activeApi.boards(chatId)) arr.add(JointJson.boardSummary(b));
                yield out;
            }
            case "get_board" -> {
                Messenger m = requireConnectedMessenger();
                long boardId = args.get("boardId").asLong();
                Board board = m.supports(Features.BOARDS)
                        ? unwrapFuture(m.boards().openBoard(boardId))
                        : requireConnectedApi().board(boardId);
                ObjectNode out = ok();
                out.putObject("data").set("board", JointJson.board(board));
                yield out;
            }
            case "my_cards" -> {
                JointApi activeApi = requireConnectedApi();
                ObjectNode out = ok();
                ArrayNode arr = out.putObject("data").putArray("cards");
                for (CardRef ref : activeApi.assignedCards()) arr.add(JointJson.cardRef(ref));
                yield out;
            }
            case "manage_board" -> manageBoard(args);
            case "manage_column" -> manageColumn(args);
            case "manage_card" -> manageCard(args);
            default -> error("unknown_tool");
        };
    }

    private ObjectNode listProfiles() {
        ObjectNode out = ok();
        ObjectNode data = out.putObject("data");
        ArrayNode profiles = data.putArray("profiles");
        for (ClientStore.Profile p : store.accounts()) profiles.add(JointJson.profile(p));
        ArrayNode servers = data.putArray("servers");
        for (ClientStore.SavedServer s : store.servers()) {
            servers.addObject()
                    .put("name", s.name())
                    .put("host", s.host())
                    .put("port", s.port())
                    .put("scheme", s.scheme())
                    .put("authority", s.address().authority())
                    .put("tlsPinned", s.certSha256() != null);
        }
        return out;
    }

    private ObjectNode probeServer(String addressText) throws InterruptedException {
        ServerAddress parsed = ServerAddress.parse(addressText);
        ProbeResult result = OkHttpTransport.probe(addressText);
        ClientStore.SavedServer saved = store.servers().stream()
                .filter(s -> s.host().equalsIgnoreCase(parsed.host()) && s.port() == parsed.port())
                .findFirst().orElse(null);
        ProbeResult.Decision decision = result.decision(
                saved == null ? null : saved.scheme(),
                saved == null ? null : saved.certSha256());
        ObjectNode out = ok();
        ObjectNode data = out.putObject("data")
                .put("reachable", result.reachable())
                .put("scheme", result.scheme())
                .put("decision", decision.name());
        if (result.certSha256() != null) data.put("certSha256", result.certSha256());
        if (result.certNotAfter() != null) data.put("certNotAfter", result.certNotAfter().toString());
        if (result.info() != null) data.set("server", JointJson.serverInfo(result.info()));
        if (result.failure() != null) data.put("failure", result.failure());
        return out;
    }

    private ObjectNode trustServer(String addressText, String fingerprint) {
        ServerAddress address = ServerAddress.parse(addressText);
        String previous = store.servers().stream()
                .filter(s -> s.address().sameServer(address))
                .map(ClientStore.SavedServer::certSha256)
                .findFirst().orElse(null);
        ClientStore.SavedServer saved = store.confirmFingerprint(address, previous, fingerprint);
        ObjectNode out = ok();
        out.putObject("data")
                .put("authority", saved.address().authority())
                .put("scheme", saved.scheme())
                .put("certSha256", saved.certSha256());
        return out;
    }

    private ObjectNode connect(JsonNode args) throws Exception {
        ServerAddress targetServer;
        String username;
        String token;

        if (args.has("password")) {
            targetServer = ServerAddress.parse(args.get("address").asText());
            String requestedUser = args.get("username").asText();
            String password = args.get("password").asText();
            AuthClient auth = new AuthClient(transport, targetServer);
            AuthResponse resp = args.path("register").asBoolean(false)
                    ? auth.register(requestedUser, password)
                    : auth.login(requestedUser, password);
            ServerInfo info = new JointApi(transport, targetServer, null).serverInfo();
            if (info.name() != null && !info.name().isBlank()) targetServer = targetServer.withName(info.name());
            username = resp.username();
            token = resp.token();
            if (args.path("remember").asBoolean(false)) {
                store.saveAccount(targetServer, username, token, resp.expiresAt());
            }
        } else {
            List<ClientStore.Profile> candidates = store.accounts();
            String filterUser = args.path("username").asText("");
            String filterAddr = args.path("address").asText("");
            ServerAddress parsedFilter = filterAddr.isEmpty() ? null : ServerAddress.parse(filterAddr);
            List<ClientStore.Profile> matched = new ArrayList<>();
            for (ClientStore.Profile p : candidates) {
                if (!p.usable()) continue;
                if (!filterUser.isEmpty() && !p.username().equalsIgnoreCase(filterUser)) continue;
                if (parsedFilter != null && !p.address().sameServer(parsedFilter)) continue;
                matched.add(p);
            }
            if (matched.isEmpty()) {
                return error("no_profile",
                        "No usable saved profile matched. Call list_profiles or pass address, username and password.");
            }
            ClientStore.Profile chosen = matched.getFirst();
            targetServer = chosen.address();
            username = chosen.username();
            token = chosen.token();
            store.touch(chosen);
        }

        disconnectInternal();
        readyForLiveDiff = false;
        lastSeenMessageByChat.clear();
        JointApi nextApi = new JointApi(transport, targetServer, token);
        ServerInfo info = nextApi.serverInfo();
        Messenger nextMessenger = new Messenger(transport, targetServer, username, token, new Messenger.Listener() {
            @Override
            public void onStateChanged(Messenger.State state, Disconnect problem) {
                String detail = problem == null ? state.name() : state.name() + ":" + problem.problem().name();
                recordEvent("state", null, null, detail);
            }

            @Override
            public void onChatsChanged() {
                Messenger active = messenger;
                if (readyForLiveDiff && active != null) {
                    for (ChatSummary chat : active.chats()) {
                        ChatMessagePayload last = chat.lastMessage();
                        if (last != null) {
                            Long prev = lastSeenMessageByChat.put(chat.id(), last.messageId());
                            if (prev == null || last.messageId() > prev) {
                                String preview = last.text().length() > 120
                                        ? last.text().substring(0, 120) + "..." : last.text();
                                recordEvent("message", chat.id(), null, last.author() + ": " + preview);
                            }
                        }
                    }
                }
                recordEvent("chats", null, null, null);
            }

            @Override
            public void onBoardsChanged() {
                recordEvent("boards", null, null, null);
            }

            @Override
            public void onBoardChanged(long boardId) {
                recordEvent("board", null, boardId, null);
            }

            @Override
            public void onMessagesChanged(long chatId) {
                recordEvent("message", chatId, null, null);
            }

            @Override
            public void onRoleChanged() {
                recordEvent("role", null, null, messenger == null ? null : messenger.role());
            }

            @Override
            public void onProblem(String code, String message) {
                recordEvent("problem", null, null, code);
            }
        });
        nextMessenger.start();
        long deadline = System.nanoTime() + TimeUnit.MILLISECONDS.toNanos(args.path("timeoutMs").asInt(10_000));
        while (nextMessenger.state() != Messenger.State.ONLINE && System.nanoTime() < deadline) {
            if (nextMessenger.state() == Messenger.State.SIGNED_OUT) {
                nextMessenger.closeAndWait(2_000);
                return error("unauthorized", "Saved session token was rejected by the server. Re-authenticate with password.");
            }
            if (waitCancelled) {
                nextMessenger.closeAndWait(2_000);
                return error("cancelled");
            }
            Thread.sleep(25);
        }
        if (nextMessenger.state() != Messenger.State.ONLINE) {
            Disconnect problem = nextMessenger.problem();
            nextMessenger.closeAndWait(2_000);
            return error("connect_timeout", problem == null ? "Could not reach ONLINE state in time."
                    : "Connection failed: " + problem.problem().name());
        }
        this.messenger = nextMessenger;
        this.api = nextApi;
        this.currentServer = targetServer;
        this.currentServerInfo = info;
        for (ChatSummary chat : nextMessenger.chats()) {
            if (chat.lastMessage() != null) {
                lastSeenMessageByChat.put(chat.id(), chat.lastMessage().messageId());
            }
        }
        this.readyForLiveDiff = true;

        ObjectNode out = ok();
        out.set("data", statusData());
        return out;
    }

    private ObjectNode listChats(JsonNode args) throws Exception {
        Messenger m = requireConnectedMessenger();
        String query = args.path("query").asText("").trim().toLowerCase(Locale.ROOT);
        String kind = args.path("kind").asText("");
        boolean unreadOnly = args.path("unreadOnly").asBoolean(false);
        ObjectNode out = ok();
        ArrayNode arr = out.putObject("data").putArray("chats");
        for (ChatSummary chat : m.chats()) {
            if (!kind.isEmpty() && !kind.equals(chat.kind())) continue;
            if (unreadOnly && chat.unreadCount() <= 0) continue;
            String title = chat.title() == null ? "" : chat.title();
            if (!query.isEmpty() && !title.toLowerCase(Locale.ROOT).contains(query)
                    && chat.members().stream().noneMatch(u -> u.toLowerCase(Locale.ROOT).contains(query))) {
                continue;
            }
            arr.add(JointJson.chat(chat));
        }
        return out;
    }

    private ObjectNode getMessages(JsonNode args) throws Exception {
        JointApi activeApi = requireConnectedApi();
        long chatId = args.get("chatId").asLong();
        Long before = args.has("before") ? args.get("before").asLong() : null;
        Long after = args.has("after") ? args.get("after").asLong() : null;
        int limit = args.path("limit").asInt(50);
        List<ChatMessagePayload> messages = activeApi.messages(chatId, before, after, limit);
        ObjectNode out = ok();
        ObjectNode data = out.putObject("data").put("chatId", chatId).put("count", messages.size());
        ArrayNode arr = data.putArray("messages");
        for (ChatMessagePayload msg : messages) arr.add(JointJson.message(msg));
        return out;
    }

    private ObjectNode sendMessage(long chatId, String text) throws Exception {
        Messenger m = requireConnectedMessenger();
        if (m.state() != Messenger.State.ONLINE) {
            return error("offline", "Messenger is currently " + m.state() + ". Wait for reconnect or reconnect.");
        }
        m.openChat(chatId);
        long loadDeadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(5);
        while (!m.conversation(chatId).loaded() && System.nanoTime() < loadDeadline) {
            Thread.sleep(20);
        }
        long maxIdBefore = 0;
        int failedBefore = 0;
        for (Messenger.Line line : m.conversation(chatId).lines()) {
            if (line.messageId() != null && line.messageId() > maxIdBefore) maxIdBefore = line.messageId();
            if (line.delivery() == Messenger.Delivery.FAILED) failedBefore++;
        }
        m.send(chatId, text);
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(10);
        while (System.nanoTime() < deadline) {
            if (waitCancelled) return error("cancelled");
            List<Messenger.Line> lines = m.conversation(chatId).lines();
            int failedNow = 0;
            Messenger.Line lastFailed = null;
            for (Messenger.Line line : lines) {
                if (line.delivery() == Messenger.Delivery.FAILED) {
                    failedNow++;
                    if (line.text().equals(text)) lastFailed = line;
                }
                if (line.delivery() == Messenger.Delivery.DELIVERED
                        && line.messageId() != null && line.messageId() > maxIdBefore
                        && line.author().equalsIgnoreCase(m.username())
                        && line.text().equals(text)) {
                    ObjectNode out = ok();
                    out.putObject("data").set("message", JointJson.line(line));
                    return out;
                }
            }
            if (failedNow > failedBefore && lastFailed != null) {
                ObjectNode fail = error(lastFailed.failureCode() == null ? "send_failed" : lastFailed.failureCode(),
                        lastFailed.failureMessage());
                fail.putObject("data").set("message", JointJson.line(lastFailed));
                return fail;
            }
            Thread.sleep(25);
        }
        return error("timeout", "Timed out waiting for server acknowledgement. Do not blindly resend before checking get_messages.");
    }

    private ObjectNode markRead(JsonNode args) throws Exception {
        JointApi activeApi = requireConnectedApi();
        long chatId = args.get("chatId").asLong();
        long messageId;
        if (args.has("messageId")) {
            messageId = args.get("messageId").asLong();
        } else {
            List<ChatMessagePayload> latest = activeApi.messages(chatId, null, null, 1);
            if (latest.isEmpty()) {
                ObjectNode out = ok();
                out.putObject("data").put("chatId", chatId).put("marked", false);
                return out;
            }
            messageId = latest.getLast().messageId();
        }
        activeApi.markRead(chatId, messageId);
        ObjectNode out = ok();
        out.putObject("data").put("chatId", chatId).put("messageId", messageId).put("marked", true);
        return out;
    }

    private ObjectNode waitEvents(long sinceSeq, int timeoutMs) throws InterruptedException {
        requireConnectedMessenger();
        long deadlineMs = System.currentTimeMillis() + timeoutMs;
        List<LiveEvent> matched;
        long latestSeq;
        synchronized (eventLock) {
            while (true) {
                matched = collectEventsAfter(sinceSeq);
                latestSeq = eventSeq;
                if (!matched.isEmpty() || waitCancelled) break;
                long remaining = deadlineMs - System.currentTimeMillis();
                if (remaining <= 0) break;
                eventLock.wait(remaining);
            }
        }
        ObjectNode out = ok();
        ObjectNode data = out.putObject("data")
                .put("lastSeq", latestSeq)
                .put("timedOut", matched.isEmpty() && !waitCancelled)
                .put("cancelled", waitCancelled);
        ArrayNode arr = data.putArray("events");
        for (LiveEvent ev : matched) arr.add(ev.toJson());
        return out;
    }

    private ObjectNode manageBoard(JsonNode args) throws Exception {
        Messenger m = requireConnectedMessenger();
        String action = args.get("action").asText();
        BoardPatch patch = switch (action) {
            case "create" -> {
                if (!args.has("chatId") || !args.has("title")) {
                    throw new IllegalArgumentException("manage_board(create) requires chatId and title.");
                }
                List<String> cols = stringList(args.get("columns"));
                String template = args.has("template") ? args.get("template").asText() : (cols.isEmpty() ? "kanban" : "empty");
                yield unwrapFuture(m.boards().createBoard(new CreateBoardRequest(
                        args.get("chatId").asLong(),
                        args.get("title").asText(),
                        template,
                        cols)));
            }
            case "update" -> {
                if (!args.has("boardId") || !args.has("title")) {
                    throw new IllegalArgumentException("manage_board(update) requires boardId and title.");
                }
                yield unwrapFuture(m.boards().updateBoard(
                        args.get("boardId").asLong(), new UpdateBoardRequest(args.get("title").asText())));
            }
            case "delete" -> {
                if (!args.has("boardId")) {
                    throw new IllegalArgumentException("manage_board(delete) requires boardId.");
                }
                yield unwrapFuture(m.boards().deleteBoard(args.get("boardId").asLong()));
            }
            default -> throw new IllegalArgumentException("Unsupported action: " + action);
        };
        ObjectNode out = ok();
        out.putObject("data").set("patch", JointJson.boardPatch(patch));
        return out;
    }

    private ObjectNode manageColumn(JsonNode args) throws Exception {
        Messenger m = requireConnectedMessenger();
        String action = args.get("action").asText();
        BoardPatch patch = switch (action) {
            case "create" -> {
                if (!args.has("boardId") || !args.has("title")) {
                    throw new IllegalArgumentException("manage_column(create) requires boardId and title.");
                }
                yield unwrapFuture(m.boards().createColumn(args.get("boardId").asLong(),
                        new CreateColumnRequest(args.get("title").asText(),
                                args.has("done") ? args.get("done").asBoolean() : null)));
            }
            case "update" -> {
                if (!args.has("columnId")) {
                    throw new IllegalArgumentException("manage_column(update) requires columnId.");
                }
                yield unwrapFuture(m.boards().updateColumn(args.get("columnId").asLong(),
                        new UpdateColumnRequest(
                                args.has("title") ? args.get("title").asText() : null,
                                args.has("done") ? args.get("done").asBoolean() : null)));
            }
            case "move" -> {
                if (!args.has("columnId")) {
                    throw new IllegalArgumentException("manage_column(move) requires columnId.");
                }
                yield unwrapFuture(m.boards().moveColumn(args.get("columnId").asLong(),
                        new MoveColumnRequest(args.has("beforeColumnId") ? args.get("beforeColumnId").asLong() : null)));
            }
            case "delete" -> {
                if (!args.has("columnId")) {
                    throw new IllegalArgumentException("manage_column(delete) requires columnId.");
                }
                yield unwrapFuture(m.boards().deleteColumn(args.get("columnId").asLong()));
            }
            default -> throw new IllegalArgumentException("Unsupported action: " + action);
        };
        ObjectNode out = ok();
        out.putObject("data").set("patch", JointJson.boardPatch(patch));
        return out;
    }

    private ObjectNode manageCard(JsonNode args) throws Exception {
        Messenger m = requireConnectedMessenger();
        String action = args.get("action").asText();
        BoardPatch patch = switch (action) {
            case "create" -> {
                if (!args.has("boardId") || !args.has("columnId") || !args.has("title")) {
                    throw new IllegalArgumentException("manage_card(create) requires boardId, columnId and title.");
                }
                yield unwrapFuture(m.boards().createCard(args.get("boardId").asLong(),
                        new CreateCardRequest(
                                args.get("columnId").asLong(),
                                args.get("title").asText(),
                                args.has("description") ? args.get("description").asText() : null,
                                args.has("assignee") ? args.get("assignee").asText() : null)));
            }
            case "update" -> {
                if (!args.has("cardId")) {
                    throw new IllegalArgumentException("manage_card(update) requires cardId.");
                }
                yield unwrapFuture(m.boards().updateCard(args.get("cardId").asLong(),
                        new UpdateCardRequest(
                                args.has("title") ? args.get("title").asText() : null,
                                args.has("description") ? args.get("description").asText() : null,
                                args.has("assignee") ? args.get("assignee").asText() : null)));
            }
            case "move" -> {
                if (!args.has("cardId") || !args.has("columnId")) {
                    throw new IllegalArgumentException("manage_card(move) requires cardId and columnId.");
                }
                yield unwrapFuture(m.boards().moveCard(args.get("cardId").asLong(),
                        new MoveCardRequest(
                                args.get("columnId").asLong(),
                                args.has("beforeCardId") ? args.get("beforeCardId").asLong() : null)));
            }
            case "delete" -> {
                if (!args.has("cardId")) {
                    throw new IllegalArgumentException("manage_card(delete) requires cardId.");
                }
                yield unwrapFuture(m.boards().deleteCard(args.get("cardId").asLong()));
            }
            default -> throw new IllegalArgumentException("Unsupported action: " + action);
        };
        ObjectNode out = ok();
        out.putObject("data").set("patch", JointJson.boardPatch(patch));
        return out;
    }

    private ObjectNode statusData() {
        ObjectNode data = instance.objectNode().put("connected", messenger != null);
        synchronized (eventLock) {
            data.put("lastEventSeq", eventSeq);
        }
        if (messenger == null) return data;
        data.put("connectionState", messenger.state().name())
                .put("username", messenger.username())
                .put("unreadTotal", messenger.unreadTotal())
                .put("chatsCount", messenger.chats().size())
                .put("boardsCount", messenger.boards().list().size());
        if (messenger.role() != null) data.put("role", messenger.role());
        if (currentServer != null) data.put("address", currentServer.typed());
        if (currentServerInfo != null) data.set("server", JointJson.serverInfo(currentServerInfo));
        ArrayNode feats = data.putArray("features");
        messenger.features().forEach(feats::add);
        return data;
    }

    private void recordEvent(String type, Long chatId, Long boardId, String detail) {
        synchronized (eventLock) {
            eventSeq++;
            if (eventBuffer.size() == 200) eventBuffer.removeFirst();
            eventBuffer.addLast(new LiveEvent(eventSeq, type, chatId, boardId, detail, Instant.now().toString()));
            eventLock.notifyAll();
        }
    }

    private List<LiveEvent> collectEventsAfter(long sinceSeq) {
        List<LiveEvent> out = new ArrayList<>();
        for (LiveEvent ev : eventBuffer) {
            if (ev.seq() > sinceSeq) out.add(ev);
        }
        return out;
    }

    private Messenger requireConnectedMessenger() {
        if (messenger == null) {
            throw new NotConnectedException();
        }
        return messenger;
    }

    private JointApi requireConnectedApi() {
        if (api == null) {
            throw new NotConnectedException();
        }
        return api;
    }

    private void disconnectInternal() {
        if (messenger != null) {
            messenger.closeAndWait(3_000);
            messenger = null;
        }
        api = null;
        currentServer = null;
        currentServerInfo = null;
    }

    private static <T> T unwrapFuture(java.util.concurrent.CompletableFuture<T> future) throws Exception {
        try {
            return future.get(15, TimeUnit.SECONDS);
        } catch (java.util.concurrent.ExecutionException e) {
            Throwable cause = e.getCause();
            if (cause instanceof Exception ex) throw ex;
            throw new IOException(cause);
        }
    }

    private static List<String> stringList(JsonNode node) {
        if (node == null || !node.isArray()) return List.of();
        List<String> list = new ArrayList<>(node.size());
        node.forEach(item -> list.add(item.asText()));
        return list;
    }

    private static String safeMessage(IOException e) {
        String msg = e.getMessage();
        return msg == null || msg.isBlank() ? e.getClass().getSimpleName() : e.getClass().getSimpleName() + ": " + msg;
    }

    private static ObjectNode ok() {
        return McpSchema.ok();
    }
}
