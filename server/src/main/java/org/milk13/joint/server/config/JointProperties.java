package org.milk13.joint.server.config;

import java.nio.file.Path;
import org.milk13.joint.protocol.ProtocolConstants;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * Joint-specific settings from {@code application.yml}, environment variables, or CLI flags
 * (prefix {@code joint}). Values explicitly overridden outside the bundled {@code application.yml}
 * take precedence over {@code server_settings} in the database (D14).
 */
@ConfigurationProperties("joint")
public record JointProperties(
        @DefaultValue("Joint Server") String serverName,
        @DefaultValue("data") Path dataDir,
        @DefaultValue("true") boolean mdnsEnabled,
        @DefaultValue("member") String defaultRole,
        @DefaultValue("open") String registration,
        @DefaultValue("10485760") long maxUploadBytes,
        @DefaultValue OwnerProperties owner) {

    public JointProperties {
        if (owner == null) {
            owner = new OwnerProperties(null, null, null);
        }
    }

    /** Bootstrap credentials for creating the initial owner before the server accepts network traffic (C5). */
    public record OwnerProperties(String username, String password, Path passwordFile) {
        /** Never print the owner password in logs (T7). */
        @Override
        public String toString() {
            return "OwnerProperties[username=" + username
                    + ", password=" + (password == null ? "none" : "***")
                    + ", passwordFile=" + passwordFile + "]";
        }
    }
}
