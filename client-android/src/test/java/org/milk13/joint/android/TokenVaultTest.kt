package org.milk13.joint.android

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.milk13.joint.client.core.ServerAddress
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

class TokenVaultTest {

    @Test
    fun encryptsTokensIsolatesServersHandlesLogoutAndKeyLoss() {
        val storage = InMemoryStorage()
        val cipher = JvmAesGcmCipher()
        val vault = TokenVault(storage, cipher)

        val serverA = ServerAddress("Alpha", "10.0.2.2", 27346, ServerAddress.HTTPS)
        val serverB = ServerAddress("Beta", "10.0.2.2", 27347, ServerAddress.HTTP)
        val tokenA = "secret-token-server-alpha-9991"
        val tokenB = "secret-token-server-beta-8882"

        vault.saveSession(serverA, "alice", tokenA)
        vault.saveSession(serverB, "bob", tokenB)

        // Plaintext tokens must NEVER appear in raw stored preferences (A10, T7).
        for (raw in storage.allValues()) {
            assertFalse("Plaintext token A leaked to prefs", raw.contains(tokenA))
            assertFalse("Plaintext token B leaked to prefs", raw.contains(tokenB))
        }

        // Strict server isolation: each server gets ONLY its own token.
        val restoredA = vault.loadSession(serverA) as RestoreResult.Restored
        assertEquals("alice", restoredA.session.username)
        assertEquals(tokenA, restoredA.session.token)
        assertFalse("RestoredSession.toString must redact token", restoredA.session.toString().contains(tokenA))

        val restoredB = vault.loadSession(serverB) as RestoreResult.Restored
        assertEquals("bob", restoredB.session.username)
        assertEquals(tokenB, restoredB.session.token)

        // Active session is the most recently saved one (serverB).
        val active = vault.loadActiveSession() as RestoreResult.Restored
        assertEquals(TokenVault.serverKey(serverB), active.session.serverKey)
        assertEquals(tokenB, active.session.token)

        // Logging out of serverB removes ONLY serverB and disables auto-login, keeping serverA intact.
        vault.removeSession(serverB)
        assertEquals(RestoreResult.None, vault.loadActiveSession())
        assertEquals(RestoreResult.None, vault.loadSession(serverB))
        val stillA = vault.loadSession(serverA) as RestoreResult.Restored
        assertEquals(tokenA, stillA.session.token)

        // Re-activate serverA, then simulate Keystore key loss (key deleted/invalidated).
        vault.setActiveServer(serverA)
        cipher.deleteKey()

        val afterLoss = vault.loadActiveSession()
        assertTrue("Expected KeyLost after key deletion, got $afterLoss", afterLoss is RestoreResult.KeyLost)
        assertEquals(serverA.authority(), (afterLoss as RestoreResult.KeyLost).lastAddress?.authority())
        // Subsequent restart sees no active session and cannot auto-login.
        assertEquals(RestoreResult.None, vault.loadActiveSession())
        assertTrue("Unreadable session should be purged", vault.savedSessions().isEmpty())
    }

    @Test
    fun corruptedCiphertextIsPurgedWithoutCrashing() {
        val storage = InMemoryStorage()
        val cipher = JvmAesGcmCipher()
        val vault = TokenVault(storage, cipher)
        val server = ServerAddress("Lab", "192.0.2.10", 27346, ServerAddress.HTTP)

        vault.saveSession(server, "alice", "token-12345678")
        val key = TokenVault.accountKey(server, "alice")
        storage.putString("tok.$key", "not-valid-ciphertext!!!")

        val result = vault.loadActiveSession()
        assertTrue(result is RestoreResult.KeyLost)
        assertEquals(RestoreResult.None, vault.loadActiveSession())
    }

    @Test
    fun isolatesMultipleAccountsOnSameServerAndLogsOutIndividually() {
        val storage = InMemoryStorage()
        val cipher = JvmAesGcmCipher()
        val vault = TokenVault(storage, cipher)
        val server = ServerAddress("Team", "192.0.2.10", 27346, ServerAddress.HTTPS)

        val aliceKey = vault.saveSession(server, "alice", "token-alice-same-server")
        val bobKey = vault.saveSession(server, "bob", "token-bob-same-server")

        assertEquals(2, vault.savedSessions().size)
        val restoredAlice = vault.loadSession(aliceKey) as RestoreResult.Restored
        val restoredBob = vault.loadSession(bobKey) as RestoreResult.Restored
        assertEquals("alice", restoredAlice.session.username)
        assertEquals("token-alice-same-server", restoredAlice.session.token)
        assertEquals("bob", restoredBob.session.username)
        assertEquals("token-bob-same-server", restoredBob.session.token)

        // Removing bob leaves alice intact on the same server.
        vault.removeAccount(server, "bob")
        assertEquals(RestoreResult.None, vault.loadSession(bobKey))
        val stillAlice = vault.loadSession(aliceKey) as RestoreResult.Restored
        assertEquals("token-alice-same-server", stillAlice.session.token)
        assertEquals(1, vault.savedSessions().size)
    }

    internal class InMemoryStorage : KeyValueStorage {
        private val map = LinkedHashMap<String, String>()
        override fun getString(key: String): String? = map[key]
        override fun putString(key: String, value: String) { map[key] = value }
        override fun remove(key: String) { map.remove(key) }
        override fun keys(): Set<String> = map.keys.toSet()
        fun allValues(): Collection<String> = map.values.toList()
    }

    internal class JvmAesGcmCipher : TokenCipher {
        private val random = SecureRandom()
        private var key: SecretKey? = generate()

        private fun generate(): SecretKey =
            KeyGenerator.getInstance("AES").apply { init(256) }.generateKey()

        override fun encrypt(plaintext: ByteArray): ByteArray {
            val active = key ?: generate().also { key = it }
            val iv = ByteArray(12).also(random::nextBytes)
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.ENCRYPT_MODE, active, GCMParameterSpec(128, iv))
            val encrypted = cipher.doFinal(plaintext)
            return ByteArray(1 + iv.size + encrypted.size).apply {
                this[0] = iv.size.toByte()
                System.arraycopy(iv, 0, this, 1, iv.size)
                System.arraycopy(encrypted, 0, this, 1 + iv.size, encrypted.size)
            }
        }

        override fun decrypt(blob: ByteArray): ByteArray? {
            val active = key ?: return null
            if (blob.size < 14) return null
            val ivLen = blob[0].toInt() and 0xFF
            if (ivLen < 12 || blob.size <= 1 + ivLen) return null
            return try {
                val iv = blob.copyOfRange(1, 1 + ivLen)
                val body = blob.copyOfRange(1 + ivLen, blob.size)
                val cipher = Cipher.getInstance("AES/GCM/NoPadding")
                cipher.init(Cipher.DECRYPT_MODE, active, GCMParameterSpec(128, iv))
                cipher.doFinal(body)
            } catch (_: Exception) {
                null
            }
        }

        override fun deleteKey() {
            key = null
        }
    }
}
