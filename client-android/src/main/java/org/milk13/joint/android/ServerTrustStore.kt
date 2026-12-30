package org.milk13.joint.android

import android.content.Context
import org.milk13.joint.client.core.ProbeResult
import org.milk13.joint.client.core.ProbeResult.Decision
import org.milk13.joint.client.core.ServerAddress
import org.milk13.joint.client.core.transport.PinnedTrust
import org.milk13.joint.client.okhttp.OkHttpTransport
import org.milk13.joint.protocol.ProtocolConstants
import java.net.URI
import java.nio.charset.StandardCharsets
import java.time.Instant
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Base64

data class SavedServerTrust(
    val authorityKey: String,
    val name: String,
    val host: String,
    val port: Int,
    val scheme: String,
    val certSha256: String?,
) {
    fun address(): ServerAddress = ServerAddress(name, host, port, scheme)
}

data class AndroidTrustEvaluation(
    val resolved: ServerAddress,
    val probe: ProbeResult,
    val decision: Decision,
    val savedFingerprint: String?,
    val expired: Boolean,
    val protocolMismatch: Boolean,
) {
    val requiresPrompt: Boolean
        get() = decision != Decision.TRUSTED || expired

    val blocked: Boolean
        get() = decision == Decision.DOWNGRADE

    val expiredDateUtc: String
        get() = probe.certNotAfter()?.let { DATE_UTC.format(it) }.orEmpty()

    companion object {
        private val DATE_UTC: DateTimeFormatter = DateTimeFormatter.ISO_LOCAL_DATE.withZone(ZoneOffset.UTC)
    }
}

/**
 * Persistent C6 server trust and TLS fingerprint store for Android (card 13.2).
 *
 * <p>Matches saved entries by canonical {@code host:port} regardless of scheme so that a bare
 * {@code host:port} or {@code http://} input never bypasses a pinned HTTPS server.
 */
