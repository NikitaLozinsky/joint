package org.milk13.joint.protocol;

import static org.assertj.core.api.Assertions.assertThat;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import org.junit.jupiter.api.Test;

class BeaconCodecTest {
    private static final String ID = "05b1bfb8-1e99-43ba-84d3-38222b5e0ca1";
    private static final String N = "0123456789abcdef";

    @Test void probeAndReplyRoundTripAndMatchNonceAndIdentity() {
        byte[] probe = BeaconCodec.probe(N, ID);
        assertThat(BeaconCodec.readProbe(probe, probe.length)).isEqualTo(new BeaconCodec.Probe(N, ID));
        byte[] reply = BeaconCodec.reply(new BeaconCodec.Reply(N, ID, "Lab", 3210, false, null, 3, "1.0", "open"));
        assertThat(BeaconCodec.readReply(reply, reply.length, N, ID).port()).isEqualTo(3210);
        assertThat(BeaconCodec.readReply(reply, reply.length, "1111111111111111", ID)).isNull();
        assertThat(BeaconCodec.readReply(reply, reply.length, N, "05b1bfb8-1e99-43ba-84d3-38222b5e0ca2")).isNull();
    }

    @Test void garbageOversizeWrongTypesAndInvalidUtf8AreSilent() {
        for (String value : new String[] {"", "JOINT2 {}", "JOINT1 []", "JOINT1 {}", "JOINT1 {", 
                "JOINT1 {\"t\":\"probe\",\"n\":123}", "JOINT1 {\"t\":\"probe\",\"n\":\"0123456789abcdef\",\"id\":null}",
                "JOINT1 {\"t\":\"probe\",\"n\":\"0123456789abcdef\"} {}"}) {
            byte[] data = value.getBytes(StandardCharsets.UTF_8);
            assertThat(BeaconCodec.readProbe(data, data.length)).as(value).isNull();
        }
        byte[] probe = BeaconCodec.probe(N, null);
        assertThat(BeaconCodec.readProbe(Arrays.copyOf(probe, 513), 513)).isNull();
        byte[] malformed = "JOINT1 {\"t\":\"probe\",\"n\":\"0123456789abcdef\",\"x\":\"?\"}".getBytes(StandardCharsets.UTF_8);
        malformed[malformed.length - 3] = (byte) 0xff;
        assertThat(BeaconCodec.readProbe(malformed, malformed.length)).isNull();
        String valid = new String(BeaconCodec.reply(new BeaconCodec.Reply(N, ID, "Lab", 3210, false, null, 3, "1", "open")), StandardCharsets.UTF_8);
        for (String invalid : new String[] {valid.replace("3210", "0"), valid.replace("3210", "65536"),
                valid.replace("3210", "4294970506"), valid.replace("3210", "\"3210\""), valid.replace("false", "true"),
                valid.replace("\"open\"", "null"), valid.replace("\"here\"", "\"probe\"")}) {
            byte[] bytes = invalid.getBytes(StandardCharsets.UTF_8);
            assertThat(BeaconCodec.readReply(bytes, bytes.length, N, null)).as(invalid).isNull();
        }
        byte[] reply = Arrays.copyOf(valid.getBytes(StandardCharsets.UTF_8), 1025);
        assertThat(BeaconCodec.readReply(reply, reply.length, N, null)).isNull();
    }

    @Test void namesCannotInjectControlsOrInvisibleFormattingAndAreBounded() {
        assertThat(BeaconCodec.cleanName("\u001b[31mLab\n\r\t\u202e\u200b\u034f\ufe0f\ue000" )).isEqualTo("[31mLab");
        assertThat(BeaconCodec.cleanName("я😀".repeat(80)).codePointCount(0, BeaconCodec.cleanName("я😀".repeat(80)).length())).isEqualTo(64);
    }
}
