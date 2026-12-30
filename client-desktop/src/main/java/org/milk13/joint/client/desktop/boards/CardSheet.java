package org.milk13.joint.client.desktop.boards;

import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import javafx.application.Platform;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.ChoiceBox;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.util.StringConverter;
import org.milk13.joint.client.desktop.StateView;
import org.milk13.joint.client.desktop.Ui;
import org.milk13.joint.client.desktop.shell.MainView;
import org.milk13.joint.protocol.ChatKinds;
import org.milk13.joint.protocol.ProtocolConstants;
import org.milk13.joint.protocol.Roles;
import org.milk13.joint.protocol.api.BoardPatch;
import org.milk13.joint.protocol.api.Card;
import org.milk13.joint.protocol.api.ChatSummary;
import org.milk13.joint.protocol.api.CreateCardRequest;
import org.milk13.joint.protocol.api.UpdateCardRequest;
import org.milk13.joint.protocol.api.UserSummary;

/** Overlay dialog to create, edit or (for guests) inspect a Kanban card. */
final class CardSheet extends VBox {

    private final MainView main;
    private final Ui ui;
    private final long boardId;
    private final long columnId;
    private final Card editing;
    private final boolean canEdit;
    private final TextField titleField = new TextField();
    private final TextArea descriptionField = new TextArea();
    private final ChoiceBox<String> assigneeChoice = new ChoiceBox<>();
    private final Label error = new Label();

    static CardSheet create(MainView main, long boardId, long columnId, ChatSummary chat) {
        return new CardSheet(main, boardId, columnId, null, chat, true);
    }

    static CardSheet open(MainView main, Card card, ChatSummary chat, boolean canEdit) {
        return new CardSheet(main, card.boardId(), card.columnId(), card, chat, canEdit);
    }

    private CardSheet(MainView main, long boardId, long columnId, Card editing, ChatSummary chat, boolean canEdit) {
        this.main = main;
        this.ui = main.ui();
        this.boardId = boardId;
        this.columnId = columnId;
        this.editing = editing;
        this.canEdit = canEdit;

        setId("cardSheet");
        getStyleClass().add("overlay-sheet");
        setSpacing(12);
        setMaxWidth(480);
        setMaxHeight(620);

        String headingKey = editing == null ? "board.card.newTitle"
                : canEdit ? "board.card.editTitle" : "board.card.viewTitle";
        getChildren().add(Ui.screenTitle(ui.t(headingKey)));

        titleField.setId("cardTitleInput");
        if (editing != null) {
            titleField.setText(editing.title());
        }
        titleField.setEditable(canEdit);
        titleField.textProperty().addListener((obs, before, now) -> StateView.showInline(error, null, null));

        descriptionField.setId("cardDescriptionInput");
        descriptionField.setWrapText(true);
        descriptionField.setPrefRowCount(5);
        if (editing != null && editing.description() != null) {
            descriptionField.setText(editing.description());
        }
        descriptionField.setEditable(canEdit);

        assigneeChoice.setId("cardAssigneeChoice");
        assigneeChoice.setMaxWidth(Double.MAX_VALUE);
        assigneeChoice.setDisable(!canEdit);
        assigneeChoice.setConverter(new StringConverter<>() {
            @Override public String toString(String user) {
                return user == null || user.isEmpty() ? ui.t("board.card.unassigned") : user;
            }
            @Override public String fromString(String s) { return s; }
        });
        populateAssignees(chat);

        error.setId("cardSheetError");
        error.setWrapText(true);
        error.setMaxWidth(Double.MAX_VALUE);
        StateView.showInline(error, null, null);

        Button cancel = new Button(ui.t(canEdit ? "action.cancel" : "settings.close"));
        cancel.setId("cancelCard");
        cancel.setOnAction(event -> main.closeSheet());

        Region gap = new Region();
        HBox.setHgrow(gap, Priority.ALWAYS);
        HBox buttons = new HBox(8);
        buttons.setAlignment(Pos.CENTER_RIGHT);

        if (canEdit && editing != null) {
            Button delete = new Button(ui.t("board.card.delete"));
            delete.setId("deleteCard");
            delete.getStyleClass().add("danger");
            delete.setOnAction(event -> deleteCard());
            buttons.getChildren().add(delete);
        }
        buttons.getChildren().addAll(gap, cancel);
        if (canEdit) {
            Button save = new Button(ui.t("board.save"));
            save.setId("saveCard");
            save.getStyleClass().add("primary");
            save.setDefaultButton(true);
            save.setOnAction(event -> submit());
            buttons.getChildren().add(save);
        }

        getChildren().addAll(
                new VBox(5, Ui.caption(ui.t("board.card.title")), titleField),
                new VBox(5, Ui.caption(ui.t("board.card.description")), descriptionField),
                new VBox(5, Ui.caption(ui.t("board.card.assignee")), assigneeChoice),
                error,
                buttons);
        Platform.runLater(() -> (canEdit ? titleField : cancel).requestFocus());
    }

