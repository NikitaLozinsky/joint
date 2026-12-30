package org.milk13.joint.client.desktop.admin;

import java.io.IOException;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CompletionException;
import javafx.application.Platform;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.ChoiceBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.PasswordField;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.input.Clipboard;
import javafx.scene.input.ClipboardContent;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.util.StringConverter;
import org.milk13.joint.client.desktop.StateView;
import org.milk13.joint.client.desktop.Ui;
import org.milk13.joint.client.desktop.shell.MainView;
import org.milk13.joint.protocol.ProtocolConstants;
import org.milk13.joint.protocol.ProtocolConstants.RegistrationModes;
import org.milk13.joint.protocol.ProtocolConstants.SettingKeys;
import org.milk13.joint.protocol.Roles;
import org.milk13.joint.protocol.api.AuditEntry;
import org.milk13.joint.protocol.api.CreateInviteRequest;
import org.milk13.joint.protocol.api.ServerSettings;
import org.milk13.joint.protocol.api.UpdateServerSettingsRequest;
import org.milk13.joint.protocol.api.UserSummary;

/**
 * Server administration sheet (card 14.1, C5, D14): server settings with configuration lock
 * indicators, one-time invitation code generation, ownership transfer (owner only), and audit log
 * (owner only).
 */
public final class AdminSheet extends VBox {

    private static final DateTimeFormatter AUDIT_TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")
            .withZone(ZoneId.systemDefault());
    private static final long BYTES_PER_MIB = 1024L * 1024L;

    private final MainView main;
    private final Ui ui;

    private final TextField serverName = new TextField();
    private final Label serverNameLocked = new Label();
    private final ChoiceBox<String> registration = new ChoiceBox<>();
    private final Label registrationLocked = new Label();
    private final ChoiceBox<String> defaultRole = new ChoiceBox<>();
    private final Label defaultRoleLocked = new Label();
    private final TextField maxUploadMb = new TextField();
    private final Label maxUploadLocked = new Label();
    private final Label readOnlyNote = new Label();
    private final Button saveSettings = new Button();

    private final ChoiceBox<String> inviteRole = new ChoiceBox<>();
    private final TextField inviteUses = new TextField("1");
    private final TextField inviteHours = new TextField("24");
    private final Button createInvite = new Button();
    private final VBox inviteResultBox = new VBox(4);
    private final Label inviteCodeLabel = new Label();

    private final VBox ownerSection = new VBox(8);
    private final ChoiceBox<String> transferUser = new ChoiceBox<>();
    private final PasswordField transferPassword = new PasswordField();
    private final Button transferOwner = new Button();

    private final VBox auditSection = new VBox(8);
    private final ListView<String> auditList = new ListView<>();
    private final Button refreshAudit = new Button();

    private final Label status = new Label();
    private ServerSettings loadedSettings;

    public AdminSheet(MainView main) {
        this.main = main;
        this.ui = main.ui();
        setId("adminSheet");
        getStyleClass().add("overlay-sheet");
        setSpacing(12);
        setMaxWidth(540);
        setMaxHeight(640);

        var title = Ui.screenTitle(ui.t("admin.title"));
        Label subtitle = new Label(ui.t("admin.subtitle"));
        subtitle.getStyleClass().add("muted");
        subtitle.setWrapText(true);
        subtitle.setMinHeight(Region.USE_PREF_SIZE);

        VBox content = new VBox(14,
                buildSettingsSection(),
                buildInvitesSection(),
                buildOwnerSection(),
                buildAuditSection());
        content.setPadding(new javafx.geometry.Insets(0, 12, 8, 0));

        ScrollPane scroll = new ScrollPane(content);
        scroll.setFitToWidth(true);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scroll.setStyle("-fx-background-color: transparent; -fx-background: transparent;");
        VBox.setVgrow(scroll, Priority.ALWAYS);

        status.setId("adminError");
        status.setWrapText(true);
        status.setMaxWidth(Double.MAX_VALUE);
        StateView.showInline(status, null, null);

        Button close = new Button(ui.t("settings.close"));
        close.setId("closeAdmin");
        close.getStyleClass().add("primary");
        close.setOnAction(event -> main.closeSheet());
        Region gap = new Region();
        HBox.setHgrow(gap, Priority.ALWAYS);

        getChildren().addAll(title, subtitle, scroll, status, new HBox(gap, close));
        reload();
    }

