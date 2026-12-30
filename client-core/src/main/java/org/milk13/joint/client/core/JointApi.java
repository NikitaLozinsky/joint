package org.milk13.joint.client.core;

import java.io.IOException;
import java.io.UnsupportedEncodingException;
import java.net.URLEncoder;
import java.time.Duration;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import org.milk13.joint.client.core.transport.Transport;
import org.milk13.joint.protocol.JsonCodec;
import org.milk13.joint.protocol.ProtocolConstants;
import org.milk13.joint.protocol.ProtocolException;
import org.milk13.joint.protocol.api.AddMemberRequest;
import org.milk13.joint.protocol.api.ApiError;
import org.milk13.joint.protocol.api.AuditEntry;
import org.milk13.joint.protocol.api.Board;
import org.milk13.joint.protocol.api.BoardPatch;
import org.milk13.joint.protocol.api.BoardSummary;
import org.milk13.joint.protocol.api.CardRef;
import org.milk13.joint.protocol.api.CreateBoardRequest;
import org.milk13.joint.protocol.api.CreateInviteRequest;
import org.milk13.joint.protocol.api.InviteResponse;
import org.milk13.joint.protocol.api.ServerSettings;
import org.milk13.joint.protocol.api.TransferOwnerRequest;
import org.milk13.joint.protocol.api.UpdateBoardRequest;
import org.milk13.joint.protocol.api.UpdateServerSettingsRequest;
import org.milk13.joint.protocol.api.CreateColumnRequest;
import org.milk13.joint.protocol.api.UpdateColumnRequest;
import org.milk13.joint.protocol.api.MoveColumnRequest;
import org.milk13.joint.protocol.api.CreateCardRequest;
import org.milk13.joint.protocol.api.UpdateCardRequest;
import org.milk13.joint.protocol.api.MoveCardRequest;
import org.milk13.joint.protocol.api.ChatSummary;
import org.milk13.joint.protocol.api.CreateChatRequest;
import org.milk13.joint.protocol.api.RenameGroupRequest;
import org.milk13.joint.protocol.api.ReadRequest;
import org.milk13.joint.protocol.api.RoleRequest;
import org.milk13.joint.protocol.api.ServerInfo;
import org.milk13.joint.protocol.api.UserSummary;
import org.milk13.joint.protocol.message.ChatMessagePayload;

/**
 * The REST API of a Joint server for a logged-in user: chats, message history, users.
 * Registration and login are in {@link AuthClient}; new messages arrive over
 * {@link ChatConnection}.
 *
 * <p>Every method blocks until the server answers and throws {@link ApiException} when the
 * server rejects the request (its {@code code} is one of
 * {@link org.milk13.joint.protocol.ErrorCodes}), or {@link IOException} when the server cannot
 * be reached. Instances are thread-safe.
 */
public final class JointApi {

    private static final Duration TIMEOUT = Duration.ofSeconds(10);

    private final Transport transport;
    private volatile ServerAddress server;
    private final Map<String, String> headers;
    private final JsonCodec codec = new JsonCodec();

    /** @param token the session token from {@link AuthClient}; {@code null} allows only {@link #serverInfo()} */
    public JointApi(Transport transport, ServerAddress server, String token) {
        this.transport = transport;
        this.server = server;
        this.headers = token == null ? Collections.<String, String>emptyMap()
                : Collections.singletonMap(ProtocolConstants.AUTHORIZATION_HEADER,
                        ProtocolConstants.BEARER_PREFIX + token);
    }

    ServerAddress server() {
        return server;
    }

    void relocate(ServerAddress address) {
        server = address;
    }

    /** Name, protocol version and capabilities of the server; needs no token. Fails if the address is not a Joint server. */
    public ServerInfo serverInfo() throws ApiException, IOException, InterruptedException {
        Transport.HttpResult response = transport.request("GET", server.httpUri(ProtocolConstants.SERVER_INFO_PATH),
                Collections.emptyMap(), null, TIMEOUT);
        return codecRead(checked(response), ServerInfo.class);
    }

    /** The user the token belongs to, with their role: also checks that a saved session is still valid. */
    public UserSummary me() throws ApiException, IOException, InterruptedException {
        return codecRead(get(ProtocolConstants.ME_PATH), UserSummary.class);
    }

    /** Ends the session: the token stops working, on this and every other connection. */
    public void logout() throws ApiException, IOException, InterruptedException {
        post(ProtocolConstants.LOGOUT_PATH, null);
    }

    /**
     * The other users of the server whose name contains {@code query} (empty: all), with their
     * roles, in alphabetical order. Guests get {@code forbidden}.
     */
    public List<UserSummary> users(String query) throws ApiException, IOException, InterruptedException {
        String path = ProtocolConstants.USERS_PATH;
        if (query != null && !query.trim().isEmpty()) {
            path += "?q=" + encode(query.trim());
        }
        return codecReadList(get(path), UserSummary.class);
    }

