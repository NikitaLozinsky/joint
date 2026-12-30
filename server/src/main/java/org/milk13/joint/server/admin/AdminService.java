package org.milk13.joint.server.admin;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import org.milk13.joint.protocol.ErrorCodes;
import org.milk13.joint.protocol.ProtocolConstants;
import org.milk13.joint.protocol.Roles;
import org.milk13.joint.protocol.api.AuditEntry;
import org.milk13.joint.protocol.api.CreateInviteRequest;
import org.milk13.joint.protocol.api.InviteResponse;
import org.milk13.joint.protocol.api.ServerSettings;
import org.milk13.joint.protocol.api.TransferOwnerRequest;
import org.milk13.joint.protocol.api.UpdateServerSettingsRequest;
import org.milk13.joint.protocol.api.UserSummary;
import org.milk13.joint.protocol.message.Envelope;
import org.milk13.joint.protocol.message.UserUpdatedPayload;
import org.milk13.joint.server.auth.AuthException;
import org.milk13.joint.server.auth.User;
import org.milk13.joint.server.auth.UserRepository;
import org.milk13.joint.server.auth.UserRepository.StoredUser;
import org.milk13.joint.server.realtime.ConnectionRegistry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

/** Administrative operations: settings, invitations, audit log, and ownership transfer (C5). */
@Service
public class AdminService {

    private static final Logger log = LoggerFactory.getLogger(AdminService.class);
    private static final int MAX_PASSWORD_BYTES = 72;

    private final ServerSettingsService settings;
    private final InviteRepository invites;
    private final AuditRepository audit;
    private final UserRepository users;
    private final PasswordEncoder passwordEncoder;
    private final ConnectionRegistry registry;
    private final TransactionTemplate transaction;

    public AdminService(ServerSettingsService settings,
                        InviteRepository invites,
                        AuditRepository audit,
                        UserRepository users,
                        PasswordEncoder passwordEncoder,
                        ConnectionRegistry registry,
                        TransactionTemplate transaction) {
        this.settings = settings;
        this.invites = invites;
        this.audit = audit;
        this.users = users;
        this.passwordEncoder = passwordEncoder;
        this.registry = registry;
        this.transaction = transaction;
    }

    public ServerSettings getSettings(User actor) {
        if (!Roles.isStaff(users.roleOf(actor.id()))) {
            throw new AuthException(ErrorCodes.FORBIDDEN, "Only the owner and administrators may view server settings");
        }
        return settings.current();
    }

    public ServerSettings updateSettings(User actor, UpdateServerSettingsRequest request) {
        return settings.update(actor, request);
    }

    public InviteResponse createInvite(User actor, CreateInviteRequest request) {
        String role = request == null || request.role() == null ? Roles.MEMBER : request.role().strip();
        int maxUses = request == null || request.maxUses() == null ? 1 : request.maxUses();
        int hours = request == null || request.hours() == null ? 24 : request.hours();

        if (!Roles.MEMBER.equals(role) && !Roles.GUEST.equals(role)) {
            throw new AuthException(ErrorCodes.BAD_REQUEST,
                    "Invite role must be '" + Roles.MEMBER + "' or '" + Roles.GUEST + "'");
        }
        if (maxUses < 1 || maxUses > ProtocolConstants.MAX_INVITE_USES) {
            throw new AuthException(ErrorCodes.BAD_REQUEST,
                    "maxUses must be between 1 and " + ProtocolConstants.MAX_INVITE_USES);
        }
        if (hours < 1 || hours > ProtocolConstants.MAX_INVITE_HOURS) {
            throw new AuthException(ErrorCodes.BAD_REQUEST,
                    "hours must be between 1 and " + ProtocolConstants.MAX_INVITE_HOURS);
        }

        String code = invites.generateCode();
        String codeHash = InviteRepository.hashCode(code);
        Instant now = Instant.now().truncatedTo(ChronoUnit.MILLIS);
        Instant expiresAt = now.plus(hours, ChronoUnit.HOURS);

        transaction.executeWithoutResult(status -> {
            if (!Roles.isStaff(users.roleOf(actor.id()))) {
                throw new AuthException(ErrorCodes.FORBIDDEN, "Only the owner and administrators may create invites");
            }
            invites.insert(codeHash, actor.id(), now, expiresAt, maxUses, role);
            // Never record the invite code in the audit log (T7).
            audit.record(now, actor.id(), "invite.created", "invite",
                    "role=" + role + ", maxUses=" + maxUses + ", hours=" + hours);
        });
        log.info("{} created an invite (role={}, maxUses={}, hours={})", actor.username(), role, maxUses, hours);
        return new InviteResponse(code, role, maxUses, expiresAt);
    }

