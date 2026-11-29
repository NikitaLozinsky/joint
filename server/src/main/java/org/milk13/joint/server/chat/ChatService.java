package org.milk13.joint.server.chat;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.milk13.joint.protocol.ChatKinds;
import org.milk13.joint.protocol.ProtocolConstants;
import org.milk13.joint.protocol.Roles;
import org.milk13.joint.protocol.api.ChatSummary;
import org.milk13.joint.protocol.message.ChatMessagePayload;
import org.milk13.joint.protocol.message.ChatUpdatedPayload;
import org.milk13.joint.protocol.message.Envelope;
import org.milk13.joint.server.auth.User;
import org.milk13.joint.server.auth.UserRepository;
import org.milk13.joint.server.chat.ChatRepository.Chat;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.socket.CloseStatus;

/**
 * The chats: who may read and write them, storing messages, and delivering messages and chat
 * changes to the connected members.
 *
 * <p><b>Permissions.</b> Every operation on a chat first checks that the user is a member of it
 * ({@link #requireMember}); a chat that exists but is not the user's is answered with
 * {@code forbidden}, an id that does not exist with {@code not_found}. That holds for every
 * role: the owner of the server cannot read a chat they are not a member of either. What a
 * member may do then depends on the role the user has on the server at that moment
 * ({@link Roles}, read from the database for every request): guests only read the general chat
 * and cannot start chats; members are added to a group by its owner or by the owner or an
 * administrator of the server. The clients' own checks are for convenience only; this class
 * decides.
 *
 * <p><b>Delivery order.</b> {@link #post}, {@link #connect} and the chat announcements are
 * {@code synchronized} on the same object, and inside it messages are only put into each
 * connection's outbox ({@link ClientConnection#send} does not wait for the network). So every
 * connection receives the messages of a chat in the order of their ids, a client that does not
 * read cannot hold up the others, and for a connection that is being opened a message is either
 * already stored (the client reads it with the history request it makes after connecting) or it
 * is delivered live: never neither. A client may get a message both ways and recognizes it by
 * its id.
 */
@Service
public class ChatService {

    private final ChatRepository chats;
    private final UserRepository users;
    private final TransactionTemplate transaction;
    /** Authenticated connections by user id; a user can be connected from several devices. Guarded by {@code this}. */
    private final Map<Long, Set<ClientConnection>> connections = new HashMap<>();

    public ChatService(ChatRepository chats, UserRepository users, TransactionTemplate transaction) {
        this.chats = chats;
        this.users = users;
        this.transaction = transaction;
    }

    // --- connections -----------------------------------------------------------------------

    /** Starts delivering messages and chat changes to an authenticated connection. */
    public synchronized void connect(ClientConnection client) {
        // The client may have disconnected meanwhile.
        if (client.isOpen()) {
            connections.computeIfAbsent(client.user().id(), id -> new LinkedHashSet<>()).add(client);
        }
    }

    public synchronized void disconnect(ClientConnection client) {
        if (client.user() == null) {
            return;
        }
        Set<ClientConnection> ofUser = connections.get(client.user().id());
        if (ofUser != null) {
            ofUser.remove(client);
            if (ofUser.isEmpty()) {
                connections.remove(client.user().id());
            }
        }
    }

    /** Closes the connections that were authenticated with a token that has just been revoked. */
    public synchronized void disconnectSession(String tokenHash) {
        for (Set<ClientConnection> ofUser : connections.values()) {
            for (ClientConnection client : List.copyOf(ofUser)) {
                if (tokenHash.equals(client.tokenHash())) {
                    client.close(CloseStatus.POLICY_VIOLATION.withReason("logged out"));
                }
            }
        }
    }

    // --- reading ---------------------------------------------------------------------------

    public List<ChatSummary> chatsOf(User user) {
        return chats.findSummaries(user.id());
    }