    private VBox buildSettingsSection() {
        Label heading = Ui.caption(ui.t("admin.section.settings"));

        serverName.setId("adminServerName");
        styleLockedLabel(serverNameLocked);

        registration.setId("adminRegistration");
        registration.getItems().setAll(RegistrationModes.OPEN, RegistrationModes.INVITE, RegistrationModes.CLOSED);
        registration.setConverter(new StringConverter<>() {
            @Override public String toString(String mode) { return mode == null ? "" : ui.messages().discoveryRegistration(mode); }
            @Override public String fromString(String s) { return s; }
        });
        styleLockedLabel(registrationLocked);

        defaultRole.setId("adminDefaultRole");
        defaultRole.getItems().setAll(Roles.MEMBER, Roles.GUEST);
        defaultRole.setConverter(roleConverter());
        styleLockedLabel(defaultRoleLocked);

        maxUploadMb.setId("adminMaxUploadMb");
        styleLockedLabel(maxUploadLocked);

        readOnlyNote.setText(ui.t("admin.readOnly"));
        readOnlyNote.getStyleClass().addAll("muted", "small");
        readOnlyNote.setWrapText(true);

        saveSettings.setId("adminSaveSettings");
        saveSettings.setText(ui.t("admin.save"));
        saveSettings.getStyleClass().add("primary");
        saveSettings.setMinWidth(Region.USE_PREF_SIZE);
        saveSettings.setOnAction(event -> saveSettings());

        return new VBox(8,
                heading,
                new VBox(3, new Label(ui.t("admin.serverName")), serverName, serverNameLocked),
                new VBox(3, new Label(ui.t("admin.registration")), registration, registrationLocked),
                new VBox(3, new Label(ui.t("admin.defaultRole")), defaultRole, defaultRoleLocked),
                new VBox(3, new Label(ui.t("admin.maxUploadMb")), maxUploadMb, maxUploadLocked),
                readOnlyNote,
                saveSettings);
    }

    private VBox buildInvitesSection() {
        Label heading = Ui.caption(ui.t("admin.section.invites"));

        inviteRole.setId("adminInviteRole");
        inviteRole.getItems().setAll(Roles.MEMBER, Roles.GUEST);
        inviteRole.setValue(Roles.MEMBER);
        inviteRole.setConverter(roleConverter());

        inviteUses.setId("adminInviteUses");
        inviteUses.setPrefWidth(72);
        inviteHours.setId("adminInviteHours");
        inviteHours.setPrefWidth(72);

        createInvite.setId("adminCreateInvite");
        createInvite.setText(ui.t("admin.invite.create"));
        createInvite.setMinWidth(Region.USE_PREF_SIZE);
        createInvite.setOnAction(event -> createInvite());

        FlowPane controls = new FlowPane(8, 8,
                new VBox(2, new Label(ui.t("admin.invite.role")), inviteRole),
                new VBox(2, new Label(ui.t("admin.invite.uses")), inviteUses),
                new VBox(2, new Label(ui.t("admin.invite.hours")), inviteHours));
        controls.setAlignment(Pos.BOTTOM_LEFT);

        inviteCodeLabel.setId("adminInviteCode");
        inviteCodeLabel.getStyleClass().add("joint-fingerprint");
        inviteCodeLabel.setWrapText(true);
        Button copy = new Button(ui.t("admin.invite.copy"));
        copy.setId("adminCopyInvite");
        copy.setMinWidth(Region.USE_PREF_SIZE);
        copy.setOnAction(event -> {
            String code = inviteCodeLabel.getText();
            if (code != null && !code.isBlank()) {
                ClipboardContent clip = new ClipboardContent();
                clip.putString(code);
                Clipboard.getSystemClipboard().setContent(clip);
                main.showToast(ui.t("admin.invite.copied"));
            }
        });
        inviteResultBox.getChildren().setAll(new Label(ui.t("admin.invite.created")), new HBox(8, inviteCodeLabel, copy));
        setShown(inviteResultBox, false);

        return new VBox(8, heading, controls, createInvite, inviteResultBox);
    }

    private VBox buildOwnerSection() {
        Label heading = Ui.caption(ui.t("admin.section.owner"));
        Label hint = new Label(ui.t("admin.owner.hint"));
        hint.getStyleClass().addAll("muted", "small");
        hint.setWrapText(true);

        transferUser.setId("adminTransferUser");
        transferUser.setMaxWidth(Double.MAX_VALUE);
        transferPassword.setId("adminTransferPassword");
        transferPassword.setPromptText(ui.t("admin.owner.password"));

        transferOwner.setId("adminTransferOwner");
        transferOwner.setText(ui.t("admin.owner.transfer"));
        transferOwner.getStyleClass().add("danger");
        transferOwner.setMinWidth(Region.USE_PREF_SIZE);
        transferOwner.setOnAction(event -> transferOwnership());

        ownerSection.getChildren().setAll(
                heading,
                hint,
                new VBox(3, new Label(ui.t("admin.owner.user")), transferUser),
                new VBox(3, new Label(ui.t("admin.owner.password")), transferPassword),
                transferOwner);
        return ownerSection;
    }

