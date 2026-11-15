package org.milk13.joint.client.desktop;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import javafx.application.Platform;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.TextField;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import org.milk13.joint.protocol.ProtocolConstants;
import org.milk13.joint.protocol.api.ChatSummary;
import org.milk13.joint.protocol.api.UserSummary;

/**
 * A list of the server's users, shown over the main window, for three purposes: opening a
 * direct chat with one of them, creating a group with several, adding one to a group.
 */
final class UserSheet extends VBox {

    private enum Purpose { NEW_CHAT, NEW_GROUP, ADD_MEMBER }

    private final MainView main;
    private final Ui ui;
    private final Purpose purpose;
    /** {@link Purpose#ADD_MEMBER}: the group. */
    private final ChatSummary chat;
    private final TextField groupTitle = new TextField();
    private final TextField search = new TextField();
    private final ListView<String> users = new ListView<>();
    private final Label placeholder = new Label();
    private final Label error = new Label();
    private final Button create = new Button();
    private final Set<String> chosen = new LinkedHashSet<>();
    private List<String> all = List.of();
    private boolean loaded;

    static UserSheet newChat(MainView main) {
        return new UserSheet(main, Purpose.NEW_CHAT, null);
    }

    static UserSheet newGroup(MainView main) {
        return new UserSheet(main, Purpose.NEW_GROUP, null);
    }

    static UserSheet addMember(MainView main, ChatSummary group) {
        return new UserSheet(main, Purpose.ADD_MEMBER, group);
    }

    private UserSheet(MainView main, Purpose purpose, ChatSummary chat) {
        this.main = main;
        this.ui = main.ui();
        this.purpose = purpose;
        this.chat = chat;
        setId("userSheet");
        getStyleClass().add("overlay-sheet");
        setSpacing(12);
        setMaxWidth(440);
        setMaxHeight(520);

        Label title = new Label(ui.t(switch (purpose) {
            case NEW_CHAT -> "users.title";
            case NEW_GROUP -> "group.title";
            case ADD_MEMBER -> "members.add.title";
        }));
        title.getStyleClass().add("title");
        getChildren().add(title);
        if (purpose == Purpose.NEW_GROUP) {
            Label name = new Label(ui.t("group.name"));
            name.getStyleClass().add("heading");
            groupTitle.setId("groupTitle");
            groupTitle.textProperty().addListener((observable, before, now) -> error.setText(""));
            Label members = new Label(ui.t("group.members"));
            members.getStyleClass().add("heading");
            getChildren().addAll(new VBox(5, name, groupTitle), members);
        } else {
            Label subtitle = new Label(purpose == Purpose.NEW_CHAT ? ui.t("users.subtitle")
                    : ui.t("members.add.subtitle", Ui.title(chat)));
            subtitle.getStyleClass().add("muted");
            subtitle.setWrapText(true);
            getChildren().add(subtitle);
        }

        search.setId("userSearch");
        search.setPromptText(ui.t("users.search"));
        search.textProperty().addListener((observable, before, now) -> showUsers());

        users.setId("userList");
        users.getStyleClass().add("rows");
        users.setPrefHeight(260);
        placeholder.getStyleClass().add("muted");
        placeholder.setWrapText(true);
        placeholder.setText(ui.t("users.loading"));
        users.setPlaceholder(placeholder);
        users.setCellFactory(list -> new UserCell());
        users.setOnMouseClicked(event -> choose(users.getSelectionModel().getSelectedItem()));
        users.setOnKeyPressed(event -> {
            if (event.getCode() == KeyCode.ENTER || event.getCode() == KeyCode.SPACE) {
                choose(users.getSelectionModel().getSelectedItem());
            }
        });
        VBox.setVgrow(users, Priority.ALWAYS);

        error.setId("sheetError");
        error.getStyleClass().add("error-text");
        error.setWrapText(true);

        Button cancel = new Button(ui.t("action.cancel"));
        cancel.setId("cancelSheet");
        cancel.setOnAction(event -> main.closeSheet());
        Region gap = new Region();
        HBox.setHgrow(gap, Priority.ALWAYS);
        HBox buttons = new HBox(8, gap, cancel);
        if (purpose == Purpose.NEW_GROUP) {
            create.setText(ui.t("group.create"));
            create.setId("createGroup");
            create.getStyleClass().add("primary");
            create.setOnAction(event -> createGroup());
            buttons.getChildren().add(create);
        }
        getChildren().addAll(search, users, error, buttons);

        main.messenger().users("").whenComplete((list, failure) -> Platform.runLater(() -> {
            loaded = true;
            if (failure != null) {
                error.setText(ui.messages().error(failure));
                placeholder.setText("");
                return;
            }
            List<String> names = new ArrayList<>();
            for (UserSummary user : list) {
                boolean member = chat != null && chat.members().stream().anyMatch(user.username()::equalsIgnoreCase);
                if (!member) {
                    names.add(user.username());
                }
            }
            all = names;
            showUsers();
        }));
        Platform.runLater(() -> (purpose == Purpose.NEW_GROUP ? groupTitle : search).requestFocus());
    }