    /**
     * Changes the role of another user; who may give which role is in
     * {@link org.milk13.joint.protocol.Roles#canAssign}.
     *
     * @param role one of {@link org.milk13.joint.protocol.Roles} except the owner
     */
    public UserSummary setRole(String username, String role) throws ApiException, IOException, InterruptedException {
        return codecRead(send("PUT", ProtocolConstants.userRolePath(encode(username)), new RoleRequest(role)),
                UserSummary.class);
    }

    /** The chats of the user, most recently active first. */
    public List<ChatSummary> chats() throws ApiException, IOException, InterruptedException {
        return codecReadList(get(ProtocolConstants.CHATS_PATH), ChatSummary.class);
    }

    /** The direct chat with a user; the server creates it if there is none yet. */
    public ChatSummary openDirect(String username) throws ApiException, IOException, InterruptedException {
        return codecRead(post(ProtocolConstants.CHATS_PATH, CreateChatRequest.direct(username)), ChatSummary.class);
    }

    /** Creates a group; this user becomes its owner. */
    public ChatSummary createGroup(String title, List<String> members)
            throws ApiException, IOException, InterruptedException {
        return codecRead(post(ProtocolConstants.CHATS_PATH, CreateChatRequest.group(title, members)), ChatSummary.class);
    }

    /** Adds a user to a group; its owner may do that, and the owner and administrators of the server. */
    public ChatSummary addMember(long chatId, String username) throws ApiException, IOException, InterruptedException {
        return codecRead(post(ProtocolConstants.chatMembersPath(chatId), new AddMemberRequest(username)),
                ChatSummary.class);
    }

    public ChatSummary renameGroup(long id, String title) throws ApiException, IOException, InterruptedException {
        return codecRead(send("PATCH", ProtocolConstants.CHATS_PATH + "/" + id, new RenameGroupRequest(title)),
                ChatSummary.class);
    }

    public ChatSummary transferOwnership(long id, String username) throws ApiException, IOException, InterruptedException {
        return codecRead(send("PUT", ProtocolConstants.CHATS_PATH + "/" + id + "/owner", new AddMemberRequest(username)),
                ChatSummary.class);
    }

    public void removeMember(long id, String username) throws ApiException, IOException, InterruptedException {
        send("DELETE", ProtocolConstants.chatMembersPath(id) + "/" + encode(username), null);
    }

    /**
     * Messages of a chat, oldest first.
     *
     * @param before only messages with a smaller id ({@code null}: no bound); with it or without
     *               any bound, the newest {@code limit} messages are returned
     * @param after  only messages with a larger id ({@code null}: no bound); with it, the first
     *               {@code limit} messages after that id are returned (to catch up page by page)
     * @param limit  1 to {@link ProtocolConstants#MAX_HISTORY_PAGE}
     */
    public List<ChatMessagePayload> messages(long chatId, Long before, Long after, int limit)
            throws ApiException, IOException, InterruptedException {
        StringBuilder path = new StringBuilder(ProtocolConstants.chatMessagesPath(chatId)).append("?limit=").append(limit);
        if (before != null) {
            path.append("&before=").append(before);
        }
        if (after != null) {
            path.append("&after=").append(after);
        }
        return codecReadList(get(path.toString()), ChatMessagePayload.class);
    }

    /** Tells the server that the user has seen the chat up to this message. */
    public void markRead(long chatId, long messageId) throws ApiException, IOException, InterruptedException {
        post(ProtocolConstants.chatReadPath(chatId), new ReadRequest(messageId));
    }

    public List<BoardSummary> boards(Long chatId) throws ApiException, IOException, InterruptedException {
        return codecReadList(get("/api/boards" + (chatId == null ? "" : "?chatId=" + chatId)), BoardSummary.class);
    }

    public Board board(long id) throws ApiException, IOException, InterruptedException {
        return codecRead(get("/api/boards/" + id), Board.class);
    }

    public List<CardRef> assignedCards() throws ApiException, IOException, InterruptedException {
        return codecReadList(get("/api/cards?assignee=me"), CardRef.class);
    }

    public BoardPatch createBoard(CreateBoardRequest request)
            throws ApiException, IOException, InterruptedException {
        return codecRead(send("POST", "/api/boards", request), BoardPatch.class);
    }

    public BoardPatch updateBoard(long id, UpdateBoardRequest request)
            throws ApiException, IOException, InterruptedException {
        return codecRead(send("PATCH", "/api/boards/" + id, request), BoardPatch.class);
    }

    public BoardPatch deleteBoard(long id)
            throws ApiException, IOException, InterruptedException {
        return codecRead(send("DELETE", "/api/boards/" + id, null), BoardPatch.class);
    }

    public BoardPatch createColumn(long id, CreateColumnRequest request)
            throws ApiException, IOException, InterruptedException {
        return codecRead(send("POST", "/api/boards/" + id + "/columns", request), BoardPatch.class);
    }

    public BoardPatch updateColumn(long id, UpdateColumnRequest request)
            throws ApiException, IOException, InterruptedException {
        return codecRead(send("PATCH", "/api/columns/" + id, request), BoardPatch.class);
    }

