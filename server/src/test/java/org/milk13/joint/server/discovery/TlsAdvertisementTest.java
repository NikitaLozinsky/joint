package org.milk13.joint.server.discovery;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import java.util.HexFormat;
import org.junit.jupiter.api.Test;

class TlsAdvertisementTest {
    @Test void shortFingerprintMatchesContractVectors() {
        assertThat(TlsAdvertisement.shortFingerprint(HexFormat.of().parseHex(
                "000102030405060708090a0b0c0d0e0f101112131415161718191a1b1c1d1e1f")))
                .isEqualTo("000G40R40M30E209185G");
        assertThat(TlsAdvertisement.shortFingerprint(HexFormat.of().parseHex(
                "f0a613ed6eebe40f33ab4c3f17ec84ac3bb76c2f9e1c734a2942c7d6e6d165f4")))
                .isEqualTo("Y2K17VBEXFJ0YCXB9GZH");
        assertThat(TlsAdvertisement.shortFingerprint(HexFormat.of().parseHex("ff".repeat(32))))
                .isEqualTo("Z".repeat(20));
        assertThatThrownBy(() -> TlsAdvertisement.shortFingerprint(new byte[31]))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