    public List<AuditEntry> auditLog(User actor, Long beforeId, int limit) {
        if (!Roles.OWNER.equals(users.roleOf(actor.id()))) {
            throw new AuthException(ErrorCodes.FORBIDDEN, "Only the server owner may read the audit log");
        }
        if (limit < 1 || limit > ProtocolConstants.MAX_AUDIT_PAGE) {
            throw new AuthException(ErrorCodes.BAD_REQUEST,
                    "limit must be between 1 and " + ProtocolConstants.MAX_AUDIT_PAGE);
        }
        return audit.list(beforeId, limit);
    }

    /**
     * Transfers server ownership from {@code actor} to {@code request.username()} after verifying
     * the owner's current password. Demotes self to {@code admin} before promoting the target so
     * {@code idx_users_single_owner} stays satisfied in one atomic transaction (C5, DB3).
     */
    public UserSummary transferOwnership(User actor, TransferOwnerRequest request) {
        if (request == null || request.username() == null || request.username().isBlank()
                || request.password() == null || request.password().isEmpty()) {
            throw new AuthException(ErrorCodes.BAD_REQUEST, "Fields 'username' and 'password' are required");
        }
        if (!Roles.OWNER.equals(users.roleOf(actor.id()))) {
            throw new AuthException(ErrorCodes.FORBIDDEN, "Only the server owner may transfer ownership");
        }
        StoredUser storedActor = users.findStoredById(actor.id())
                .orElseThrow(() -> new AuthException(ErrorCodes.UNAUTHORIZED, "Unknown user"));
        // Verify BCrypt password outside the write transaction (DB3).
        boolean matches = request.password().getBytes(StandardCharsets.UTF_8).length <= MAX_PASSWORD_BYTES
                && passwordEncoder.matches(request.password(), storedActor.passwordHash());
        if (!matches) {
            throw new AuthException(ErrorCodes.UNAUTHORIZED, "Wrong password");
        }

        Instant now = Instant.now().truncatedTo(ChronoUnit.MILLIS);
        User newOwner = transaction.execute(status -> {
            if (!Roles.OWNER.equals(users.roleOf(actor.id()))) {
                throw new AuthException(ErrorCodes.FORBIDDEN, "Only the server owner may transfer ownership");
            }
            User target = users.findUser(request.username().strip())
                    .orElseThrow(() -> new AuthException(ErrorCodes.NOT_FOUND,
                            "No such user: " + request.username().strip()));
            if (target.id() == actor.id()) {
                throw new AuthException(ErrorCodes.BAD_REQUEST, "You are already the server owner");
            }
            // Demote current owner first to respect idx_users_single_owner.
            users.setRole(actor.id(), Roles.ADMIN);
            users.setRole(target.id(), Roles.OWNER);
            audit.record(now, actor.id(), "owner.transferred", target.username(),
                    actor.username() + " -> " + target.username());
            return target;
        });

        log.info("{} transferred server ownership to {}", actor.username(), newOwner.username());
        UserSummary demotedSummary = new UserSummary(actor.username(), Roles.ADMIN);
        UserSummary promotedSummary = new UserSummary(newOwner.username(), Roles.OWNER);
        registry.sendToUser(actor.id(), Envelope.of(new UserUpdatedPayload(demotedSummary)));
        registry.sendToUser(newOwner.id(), Envelope.of(new UserUpdatedPayload(promotedSummary)));
        return promotedSummary;
    }
}
