package org.milk13.joint.client.tui.screen;

import com.googlecode.lanterna.SGR;
import com.googlecode.lanterna.TextColor;
import java.util.EnumSet;

/**
 * Colours and attributes of drawn text. Only the 16 colours of the terminal's own palette are
 * used, and the background stays the terminal's background: the client looks like part of the
 * user's terminal theme (light or dark, transparent or not) instead of painting over it.
 */
record Paint(TextColor foreground, TextColor background, EnumSet<SGR> styles) {

    Paint {
        styles = styles.isEmpty() ? EnumSet.noneOf(SGR.class) : EnumSet.copyOf(styles);
    }

    @Override
    public EnumSet<SGR> styles() {
        return styles.isEmpty() ? EnumSet.noneOf(SGR.class) : EnumSet.copyOf(styles);
    }

    static Paint of(TextColor foreground) {
        return new Paint(foreground, TextColor.ANSI.DEFAULT, EnumSet.noneOf(SGR.class));
    }

    Paint bold() {
        return with(SGR.BOLD);
    }

    Paint reverse() {
        return with(SGR.REVERSE);
    }

    Paint with(SGR style) {
        EnumSet<SGR> more = styles();
        more.add(style);
        return new Paint(foreground, background, more);
    }

    // --- the palette ------------------------------------------------------------------------------

    /** Ordinary text. */
    static final Paint TEXT = of(TextColor.ANSI.DEFAULT);
    /** Secondary text: times, previews, borders of what has no focus. */
    static final Paint MUTED = of(TextColor.ANSI.BLACK_BRIGHT);
    /** What has the focus: the border of the active panel, titles, the selected entry. */
    static final Paint ACCENT = of(TextColor.ANSI.MAGENTA);
    /** The user's own messages. */
    static final Paint MINE = of(TextColor.ANSI.BLUE_BRIGHT);
    /** Keys in the hint line. */
    static final Paint KEY = of(TextColor.ANSI.CYAN).bold();
    static final Paint OK = of(TextColor.ANSI.GREEN);
    static final Paint WARNING = of(TextColor.ANSI.YELLOW);
    static final Paint ERROR = of(TextColor.ANSI.RED_BRIGHT);
    /** The unread counter of a chat. */
    static final Paint BADGE = of(TextColor.ANSI.MAGENTA_BRIGHT).bold();

    private static final TextColor[] NAME_COLORS = {
        TextColor.ANSI.CYAN_BRIGHT, TextColor.ANSI.GREEN_BRIGHT, TextColor.ANSI.YELLOW_BRIGHT,
        TextColor.ANSI.MAGENTA_BRIGHT, TextColor.ANSI.BLUE_BRIGHT, TextColor.ANSI.RED,
    };

    /** The colour of a user's name: always the same for the same name, different for most others. */
    static Paint name(String username) {
        int hash = username == null ? 0 : username.toLowerCase().hashCode();
        return of(NAME_COLORS[Math.floorMod(hash, NAME_COLORS.length)]).bold();
    }
}
