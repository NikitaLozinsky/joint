package org.milk13.joint.client.tui;

/**
 * The Joint logo for terminals: plain 7-bit ASCII (no box-drawing or Unicode characters), so
 * it looks the same in every terminal, font and encoding. The cup with the steam is the Joint
 * icon; the word is drawn with the usual "figlet" letter shapes.
 */
public final class Logo {

    /** 33 columns wide: fits narrow terminals. */
    public static final String WORD = """
                 _   ___   ___  _   _  _____
                | | / _ \\ |_ _|| \\ | ||_   _|
             _  | || | | | | | |  \\| |  | |
            | |_| || |_| | | | | |\\  |  | |
             \\___/  \\___/ |___||_| \\_|  |_|""";

    /** 13 columns wide; shown to the left of the word when there is room. */
    public static final String CUP = """
               ( (
                ) )
             .-------.
             | </>   |)
              \\     /
            ---'---'---""";

    public static final String TAGLINE = "Java On-premise Integrated Network Toolkit";

    /** Word and tagline, for line-by-line output. */
    public static final String PLAIN = WORD + "\n  " + TAGLINE + "\n";

    private Logo() {
    }

    /** The cup (6 lines) next to the word (5 lines), for screens at least 50 columns wide. */
    public static String[] wide() {
        String[] cup = CUP.split("\n");
        String[] word = WORD.split("\n");
        String[] lines = new String[cup.length];
        for (int i = 0; i < cup.length; i++) {
            String right = i == 0 ? "" : word[i - 1];
            lines[i] = (String.format("%-14s", cup[i]) + right).stripTrailing();
        }
        return lines;
    }
}
