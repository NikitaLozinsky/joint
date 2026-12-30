package org.milk13.joint.client.desktop;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.FormatStyle;
import java.util.Locale;
import java.util.Objects;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.layout.StackPane;
import javafx.scene.shape.SVGPath;
import javafx.scene.text.Text;
import javafx.scene.text.TextFlow;
import org.milk13.joint.client.core.transport.Transport;
import org.milk13.joint.client.jvm.ClientStore;
import org.milk13.joint.client.texts.Messages;
import org.milk13.joint.protocol.BuildInfo;
import org.milk13.joint.protocol.ChatKinds;
import org.milk13.joint.protocol.api.ChatSummary;

/**
 * What every screen of the desktop client needs: the texts in the chosen language, the saved
 * settings, the network, and small building blocks (icons, avatars, time formats).
 */
public final class Ui {

    /** Window title: the name and the version, so that the running build is visible. */
    public static final String TITLE = "Joint " + BuildInfo.current().version();

    public static final String DARK = "dark";
    private static boolean FONTS_LOADED;
    public static final String LIGHT = "light";

    // Simple vector icons on a 24 x 24 grid (shapes after the Material icons).
    public static final String ICON_CHAT = "M3 3h18v14H7l-4 4V3zm2 2v11l1-1h13V5H5z";
    public static final String ICON_BOARDS = "M3 3h18v18H3V3zm2 2v14h4V5H5zm6 0v14h3V5h-3zm5 0v14h3V5h-3z";
    public static final String ICON_PLUS = "M11 5h2v6h6v2h-6v6h-2v-6H5v-2h6z";
    public static final String ICON_CLOSE = "M6.4 5 5 6.4 10.6 12 5 17.6 6.4 19 12 13.4 17.6 19 19 17.6 13.4 12 19 6.4 17.6 5 12 10.6z";
    public static final String ICON_BACK = "M20 11H7.8l5.6-5.6L12 4l-8 8 8 8 1.4-1.4L7.8 13H20z";
    public static final String ICON_SEND = "M2 21l21-9L2 3v7l15 2-15 2z";
    public static final String ICON_PERSON = "M12 12a4 4 0 1 0 0-8 4 4 0 0 0 0 8zm0 2c-2.7 0-8 1.3-8 4v2h16v-2c0-2.7-5.3-4-8-4z";
    public static final String ICON_GROUP = "M16 11a3 3 0 1 0 0-6 3 3 0 0 0 0 6zm-8 0a3 3 0 1 0 0-6 3 3 0 0 0 0 6zm0 2c-2.3 0-7 1.2-7 3.5V19h14v-2.5"
            + "C15 14.2 10.3 13 8 13zm8 0c-.3 0-.6 0-1 .1 1.2.8 2 2 2 3.4V19h6v-2.5c0-2.3-4.7-3.5-7-3.5z";
    public static final String ICON_SETTINGS = "M3 17v2h6v-2H3zM3 5v2h10V5H3zm10 16v-2h8v-2h-8v-2h-2v6h2zM7 9v2H3v2h4v2h2V9H7zm14 4v-2H11v2h10z"
            + "m-6-4h2V7h4V5h-4V3h-2v6z";
    public static final String ICON_ADMIN = "M12 1L3 5v6c0 5.55 3.84 10.74 9 12 5.16-1.26 9-6.45 9-12V5l-9-4zm0 10.99h7"
            + "c-.53 4.12-3.28 7.79-7 8.94V12H5V6.3l7-3.11v8.8z";
    public static final String ICON_LOADING = "M17.65 6.35A7.96 7.96 0 0 0 12 4a8 8 0 1 0 7.75 10h-2.08A6 6 0 1 1 12 6"
            + "c1.66 0 3.14.69 4.22 1.78L13 11h7V4l-2.35 2.35z";
    public static final String ICON_OFFLINE = "M23.64 7c-.45-.34-4.93-4-11.64-4-1.5 0-2.89.19-4.15.48L18.18 13.8 23.64 7z"
            + "M3.27 2L2 3.27l2.06 2.06C1.91 6.76.95 7.59.36 8l11.63 14.49.01.01.01-.01 3.9-4.86 3.32 3.32L20.5 19.7 3.27 2z";
    public static final String ICON_ERROR = "M12 2C6.48 2 2 6.48 2 12s4.48 10 10 10 10-4.48 10-10S17.52 2 12 2z"
            + "m1 15h-2v-2h2v2zm0-4h-2V7h2v6z";

    /** Background colours of avatars; a name always gets the same one. */
    private static final String[] AVATAR_COLOURS = {
            "#7C3AED", "#6D28D9", "#A21CAF", "#BE185D", "#C2410C", "#A16207", "#15803D", "#0F766E", "#1D4ED8", "#4338CA"};

    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm");
    private static final DateTimeFormatter SHORT_DAY = DateTimeFormatter.ofPattern("dd.MM");

    final ClientStore store;
    public final Transport transport;
    final Background background;
    final org.milk13.joint.client.core.DiscoverySearch discovery;
    private Messages messages;

    Ui(ClientStore store, Transport transport, Background background, org.milk13.joint.client.core.DiscoverySearch discovery) {
        this.store = store;
        this.transport = transport;
        this.background = background;
        this.discovery = discovery;
        this.messages = Messages.forChoice(store.settings().language());
    }

    // --- language and theme --------------------------------------------------------------------

    public Messages messages() {
        return messages;
    }

