package org.milk13.joint.client.desktop;

import javafx.application.Application;

/**
 * Main class of the desktop client.
 *
 * <p>It is separate from {@link JointDesktopApp} on purpose: when the main class itself extends
 * {@code Application} and JavaFX is on the class path (not the module path), the Java launcher
 * stops with "JavaFX runtime components are missing". Starting through a plain class avoids that.
 */
public final class DesktopLauncher {

    private DesktopLauncher() {
    }

    public static void main(String[] args) {
        Application.launch(JointDesktopApp.class, args);
    }
}
