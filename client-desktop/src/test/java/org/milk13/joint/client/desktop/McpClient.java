package org.milk13.joint.client.desktop;

import static com.fasterxml.jackson.databind.node.JsonNodeFactory.instance;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import javafx.geometry.Bounds;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.ButtonBase;
import javafx.scene.control.Cell;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ChoiceBox;
import javafx.scene.control.Labeled;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextInputControl;
import javafx.scene.image.PixelReader;
import javafx.scene.image.WritableImage;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import javafx.stage.Stage;
import javafx.util.StringConverter;
import javax.imageio.ImageIO;
import org.milk13.joint.client.core.Messenger;
import org.milk13.joint.client.desktop.chat.ChatView;
import org.milk13.joint.client.desktop.shell.MainView;
import org.milk13.joint.client.jvm.ClientStore;
import org.milk13.joint.protocol.api.BoardSummary;
import org.milk13.joint.protocol.api.ChatSummary;
import org.milk13.joint.protocol.api.UserSummary;

/** One fresh view of the scene per command. Lookup, validation and action share a single FX turn. */
final class McpClient {
    private static final Object REF = new Object();
    private static final Set<String> KNOWN_DIALOGS = Set.of("settingsSheet", "peopleSheet", "userSheet", "trustSheet", "adminSheet");
    private final JointDesktopApp app;
    private final List<Node> nodes = new ArrayList<>();
    private Node dialog;

    McpClient(JointDesktopApp app) {
        this.app = app;
        Parent root = app.scene().getRoot();
        root.applyCss();
        root.layout();
        collect(root);
    }

    private void collect(Node node) {
        String id = node.getId();
        if (id != null && !id.isBlank() && !id.equals("virtual-flow")) {
            nodes.add(node);
            if (isDialog(node) && visible(node)) dialog = node;
        }
        // Cell (including ListCell) extends Labeled; descend into non-empty cell graphics so controls
        // such as roleOf-<user> in PeopleSheet and #earlier in ChatView are inspectable and actionable.
        if (node instanceof Cell<?> cell) {
            if (!cell.isEmpty() && cell.getGraphic() != null) collect(cell.getGraphic());
            return;
        }
        // Never inspect text-field skin children, plain Labeled skins, or ChoiceBox skin internals.
        if (node instanceof TextInputControl || node instanceof Labeled || node instanceof ChoiceBox<?>) return;
        if (node instanceof Parent parent) {
            for (Node child : parent.getChildrenUnmodifiable()) collect(child);
        }
    }

    private static boolean isDialog(Node node) {
        return node.getStyleClass().contains("overlay-sheet")
                || (node.getId() != null && KNOWN_DIALOGS.contains(node.getId()));
    }

    private static boolean inside(Node node, Node parent) {
        for (; node != null; node = node.getParent()) if (node == parent) return true;
        return false;
    }

    private static boolean visible(Node node) {
        for (; node != null; node = node.getParent()) {
            if (!node.isVisible() || node.getOpacity() == 0) return false;
        }
        return true;
    }

    private String blocked(Node node) {
        if (!visible(node)) return "hidden";
        if (dialog != null && !inside(node, dialog)) return "covered";
        if (node.isDisabled()) return "disabled";
        for (Node n = node; n != null; n = n.getParent()) if (n.isMouseTransparent()) return "disabled";
        return null;
    }

    private String blockedHint(Node node, String reason) {
        return switch (reason) {
            case "covered" -> "Overlay dialog '" + (dialog == null ? "" : dialog.getId())
                    + "' covers '" + node.getId() + "'. Close it with Escape or interact inside the dialog.";
            case "hidden" -> "Control '" + node.getId() + "' is hidden in the current layout or state.";
            case "disabled" -> "Control '" + node.getId() + "' is disabled in the current state.";
            default -> "";
        };
    }

    private static String ref(Node node) {
        return (String) node.getProperties().computeIfAbsent(REF, ignored -> UUID.randomUUID().toString());
    }

    private static String item(Object value) {
        // No generic toString: profiles and future DTOs can contain credentials.
        return switch (value) {
            case String s -> s;
            case ChatView.Row row -> row.isEarlierLink() ? "" : row.line().text();
            case ChatSummary chat -> Ui.title(chat);
            case BoardSummary board -> board.title();
            case UserSummary user -> user.username();
            case ClientStore.Profile profile -> profile.username();
            case null, default -> "";
        };
    }

