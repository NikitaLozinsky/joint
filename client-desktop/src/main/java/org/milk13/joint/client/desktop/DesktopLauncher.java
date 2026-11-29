package org.milk13.joint.client.desktop;

import java.util.List;
import javafx.application.Application;
import org.milk13.joint.protocol.BuildInfo;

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
        if (List.of(args).contains("--version")) {
            System.out.println(BuildInfo.current());
            return;
        }
        Application.launch(JointDesktopApp.class, args);
    }
}
