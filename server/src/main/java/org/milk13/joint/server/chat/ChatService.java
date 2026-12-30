package org.milk13.joint.server.chat;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;
import org.milk13.joint.protocol.ChatKinds;
import org.milk13.joint.protocol.ProtocolConstants;
import org.milk13.joint.protocol.Roles;
import org.milk13.joint.protocol.api.ChatSummary;
import org.milk13.joint.protocol.message.ChatMessagePayload;
import org.milk13.joint.protocol.message.ChatRemovedPayload;
import org.milk13.joint.protocol.message.ChatUpdatedPayload;
import org.milk13.joint.protocol.message.Envelope;
import org.milk13.joint.server.auth.User;
import org.milk13.joint.server.auth.UserRepository;
import org.milk13.joint.server.chat.ChatRepository.Chat;
import org.milk13.joint.server.realtime.ConnectionRegistry;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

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
 * <p>The registry orders storing a message and queuing it for connected members against
 * registering a new connection, so history and live delivery have no gap.
 */
@Service
public class ChatService {

    private static final int MAX_CLIENT_MESSAGE_ID_LENGTH = 64;

    private record PostResult(ChatMessagePayload message, boolean replay) {
    }

    private final ChatRepository chats;
    private final UserRepository users;
    private final TransactionTemplate transaction;
    private final ConnectionRegistry registry;

    public ChatService(ChatRepository chats, UserRepository users, TransactionTemplate transaction,
                       ConnectionRegistry registry) {
        this.registry = registry;
        this.chats = chats;
        this.users = users;
        this.transaction = transaction;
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
        return chats.findMessages(user.id(), chatId, before, after, size);
    }

    public void markRead(User user, long chatId, long messageId) {
        registry.ordered(() -> {
            requireMember(user, chatId);
            if (chats.markRead(chatId, user.id(), messageId)) {
                announceTo(chatId, user.id());
            }
        });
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
        String cleanTitle = groupTitle(title);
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

    private static String groupTitle(String title) {
        String cleanTitle = title == null ? "" : title.strip();
        if (cleanTitle.isEmpty() || cleanTitle.length() > ProtocolConstants.MAX_GROUP_TITLE_LENGTH) {
            throw ChatException.badRequest(
                    "A group title must have 1 to " + ProtocolConstants.MAX_GROUP_TITLE_LENGTH + " characters");
        }
        return cleanTitle;
    }

    private Chat group(User user, long id) {
        Chat chat = requireMember(user, id);
        if (!ChatKinds.GROUP.equals(chat.kind())) throw ChatException.badRequest("Expected a group");
        return chat;
    }

    private void requireManager(User user, Chat chat) {
        if (!Roles.canManageGroup(users.roleOf(user.id()), chat.ownerId() != null && chat.ownerId() == user.id())) {
            throw ChatException.forbidden("Cannot manage this group");
        }
    }

    private ChatSummary manage(User user, long id, Consumer<Chat> change) {
        return registry.ordered(() -> {
            transaction.executeWithoutResult(status -> {
                Chat chat = group(user, id);
                requireManager(user, chat);
                change.accept(chat);
            });
            announce(id);
            return summary(id, user);
        });
    }

    public ChatSummary addMember(User user, long chatId, String username) {
        return manage(user, chatId, chat -> chats.addMember(chatId, findUser(username).id(), now()));
    }

    public ChatSummary renameGroup(User user, long id, String title) {
        return manage(user, id, chat -> {
            if (title != null) chats.renameGroup(id, groupTitle(title));
        });
    }

    public ChatSummary transferOwnership(User user, long id, String username) {
        return manage(user, id, chat -> {
            if (chat.ownerId() != user.id()) throw ChatException.forbidden("Only the group owner can transfer ownership");
            User next = findUser(username);
            if (next.id() == user.id() || !chats.isMember(id, next.id())
                    || Roles.GUEST.equals(users.roleOf(next.id()))) {
                throw ChatException.badRequest("Select a non-guest group member");
            }
            chats.transferOwnership(id, next.id());
        });
    }

    public Object removeMember(User user, long id, String username) {
        return registry.ordered(() -> {
            long removed = transaction.execute(status -> {
                Chat chat = group(user, id);
                boolean leaving = user.username().equalsIgnoreCase(username);
                if (!leaving) requireManager(user, chat);
                long member = leaving ? user.id() : findUser(username).id();
                if (chat.ownerId() == member) throw ChatException.forbidden("Transfer ownership first");
                if (!chats.isMember(id, member)) throw ChatException.notFound("Not a group member");
                chats.removeMember(id, member);
                return member;
            });
            var event = new ChatRemovedPayload(id);
            registry.sendToUser(removed, Envelope.of(event));
            announce(id);
            return user.id() == removed ? event : summary(id, user);
        });
    }

    /**
     * A user has registered and with that joined the general chat: its connected members get
     * the chat again, so that the number of members they show stays right.
     */
    public void userRegistered() {
        announce(chats.generalChatId());
    }

    // --- messages --------------------------------------------------------------------------

    /** Broadcasts a new message or returns the stored message to replay on the requesting connection. */
    public Optional<ChatMessagePayload> post(User author, Long chatId, String text, String envelopeId) {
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
        String clientId = envelopeId.isEmpty() || envelopeId.length() > MAX_CLIENT_MESSAGE_ID_LENGTH
                ? null : envelopeId;
        return registry.ordered(() -> {
            PostResult result = transaction.execute(status -> storeMessage(author, chatId, text, clientId));
            if (result.replay()) {
                return Optional.of(result.message());
            }
            registry.sendToUsers(chats.findMemberIds(chatId), Envelope.of(result.message()));
            return Optional.empty();
        });
    }

    private PostResult storeMessage(User author, long chatId, String text, String clientId) {
        Chat chat = requireMember(author, chatId);
        if (!Roles.canWriteTo(users.roleOf(author.id()), chat.kind())) {
            throw ChatException.forbidden("Guests can read the general chat, but not write to it");
        }
        if (clientId != null) {
            Optional<ChatMessagePayload> existing = chats.findMessageByClientId(author.id(), clientId);
            if (existing.isPresent()) {
                ChatMessagePayload message = existing.get();
                if (message.chatId() != chatId) {
                    throw ChatException.badRequest("Message id has already been used in another chat");
                }
                return new PostResult(message, true);
            }
        }
        return new PostResult(chats.insertMessage(chatId, author, text, now(), clientId), false);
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
    private void announce(long chatId) {
        registry.ordered(() -> {
            for (long memberId : chats.findMemberIds(chatId)) {
                announceTo(chatId, memberId);
            }
        });
    }

    private void announceTo(long chatId, long memberId) {
        if (registry.isConnected(memberId)) {
            chats.findSummary(chatId, memberId).ifPresent(summary ->
                    registry.sendToUser(memberId, Envelope.of(new ChatUpdatedPayload(summary))));
        }
    }

    private static Instant now() {
        return Instant.now().truncatedTo(ChronoUnit.MILLIS);
    }
}
