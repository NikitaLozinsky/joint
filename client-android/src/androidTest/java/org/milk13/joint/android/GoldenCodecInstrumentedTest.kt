package org.milk13.joint.android

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.json.JSONArray
import org.json.JSONObject
import org.json.JSONTokener
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.milk13.joint.protocol.JsonCodec
import org.milk13.joint.protocol.api.RenameGroupRequest
import org.milk13.joint.protocol.api.AddMemberRequest
import org.milk13.joint.protocol.api.ApiError
import org.milk13.joint.protocol.api.AuditEntry
import org.milk13.joint.protocol.api.AuthRequest
import org.milk13.joint.protocol.api.AuthResponse
import org.milk13.joint.protocol.api.BoardSummary
import org.milk13.joint.protocol.api.BoardColumn
import org.milk13.joint.protocol.api.Card
import org.milk13.joint.protocol.api.Board
import org.milk13.joint.protocol.api.BoardPatch
import org.milk13.joint.protocol.api.CardRef
import org.milk13.joint.protocol.api.CreateBoardRequest
import org.milk13.joint.protocol.api.CreateInviteRequest
import org.milk13.joint.protocol.api.InviteResponse
import org.milk13.joint.protocol.api.ServerSettings
import org.milk13.joint.protocol.api.TransferOwnerRequest
import org.milk13.joint.protocol.api.UpdateBoardRequest
import org.milk13.joint.protocol.api.UpdateServerSettingsRequest
import org.milk13.joint.protocol.api.CreateColumnRequest
import org.milk13.joint.protocol.api.UpdateColumnRequest
import org.milk13.joint.protocol.api.MoveColumnRequest
import org.milk13.joint.protocol.api.CreateCardRequest
import org.milk13.joint.protocol.api.UpdateCardRequest
import org.milk13.joint.protocol.api.MoveCardRequest
import org.milk13.joint.protocol.message.BoardChangedPayload
import org.milk13.joint.protocol.api.ChatSummary
import org.milk13.joint.protocol.api.CreateChatRequest
import org.milk13.joint.protocol.api.ReadRequest
import org.milk13.joint.protocol.api.RoleRequest
import org.milk13.joint.protocol.api.ServerInfo
import org.milk13.joint.protocol.api.UserSummary
import org.milk13.joint.protocol.message.AckPayload
import org.milk13.joint.protocol.message.AuthPayload
import org.milk13.joint.protocol.message.ChatMessagePayload
import org.milk13.joint.protocol.message.ChatRemovedPayload
import org.milk13.joint.protocol.message.ChatUpdatedPayload
import org.milk13.joint.protocol.message.ErrorPayload
import org.milk13.joint.protocol.message.MessageType
import org.milk13.joint.protocol.message.UserUpdatedPayload
import java.nio.charset.StandardCharsets

/**
 * Decision D7 / card 8.4: verifies that all shared Java 17 record DTOs and Envelope payloads
 * in protocol/src/test/resources/golden/ deserialize and round-trip through JsonCodec on
 * Android (including API < 34 where D8 desugars records).
 */
@RunWith(AndroidJUnit4::class)
class GoldenCodecInstrumentedTest {

    private val codec = JsonCodec()

    private val dtoTypes: Map<String, Class<*>> = mapOf(
        "AckPayload" to AckPayload::class.java,
        "RenameGroupRequest" to RenameGroupRequest::class.java,
        "AddMemberRequest" to AddMemberRequest::class.java,
        "ApiError" to ApiError::class.java,
        "AuditEntry" to AuditEntry::class.java,
        "AuthPayload" to AuthPayload::class.java,
        "AuthRequest" to AuthRequest::class.java,
        "AuthResponse" to AuthResponse::class.java,
        "ChatMessagePayload" to ChatMessagePayload::class.java,
        "BoardSummary" to BoardSummary::class.java,
        "BoardColumn" to BoardColumn::class.java,
        "Card" to Card::class.java,
        "Board" to Board::class.java,
        "BoardPatch" to BoardPatch::class.java,
        "CardRef" to CardRef::class.java,
        "CreateBoardRequest" to CreateBoardRequest::class.java,
        "CreateInviteRequest" to CreateInviteRequest::class.java,
        "InviteResponse" to InviteResponse::class.java,
        "ServerSettings" to ServerSettings::class.java,
        "TransferOwnerRequest" to TransferOwnerRequest::class.java,
        "UpdateBoardRequest" to UpdateBoardRequest::class.java,
        "UpdateServerSettingsRequest" to UpdateServerSettingsRequest::class.java,
        "CreateColumnRequest" to CreateColumnRequest::class.java,
        "UpdateColumnRequest" to UpdateColumnRequest::class.java,
        "MoveColumnRequest" to MoveColumnRequest::class.java,
        "CreateCardRequest" to CreateCardRequest::class.java,
        "UpdateCardRequest" to UpdateCardRequest::class.java,
        "MoveCardRequest" to MoveCardRequest::class.java,
        "BoardChangedPayload" to BoardChangedPayload::class.java,
        "ChatSummary" to ChatSummary::class.java,
        "ChatRemovedPayload" to ChatRemovedPayload::class.java,
        "ChatUpdatedPayload" to ChatUpdatedPayload::class.java,
        "CreateChatRequest" to CreateChatRequest::class.java,
        "ErrorPayload" to ErrorPayload::class.java,
        "ReadRequest" to ReadRequest::class.java,
        "RoleRequest" to RoleRequest::class.java,
        "ServerInfo" to ServerInfo::class.java,
        "UserSummary" to UserSummary::class.java,
        "UserUpdatedPayload" to UserUpdatedPayload::class.java,
    )

