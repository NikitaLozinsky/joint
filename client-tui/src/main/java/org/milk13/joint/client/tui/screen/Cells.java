package org.milk13.joint.client.tui.screen;

import com.googlecode.lanterna.TextCharacter;
import java.text.BreakIterator;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.List;

/**
 * Text measured in terminal cells. A terminal shows most characters in one cell, CJK characters
 * and emoji in two; a "character" here is a grapheme cluster (what the user sees as one sign,
 * for example an emoji with a skin tone). The widths follow Lanterna's screen buffer
 * ({@link TextCharacter#isDoubleWidth()}), because that buffer decides where each cell is drawn.
 *
 * <p>{@link #clean} also makes texts of other users safe for a terminal: a message must not be
 * able to send escape sequences (move the cursor, change colours, set the window title).
 */
final class Cells {

    /** Replaces what cannot be shown (control characters, broken surrogates). */
    static final char REPLACEMENT = '\uFFFD';

    /**
     * Emoji of the Basic Multilingual Plane that terminals draw two cells wide (Unicode
     * "Emoji_Presentation"), but Lanterna counts as one, ranges of code points. {@link #clean}
     * adds the emoji variation selector to them: the pair is one cluster of two characters, which
     * Lanterna counts as two cells, so the screen buffer and the terminal agree.
     */
    private static final int[][] WIDE_EMOJI = {
        {0x231A, 0x231B}, {0x23E9, 0x23EC}, {0x23F0, 0x23F0}, {0x23F3, 0x23F3}, {0x25FD, 0x25FE},
        {0x2614, 0x2615}, {0x2648, 0x2653}, {0x267F, 0x267F}, {0x2693, 0x2693}, {0x26A1, 0x26A1},
        {0x26AA, 0x26AB}, {0x26BD, 0x26BE}, {0x26C4, 0x26C5}, {0x26CE, 0x26CE}, {0x26D4, 0x26D4},
        {0x26EA, 0x26EA}, {0x26F2, 0x26F3}, {0x26F5, 0x26F5}, {0x26FA, 0x26FA}, {0x26FD, 0x26FD},
        {0x2705, 0x2705}, {0x270A, 0x270B}, {0x2728, 0x2728}, {0x274C, 0x274C}, {0x274E, 0x274E},
        {0x2753, 0x2755}, {0x2757, 0x2757}, {0x2795, 0x2797}, {0x27B0, 0x27B0}, {0x27BF, 0x27BF},
        {0x2B1B, 0x2B1C}, {0x2B50, 0x2B50}, {0x2B55, 0x2B55},
    };
    private static final char VARIATION_EMOJI = '\uFE0F';

    private Cells() {
    }

    /**
     * A text as it may be drawn: line breaks are kept, a tab becomes four spaces, control
     * characters become {@link #REPLACEMENT}, invisible formatting characters (bidirectional
     * overrides, zero-width spaces) and accents that do not combine into one letter are left out.
     */
    static String clean(String text) {
        if (text == null || text.isEmpty()) {
            return "";
        }
        String normalized = Normalizer.normalize(text, Normalizer.Form.NFC);
        StringBuilder out = new StringBuilder(normalized.length());
        int i = 0;
        while (i < normalized.length()) {
            int cp = normalized.codePointAt(i);
            i += Character.charCount(cp);
            if (cp == '\n' || cp == 0x2028 || cp == 0x2029) {
                out.append('\n');
            } else if (cp == '\t') {
                out.append("    ");
            } else if (cp == '\r') {
                // "\r\n" from another system: the "\n" follows
                continue;
            } else if (Character.isISOControl(cp) || Character.getType(cp) == Character.SURROGATE) {
                out.append(REPLACEMENT);
            } else if (Character.getType(cp) == Character.FORMAT && cp != 0x200D) {
                // invisible, and some of them reorder the text around them (U+202E)
                continue;
            } else if (cp >= 0x0300 && cp <= 0x036F) {
                // an accent that NFC could not join with its letter: a terminal draws it in the
                // cell of the letter, Lanterna would give the pair two cells
                continue;
            } else {
                out.appendCodePoint(cp);
                boolean selectorFollows = i < normalized.length() && normalized.charAt(i) == VARIATION_EMOJI;
                if (isWideEmoji(cp) && !selectorFollows) {
                    out.append(VARIATION_EMOJI);
                }
            }
        }
        return out.toString();
    }

    /** {@link #clean}, then everything on one line (for names, titles and previews). */
    static String oneLine(String text) {
        return clean(text).replace('\n', ' ');
    }

    /** The grapheme clusters of a text, the same way Lanterna splits it. */
    static List<String> clusters(String text) {
        List<String> clusters = new ArrayList<>(text.length());
        if (text.isEmpty()) {
            return clusters;
        }
        BreakIterator breaks = BreakIterator.getCharacterInstance();
        breaks.setText(text);
        int start = breaks.first();
        for (int end = breaks.next(); end != BreakIterator.DONE; start = end, end = breaks.next()) {
            clusters.add(text.substring(start, end));
        }
        return clusters;
    }

