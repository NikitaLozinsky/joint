package org.milk13.joint.client.core.transport;

import java.security.cert.CertificateException;
import java.security.cert.X509Certificate;
import org.milk13.joint.protocol.Fingerprints;

/** Checks the presented server identity during the handshake, before a request can leave. */
public interface TrustPolicy {
    void check(X509Certificate[] chain) throws CertificateException;

    static String fingerprint(X509Certificate[] chain) throws CertificateException {
        if (chain == null || chain.length == 0 || chain[0] == null) {
            throw new CertificateException("Missing server certificate");
        }
        return Fingerprints.sha256(chain[0]);
    }
}
