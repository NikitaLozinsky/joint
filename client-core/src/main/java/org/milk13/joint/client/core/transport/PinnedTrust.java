package org.milk13.joint.client.core.transport;

import java.security.cert.CertificateException;
import java.security.cert.X509Certificate;
import java.util.Locale;

/** A full leaf certificate pin follows the server across LAN address changes. */
public record PinnedTrust(String sha256Hex) implements TrustPolicy {
    public PinnedTrust {
        if (sha256Hex == null || !sha256Hex.matches("[a-fA-F0-9]{64}")) {
            throw new IllegalArgumentException("Expected a full SHA-256 fingerprint");
        }
        sha256Hex = sha256Hex.toLowerCase(Locale.ROOT);
    }

    @Override public void check(X509Certificate[] chain) throws CertificateException {
        if (!sha256Hex.equals(TrustPolicy.fingerprint(chain))) {
            throw new CertificateException("Server certificate changed");
        }
    }
}
