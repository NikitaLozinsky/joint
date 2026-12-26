package org.milk13.joint.client.desktop;

import java.net.URL;
import java.util.Objects;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.StackPane;

/**
 * Artwork of the desktop client, from the {@code branding} directory of the project: the icon
 * (a rounded tile, 256 px) and the logo with a transparent background (512 px). Both are
 * derived from the original files {@code joint-icon.png} and {@code joint-logo.jpg}.
 */
public final class Branding {

    private static final Image ICON = load("/joint-icon-256.png");
    private static final Image LOGO = load("/joint-logo-512.png");

    private Branding() { }

    static Image icon() {
        return ICON;
    }

    /**
     * The logo, on a tile that is invisible in the light theme and light in the dark theme
     * (the dark letters of the logo would not be readable on a dark background).
     */
    public static StackPane logoView(double size) {
        ImageView view = new ImageView(LOGO);
        view.setId("jointLogo");
        view.setFitWidth(size);
        view.setFitHeight(size);
        view.setPreserveRatio(true);
        view.setSmooth(true);
        StackPane tile = new StackPane(view);
        tile.getStyleClass().add("logo-tile");
        tile.setMaxSize(StackPane.USE_PREF_SIZE, StackPane.USE_PREF_SIZE);
        return tile;
    }

    private static Image load(String name) {
        URL resource = Objects.requireNonNull(Branding.class.getResource(name), "Missing artwork: " + name);
        return new Image(resource.toExternalForm());
    }
}
