package org.milk13.joint.client.jvm;

import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.Optional;
import org.milk13.joint.client.core.ProbeResult;
import org.milk13.joint.client.core.ProbeResult.Decision;
import org.milk13.joint.client.core.ServerAddress;
import org.milk13.joint.client.jvm.ClientStore.SavedServer;
import org.milk13.joint.client.okhttp.OkHttpTransport;
import org.milk13.joint.protocol.ProtocolConstants;
import org.milk13.joint.protocol.api.ServerInfo;

/**
 * Shared C6 server trust evaluation for desktop and terminal clients: performs an anonymous
 * {@link OkHttpTransport#probe(String)}, compares with {@link ClientStore}, and commits the
 * trust decision only after explicit user confirmation.
 */
public final class ServerTrustCheck {

    private static final DateTimeFormatter DATE_UTC = DateTimeFormatter.ISO_LOCAL_DATE.withZone(ZoneOffset.UTC);

    public record Evaluation(
            ServerAddress resolved,
            ProbeResult probe,
            Decision decision,
            String savedFingerprint,
            boolean expired,
            boolean protocolMismatch
    ) {
        public boolean requiresPrompt() {
            return decision != Decision.TRUSTED || expired;
        }

        public boolean blocked() {
            return decision == Decision.DOWNGRADE;
        }

        public String expiredDateUtc() {
            return probe.certNotAfter() == null ? "" : DATE_UTC.format(probe.certNotAfter());
        }
    }

    private ServerTrustCheck() {
    }

    /** Probes the authority without secrets and computes the C6 trust decision against saved state. */
    public static Evaluation evaluate(ClientStore store, String rawInput) throws InterruptedException {
        ServerAddress parsed = ServerAddress.parse(rawInput);
        // Probe by authority when no explicit scheme was typed, or to detect TLS upgrades/downgrades.
        String probeInput = rawInput.contains("://") ? rawInput.strip() : parsed.authority();
        return evaluateInternal(store, parsed, probeInput);
    }

    /** Probes a chosen (discovered or saved) server by authority so TLS upgrades and downgrades are detected. */
    public static Evaluation evaluate(ClientStore store, ServerAddress target) throws InterruptedException {
        return evaluateInternal(store, target, target.authority());
    }

    private static Evaluation evaluateInternal(ClientStore store, ServerAddress parsed, String probeInput)
            throws InterruptedException {
        SavedServer saved = findSaved(store, parsed).orElse(null);
        String savedScheme = saved == null ? null : saved.scheme();
        String savedPin = saved == null ? null : saved.certSha256();

        ProbeResult probe = OkHttpTransport.probe(probeInput);
        Decision decision = probe.decision(savedScheme, savedPin);
        if (decision == Decision.UNREACHABLE) {
            return new Evaluation(parsed, probe, Decision.UNREACHABLE, savedPin, false, false);
        }

        ServerInfo info = probe.info();
        boolean mismatch = info != null && info.protocolVersion() != ProtocolConstants.PROTOCOL_VERSION;
        String displayName = info != null && info.name() != null && !info.name().isBlank()
                ? info.name() : parsed.name();
        ServerAddress resolved = new ServerAddress(displayName, parsed.host(), parsed.port(), probe.scheme());
        boolean expired = probe.certNotAfter() != null && probe.certNotAfter().isBefore(Instant.now());
        return new Evaluation(resolved, probe, decision, savedPin, expired, mismatch);
    }

    /** Persists the user's explicit trust decision in {@link ClientStore}. Never allows {@link Decision#DOWNGRADE}. */
    public static ServerAddress accept(ClientStore store, Evaluation evaluation) {
        return switch (evaluation.decision()) {
            case TRUSTED -> evaluation.resolved();
            case CONFIRM_CERTIFICATE, TLS_AVAILABLE, CERTIFICATE_CHANGED -> {
                SavedServer saved = store.confirmFingerprint(
                        evaluation.resolved(), evaluation.savedFingerprint(), evaluation.probe().certSha256());
                yield saved.address();
            }
            case CONFIRM_HTTP -> store.rememberServer(evaluation.resolved()).address();
            case DOWNGRADE -> throw new IllegalStateException("TLS downgrade cannot be accepted");
            case UNREACHABLE -> throw new IllegalStateException("Unreachable server cannot be accepted");
        };
    }

    /**
     * Matches saved servers by authority (host ignoring case + port) regardless of scheme, so a
     * bare {@code host:port} or {@code http://} input never bypasses a saved TLS pin. Prefers a
     * pinned/HTTPS record if both schemes exist for the same authority.
     */
    public static Optional<SavedServer> findSaved(ClientStore store, ServerAddress address) {
        SavedServer fallback = null;
        for (SavedServer server : store.servers()) {
            if (server.port() == address.port() && server.host().equalsIgnoreCase(address.host())) {
                if (server.certSha256() != null || server.address().secure()) {
                    return Optional.of(server);
                }
                if (fallback == null) {
                    fallback = server;
                }
            }
        }
        return Optional.ofNullable(fallback);
    }

    /** Returns the pinned SHA-256 hex fingerprint for the server, or {@code null} if not pinned. */
    public static String savedFingerprint(ClientStore store, ServerAddress address) {
        return findSaved(store, address).map(SavedServer::certSha256).orElse(null);
    }
}