    private static ObjectNode itemDetail(Object value) {
        ObjectNode node = instance.objectNode();
        return switch (value) {
            case ChatSummary chat -> {
                node.put("id", chat.id())
                        .put("title", Ui.title(chat))
                        .put("kind", chat.kind())
                        .put("unreadCount", chat.unreadCount())
                        .put("memberCount", chat.memberCount());
                if (chat.owner() != null) node.put("owner", chat.owner());
                yield node;
            }
            case BoardSummary board -> node
                    .put("id", board.id())
                    .put("chatId", board.chatId())
                    .put("title", board.title())
                    .put("template", board.template())
                    .put("version", board.version())
                    .put("cardCount", board.cardCount())
                    .put("doneCount", board.doneCount());
            case ChatView.Row row -> {
                if (row.isEarlierLink()) {
                    yield node.put("earlier", true);
                }
                Messenger.Line line = row.line();
                if (line.messageId() != null) node.put("messageId", line.messageId());
                if (line.localId() != null) node.put("localId", line.localId());
                node.put("author", line.author())
                        .put("text", line.text())
                        .put("delivery", line.delivery().name());
                if (line.failureCode() != null) node.put("failureCode", line.failureCode());
                if (row.day() != null) node.put("day", row.day());
                yield node;
            }
            case UserSummary user -> node.put("username", user.username()).put("role", user.role());
            case ClientStore.Profile profile -> node
                    .put("username", profile.username())
                    .put("serverName", profile.server().name())
                    .put("authority", profile.address().authority())
                    .put("scheme", profile.address().scheme())
                    .put("usable", profile.usable());
            case String s -> node.put("value", s);
            case null, default -> node.put("value", "");
        };
    }

    private static Map<Integer, String> visibleServerLabels(ListView<?> list) {
        Map<Integer, String> labels = new HashMap<>();
        for (Node cellNode : list.lookupAll(".list-cell")) {
            if (cellNode instanceof ListCell<?> cell && !cell.isEmpty() && cell.getGraphic() != null) {
                List<String> parts = new ArrayList<>();
                collectLabels(cell.getGraphic(), parts);
                if (!parts.isEmpty()) labels.put(cell.getIndex(), String.join(" | ", parts));
            }
        }
        return labels;
    }

    private static void collectLabels(Node node, List<String> out) {
        if (node instanceof Labeled labeled && labeled.getText() != null && !labeled.getText().isBlank()) {
            out.add(labeled.getText());
            return;
        }
        if (node instanceof Parent parent) {
            for (Node child : parent.getChildrenUnmodifiable()) collectLabels(child, out);
        }
    }

