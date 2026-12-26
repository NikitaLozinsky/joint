package org.milk13.joint.android

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.milk13.joint.client.core.ServerAddress
import org.milk13.joint.client.texts.Messages
import org.milk13.joint.protocol.ProtocolConstants

class ServerAddressValidationTest {

    @Test
    fun parsesHostAndDefaultPort() {
        val address = ServerAddress.parse("10.0.2.2")
        assertEquals("10.0.2.2", address.host())
        assertEquals(ProtocolConstants.DEFAULT_PORT, address.port())
        assertFalse(address.secure())
    }

    @Test
    fun parsesHttpsWithExplicitPort() {
        val address = ServerAddress.parse("https://example.local:28443/")
        assertEquals("example.local", address.host())
        assertEquals(28443, address.port())
        assertTrue(address.secure())
    }

    @Test
    fun messagesLoadInEnglishAndRussian() {
        val en = Messages.forChoice("en")
        val ru = Messages.forChoice("ru")
        assertEquals("Log in", en.get("login.logIn"))
        assertEquals("Войти", ru.get("login.logIn"))
    }
}
