package org.milk13.joint.client.core.transport;

import java.security.cert.CertificateException;
import java.security.cert.X509Certificate;
import java.time.Instant;

/** One anonymous probe only. A peer change within the same attempt invalidates the probe. */
public final class RecordingTrust implements TrustPolicy {
    private String fingerprint;
    private Instant expires;

    @Override public synchronized void check(X509Certificate[] chain) throws CertificateException {
        String actual = TrustPolicy.fingerprint(chain);
        if (fingerprint != null && !fingerprint.equals(actual)) {
            throw new CertificateException("Server certificate changed during probe");
        }
        fingerprint = actual;
        expires = chain[0].getNotAfter().toInstant();
    }

    public synchronized String fingerprint() { return fingerprint; }
    public synchronized Instant expires() { return expires; }
}