    private ObjectNode describe(Node node, boolean includeBounds, boolean includeItemDetails) {
        ObjectNode result = instance.objectNode().put("present", node != null);
        if (node == null) return result;
        result.put("id", node.getId()).put("ref", ref(node)).put("role", node.getAccessibleRole().name())
                .put("visible", visible(node)).put("enabled", blocked(node) == null)
                .put("focused", node == app.scene().getFocusOwner());
        for (Node parent = node.getParent(); parent != null; parent = parent.getParent()) {
            if (parent.getId() != null) {
                result.put("parent", parent.getId());
                break;
            }
        }
        if (node instanceof TextInputControl input && !(node instanceof PasswordField)) result.put("text", input.getText());
        if (node instanceof Labeled label) {
            String text = label.getText() == null ? label.getAccessibleText() : label.getText();
            if (text != null) result.put("text", text);
        }
        if (node instanceof CheckBox box) result.put("selected", Boolean.toString(box.isSelected()));
        if (node instanceof ChoiceBox<?> choice) {
            result.put("selected", item(choice.getValue()));
            ArrayNode items = result.putArray("items");
            choice.getItems().forEach(value -> items.add(item(value)));
        }
        if (node instanceof ListView<?> list) {
            Map<Integer, String> serverLabels = "servers".equals(node.getId()) ? visibleServerLabels(list) : Map.of();
            int selectedIdx = list.getSelectionModel().getSelectedIndex();
            Object selectedValue = list.getSelectionModel().getSelectedItem();
            String selectedText = item(selectedValue);
            if (selectedText.isEmpty() && selectedIdx >= 0 && serverLabels.containsKey(selectedIdx)) {
                selectedText = serverLabels.get(selectedIdx);
            }
            result.put("selected", selectedText);
            ArrayNode items = result.putArray("items");
            ArrayNode details = includeItemDetails ? result.putArray("itemDetails") : null;
            for (int i = 0; i < list.getItems().size(); i++) {
                Object value = list.getItems().get(i);
                String text = item(value);
                if (text.isEmpty() && serverLabels.containsKey(i)) text = serverLabels.get(i);
                items.add(text);
                if (details != null) {
                    ObjectNode detail = itemDetail(value);
                    if (text != null && !text.isEmpty() && detail.has("value") && detail.get("value").asText().isEmpty()) {
                        detail.put("value", text);
                    }
                    details.add(detail);
                }
            }
        }
        if (includeBounds) {
            Bounds b = node.localToScene(node.getBoundsInLocal());
            double sw = app.scene().getWidth();
            double sh = app.scene().getHeight();
            boolean inViewport = b.getWidth() > 0 && b.getHeight() > 0
                    && b.getMinX() >= -0.5 && b.getMinY() >= -0.5
                    && b.getMaxX() <= sw + 0.5 && b.getMaxY() <= sh + 0.5;
            result.putObject("bounds")
                    .put("x", round1(b.getMinX()))
                    .put("y", round1(b.getMinY()))
                    .put("width", round1(b.getWidth()))
                    .put("height", round1(b.getHeight()))
                    .put("inViewport", inViewport);
        }
        return result;
    }

    private static double round1(double v) {
        return Math.round(v * 10.0) / 10.0;
    }

