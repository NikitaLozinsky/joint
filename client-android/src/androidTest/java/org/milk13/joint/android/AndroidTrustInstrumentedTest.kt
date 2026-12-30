package org.milk13.joint.android

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.milk13.joint.client.core.ProbeResult
import org.milk13.joint.client.core.ProbeResult.Decision
import org.milk13.joint.client.core.ServerAddress
import org.milk13.joint.client.okhttp.OkHttpTransport
import org.milk13.joint.protocol.Fingerprints
import org.milk13.joint.protocol.ProtocolConstants
import org.milk13.joint.protocol.api.ServerInfo
import java.net.InetSocketAddress
import java.net.Socket
import java.time.Instant

/**
 * Card 13.2 end-to-end instrumented verification on Android Emulator against real Joint servers
 * mapped via {@code adb reverse}:
 * - 127.0.0.1:27446 = TLS Server A
 * - 127.0.0.1:27447 = TLS Server B (independent self-signed certificate)
 * - 127.0.0.1:27448 = Plain HTTP Server C (test mode)
 *
 * Covers every C6 trust state (first TLS, repeat TLS, certificate change + cancel keeping pin A,
 * HTTPS->HTTP downgrade block, expired cert with UTC date, HTTP test mode + permanent badge),
 * registration, and multi-account switching.
 */
