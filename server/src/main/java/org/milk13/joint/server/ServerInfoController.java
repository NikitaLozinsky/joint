package org.milk13.joint.server;

import java.util.List;
import org.milk13.joint.protocol.BuildInfo;
import org.milk13.joint.protocol.ProtocolConstants;
import org.milk13.joint.protocol.api.ServerInfo;
import org.milk13.joint.server.admin.ServerSettingsService;
import org.milk13.joint.server.discovery.ServerIdentity;
import org.slf4j.LoggerFactory;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * {@code GET /api/server}, open to everyone: tells a client that this address is a Joint server,
 * what it is called, its current registration mode, and which protocol version it speaks.
 */
@RestController
public class ServerInfoController {

    private static final List<String> FEATURES = List.of(
            ProtocolConstants.Features.BOARDS,
            ProtocolConstants.Features.GROUP_MANAGEMENT,
            ProtocolConstants.Features.ADMIN);

    private final ServerSettingsService settings;
    private final ServerIdentity identity;
    private final String version;

    public ServerInfoController(ServerSettingsService settings, ServerIdentity identity) {
        this.settings = settings;
        this.identity = identity;
        BuildInfo build = BuildInfo.current();
        this.version = build.known() ? build.full() : null;
        LoggerFactory.getLogger(ServerInfoController.class).info("{}", build);
    }

    @GetMapping(ProtocolConstants.SERVER_INFO_PATH)
    public ServerInfo serverInfo() {
        var current = settings.current();
        return new ServerInfo(current.serverName(), ProtocolConstants.PROTOCOL_VERSION,
                version, FEATURES, identity.id(), current.registration());
    }
}
