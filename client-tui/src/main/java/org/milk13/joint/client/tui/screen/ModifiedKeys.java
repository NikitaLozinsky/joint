package org.milk13.joint.client.tui.screen;

import com.googlecode.lanterna.input.CharacterPattern;
import com.googlecode.lanterna.input.KeyDecodingProfile;
import com.googlecode.lanterna.input.KeyStroke;
import com.googlecode.lanterna.input.KeyType;
import java.util.List;

/**
 * Keys with modifiers that a plain terminal cannot tell apart, above all Shift+Enter (a new line
 * in a message) from Enter (send). The client asks the terminal for the kitty keyboard protocol
 * ({@code CSI > 1 u}, "disambiguate"); terminals that know it (kitty, Ghostty, Alacritty,
 * WezTerm, foot, iTerm2) then send such keys as {@code CSI code ; modifiers u}. The xterm form
 * {@code CSI 27 ; modifiers ; code ~} (modifyOtherKeys) is read too. Other terminals ignore the
 * request and send Enter for Shift+Enter; Alt+Enter still gives a new line there.
 *
 * <p>Modifiers are 1 + a bit set: Shift 1, Alt 2, Ctrl 4 (others are ignored).
 */
final class ModifiedKeys implements CharacterPattern {

    /** Turns the protocol on (pushes flags 1) and off again (pops them). */
    static final String ENABLE = "\u001b[>1u";
    static final String DISABLE = "\u001b[<u";

    private static final int LONGEST = 24;

    @Override
    public Matching match(List<Character> seq) {
        int size = seq.size();
        if (seq.get(0) != KeyDecodingProfile.ESC_CODE) {
            return null;
        }
        if (size == 1 || (size == 2 && seq.get(1) == '[')) {
            return Matching.NOT_YET;
        }
        if (seq.get(1) != '[' || size > LONGEST) {
            return null;
        }
        StringBuilder params = new StringBuilder();
        for (int i = 2; i < size; i++) {
            char c = seq.get(i);
            if (Character.isDigit(c) || c == ';' || c == ':') {
                params.append(c);
                continue;
            }
            if (i != size - 1 || params.length() == 0 || !Character.isDigit(params.charAt(0))) {
                return null;
            }
            KeyStroke key = c == 'u' ? kitty(params.toString()) : c == '~' ? xterm(params.toString()) : null;
            return key == null ? null : new Matching(key);
        }
        return Matching.NOT_YET;
    }

    /** {@code code[:alternates][;modifiers[:event]]}. */
    private static KeyStroke kitty(String params) {
        String[] parts = params.split(";", -1);
        Integer code = first(parts[0]);
        Integer modifiers = parts.length > 1 ? first(parts[1]) : Integer.valueOf(1);
        return code == null || modifiers == null ? null : key(code, modifiers);
    }

    /** {@code 27;modifiers;code}; any other {@code CSI ... ~} is not ours (F5 is {@code CSI 15~}). */
    private static KeyStroke xterm(String params) {
        String[] parts = params.split(";", -1);
        if (parts.length != 3 || !parts[0].equals("27")) {
            return null;
        }
        Integer modifiers = first(parts[1]);
        Integer code = first(parts[2]);
        return code == null || modifiers == null ? null : key(code, modifiers);
    }

    private static Integer first(String field) {
        String number = field.split(":", -1)[0];
        if (number.isEmpty() || number.length() > 7) {
            return null;
        }
        return Integer.valueOf(number);
    }

    private static KeyStroke key(int code, int modifiers) {
        int bits = Math.max(0, modifiers - 1);
        boolean shift = (bits & 1) != 0;
        boolean alt = (bits & 2) != 0;
        boolean ctrl = (bits & 4) != 0;
        return switch (code) {
            case 13 -> new KeyStroke(KeyType.Enter, ctrl, alt, shift);
            case 9 -> shift ? new KeyStroke(KeyType.ReverseTab, ctrl, alt) : new KeyStroke(KeyType.Tab, ctrl, alt);
            case 27 -> new KeyStroke(KeyType.Escape, ctrl, alt, shift);
            case 8, 127 -> new KeyStroke(KeyType.Backspace, ctrl, alt, shift);
            default -> {
                // Function keys of the protocol (keypad, media) live in the private use area.
                if (code < 32 || (code >= 0xE000 && code <= 0xF8FF) || !Character.isValidCodePoint(code)
                        || Character.isSupplementaryCodePoint(code)) {
                    yield new KeyStroke(KeyType.Unknown);
                }
                yield new KeyStroke((char) code, ctrl, alt, shift);
            }
        };
    }

}