    /** Messages of a chat, oldest first; see {@link ChatRepository#findMessages} for the parameters. */
    public List<ChatMessagePayload> history(User user, long chatId, Long before, Long after, Integer limit) {
        requireMember(user, chatId);
        int size = limit == null ? ProtocolConstants.DEFAULT_HISTORY_PAGE : limit;
        if (size < 1 || size > ProtocolConstants.MAX_HISTORY_PAGE) {
            throw ChatException.badRequest("limit must be between 1 and " + ProtocolConstants.MAX_HISTORY_PAGE);
        }
        return chats.findMessages(chatId, before, after, size);
    }

    public void markRead(User user, long chatId, long messageId) {
        requireMember(user, chatId);
        chats.markRead(chatId, user.id(), messageId);
    }

    // --- creating and changing chats -------------------------------------------------------

    /** Returns the direct chat of the user and {@code peerName}; creates it if there is none yet. */
    public ChatSummary openDirect(User user, String peerName) {
        // A guest may open a dialog that someone has started with them, but not start one; and a
        // guest who asks for an unknown name gets the same answer, so that the names of the
        // users cannot be found out this way.
        boolean mayStart = Roles.canStartChats(users.roleOf(user.id()));
        Optional<User> known = lookUp(peerName);
        if (known.isEmpty()) {
            throw mayStart ? noSuchUser(peerName) : guestsCannotStartDirectChats();
        }
        User peer = known.get();
        if (peer.id() == user.id()) {
            throw ChatException.badRequest("A direct chat needs another user");
        }
        String directKey = Math.min(user.id(), peer.id()) + ":" + Math.max(user.id(), peer.id());
        Instant now = now();
        // One transaction, so that two users who open the same dialog at the same moment get
        // the same chat (transactions do not overlap, see DatabaseConfig).
        long[] result = transaction.execute(status -> {
            Optional<Long> existing = chats.findDirectChatId(directKey);
            if (existing.isPresent()) {
                return new long[] {existing.get(), 0};
            }
            if (!mayStart) {
                throw guestsCannotStartDirectChats();
            }
            long id = chats.insertChat(ChatKinds.DIRECT, null, null, directKey, now);
            chats.addMember(id, user.id(), now);
            chats.addMember(id, peer.id(), now);
            return new long[] {id, 1};
        });
        long chatId = result[0];
        if (result[1] == 1) {
            announce(chatId);
        }
        return summary(chatId, user);
    }

    /** Creates a group owned by {@code user}, with the user and {@code memberNames} as members. */
    public ChatSummary createGroup(User user, String title, List<String> memberNames) {
        if (!Roles.canStartChats(users.roleOf(user.id()))) {
            throw ChatException.forbidden("Guests cannot create groups");
        }
        String cleanTitle = title == null ? "" : title.strip();
        if (cleanTitle.isEmpty() || cleanTitle.length() > ProtocolConstants.MAX_GROUP_TITLE_LENGTH) {
            throw ChatException.badRequest(
                    "A group title must have 1 to " + ProtocolConstants.MAX_GROUP_TITLE_LENGTH + " characters");
        }
        // All names are checked before anything is stored: no group with half of its members.
        List<User> members = new ArrayList<>();
        for (String name : memberNames == null ? List.<String>of() : memberNames) {
            members.add(findUser(name));
        }
        Instant now = now();
        long chatId = transaction.execute(status -> {
            long id = chats.insertChat(ChatKinds.GROUP, cleanTitle, user.id(), null, now);
            chats.addMember(id, user.id(), now);
            for (User member : members) {
                chats.addMember(id, member.id(), now);
            }
            return id;
        });
        announce(chatId);
        return summary(chatId, user);
    }

    /**
     * Adds a user to a group. The owner of the group may do that, and the owner and the
     * administrators of the server in the groups they are a member of.
     */
    public ChatSummary addMember(User user, long chatId, String username) {
        Chat chat = requireMember(user, chatId);
        if (!ChatKinds.GROUP.equals(chat.kind())) {
            throw ChatException.badRequest("Members can only be added to a group");
        }
        boolean groupOwner = chat.ownerId() != null && chat.ownerId() == user.id();
        if (!Roles.canManageGroup(users.roleOf(user.id()), groupOwner)) {
            throw ChatException.forbidden(
                    "Only the owner of the group or an administrator of the server may add members");
        }
        User member = findUser(username);
        chats.addMember(chatId, member.id(), now());
        announce(chatId);
        return summary(chatId, user);
    }