    /** The text for a key in the current language. */
    public String t(String key, Object... arguments) {
        return messages.get(key, arguments);
    }

    /** @param choice {@code "system"}, {@code "en"} or {@code "ru"}; saved for the next start */
    void setLanguage(String choice) {
        store.saveSettings(store.settings().withLanguage(choice));
        messages = Messages.forChoice(choice);
    }

    public boolean isDark() {
        return DARK.equals(store.settings().theme());
    }

    /** The user asked for less animation (settings); transitions are then skipped. */
    public boolean lessMotion() {
        return store.settings().lessMotion();
    }

    public void setLessMotion(boolean less) {
        store.saveSettings(store.settings().withLessMotion(less));
    }

    public void setDark(boolean dark, Scene scene) {
        store.saveSettings(store.settings().withTheme(dark ? DARK : LIGHT));
        applyTheme(scene);
    }

    void applyTheme(Scene scene) {
        if (!FONTS_LOADED) {
            for (String file : new String[] {"JetBrainsMono-Regular.ttf", "JetBrainsMono-SemiBold.ttf", "JetBrainsMono-Bold.ttf"}) {
                javafx.scene.text.Font.loadFont(Objects.requireNonNull(Ui.class.getResource("fonts/" + file)).toExternalForm(), 14);
            }
            FONTS_LOADED = true;
        }
        String stylesheet = Objects.requireNonNull(Ui.class.getResource("joint.css")).toExternalForm();
        if (!scene.getStylesheets().contains(stylesheet)) {
            scene.getStylesheets().add(stylesheet);
        }
        scene.getRoot().getStyleClass().remove(DARK);
        if (isDark()) {
            scene.getRoot().getStyleClass().add(DARK);
        }
    }

    // --- building blocks -------------------------------------------------------------------------

    /** A vector icon; its colour comes from the style sheet (class {@code icon}). */
    public static Node icon(String path, double size) {
        SVGPath shape = new SVGPath();
        shape.setContent(path);
        shape.getStyleClass().add("icon");
        shape.setScaleX(size / 24);
        shape.setScaleY(size / 24);
        StackPane box = new StackPane(shape);
        box.setMinSize(size, size);
        box.setPrefSize(size, size);
        box.setMaxSize(size, size);
        return box;
    }

    /** A round badge with the first letter of a name (or # for the general chat). */
    public static StackPane avatar(String name, boolean general, double size) {
        String shown = name == null || name.isBlank() ? "?" : name.strip();
        Label letter = new Label(general ? "#" : shown.substring(0, shown.offsetByCodePoints(0, 1)).toUpperCase());
        letter.getStyleClass().add("avatar-letter");
        letter.setStyle("-fx-font-size: " + Math.round(size * 0.42) + "px;");
        StackPane circle = new StackPane(letter);
        circle.getStyleClass().add("avatar");
        circle.setStyle("-fx-background-color: " + AVATAR_COLOURS[Math.floorMod(shown.toLowerCase().hashCode(), AVATAR_COLOURS.length)] + ";");
        circle.setMinSize(size, size);
        circle.setPrefSize(size, size);
        circle.setMaxSize(size, size);
        circle.setAlignment(Pos.CENTER);
        return circle;
    }

    public static StackPane avatar(ChatSummary chat, double size) {
        return avatar(chat.title(), ChatKinds.GENERAL.equals(chat.kind()), size);
    }

    /** The colour of a user's name above their messages: the colour of their avatar. */
    public static String nameColour(String name) {
        return AVATAR_COLOURS[Math.floorMod(name.toLowerCase().hashCode(), AVATAR_COLOURS.length)];
    }

    /** A screen or sheet title after jrnl: the last word is painted with the accent gradient. */
    public static TextFlow screenTitle(String text) {
        int space = text.lastIndexOf(' ');
        Text start = new Text(text.substring(0, space + 1));
        Text accent = new Text(text.substring(space + 1));
        start.getStyleClass().add("title-text");
        accent.getStyleClass().addAll("title-text", "title-accent");
        return new TextFlow(start, accent); // wraps in a narrow window, like a label would
    }

    /** A caption above a field or a group, in small capitals as in jrnl (CSS cannot change case). */
    public static Label caption(String text) {
        Label label = new Label(text.toUpperCase(Locale.ROOT));
        label.getStyleClass().add("caption");
        return label;
    }

    /** How a chat is called in the list and in the heading. */
    public static String title(ChatSummary chat) {
        return ChatKinds.GENERAL.equals(chat.kind()) ? "#" + chat.title() : chat.title();
    }

    public static String time(Instant instant) {
        return TIME.format(instant.atZone(ZoneId.systemDefault()));
    }

    /** For the chat list: the time for today's messages, otherwise the day. */
    public static String timeOrDay(Instant instant) {
        ZonedDateTime local = instant.atZone(ZoneId.systemDefault());
        return (local.toLocalDate().equals(LocalDate.now()) ? TIME : SHORT_DAY).format(local);
    }

    /** For the separator between days in a conversation: "Today", "Yesterday" or the date. */
    public String day(LocalDate day) {
        LocalDate today = LocalDate.now();
        if (day.equals(today)) {
            return t("chat.today");
        }
        if (day.equals(today.minusDays(1))) {
            return t("chat.yesterday");
        }
        return DateTimeFormatter.ofLocalizedDate(FormatStyle.LONG).withLocale(messages.locale()).format(day);
    }
}
