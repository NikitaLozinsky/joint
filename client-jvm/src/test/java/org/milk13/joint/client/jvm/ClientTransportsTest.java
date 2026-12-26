package org.milk13.joint.client.jvm;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.milk13.joint.client.okhttp.OkHttpTransport;

class ClientTransportsTest {
    @Test
    void createsAnIndependentOkHttpTransportForEachClient() {
        try (var first = ClientTransports.create(); var second = ClientTransports.create()) {
            assertThat(first).isInstanceOf(OkHttpTransport.class).isNotSameAs(second);
        }
    }
}
