package org.milk13.joint.android

import android.content.Context
import android.content.SharedPreferences
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import org.milk13.joint.client.core.ServerAddress
import java.nio.charset.StandardCharsets
import java.security.GeneralSecurityException
import java.security.KeyStore
import java.util.Base64
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Cryptographic primitive for [TokenVault] (pitfall A10). Production uses [AndroidKeystoreCipher]
 * backed by an AES-256-GCM key in {@code AndroidKeyStore}; unit tests can inject a test cipher to
 * simulate key loss and corruption deterministically.
 */
interface TokenCipher {
    fun encrypt(plaintext: ByteArray): ByteArray
    fun decrypt(blob: ByteArray): ByteArray?
    fun deleteKey()
}

/** Direct Android Keystore AES-256-GCM cipher (no deprecated security-crypto library, pitfall A10). */
class AndroidKeystoreCipher(
    private val alias: String = DEFAULT_ALIAS,
) : TokenCipher {

    override fun encrypt(plaintext: ByteArray): ByteArray {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
        val iv = cipher.iv
        require(iv.size in 1..255) { "Unexpected GCM IV length: ${iv.size}" }
        val ciphertext = cipher.doFinal(plaintext)
        return ByteArray(1 + iv.size + ciphertext.size).apply {
            this[0] = iv.size.toByte()
            System.arraycopy(iv, 0, this, 1, iv.size)
            System.arraycopy(ciphertext, 0, this, 1 + iv.size, ciphertext.size)
        }
    }

    override fun decrypt(blob: ByteArray): ByteArray? {
        if (blob.size < 2) return null
        val ivLen = blob[0].toInt() and 0xFF
        if (ivLen < 12 || blob.size <= 1 + ivLen) return null
        val key = getExistingKey() ?: return null
        return try {
            val iv = blob.copyOfRange(1, 1 + ivLen)
            val ciphertext = blob.copyOfRange(1 + ivLen, blob.size)
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(TAG_BITS, iv))
            cipher.doFinal(ciphertext)
        } catch (_: GeneralSecurityException) {
            null
        } catch (_: RuntimeException) {
            null
        }
    }

    override fun deleteKey() {
        try {
            val keyStore = KeyStore.getInstance(KEYSTORE_PROVIDER).apply { load(null) }
            if (keyStore.containsAlias(alias)) {
                keyStore.deleteEntry(alias)
            }
        } catch (_: Exception) {
        }
    }

    private fun getExistingKey(): SecretKey? {
        return try {
            val keyStore = KeyStore.getInstance(KEYSTORE_PROVIDER).apply { load(null) }
            val entry = keyStore.getEntry(alias, null) as? KeyStore.SecretKeyEntry
            entry?.secretKey
        } catch (_: Exception) {
            null
        }
    }

    private fun getOrCreateKey(): SecretKey {
        getExistingKey()?.let { return it }
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KEYSTORE_PROVIDER)
        val spec = KeyGenParameterSpec.Builder(
            alias,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .setRandomizedEncryptionRequired(true)
            .build()
        generator.init(spec)
        return generator.generateKey()
    }

    companion object {
        const val DEFAULT_ALIAS = "joint_token_vault_v1"
        private const val KEYSTORE_PROVIDER = "AndroidKeyStore"
        private const val TRANSFORMATION = "AES/GCM/NoPadding"
        private const val TAG_BITS = 128
    }
}

/** Minimal key-value storage abstraction so [TokenVault] is testable on both JVM and Android. */
interface KeyValueStorage {
    fun getString(key: String): String?
    fun putString(key: String, value: String)
    fun remove(key: String)
    fun keys(): Set<String>
}

class SharedPreferencesStorage(private val prefs: SharedPreferences) : KeyValueStorage {
    override fun getString(key: String): String? = prefs.getString(key, null)
    override fun putString(key: String, value: String) {
        prefs.edit().putString(key, value).apply()
    }
    override fun remove(key: String) {
        prefs.edit().remove(key).apply()
    }
    override fun keys(): Set<String> = prefs.all.keys.toSet()
}

/**
 * Non-secret summary of a saved account session for display in UI lists (T7: never contains token).
 */
data class SavedSessionMeta(
    val accountKey: String,
    val serverKey: String,
    val address: ServerAddress,
    val username: String,
    val savedAtMillis: Long,
)

