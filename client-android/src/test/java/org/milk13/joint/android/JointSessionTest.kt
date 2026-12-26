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
        val session = JointSession("en", transport) {}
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
        val session = JointSession("en", NoNetworkTransport()) {}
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
