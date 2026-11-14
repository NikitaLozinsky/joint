package org.milk13.joint.server.config;

import java.nio.file.Path;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * Joint-specific settings from {@code application.yml} (prefix {@code joint}).
 * The HTTP port is the standard Spring Boot setting {@code server.port}.
 *
 * @param serverName  name shown to clients that discover the server via mDNS
 * @param dataDir     directory for the SQLite database; relative paths are resolved
 *                    against the working directory
 * @param mdnsEnabled whether to advertise the server in the local network via mDNS
 */
@ConfigurationProperties("joint")
public record JointProperties(
        @DefaultValue("Joint Server") String serverName,
        @DefaultValue("data") Path dataDir,
        @DefaultValue("true") boolean mdnsEnabled) {
}
