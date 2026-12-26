package org.milk13.joint.protocol;

import java.util.List;
import java.util.Map;

public final class BoardTemplates {
    public record Column(String key, String title, boolean done) {
    }

    private static final Column TODO = new Column("todo", "To do", false);
    private static final Column WORK = new Column("in_progress", "In progress", false);
    private static final Column DONE = new Column("done", "Done", true);

    public static final Map<String, List<Column>> ALL = Map.of(
            "kanban", List.of(TODO, WORK, DONE),
            "scrum", List.of(new Column("backlog", "Backlog", false), TODO, WORK,
                    new Column("review", "Review", false), DONE),
            "waterfall", List.of(new Column("requirements", "Requirements", false),
                    new Column("design", "Design", false), new Column("implementation", "Implementation", false),
                    new Column("verification", "Verification", false), new Column("maintenance", "Maintenance", false)),
            "empty", List.of());

    private BoardTemplates() {
    }
}
