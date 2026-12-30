package org.milk13.joint.client.desktop.chat;

import java.util.concurrent.CompletableFuture;
import java.util.function.Supplier;
import javafx.application.Platform;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import org.milk13.joint.client.desktop.StateView;
import org.milk13.joint.client.desktop.Ui;
import org.milk13.joint.client.desktop.shell.MainView;
import org.milk13.joint.protocol.ProtocolConstants;
import org.milk13.joint.protocol.Roles;
import org.milk13.joint.protocol.api.ChatSummary;

final class GroupSheet extends VBox {
    private final MainView main;
    private final Ui ui;
    private final Label error = new Label();
    private final Button cancel;

    GroupSheet(MainView main, ChatSummary chat) {
        super(12);
        this.main = main;
        this.ui = main.ui();
        setId("groupSheet");
        getStyleClass().add("overlay-sheet");
        setMaxSize(420, USE_PREF_SIZE);
        var session = main.messenger();
        boolean owner = session.username().equalsIgnoreCase(chat.owner());
        getChildren().addAll(Ui.screenTitle(ui.t("group.manage")), new Label(ui.t("group.owner", chat.owner())));
        cancel = new Button(ui.t("action.cancel"));
        cancel.setOnAction(e -> main.closeSheet());
        error.setWrapText(true);
        StateView.showInline(error, null, null);
        if (Roles.canManageGroup(session.role(), owner)) {
            var title = new TextField(chat.title());
            title.setId("renameTitle");
            title.setAccessibleText(ui.t("group.name"));
            HBox.setHgrow(title, Priority.ALWAYS);
            var rename = new Button(ui.t("group.rename"));
            rename.setId("renameGroup");
            rename.setOnAction(e -> {
                String value = title.getText().strip();
                if (value.isEmpty() || value.length() > ProtocolConstants.MAX_GROUP_TITLE_LENGTH) {
                    StateView.showInline(error, StateView.Kind.ERROR,
                            ui.t("group.nameRequired", ProtocolConstants.MAX_GROUP_TITLE_LENGTH));
                } else {
                    finish(session.renameGroup(chat.id(), value));
                }
            });
            getChildren().addAll(Ui.caption(ui.t("group.name")), new HBox(8, title, rename));
            var member = new ComboBox<String>();
            member.setId("groupMember");
            member.setMaxWidth(Double.MAX_VALUE);
            member.setAccessibleText(ui.t("group.members"));
            for (String name : chat.members()) {
                if (!name.equalsIgnoreCase(chat.owner()) && !name.equalsIgnoreCase(session.username())) {
                    member.getItems().add(name);
                }
            }
            if (!member.getItems().isEmpty()) {
                var remove = new Button(ui.t("group.remove"));
                remove.setId("removeMember");
                remove.disableProperty().bind(member.valueProperty().isNull());
                remove.setOnAction(e -> confirm(ui.t("group.confirmRemove", member.getValue()),
                        () -> session.removeMember(chat.id(), member.getValue())));
                getChildren().addAll(Ui.caption(ui.t("group.members")), member, remove);
                if (owner) {
                    var transfer = new Button(ui.t("group.transfer"));
                    transfer.setId("transferGroup");
                    transfer.disableProperty().bind(member.valueProperty().isNull());
                    transfer.setOnAction(e -> confirm(ui.t("group.confirmTransfer", member.getValue()),
                            () -> session.transferOwnership(chat.id(), member.getValue())));
                    getChildren().add(transfer);
                }
            }
        }
        if (!owner) {
            var leave = new Button(ui.t("group.leave"));
            leave.setId("leaveGroup");
            leave.setOnAction(e -> confirm(ui.t("group.confirmLeave", chat.title()),
                    () -> session.removeMember(chat.id(), session.username())));
            getChildren().add(leave);
        } else {
            var hint = new Label(ui.t("group.transferFirst"));
            hint.setWrapText(true);
            getChildren().add(hint);
        }
        getChildren().addAll(error, cancel);
    }

    private void confirm(String question, Supplier<CompletableFuture<?>> action) {
        var message = new Label(question);
        message.setWrapText(true);
        var confirm = new Button(ui.t("group.confirm"));
        confirm.setId("confirmGroup");
        confirm.setOnAction(e -> finish(action.get()));
        StateView.showInline(error, null, null);
        getChildren().setAll(message, error, cancel, confirm);
        cancel.requestFocus();
    }

    private void finish(CompletableFuture<?> request) {
        setDisable(true);
        request.whenComplete((result, failure) -> Platform.runLater(() -> {
            if (main.isEnded() || getScene() == null) return;
            setDisable(false);
            if (failure == null) main.closeSheet();
            else StateView.showInline(error, StateView.Kind.ERROR, ui.messages().error(failure));
        }));
    }
}
