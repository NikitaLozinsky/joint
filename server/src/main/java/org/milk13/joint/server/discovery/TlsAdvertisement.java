package org.milk13.joint.server.discovery;

import java.security.GeneralSecurityException;
import java.util.Collections;
import org.milk13.joint.protocol.Fingerprints;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.ssl.SslBundles;
import org.springframework.boot.web.server.Ssl;
import org.springframework.boot.web.server.WebServerSslBundle;
import org.springframework.boot.web.server.autoconfigure.ServerProperties;
import org.springframework.boot.web.server.context.WebServerInitializedEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/** Discovery describes the configured server certificate; it does not establish client trust. */
@Component
public final class TlsAdvertisement {
    private final String full;

    public TlsAdvertisement(ServerProperties server, ObjectProvider<SslBundles> bundles)
            throws GeneralSecurityException {
        if (!Ssl.isEnabled(server.getSsl())) {
            full = null;
            return;
        }
        var bundle = WebServerSslBundle.get(server.getSsl(), bundles.getIfAvailable());
        var keys = bundle.getStores().getKeyStore();
        if (keys == null) throw new IllegalStateException("TLS discovery requires a server certificate");
        String alias = bundle.getKey().getAlias();
        if (alias == null) {
            var aliases = Collections.list(keys.aliases()).stream().filter(key -> {
                try { return keys.isKeyEntry(key); }
                catch (GeneralSecurityException e) { throw new IllegalStateException(e); }
            }).toList();
            if (aliases.size() != 1) throw new IllegalStateException("Set server.ssl.key-alias for TLS discovery");
            alias = aliases.getFirst();
        }
        var certificate = keys.getCertificate(alias);
        if (certificate == null || !keys.isKeyEntry(alias)) throw new IllegalStateException("No server key and certificate for server.ssl.key-alias");
        full = Fingerprints.sha256(certificate);
    }

    @EventListener(WebServerInitializedEvent.class)
    public void logIdentity() {
        if (enabled()) LoggerFactory.getLogger(TlsAdvertisement.class).info("TLS certificate {}", description());
    }

    public boolean enabled() { return full != null; }
    public String fingerprint() { return enabled() ? Fingerprints.compact(full) : null; }

    public String description() {
        if (!enabled()) throw new IllegalStateException("TLS is disabled");
        return "SHA-256: " + full + " (" + Fingerprints.display(full) + ")";
    }
}
