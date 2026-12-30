package org.milk13.joint.protocol;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * The roles of the users of one server, as they appear in {@code UserSummary.role} and in the
 * database, and the rules of what each role may do.
 *
 * <p>The server decides with these rules, always with the role the user has at that moment.
 * Clients use the same methods only to hide what the server would refuse anyway.
 *
 * <p>A role belongs to the whole server, not to a chat. It never lets anyone read a chat they
 * are not a member of: that also holds for the owner and the administrators.
 */
public final class Roles {

    /** The first user registered on the server; exactly one. May give and take every other role. */
    public static final String OWNER = "owner";

    /** May make members guests and guests members, and manage the groups they are a member of. */
    public static final String ADMIN = "admin";

    /** The role of a new user, unless the server is configured to make new users guests. */
    public static final String MEMBER = "member";

    /**
     * Reads the general chat without writing to it and takes part in the chats others add them
     * to; cannot see the list of users, start a direct chat or create a group.
     */
    public static final String GUEST = "guest";

    /** All roles, from the most to the least privileged. */
    public static final List<String> ALL =
            Collections.unmodifiableList(Arrays.asList(OWNER, ADMIN, MEMBER, GUEST));

    public static boolean isKnown(String role) {
        return ALL.contains(role);
    }

    /** Owner or administrator. */
    public static boolean isStaff(String role) {
        return OWNER.equals(role) || ADMIN.equals(role);
    }

    /** Whether the role may see the list of users, open a new direct chat and create a group. */
    public static boolean canStartChats(String role) {
        return !GUEST.equals(role);
    }

    /**
     * Whether a member of a chat of this kind (see {@link ChatKinds}) may write to it. Guests
     * only read the general chat; in direct chats and groups every member writes.
     */
    public static boolean canWriteTo(String role, String chatKind) {
        return !(GUEST.equals(role) && ChatKinds.GENERAL.equals(chatKind));
    }

    /**
     * Whether a member of a group may add members to it: the owner of the group, and the
     * owner and the administrators of the server. A guest may not, even in a group they
     * created before they became a guest.
     *
     * @param groupOwner whether the user currently owns the group
     */
    public static boolean canManageGroup(String role, boolean groupOwner) {
        return isStaff(role) || (groupOwner && !GUEST.equals(role));
    }

    /**
     * Whether a user with {@code actorRole} may change another user's role from
     * {@code targetRole} to {@code newRole}. Nobody changes their own role, and the owner role
     * is neither given nor taken away; the caller checks the first of these.
     */
    public static boolean canAssign(String actorRole, String targetRole, String newRole) {
        if (!isKnown(targetRole) || !isKnown(newRole) || OWNER.equals(targetRole) || OWNER.equals(newRole)) {
            return false;
        }
        if (OWNER.equals(actorRole)) {
            return true;
        }
        // An administrator decides who is a guest, but not who is an administrator.
        return ADMIN.equals(actorRole) && !ADMIN.equals(targetRole) && !ADMIN.equals(newRole);
    }

    /** The roles a user with {@code actorRole} may give to a user who has {@code targetRole} now (without that one). */
    public static List<String> assignable(String actorRole, String targetRole) {
        List<String> roles = new ArrayList<>();
        for (String role : ALL) {
            if (!role.equals(targetRole) && canAssign(actorRole, targetRole, role)) {
                roles.add(role);
            }
        }
        return roles;
    }

    public static boolean canEditCards(String role) {
        return MEMBER.equals(role) || isStaff(role);
    }

    public static boolean canManageBoard(String role, boolean groupOwner) {
        return canManageGroup(role, groupOwner);
    }

    private Roles() {
    }
}
