package org.milk13.joint.server.discovery;

import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.util.Collections;
import java.util.HexFormat;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.ssl.SslBundles;
import org.springframework.boot.web.server.Ssl;
import org.springframework.boot.web.server.WebServerSslBundle;
import org.springframework.boot.web.server.autoconfigure.ServerProperties;
import org.springframework.stereotype.Component;

/** Discovery describes the configured server certificate; it does not establish client trust. */
@Component
public final class TlsAdvertisement {
    private final String fingerprint;

    public TlsAdvertisement(ServerProperties server, ObjectProvider<SslBundles> bundles)
            throws GeneralSecurityException {
        if (!Ssl.isEnabled(server.getSsl())) {
            fingerprint = null;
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
        if (certificate == null) throw new IllegalStateException("No certificate for server.ssl.key-alias");
        byte[] digest = MessageDigest.getInstance("SHA-256").digest(certificate.getEncoded());
        fingerprint = shortFingerprint(digest);
        LoggerFactory.getLogger(TlsAdvertisement.class).info("TLS certificate SHA-256: {}; discovery fingerprint: {}",
                HexFormat.of().formatHex(digest), fingerprint);
    }

    public boolean enabled() { return fingerprint != null; }
    public String fingerprint() { return fingerprint; }

    /** C9.1: first 100 bits, most significant first, Crockford base32 without separators. */
    static String shortFingerprint(byte[] sha256) {
        if (sha256.length != 32) throw new IllegalArgumentException("Expected SHA-256 (32 bytes)");
        String alphabet = "0123456789ABCDEFGHJKMNPQRSTVWXYZ";
        StringBuilder result = new StringBuilder(20);
        for (int i = 0; i < 20; i++) {
            int bit = i * 5, index = bit / 8;
            int word = (sha256[index] & 255) << 8 | sha256[index + 1] & 255;
            result.append(alphabet.charAt(word >> (11 - bit % 8) & 31));
        }
        return result.toString();
    }
}
