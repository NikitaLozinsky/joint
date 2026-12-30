package org.milk13.joint.server.chat;

import java.util.List;
import org.milk13.joint.protocol.ChatKinds;
import org.milk13.joint.protocol.ProtocolConstants;
import org.milk13.joint.protocol.api.AddMemberRequest;
import org.milk13.joint.protocol.api.ChatSummary;
import org.milk13.joint.protocol.api.CreateChatRequest;
import org.milk13.joint.protocol.api.RenameGroupRequest;
import org.milk13.joint.protocol.api.ReadRequest;
import org.milk13.joint.protocol.message.ChatMessagePayload;
import org.milk13.joint.server.auth.User;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST endpoints for chats, see docs/protocol.md. Every request needs a session token; what the
 * user may do with a certain chat is decided by {@link ChatService}.
 */
@RestController
public class ChatController {

    private final ChatService chats;

    public ChatController(ChatService chats) {
        this.chats = chats;
    }

    @GetMapping(ProtocolConstants.CHATS_PATH)
    public List<ChatSummary> chats(@AuthenticationPrincipal User user) {
        return chats.chatsOf(user);
    }

    /** Opens the direct chat with a user (an existing one is returned) or creates a group. */
    @PostMapping(ProtocolConstants.CHATS_PATH)
    public ChatSummary create(@AuthenticationPrincipal User user, @RequestBody CreateChatRequest request) {
        if (ChatKinds.DIRECT.equals(request.kind())) {
            return chats.openDirect(user, request.username());
        }
        if (ChatKinds.GROUP.equals(request.kind())) {
            return chats.createGroup(user, request.title(), request.members());
        }
        throw ChatException.badRequest("Field 'kind' must be 'direct' or 'group'");
    }

    @GetMapping(ProtocolConstants.CHATS_PATH + "/{chatId}/messages")
    public List<ChatMessagePayload> messages(@AuthenticationPrincipal User user, @PathVariable long chatId,
                                             @RequestParam(required = false) Long before,
                                             @RequestParam(required = false) Long after,
                                             @RequestParam(required = false) Integer limit) {
        return chats.history(user, chatId, before, after, limit);
    }

    @PostMapping(ProtocolConstants.CHATS_PATH + "/{chatId}/read")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void read(@AuthenticationPrincipal User user, @PathVariable long chatId, @RequestBody ReadRequest request) {
        chats.markRead(user, chatId, request.messageId());
    }

    @PatchMapping(ProtocolConstants.CHATS_PATH + "/{chatId}")
    public ChatSummary rename(@AuthenticationPrincipal User user, @PathVariable long chatId,
                              @RequestBody RenameGroupRequest request) {
        return chats.renameGroup(user, chatId, request.title());
    }

    @PutMapping(ProtocolConstants.CHATS_PATH + "/{chatId}/owner")
    public ChatSummary transfer(@AuthenticationPrincipal User user, @PathVariable long chatId,
                                @RequestBody AddMemberRequest request) {
        return chats.transferOwnership(user, chatId, request.username());
    }

    @DeleteMapping(ProtocolConstants.CHATS_PATH + "/{chatId}/members/{username}")
    public Object remove(@AuthenticationPrincipal User user, @PathVariable long chatId, @PathVariable String username) {
        return chats.removeMember(user, chatId, username);
    }

    @PostMapping(ProtocolConstants.CHATS_PATH + "/{chatId}/members")
    public ChatSummary addMember(@AuthenticationPrincipal User user, @PathVariable long chatId,
                                 @RequestBody AddMemberRequest request) {
        return chats.addMember(user, chatId, request.username());
    }
}
