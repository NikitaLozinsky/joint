package org.milk13.joint.server.auth;

import java.util.List;
import org.milk13.joint.protocol.ProtocolConstants;
import org.milk13.joint.protocol.api.RoleRequest;
import org.milk13.joint.protocol.api.UserSummary;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST endpoints for the users of the server and their roles, see docs/protocol.md. What the
 * user of the request may do is decided by {@link UserService}.
 */
@RestController
public class UserController {

    private final UserService users;

    public UserController(UserService users) {
        this.users = users;
    }

    /** The other users of this server with their roles, to start a chat with them. */
    @GetMapping(ProtocolConstants.USERS_PATH)
    public List<UserSummary> users(@AuthenticationPrincipal User user,
                                   @RequestParam(name = "q", defaultValue = "") String query) {
        return users.directory(user, query);
    }

    @PutMapping(ProtocolConstants.USERS_PATH + "/{username}/role")
    public UserSummary changeRole(@AuthenticationPrincipal User user, @PathVariable String username,
                                  @RequestBody RoleRequest request) {
        return users.changeRole(user, username, request.role());
    }
}
