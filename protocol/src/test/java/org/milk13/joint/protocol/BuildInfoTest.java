package org.milk13.joint.protocol;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

/** The build writes its information, and it is what the programs show. */
class BuildInfoTest {

    @Test
    void theBuildWroteItsInformation() {
        BuildInfo info = BuildInfo.current();

        assertThat(info.version()).matches("\\d+\\.\\d+\\.\\d+[a-z]?");
        assertThat(info.build()).matches("\\d+|unknown");
        assertThat(info.commit()).matches("[0-9a-f]{7}\\+?|unknown");
        assertThat(info.date()).matches("\\d{4}-\\d{2}-\\d{2}|unknown");
        assertThat(info.full()).isEqualTo(info.version() + "+" + info.build() + "." + info.commit());
        assertThat(info.toString()).startsWith("Joint " + info.full());
    }
}
