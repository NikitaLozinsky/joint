package org.milk13.joint.client.desktop.people;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletionException;
import javafx.application.Platform;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.ChoiceBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.TextField;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.util.StringConverter;
import org.milk13.joint.client.core.Messenger;
import org.milk13.joint.client.desktop.StateView;
import org.milk13.joint.client.desktop.Ui;
import org.milk13.joint.client.desktop.shell.MainView;
import org.milk13.joint.protocol.Roles;
import org.milk13.joint.protocol.api.UserSummary;

/**
 * The users of the server with their roles, shown over the main window. The owner and the
 * administrators change roles here; each row offers exactly the roles this user may give
 * ({@link Roles#assignable}), and the server checks the change again.
 */
public final class PeopleSheet extends VBox {

    private final MainView main;
    private final Ui ui;
    private final Label ownRole = new Label();
    private final TextField search = new TextField();
    private final ListView<UserSummary> people = new ListView<>();
    private final StateView placeholder;
    private final Label error = new Label();
    private List<UserSummary> all = List.of();
    private boolean loaded;
    private Throwable loadFailure;

    public PeopleSheet(MainView main) {
        this.main = main;
        this.ui = main.ui();
        this.placeholder = new StateView(ui, "peoplePlaceholder", "retryPeople");
        setId("peopleSheet");
        getStyleClass().add("overlay-sheet");
        setSpacing(12);
        setMaxWidth(480);
        setMaxHeight(620);

        var title = Ui.screenTitle(ui.t("people.title"));
        Label subtitle = new Label(ui.t("people.subtitle"));
        subtitle.getStyleClass().add("muted");
        subtitle.setWrapText(true);

        Label me = new Label(main.username() + "  ·  " + ui.t("people.you"));
        HBox.setHgrow(me, Priority.ALWAYS);
        me.setMaxWidth(Double.MAX_VALUE);
        ownRole.setId("ownRole");
        ownRole.getStyleClass().add("chip");
        HBox own = new HBox(10, Ui.avatar(main.username(), false, 34), me, ownRole);
        own.getStyleClass().add("row");
        own.setAlignment(Pos.CENTER_LEFT);

        search.setId("peopleSearch");
        search.setPromptText(ui.t("users.search"));
        search.textProperty().addListener((observable, before, now) -> show());

        people.setId("peopleList");
        people.getStyleClass().add("rows");
        people.setPrefHeight(230);
        people.setFocusTraversable(false);
        placeholder.show(StateView.Kind.LOADING, ui.t("users.loading"));
        people.setPlaceholder(placeholder);
        people.setCellFactory(list -> new PersonCell());
        VBox.setVgrow(people, Priority.ALWAYS);

        // What the four roles mean, so that nobody has to guess before giving one.
        VBox legend = new VBox(3);
        for (String role : Roles.ALL) {
            Label line = new Label(ui.t("role." + role) + " — " + ui.t("role.about." + role));
            line.getStyleClass().addAll("muted", "small");
            line.setWrapText(true);
            legend.getChildren().add(line);
        }

        error.setId("peopleError");
        error.setWrapText(true);
        error.setMaxWidth(Double.MAX_VALUE);
        StateView.showInline(error, null, null);

        Button close = new Button(ui.t("settings.close"));
        close.setId("closePeople");
        close.getStyleClass().add("primary");
        close.setOnAction(event -> main.closeSheet());
        Region gap = new Region();
        HBox.setHgrow(gap, Priority.ALWAYS);

        getChildren().addAll(title, subtitle, own, search, people, legend, error, new HBox(gap, close));
        reload();
        Platform.runLater(search::requestFocus);
    }

    /** Asks the server for the users again; also called when this user's own role has changed. */
    public void reload() {
        String role = main.messenger().role();
        ownRole.setText(role == null ? "" : ui.t("role." + role));
        loaded = false;
        loadFailure = null;
        StateView.showInline(error, null, null);
        placeholder.show(StateView.Kind.LOADING, ui.t("users.loading"));
        main.messenger().users("").whenComplete((list, failure) -> Platform.runLater(() -> {
            loaded = true;
            if (failure != null) {
                Throwable cause = failure instanceof CompletionException && failure.getCause() != null
                        ? failure.getCause() : failure;
                all = List.of();
                loadFailure = cause;
                StateView.showInline(error, null, null);
            } else {
                all = list;
                loadFailure = null;
                StateView.showInline(error, null, null);
            }
            show();
        }));
    }

