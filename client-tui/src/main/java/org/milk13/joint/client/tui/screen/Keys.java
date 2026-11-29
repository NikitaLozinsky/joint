package org.milk13.joint.client.tui.screen;

import com.googlecode.lanterna.input.KeyStroke;
import com.googlecode.lanterna.input.KeyType;

/** Recognizing keys, also with the Russian keyboard layout active. */
final class Keys {

    /** The Latin letters of a QWERTY keyboard and the Cyrillic letters (ЙЦУКЕН) on the same keys. */
    private static final String LATIN = "qwertyuiopasdfghjklzxcvbnm";
    private static final String CYRILLIC = "йцукенгшщзфывапролдячсмить";

    private Keys() {
    }

    /**
     * Ctrl and a letter key, for example {@code ctrl(key, 'n')} for Ctrl+N. A terminal that
     * reports the letter of the active layout (Ctrl+Т with the Russian layout) counts too.
     */
    static boolean ctrl(KeyStroke key, char latin) {
        if (key.getKeyType() != KeyType.Character || !key.isCtrlDown() || key.isAltDown()) {
            return false;
        }
        char c = Character.toLowerCase(key.getCharacter());
        int index = LATIN.indexOf(latin);
        return c == latin || (index >= 0 && c == CYRILLIC.charAt(index));
    }

    /** A character to type: no Ctrl, no Alt. */
    static boolean typed(KeyStroke key) {
        return key.getKeyType() == KeyType.Character && !key.isCtrlDown() && !key.isAltDown()
                && key.getCharacter() != null && !Character.isISOControl(key.getCharacter());
    }

    /** A key without Ctrl and Alt (Shift is part of the key type, for example Shift+Tab). */
    static boolean plain(KeyStroke key, KeyType type) {
        return key.getKeyType() == type && !key.isCtrlDown() && !key.isAltDown();
    }

    /** A key with Ctrl or Alt held, for example Ctrl+Up. */
    static boolean modified(KeyStroke key, KeyType type) {
        return key.getKeyType() == type && (key.isCtrlDown() || key.isAltDown());
    }
}
