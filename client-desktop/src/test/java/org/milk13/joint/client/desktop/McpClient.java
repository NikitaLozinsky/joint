package org.milk13.joint.client.desktop;

import static com.fasterxml.jackson.databind.node.JsonNodeFactory.instance;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.ButtonBase;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ChoiceBox;
import javafx.scene.control.Labeled;
import javafx.scene.control.ListView;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextInputControl;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import org.milk13.joint.client.desktop.chat.ChatView;
import org.milk13.joint.client.jvm.ClientStore;
import org.milk13.joint.protocol.api.ChatSummary;
import org.milk13.joint.protocol.api.UserSummary;

/** One fresh view of the scene per command. Lookup, validation and action share a single FX turn. */
final class McpClient {
    private static final Object REF = new Object();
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
            if (Set.of("settingsSheet", "peopleSheet", "userSheet").contains(id) && visible(node)) dialog = node;
        }
        // Never inspect text-field skin children or duplicate list contents via virtual cells.
        if (node instanceof TextInputControl || node instanceof Labeled || node instanceof ChoiceBox<?>) return;
        if (node instanceof Parent parent) {
            for (Node child : parent.getChildrenUnmodifiable()) collect(child);
        }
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

    private static String ref(Node node) {
        return (String) node.getProperties().computeIfAbsent(REF, ignored -> UUID.randomUUID().toString());
    }

    private static String item(Object value) {
        // No generic toString: profiles and future DTOs can contain credentials.
        return switch (value) {
            case String s -> s;
            case ChatView.Row row -> row.isEarlierLink() ? "" : row.line().text();
            case ChatSummary chat -> Ui.title(chat);
            case UserSummary user -> user.username();
            case ClientStore.Profile profile -> profile.username();
            case null, default -> "";
        };
    }

    private ObjectNode describe(Node node) {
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
            var items = result.putArray("items");
            choice.getItems().forEach(value -> items.add(item(value)));
        }
        if (node instanceof ListView<?> list) {
            result.put("selected", item(list.getSelectionModel().getSelectedItem()));
            var items = result.putArray("items");
            list.getItems().forEach(value -> items.add(item(value)));
        }
        return result;
    }

    ObjectNode perform(String tool, JsonNode args) {
        String id = args.path("id").asText();
        List<Node> matches = nodes.stream().filter(n -> id.equals(n.getId())).toList();
        if (matches.size() > 1) return error("ambiguous");
        Node node = matches.isEmpty() ? null : matches.getFirst();
        if (args.has("ref") && (node == null || !ref(node).equals(args.get("ref").asText()))) return error("stale");
        if (args.has("state")) return check(node, args);
        if (node == null && args.has("id")) return error("missing");
        ObjectNode result = instance.objectNode().put("ok", true);
        if (tool.equals("inspect")) {
            result.put("window", app.scene().getRoot().getClass().getSimpleName());
            if (dialog != null) result.put("dialog", dialog.getId());
            Node focus = app.scene().getFocusOwner();
            if (focus != null && focus.getId() != null) result.put("focus", focus.getId());
            var elements = result.putArray("elements");
            for (Node n : nodes) if (node == null || inside(n, node)) elements.add(describe(n));
            return result;
        }
        String reason = blocked(node);
        if (reason != null) return error(reason);
        int index = args.path("index").asInt();
        switch (tool) {
            case "click" -> {
                if (node instanceof ButtonBase button) button.fire();
                else if (node instanceof TextInputControl) node.requestFocus();
                else return error("wrong_control");
            }
            case "type_text" -> {
                if ("address".equals(id)) return error("locked_address");
                if (!(node instanceof TextInputControl input) || !input.isEditable()) return error("wrong_control");
                input.requestFocus();
                input.setText(args.get("text").asText());
                input.end();
            }
            case "press_key" -> {
                String key = args.get("key").asText();
                if (key.equals("Ctrl+A") && !(node instanceof TextInputControl)) return error("wrong_control");
                KeyCode code = KeyCode.valueOf(key.substring(key.lastIndexOf('+') + 1).toUpperCase(java.util.Locale.ROOT));
                node.requestFocus();
                node.fireEvent(new KeyEvent(KeyEvent.KEY_PRESSED, "", "", code, key.startsWith("Shift+"),
                        key.startsWith("Ctrl+"), false, false));
            }
            case "select", "scroll" -> {
                if (node instanceof ListView<?> list) {
                    if (index >= list.getItems().size()) return error("bad_index");
                    list.scrollTo(index);
                    if (tool.equals("select")) list.getSelectionModel().select(index);
                } else if (node instanceof ChoiceBox<?> choice && tool.equals("select")) {
                    if (index >= choice.getItems().size()) return error("bad_index");
                    choice.getSelectionModel().select(index);
                } else return error("wrong_control");
            }
            default -> { return error("unknown_tool"); }
        }
        return result;
    }

    private ObjectNode check(Node node, JsonNode args) {
        String state = args.get("state").asText();
        String value = args.path("value").asText();
        if (node instanceof PasswordField && args.has("value")) return error("protected");
        ObjectNode actual = describe(node);
        boolean ok = switch (state) {
            case "absent" -> node == null;
            case "hidden" -> node != null && !visible(node);
            case "disabled" -> node != null && blocked(node) != null;
            case "text", "selected" -> actual.path(state).isTextual() && actual.get(state).asText().equals(value);
            case "item" -> actual.path("items").valueStream().anyMatch(v -> v.asText().equals(value));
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
}
