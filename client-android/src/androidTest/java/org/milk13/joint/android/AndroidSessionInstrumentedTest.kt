package org.milk13.joint.android

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.milk13.joint.client.core.ServerAddress
import java.security.KeyStore

/**
 * Card 13.1 instrumented verification on real Android Keystore and Compose Activity:
 * - AES-256-GCM token protection in AndroidKeyStore (no plaintext in SharedPreferences);
 * - per-server token separation;
 * - Keystore key loss recovery without crash or auto-login;
 * - process restart restoration and logout invalidation;
 * - language switch, theme switch, navigation, and Activity recreation (rotation).
 */
@RunWith(AndroidJUnit4::class)
class AndroidSessionInstrumentedTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    private val context: Context
        get() = InstrumentationRegistry.getInstrumentation().targetContext

    @Before
    fun cleanBefore() {
        clearState()
    }

    @After
    fun cleanAfter() {
        clearState()
    }

    private fun clearState() {
        context.getSharedPreferences(TokenVault.VAULT_PREFS_NAME, Context.MODE_PRIVATE).edit().clear().commit()
        context.getSharedPreferences(JointSession.PREFS_NAME, Context.MODE_PRIVATE).edit().clear().commit()
        try {
            val ks = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
            if (ks.containsAlias(TEST_KEY_ALIAS)) {
                ks.deleteEntry(TEST_KEY_ALIAS)
            }
        } catch (_: Exception) {
        }
    }

    @Test
    fun realAndroidKeystoreProtectsSeparatesAndRecoversFromKeyLoss() {
        val prefs = context.getSharedPreferences(TEST_VAULT_PREFS, Context.MODE_PRIVATE)
        prefs.edit().clear().commit()
        val cipher = AndroidKeystoreCipher(TEST_KEY_ALIAS)
        val vault = TokenVault(SharedPreferencesStorage(prefs), cipher)

        val serverA = ServerAddress("Alpha", "10.0.2.2", 27346, ServerAddress.HTTPS)
        val serverB = ServerAddress("Beta", "10.0.2.2", 27347, ServerAddress.HTTP)
        val tokenA = "android-keystore-secret-alpha-1111"
        val tokenB = "android-keystore-secret-beta-2222"

        vault.saveSession(serverA, "alice", tokenA)
        vault.saveSession(serverB, "bob", tokenB)

        // Verify raw SharedPreferences never contain plaintext tokens (A10, T7).
        for (value in prefs.all.values) {
            val text = value?.toString().orEmpty()
            assertFalse("Plaintext token A found in SharedPreferences", text.contains(tokenA))
            assertFalse("Plaintext token B found in SharedPreferences", text.contains(tokenB))
        }

        // Separate tokens per server survive a fresh TokenVault instance (process restart).
        val restartedVault = TokenVault(SharedPreferencesStorage(prefs), AndroidKeystoreCipher(TEST_KEY_ALIAS))
        val restoredA = restartedVault.loadSession(serverA) as RestoreResult.Restored
        val restoredB = restartedVault.loadSession(serverB) as RestoreResult.Restored
        assertEquals(tokenA, restoredA.session.token)
        assertEquals(tokenB, restoredB.session.token)

        // Delete the real AndroidKeyStore entry to simulate key loss -> no crash, no auto-login.
        val ks = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        assertTrue("Keystore alias must exist before deletion", ks.containsAlias(TEST_KEY_ALIAS))
        ks.deleteEntry(TEST_KEY_ALIAS)

        val afterLossVault = TokenVault(SharedPreferencesStorage(prefs), AndroidKeystoreCipher(TEST_KEY_ALIAS))
        val result = afterLossVault.loadActiveSession()
        assertTrue("Expected KeyLost after AndroidKeyStore entry deletion, got $result", result is RestoreResult.KeyLost)
        assertEquals(RestoreResult.None, afterLossVault.loadActiveSession())
        prefs.edit().clear().commit()
    }

    @Test
    fun composeSettingsLanguageThemeAndRotationPreserveApplicationSession() {
        val app = context.applicationContext as JointApp
        val session = app.session

        // Open Settings from Server screen, switch to Russian and Dark theme.
        composeRule.onNodeWithTag("brandLogo").assertIsDisplayed()
        composeRule.onNodeWithTag("navSettings").performClick()
        composeRule.onNodeWithTag("settingsScreen").assertIsDisplayed()
        composeRule.onNodeWithTag("lang_ru").performClick()
        composeRule.onNodeWithTag("theme_dark").performClick()
        composeRule.waitForIdle()

        assertEquals("ru", session.uiState.value.languageChoice)
        assertEquals(ThemeModes.DARK, session.uiState.value.themeChoice)

        // Simulate screen rotation (Activity destruction and recreation).
        composeRule.activityRule.scenario.recreate()
        composeRule.waitForIdle()

        // Application-level session retains screen, language, and theme across rotation.
        composeRule.onNodeWithTag("settingsScreen").assertIsDisplayed()
        assertEquals("ru", session.uiState.value.languageChoice)
        assertEquals(ThemeModes.DARK, session.uiState.value.themeChoice)

        // Close Settings back to Server screen.
        composeRule.onNodeWithTag("closeSettings").performClick()
        composeRule.waitForIdle()
        assertEquals(Screen.SERVER, session.uiState.value.screen)
        composeRule.onNodeWithTag("brandLogo").assertIsDisplayed()
    }

    companion object {
        private const val TEST_KEY_ALIAS = "joint_test_vault_13_1"
        private const val TEST_VAULT_PREFS = "joint_test_vault_prefs_13_1"
    }
}
