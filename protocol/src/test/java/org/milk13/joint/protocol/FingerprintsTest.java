package org.milk13.joint.protocol;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import org.junit.jupiter.api.Test;

class FingerprintsTest {
    @Test void contractVectorsAndHumanInput() {
        String first = "000102030405060708090a0b0c0d0e0f101112131415161718191a1b1c1d1e1f";
        assertThat(Fingerprints.display(first)).isEqualTo("000G4-0R40M-30E20-9185G");
        assertThat(Fingerprints.display("f0a613ed6eebe40f33ab4c3f17ec84ac3bb76c2f9e1c734a2942c7d6e6d165f4"))
                .isEqualTo("Y2K17-VBEXF-J0YCX-B9GZH");
        assertThat(Fingerprints.compact("ff".repeat(32))).isEqualTo("Z".repeat(20));
        assertThat(Fingerprints.matches("OOOg4 OR4Om-30e20 9l85g", first)).isTrue();
        assertThat(Fingerprints.matches("000G40R40M30E209I85G", first)).isTrue();
        for (String bad : new String[]{"", "000G40R40M30E209185", "000G40R40M30E209185U",
                "000G40R40M30E209185G0", "000G40R40M30E209185H", "000G40R40M30E209ı85G"}) {
            assertThat(Fingerprints.matches(bad, first)).isFalse();
        }
        assertThatThrownBy(() -> Fingerprints.compact("00".repeat(31) + "GG"))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