    /** Cells of one cluster: 1 or 2. */
    static int clusterWidth(String cluster) {
        if (cluster.length() == 1 && simple(cluster.charAt(0))) {
            return 1;
        }
        TextCharacter[] characters = TextCharacter.fromString(cluster);
        return characters.length == 1 && characters[0].isDoubleWidth() ? 2 : Math.max(1, characters.length);
    }

    /** Cells of a text on one line. */
    static int width(String text) {
        boolean allSimple = true;
        for (int i = 0; i < text.length() && allSimple; i++) {
            allSimple = simple(text.charAt(i));
        }
        if (allSimple) {
            return text.length();
        }
        int width = 0;
        for (String cluster : clusters(text)) {
            width += clusterWidth(cluster);
        }
        return width;
    }

    /** The beginning of a text that fits into {@code cells} cells, cut without a mark. */
    static String take(String text, int cells) {
        if (cells <= 0) {
            return "";
        }
        if (width(text) <= cells) {
            return text;
        }
        StringBuilder out = new StringBuilder();
        int used = 0;
        for (String cluster : clusters(text)) {
            int w = clusterWidth(cluster);
            if (used + w > cells) {
                break;
            }
            out.append(cluster);
            used += w;
        }
        return out.toString();
    }

    /** A text that fits into {@code cells} cells: cut with "…" if it is longer. */
    static String fit(String text, int cells) {
        if (cells <= 0) {
            return "";
        }
        if (width(text) <= cells) {
            return text;
        }
        return take(text, cells - 1) + "…";
    }

    /** Spaces after a text up to {@code cells} cells (cut if longer). */
    static String padRight(String text, int cells) {
        String fitted = take(text, cells);
        return fitted + " ".repeat(Math.max(0, cells - width(fitted)));
    }

    static String repeat(char c, int times) {
        return times <= 0 ? "" : String.valueOf(c).repeat(times);
    }

    /**
     * Breaks a text into lines of at most {@code cells} cells: at spaces where possible, inside a
     * word only if the word alone is longer than a line. Line breaks of the text are kept; the
     * spaces at a break are dropped. Always returns at least one line.
     */
    static List<String> wrap(String text, int cells) {
        int limit = Math.max(1, cells);
        List<String> lines = new ArrayList<>();
        for (String paragraph : text.split("\n", -1)) {
            wrapParagraph(paragraph, limit, lines);
        }
        return lines;
    }

    private static void wrapParagraph(String paragraph, int limit, List<String> lines) {
        StringBuilder line = new StringBuilder();
        int lineWidth = 0;
        int i = 0;
        boolean any = false;
        while (i < paragraph.length()) {
            boolean spaces = paragraph.charAt(i) == ' ';
            int end = i;
            while (end < paragraph.length() && (paragraph.charAt(end) == ' ') == spaces) {
                end++;
            }
            String token = paragraph.substring(i, end);
            i = end;
            int tokenWidth = width(token);
            if (spaces) {
                if (lineWidth + tokenWidth <= limit) {
                    line.append(token);
                    lineWidth += tokenWidth;
                } else if (lineWidth > 0) {
                    lines.add(stripEnd(line));
                    any = true;
                    line.setLength(0);
                    lineWidth = 0;
                }
                continue;
            }
            if (lineWidth + tokenWidth <= limit) {
                line.append(token);
                lineWidth += tokenWidth;
            } else if (tokenWidth <= limit) {
                if (lineWidth > 0) {
                    lines.add(stripEnd(line));
                    any = true;
                }
                line.setLength(0);
                line.append(token);
                lineWidth = tokenWidth;
            } else {
                // A word longer than a line: fill the line, then whole lines of it.
                for (String cluster : clusters(token)) {
                    int w = clusterWidth(cluster);
                    if (lineWidth + w > limit) {
                        lines.add(stripEnd(line));
                        any = true;
                        line.setLength(0);
                        lineWidth = 0;
                    }
                    line.append(cluster);
                    lineWidth += w;
                }
            }
        }
        if (line.length() > 0 || !any) {
            lines.add(stripEnd(line));
        }
    }

    private static String stripEnd(CharSequence text) {
        int end = text.length();
        while (end > 0 && text.charAt(end - 1) == ' ') {
            end--;
        }
        return text.subSequence(0, end).toString();
    }

    /**
     * Characters that are one cluster and one cell on their own: Latin, Greek, Cyrillic (without
     * its combining marks), punctuation, arrows, box drawing and most symbols. The common case
     * is measured without splitting the text into clusters.
     */
    private static boolean simple(char c) {
        return c < 0x0300 || (c >= 0x0370 && c < 0x0483) || (c >= 0x048A && c < 0x0530)
                || (c >= 0x2010 && c < 0x20D0) || (c >= 0x2100 && c < 0x2C00 && !isWideEmoji(c));
    }

    private static boolean isWideEmoji(int cp) {
        if (cp < 0x231A || cp > 0x2B55) {
            return false;
        }
        for (int[] range : WIDE_EMOJI) {
            if (cp >= range[0] && cp <= range[1]) {
                return true;
            }
        }
        return false;
    }
}
