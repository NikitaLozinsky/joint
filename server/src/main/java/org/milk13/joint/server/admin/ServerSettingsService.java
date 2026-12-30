package org.milk13.joint.server.admin;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.milk13.joint.protocol.ErrorCodes;
import org.milk13.joint.protocol.ProtocolConstants;
import org.milk13.joint.protocol.ProtocolConstants.RegistrationModes;
import org.milk13.joint.protocol.ProtocolConstants.SettingKeys;
import org.milk13.joint.protocol.Roles;
import org.milk13.joint.protocol.api.ServerSettings;
import org.milk13.joint.protocol.api.UpdateServerSettingsRequest;
import org.milk13.joint.server.auth.AuthException;
import org.milk13.joint.server.auth.User;
import org.milk13.joint.server.auth.UserRepository;
import org.milk13.joint.server.config.JointProperties;
import org.springframework.boot.context.properties.source.ConfigurationProperty;
import org.springframework.boot.context.properties.source.ConfigurationPropertyName;
import org.springframework.boot.context.properties.source.ConfigurationPropertySource;
import org.springframework.boot.context.properties.source.ConfigurationPropertySources;
import org.springframework.core.env.ConfigurableEnvironment;
import org.springframework.core.env.PropertySource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Effective server settings with D14 source precedence:
 * <ol>
 *   <li>Explicit configuration (CLI arguments, environment variables, system properties, external files) — locked read-only</li>
 *   <li>Values persisted in {@code server_settings} by the owner</li>
 *   <li>Bundled {@code application.yml} defaults</li>
 * </ol>
 */
@Service
public class ServerSettingsService {

    private static final List<String> ALL_KEYS = List.of(
            SettingKeys.SERVER_NAME,
            SettingKeys.REGISTRATION,
            SettingKeys.DEFAULT_ROLE,
            SettingKeys.MAX_UPLOAD_BYTES);

    private static final Set<String> SUPPORTED_REGISTRATION = Set.of(
            RegistrationModes.OPEN,
            RegistrationModes.INVITE,
            RegistrationModes.CLOSED);

    private final JointProperties properties;
    private final ServerSettingsRepository repository;
    private final UserRepository users;
    private final AuditRepository audit;
    private final TransactionTemplate transaction;
    private final Set<String> lockedKeys;

    public ServerSettingsService(JointProperties properties,
                                 ServerSettingsRepository repository,
                                 UserRepository users,
                                 AuditRepository audit,
                                 TransactionTemplate transaction,
                                 ConfigurableEnvironment environment) {
        this.properties = properties;
        this.repository = repository;
        this.users = users;
        this.audit = audit;
        this.transaction = transaction;
        this.lockedKeys = detectLockedKeys(environment);
        validateStartupConfig();
    }

    private void validateStartupConfig() {
        if (!Roles.MEMBER.equals(properties.defaultRole()) && !Roles.GUEST.equals(properties.defaultRole())) {
            throw new IllegalStateException("Setting joint.default-role must be '" + Roles.MEMBER + "' or '"
                    + Roles.GUEST + "', but is '" + properties.defaultRole() + "'");
        }
        if (!SUPPORTED_REGISTRATION.contains(properties.registration())) {
            throw new IllegalStateException("Setting joint.registration must be one of " + SUPPORTED_REGISTRATION
                    + ", but is '" + properties.registration() + "'");
        }
        if (properties.serverName() == null || properties.serverName().isBlank()
                || properties.serverName().strip().length() > ProtocolConstants.MAX_SERVER_NAME_LENGTH) {
            throw new IllegalStateException("Setting joint.server-name must be 1.."
                    + ProtocolConstants.MAX_SERVER_NAME_LENGTH + " non-blank characters");
        }
        if (properties.maxUploadBytes() < ProtocolConstants.MIN_MAX_UPLOAD_BYTES
                || properties.maxUploadBytes() > ProtocolConstants.MAX_MAX_UPLOAD_BYTES) {
            throw new IllegalStateException("Setting joint.max-upload-bytes must be between "
                    + ProtocolConstants.MIN_MAX_UPLOAD_BYTES + " and " + ProtocolConstants.MAX_MAX_UPLOAD_BYTES);
        }
    }

    public ServerSettings current() {
        Map<String, String> stored = repository.findAll();
        String serverName = resolveString(SettingKeys.SERVER_NAME, properties.serverName().strip(), stored);
        String registration = resolveRegistration(stored);
        String defaultRole = resolveDefaultRole(stored);
        long maxUploadBytes = resolveMaxUploadBytes(stored);
        return new ServerSettings(serverName, registration, defaultRole, maxUploadBytes, List.copyOf(lockedKeys));
    }

    public String serverName() {
        return current().serverName();
    }

    public String registration() {
        return current().registration();
    }

    public String defaultRole() {
        return current().defaultRole();
    }

