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
        // Semantic-versioning build metadata: 0.7.1+61.47357e5, .dirty for uncommitted changes.
        assertThat(info.full()).matches("\\d+\\.\\d+\\.\\d+[a-z]?(\\+\\d+\\.[0-9a-f]{7}(\\.dirty)?)?");
        assertThat(info.full()).startsWith(info.known() ? info.version() + "+" + info.build() + "." : info.version());
        assertThat(info.toString()).startsWith("Joint " + info.full());
    }
}