    ObjectNode perform(String tool, JsonNode args) {
        if (tool.equals("resize_window")) {
            return resizeWindow(args.get("width").asInt(), args.get("height").asInt());
        }
        if (tool.equals("client_state")) {
            return clientState(args.path("profile").asText(""), null);
        }
        String id = args.path("id").asText();
        List<Node> matches = id.isEmpty() ? List.of() : nodes.stream().filter(n -> id.equals(n.getId())).toList();
        if (matches.size() > 1) {
            return error("ambiguous", "Multiple controls share id '" + id + "'. Inspect the tree to diagnose duplicate IDs.");
        }
        Node node = matches.isEmpty() ? null : matches.getFirst();
        if (args.has("ref") && (node == null || !ref(node).equals(args.get("ref").asText()))) {
            return error("stale", "Control '" + id + "' was recreated since the last inspect. Re-inspect to get a fresh ref.");
        }
        if (args.has("state")) return check(node, args);
        if (node == null && args.has("id")) {
            return error("missing", "No control with id '" + id + "' in " + windowName() + ". Call inspect to see available IDs.");
        }
        ObjectNode result = instance.objectNode().put("ok", true);
        if (tool.equals("inspect")) {
            boolean includeBounds = args.path("includeBounds").asBoolean(false);
            boolean includeDetails = args.path("includeItemDetails").asBoolean(false);
            int width = (int) Math.round(app.scene().getWidth());
            int height = (int) Math.round(app.scene().getHeight());
            result.put("window", windowName())
                    .put("windowWidth", width)
                    .put("windowHeight", height)
                    .put("narrow", width > 0 && width < 640);
            if (dialog != null) result.put("dialog", dialog.getId());
            Node focus = app.scene().getFocusOwner();
            if (focus != null && focus.getId() != null) result.put("focus", focus.getId());
            ArrayNode elements = result.putArray("elements");
            for (Node n : nodes) {
                if (node == null || inside(n, node)) elements.add(describe(n, includeBounds, includeDetails));
            }
            return result;
        }
        String reason = blocked(node);
        if (reason != null) return error(reason, blockedHint(node, reason));
        switch (tool) {
            case "click" -> {
                if (node instanceof ButtonBase button) button.fire();
                else if (node instanceof TextInputControl) node.requestFocus();
                else return error("wrong_control", "click supports buttons, checkboxes, hyperlinks and text inputs.");
            }
            case "type_text" -> {
                if ("address".equals(id)) {
                    return error("locked_address", "Test session address is locked to the isolated loopback server.");
                }
                if (!(node instanceof TextInputControl input) || !input.isEditable()) {
                    return error("wrong_control", "Control '" + id + "' is not an editable text input.");
                }
                input.requestFocus();
                input.setText(args.get("text").asText());
                input.end();
            }
            case "press_key" -> {
                String key = args.get("key").asText();
                if (key.equals("Ctrl+A") && !(node instanceof TextInputControl)) {
                    return error("wrong_control", "Ctrl+A is supported only on text input controls.");
                }
                KeyCode code = parseKeyCode(key);
                boolean shift = key.startsWith("Shift+");
                boolean ctrl = key.startsWith("Ctrl+");
                node.requestFocus();
                if (key.equals("Ctrl+A") && node instanceof TextInputControl input) {
                    input.selectAll();
                }
                node.fireEvent(new KeyEvent(KeyEvent.KEY_PRESSED, "", "", code, shift, ctrl, false, false));
                node.fireEvent(new KeyEvent(KeyEvent.KEY_RELEASED, "", "", code, shift, ctrl, false, false));
            }
            case "select", "scroll" -> {
                boolean activate = args.path("activate").asBoolean(false);
                if (node instanceof ListView<?> list) {
                    int index = resolveListIndex(list, args);
                    if (index == -2) return error("not_found", "No item matching value in list '" + id + "'.");
                    if (index < 0 || index >= list.getItems().size()) {
                        return error("bad_index", "Index " + index + " is out of range (size=" + list.getItems().size() + ").");
                    }
                    list.scrollTo(index);
                    if (tool.equals("select")) {
                        boolean alreadySelected = list.getSelectionModel().getSelectedIndex() == index;
                        list.getSelectionModel().select(index);
                        if (activate) {
                            list.requestFocus();
                            if ("userList".equals(id)) {
                                list.fireEvent(new KeyEvent(KeyEvent.KEY_PRESSED, "", "", KeyCode.ENTER, false, false, false, false));
                                list.fireEvent(new KeyEvent(KeyEvent.KEY_RELEASED, "", "", KeyCode.ENTER, false, false, false, false));
                            } else {
                                fireListClick(list, "chatList".equals(id) ? 1 : 2);
                            }
                        } else if (alreadySelected && "chatList".equals(id)) {
                            fireListClick(list, 1);
                        }
                    }
                } else if (node instanceof ChoiceBox<?> choice && tool.equals("select")) {
                    int index = resolveChoiceIndex(choice, args);
                    if (index == -2) return error("not_found", "No choice matching value in '" + id + "'.");
                    if (index < 0 || index >= choice.getItems().size()) {
                        return error("bad_index", "Index " + index + " is out of range (size=" + choice.getItems().size() + ").");
                    }
                    choice.getSelectionModel().select(index);
                } else {
                    return error("wrong_control", "Control '" + id + "' is not a " + (tool.equals("scroll") ? "ListView" : "ListView or ChoiceBox") + ".");
                }
            }
            default -> {
                return error("unknown_tool");
            }
        }
        return result;
    }

    private static void fireListClick(ListView<?> list, int clickCount) {
        list.fireEvent(new MouseEvent(MouseEvent.MOUSE_CLICKED, 4, 4, 4, 4, MouseButton.PRIMARY, clickCount,
                false, false, false, false, false, false, false, true, false, false, null));
    }

    private static int resolveListIndex(ListView<?> list, JsonNode args) {
        if (args.has("index")) return args.get("index").asInt();
        String expected = args.get("value").asText();
        Map<Integer, String> serverLabels = "servers".equals(list.getId()) ? visibleServerLabels(list) : Map.of();
        for (int i = 0; i < list.getItems().size(); i++) {
            String text = item(list.getItems().get(i));
            if (text.isEmpty() && serverLabels.containsKey(i)) text = serverLabels.get(i);
            if (expected.equals(text)) return i;
        }
        return -2;
    }

    @SuppressWarnings("unchecked")
    private static <T> int resolveChoiceIndex(ChoiceBox<T> choice, JsonNode args) {
        if (args.has("index")) return args.get("index").asInt();
        String expected = args.get("value").asText();
        StringConverter<T> converter = choice.getConverter();
        for (int i = 0; i < choice.getItems().size(); i++) {
            T val = choice.getItems().get(i);
            if (expected.equals(item(val))) return i;
            if (converter != null && expected.equals(converter.toString(val))) return i;
        }
        return -2;
    }

