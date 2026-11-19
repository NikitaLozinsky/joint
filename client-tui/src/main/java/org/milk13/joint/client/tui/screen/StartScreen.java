package org.milk13.joint.client.tui.screen;

import org.milk13.joint.client.tui.Logo;

/** What the start screens (server choice, login) share: the logo above their card. */
final class StartScreen {

    private StartScreen() {
    }

    /**
     * Draws the logo centered at the top if the screen has room for it and for a card of
     * {@code cardRows} rows below it; returns the first row for the card.
     */
    static int logo(Canvas c, int rows, int cardRows) {
        String[] logo = Logo.wide();
        int logoRows = logo.length + 2;
        if (rows < cardRows + logoRows || c.width() < 50) {
            return Math.max(0, (rows - cardRows) / 2 - 1);
        }
        int width = 0;
        for (String line : logo) {
            width = Math.max(width, line.length());
        }
        int top = Math.max(0, (rows - cardRows - logoRows) / 2);
        int x = Math.max(0, (c.width() - width) / 2);
        for (int i = 0; i < logo.length; i++) {
            // The steam above the cup is drawn quieter than the cup and the word.
            c.text(x, top + i, logo[i], i < 2 ? Paint.MUTED : Paint.ACCENT.bold());
        }
        c.textCentered(0, top + logo.length, c.width(), Logo.TAGLINE, Paint.MUTED);
        return top + logoRows;
    }

    /**
     * The build that is running, in the bottom right corner of a start screen; only when the
     * last row is free (below {@code firstFreeRow}), so that it never covers the card.
     */
    static void version(Canvas c, int rows, int firstFreeRow, String text) {
        String shown = Cells.fit(text, Math.max(0, c.width() - 2));
        if (rows > 0 && firstFreeRow <= rows - 1) {
            c.text(Math.max(0, c.width() - Cells.width(shown) - 1), rows - 1, shown, Paint.MUTED);
        }
    }
}
