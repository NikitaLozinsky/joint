package org.milk13.joint.client.desktop.boards;

import java.io.IOException;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import javafx.application.Platform;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import org.milk13.joint.client.desktop.StateView;
import org.milk13.joint.client.desktop.Ui;
import org.milk13.joint.client.desktop.shell.MainView;
import org.milk13.joint.protocol.ProtocolConstants;
import org.milk13.joint.protocol.api.BoardColumn;
import org.milk13.joint.protocol.api.BoardPatch;
import org.milk13.joint.protocol.api.CreateColumnRequest;
import org.milk13.joint.protocol.api.UpdateColumnRequest;

/** Overlay dialog to create or edit a board column (title and 'done' flag). */
final class ColumnSheet extends VBox {

    private final MainView main;
    private final Ui ui;
    private final long boardId;
    private final BoardColumn editing;
    private final TextField nameField = new TextField();
    private final CheckBox doneCheck = new CheckBox();
    private final Label error = new Label();

    static ColumnSheet create(MainView main, long boardId) {
        return new ColumnSheet(main, boardId, null);
    }

    static ColumnSheet edit(MainView main, BoardColumn column) {
        return new ColumnSheet(main, column.boardId(), column);
    }

    private ColumnSheet(MainView main, long boardId, BoardColumn editing) {
        this.main = main;
        this.ui = main.ui();
        this.boardId = boardId;
        this.editing = editing;

        setId("columnSheet");
        getStyleClass().add("overlay-sheet");
        setSpacing(12);
        setMaxWidth(420);
        setMaxHeight(USE_PREF_SIZE);

        getChildren().add(Ui.screenTitle(ui.t(editing == null ? "board.column.newTitle" : "board.column.editTitle")));

        nameField.setId("columnNameInput");
        if (editing != null) {
            nameField.setText(editing.title());
        }
        nameField.textProperty().addListener((obs, before, now) -> StateView.showInline(error, null, null));

        doneCheck.setId("columnDoneCheck");
        doneCheck.setText(ui.t("board.column.done"));
        doneCheck.setWrapText(true);
        doneCheck.setSelected(editing != null && editing.done());

        error.setId("columnSheetError");
        error.setWrapText(true);
        error.setMaxWidth(Double.MAX_VALUE);
        StateView.showInline(error, null, null);

        Button cancel = new Button(ui.t("action.cancel"));
        cancel.setId("cancelColumn");
        cancel.setOnAction(event -> main.closeSheet());
        Button save = new Button(ui.t("board.save"));
        save.setId("saveColumn");
        save.getStyleClass().add("primary");
        save.setDefaultButton(true);
        save.setOnAction(event -> submit());
        Region gap = new Region();
        HBox.setHgrow(gap, Priority.ALWAYS);
        HBox buttons = new HBox(8, gap, cancel, save);
        buttons.setAlignment(Pos.CENTER_RIGHT);

        getChildren().addAll(
                new VBox(5, Ui.caption(ui.t("board.column.name")), nameField),
                doneCheck,
                error,
                buttons);
        Platform.runLater(nameField::requestFocus);
    }

    private void submit() {
        String title = nameField.getText().strip();
        if (title.isEmpty() || title.length() > ProtocolConstants.MAX_BOARD_TITLE_LENGTH) {
            StateView.showInline(error, StateView.Kind.ERROR,
                    ui.t("board.column.nameRequired", ProtocolConstants.MAX_BOARD_TITLE_LENGTH));
            return;
        }
        CompletableFuture<BoardPatch> request = editing == null
                ? main.messenger().boards().createColumn(boardId, new CreateColumnRequest(title, doneCheck.isSelected()))
                : main.messenger().boards().updateColumn(editing.id(), new UpdateColumnRequest(title, doneCheck.isSelected()));
        setDisable(true);
        request.whenComplete((patch, failure) -> Platform.runLater(() -> {
            setDisable(false);
            if (failure != null) {
                Throwable cause = failure instanceof CompletionException && failure.getCause() != null
                        ? failure.getCause() : failure;
                StateView.showInline(error, cause instanceof IOException ? StateView.Kind.OFFLINE : StateView.Kind.ERROR,
                        ui.messages().error(cause));
                return;
            }
            main.closeSheet();
        }));
    }
}