    public BoardPatch moveColumn(long id, MoveColumnRequest request)
            throws ApiException, IOException, InterruptedException {
        return codecRead(send("POST", "/api/columns/" + id + "/move", request), BoardPatch.class);
    }

    public BoardPatch deleteColumn(long id)
            throws ApiException, IOException, InterruptedException {
        return codecRead(send("DELETE", "/api/columns/" + id, null), BoardPatch.class);
    }

    public BoardPatch createCard(long id, CreateCardRequest request)
            throws ApiException, IOException, InterruptedException {
        return codecRead(send("POST", "/api/boards/" + id + "/cards", request), BoardPatch.class);
    }

    public BoardPatch updateCard(long id, UpdateCardRequest request)
            throws ApiException, IOException, InterruptedException {
        return codecRead(send("PATCH", "/api/cards/" + id, request), BoardPatch.class);
    }

    public BoardPatch moveCard(long id, MoveCardRequest request)
            throws ApiException, IOException, InterruptedException {
        return codecRead(send("POST", "/api/cards/" + id + "/move", request), BoardPatch.class);
    }

    public BoardPatch deleteCard(long id)
            throws ApiException, IOException, InterruptedException {
        return codecRead(send("DELETE", "/api/cards/" + id, null), BoardPatch.class);
    }

    // --- server administration (C5) --------------------------------------------------------

    public ServerSettings serverSettings() throws ApiException, IOException, InterruptedException {
        return codecRead(get(ProtocolConstants.ADMIN_SETTINGS_PATH), ServerSettings.class);
    }

    public ServerSettings updateServerSettings(UpdateServerSettingsRequest request)
            throws ApiException, IOException, InterruptedException {
        return codecRead(send("PUT", ProtocolConstants.ADMIN_SETTINGS_PATH, request), ServerSettings.class);
    }

    public InviteResponse createInvite(CreateInviteRequest request)
            throws ApiException, IOException, InterruptedException {
        return codecRead(post(ProtocolConstants.ADMIN_INVITES_PATH, request), InviteResponse.class);
    }

    public List<AuditEntry> auditLog(Long before, int limit)
            throws ApiException, IOException, InterruptedException {
        StringBuilder path = new StringBuilder(ProtocolConstants.ADMIN_AUDIT_PATH).append("?limit=").append(limit);
        if (before != null) {
            path.append("&before=").append(before);
        }
        return codecReadList(get(path.toString()), AuditEntry.class);
    }

    public UserSummary transferServerOwnership(String username, String password)
            throws ApiException, IOException, InterruptedException {
        return codecRead(send("PUT", ProtocolConstants.SERVER_OWNER_PATH,
                new TransferOwnerRequest(username, password)), UserSummary.class);
    }

    // --- helpers ---------------------------------------------------------------------------

    private Transport.HttpResult get(String path) throws ApiException, IOException, InterruptedException {
        return checked(transport.request("GET", server.httpUri(path), headers, null, TIMEOUT));
    }

    private Transport.HttpResult post(String path, Object body) throws ApiException, IOException, InterruptedException {
        return send("POST", path, body);
    }

    private Transport.HttpResult send(String method, String path, Object body)
            throws ApiException, IOException, InterruptedException {
        return checked(transport.request(method, server.httpUri(path), headers,
                body == null ? null : codec.toJson(body), TIMEOUT));
    }

    /** Turns an error response into an {@link ApiException}. */
    private Transport.HttpResult checked(Transport.HttpResult response) throws ApiException {
        if (response.statusCode() / 100 == 2) {
            return response;
        }
        ApiError error;
        try {
            error = codec.fromJson(response.body(), ApiError.class);
        } catch (ProtocolException e) {
            error = null;
        }
        if (error == null || error.code() == null) {
            throw unexpected(response);
        }
        throw new ApiException(error.code(), error.message());
    }

    private <T> T codecRead(Transport.HttpResult response, Class<T> type) throws ApiException {
        try {
            T value = codec.fromJson(response.body(), type);
            if (value == null) {
                throw unexpected(response);
            }
            return value;
        } catch (ProtocolException e) {
            throw unexpected(response);
        }
    }

    private <T> List<T> codecReadList(Transport.HttpResult response, Class<T> type) throws ApiException {
        try {
            return codec.listFromJson(response.body(), type);
        } catch (ProtocolException e) {
            throw unexpected(response);
        }
    }

    /** Not a Joint server, another protocol version, or an error page of something in between. */
    private ApiException unexpected(Transport.HttpResult response) {
        return new ApiException("http_" + response.statusCode(),
                "Unexpected response from " + server + " (HTTP " + response.statusCode() + ")");
    }

    private static String encode(String text) {
        try {
            return URLEncoder.encode(text, "UTF-8");
        } catch (UnsupportedEncodingException e) {
            // Every Java runtime must support UTF-8.
            throw new IllegalStateException(e);
        }
    }
}
