package org.milk13.joint.android

import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test
import org.junit.runner.RunWith
import org.milk13.joint.client.texts.Messages

/**
 * Decision D9: verifies that shared UTF-8 Messages dictionaries load cleanly on Android.
 */
@RunWith(AndroidJUnit4::class)
class MessagesInstrumentedTest {

    @Test
    fun loadsEnglishAndRussianUtf8Texts() {
        val en = Messages.forChoice("en")
        val ru = Messages.forChoice("ru")

        assertEquals("en", en.language())
        assertEquals("ru", ru.language())
        assertFalse(en.get("login.logIn").startsWith("!"))
        assertFalse(ru.get("login.logIn").startsWith("!"))
        assertEquals("Войти", ru.get("login.logIn"))
    }
}
