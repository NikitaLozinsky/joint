package org.milk13.joint.protocol;

/** The kinds of chats, as they appear in {@code ChatSummary.kind} and in the database. */
public final class ChatKinds {

    /** The one chat every user of the server is a member of. */
    public static final String GENERAL = "general";

    /** A personal dialog of exactly two users; there is at most one per pair. */
    public static final String DIRECT = "direct";

    /**
     * A chat with a title and a member list; its creator is the initial owner. The owner of the group
     * and the owner and administrators of the server may add members.
     */
    public static final String GROUP = "group";

    private ChatKinds() {
    }
}