    /**
     * A user has registered and with that joined the general chat: its connected members get
     * the chat again, so that the number of members they show stays right.
     */
    public void userRegistered() {
        announce(chats.generalChatId());
    }

    // --- messages --------------------------------------------------------------------------

    /** Validates and stores a message, then hands it to the connections of every member, including the author's. */
    public synchronized ChatMessagePayload post(User author, Long chatId, String text) {
        if (chatId == null) {
            throw ChatException.badRequest("Field 'chatId' is required");
        }
        if (text == null || text.isBlank()) {
            throw ChatException.badRequest("Message text must not be empty");
        }
        if (text.length() > ProtocolConstants.MAX_MESSAGE_LENGTH) {
            throw ChatException.badRequest(
                    "Message text must be at most " + ProtocolConstants.MAX_MESSAGE_LENGTH + " characters");
        }
        Chat chat = requireMember(author, chatId);
        if (!Roles.canWriteTo(users.roleOf(author.id()), chat.kind())) {
            throw ChatException.forbidden("Guests can read the general chat, but not write to it");
        }

        ChatMessagePayload stored = chats.insertMessage(chatId, author, text, now());
        Envelope envelope = Envelope.of(stored);
        for (long memberId : chats.findMemberIds(chatId)) {
            for (ClientConnection client : connectionsOf(memberId)) {
                client.send(envelope);
            }
        }
        return stored;
    }

    /** Hands a message to every connection of one user, for example the news of their new role. */
    public synchronized void sendToUser(long userId, Envelope envelope) {
        for (ClientConnection client : connectionsOf(userId)) {
            client.send(envelope);
        }
    }

    // --- helpers ---------------------------------------------------------------------------

    /**
     * The permission check of every chat operation.
     *
     * @throws ChatException {@code not_found} if the chat does not exist, {@code forbidden} if
     *                       the user is not a member of it
     */
    private Chat requireMember(User user, long chatId) {
        Chat chat = chats.findChat(chatId).orElseThrow(() -> ChatException.notFound("No such chat: " + chatId));
        if (!chats.isMember(chatId, user.id())) {
            throw ChatException.forbidden("You are not a member of this chat");
        }
        return chat;
    }

    private User findUser(String username) {
        return lookUp(username).orElseThrow(() -> noSuchUser(username));
    }

    private Optional<User> lookUp(String username) {
        if (username == null || username.isBlank()) {
            throw ChatException.badRequest("A user name is required");
        }
        return users.findUser(username.strip());
    }

    private static ChatException noSuchUser(String username) {
        return ChatException.notFound("No such user: " + username.strip());
    }

    private static ChatException guestsCannotStartDirectChats() {
        return ChatException.forbidden("Guests cannot start a direct chat");
    }

    private ChatSummary summary(long chatId, User viewer) {
        return chats.findSummary(chatId, viewer.id()).orElseThrow();
    }

    /** Tells the connected members of a chat that it is new or has changed, each with their own view of it. */
    private synchronized void announce(long chatId) {
        for (long memberId : chats.findMemberIds(chatId)) {
            Set<ClientConnection> ofMember = connectionsOf(memberId);
            if (ofMember.isEmpty()) {
                continue;
            }
            Optional<ChatSummary> summary = chats.findSummary(chatId, memberId);
            if (summary.isPresent()) {
                Envelope envelope = Envelope.of(new ChatUpdatedPayload(summary.get()));
                for (ClientConnection client : ofMember) {
                    client.send(envelope);
                }
            }
        }
    }

    /**
     * A copy, so that closing a connection (which calls {@link #disconnect}) can never change
     * the set while it is being iterated.
     */
    private Set<ClientConnection> connectionsOf(long userId) {
        Set<ClientConnection> ofUser = connections.get(userId);
        return ofUser == null ? Set.of() : Set.copyOf(ofUser);
    }

    private static Instant now() {
        return Instant.now().truncatedTo(ChronoUnit.MILLIS);
    }
}
