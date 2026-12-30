package org.milk13.joint.protocol.api;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.time.Instant;

/** One entry from {@code GET /api/admin/audit} (C5). {@code actor} is {@code null} for system/startup actions. */
public record AuditEntry(
        @JsonProperty("id") long id,
        @JsonProperty("at") Instant at,
        @JsonProperty("actor") String actor,
        @JsonProperty("action") String action,
        @JsonProperty("target") String target,
        @JsonProperty("detail") String detail) {
}
