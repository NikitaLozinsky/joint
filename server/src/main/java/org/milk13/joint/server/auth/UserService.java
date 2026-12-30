package org.milk13.joint.server.auth;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import org.milk13.joint.protocol.ErrorCodes;
import org.milk13.joint.protocol.ProtocolConstants;
import org.milk13.joint.protocol.Roles;
import org.milk13.joint.protocol.api.UserSummary;
import org.milk13.joint.protocol.message.Envelope;
import org.milk13.joint.protocol.message.UserUpdatedPayload;
import org.milk13.joint.server.admin.AuditRepository;
import org.milk13.joint.server.realtime.ConnectionRegistry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * The users of the server and their roles: who may see the list of users and who may change
 * whose role. The rules themselves are in {@link Roles}; this class applies them with the roles
 * stored at the moment of the request.
 */
@Service
public class UserService {

    private static final Logger log = LoggerFactory.getLogger(UserService.class);

    private final UserRepository users;
    private final AuditRepository audit;
    private final ConnectionRegistry registry;
    private final TransactionTemplate transaction;

    public UserService(UserRepository users, AuditRepository audit, ConnectionRegistry registry,
                       TransactionTemplate transaction) {
        this.users = users;
        this.audit = audit;
        this.registry = registry;
        this.transaction = transaction;
    }

    /** The user of a session with the role they have now. */
    public UserSummary me(User user) {
        return new UserSummary(user.username(), users.roleOf(user.id()));
    }

    /** The other users with their roles; guests may not see who else uses the server. */
    public List<UserSummary> directory(User user, String query) {
        if (!Roles.canStartChats(users.roleOf(user.id()))) {
            throw forbidden("Guests cannot see the list of users");
        }
        return users.search(query.trim(), user.id(), ProtocolConstants.MAX_USERS_PAGE);
    }

    /**
     * Changes the role of another user and tells that user's connected devices.
     *
     * @throws AuthException {@code bad_request} for an unknown role, {@code forbidden} if the
     *                       actor's role does not allow this change, {@code not_found} for an
     *                       unknown user
     */
    public UserSummary changeRole(User actor, String username, String newRole) {
        if (!Roles.isKnown(newRole)) {
            throw new AuthException(ErrorCodes.BAD_REQUEST,
                    "Field 'role' must be one of " + Roles.ALL);
        }
        // One transaction: the roles that are checked are the roles at the moment of the change
        // (transactions do not overlap, see DatabaseConfig).
        Object[] changed = transaction.execute(status -> {
            String actorRole = users.roleOf(actor.id());
            // Before looking for the user: someone who may not change roles learns nothing here.
            if (!Roles.isStaff(actorRole)) {
                throw forbidden("Only the owner and the administrators of the server may change roles");
            }
            User target = users.findUser(username).orElseThrow(() ->
                    new AuthException(ErrorCodes.NOT_FOUND, "No such user: " + username));
            if (target.id() == actor.id()) {
                throw forbidden("You cannot change your own role");
            }
            String oldRole = users.roleOf(target.id());
            if (!Roles.canAssign(actorRole, oldRole, newRole)) {
                throw forbidden("A user with the role '" + actorRole + "' may not change the role '" + oldRole
                        + "' to '" + newRole + "'");
            }
            users.setRole(target.id(), newRole);
            if (!newRole.equals(oldRole)) {
                audit.record(Instant.now().truncatedTo(ChronoUnit.MILLIS), actor.id(),
                        "role.changed", target.username(), oldRole + " -> " + newRole);
            }
            return new Object[] {target, oldRole};
        });
        User target = (User) changed[0];
        UserSummary summary = new UserSummary(target.username(), newRole);
        if (!newRole.equals(changed[1])) {
            log.info("{} changed the role of {} from {} to {}", actor.username(), target.username(), changed[1], newRole);
            registry.sendToUser(target.id(), Envelope.of(new UserUpdatedPayload(summary)));
        }
        return summary;
    }

    private static AuthException forbidden(String message) {
        return new AuthException(ErrorCodes.FORBIDDEN, message);
    }
}
