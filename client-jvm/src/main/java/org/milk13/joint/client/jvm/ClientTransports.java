package org.milk13.joint.client.jvm;

import org.milk13.joint.client.okhttp.OkHttpTransport;

/** Each desktop client owns one transport until it exits, across account changes. */
public final class ClientTransports {
    private ClientTransports() {
    }

    public static OkHttpTransport create(ClientStore store) {
        return OkHttpTransport.withPins(store::fingerprintFor);
    }

    public static OkHttpTransport create() {
        return new OkHttpTransport();
    }
}