    /** Updates unlocked settings; only the server owner may call this (C5). */
    public ServerSettings update(User actor, UpdateServerSettingsRequest request) {
        if (request == null) {
            throw new AuthException(ErrorCodes.BAD_REQUEST, "Settings request body is required");
        }
        return transaction.execute(status -> {
            if (!Roles.OWNER.equals(users.roleOf(actor.id()))) {
                throw new AuthException(ErrorCodes.FORBIDDEN, "Only the server owner may change server settings");
            }
            ServerSettings before = current();
            List<String> changes = new ArrayList<>();
            Instant now = Instant.now().truncatedTo(ChronoUnit.MILLIS);

            if (request.serverName() != null) {
                String value = request.serverName().strip();
                if (value.isEmpty() || value.length() > ProtocolConstants.MAX_SERVER_NAME_LENGTH) {
                    throw new AuthException(ErrorCodes.BAD_REQUEST,
                            "serverName must be 1 to " + ProtocolConstants.MAX_SERVER_NAME_LENGTH + " characters");
                }
                if (!value.equals(before.serverName())) {
                    requireUnlocked(SettingKeys.SERVER_NAME);
                    repository.upsert(SettingKeys.SERVER_NAME, value, now, actor.id());
                    changes.add(SettingKeys.SERVER_NAME + "=" + value);
                }
            }
            if (request.registration() != null) {
                String value = request.registration().strip();
                if (!SUPPORTED_REGISTRATION.contains(value)) {
                    throw new AuthException(ErrorCodes.BAD_REQUEST,
                            "registration must be one of " + SUPPORTED_REGISTRATION);
                }
                if (!value.equals(before.registration())) {
                    requireUnlocked(SettingKeys.REGISTRATION);
                    repository.upsert(SettingKeys.REGISTRATION, value, now, actor.id());
                    changes.add(SettingKeys.REGISTRATION + "=" + value);
                }
            }
            if (request.defaultRole() != null) {
                String value = request.defaultRole().strip();
                if (!Roles.MEMBER.equals(value) && !Roles.GUEST.equals(value)) {
                    throw new AuthException(ErrorCodes.BAD_REQUEST,
                            "defaultRole must be '" + Roles.MEMBER + "' or '" + Roles.GUEST + "'");
                }
                if (!value.equals(before.defaultRole())) {
                    requireUnlocked(SettingKeys.DEFAULT_ROLE);
                    repository.upsert(SettingKeys.DEFAULT_ROLE, value, now, actor.id());
                    changes.add(SettingKeys.DEFAULT_ROLE + "=" + value);
                }
            }
            if (request.maxUploadBytes() != null) {
                long value = request.maxUploadBytes();
                if (value < ProtocolConstants.MIN_MAX_UPLOAD_BYTES || value > ProtocolConstants.MAX_MAX_UPLOAD_BYTES) {
                    throw new AuthException(ErrorCodes.BAD_REQUEST,
                            "maxUploadBytes must be between " + ProtocolConstants.MIN_MAX_UPLOAD_BYTES
                                    + " and " + ProtocolConstants.MAX_MAX_UPLOAD_BYTES);
                }
                if (value != before.maxUploadBytes()) {
                    requireUnlocked(SettingKeys.MAX_UPLOAD_BYTES);
                    repository.upsert(SettingKeys.MAX_UPLOAD_BYTES, Long.toString(value), now, actor.id());
                    changes.add(SettingKeys.MAX_UPLOAD_BYTES + "=" + value);
                }
            }

            if (!changes.isEmpty()) {
                audit.record(now, actor.id(), "settings.changed", "server", String.join(", ", changes));
            }
            return current();
        });
    }

    private void requireUnlocked(String key) {
        if (lockedKeys.contains(key)) {
            throw new AuthException(ErrorCodes.FORBIDDEN,
                    "Setting '" + key + "' is locked by server configuration");
        }
    }

    private String resolveString(String key, String configValue, Map<String, String> stored) {
        if (lockedKeys.contains(key)) {
            return configValue;
        }
        String dbValue = stored.get(key);
        return dbValue != null && !dbValue.isBlank() ? dbValue : configValue;
    }

    private String resolveRegistration(Map<String, String> stored) {
        if (lockedKeys.contains(SettingKeys.REGISTRATION)) {
            return properties.registration();
        }
        String dbValue = stored.get(SettingKeys.REGISTRATION);
        return dbValue != null && SUPPORTED_REGISTRATION.contains(dbValue) ? dbValue : properties.registration();
    }

    private String resolveDefaultRole(Map<String, String> stored) {
        if (lockedKeys.contains(SettingKeys.DEFAULT_ROLE)) {
            return properties.defaultRole();
        }
        String dbValue = stored.get(SettingKeys.DEFAULT_ROLE);
        return (Roles.MEMBER.equals(dbValue) || Roles.GUEST.equals(dbValue)) ? dbValue : properties.defaultRole();
    }

    private long resolveMaxUploadBytes(Map<String, String> stored) {
        if (lockedKeys.contains(SettingKeys.MAX_UPLOAD_BYTES)) {
            return properties.maxUploadBytes();
        }
        String dbValue = stored.get(SettingKeys.MAX_UPLOAD_BYTES);
        if (dbValue != null) {
            try {
                long parsed = Long.parseLong(dbValue);
                if (parsed >= ProtocolConstants.MIN_MAX_UPLOAD_BYTES
                        && parsed <= ProtocolConstants.MAX_MAX_UPLOAD_BYTES) {
                    return parsed;
                }
            } catch (NumberFormatException ignored) {
                // fall back to default
            }
        }
        return properties.maxUploadBytes();
    }

    private static Set<String> detectLockedKeys(ConfigurableEnvironment environment) {
        List<PropertySource<?>> external = new ArrayList<>();
        for (PropertySource<?> source : environment.getPropertySources()) {
            String name = source.getName();
            if (!name.contains("class path resource [application.yml]") && !name.equals("defaultProperties")) {
                external.add(source);
            }
        }
        Iterable<ConfigurationPropertySource> configSources = ConfigurationPropertySources.from(external);
        Set<String> locked = new LinkedHashSet<>();
        for (String key : ALL_KEYS) {
            ConfigurationPropertyName propertyName = ConfigurationPropertyName.of("joint." + key);
            for (ConfigurationPropertySource source : configSources) {
                ConfigurationProperty property = source.getConfigurationProperty(propertyName);
                if (property != null && property.getValue() != null && !property.getValue().toString().isBlank()) {
                    locked.add(key);
                    break;
                }
            }
        }
        return Collections.unmodifiableSet(locked);
    }
}
