package org.milk13.joint.server.admin;

import java.util.List;
import org.milk13.joint.protocol.ProtocolConstants;
import org.milk13.joint.protocol.api.AuditEntry;
import org.milk13.joint.protocol.api.CreateInviteRequest;
import org.milk13.joint.protocol.api.InviteResponse;
import org.milk13.joint.protocol.api.ServerSettings;
import org.milk13.joint.protocol.api.TransferOwnerRequest;
import org.milk13.joint.protocol.api.UpdateServerSettingsRequest;
import org.milk13.joint.protocol.api.UserSummary;
import org.milk13.joint.server.auth.User;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Admin REST endpoints for settings, invites, audit log, and ownership transfer (C5, S6). */
@RestController
public class AdminController {

    private final AdminService admin;

    public AdminController(AdminService admin) {
        this.admin = admin;
    }

    @GetMapping(ProtocolConstants.ADMIN_SETTINGS_PATH)
    public ServerSettings settings(@AuthenticationPrincipal User user) {
        return admin.getSettings(user);
    }

    @PutMapping(ProtocolConstants.ADMIN_SETTINGS_PATH)
    public ServerSettings updateSettings(@AuthenticationPrincipal User user,
                                         @RequestBody UpdateServerSettingsRequest request) {
        return admin.updateSettings(user, request);
    }

    @PostMapping(ProtocolConstants.ADMIN_INVITES_PATH)
    @ResponseStatus(HttpStatus.CREATED)
    public InviteResponse createInvite(@AuthenticationPrincipal User user,
                                       @RequestBody(required = false) CreateInviteRequest request) {
        return admin.createInvite(user, request);
    }

    @GetMapping(ProtocolConstants.ADMIN_AUDIT_PATH)
    public List<AuditEntry> audit(@AuthenticationPrincipal User user,
                                  @RequestParam(name = "before", required = false) Long before,
                                  @RequestParam(name = "limit", defaultValue = "50") int limit) {
        return admin.auditLog(user, before, limit);
    }

    @PutMapping(ProtocolConstants.SERVER_OWNER_PATH)
    public UserSummary transferOwnership(@AuthenticationPrincipal User user,
                                         @RequestBody TransferOwnerRequest request) {
        return admin.transferOwnership(user, request);
    }
}
