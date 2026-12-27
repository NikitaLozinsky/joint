package org.milk13.joint.client.core;

import java.time.Instant;
import org.milk13.joint.protocol.api.ServerInfo;

/** C6. Network discovery and an anonymous probe never grant trust. */
public record ProbeResult(boolean reachable, String scheme, String certSha256, Instant certNotAfter,
                          ServerInfo info, String failure) {
    public enum Decision {
        UNREACHABLE, CONFIRM_CERTIFICATE, CONFIRM_HTTP, TRUSTED, CERTIFICATE_CHANGED, DOWNGRADE, TLS_AVAILABLE
    }

    public Decision decision(String savedScheme, String savedFingerprint) {
        if (!reachable || info == null || failure != null) return Decision.UNREACHABLE;
        if (ServerAddress.HTTP.equals(scheme)) {
            return savedFingerprint != null || ServerAddress.HTTPS.equals(savedScheme)
                    ? Decision.DOWNGRADE : Decision.CONFIRM_HTTP;
        }
        if (!ServerAddress.HTTPS.equals(scheme) || certSha256 == null || !certSha256.matches("[a-f0-9]{64}")) {
            return Decision.UNREACHABLE;
        }
        if (savedFingerprint != null) {
            return savedFingerprint.equalsIgnoreCase(certSha256) ? Decision.TRUSTED : Decision.CERTIFICATE_CHANGED;
        }
        return ServerAddress.HTTP.equals(savedScheme) ? Decision.TLS_AVAILABLE : Decision.CONFIRM_CERTIFICATE;
    }
}
