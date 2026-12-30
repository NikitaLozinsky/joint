package org.milk13.joint.android

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.milk13.joint.client.core.Messenger
import org.milk13.joint.client.core.ServerAddress
import org.milk13.joint.client.core.transport.Transport
import org.milk13.joint.client.core.transport.WebSocketChannel
import org.milk13.joint.protocol.ProtocolConstants
import org.milk13.joint.protocol.api.ServerInfo
import java.net.URI
import java.time.Duration
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

class JointSessionTest {

    @Test
    fun staleListenerCallbacksAfterSessionReplacementOrLogoutAreIgnored() {
        val transport = NoNetworkTransport()
        val session = JointSession(initialLanguage = "en", transport = transport, saveLanguage = {})
        try {
            val address = ServerAddress.parse("127.0.0.1:27346")
            val (_, oldListener) = session.attachSessionForTest(address, "alice", "token-1")
            val (_, newListener) = session.attachSessionForTest(address, "bob", "token-2")

            // Stale callback from the replaced session must not affect the active session.
            oldListener.onStateChanged(Messenger.State.ONLINE, null)
            oldListener.onProblem("OLD_ERR", "stale problem")
            assertEquals(Messenger.State.OFFLINE, session.uiState.value.connectionState)
            assertNull(session.uiState.value.problemBanner)

            // Active session listener still updates UI state.
            newListener.onProblem("NEW_ERR", "active problem")
            assertEquals("active problem", session.uiState.value.problemBanner)

            // After logout, callbacks from the logged-out session are also ignored.
            session.logout()
            assertTrue("Logout reached the in-memory transport", transport.logout.await(2, TimeUnit.SECONDS))
            assertEquals(Screen.AUTH, session.uiState.value.screen)
            assertNull(session.uiState.value.problemBanner)

            newListener.onStateChanged(Messenger.State.ONLINE, null)
            newListener.onProblem("AFTER_LOGOUT", "should be ignored")
            assertEquals(Screen.AUTH, session.uiState.value.screen)
            assertEquals(Messenger.State.OFFLINE, session.uiState.value.connectionState)
            assertNull(session.uiState.value.problemBanner)
        } finally {
            session.shutdown()
        }
    }

    @Test
    fun staleAsyncServerAndAuthCompletionsAfterNavigationAreIgnored() {
        val session = JointSession(initialLanguage = "en", transport = NoNetworkTransport(), saveLanguage = {})
        try {
            val address = ServerAddress.parse("127.0.0.1:27346")
            val info = ServerInfo("Test", ProtocolConstants.PROTOCOL_VERSION, "0.17.6")

            // Simulate user navigating back to SERVER while an older server check finishes.
            session.backToServer()
            session.onServerCheckSuccess(0L, address, info)
            assertEquals(Screen.SERVER, session.uiState.value.screen)
            assertNull(session.uiState.value.serverAddress)

            // Simulate valid server check advancing to AUTH, then navigating back to SERVER
            // before an older auth completion arrives.
            session.onServerCheckSuccess(1L, address, info)
            assertEquals(Screen.AUTH, session.uiState.value.screen)

            session.backToServer()
            assertEquals(Screen.SERVER, session.uiState.value.screen)

            session.onAuthSuccess(0L, address, "alice", "token-1")
            session.onAuthError(0L, IllegalStateException("stale auth error"))
            assertEquals(Screen.SERVER, session.uiState.value.screen)
            assertNull(session.uiState.value.authError)
        } finally {
            session.shutdown()
        }
    }