class ServerTrustStore(
    private val storage: KeyValueStorage,
) {

    constructor(context: Context) : this(
        SharedPreferencesStorage(
            context.getSharedPreferences(TRUST_PREFS_NAME, Context.MODE_PRIVATE),
        ),
    )

    @Synchronized
    fun findByAuthority(host: String, port: Int): SavedServerTrust? {
        val key = authorityKey(host, port)
        val raw = storage.getString(KEY_PREFIX + key) ?: return null
        return parse(key, raw)
    }

    @Synchronized
    fun findByAuthority(address: ServerAddress): SavedServerTrust? =
        findByAuthority(address.host(), address.port())

    /** Pin resolver wired into [OkHttpTransport.withPins]: matches HTTP(S) and WS(S) by authority. */
    @Synchronized
    fun fingerprintFor(uri: URI): String? {
        val host = uri.host ?: return null
        val tls = uri.scheme.equals("https", ignoreCase = true) || uri.scheme.equals("wss", ignoreCase = true)
        val port = if (uri.port == -1) (if (tls) 443 else 80) else uri.port
        return findByAuthority(host, port)?.certSha256
    }

    @Synchronized
    fun savedFingerprint(address: ServerAddress): String? {
        if (!address.secure()) return null
        return findByAuthority(address)?.certSha256
    }

    /** Commits a confirmed TLS fingerprint after explicit user confirmation (C6). */
    @Synchronized
    fun confirmFingerprint(address: ServerAddress, previousPin: String?, newPin: String): SavedServerTrust {
        require(address.secure()) { "A TLS certificate pin requires HTTPS" }
        val canonicalPin = PinnedTrust(newPin).sha256Hex()
        val key = authorityKey(address.host(), address.port())
        val existing = findByAuthority(address.host(), address.port())
        check(existing?.certSha256 == previousPin) {
            "Saved certificate changed while awaiting confirmation"
        }
        val saved = SavedServerTrust(key, address.name(), address.host(), address.port(), ServerAddress.HTTPS, canonicalPin)
        storage.putString(KEY_PREFIX + key, serialize(saved))
        return saved
    }

    /** Records explicit user confirmation of unencrypted HTTP test mode; never downgrades TLS. */
    @Synchronized
    fun rememberHttp(address: ServerAddress): SavedServerTrust {
        val key = authorityKey(address.host(), address.port())
        val existing = findByAuthority(address.host(), address.port())
        check(existing == null || (existing.certSha256 == null && existing.scheme != ServerAddress.HTTPS)) {
            "Cannot downgrade a TLS-trusted server to HTTP"
        }
        val saved = SavedServerTrust(key, address.name(), address.host(), address.port(), ServerAddress.HTTP, null)
        storage.putString(KEY_PREFIX + key, serialize(saved))
        return saved
    }

    /** Runs an anonymous C6 probe (zero secrets) and computes the trust decision against stored pins. */
    fun evaluate(rawInput: String, probeFn: (String) -> ProbeResult = OkHttpTransport::probe): AndroidTrustEvaluation {
        val parsed = ServerAddress.parse(rawInput)
        val probeInput = if (rawInput.contains("://")) rawInput.trim() else parsed.authority()
        return evaluateInternal(parsed, probeInput, probeFn)
    }

    fun evaluate(target: ServerAddress, probeFn: (String) -> ProbeResult = OkHttpTransport::probe): AndroidTrustEvaluation =
        evaluateInternal(target, target.authority(), probeFn)

    private fun evaluateInternal(
        parsed: ServerAddress,
        probeInput: String,
        probeFn: (String) -> ProbeResult,
    ): AndroidTrustEvaluation {
        val saved = findByAuthority(parsed)
        val savedScheme = saved?.scheme
        val savedPin = saved?.certSha256

        val probe = probeFn(probeInput)
        val decision = probe.decision(savedScheme, savedPin)
        if (decision == Decision.UNREACHABLE) {
            return AndroidTrustEvaluation(parsed, probe, Decision.UNREACHABLE, savedPin, false, false)
        }
        val info = probe.info()
        val mismatch = info != null && info.protocolVersion() != ProtocolConstants.PROTOCOL_VERSION
        val displayName = info?.name()?.takeIf { it.isNotBlank() } ?: parsed.name()
        val resolved = ServerAddress(displayName, parsed.host(), parsed.port(), probe.scheme())
        val expired = probe.certNotAfter()?.isBefore(Instant.now()) == true
        return AndroidTrustEvaluation(resolved, probe, decision, savedPin, expired, mismatch)
    }

    /** Persists the user's explicit trust confirmation. Never accepts [Decision.DOWNGRADE]. */
    fun accept(eval: AndroidTrustEvaluation): ServerAddress {
        return when (eval.decision) {
            Decision.TRUSTED -> eval.resolved
            Decision.CONFIRM_CERTIFICATE, Decision.TLS_AVAILABLE, Decision.CERTIFICATE_CHANGED ->
                confirmFingerprint(eval.resolved, eval.savedFingerprint, eval.probe.certSha256()).address()
            Decision.CONFIRM_HTTP -> rememberHttp(eval.resolved).address()
            Decision.DOWNGRADE -> throw IllegalStateException("TLS downgrade cannot be accepted")
            Decision.UNREACHABLE -> throw IllegalStateException("Unreachable server cannot be accepted")
        }
    }

    companion object {
        const val TRUST_PREFS_NAME = "joint_server_trust"
        private const val KEY_PREFIX = "srv."

        fun authorityKey(host: String, port: Int): String = "${host.lowercase()}:$port"

        private fun serialize(entry: SavedServerTrust): String {
            fun b64(s: String) = Base64.getEncoder().encodeToString(s.toByteArray(StandardCharsets.UTF_8))
            return listOf(
                b64(entry.name),
                b64(entry.host),
                entry.port.toString(),
                b64(entry.scheme),
                entry.certSha256.orEmpty(),
            ).joinToString("|")
        }

        private fun parse(key: String, raw: String): SavedServerTrust? {
            val parts = raw.split('|')
            if (parts.size != 5) return null
            return try {
                fun unb64(s: String) = String(Base64.getDecoder().decode(s), StandardCharsets.UTF_8)
                val name = unb64(parts[0])
                val host = unb64(parts[1])
                val port = parts[2].toInt()
                val scheme = unb64(parts[3])
                val pin = parts[4].takeIf { it.isNotEmpty() }
                if (pin != null) {
                    if (scheme != ServerAddress.HTTPS) return null
                    PinnedTrust(pin)
                }
                if (authorityKey(host, port) != key) return null
                SavedServerTrust(key, name, host, port, scheme, pin)
            } catch (_: Exception) {
                null
            }
        }
    }
}
