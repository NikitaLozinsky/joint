package org.milk13.joint.protocol.api;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;
import org.milk13.joint.protocol.ChatKinds;

/**
 * Request body of {@code POST /api/chats}.
 *
 * @param kind     {@code direct} or {@code group}
 * @param username direct: the other user
 * @param title    group: the title
 * @param members  group: users to add besides the creator (may be empty or missing)
 */
public record CreateChatRequest(
        @JsonProperty("kind") String kind,
        @JsonProperty("username") String username,
        @JsonProperty("title") String title,
        @JsonProperty("members") List<String> members) {

    /** Opens the direct chat with a user; if it exists already, the server returns that one. */
    public static CreateChatRequest direct(String username) {
        return new CreateChatRequest(ChatKinds.DIRECT, username, null, null);
    }

    public static CreateChatRequest group(String title, List<String> members) {
        return new CreateChatRequest(ChatKinds.GROUP, null, title, List.copyOf(members));
    }
}
