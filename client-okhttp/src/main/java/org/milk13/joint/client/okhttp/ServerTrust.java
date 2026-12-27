package org.milk13.joint.client.okhttp;

import java.io.IOException;
import java.security.GeneralSecurityException;
import java.security.cert.CertificateException;
import java.security.cert.X509Certificate;
import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLPeerUnverifiedException;
import javax.net.ssl.X509TrustManager;
import okhttp3.OkHttpClient;
import org.milk13.joint.client.core.transport.TrustPolicy;

/** Scoped to a single pin or anonymous probe. No JVM-wide trust or hostname changes. */
final class ServerTrust implements X509TrustManager {
    private final TrustPolicy policy;

    private ServerTrust(TrustPolicy policy) { this.policy = policy; }

    static OkHttpClient configure(OkHttpClient.Builder builder, TrustPolicy policy) throws IOException {
        var trust = new ServerTrust(policy);
        try {
            SSLContext context = SSLContext.getInstance("TLS");
            context.init(null, new X509TrustManager[]{trust}, null);
            return builder.sslSocketFactory(context.getSocketFactory(), trust)
                    .hostnameVerifier((host, session) -> {
                        try {
                            if (!(session.getPeerCertificates()[0] instanceof X509Certificate leaf)) return false;
                            policy.check(new X509Certificate[]{leaf});
                            return true;
                        } catch (CertificateException | SSLPeerUnverifiedException invalid) {
                            return false;
                        }
                    }).build();
        } catch (GeneralSecurityException failure) {
            throw new IOException("Cannot initialize TLS", failure);
        }
    }

    @Override public void checkServerTrusted(X509Certificate[] chain, String authType) throws CertificateException {
        policy.check(chain);
    }

    @Override public void checkClientTrusted(X509Certificate[] chain, String authType) throws CertificateException {
        throw new CertificateException("Client certificates are not supported");
    }

    @Override public X509Certificate[] getAcceptedIssuers() { return new X509Certificate[0]; }
}
