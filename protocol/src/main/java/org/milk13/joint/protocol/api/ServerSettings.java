package org.milk13.joint.protocol.api;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Effective server settings returned by {@code GET /api/admin/settings} and {@code PUT /api/admin/settings} (C5).
 *
 * @param locked setting keys overridden by environment/CLI configuration (read-only via API, D14)
 */
public record ServerSettings(
        @JsonProperty("serverName") String serverName,
        @JsonProperty("registration") String registration,
        @JsonProperty("defaultRole") String defaultRole,
        @JsonProperty("maxUploadBytes") long maxUploadBytes,
        @JsonProperty("locked") List<String> locked) {

    public ServerSettings {
        locked = locked == null ? Collections.emptyList() : Collections.unmodifiableList(new ArrayList<>(locked));
    }
}
