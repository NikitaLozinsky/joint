package org.milk13.joint.android

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import org.milk13.joint.client.core.ProbeResult
import org.milk13.joint.client.core.ProbeResult.Decision
import org.milk13.joint.client.core.ServerAddress
import org.milk13.joint.client.core.transport.Transport
import org.milk13.joint.client.core.transport.WebSocketChannel
import org.milk13.joint.protocol.ProtocolConstants
import org.milk13.joint.protocol.api.ServerInfo
import java.net.URI
import java.time.Duration
import java.time.Instant
import java.util.concurrent.CopyOnWriteArrayList

class ServerTrustStoreTest {

    private val pinA = "a".repeat(64)
    private val pinB = "b".repeat(64)
    private val futureExpiry = Instant.parse("2035-06-15T00:00:00Z")
    private val pastExpiry = Instant.parse("2025-01-15T12:00:00Z")
    private val info = ServerInfo("Team", ProtocolConstants.PROTOCOL_VERSION, "0.17.6")

    private fun httpsProbe(pin: String, expiry: Instant = futureExpiry) =
        ProbeResult(true, ServerAddress.HTTPS, pin, expiry, info, null)

    private fun httpProbe() =
        ProbeResult(true, ServerAddress.HTTP, null, null, info, null)

    private fun unreachableProbe(reason: String) =
        ProbeResult(false, null, null, null, null, reason)

    @Test
    fun evaluatesAllC6StatesMatchesByAuthorityAndBlocksDowngrade() {
        val store = ServerTrustStore(TokenVaultTest.InMemoryStorage())

        // 1. First TLS connection -> CONFIRM_CERTIFICATE.
        val firstTls = store.evaluate("192.0.2.10:27346") {
            httpsProbe(pinA, futureExpiry)
        }
        assertEquals(Decision.CONFIRM_CERTIFICATE, firstTls.decision)
        assertTrue(firstTls.requiresPrompt)
        assertFalse(firstTls.blocked)
        assertFalse(firstTls.expired)
        store.accept(firstTls)

        // Pin lookup matches HTTPS and WSS by authority regardless of case.
        assertEquals(pinA, store.fingerprintFor(URI.create("https://192.0.2.10:27346/api/info")))
        assertEquals(pinA, store.fingerprintFor(URI.create("wss://192.0.2.10:27346/ws")))

        // 2. Repeat TLS with same fingerprint -> TRUSTED (no prompt).
        val repeatTls = store.evaluate("http://192.0.2.10:27346") {
            httpsProbe(pinA, futureExpiry)
        }
        assertEquals(Decision.TRUSTED, repeatTls.decision)
        assertFalse(repeatTls.requiresPrompt)

        // 3. Repeat TLS with expired cert -> requires prompt with UTC date.
        val expiredTls = store.evaluate("192.0.2.10:27346") {
            httpsProbe(pinA, pastExpiry)
        }
        assertEquals(Decision.TRUSTED, expiredTls.decision)
        assertTrue(expiredTls.expired)
        assertTrue(expiredTls.requiresPrompt)
        assertEquals("2025-01-15", expiredTls.expiredDateUtc)

        // 4. Certificate change -> CERTIFICATE_CHANGED with saved pinA; refusing leaves pinA intact.
        val changed = store.evaluate("192.0.2.10:27346") {
            httpsProbe(pinB, futureExpiry)
        }
        assertEquals(Decision.CERTIFICATE_CHANGED, changed.decision)
        assertEquals(pinA, changed.savedFingerprint)
        assertEquals(pinB, changed.probe.certSha256())
        assertTrue(changed.requiresPrompt)
        assertFalse(changed.blocked)
        // Not calling accept() preserves pinA.
        assertEquals(pinA, store.findByAuthority("192.0.2.10", 27346)?.certSha256)

        // 5. Downgrade HTTPS -> HTTP -> DOWNGRADE (blocked, accept() throws).
        val downgrade = store.evaluate("192.0.2.10:27346") {
            httpProbe()
        }
        assertEquals(Decision.DOWNGRADE, downgrade.decision)
        assertTrue(downgrade.requiresPrompt)
        assertTrue(downgrade.blocked)
        try {
            store.accept(downgrade)
            fail("DOWNGRADE must never be accepted")
        } catch (_: IllegalStateException) {
            // expected
        }
        assertEquals(pinA, store.findByAuthority("192.0.2.10", 27346)?.certSha256)

        // 6. Fresh HTTP server -> CONFIRM_HTTP -> later TLS appears -> TLS_AVAILABLE.
        val firstHttp = store.evaluate("192.0.2.20:27346") { httpProbe() }
        assertEquals(Decision.CONFIRM_HTTP, firstHttp.decision)
        assertTrue(firstHttp.requiresPrompt)
        store.accept(firstHttp)
        assertNull(store.findByAuthority("192.0.2.20", 27346)?.certSha256)

        val upgraded = store.evaluate("192.0.2.20:27346") { httpsProbe(pinB, futureExpiry) }
        assertEquals(Decision.TLS_AVAILABLE, upgraded.decision)
        assertTrue(upgraded.requiresPrompt)
        store.accept(upgraded)
        assertEquals(pinB, store.findByAuthority("192.0.2.20", 27346)?.certSha256)

        // 7. Unreachable -> UNREACHABLE.
        val unreachable = store.evaluate("192.0.2.30:27346") { unreachableProbe("timeout") }
        assertEquals(Decision.UNREACHABLE, unreachable.decision)
    }

