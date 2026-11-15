package org.milk13.joint.client.desktop;

import java.net.URL;
import java.util.Objects;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;

/** Artwork shared by the desktop window and its entry screens. */
final class Branding {

    private static final Image ICON = load("/joint-icon-256.png");
    private static final Image LOGO = load("/joint-logo.jpg");

    private Branding() { }

    static Image icon() {
        return ICON;
    }

    static ImageView logoView(double size) {
        ImageView view = new ImageView(LOGO);
        view.setId("jointLogo");
        view.setFitWidth(size);
        view.setFitHeight(size);
        view.setPreserveRatio(true);
        return view;
    }

    private static Image load(String name) {
        URL resource = Objects.requireNonNull(Branding.class.getResource(name), "Missing artwork: " + name);
        return new Image(resource.toExternalForm());
    }
}
