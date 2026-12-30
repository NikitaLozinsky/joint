package org.milk13.joint.protocol.api;

import com.fasterxml.jackson.annotation.JsonProperty;

/** Request body of {@code PUT /api/admin/settings}; {@code null} fields are left unchanged (C5). */
public record UpdateServerSettingsRequest(
        @JsonProperty("serverName") String serverName,
        @JsonProperty("registration") String registration,
        @JsonProperty("defaultRole") String defaultRole,
        @JsonProperty("maxUploadBytes") Long maxUploadBytes) {
}