    private VBox buildAuditSection() {
        Label heading = Ui.caption(ui.t("admin.section.audit"));
        refreshAudit.setId("adminRefreshAudit");
        refreshAudit.setText(ui.t("admin.audit.refresh"));
        refreshAudit.setMinWidth(Region.USE_PREF_SIZE);
        refreshAudit.setOnAction(event -> loadAudit());

        Region gap = new Region();
        HBox.setHgrow(gap, Priority.ALWAYS);
        HBox header = new HBox(8, heading, gap, refreshAudit);
        header.setAlignment(Pos.CENTER_LEFT);

        auditList.setId("adminAuditList");
        auditList.getStyleClass().add("rows");
        auditList.setPrefHeight(160);
        auditList.setPlaceholder(new Label(ui.t("admin.audit.empty")));

        auditSection.getChildren().setAll(header, auditList);
        return auditSection;
    }

    /** Refreshes settings, candidates, and audit log according to the user's current role. */
    public void reload() {
        boolean isOwner = Roles.OWNER.equals(main.messenger().role());
        setShown(ownerSection, isOwner);
        setShown(auditSection, isOwner);
        setShown(readOnlyNote, !isOwner);
        setShown(saveSettings, isOwner);
        StateView.showInline(status, null, null);

        main.messenger().serverSettings().whenComplete((settings, failure) -> Platform.runLater(() -> {
            if (failure != null) {
                showFailure(failure);
                return;
            }
            applySettings(settings, isOwner);
        }));

        if (isOwner) {
            main.messenger().users("").whenComplete((list, failure) -> Platform.runLater(() -> {
                if (failure == null) {
                    String current = transferUser.getValue();
                    List<String> names = list.stream().map(UserSummary::username).toList();
                    transferUser.getItems().setAll(names);
                    if (current != null && names.contains(current)) {
                        transferUser.setValue(current);
                    } else if (!names.isEmpty()) {
                        transferUser.setValue(names.get(0));
                    }
                }
            }));
            loadAudit();
        }
    }

    private void applySettings(ServerSettings settings, boolean isOwner) {
        this.loadedSettings = settings;
        Set<String> locked = Set.copyOf(settings.locked());

        serverName.setText(settings.serverName());
        boolean nameLocked = locked.contains(SettingKeys.SERVER_NAME);
        serverName.setDisable(!isOwner || nameLocked);
        setShown(serverNameLocked, nameLocked);

        registration.setValue(settings.registration());
        boolean regLocked = locked.contains(SettingKeys.REGISTRATION);
        registration.setDisable(!isOwner || regLocked);
        setShown(registrationLocked, regLocked);

        defaultRole.setValue(settings.defaultRole());
        boolean roleLocked = locked.contains(SettingKeys.DEFAULT_ROLE);
        defaultRole.setDisable(!isOwner || roleLocked);
        setShown(defaultRoleLocked, roleLocked);

        long mib = Math.max(1L, Math.round(settings.maxUploadBytes() / (double) BYTES_PER_MIB));
        maxUploadMb.setText(Long.toString(mib));
        boolean uploadLocked = locked.contains(SettingKeys.MAX_UPLOAD_BYTES);
        maxUploadMb.setDisable(!isOwner || uploadLocked);
        setShown(maxUploadLocked, uploadLocked);
    }

