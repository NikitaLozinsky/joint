package org.milk13.joint.client.desktop.boards;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.function.Consumer;
import javafx.application.Platform;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.ChoiceBox;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.util.StringConverter;
import org.milk13.joint.client.desktop.StateView;
import org.milk13.joint.client.desktop.Ui;
import org.milk13.joint.client.desktop.shell.MainView;
import org.milk13.joint.protocol.BoardTemplates;
import org.milk13.joint.protocol.ProtocolConstants;
import org.milk13.joint.protocol.api.BoardPatch;
import org.milk13.joint.protocol.api.BoardSummary;
import org.milk13.joint.protocol.api.ChatSummary;
import org.milk13.joint.protocol.api.CreateBoardRequest;
import org.milk13.joint.protocol.api.UpdateBoardRequest;

/** Overlay dialog to create a board (title, chat, localized template) or rename an existing one. */
final class BoardSheet extends VBox {

    private static final List<String> TEMPLATE_ORDER = List.of("kanban", "scrum", "waterfall", "empty");

    private final MainView main;
    private final Ui ui;
    private final BoardSummary editing;
    private final Consumer<Long> onCreated;
    private final TextField nameField = new TextField();
    private final ChoiceBox<ChatSummary> chatChoice = new ChoiceBox<>();
    private final ChoiceBox<String> templateChoice = new ChoiceBox<>();
    private final Label columnsPreview = new Label();
    private final Label error = new Label();

    static BoardSheet create(MainView main, List<ChatSummary> manageableChats, Long preferredChatId,
                             Consumer<Long> onCreated) {
        return new BoardSheet(main, null, manageableChats, preferredChatId, onCreated);
    }

    static BoardSheet rename(MainView main, BoardSummary board) {
        return new BoardSheet(main, board, List.of(), null, null);
    }

    private BoardSheet(MainView main, BoardSummary editing, List<ChatSummary> manageableChats,
                       Long preferredChatId, Consumer<Long> onCreated) {
        this.main = main;
        this.ui = main.ui();
        this.editing = editing;
        this.onCreated = onCreated;

        setId("boardSheet");
        getStyleClass().add("overlay-sheet");
        setSpacing(12);
        setMaxWidth(440);
        setMaxHeight(USE_PREF_SIZE);

        getChildren().add(Ui.screenTitle(ui.t(editing == null ? "board.create.title" : "board.rename.title")));

        nameField.setId("boardNameInput");
        if (editing != null) {
            nameField.setText(editing.title());
        }
        nameField.textProperty().addListener((obs, before, now) -> StateView.showInline(error, null, null));
        getChildren().add(new VBox(5, Ui.caption(ui.t("board.name")), nameField));

        if (editing == null) {
            chatChoice.setId("boardChatChoice");
            chatChoice.setMaxWidth(Double.MAX_VALUE);
            chatChoice.setConverter(new StringConverter<>() {
                @Override public String toString(ChatSummary chat) { return chat == null ? "" : Ui.title(chat); }
                @Override public ChatSummary fromString(String s) { return null; }
            });
            chatChoice.getItems().setAll(manageableChats);
            ChatSummary initial = manageableChats.stream()
                    .filter(c -> preferredChatId != null && c.id() == preferredChatId)
                    .findFirst()
                    .orElse(manageableChats.isEmpty() ? null : manageableChats.get(0));
            chatChoice.setValue(initial);

            templateChoice.setId("boardTemplateChoice");
            templateChoice.setMaxWidth(Double.MAX_VALUE);
            templateChoice.setConverter(new StringConverter<>() {
                @Override public String toString(String key) { return key == null ? "" : ui.t("board.template." + key); }
                @Override public String fromString(String s) { return s; }
            });
            templateChoice.getItems().setAll(TEMPLATE_ORDER);
            templateChoice.setValue("kanban");
            templateChoice.valueProperty().addListener((obs, before, now) -> updatePreview());

            columnsPreview.setId("boardColumnsPreview");
            columnsPreview.getStyleClass().addAll("muted", "small");
            columnsPreview.setWrapText(true);
            updatePreview();

            getChildren().addAll(
                    new VBox(5, Ui.caption(ui.t("board.chat")), chatChoice),
                    new VBox(5, Ui.caption(ui.t("board.template")), templateChoice),
                    new VBox(3, Ui.caption(ui.t("board.columnsPreview")), columnsPreview));
        }

        error.setId("boardSheetError");
        error.setWrapText(true);
        error.setMaxWidth(Double.MAX_VALUE);
        StateView.showInline(error, null, null);

        Button cancel = new Button(ui.t("action.cancel"));
        cancel.setId("cancelBoard");
        cancel.setOnAction(event -> main.closeSheet());
        Button save = new Button(ui.t(editing == null ? "board.create.action" : "board.save"));
        save.setId("saveBoard");
        save.getStyleClass().add("primary");
        save.setDefaultButton(true);
        save.setOnAction(event -> submit());
        Region gap = new Region();
        HBox.setHgrow(gap, Priority.ALWAYS);
        HBox buttons = new HBox(8, gap, cancel, save);
        buttons.setAlignment(Pos.CENTER_RIGHT);

        getChildren().addAll(error, buttons);
        Platform.runLater(nameField::requestFocus);
    }

    private void updatePreview() {
        List<String> names = localizedColumns(templateChoice.getValue());
        columnsPreview.setText(names.isEmpty() ? ui.t("board.columnsEmpty") : String.join("  ·  ", names));
    }

    private List<String> localizedColumns(String templateKey) {
        if (templateKey == null) {
            return List.of();
        }
        List<BoardTemplates.Column> columns = BoardTemplates.ALL.getOrDefault(templateKey, List.of());
        List<String> localized = new ArrayList<>(columns.size());
        for (BoardTemplates.Column col : columns) {
            localized.add(ui.t("board.template.col." + col.key()));
        }
        return localized;
    }

    private void submit() {
        String title = nameField.getText().strip();
        if (title.isEmpty() || title.length() > ProtocolConstants.MAX_BOARD_TITLE_LENGTH) {
            StateView.showInline(error, StateView.Kind.ERROR,
                    ui.t("board.nameRequired", ProtocolConstants.MAX_BOARD_TITLE_LENGTH));
            return;
        }
        CompletableFuture<BoardPatch> request;
        if (editing == null) {
            ChatSummary chat = chatChoice.getValue();
            if (chat == null) {
                StateView.showInline(error, StateView.Kind.ERROR, ui.t("board.chatRequired"));
                return;
            }
            String template = templateChoice.getValue() == null ? "kanban" : templateChoice.getValue();
            request = main.messenger().boards().createBoard(
                    new CreateBoardRequest(chat.id(), title, template, localizedColumns(template)));
        } else {
            request = main.messenger().boards().updateBoard(editing.id(), new UpdateBoardRequest(title));
        }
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
            if (editing == null && onCreated != null && patch != null) {
                onCreated.accept(patch.boardId());
            }
        }));
    }
}
