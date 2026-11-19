package org.milk13.joint.client.tui.screen;

import static org.assertj.core.api.Assertions.assertThat;

import com.googlecode.lanterna.input.CharacterPattern.Matching;
import com.googlecode.lanterna.input.InputDecoder;
import com.googlecode.lanterna.input.KeyStroke;
import com.googlecode.lanterna.input.KeyType;
import com.googlecode.lanterna.input.DefaultKeyDecodingProfile;
import java.io.StringReader;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Shift+Enter and other modified keys as terminals with the kitty keyboard protocol send them. */
class ModifiedKeysTest {

    private static final String CSI = "\u001b[";

    private final ModifiedKeys pattern = new ModifiedKeys();

    @Test
    void shiftEnterIsEnterWithShift() {
        KeyStroke key = full(CSI + "13;2u");

        assertThat(key.getKeyType()).isEqualTo(KeyType.Enter);
        assertThat(key.isShiftDown()).isTrue();
        assertThat(key.isCtrlDown() || key.isAltDown()).isFalse();
    }

    @Test
    void theXtermFormOfShiftEnterToo() {
        KeyStroke key = full(CSI + "27;2;13~");

        assertThat(key.getKeyType()).isEqualTo(KeyType.Enter);
        assertThat(key.isShiftDown()).isTrue();
    }

    @Test
    void ctrlLettersAndOtherKeysKeepWorkingWithTheProtocolOn() {
        KeyStroke ctrlN = full(CSI + "110;5u");
        assertThat(ctrlN.getCharacter()).isEqualTo('n');
        assertThat(ctrlN.isCtrlDown()).isTrue();

        // The Russian layout: the terminal reports the letter of the layout (Ctrl+Т).
        KeyStroke ctrlT = full(CSI + "1090;5u");
        assertThat(Keys.ctrl(ctrlT, 'n')).isTrue();

        assertThat(full(CSI + "27u").getKeyType()).isEqualTo(KeyType.Escape);
        assertThat(full(CSI + "9;2u").getKeyType()).isEqualTo(KeyType.ReverseTab);
        assertThat(full(CSI + "127;5u").getKeyType()).isEqualTo(KeyType.Backspace);
        KeyStroke altEnter = full(CSI + "13;3u");
        assertThat(altEnter.getKeyType()).isEqualTo(KeyType.Enter);
        assertThat(altEnter.isAltDown()).isTrue();
        assertThat(full(CSI + "57428u").getKeyType()).as("media play, private use").isEqualTo(KeyType.Unknown);
    }

    @Test
    void altEnterAsTerminalsWithoutTheProtocolSendIt() {
        // ESC CR, which the tty turns into ESC LF; Lanterna alone takes it for Ctrl+Alt+J.
        for (String sequence : new String[] {"\u001b\r", "\u001b\n"}) {
            KeyStroke key = full(sequence);
            assertThat(key.getKeyType()).isEqualTo(KeyType.Enter);
            assertThat(key.isAltDown()).isTrue();
        }
    }

    @Test
    void keypadKeysAreTheKeysTheyStandFor() {
        assertThat(full(CSI + "57414u").getKeyType()).as("KP_Enter").isEqualTo(KeyType.Enter);
        assertThat(full(CSI + "57414;129u").getKeyType()).as("KP_Enter with Num Lock").isEqualTo(KeyType.Enter);
        assertThat(full(CSI + "57399u").getCharacter()).as("KP_0").isEqualTo('0');
        assertThat(full(CSI + "57413u").getCharacter()).as("KP_Add").isEqualTo('+');
        assertThat(full(CSI + "57415u").getCharacter()).as("KP_Equal").isEqualTo('=');
        assertThat(full(CSI + "57419u").getKeyType()).as("KP_Up").isEqualTo(KeyType.ArrowUp);
        assertThat(full(CSI + "57426u").getKeyType()).as("KP_Delete").isEqualTo(KeyType.Delete);
    }

    @Test
    void keysOfOtherProgramsAndBrokenCodesAreIgnored() {
        assertThat(full(CSI + "97;9u").getKeyType()).as("Super+A").isEqualTo(KeyType.Unknown);
        assertThat(full(CSI + "55296u").getKeyType()).as("half of a surrogate pair").isEqualTo(KeyType.Unknown);
        assertThat(full(CSI + "57441u").getKeyType()).as("left Shift alone").isEqualTo(KeyType.Unknown);
        assertThat(full(CSI + "91;5u").getKeyType()).as("Ctrl+[").isEqualTo(KeyType.Escape);
        KeyStroke capsLock = full(CSI + "110;69u");
        assertThat(capsLock.isCtrlDown()).as("Ctrl+N with Caps Lock").isTrue();
        assertThat(capsLock.getCharacter()).isEqualTo('n');
    }

    @Test
    void waitsForTheEndAndLeavesOtherSequencesAlone() {
        assertThat(pattern.match(chars("\u001b"))).isSameAs(Matching.NOT_YET);
        assertThat(pattern.match(chars(CSI))).isSameAs(Matching.NOT_YET);
        assertThat(pattern.match(chars(CSI + "13;2"))).isSameAs(Matching.NOT_YET);
        assertThat(pattern.match(chars(CSI + "15~"))).as("F5").isNull();
        assertThat(pattern.match(chars(CSI + "A"))).as("arrow up").isNull();
        assertThat(pattern.match(chars(CSI + "1;5A"))).as("Ctrl+Up").isNull();
        assertThat(pattern.match(chars("a"))).isNull();
    }

    @Test
    void lanternaDecodesAWholeInputWithIt() throws Exception {
        // A real terminal turns Enter (CR) into LF (icrnl); the decoder alone does not.
        InputDecoder decoder = new InputDecoder(new StringReader("ab" + CSI + "13;2u" + "c\n" + CSI + "1;5A" + "\u001b\n"));
        decoder.addProfile(new DefaultKeyDecodingProfile());
        decoder.addProfile(() -> List.of(new ModifiedKeys()));

        List<KeyStroke> keys = new ArrayList<>();
        for (KeyStroke key = decoder.getNextCharacter(false); key != null; key = decoder.getNextCharacter(false)) {
            keys.add(key);
            if (key.getKeyType() == KeyType.EOF) {
                break;
            }
        }

        assertThat(keys).extracting(KeyStroke::getKeyType).startsWith(KeyType.Character, KeyType.Character,
                KeyType.Enter, KeyType.Character, KeyType.Enter, KeyType.ArrowUp);
        assertThat(keys.get(2).isShiftDown()).as("Shift+Enter").isTrue();
        assertThat(keys.get(4).isShiftDown()).as("plain Enter").isFalse();
        assertThat(keys.get(5).isCtrlDown()).as("Ctrl+Up").isTrue();
        assertThat(keys.get(6).getKeyType()).as("Alt+Enter, not Ctrl+Alt+J").isEqualTo(KeyType.Enter);
        assertThat(keys.get(6).isAltDown()).isTrue();
    }

    private KeyStroke full(String sequence) {
        Matching matching = pattern.match(chars(sequence));
        assertThat(matching).as(sequence).isNotNull();
        assertThat(matching.fullMatch).as(sequence).isNotNull();
        return matching.fullMatch;
    }

    private static List<Character> chars(String s) {
        List<Character> list = new ArrayList<>();
        for (char c : s.toCharArray()) {
            list.add(c);
        }
        return list;
    }
}
