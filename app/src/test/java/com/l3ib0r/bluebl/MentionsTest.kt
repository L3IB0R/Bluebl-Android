package com.l3ib0r.bluebl

import com.l3ib0r.bluebl.crypto.toHex
import com.l3ib0r.bluebl.data.ChatLine
import com.l3ib0r.bluebl.data.ChatStore
import com.l3ib0r.bluebl.data.LineKind
import com.l3ib0r.bluebl.data.Mentions
import com.l3ib0r.bluebl.proto.ChatMessage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Base64

class MentionsTest {

    @Test
    fun extractsOnlyActiveNicknamesIgnoringCaseAndRepeats() {
        val active = listOf("Luna", "kai-2", "neón")
        assertEquals(
            listOf("Luna", "kai-2"),
            Mentions.extract("@luna y @KAI-2, otra vez @luna!", active)
        )
        assertEquals(listOf("neón"), Mentions.extract("hola @NEÓN", active))
        assertTrue(Mentions.extract("hola @desconocida", active).isEmpty())
        assertTrue(Mentions.extract("correo@luna", active).isEmpty())
        assertTrue(Mentions.extract("sin arroba", active).isEmpty())
        assertTrue(Mentions.extract("@luna", emptyList()).isEmpty())
    }

    @Test
    fun detectsMentionsToMeCaseInsensitively() {
        assertTrue(Mentions.mentionsMe(listOf("luna"), "Luna"))
        assertTrue(Mentions.mentionsMe(listOf("LUNA"), "luna"))
        assertFalse(Mentions.mentionsMe(listOf("kai"), "luna"))
        assertFalse(Mentions.mentionsMe(emptyList(), "luna"))
        assertFalse(Mentions.mentionsMe(listOf("luna"), ""))
    }

    @Test
    fun binaryChatMessageWithMentionsMatchesCrossFixture() {
        // Mismo fixture que la terminal (Rust): flags=MENTIONS, ts=1700000000123,
        // id=ab12cd34, sender=neon, content="hola @luna", mentions=["luna"].
        val fixture = "200000018bcfe5687b086162313263643334046e656f6e000a686f6c6120406c756e6101046c756e61"
        val msg = ChatMessage(
            id = "ab12cd34",
            sender = "neon",
            content = "hola @luna",
            timestampMs = 1_700_000_000_123L,
            mentions = listOf("luna")
        )
        assertEquals(fixture, msg.encode().toHex())
        val decoded = ChatMessage.decode(fixture.hexToBytes())
        assertEquals(listOf("luna"), decoded.mentions)
        assertEquals("hola @luna", decoded.content)
        assertEquals("neon", decoded.sender)
        assertEquals(null, decoded.channel)
    }

    @Test
    fun chatStoreRoundTripsMentionFlagAndReadsLegacyLines() {
        val line = ChatLine(
            time = "10:00",
            kind = LineKind.Peer,
            sender = "Luna",
            text = "hola @yo",
            senderId = "aabbccddeeff0011",
            mentionedMe = true
        )
        val raw = ChatStore.encodeLine(line)
        val back = ChatStore.decodeLine(raw)
        assertEquals(line.copy(id = back!!.id), back)
        assertTrue(back.mentionedMe)

        val b64 = { s: String -> Base64.getEncoder().encodeToString(s.toByteArray(Charsets.UTF_8)) }
        val legacy = listOf(
            "Peer", b64("10:01"), b64("Luna"), b64("hola"), b64("aabbccddeeff0011")
        ).joinToString("\t")
        val legacyLine = ChatStore.decodeLine(legacy)
        assertEquals("hola", legacyLine!!.text)
        assertFalse(legacyLine.mentionedMe)
    }

    private fun String.hexToBytes(): ByteArray {
        require(length % 2 == 0)
        return ByteArray(length / 2) { i ->
            substring(i * 2, i * 2 + 2).toInt(16).toByte()
        }
    }
}
