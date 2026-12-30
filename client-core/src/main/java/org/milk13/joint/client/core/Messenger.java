package org.milk13.joint.client.core;

import java.io.IOException;
import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import org.milk13.joint.client.core.transport.Transport;
import org.milk13.joint.protocol.ErrorCodes;
import org.milk13.joint.protocol.ProtocolConstants;
import org.milk13.joint.protocol.api.BoardPatch;
import org.milk13.joint.protocol.api.AuditEntry;
import org.milk13.joint.protocol.api.ChatSummary;
import org.milk13.joint.protocol.api.CreateInviteRequest;
import org.milk13.joint.protocol.api.InviteResponse;
import org.milk13.joint.protocol.api.ServerInfo;
import org.milk13.joint.protocol.api.ServerSettings;
import org.milk13.joint.protocol.api.UpdateServerSettingsRequest;
import org.milk13.joint.protocol.api.UserSummary;
import org.milk13.joint.protocol.message.AckPayload;
import org.milk13.joint.protocol.message.ChatMessagePayload;
import org.milk13.joint.protocol.message.ErrorPayload;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * The state of a logged-in client, independent of any user interface: the connection to the
 * server, the chat list with unread counters, and the messages of the chats the user has
 * opened. The desktop, terminal and (later) Android clients show this state and call its
 * methods; none of them talks to the server on its own.
 *
 * <p><b>Threads.</b> All work, including the network requests, runs on one background thread
 * of this object, so the methods return at once and may be called from a UI thread. The
 * {@link Listener} is called on that background thread: a UI must switch to its own thread
 * before touching its widgets. The getters return immutable snapshots and may be called from
 * any thread.
 *
 * <p><b>Connection.</b> After {@link #start()} the messenger connects, and reconnects on its own
 * after a lost connection (after 1, 2, 5, 10, then every 30 seconds; {@link #reconnectNow()}
 * skips the wait). Pinned sessions can rediscover a moved server. On every
 * (re)connect it opens the WebSocket first and then reads the chat list and the messages it has
 * missed over REST, so nothing is lost and nothing is shown twice. When the server rejects the
 * session token, the state becomes {@link State#SIGNED_OUT} and it stops: the user must log in again.
 *
 * <p><b>Sending.</b> A message is shown at once as {@link Delivery#SENDING}; when the server
 * confirms it, the stored message takes its place. If the server rejects it, or the connection
 * breaks before the confirmation, it stays visible as {@link Delivery#FAILED}. After connecting,
 * offline failures younger than ten minutes are retried automatically, in creation order per chat.
 * Other failures remain until {@link #retry} or {@link #dismiss}. A retry uses the same envelope
 * id so the server can return the stored message if only the confirmation was lost.
 */
public final class Messenger implements AutoCloseable {

    /** The connection state shown to the user. */
    public enum State {
        /** Not started yet, or no connection; see {@link Messenger#problem()} and {@link Messenger#nextRetryAtMillis()}. */
        OFFLINE,
        CONNECTING,
        ONLINE,
        /** The server no longer accepts the session token: log in again. */
        SIGNED_OUT,
        /** {@link Messenger#close()} or {@link Messenger#logout()} was called. */
        CLOSED
    }

    /** Whether a line of a conversation has reached the server. */
    public enum Delivery { DELIVERED, SENDING, FAILED }

    /** {@link Line#failureCode()} of a message that could not be sent because there was no connection. */
    public static final String FAILURE_OFFLINE = "offline";

    /**
     * One message of a conversation as the user sees it.
     *
     * @param localId        identifies a line that is not {@link Delivery#DELIVERED}, for
     *                       {@link Messenger#retry} and {@link Messenger#dismiss}; otherwise {@code null}
     * @param messageId      the server's id; {@code null} until the message is delivered
     * @param failureCode    for {@link Delivery#FAILED}: {@link #FAILURE_OFFLINE} or one of
     *                       {@link ErrorCodes}
     * @param failureMessage for {@link Delivery#FAILED}: the reason in English
     */
    public record Line(String localId, Long messageId, long chatId, String author, String text, Instant sentAt,
                       Delivery delivery, String failureCode, String failureMessage) {
    }

    /**
     * The messages of one chat.
     *
     * @param lines    delivered messages in the server's order, then the ones being sent or failed
     * @param loaded   {@code false} until the history has been read from the server
     * @param hasOlder whether {@link Messenger#loadOlder} can bring more
     */
    public record Conversation(List<Line> lines, boolean loaded, boolean hasOlder) {
    }

    /** Receives changes; called on the messenger's background thread, one call at a time. */
    public interface Listener {

        /** @param problem for {@link State#OFFLINE}: why (may be {@code null}); otherwise {@code null} */
        default void onStateChanged(State state, Disconnect problem) {
        }

        /** The chat list, an unread counter or a last message changed: read {@link Messenger#chats()}. */
        default void onChatsChanged() {
        }

        default void onBoardsChanged() {
        }

        default void onBoardChanged(long boardId) {
        }

        /** The messages of this chat changed: read {@link Messenger#conversation}. */
        default void onMessagesChanged(long chatId) {
        }

        /**
         * The role of the user on the server is known now, or has changed: read
         * {@link Messenger#role()} and adjust what the user is offered.
         */
        default void onRoleChanged() {
        }

        /**
         * A request failed and no line of a conversation shows it, for example the history could
         * not be read.
         *
         * @param code    one of {@link ErrorCodes}, or {@link Messenger#FAILURE_OFFLINE}
         * @param message the reason in English
         */
        default void onProblem(String code, String message) {
        }
    }

    private static final Logger log = LoggerFactory.getLogger(Messenger.class);
    private static final int PAGE = ProtocolConstants.DEFAULT_HISTORY_PAGE;
    /** After a long absence: read at most this many pages of missed messages, otherwise start over with the newest. */
    private static final int MAX_CATCH_UP_PAGES = 10;
    private static final Conversation NOT_LOADED = new Conversation(Collections.<Line>emptyList(), false, false);

    private final Transport transport;
    /** Only find runs outside the messenger worker. It must never change the saved address. */
    public interface Relocation {
        void connected(String serverId);
        ServerAddress find() throws IOException, InterruptedException;
        ServerAddress accept(ServerAddress verified);
        void close();
    }

    private Relocation relocation;
    private Thread search;
    private int failedConnections;
    private final String username;
    private final String token;
    private final JointApi api;
    private final BoardStore boards;
    private final Listener listener;
    private final Clock clock;
    private final ScheduledExecutorService worker;
    private volatile long[] retryDelaysMillis = {1_000, 2_000, 5_000, 10_000, 30_000};
    private volatile boolean autoReconnect = true;

    // --- used only on the worker thread ------------------------------------------------------
    private ChatConnection connection;
    private volatile Events events;
    /** Counts connections; events of an older connection are ignored. */
    private int generation;
    private final Map<Long, ChatSummary> chats = new HashMap<>();
    /** Larger = more recently active; decides the order of the chat list. */
    private final Map<Long, Long> activity = new HashMap<>();
    private long activityCounter;
    private final Map<Long, History> histories = new HashMap<>();
    /** Messages waiting for the server's confirmation, by the id of their envelope. */
    private final Map<String, Pending> awaitingAck = new HashMap<>();
    /** The chat the user is looking at: its new messages are read at once. */
    private Long activeChatId;
    private int retryIndex;
    private ScheduledFuture<?> retryTask;

    // --- snapshots, readable from any thread -------------------------------------------------
    private volatile boolean closed;
    private volatile State state = State.OFFLINE;
    private volatile Disconnect problem;
    private volatile long nextRetryAtMillis;
    private volatile String role;
    private volatile List<String> features = Collections.emptyList();
    private volatile List<ChatSummary> chatsSnapshot = Collections.emptyList();
    private final Map<Long, Conversation> conversations = new ConcurrentHashMap<>();

    /** The messages of one chat on the worker thread. */
    private static final class History {
        final TreeMap<Long, ChatMessagePayload> messages = new TreeMap<>();
        final List<Pending> pending = new ArrayList<>();
        boolean loaded;
        boolean hasOlder;
    }

    /** A message of this user that the server has not confirmed. */
    private static final class Pending {
        final String localId = UUID.randomUUID().toString();
        final long chatId;
        final String text;
        final Instant createdAt;
        Delivery delivery = Delivery.SENDING;
        String failureCode;
        String failureMessage;

        Pending(long chatId, String text, Instant createdAt) {
            this.chatId = chatId;
            this.text = text;
            this.createdAt = createdAt;
        }

        void fail(String code, String message) {
            delivery = Delivery.FAILED;
            failureCode = code;
            failureMessage = message;
        }
    }

    /**
     * @param username the user's name as the server returned it at login
     * @param token    the session token from {@link AuthClient}
     */
    public Messenger(Transport transport, ServerAddress server, String username, String token, Listener listener) {
        this(transport, server, username, token, listener, Clock.systemUTC());
    }

    Messenger(Transport transport, ServerAddress server, String username, String token, Listener listener, Clock clock) {
        this.transport = transport;
        this.username = username;
        this.token = token;
        this.listener = listener;
        this.clock = clock;
        this.api = new JointApi(transport, server, token);
        this.boards = new BoardStore(this, api, listener);
        this.worker = Executors.newSingleThreadScheduledExecutor(task -> {
            Thread thread = new Thread(task, "joint-messenger");
            thread.setDaemon(true);
            return thread;
        });
    }

    /** Call before start for a pinned profile. */
    public void setRelocation(Relocation relocation) {
        this.relocation = relocation;
    }

    /** Call before {@link #start()}: {@code false} leaves reconnecting to {@link #reconnectNow()}. */
    public void setAutoReconnect(boolean autoReconnect) {
        this.autoReconnect = autoReconnect;
    }

    /** Call before {@link #start()}: the waits before the 1st, 2nd, ... reconnect attempt; the last one repeats. */
    public void setRetryDelaysMillis(long... delays) {
        if (delays.length == 0) {
            throw new IllegalArgumentException("At least one delay is needed");
        }
        this.retryDelaysMillis = delays.clone();
    }

    // --- state ---------------------------------------------------------------------------------

    public BoardStore boards() {
        return boards;
    }

    boolean ended() {
        return closed || state == State.SIGNED_OUT;
    }

    public ServerAddress server() {
        return api.server();
    }

    public String username() {
        return username;
    }

    public State state() {
        return state;
    }

    /**
     * The user's role on the server, one of {@link org.milk13.joint.protocol.Roles}; {@code null}
     * until the first connection has asked the server. It is what the client offers by, never
     * what is allowed: the server checks every request with the role stored there.
     */
    public String role() {
        return role;
    }

    /** The immutable capability list from the last successful connection, empty until known. */
    public List<String> features() {
        return features;
    }

    public boolean supports(String feature) {
        return feature != null && features.contains(feature);
    }

    /** Why the state is {@link State#OFFLINE}; {@code null} in other states or when unknown. */
    public Disconnect problem() {
        return problem;
    }

    /** {@code System.currentTimeMillis()} of the next automatic reconnect attempt; 0 if none is planned. */
    public long nextRetryAtMillis() {
        return nextRetryAtMillis;
    }

    /** The chats of the user, most recently active first. */
    public List<ChatSummary> chats() {
        if (!removalPending()) return chatsSnapshot;
        var visible = new ArrayList<>(chatsSnapshot);
        visible.removeIf(chat -> removing(chat.id()));
        return Collections.unmodifiableList(visible);
    }

    boolean removalPending() {
        Events current = events;
        return current != null && !current.removals.isEmpty();
    }

    boolean removing(long id) {
        Events current = events;
        return current != null && current.removals.containsKey(id);
    }

    public Optional<ChatSummary> chat(long chatId) {
        if (removing(chatId)) return Optional.empty();
        for (ChatSummary chat : chatsSnapshot) {
            if (chat.id() == chatId) {
                return Optional.of(chat);
            }
        }
        return Optional.empty();
    }

    /** Unread messages in all chats together. */
    public int unreadTotal() {
        int total = 0;
        for (ChatSummary chat : chatsSnapshot) {
            if (!removing(chat.id())) total += chat.unreadCount();
        }
        return total;
    }

    /** The messages of a chat that have been loaded so far; see {@link #openChat}. */
    public Conversation conversation(long chatId) {
        if (removing(chatId)) return NOT_LOADED;
        Conversation conversation = conversations.get(chatId);
        return conversation == null ? NOT_LOADED : conversation;
    }

    // --- commands ------------------------------------------------------------------------------

    /** Connects for the first time. */
    public void start() {
        submit(this::connect);
    }

    /** Connects now instead of waiting for the next automatic attempt; also reloads the chat list. */
    public void reconnectNow() {
        submit(this::connect);
    }

    /**
     * The user is looking at this chat: loads its newest messages if that has not happened yet,
     * marks them as read, and keeps marking new ones as read until {@link #closeChat()} or
     * another {@code openChat}.
     */
    public void openChat(long chatId) {
        submit(() -> {
            activeChatId = chatId;
            History history = history(chatId);
            if (!history.loaded && state == State.ONLINE) {
                loadNewest(chatId, history);
            }
            publishConversation(chatId);
            markActiveChatRead();
        });
    }

    /** The user is not looking at any chat (for example the window is hidden): new messages count as unread. */
    public void closeChat() {
        submit(() -> activeChatId = null);
    }

    /** Loads the page of messages before the oldest loaded one. */
    public void loadOlder(long chatId) {
        submit(() -> {
            History history = history(chatId);
            if (!history.loaded || !history.hasOlder || history.messages.isEmpty()) {
                return;
            }
            List<ChatMessagePayload> page = request(() -> api.messages(chatId, history.messages.firstKey(), null, PAGE));
            if (page != null) {
                store(history, page);
                history.hasOlder = page.size() == PAGE;
                publishConversation(chatId);
            }
        });
    }

    /** Sends a message; it appears in {@link #conversation} at once, see {@link Delivery}. */
    public void send(long chatId, String text) {
        submit(() -> {
            Pending pending = new Pending(chatId, text, clock.instant());
            history(chatId).pending.add(pending);
            transmit(pending);
            publishConversation(chatId);
        });
    }

    /** Sends a {@link Delivery#FAILED} line again. */
    public void retry(String localId) {
        submit(() -> {
            Pending pending = findPending(localId);
            if (pending != null && pending.delivery == Delivery.FAILED) {
                retryPending(pending);
            }
        });
    }

    /** Removes a {@link Delivery#FAILED} line without sending it. */
    public void dismiss(String localId) {
        submit(() -> {
            Pending pending = findPending(localId);
            if (pending != null && pending.delivery == Delivery.FAILED) {
                history(pending.chatId).pending.remove(pending);
                publishConversation(pending.chatId);
            }
        });
    }

    /** Other users of the server whose name contains {@code query} (empty: all), with their roles. */
    public CompletableFuture<List<UserSummary>> users(String query) {
        return async(() -> api.users(query));
    }

    /** Opens the direct chat with a user (created if needed) and adds it to {@link #chats()}. */
    public CompletableFuture<ChatSummary> openDirect(String peer) {
        return async(() -> remember(api.openDirect(peer)));
    }

    /** Creates a group owned by this user and adds it to {@link #chats()}. */
    public CompletableFuture<ChatSummary> createGroup(String title, List<String> members) {
        return async(() -> remember(api.createGroup(title, members)));
    }

    /** Changes the role of another user, see {@link org.milk13.joint.protocol.Roles#canAssign}. */
    public CompletableFuture<UserSummary> setRole(String user, String newRole) {
        return async(() -> api.setRole(user, newRole));
    }

    public CompletableFuture<ServerSettings> serverSettings() {
        return async(api::serverSettings);
    }

    public CompletableFuture<ServerSettings> updateServerSettings(UpdateServerSettingsRequest request) {
        return async(() -> api.updateServerSettings(request));
    }

    public CompletableFuture<InviteResponse> createInvite(CreateInviteRequest request) {
        return async(() -> api.createInvite(request));
    }

    public CompletableFuture<List<AuditEntry>> auditLog(Long before, int limit) {
        return async(() -> api.auditLog(before, limit));
    }

    public CompletableFuture<UserSummary> transferServerOwnership(String targetUsername, String password) {
        return async(() -> api.transferServerOwnership(targetUsername, password));
    }

    /** Adds a user to a group, see {@link org.milk13.joint.protocol.Roles#canManageGroup}. */
    public CompletableFuture<ChatSummary> addMember(long chatId, String member) {
        return async(() -> remember(api.addMember(chatId, member)));
    }

    public CompletableFuture<ChatSummary> renameGroup(long chatId, String title) {
        return async(() -> remember(api.renameGroup(chatId, title)));
    }

    public CompletableFuture<ChatSummary> transferOwnership(long chatId, String member) {
        return async(() -> remember(api.transferOwnership(chatId, member)));
    }

    public CompletableFuture<Void> removeMember(long chatId, String member) {
        return async(() -> {
            api.removeMember(chatId, member);
            if (username.equalsIgnoreCase(member)) forgetChat(chatId);
            return null;
        });
    }

    /**
     * Ends the session on the server (the token stops working), then closes. If the server
     * cannot be reached, the session is only closed locally and the token expires on its own.
     */
    public CompletableFuture<Void> logout() {
        CompletableFuture<Void> done = new CompletableFuture<>();
        closed = true;
        try {
            worker.execute(() -> {
                try {
                    api.logout();
                } catch (ApiException | IOException e) {
                    log.debug("Could not end the session on the server: {}", e.toString());
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
                shutDown();
                done.complete(null);
            });
        } catch (RejectedExecutionException e) {
            done.complete(null);
        }
        worker.shutdown();
        return done;
    }

    /** Closes the connection and stops; the session stays valid on the server. Returns at once. */
    @Override
    public void close() {
        closed = true;
        try {
            worker.execute(this::shutDown);
        } catch (RejectedExecutionException e) {
            // already closed
        }
        worker.shutdown();
    }

    /** Like {@link #close()}, but waits until the connection has been closed properly (application exit). */
    public void closeAndWait(long timeoutMillis) {
        close();
        try {
            worker.awaitTermination(timeoutMillis, TimeUnit.MILLISECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    // --- connecting ----------------------------------------------------------------------------

    private void connect() {
        if (closed || state == State.SIGNED_OUT) {
            return;
        }
        cancelRetry();
        dropConnection();
        setState(State.CONNECTING, null);
        int attempt = generation;
        try {
            // Live channel first, then the stored state: what is written in between arrives
            // over the channel, what was written before is in the answers below.
            events = new Events(attempt);
            connection = ChatConnection.open(transport, server(), token, events);
            // The role may have changed while this client was not connected.
            roleIs(api.me().role());
            ServerInfo serverInfo = api.serverInfo();
            loadChats();
            features = serverInfo.features();
            boards.refresh(true);
            for (Map.Entry<Long, History> entry : histories.entrySet()) {
                if (entry.getValue().loaded) {
                    catchUp(entry.getKey(), entry.getValue());
                }
            }
            cancelSearch();
            failedConnections = 0;
            if (relocation != null) relocation.connected(serverInfo.serverId());
            retryIndex = 0;
            setState(State.ONLINE, null);
            if (activeChatId != null) {
                History active = history(activeChatId);
                if (!active.loaded) {
                    loadNewest(activeChatId, active);
                    publishConversation(activeChatId);
                }
                markActiveChatRead();
            }
            retryOfflineMessages();
        } catch (ApiException e) {
            dropConnection();
            if (ErrorCodes.UNAUTHORIZED.equals(e.code())) {
                signedOut();
            } else {
                offline(new Disconnect(ConnectionProblem.SERVER_ERROR, e.getMessage()));
            }
        } catch (IOException e) {
            dropConnection();
            offline(new Disconnect(ConnectionProblem.UNREACHABLE, describe(e)));
            if (!closed && autoReconnect && relocation != null && ++failedConnections >= 2 && search == null) {
                startSearch();
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    private void startSearch() {
        search = new Thread(() -> {
            ServerAddress candidate = null;
            try {
                candidate = relocation.find();
            } catch (InterruptedException cancelled) {
                Thread.currentThread().interrupt();
            } catch (IOException | RuntimeException failure) {
                log.debug("Server discovery failed", failure);
            }
            Thread owner = Thread.currentThread();
            ServerAddress result = candidate;
            submit(() -> {
                if (search != owner || ended()) return;
                search = null;
                if (result == null || state != State.OFFLINE) return;
                ServerAddress address = relocation.accept(result);
                if (address != null) {
                    api.relocate(address);
                    failedConnections = 0;
                    connect();
                }
            });
        }, "joint-rediscovery");
        search.setDaemon(true);
        search.start();
    }

    private void cancelSearch() {
        if (search != null) {
            search.interrupt();
            search = null;
        }
    }

    private void forgetChat(long id) {
        if (chats.remove(id) == null) return;
        activity.remove(id);
        histories.remove(id);
        conversations.remove(id);
        awaitingAck.values().removeIf(pending -> pending.chatId == id);
        if (activeChatId != null && activeChatId == id) activeChatId = null;
        publishChats();
        boards.removeChat(id);
        listener.onMessagesChanged(id);
    }

    private void loadChats() throws ApiException, IOException, InterruptedException {
        List<ChatSummary> list = api.chats();
        chats.clear();
        activity.clear();
        // The server sends the most recently active chat first.
        for (int i = list.size() - 1; i >= 0; i--) {
            chats.put(list.get(i).id(), list.get(i));
            activity.put(list.get(i).id(), ++activityCounter);
        }
        if (activeChatId != null && !chats.containsKey(activeChatId)) activeChatId = null;
        awaitingAck.values().removeIf(pending -> !chats.containsKey(pending.chatId));
        histories.keySet().retainAll(chats.keySet());
        conversations.keySet().retainAll(chats.keySet());
        publishChats();
    }

    /** Reads the messages of a chat that were written while this client was not connected. */
    private void catchUp(long chatId, History history) throws ApiException, IOException, InterruptedException {
        for (int page = 0; page < MAX_CATCH_UP_PAGES; page++) {
            Long last = history.messages.isEmpty() ? null : history.messages.lastKey();
            List<ChatMessagePayload> missed = api.messages(chatId, null, last == null ? 0L : last,
                    ProtocolConstants.MAX_HISTORY_PAGE);
            store(history, missed);
            if (missed.size() < ProtocolConstants.MAX_HISTORY_PAGE) {
                publishConversation(chatId);
                return;
            }
        }
        // Too much was missed to read it all now: show the newest messages, the rest on request.
        history.messages.clear();
        List<ChatMessagePayload> newest = api.messages(chatId, null, null, PAGE);
        store(history, newest);
        history.hasOlder = newest.size() == PAGE;
        publishConversation(chatId);
    }

    private void offline(Disconnect reason) {
        failPending();
        if (closed) {
            return;
        }
        if (autoReconnect) {
            long[] delays = retryDelaysMillis;
            long delay = delays[Math.min(retryIndex, delays.length - 1)];
            retryIndex++;
            nextRetryAtMillis = System.currentTimeMillis() + delay;
            retryTask = worker.schedule(() -> guarded(this::connect), delay, TimeUnit.MILLISECONDS);
        }
        setState(State.OFFLINE, reason);
    }

    private void signedOut() {
        cancelSearch();
        cancelRetry();
        dropConnection();
        failPending();
        boards.clear();
        setState(State.SIGNED_OUT, null);
    }

    private void shutDown() {
        cancelSearch();
        cancelRetry();
        dropConnection();
        boards.clear();
        if (relocation != null) relocation.close();
        setState(State.CLOSED, null);
    }

    /** Closes the current connection, if any; its remaining events are ignored. */
    private void dropConnection() {
        generation++;
        ChatConnection old = connection;
        connection = null;
        if (old != null) {
            old.close();
        }
    }

    private void cancelRetry() {
        nextRetryAtMillis = 0;
        if (retryTask != null) {
            retryTask.cancel(false);
            retryTask = null;
        }
    }

    /** Messages that were on their way when the connection ended: it is unknown whether they arrived. */
    private void failPending() {
        for (Pending pending : awaitingAck.values()) {
            pending.fail(FAILURE_OFFLINE, "The connection was lost before the server confirmed the message");
            publishConversation(pending.chatId);
        }
        awaitingAck.clear();
    }

    // --- events of the connection --------------------------------------------------------------

    /** Hands the events of one connection to the worker thread. */
    private final class Events implements ChatListener {

        // A REST request can be blocking the worker when the socket revokes access.
        private final Map<Long, Object> removals = new ConcurrentHashMap<>();
        private final int attempt;

        Events(int attempt) {
            this.attempt = attempt;
        }

        @Override
        public void onMessage(ChatMessagePayload message) {
            submit(() -> {
                if (attempt == generation) {
                    received(message);
                }
            });
        }

        @Override
        public void onBoardChanged(BoardPatch patch) {
            submit(() -> {
                if (attempt == generation) boards.receive(patch);
            });
        }

        @Override
        public void onChatRemoved(long id) {
            Object marker = new Object();
            removals.put(id, marker);
            submit(() -> {
                if (attempt == generation) forgetChat(id);
                removals.remove(id, marker);
            });
        }

        @Override
        public void onChatUpdated(ChatSummary chat) {
            submit(() -> {
                if (attempt == generation) {
                    remember(chat);
                }
            });
        }

        @Override
        public void onUserUpdated(UserSummary user) {
            submit(() -> {
                if (attempt == generation) {
                    roleIs(user.role());
                }
            });
        }

        @Override
        public void onAck(AckPayload ack) {
            submit(() -> {
                Pending pending = attempt == generation ? awaitingAck.remove(ack.ref()) : null;
                if (pending != null) {
                    // The stored message itself has arrived before its confirmation.
                    history(pending.chatId).pending.remove(pending);
                    publishConversation(pending.chatId);
                }
            });
        }

        @Override
        public void onError(ErrorPayload error) {
            submit(() -> {
                if (attempt != generation) {
                    return;
                }
                Pending pending = error.ref() == null ? null : awaitingAck.remove(error.ref());
                if (pending != null) {
                    pending.fail(error.code(), error.message());
                    publishConversation(pending.chatId);
                } else {
                    listener.onProblem(error.code(), error.message());
                }
            });
        }

        @Override
        public void onDisconnected(Disconnect disconnect) {
            submit(() -> {
                if (attempt == generation) {
                    connection = null;
                    generation++;
                    offline(disconnect);
                }
            });
        }
    }

    private void received(ChatMessagePayload message) {
        long chatId = message.chatId();
        ChatSummary chat = chats.get(chatId);
        if (chat == null) {
            // A chat this client has not heard of yet: ask the server for the current list.
            try {
                loadChats();
                boards.refresh(false);
            } catch (ApiException | IOException e) {
                log.debug("Could not reload the chat list: {}", e.toString());
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            chat = chats.get(chatId);
            if (chat == null) {
                return;
            }
        }
        History history = histories.get(chatId);
        if (history != null && history.loaded) {
            history.messages.put(message.messageId(), message);
            publishConversation(chatId);
        }
        ChatMessagePayload last = chat.lastMessage();
        if (last != null && last.messageId() >= message.messageId()) {
            return; // the chat list from the server already counted this message
        }
        boolean own = username.equalsIgnoreCase(message.author());
        boolean watching = activeChatId != null && activeChatId == chatId;
        int unread = watching ? 0 : chat.unreadCount() + (own ? 0 : 1);
        long lastRead = watching ? message.messageId() : chat.lastReadMessageId();
        chats.put(chatId, new ChatSummary(chat.id(), chat.kind(), chat.title(), chat.peer(), chat.owner(),
                chat.members(), chat.memberCount(), message, unread, lastRead));
        activity.put(chatId, ++activityCounter);
        publishChats();
        if (watching && !own) {
            sendReadMark(chatId, message.messageId());
        }
    }

    /** Adds a chat to the list or replaces its entry; returns the entry that is now in the list. */
    private ChatSummary remember(ChatSummary chat) {
        if (removing(chat.id())) return chat;
        ChatSummary known = chats.get(chat.id());
        ChatSummary merged = chat;
        if (known == null) {
            activity.put(chat.id(), ++activityCounter);
        } else if (known.lastMessage() != null && (chat.lastMessage() == null
                || known.lastMessage().messageId() > chat.lastMessage().messageId()
                || (known.lastMessage().messageId().equals(chat.lastMessage().messageId())
                    && known.lastReadMessageId() >= chat.lastReadMessageId()))) {
            // Another session can advance the read mark without a new message.
            merged = new ChatSummary(chat.id(), chat.kind(), chat.title(), chat.peer(), chat.owner(), chat.members(),
                    chat.memberCount(), known.lastMessage(), known.unreadCount(), known.lastReadMessageId());
        }
        chats.put(chat.id(), merged);
        publishChats();
        if (known == null) {
            request(() -> {
                boards.refresh(false);
                return null;
            });
        }
        return merged;
    }

    // --- messages ------------------------------------------------------------------------------

    private History history(long chatId) {
        History history = histories.get(chatId);
        if (history == null) {
            history = new History();
            histories.put(chatId, history);
        }
        return history;
    }

    private void loadNewest(long chatId, History history) {
        List<ChatMessagePayload> newest = request(() -> api.messages(chatId, null, null, PAGE));
        if (newest != null) {
            store(history, newest);
            history.loaded = true;
            history.hasOlder = newest.size() == PAGE;
        }
    }

    private static void store(History history, List<ChatMessagePayload> messages) {
        for (ChatMessagePayload message : messages) {
            history.messages.put(message.messageId(), message);
        }
    }

    private void transmit(Pending pending) {
        ChatConnection current = connection;
        if (state != State.ONLINE || current == null) {
            pending.fail(FAILURE_OFFLINE, "Not connected to the server");
            return;
        }
        try {
            awaitingAck.put(current.sendMessage(pending.chatId, pending.text, pending.localId), pending);
        } catch (IOException e) {
            pending.fail(FAILURE_OFFLINE, describe(e));
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    private void retryOfflineMessages() {
        Instant oldest = clock.instant().minusSeconds(600);
        for (History history : histories.values()) {
            for (Pending pending : history.pending) {
                if (pending.delivery == Delivery.FAILED && FAILURE_OFFLINE.equals(pending.failureCode)
                        && pending.createdAt.isAfter(oldest)) {
                    retryPending(pending);
                }
            }
        }
    }

    private void retryPending(Pending pending) {
        pending.delivery = Delivery.SENDING;
        pending.failureCode = null;
        pending.failureMessage = null;
        transmit(pending);
        publishConversation(pending.chatId);
    }

    private Pending findPending(String localId) {
        for (History history : histories.values()) {
            for (Pending pending : history.pending) {
                if (pending.localId.equals(localId)) {
                    return pending;
                }
            }
        }
        return null;
    }

    private void markActiveChatRead() {
        ChatSummary chat = activeChatId == null ? null : chats.get(activeChatId);
        if (chat == null || chat.lastMessage() == null || state != State.ONLINE) {
            return;
        }
        long newest = chat.lastMessage().messageId();
        if (chat.unreadCount() == 0 && chat.lastReadMessageId() >= newest) {
            return;
        }
        chats.put(chat.id(), new ChatSummary(chat.id(), chat.kind(), chat.title(), chat.peer(), chat.owner(),
                chat.members(), chat.memberCount(), chat.lastMessage(), 0, newest));
        publishChats();
        sendReadMark(chat.id(), newest);
    }

    /** Best effort: if it fails, the next read mark or the next chat list corrects the counter. */
    private void sendReadMark(long chatId, long messageId) {
        try {
            api.markRead(chatId, messageId);
        } catch (ApiException | IOException e) {
            log.debug("Could not mark chat {} as read: {}", chatId, e.toString());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    // --- publishing ----------------------------------------------------------------------------

    private void setState(State newState, Disconnect reason) {
        state = newState;
        problem = reason;
        listener.onStateChanged(newState, reason);
    }

    private void roleIs(String newRole) {
        if (newRole != null && !newRole.equals(role)) {
            role = newRole;
            listener.onRoleChanged();
        }
    }

    private void publishChats() {
        List<ChatSummary> sorted = new ArrayList<>(chats.values());
        Collections.sort(sorted, (a, b) -> Long.compare(activity.get(b.id()), activity.get(a.id())));
        chatsSnapshot = Collections.unmodifiableList(sorted);
        listener.onChatsChanged();
    }

    private void publishConversation(long chatId) {
        History history = history(chatId);
        List<Line> lines = new ArrayList<>(history.messages.size() + history.pending.size());
        for (ChatMessagePayload message : history.messages.values()) {
            lines.add(new Line(null, message.messageId(), chatId, message.author(), message.text(), message.sentAt(),
                    Delivery.DELIVERED, null, null));
        }
        for (Pending pending : history.pending) {
            lines.add(new Line(pending.localId, null, chatId, username, pending.text, pending.createdAt,
                    pending.delivery, pending.failureCode, pending.failureMessage));
        }
        conversations.put(chatId, new Conversation(Collections.unmodifiableList(lines), history.loaded, history.hasOlder));
        listener.onMessagesChanged(chatId);
    }

    // --- running work --------------------------------------------------------------------------

    /** A request to the server that may fail. */
    interface Request<T> {
        T run() throws ApiException, IOException, InterruptedException;
    }

    /** Runs a request on the worker thread; reports a failure to the listener and returns {@code null}. */
    <T> T request(Request<T> request) {
        try {
            return request.run();
        } catch (ApiException e) {
            if (ErrorCodes.UNAUTHORIZED.equals(e.code())) {
                signedOut();
            } else {
                listener.onProblem(e.code(), e.getMessage());
            }
        } catch (IOException e) {
            listener.onProblem(FAILURE_OFFLINE, describe(e));
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        return null;
    }

    /** Runs a request on the worker thread and passes its result or failure to the returned future. */
    <T> CompletableFuture<T> async(Callable<T> call) {
        CompletableFuture<T> future = new CompletableFuture<>();
        try {
            worker.execute(() -> {
                try {
                    future.complete(call.call());
                } catch (ApiException e) {
                    if (ErrorCodes.UNAUTHORIZED.equals(e.code())) {
                        signedOut();
                    }
                    future.completeExceptionally(e);
                } catch (Exception e) {
                    future.completeExceptionally(e);
                }
            });
        } catch (RejectedExecutionException e) {
            future.completeExceptionally(new IOException("The session is closed"));
        }
        return future;
    }

    void submit(Runnable task) {
        try {
            worker.execute(() -> guarded(task));
        } catch (RejectedExecutionException e) {
            // closed: nothing to do any more
        }
    }

    /** A failing task (or listener) must not end the worker thread. */
    private void guarded(Runnable task) {
        try {
            task.run();
        } catch (RuntimeException e) {
            log.warn("Unexpected error in the messenger", e);
        }
    }

    private static String describe(Exception e) {
        return e.getMessage() != null ? e.getMessage() : e.getClass().getSimpleName();
    }
}
