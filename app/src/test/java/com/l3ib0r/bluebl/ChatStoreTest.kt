package com.l3ib0r.bluebl

import com.l3ib0r.bluebl.data.ChatLine
import com.l3ib0r.bluebl.data.ChatStore
import com.l3ib0r.bluebl.data.LineKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class ChatStoreTest {
    @get:Rule
    val tmp = TemporaryFolder()

    private fun line(i: Int, kind: LineKind = LineKind.Peer, text: String = "mensaje $i") = ChatLine(
        time = "12:%02d".format(i % 60),
        kind = kind,
        sender = if (kind == LineKind.Own) "kaomi" else "vecino",
        text = text,
        senderId = "0460f6e8"
    )

    @Test
    fun idaYVueltaConservaCamposYEmojis() {
        val line = line(1, LineKind.Peer, "hola 🌙\tcon tabulador y\nsalto")
        val raw = ChatStore.encodeLine(line)
        val back = ChatStore.decodeLine(raw)
        assertNotNull(back)
        back!!
        assertEquals(LineKind.Peer, back.kind)
        assertEquals("12:01", back.time)
        assertEquals("vecino", back.sender)
        assertEquals("hola 🌙\tcon tabulador y\nsalto", back.text)
        assertEquals("0460f6e8", back.senderId)
    }

    @Test
    fun hiloPrivadoYLegacySeConservan() {
        val privada = line(2).copy(chatPeerId = "aabbccdd00112233", mentionedMe = true)
        val back = ChatStore.decodeLine(ChatStore.encodeLine(privada))
        assertNotNull(back)
        assertEquals("aabbccdd00112233", back!!.chatPeerId)
        org.junit.Assert.assertTrue(back.mentionedMe)
        // Línea antigua de 6 campos (sin chatPeerId): queda en #general.
        val raw = ChatStore.encodeLine(line(3))
        val legacy = ChatStore.decodeLine(raw.substringBeforeLast('\t'))
        assertNotNull(legacy)
        assertNull(legacy!!.chatPeerId)
    }

    @Test
    fun lineaBasuraSeIgnora() {
        assertNull(ChatStore.decodeLine(""))
        assertNull(ChatStore.decodeLine("no es una linea"))
        assertNull(ChatStore.decodeLine("Desconocido\tYQ==\tYQ==\tYQ==\tYQ=="))
    }

    @Test
    fun guardaYRecuperaEnDisco() {
        val store = ChatStore(tmp.root)
        val lines = (1..10).map { line(it) }
        store.save(lines)
        val loaded = store.load()
        assertEquals(10, loaded.size)
        assertEquals(lines.map { it.text }, loaded.map { it.text })
        // Los ids no se persisten: se regeneran únicos.
        assertEquals(loaded.size, loaded.map { it.id }.toSet().size)
    }

    @Test
    fun respetaElLimiteDeLineas() {
        val store = ChatStore(tmp.root, maxLines = 5)
        store.save((1..20).map { line(it) })
        val loaded = store.load()
        assertEquals(5, loaded.size)
        assertEquals((16..20).map { "mensaje $it" }, loaded.map { it.text })
    }

    @Test
    fun clearBorraElArchivo() {
        val store = ChatStore(tmp.root)
        store.save(listOf(line(1)))
        assertEquals(1, store.load().size)
        store.clear()
        assertEquals(0, store.load().size)
    }
}