    private void saveSettings() {
        if (loadedSettings == null) {
            return;
        }
        Set<String> locked = Set.copyOf(loadedSettings.locked());
        Long bytes = null;
        if (!locked.contains(SettingKeys.MAX_UPLOAD_BYTES)) {
            try {
                long mib = Long.parseLong(maxUploadMb.getText().strip());
                if (mib < 1) {
                    throw new NumberFormatException();
                }
                bytes = mib * BYTES_PER_MIB;
            } catch (NumberFormatException e) {
                StateView.showInline(status, StateView.Kind.ERROR, ui.t("admin.invalidNumber"));
                return;
            }
        }
        UpdateServerSettingsRequest request = new UpdateServerSettingsRequest(
                locked.contains(SettingKeys.SERVER_NAME) ? null : serverName.getText().strip(),
                locked.contains(SettingKeys.REGISTRATION) ? null : registration.getValue(),
                locked.contains(SettingKeys.DEFAULT_ROLE) ? null : defaultRole.getValue(),
                bytes);
        StateView.showInline(status, null, null);
        saveSettings.setDisable(true);
        main.messenger().updateServerSettings(request).whenComplete((updated, failure) -> Platform.runLater(() -> {
            saveSettings.setDisable(false);
            if (failure != null) {
                showFailure(failure);
                return;
            }
            applySettings(updated, Roles.OWNER.equals(main.messenger().role()));
            main.showToast(ui.t("admin.saved"));
            loadAudit();
        }));
    }

    private void createInvite() {
        int uses;
        int hours;
        try {
            uses = Integer.parseInt(inviteUses.getText().strip());
            hours = Integer.parseInt(inviteHours.getText().strip());
            if (uses < 1 || hours < 1) {
                throw new NumberFormatException();
            }
        } catch (NumberFormatException e) {
            StateView.showInline(status, StateView.Kind.ERROR, ui.t("admin.invalidNumber"));
            return;
        }
        StateView.showInline(status, null, null);
        createInvite.setDisable(true);
        CreateInviteRequest request = new CreateInviteRequest(inviteRole.getValue(), uses, hours);
        main.messenger().createInvite(request).whenComplete((invite, failure) -> Platform.runLater(() -> {
            createInvite.setDisable(false);
            if (failure != null) {
                showFailure(failure);
                return;
            }
            inviteCodeLabel.setText(invite.code());
            setShown(inviteResultBox, true);
            if (Roles.OWNER.equals(main.messenger().role())) {
                loadAudit();
            }
        }));
    }

    private void transferOwnership() {
        String target = transferUser.getValue();
        String password = transferPassword.getText();
        if (target == null || target.isBlank() || password == null || password.isEmpty()) {
            StateView.showInline(status, StateView.Kind.ERROR, ui.t("login.empty"));
            return;
        }
        StateView.showInline(status, null, null);
        transferOwner.setDisable(true);
        main.messenger().transferServerOwnership(target, password).whenComplete((newOwner, failure) -> Platform.runLater(() -> {
            transferOwner.setDisable(false);
            transferPassword.clear();
            if (failure != null) {
                showFailure(failure);
                return;
            }
            main.showToast(ui.t("admin.owner.transferred", newOwner.username()));
            reload();
        }));
    }

    private void loadAudit() {
        if (!Roles.OWNER.equals(main.messenger().role())) {
            return;
        }
        main.messenger().auditLog(null, ProtocolConstants.DEFAULT_AUDIT_PAGE)
                .whenComplete((entries, failure) -> Platform.runLater(() -> {
                    if (failure != null) {
                        showFailure(failure);
                        return;
                    }
                    auditList.getItems().setAll(entries.stream().map(this::formatAudit).toList());
                }));
    }

    private String formatAudit(AuditEntry entry) {
        String actor = entry.actor() == null ? ui.t("admin.audit.system") : entry.actor();
        StringBuilder line = new StringBuilder()
                .append(AUDIT_TIME.format(entry.at()))
                .append(" · ").append(actor)
                .append(" · ").append(entry.action());
        if (entry.target() != null && !entry.target().isBlank()) {
            line.append(" · ").append(entry.target());
        }
        if (entry.detail() != null && !entry.detail().isBlank()) {
            line.append(" (").append(entry.detail()).append(")");
        }
        return line.toString();
    }

    private void showFailure(Throwable failure) {
        Throwable cause = failure instanceof CompletionException && failure.getCause() != null
                ? failure.getCause() : failure;
        StateView.showInline(status, cause instanceof IOException ? StateView.Kind.OFFLINE : StateView.Kind.ERROR,
                ui.messages().error(cause));
    }

    private StringConverter<String> roleConverter() {
        return new StringConverter<>() {
            @Override public String toString(String role) { return role == null ? "" : ui.t("role." + role); }
            @Override public String fromString(String s) { return s; }
        };
    }

    private void styleLockedLabel(Label label) {
        label.setText(ui.t("admin.locked"));
        label.getStyleClass().addAll("muted", "small");
        setShown(label, false);
    }

    private static void setShown(javafx.scene.Node node, boolean shown) {
        node.setVisible(shown);
        node.setManaged(shown);
    }
}
