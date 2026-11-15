package org.milk13.joint.protocol;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Set;
import org.junit.jupiter.api.Test;

/**
 * The rules of the roles, written out as tables: every combination is listed here on its own,
 * so a change of a rule in {@link Roles} has to be repeated in this test.
 */
class RolesTest {

    @Test
    void rolesAreListedFromTheMostToTheLeastPrivileged() {
        assertThat(Roles.ALL).containsExactly("owner", "admin", "member", "guest");
        assertThat(Roles.isKnown("admin")).isTrue();
        assertThat(Roles.isKnown("Admin")).isFalse();
        assertThat(Roles.isKnown("root")).isFalse();
        assertThat(Roles.isKnown(null)).isFalse();
    }

    @Test
    void onlyGuestsAreRestrictedInChats() {
        assertThat(Roles.ALL).filteredOn(Roles::canStartChats).containsExactly("owner", "admin", "member");
        for (String role : Roles.ALL) {
            assertThat(Roles.canWriteTo(role, ChatKinds.DIRECT)).as(role + " in a direct chat").isTrue();
            assertThat(Roles.canWriteTo(role, ChatKinds.GROUP)).as(role + " in a group").isTrue();
            assertThat(Roles.canWriteTo(role, ChatKinds.GENERAL)).as(role + " in the general chat")
                    .isEqualTo(!role.equals("guest"));
        }
    }

    @Test
    void groupsAreManagedByTheirOwnerAndByTheStaffButNeverByAGuest() {
        assertThat(Roles.ALL).filteredOn(Roles::isStaff).containsExactly("owner", "admin");
        assertThat(Roles.ALL).filteredOn(role -> Roles.canManageGroup(role, false)).containsExactly("owner", "admin");
        assertThat(Roles.ALL).filteredOn(role -> Roles.canManageGroup(role, true))
                .containsExactly("owner", "admin", "member");
    }

    @Test
    void whoMayGiveWhichRole() {
        // actor > role of the other user now > new role
        Set<String> allowed = Set.of(
                "owner>admin>admin", "owner>admin>member", "owner>admin>guest",
                "owner>member>admin", "owner>member>member", "owner>member>guest",
                "owner>guest>admin", "owner>guest>member", "owner>guest>guest",
                "admin>member>member", "admin>member>guest",
                "admin>guest>member", "admin>guest>guest");

        for (String actor : Roles.ALL) {
            for (String target : Roles.ALL) {
                for (String newRole : Roles.ALL) {
                    String change = actor + ">" + target + ">" + newRole;
                    assertThat(Roles.canAssign(actor, target, newRole)).as(change).isEqualTo(allowed.contains(change));
                }
            }
        }
    }

    @Test
    void unknownRolesGetNothing() {
        assertThat(Roles.canAssign("root", "member", "guest")).isFalse();
        assertThat(Roles.canAssign(null, "member", "guest")).isFalse();
        assertThat(Roles.canAssign("owner", "member", "root")).isFalse();
        assertThat(Roles.canAssign("owner", "root", "member")).isFalse();
        assertThat(Roles.canAssign("owner", "member", null)).isFalse();
        assertThat(Roles.isStaff(null)).isFalse();
        assertThat(Roles.canManageGroup(null, false)).isFalse();
    }

    @Test
    void assignableListsWhatAUserInterfaceMayOffer() {
        assertThat(Roles.assignable("owner", "member")).containsExactly("admin", "guest");
        assertThat(Roles.assignable("owner", "admin")).containsExactly("member", "guest");
        assertThat(Roles.assignable("admin", "member")).containsExactly("guest");
        assertThat(Roles.assignable("admin", "guest")).containsExactly("member");
        assertThat(Roles.assignable("admin", "admin")).isEmpty();
        assertThat(Roles.assignable("owner", "owner")).isEmpty();
        assertThat(Roles.assignable("member", "guest")).isEmpty();
        assertThat(Roles.assignable("guest", "member")).isEmpty();
    }
}
