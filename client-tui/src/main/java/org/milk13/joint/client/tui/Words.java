package org.milk13.joint.client.tui;

import java.util.ArrayList;
import java.util.List;

/** Splitting a typed command into words, for the line mode and the full-screen mode. */
public final class Words {

    private Words() {
    }

    /** Splits at spaces; a part in double quotes is one word: {@code /group "Team A" bob}. */
    public static List<String> split(String text) {
        List<String> words = new ArrayList<>();
        StringBuilder word = new StringBuilder();
        boolean quoted = false;
        for (char c : text.toCharArray()) {
            if (c == '"') {
                quoted = !quoted;
            } else if (Character.isWhitespace(c) && !quoted) {
                if (word.length() > 0) {
                    words.add(word.toString());
                    word.setLength(0);
                }
            } else {
                word.append(c);
            }
        }
        if (word.length() > 0) {
            words.add(word.toString());
        }
        return words;
    }
}