/**
 * Restored decrypted session credentials. Never prints the token in [toString] (T7).
 */
class RestoredSession(
    val accountKey: String,
    val serverKey: String,
    val address: ServerAddress,
    val username: String,
    val token: String,
) {
    override fun toString(): String =
        "RestoredSession[accountKey=$accountKey, username=$username, token=***]"
}

sealed class RestoreResult {
    data object None : RestoreResult()
    data class Restored(val session: RestoredSession) : RestoreResult()
    data class KeyLost(val lastAddress: ServerAddress?) : RestoreResult()
}

/**
 * Per-account Keystore-encrypted session token vault (cards 13.1 & 13.2, pitfalls A10, T7).
 *
 * <p>Each account is keyed by canonical {@code scheme://host:port|username}, strictly isolating
 * tokens across both servers and multiple accounts on the same server. If the Keystore key is lost
 * or ciphertext is corrupted, unreadable entries are purged cleanly and [RestoreResult.KeyLost] is
 * returned so automatic login is never attempted with a wrong or stale session.
 */
class TokenVault(
    private val storage: KeyValueStorage,
    private val cipher: TokenCipher,
) {

    constructor(context: Context, alias: String = AndroidKeystoreCipher.DEFAULT_ALIAS) : this(
        storage = SharedPreferencesStorage(
            context.getSharedPreferences(VAULT_PREFS_NAME, Context.MODE_PRIVATE),
        ),
        cipher = AndroidKeystoreCipher(alias),
    )

    @Synchronized
    fun saveSession(address: ServerAddress, username: String, token: String): String {
        val accKey = accountKey(address, username)
        val encrypted = cipher.encrypt(token.toByteArray(StandardCharsets.UTF_8))
        val encoded = Base64.getEncoder().encodeToString(encrypted)
        val now = System.currentTimeMillis()
        storage.putString(KEY_META_PREFIX + accKey, serializeMeta(address, username, now))
        storage.putString(KEY_TOKEN_PREFIX + accKey, encoded)
        storage.putString(KEY_ACTIVE_ACCOUNT, accKey)
        return accKey
    }

    @Synchronized
    fun loadActiveSession(): RestoreResult {
        val activeKey = storage.getString(KEY_ACTIVE_ACCOUNT) ?: return RestoreResult.None
        return loadSessionByKey(activeKey, clearActiveOnFailure = true)
    }

    @Synchronized
    fun loadSession(address: ServerAddress): RestoreResult {
        val sKey = serverKey(address)
        val latest = savedSessions().firstOrNull { it.serverKey == sKey } ?: return RestoreResult.None
        return loadSessionByKey(latest.accountKey, clearActiveOnFailure = false)
    }

    @Synchronized
    fun loadSession(address: ServerAddress, username: String): RestoreResult =
        loadSessionByKey(accountKey(address, username), clearActiveOnFailure = false)

    @Synchronized
    fun loadSession(key: String): RestoreResult {
        // Support looking up either by accountKey or (for backward compatibility) by serverKey.
        if (storage.getString(KEY_TOKEN_PREFIX + key) != null) {
            return loadSessionByKey(key, clearActiveOnFailure = false)
        }
        val match = savedSessions().firstOrNull { it.serverKey == key } ?: return RestoreResult.None
        return loadSessionByKey(match.accountKey, clearActiveOnFailure = false)
    }

    @Synchronized
    fun setActiveAccount(accountKey: String) {
        if (storage.getString(KEY_TOKEN_PREFIX + accountKey) != null) {
            storage.putString(KEY_ACTIVE_ACCOUNT, accountKey)
        }
    }

    @Synchronized
    fun setActiveServer(address: ServerAddress) {
        val sKey = serverKey(address)
        savedSessions().firstOrNull { it.serverKey == sKey }?.let {
            storage.putString(KEY_ACTIVE_ACCOUNT, it.accountKey)
        }
    }

    @Synchronized
    fun clearActiveMarker() {
        storage.remove(KEY_ACTIVE_ACCOUNT)
    }

    /** Removes ONLY the specified account; other accounts (on the same or other servers) remain intact. */
    @Synchronized
    fun removeAccount(address: ServerAddress, username: String) {
        removeSessionByKey(accountKey(address, username))
    }

    /** Removes all saved sessions belonging to the specified server. */
    @Synchronized
    fun removeSession(address: ServerAddress) {
        val sKey = serverKey(address)
        for (meta in savedSessions().filter { it.serverKey == sKey }) {
            removeSessionByKey(meta.accountKey)
        }
    }

    @Synchronized
    fun removeSessionByKey(key: String) {
        storage.remove(KEY_TOKEN_PREFIX + key)
        storage.remove(KEY_META_PREFIX + key)
        if (storage.getString(KEY_ACTIVE_ACCOUNT) == key) {
            storage.remove(KEY_ACTIVE_ACCOUNT)
        }
    }

    @Synchronized
    fun savedSessions(): List<SavedSessionMeta> {
        val result = mutableListOf<SavedSessionMeta>()
        for (k in storage.keys()) {
            if (!k.startsWith(KEY_META_PREFIX)) continue
            val accKey = k.removePrefix(KEY_META_PREFIX)
            if (storage.getString(KEY_TOKEN_PREFIX + accKey) == null) continue
            val parsed = parseMeta(accKey, storage.getString(k) ?: continue) ?: continue
            result.add(parsed)
        }
        return result.sortedByDescending { it.savedAtMillis }
    }

    private fun loadSessionByKey(key: String, clearActiveOnFailure: Boolean): RestoreResult {
        val rawMeta = storage.getString(KEY_META_PREFIX + key)
        val rawToken = storage.getString(KEY_TOKEN_PREFIX + key)
        if (rawMeta == null || rawToken == null) {
            if (clearActiveOnFailure) storage.remove(KEY_ACTIVE_ACCOUNT)
            return RestoreResult.None
        }
        val meta = parseMeta(key, rawMeta)
        if (meta == null) {
            removeSessionByKey(key)
            return RestoreResult.KeyLost(null)
        }
        val blob = try {
            Base64.getDecoder().decode(rawToken)
        } catch (_: IllegalArgumentException) {
            null
        }
        val decrypted = if (blob != null) cipher.decrypt(blob) else null
        if (decrypted == null) {
            removeSessionByKey(key)
            if (clearActiveOnFailure) storage.remove(KEY_ACTIVE_ACCOUNT)
            return RestoreResult.KeyLost(meta.address)
        }
        val token = String(decrypted, StandardCharsets.UTF_8)
        if (token.isEmpty()) {
            removeSessionByKey(key)
            return RestoreResult.KeyLost(meta.address)
        }
        return RestoreResult.Restored(
            RestoredSession(
                accountKey = key,
                serverKey = meta.serverKey,
                address = meta.address,
                username = meta.username,
                token = token,
            ),
        )
    }

    companion object {
        const val VAULT_PREFS_NAME = "joint_token_vault"
        private const val KEY_ACTIVE_ACCOUNT = "active_account"
        private const val KEY_TOKEN_PREFIX = "tok."
        private const val KEY_META_PREFIX = "meta."

        fun serverKey(address: ServerAddress): String =
            "${address.scheme().lowercase()}://${address.host().lowercase()}:${address.port()}"

        fun accountKey(address: ServerAddress, username: String): String =
            "${serverKey(address)}|${username.trim().lowercase()}"

        private fun serializeMeta(address: ServerAddress, username: String, savedAtMillis: Long): String {
            fun b64(s: String) = Base64.getEncoder().encodeToString(s.toByteArray(StandardCharsets.UTF_8))
            return listOf(
                b64(address.name()),
                b64(address.host()),
                address.port().toString(),
                b64(address.scheme()),
                b64(username),
                savedAtMillis.toString(),
            ).joinToString("|")
        }

        private fun parseMeta(accKey: String, raw: String): SavedSessionMeta? {
            val parts = raw.split('|')
            if (parts.size != 6) return null
            return try {
                fun unb64(s: String) = String(Base64.getDecoder().decode(s), StandardCharsets.UTF_8)
                val name = unb64(parts[0])
                val host = unb64(parts[1])
                val port = parts[2].toInt()
                val scheme = unb64(parts[3])
                val username = unb64(parts[4])
                val savedAt = parts[5].toLong()
                val address = ServerAddress(name, host, port, scheme)
                val sKey = serverKey(address)
                val expectedAccKey = accountKey(address, username)
                if (accKey != expectedAccKey && accKey != sKey) return null
                SavedSessionMeta(accKey, sKey, address, username, savedAt)
            } catch (_: Exception) {
                null
            }
        }
    }
}
