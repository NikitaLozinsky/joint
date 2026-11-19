package org.milk13.joint.client.tui.screen;

import com.googlecode.lanterna.input.CharacterPattern;
import com.googlecode.lanterna.input.KeyDecodingProfile;
import com.googlecode.lanterna.input.KeyStroke;
import com.googlecode.lanterna.input.KeyType;
import java.util.List;

/**
 * Keys with modifiers that a plain terminal cannot tell apart, above all Shift+Enter (a new line
 * in a message) from Enter (send). The client asks the terminal for the kitty keyboard protocol
 * ({@code CSI > 1 u}, "disambiguate") and for xterm's modifyOtherKeys level 1
 * ({@code CSI > 4 ; 1 m}). Terminals with the kitty protocol (kitty, Ghostty, Alacritty, foot,
 * iTerm2; WezTerm with {@code enable_kitty_keyboard}) then send such keys as
 * {@code CSI code ; modifiers u}; xterm and tmux ({@code extended-keys}) send
 * {@code CSI 27 ; modifiers ; code ~}. Other terminals send Enter for Shift+Enter; Alt+Enter
 * ({@code ESC CR}, read here, since Lanterna takes it for Ctrl+Alt+J) gives a new line there.
 *
 * <p>Modifiers are 1 + a bit set: Shift 1, Alt 2, Ctrl 4; a key with Super, Hyper or Meta
 * (8, 16, 32) is not a key of this program and is ignored. Caps Lock and Num Lock (64, 128) do
 * not matter.
 */
final class ModifiedKeys implements CharacterPattern {

    /** Turns the protocol on (pushes flags 1) and off again (pops them). */
    static final String ENABLE = "\u001b[>1u\u001b[>4;1m";
    static final String DISABLE = "\u001b[<u\u001b[>4m";

    /** Keypad keys of the kitty protocol, 57399 (KP_0) to 57413 (KP_ADD): their characters. */
    private static final String KEYPAD = "0123456789./*-+";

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
        if (size == 2 && (seq.get(1) == '\r' || seq.get(1) == '\n')) {
            return new Matching(new KeyStroke(KeyType.Enter, false, true));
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
        if ((bits & (8 | 16 | 32)) != 0) {
            return new KeyStroke(KeyType.Unknown);
        }
        if (code >= 57399 && code < 57399 + KEYPAD.length()) {
            return new KeyStroke(KEYPAD.charAt(code - 57399), ctrl, alt, shift);
        }
        KeyType keypad = switch (code) {
            case 57414 -> KeyType.Enter;
            case 57415, 57416 -> KeyType.Character;
            case 57417 -> KeyType.ArrowLeft;
            case 57418 -> KeyType.ArrowRight;
            case 57419 -> KeyType.ArrowUp;
            case 57420 -> KeyType.ArrowDown;
            case 57421 -> KeyType.PageUp;
            case 57422 -> KeyType.PageDown;
            case 57423 -> KeyType.Home;
            case 57424 -> KeyType.End;
            case 57425 -> KeyType.Insert;
            case 57426 -> KeyType.Delete;
            default -> null;
        };
        if (keypad == KeyType.Character) {
            return new KeyStroke(code == 57415 ? '=' : ',', ctrl, alt, shift);
        }
        if (keypad != null) {
            return new KeyStroke(keypad, ctrl, alt, shift);
        }
        return switch (code) {
            case 13 -> new KeyStroke(KeyType.Enter, ctrl, alt, shift);
            case 9 -> shift ? new KeyStroke(KeyType.ReverseTab, ctrl, alt) : new KeyStroke(KeyType.Tab, ctrl, alt);
            case 27 -> new KeyStroke(KeyType.Escape, ctrl, alt, shift);
            case 8, 127 -> new KeyStroke(KeyType.Backspace, ctrl, alt, shift);
            default -> {
                if (code == '[' && ctrl && !alt) {
                    // Ctrl+[ is Esc in every terminal.
                    yield new KeyStroke(KeyType.Escape);
                }
                // Other function keys of the protocol (media, modifiers) live in the private use
                // area; halves of surrogate pairs and characters beyond the BMP are not keys here.
                if (code < 32 || (code >= 0xD800 && code <= 0xDFFF) || (code >= 0xE000 && code <= 0xF8FF)
                        || !Character.isValidCodePoint(code) || Character.isSupplementaryCodePoint(code)) {
                    yield new KeyStroke(KeyType.Unknown);
                }
                yield new KeyStroke((char) code, ctrl, alt, shift);
            }
        };
    }

}