    @Test
    fun allGoldenDtosAndEnvelopesRoundTripWithContents() {
        val assets = InstrumentationRegistry.getInstrumentation().context.assets
        val jsonFiles = (assets.list("") ?: emptyArray())
            .filter { it.endsWith(".json") }
            .sorted()

        assertTrue("Expected golden JSON assets to be mounted", jsonFiles.isNotEmpty())

        val tested = mutableSetOf<String>()

        for (file in jsonFiles) {
            val raw = assets.open(file).use { it.readBytes().toString(StandardCharsets.UTF_8) }
            if (file.startsWith("Envelope.")) {
                val wireName = file.removePrefix("Envelope.").removeSuffix(".json")
                val expectedType = MessageType.values().firstOrNull { it.wireName() == wireName }
                assertNotNull("Unknown Envelope wireName in $file", expectedType)

                val envelope = codec.decode(raw)
                assertEquals("Envelope type for $file", expectedType, envelope.type())
                assertNotNull("Envelope id for $file", envelope.id())
                assertNotNull("Envelope payload for $file", envelope.payload())

                val encoded = codec.encode(envelope)
                assertEquals(
                    "Round-trip JSON mismatch for $file",
                    canonicalJson(raw),
                    canonicalJson(encoded)
                )
                tested.add(file)
            } else {
                val baseName = file.substringBefore('.')
                val clazz = dtoTypes[baseName]
                assertNotNull("Unmapped golden DTO file: $file", clazz)

                val value = codec.fromJson(raw, clazz)
                assertNotNull("Deserialized null for $file", value)
                verifyDtoContents(file, value)

                val written = codec.toJson(value)
                assertEquals(
                    "Round-trip JSON mismatch for $file",
                    canonicalJson(raw),
                    canonicalJson(written)
                )
                tested.add(file)
            }
        }

        assertEquals("Not all golden files were covered", jsonFiles.toSet(), tested)
    }

    private fun canonicalJson(raw: String): Any? {
        return normalize(JSONTokener(raw).nextValue())
    }

    private fun normalize(value: Any?): Any? {
        return when (value) {
            is JSONObject -> {
                val map = sortedMapOf<String, Any?>()
                val keys = value.keys()
                while (keys.hasNext()) {
                    val key = keys.next()
                    map[key] = normalize(value.get(key))
                }
                map
            }
            is JSONArray -> {
                (0 until value.length()).map { normalize(value.get(it)) }
            }
            JSONObject.NULL -> null
            else -> value
        }
    }

    private fun verifyDtoContents(file: String, value: Any) {
        when (value) {
            is ServerInfo -> {
                assertFalse("$file name empty", value.name().isBlank())
                assertTrue("$file protocolVersion > 0", value.protocolVersion() > 0)
            }
            is AuthResponse -> {
                assertFalse("$file token empty", value.token().isBlank())
                assertFalse("$file username empty", value.username().isBlank())
                assertNotNull("$file expiresAt null", value.expiresAt())
            }
            is ChatSummary -> {
                assertTrue("$file id > 0", value.id() > 0)
                assertFalse("$file kind empty", value.kind().isBlank())
                assertFalse("$file title empty", value.title().isBlank())
            }
            is ChatMessagePayload -> {
                assertTrue("$file messageId > 0", value.messageId() > 0)
                assertFalse("$file author empty", value.author().isBlank())
                assertFalse("$file text empty", value.text().isBlank())
                assertNotNull("$file sentAt null", value.sentAt())
            }
            is UserSummary -> {
                assertFalse("$file username empty", value.username().isBlank())
                assertFalse("$file role empty", value.role().isBlank())
            }
            is ApiError -> {
                assertFalse("$file code empty", value.code().isBlank())
                assertFalse("$file message empty", value.message().isBlank())
            }
            is CreateChatRequest -> {
                assertFalse("$file kind empty", value.kind().isBlank())
            }
        }
    }
}
