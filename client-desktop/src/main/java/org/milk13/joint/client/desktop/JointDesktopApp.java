package org.milk13.joint.client.desktop;

import javafx.application.Application;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.layout.StackPane;
import javafx.stage.Stage;

/** JavaFX desktop client. Skeleton only: the real UI is built in a later step. */
public class JointDesktopApp extends Application {

    @Override
    public void start(Stage stage) {
        Label placeholder = new Label("Joint desktop client: not implemented yet");
        stage.setTitle("Joint");
        stage.setScene(new Scene(new StackPane(placeholder), 480, 320));
        stage.show();
    }
}