@RunWith(AndroidJUnit4::class)
class AndroidTrustInstrumentedTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    private val context: Context
        get() = InstrumentationRegistry.getInstrumentation().targetContext

    private val session: JointSession
        get() = (context.applicationContext as JointApp).session

    @Before
    fun resetBefore() {
        resetState()
    }

    @After
    fun resetAfter() {
        resetState()
    }

    private fun resetState() {
        session.backToServer()
        context.getSharedPreferences(ServerTrustStore.TRUST_PREFS_NAME, Context.MODE_PRIVATE).edit().clear().commit()
        context.getSharedPreferences(TokenVault.VAULT_PREFS_NAME, Context.MODE_PRIVATE).edit().clear().commit()
        context.getSharedPreferences(JointSession.PREFS_NAME, Context.MODE_PRIVATE).edit().clear().commit()
        session.setLanguage("en")
        session.backToServer()
    }

    @Test
    fun expiredCertificateBannerDisplaysUtcDateAndCancelsCleanly() {
        val pin = "e".repeat(64)
        val info = ServerInfo("ExpiredLab", ProtocolConstants.PROTOCOL_VERSION, "0.17.6")
        val expiredProbe = ProbeResult(true, ServerAddress.HTTPS, pin, Instant.parse("2025-01-15T00:00:00Z"), info, null)
        val eval = AndroidTrustEvaluation(
            resolved = ServerAddress("ExpiredLab", "192.0.2.55", 27346, ServerAddress.HTTPS),
            probe = expiredProbe,
            decision = Decision.TRUSTED,
            savedFingerprint = pin,
            expired = true,
            protocolMismatch = false,
        )

        composeRule.runOnIdle { session.showTrustForTest(eval) }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("trustScreen").assertIsDisplayed()
        composeRule.onNodeWithTag("trustCurrentFp").assertTextContains(Fingerprints.display(pin))
        composeRule.onNodeWithTag("trustExpired").assertIsDisplayed()
        composeRule.onNodeWithTag("trustExpired").assertTextContains("2025-01-15", substring = true)

        composeRule.onNodeWithTag("trustCancel").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertEquals(Screen.SERVER, session.uiState.value.screen)
    }

    @Test
    fun fullC6TrustFlowsMultiAccountAndUnencryptedBadgeAgainstRealServers() {
        assumeTrue("Live TLS Server A (127.0.0.1:27446) not forwarded", isPortOpen(TLS_A_PORT))
        assumeTrue("Live TLS Server B (127.0.0.1:27447) not forwarded", isPortOpen(TLS_B_PORT))
        assumeTrue("Live HTTP Server C (127.0.0.1:27448) not forwarded", isPortOpen(HTTP_C_PORT))

        val trustStore = ServerTrustStore(context)
        val probeA = OkHttpTransport.probe("127.0.0.1:$TLS_A_PORT")
        val probeB = OkHttpTransport.probe("127.0.0.1:$TLS_B_PORT")
        assertEquals("Server A must speak HTTPS", ServerAddress.HTTPS, probeA.scheme())
        assertEquals("Server B must speak HTTPS", ServerAddress.HTTPS, probeB.scheme())
        val pinA = probeA.certSha256()
        val pinB = probeB.certSha256()
        assertNotNull(pinA)
        assertNotNull(pinB)
        assertNotEquals("Server A and B must have distinct certificates", pinA, pinB)

        // --- 1. First TLS connection -> C9.1 fingerprint confirmation -> register alice ---
        enterServerAndConnect("127.0.0.1:$TLS_A_PORT")
        waitForTag("trustScreen")
        composeRule.onNodeWithTag("trustCurrentFp").assertTextContains(Fingerprints.display(pinA))
        composeRule.onNodeWithTag("trustConfirm").performScrollTo().performClick()

        waitForTag("usernameInput")
        registerUser("alice132", SECRET_PW_ALPHA)
        waitForTag("chatScreen")
        assertEquals(0, composeRule.onAllNodesWithTag("unencryptedBadge").fetchSemanticsNodes().size)

        // Open Settings and verify fingerprint matches pinA.
        composeRule.onNodeWithTag("navSettings").performClick()
        waitForTag("settingsScreen")
        composeRule.onNodeWithTag("settingsFingerprint").performScrollTo()
            .assertTextContains(Fingerprints.display(pinA))

        // --- 2. Multi-account on the same TLS server: add bob132 and switch back to alice132 ---
        composeRule.onNodeWithTag("addAccountButton").performScrollTo().performClick()
        waitForTag("usernameInput")
        registerUser("bob132", SECRET_PW_BETA)
        waitForTag("chatScreen")
        assertEquals("bob132", session.uiState.value.username)

        // Go back to server list, resume alice132 -> repeat TLS is silently trusted (no TRUST prompt).
        composeRule.onNodeWithTag("navSettings").performClick()
        waitForTag("settingsScreen")
        composeRule.onNodeWithTag("switchServerButton").performScrollTo().performClick()
        waitForTag("addressInput")

        val aliceAddr = ServerAddress("Joint", "127.0.0.1", TLS_A_PORT, ServerAddress.HTTPS)
        val aliceResumeTag = "resume_${TokenVault.accountKey(aliceAddr, "alice132")}"
        waitForTag(aliceResumeTag)
        composeRule.onNodeWithTag(aliceResumeTag).performScrollTo().performClick()
        waitForTag("chatScreen")
        assertEquals("alice132", session.uiState.value.username)

        // Return to Server screen for mismatch & downgrade tests.
        composeRule.runOnIdle { session.backToServer() }
        waitForTag("addressInput")

        // --- 3. Certificate change: pinA stored for port 27447 where Server B (pinB) runs ---
        val spoofedTarget = ServerAddress("SpoofTarget", "127.0.0.1", TLS_B_PORT, ServerAddress.HTTPS)
        trustStore.confirmFingerprint(spoofedTarget, null, pinA)
        enterServerAndConnect("127.0.0.1:$TLS_B_PORT")
        waitForTag("trustScreen")
        composeRule.onNodeWithTag("trustPreviousFp").assertTextContains(Fingerprints.display(pinA))
        composeRule.onNodeWithTag("trustCurrentFp").assertTextContains(Fingerprints.display(pinB))
        // Cancel must keep pinA untouched!
        composeRule.onNodeWithTag("trustCancel").performScrollTo().performClick()
        waitForTag("addressInput")
        assertEquals(pinA, trustStore.findByAuthority("127.0.0.1", TLS_B_PORT)?.certSha256)

        // --- 4. HTTPS -> HTTP downgrade: pinA stored for port 27448 where plain HTTP Server C runs ---
        val downgradeTarget = ServerAddress("DowngradeTarget", "127.0.0.1", HTTP_C_PORT, ServerAddress.HTTPS)
        trustStore.confirmFingerprint(downgradeTarget, null, pinA)
        enterServerAndConnect("127.0.0.1:$HTTP_C_PORT")
        waitForTag("trustScreen")
        assertEquals(Decision.DOWNGRADE, session.uiState.value.pendingTrust?.decision)
        assertEquals(
            "DOWNGRADE screen must NOT show confirm button",
            0,
            composeRule.onAllNodesWithTag("trustConfirm").fetchSemanticsNodes().size,
        )
        composeRule.onNodeWithTag("trustCancel").performScrollTo().performClick()
        waitForTag("addressInput")
        assertEquals(pinA, trustStore.findByAuthority("127.0.0.1", HTTP_C_PORT)?.certSha256)

        // --- 5. Fresh HTTP test mode -> explicit confirmation -> permanent unencryptedBadge ---
        context.getSharedPreferences(ServerTrustStore.TRUST_PREFS_NAME, Context.MODE_PRIVATE).edit().clear().commit()
        enterServerAndConnect("127.0.0.1:$HTTP_C_PORT")
        waitForTag("trustScreen")
        assertEquals(Decision.CONFIRM_HTTP, session.uiState.value.pendingTrust?.decision)
        composeRule.onNodeWithTag("trustConfirm").performScrollTo().performClick()

        waitForTag("usernameInput")
        registerUser("httpuser132", SECRET_PW_HTTP)
        waitForTag("chatScreen")
        composeRule.onNodeWithTag("unencryptedBadge").assertIsDisplayed()
    }

    private fun enterServerAndConnect(address: String) {
        waitForTag("addressInput")
        composeRule.onNodeWithTag("addressInput").performScrollTo().performTextClearance()
        composeRule.onNodeWithTag("addressInput").performTextInput(address)
        composeRule.onNodeWithTag("connectButton").performScrollTo().performClick()
    }

    private fun registerUser(username: String, password: String) {
        composeRule.onNodeWithTag("usernameInput").performScrollTo().performTextClearance()
        composeRule.onNodeWithTag("usernameInput").performTextInput(username)
        composeRule.onNodeWithTag("passwordInput").performScrollTo().performTextClearance()
        composeRule.onNodeWithTag("passwordInput").performTextInput(password)
        composeRule.onNodeWithTag("registerButton").performScrollTo().performClick()
    }

    private fun waitForTag(tag: String, timeoutMs: Long = 15_000L) {
        try {
            composeRule.waitUntil(timeoutMs) {
                composeRule.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty()
            }
        } catch (e: Throwable) {
            val s = session.uiState.value
            throw AssertionError(
                "Timed out waiting for tag='$tag'; screen=${s.screen}, serverBusy=${s.serverBusy}, " +
                    "serverError=${s.serverError}, authError=${s.authError}, " +
                    "pendingDecision=${s.pendingTrust?.decision}",
                e,
            )
        }
    }

    private fun isPortOpen(port: Int): Boolean =
        try {
            Socket().use { s ->
                s.connect(InetSocketAddress("127.0.0.1", port), 500)
                true
            }
        } catch (_: Exception) {
            false
        }

    companion object {
        private const val TLS_A_PORT = 27446
        private const val TLS_B_PORT = 27447
        private const val HTTP_C_PORT = 27448

        // Distinct marker secrets verified absent from Logcat after the emulator run (T7).
        private const val SECRET_PW_ALPHA = "joint-secret-alpha-132"
        private const val SECRET_PW_BETA = "joint-secret-beta-132"
        private const val SECRET_PW_HTTP = "joint-secret-http-132"
    }
}