    private void showUsers() {
        String filter = search.getText().strip().toLowerCase();
        List<String> shown = new ArrayList<>();
        for (String name : all) {
            if (name.toLowerCase().contains(filter)) {
                shown.add(name);
            }
        }
        users.getItems().setAll(shown);
        if (loaded) {
            placeholder.setText(ui.t(!all.isEmpty() ? "users.noMatch"
                    : purpose == Purpose.ADD_MEMBER ? "members.add.none" : "users.none"));
        }
    }

    /** A user was clicked: open the chat, add the member, or tick the user for the new group. */
    void choose(String user) {
        if (user == null) {
            return;
        }
        switch (purpose) {
            case NEW_CHAT -> finish(main.messenger().openDirect(user), true);
            case ADD_MEMBER -> finish(main.messenger().addMember(chat.id(), user), false);
            case NEW_GROUP -> {
                if (!chosen.remove(user)) {
                    chosen.add(user);
                }
                users.refresh();
            }
        }
    }

    private void createGroup() {
        String title = groupTitle.getText().strip();
        if (title.isEmpty() || title.length() > ProtocolConstants.MAX_GROUP_TITLE_LENGTH) {
            error.setText(ui.t("group.nameRequired", ProtocolConstants.MAX_GROUP_TITLE_LENGTH));
            return;
        }
        finish(main.messenger().createGroup(title, List.copyOf(chosen)), true);
    }

    /** Waits for the server; then closes the sheet (and opens the chat), or shows why it failed. */
    private void finish(CompletableFuture<ChatSummary> request, boolean openChat) {
        setDisable(true);
        request.whenComplete((result, failure) -> Platform.runLater(() -> {
            setDisable(false);
            if (failure != null) {
                error.setText(ui.messages().error(failure));
                return;
            }
            main.closeSheet();
            if (openChat) {
                main.select(result.id());
            }
        }));
    }

    private final class UserCell extends ListCell<String> {

        @Override
        protected void updateItem(String user, boolean empty) {
            super.updateItem(user, empty);
            if (empty || user == null) {
                setGraphic(null);
                return;
            }
            Label name = new Label(user);
            HBox.setHgrow(name, Priority.ALWAYS);
            name.setMaxWidth(Double.MAX_VALUE);
            HBox row = new HBox(10, Ui.avatar(user, false, 34), name);
            if (purpose == Purpose.NEW_GROUP) {
                CheckBox tick = new CheckBox();
                tick.setSelected(chosen.contains(user));
                tick.setMouseTransparent(true); // the whole row is the switch
                tick.setFocusTraversable(false);
                row.getChildren().add(tick);
            }
            row.getStyleClass().add("row");
            row.setAlignment(Pos.CENTER_LEFT);
            setGraphic(row);
        }
    }
}