    private void populateAssignees(ChatSummary chat) {
        String current = editing == null || editing.assignee() == null ? "" : editing.assignee();
        Set<String> names = new LinkedHashSet<>();
        names.add("");
        if (!current.isEmpty()) {
            names.add(current);
        }
        if (chat != null && !chat.members().isEmpty()) {
            names.addAll(chat.members());
        } else {
            names.add(main.username());
        }
        assigneeChoice.getItems().setAll(names);
        assigneeChoice.setValue(current);

        // For the general chat, chat.members() may omit other users: load full server list if allowed.
        if (canEdit && chat != null && ChatKinds.GENERAL.equals(chat.kind())
                && Roles.canStartChats(main.messenger().role())) {
            main.messenger().users("").whenComplete((users, failure) -> Platform.runLater(() -> {
                if (failure != null || users == null) {
                    return;
                }
                String selected = assigneeChoice.getValue();
                Set<String> merged = new LinkedHashSet<>();
                merged.add("");
                merged.add(main.username());
                List<String> sorted = new ArrayList<>();
                for (UserSummary u : users) {
                    sorted.add(u.username());
                }
                sorted.sort(String::compareToIgnoreCase);
                merged.addAll(sorted);
                if (selected != null && !selected.isEmpty()) {
                    merged.add(selected);
                }
                assigneeChoice.getItems().setAll(merged);
                assigneeChoice.setValue(selected == null ? "" : selected);
            }));
        }
    }

    private void submit() {
        String title = titleField.getText().strip();
        if (title.isEmpty() || title.length() > ProtocolConstants.MAX_CARD_TITLE_LENGTH) {
            StateView.showInline(error, StateView.Kind.ERROR,
                    ui.t("board.card.titleRequired", ProtocolConstants.MAX_CARD_TITLE_LENGTH));
            return;
        }
        String description = descriptionField.getText();
        if (description.length() > ProtocolConstants.MAX_CARD_DESCRIPTION_LENGTH) {
            StateView.showInline(error, StateView.Kind.ERROR,
                    ui.t("board.card.descriptionTooLong", ProtocolConstants.MAX_CARD_DESCRIPTION_LENGTH));
            return;
        }
        String assignee = assigneeChoice.getValue() == null ? "" : assigneeChoice.getValue();
        CompletableFuture<BoardPatch> request = editing == null
                ? main.messenger().boards().createCard(boardId, new CreateCardRequest(
                        columnId, title, description, assignee.isEmpty() ? null : assignee))
                : main.messenger().boards().updateCard(editing.id(), new UpdateCardRequest(title, description, assignee));
        finish(request);
    }

    private void deleteCard() {
        if (editing != null) {
            finish(main.messenger().boards().deleteCard(editing.id()));
        }
    }

    private void finish(CompletableFuture<BoardPatch> request) {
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