    @Test
    fun jointSessionGatesAuthAndResumeBehindC6TrustAndPreservesPinOnCancel() {
        val trustStorage = TokenVaultTest.InMemoryStorage()
        val trustStore = ServerTrustStore(trustStorage)
        val vault = TokenVault(TokenVaultTest.InMemoryStorage(), TokenVaultTest.JvmAesGcmCipher())
        val transport = RecordingNoNetworkTransport()
        var currentProbe: ProbeResult = httpsProbe(pinA, futureExpiry)

        val session = JointSession(
            initialLanguage = "en",
            trustStore = trustStore,
            transport = transport,
            vault = vault,
            probeFn = { currentProbe },
            autoStartRestored = false,
            saveLanguage = {},
        )
        try {
            // 1. First TLS connection stops at TRUST screen; zero authenticated requests sent.
            session.connectToServer("192.0.2.10:27346")
            waitUntil { session.uiState.value.screen == Screen.TRUST }
            assertEquals(Decision.CONFIRM_CERTIFICATE, session.uiState.value.pendingTrust?.decision)
            assertTrue("No request may be sent before trust confirmation", transport.requests.isEmpty())

            // Cancel leaves trust store empty and returns to SERVER.
            session.cancelPendingTrust()
            assertEquals(Screen.SERVER, session.uiState.value.screen)
            assertNull(trustStore.findByAuthority("192.0.2.10", 27346))

            // Confirm saves pinA and enters AUTH.
            session.connectToServer("192.0.2.10:27346")
            waitUntil { session.uiState.value.screen == Screen.TRUST }
            session.confirmPendingTrust()
            assertEquals(Screen.AUTH, session.uiState.value.screen)
            assertEquals(pinA, trustStore.findByAuthority("192.0.2.10", 27346)?.certSha256)
            assertEquals(pinA, session.uiState.value.serverFingerprint)

            // Save two accounts on the same trusted server.
            val addr = session.uiState.value.serverAddress!!
            session.attachSessionForTest(addr, "alice", "tok-alice")
            session.attachSessionForTest(addr, "bob", "tok-bob")
            assertEquals(2, session.uiState.value.savedSessions.size)
            session.backToServer()

            // 2. Server certificate changes to pinB -> resuming alice must stop at TRUST and send ZERO tokens!
            currentProbe = httpsProbe(pinB, futureExpiry)
            val aliceKey = TokenVault.accountKey(addr, "alice")
            session.resumeSavedSession(aliceKey)
            waitUntil { session.uiState.value.screen == Screen.TRUST }
            assertEquals(Decision.CERTIFICATE_CHANGED, session.uiState.value.pendingTrust?.decision)
            assertEquals(pinA, session.uiState.value.pendingTrust?.savedFingerprint)
            assertTrue("Token must not be sent on certificate mismatch", transport.requests.isEmpty())

            // Cancel preserves pinA and alice's saved account.
            session.cancelPendingTrust()
            assertEquals(Screen.SERVER, session.uiState.value.screen)
            assertEquals(pinA, trustStore.findByAuthority("192.0.2.10", 27346)?.certSha256)
            assertNotNull(vault.loadSession(aliceKey) as? RestoreResult.Restored)

            // 3. Server downgrades to HTTP -> blocked on TRUST, confirmPendingTrust() is a no-op.
            currentProbe = httpProbe()
            session.resumeSavedSession(aliceKey)
            waitUntil { session.uiState.value.screen == Screen.TRUST }
            assertEquals(Decision.DOWNGRADE, session.uiState.value.pendingTrust?.decision)
            assertTrue(session.uiState.value.pendingTrust?.blocked == true)
            session.confirmPendingTrust()
            assertEquals(Screen.TRUST, session.uiState.value.screen)
            assertEquals(pinA, trustStore.findByAuthority("192.0.2.10", 27346)?.certSha256)
            assertTrue("Token must not be sent on HTTP downgrade", transport.requests.isEmpty())
            session.cancelPendingTrust()

            // 4. Server returns to valid pinA -> resuming alice succeeds silently without re-prompting.
            currentProbe = httpsProbe(pinA, futureExpiry)
            session.resumeSavedSession(aliceKey)
            waitUntil { session.uiState.value.screen == Screen.CHAT }
            assertEquals("alice", session.uiState.value.username)
        } finally {
            session.shutdown()
        }
    }

    private fun waitUntil(timeoutMs: Long = 3_000L, predicate: () -> Boolean) {
        val deadline = System.currentTimeMillis() + timeoutMs
        while (System.currentTimeMillis() < deadline) {
            if (predicate()) return
            Thread.sleep(20)
        }
        assertTrue("Condition not met within ${timeoutMs}ms", predicate())
    }

    private class RecordingNoNetworkTransport : Transport {
        val requests = CopyOnWriteArrayList<String>()

        override fun request(
            method: String,
            uri: URI,
            headers: Map<String, String>,
            jsonBody: String?,
            timeout: Duration,
        ): Transport.HttpResult {
            requests.add("$method $uri")
            return Transport.HttpResult(204, "")
        }

        override fun openWebSocket(
            uri: URI,
            timeout: Duration,
            listener: WebSocketChannel.Listener,
        ): WebSocketChannel {
            requests.add("WS $uri")
            throw AssertionError("Unexpected WebSocket open in trust unit test")
        }
    }
}
