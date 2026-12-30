package org.milk13.joint.client.tui;

import java.util.List;
import java.util.concurrent.CompletableFuture;
import org.milk13.joint.client.core.Messenger;
import org.milk13.joint.client.texts.Messages;
import org.milk13.joint.protocol.ChatKinds;
import org.milk13.joint.protocol.ProtocolConstants.Features;
import org.milk13.joint.protocol.api.ChatSummary;

/** Shared by the line and full-screen clients. */
public final class GroupCommands {
    private GroupCommands() { }

    public static CompletableFuture<String> run(Messenger session, ChatSummary chat, String name,
                                                 List<String> args, Messages m) {
        if (chat == null || !ChatKinds.GROUP.equals(chat.kind())) {
            return CompletableFuture.completedFuture(m.get("group.openFirst"));
        }
        if (!session.supports(Features.GROUP_MANAGEMENT)) {
            return CompletableFuture.completedFuture(m.get("group.unsupported"));
        }
        boolean leave = name.equals("/leave");
        boolean rename = name.equals("/rename");
        if (leave ? !args.isEmpty() : args.isEmpty() || (!rename && args.size() != 1)) {
            String usage = leave ? name : name + " " + m.get(rename ? "group.name" : "tui.arg.user");
            return CompletableFuture.completedFuture(m.get("tui.usage", usage));
        }
        String target = leave ? session.username() : args.get(0);
        if (target.equalsIgnoreCase(session.username()) && !rename) {
            if (session.username().equalsIgnoreCase(chat.owner())) {
                return CompletableFuture.completedFuture(m.get("group.transferFirst"));
            }
            if (!leave) return CompletableFuture.completedFuture(m.get("tui.usage", "/leave"));
        }
        long id = chat.id();
        return switch (name) {
            case "/rename" -> session.renameGroup(id, String.join(" ", args))
                    .thenApply(updated -> m.get("group.renamed", updated.title()));
            case "/owner" -> session.transferOwnership(id, target)
                    .thenApply(updated -> m.get("group.owner", updated.owner()));
            case "/remove", "/leave" -> session.removeMember(id, target)
                    .thenApply(done -> m.get("group.departed", target, chat.title()));
            default -> throw new IllegalArgumentException(name);
        };
    }
}