    private static KeyCode parseKeyCode(String key) {
        String base = key.substring(key.lastIndexOf('+') + 1);
        return switch (base) {
            case "BackSpace" -> KeyCode.BACK_SPACE;
            case "PageUp" -> KeyCode.PAGE_UP;
            case "PageDown" -> KeyCode.PAGE_DOWN;
            default -> KeyCode.valueOf(base.toUpperCase(Locale.ROOT));
        };
    }

    private ObjectNode resizeWindow(int width, int height) {
        Stage stage = app.stage();
        if (stage == null) return error("missing", "Client stage is not open.");
        stage.setWidth(width);
        stage.setHeight(height);
        Parent root = app.scene().getRoot();
        root.applyCss();
        root.layout();
        int actualW = (int) Math.round(app.scene().getWidth());
        int actualH = (int) Math.round(app.scene().getHeight());
        return instance.objectNode()
                .put("ok", true)
                .put("window", windowName())
                .put("windowWidth", actualW)
                .put("windowHeight", actualH)
                .put("narrow", actualW > 0 && actualW < 640);
    }

    record SnapshotData(ObjectNode meta, String base64Png) {
    }

    SnapshotData captureSnapshot() throws IOException {
        Parent root = app.scene().getRoot();
        root.applyCss();
        root.layout();
        WritableImage image = app.scene().snapshot(null);
        int width = Math.max(1, (int) Math.round(image.getWidth()));
        int height = Math.max(1, (int) Math.round(image.getHeight()));
        BufferedImage png = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        PixelReader pixels = image.getPixelReader();
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                png.setRGB(x, y, pixels.getArgb(x, y));
            }
        }
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ImageIO.write(png, "png", out);
        byte[] bytes = out.toByteArray();
        ObjectNode meta = instance.objectNode()
                .put("ok", true)
                .put("window", windowName())
                .put("width", width)
                .put("height", height)
                .put("narrow", width < 640)
                .put("bytes", bytes.length);
        if (dialog != null) meta.put("dialog", dialog.getId());
        return new SnapshotData(meta, Base64.getEncoder().encodeToString(bytes));
    }

    ObjectNode clientState(String profileName, ClientStore store) {
        int width = (int) Math.round(app.scene().getWidth());
        int height = (int) Math.round(app.scene().getHeight());
        ObjectNode result = instance.objectNode()
                .put("ok", true)
                .put("window", windowName())
                .put("windowWidth", width)
                .put("windowHeight", height)
                .put("narrow", width > 0 && width < 640);
        if (profileName != null && !profileName.isEmpty()) result.put("profile", profileName);
        if (dialog != null) result.put("dialog", dialog.getId());
        ObjectNode data = result.putObject("data");
        if (store != null) {
            ArrayNode saved = data.putArray("savedAccounts");
            for (ClientStore.Profile p : store.accounts()) {
                saved.addObject()
                        .put("username", p.username())
                        .put("serverName", p.server().name())
                        .put("authority", p.address().authority())
                        .put("scheme", p.address().scheme())
                        .put("usable", p.usable());
            }
        }
        if (app.scene().getRoot() instanceof MainView main) {
            Messenger m = main.messenger();
            data.put("username", m.username());
            if (m.role() != null) data.put("role", m.role());
            data.put("connectionState", m.state().name());
            if (m.problem() != null) {
                ObjectNode prob = data.putObject("problem").put("code", m.problem().problem().name());
                if (m.problem().detail() != null) prob.put("detail", m.problem().detail());
            }
            ArrayNode feats = data.putArray("features");
            m.features().forEach(feats::add);
            data.put("unreadTotal", m.unreadTotal());
            ArrayNode chats = data.putArray("chats");
            for (ChatSummary chat : m.chats()) {
                ObjectNode c = chats.addObject()
                        .put("id", chat.id())
                        .put("title", Ui.title(chat))
                        .put("kind", chat.kind())
                        .put("unreadCount", chat.unreadCount())
                        .put("memberCount", chat.memberCount());
                if (chat.owner() != null) c.put("owner", chat.owner());
                ArrayNode members = c.putArray("members");
                chat.members().forEach(members::add);
            }
            ArrayNode boards = data.putArray("boards");
            for (BoardSummary b : m.boards().list()) {
                boards.addObject()
                        .put("id", b.id())
                        .put("chatId", b.chatId())
                        .put("title", b.title())
                        .put("template", b.template())
                        .put("version", b.version())
                        .put("cardCount", b.cardCount())
                        .put("doneCount", b.doneCount());
            }
            Node chatListNode = app.scene().lookup("#chatList");
            if (chatListNode instanceof ListView<?> list && list.getSelectionModel().getSelectedItem() instanceof ChatSummary selected) {
                data.put("selectedChatId", selected.id());
                Messenger.Conversation conv = m.conversation(selected.id());
                data.put("selectedChatLoaded", conv.loaded()).put("selectedChatHasOlder", conv.hasOlder());
                ArrayNode msgs = data.putArray("selectedChatMessages");
                for (Messenger.Line line : conv.lines()) {
                    ObjectNode l = msgs.addObject()
                            .put("author", line.author())
                            .put("text", line.text())
                            .put("delivery", line.delivery().name());
                    if (line.messageId() != null) l.put("messageId", line.messageId());
                    if (line.localId() != null) l.put("localId", line.localId());
                    if (line.failureCode() != null) l.put("failureCode", line.failureCode());
                }
            }
        }
        return result;
    }

    ObjectNode summary(String clientId, String profileName) {
        ObjectNode out = instance.objectNode()
                .put("client", clientId)
                .put("profile", profileName)
                .put("window", windowName());
        if (dialog != null) out.put("dialog", dialog.getId());
        if (app.scene().getRoot() instanceof MainView main) {
            Messenger m = main.messenger();
            out.put("username", m.username())
                    .put("connectionState", m.state().name());
            if (m.role() != null) out.put("role", m.role());
        }
        return out;
    }

    private String windowName() {
        return app.scene().getRoot().getClass().getSimpleName();
    }

    private ObjectNode check(Node node, JsonNode args) {
        String state = args.get("state").asText();
        String value = args.path("value").asText();
        if (McpTools.SCENE_STATES.contains(state)) {
            String actualVal = state.equals("window") ? windowName() : (dialog == null ? "" : dialog.getId());
            boolean ok = actualVal.equals(value);
            ObjectNode result = ok ? instance.objectNode().put("ok", true) : error("mismatch");
            ObjectNode actual = instance.objectNode()
                    .put("present", true)
                    .put("text", actualVal);
            result.set("actual", actual);
            result.putObject("expected").put("state", state).put("value", value);
            result.put("window", windowName());
            if (dialog != null) result.put("dialog", dialog.getId());
            return result;
        }
        if (node instanceof PasswordField && args.has("value")) return error("protected");
        ObjectNode actual = describe(node, false, false);
        boolean ok = switch (state) {
            case "absent" -> node == null;
            case "hidden" -> node != null && !visible(node);
            case "disabled" -> node != null && blocked(node) != null;
            case "text", "selected" -> actual.path(state).isTextual() && actual.get(state).asText().equals(value);
            case "contains" -> actual.path("text").isTextual() && actual.get("text").asText().contains(value);
            case "item" -> actual.path("items").valueStream().anyMatch(v -> v.asText().equals(value));
            case "item_contains" -> actual.path("items").valueStream().anyMatch(v -> v.asText().contains(value));
            case "count" -> actual.has("items") && actual.get("items").size() == Integer.parseInt(value);
            default -> actual.path(state).asBoolean();
        };
        ObjectNode result = ok ? instance.objectNode().put("ok", true) : error("mismatch");
        result.set("actual", actual);
        ObjectNode expected = result.putObject("expected").put("id", args.get("id").asText()).put("state", state);
        if (args.has("value") && !"password".equals(args.get("id").asText())) expected.put("value", value);
        return result;
    }

    static ObjectNode error(String code) {
        return instance.objectNode().put("ok", false).put("error", code);
    }

    static ObjectNode error(String code, String hint) {
        ObjectNode node = error(code);
        if (hint != null && !hint.isBlank()) node.put("hint", hint);
        return node;
    }
}
