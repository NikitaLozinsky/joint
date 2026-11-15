package org.milk13.joint.server;

import org.milk13.joint.protocol.ProtocolConstants;
import org.milk13.joint.protocol.api.ServerInfo;
import org.milk13.joint.server.config.JointProperties;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * {@code GET /api/server}, open to everyone: tells a client that this address is a Joint server,
 * what it is called and which protocol version it speaks.
 */
@RestController
public class ServerInfoController {

    private final ServerInfo info;

    public ServerInfoController(JointProperties properties) {
        // The version is in the manifest of the server JAR; when run from classes there is none.
        String version = JointServerApplication.class.getPackage().getImplementationVersion();
        this.info = new ServerInfo(properties.serverName(), ProtocolConstants.PROTOCOL_VERSION, version);
    }

    @GetMapping(ProtocolConstants.SERVER_INFO_PATH)
    public ServerInfo serverInfo() {
        return info;
    }
}