    private void show() {
        String filter = search.getText().strip().toLowerCase();
        List<UserSummary> shown = new ArrayList<>();
        for (UserSummary user : all) {
            if (user.username().toLowerCase().contains(filter)) {
                shown.add(user);
            }
        }
        people.getItems().setAll(shown);
        // Also rows whose user has not changed: what may be offered depends on this user's own role.
        people.refresh();
        if (!loaded) {
            placeholder.show(StateView.Kind.LOADING, ui.t("users.loading"));
        } else if (loadFailure != null) {
            boolean offline = loadFailure instanceof IOException || main.messenger().state() == Messenger.State.OFFLINE;
            placeholder.show(offline ? StateView.Kind.OFFLINE : StateView.Kind.ERROR,
                    ui.t(offline ? "state.title.offline" : "state.title.error"),
                    offline ? ui.t("people.offline") : ui.messages().error(loadFailure),
                    ui.t("state.action.retry"), this::reload);
        } else {
            placeholder.show(StateView.Kind.EMPTY, ui.t(all.isEmpty() ? "people.none" : "users.noMatch"));
        }
    }

    /** Asks the server to give a user a role; shows the new role, or why it was refused. */
    private void setRole(UserSummary user, String role) {
        StateView.showInline(error, null, null);
        setDisable(true);
        main.messenger().setRole(user.username(), role).whenComplete((changed, failure) -> Platform.runLater(() -> {
            setDisable(false);
            if (failure != null) {
                Throwable cause = failure instanceof CompletionException && failure.getCause() != null
                        ? failure.getCause() : failure;
                StateView.showInline(error, cause instanceof IOException ? StateView.Kind.OFFLINE : StateView.Kind.ERROR,
                        ui.messages().error(cause));
                show(); // the row goes back to the role the user really has
                return;
            }
            List<UserSummary> updated = new ArrayList<>(all);
            updated.replaceAll(known -> known.username().equalsIgnoreCase(changed.username()) ? changed : known);
            all = updated;
            show();
            main.showToast(ui.t("people.roleSet", changed.username(), ui.t("role." + changed.role())));
        }));
    }

    /** A user: avatar, name, and the role as a text or, if this user may change it, as a choice. */
    private final class PersonCell extends ListCell<UserSummary> {

        @Override
        protected void updateItem(UserSummary user, boolean empty) {
            super.updateItem(user, empty);
            if (empty || user == null) {
                setGraphic(null);
                return;
            }
            Label name = new Label(user.username());
            HBox.setHgrow(name, Priority.ALWAYS);
            name.setMaxWidth(Double.MAX_VALUE);
            HBox row = new HBox(10, Ui.avatar(user.username(), false, 34), name);
            List<String> offered = Roles.assignable(main.messenger().role(), user.role());
            if (offered.isEmpty()) {
                Label role = new Label(ui.t("role." + user.role()));
                role.setId("roleOf-" + user.username());
                role.getStyleClass().add("chip");
                row.getChildren().add(role);
            } else {
                ChoiceBox<String> role = new ChoiceBox<>();
                role.setId("roleOf-" + user.username());
                role.setTooltip(new Tooltip(ui.t("people.roleFor", user.username())));
                role.setConverter(new StringConverter<>() {
                    @Override
                    public String toString(String code) {
                        return code == null ? "" : ui.t("role." + code);
                    }

                    @Override
                    public String fromString(String label) {
                        return label;
                    }
                });
                // In the order of Roles.ALL, with the user's present role among them.
                for (String known : Roles.ALL) {
                    if (known.equals(user.role()) || offered.contains(known)) {
                        role.getItems().add(known);
                    }
                }
                role.setValue(user.role());
                role.valueProperty().addListener((observable, before, chosen) -> {
                    if (chosen != null && !chosen.equals(user.role())) {
                        setRole(user, chosen);
                    }
                });
                row.getChildren().add(role);
            }
            row.getStyleClass().add("row");
            row.setAlignment(Pos.CENTER_LEFT);
            setGraphic(row);
        }
    }
}