    @Test
    fun processRestartRestoresSessionAndPrefsWhileLogoutAndKeyLossPreventAutoLogin() {
        val storage = TokenVaultTest.InMemoryStorage()
        val cipher = TokenVaultTest.JvmAesGcmCipher()
        val vault = TokenVault(storage, cipher)
        var savedLang = "en"
        var savedTheme = ThemeModes.SYSTEM

        val serverA = ServerAddress("Alpha", "10.0.2.2", 27346, ServerAddress.HTTP)
        val serverB = ServerAddress("Beta", "10.0.2.2", 27347, ServerAddress.HTTP)

        // 1. Login on serverA and serverB, change language & theme, navigate to Settings and back.
        val first = JointSession(
            initialLanguage = savedLang,
            initialTheme = savedTheme,
            transport = NoNetworkTransport(),
            vault = vault,
            autoStartRestored = false,
            saveLanguage = { savedLang = it },
            saveTheme = { savedTheme = it },
        )
        try {
            first.setLanguage("ru")
            first.setTheme(ThemeModes.DARK)
            first.attachSessionForTest(serverA, "alice", "token-alpha")
            first.attachSessionForTest(serverB, "bob", "token-beta")
            first.openSettings()
            assertEquals(Screen.SETTINGS, first.uiState.value.screen)
            first.closeSettings()
            assertEquals(Screen.CHAT, first.uiState.value.screen)
        } finally {
            first.shutdown()
        }

        // 2. Simulated process restart restores active session (bob on serverB), language, and theme.
        val restarted = JointSession(
            initialLanguage = savedLang,
            initialTheme = savedTheme,
            transport = NoNetworkTransport(),
            vault = vault,
            autoStartRestored = false,
            saveLanguage = { savedLang = it },
            saveTheme = { savedTheme = it },
        )
        try {
            assertEquals(Screen.CHAT, restarted.uiState.value.screen)
            assertEquals("bob", restarted.uiState.value.username)
            assertEquals(serverB.authority(), restarted.uiState.value.serverAddress?.authority())
            assertEquals("ru", restarted.uiState.value.languageChoice)
            assertEquals(ThemeModes.DARK, restarted.uiState.value.themeChoice)

            // Switch to saved serverA -> restores alice without leaking bob's token.
            restarted.resumeSavedSession(TokenVault.serverKey(serverA))
            assertEquals("alice", restarted.uiState.value.username)
            assertEquals(serverA.authority(), restarted.uiState.value.serverAddress?.authority())

            // Logout clears serverA session -> next process start must NOT auto-login.
            restarted.logout()
            assertEquals(Screen.AUTH, restarted.uiState.value.screen)
        } finally {
            restarted.shutdown()
        }

        val afterLogout = JointSession(
            initialLanguage = savedLang,
            initialTheme = savedTheme,
            transport = NoNetworkTransport(),
            vault = vault,
            autoStartRestored = false,
            saveLanguage = { savedLang = it },
            saveTheme = { savedTheme = it },
        )
        try {
            assertEquals(Screen.SERVER, afterLogout.uiState.value.screen)
            assertTrue("serverB remains saved separately", afterLogout.uiState.value.savedSessions.any { it.username == "bob" })
            // Re-activate serverB, then delete the Keystore key.
            afterLogout.resumeSavedSession(TokenVault.serverKey(serverB))
            assertEquals("bob", afterLogout.uiState.value.username)
        } finally {
            afterLogout.shutdown()
        }

        cipher.deleteKey()
        val afterKeyLoss = JointSession(
            initialLanguage = savedLang,
            initialTheme = savedTheme,
            transport = NoNetworkTransport(),
            vault = vault,
            autoStartRestored = false,
            saveLanguage = { savedLang = it },
            saveTheme = { savedTheme = it },
        )
        try {
            assertEquals(Screen.SERVER, afterKeyLoss.uiState.value.screen)
            assertTrue("Key loss must surface session-ended notice", afterKeyLoss.uiState.value.serverError != null)
            assertTrue("No auto-login after key loss", !afterKeyLoss.uiState.value.signedIn)
        } finally {
            afterKeyLoss.shutdown()
        }
    }

    private class NoNetworkTransport : Transport {
        val logout = CountDownLatch(1)

        override fun request(method: String, uri: URI, headers: Map<String, String>,
                             jsonBody: String?, timeout: Duration): Transport.HttpResult {
            assertEquals("POST", method)
            assertEquals(ProtocolConstants.LOGOUT_PATH, uri.path)
            logout.countDown()
            return Transport.HttpResult(204, "")
        }

        override fun openWebSocket(uri: URI, timeout: Duration,
                                   listener: WebSocketChannel.Listener): WebSocketChannel {
            throw AssertionError("State regression must not open a socket")
        }
    }
}
