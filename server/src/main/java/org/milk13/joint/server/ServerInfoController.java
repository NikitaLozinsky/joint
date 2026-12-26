package org.milk13.joint.server;

import org.milk13.joint.protocol.BuildInfo;
import org.milk13.joint.protocol.ProtocolConstants;
import org.milk13.joint.protocol.api.ServerInfo;
import org.milk13.joint.server.config.JointProperties;
import org.slf4j.LoggerFactory;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * {@code GET /api/server}, open to everyone: tells a client that this address is a Joint server,
 * what it is called and which protocol version it speaks.
 */
@RestController
public class ServerInfoController {

    private final ServerInfo info;

    public ServerInfoController(JointProperties properties, org.milk13.joint.server.discovery.ServerIdentity identity) {
        // Version and build of this server, e.g. 0.7.1+61.47357e5 (BuildInfo); null when the build
        // did not know them (no git).
        BuildInfo build = BuildInfo.current();
        this.info = new ServerInfo(properties.serverName(), ProtocolConstants.PROTOCOL_VERSION,
                build.known() ? build.full() : null, java.util.List.of(ProtocolConstants.Features.BOARDS), identity.id());
        LoggerFactory.getLogger(ServerInfoController.class).info("{}", build);
    }

    @GetMapping(ProtocolConstants.SERVER_INFO_PATH)
    public ServerInfo serverInfo() {
        return info;
    }
}
