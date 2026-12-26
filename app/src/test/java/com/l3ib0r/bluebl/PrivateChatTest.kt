package com.l3ib0r.bluebl

import com.l3ib0r.bluebl.crypto.Identity
import com.l3ib0r.bluebl.crypto.PrivateChat
import com.l3ib0r.bluebl.crypto.toHex
import com.l3ib0r.bluebl.proto.MsgType
import com.l3ib0r.bluebl.proto.Packet
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PrivateChatTest {

    private fun alice() = Identity.fromBytes(ByteArray(32) { 0x11 }, ByteArray(32) { 0x11 })
    private fun bob() = Identity.fromBytes(ByteArray(32) { 0x22 }, ByteArray(32) { 0x22 })

    @Test
    fun fixtureCruzadoConTerminal() {
        val a = alice()
        val b = bob()
        assertEquals("d19bf3f082782c87", a.peerIdHex())
        assertEquals("65cf5c9b1de5d41f", b.peerIdHex())
        val nonce = ByteArray(12) { it.toByte() }
        val ts = 1_700_000_000_456L
        val env = PrivateChat.seal(
            identity = a,
            peerNoisePublic = b.noisePublic(),
            recipientId = b.peerId(),
            senderNickname = "luna",
            text = "hola secreto",
            timestampMs = ts,
            nonce = nonce,
            messageId = "deadbeefcafebabe"
        )
        // Mismo sobre que el test fixture_cruzado_con_android (Rust).
        assertEquals(
            "01000102030405060708090a0b72c248556f62602b300ab053efa7a33ea6ed9840648d7f1a5b7bdf68d6bfeb491126f1bc2796b3afa5e3611bb96239cfe976b27a2949e4323ff0e90cbb",
            env.toHex()
        )
        val msg = PrivateChat.open(
            identity = b,
            peerNoisePublic = a.noisePublic(),
            senderId = a.peerId(),
            recipientId = b.peerId(),
            timestampMs = ts,
            envelope = env
        )
        assertNotNull(msg)
        assertEquals("luna", msg!!.sender)
        assertEquals("hola secreto", msg.content)
        assertTrue(msg.isPrivate)
    }

    @Test
    fun paqueteDirigidoFirmadoCruzadoConTerminal() {
        val a = alice()
        val b = bob()
        val nonce = ByteArray(12) { it.toByte() }
        val ts = 1_700_000_000_456L
        val env = PrivateChat.seal(
            identity = a,
            peerNoisePublic = b.noisePublic(),
            recipientId = b.peerId(),
            senderNickname = "luna",
            text = "hola secreto",
            timestampMs = ts,
            nonce = nonce,
            messageId = "deadbeefcafebabe"
        )
        val pkt = Packet(
            msgType = MsgType.MESSAGE,
            ttl = 1,
            timestamp = ts,
            sender = a.peerId(),
            recipient = b.peerId(),
            payload = env
        )
        pkt.sign(a)
        // Mismo paquete firmado que fixture_cruzado_con_android (Rust).
        assertEquals(
            "0102010000018bcfe569c803004ad19bf3f082782c8765cf5c9b1de5d41f01000102030405060708090a0b72c248556f62602b300ab053efa7a33ea6ed9840648d7f1a5b7bdf68d6bfeb491126f1bc2796b3afa5e3611bb96239cfe976b27a2949e4323ff0e90cbb6440ee7556fc90f0856ec43ad0f8fe9b45017f42337f9a0e84632877d125e514c0600b72943e4237424a432344dbb68e10ed21ee72d34e976d5ea7657c28980358585858585858585858585858585858585858585858585858585858585858585858585858585858585858585858585858585858585858585858585858585858585858585858585858585858585858585858585858585858",
            pkt.encode(true).toHex()
        )
        val decoded = Packet.decode(pkt.encode(true))
        assertEquals(1, decoded.ttl)
        assertTrue(decoded.recipient!!.contentEquals(b.peerId()))
        // El destinatario verifica la firma con la clave pública de firma de a.
        assertTrue(decoded.verify(a.signingPublic()))
        val inner = PrivateChat.open(
            identity = b,
            peerNoisePublic = a.noisePublic(),
            senderId = decoded.sender,
            recipientId = b.peerId(),
            timestampMs = decoded.timestamp,
            envelope = decoded.payload
        )
        assertNotNull(inner)
        assertEquals("hola secreto", inner!!.content)
    }

    @Test
    fun manipularSobreOTimestampFalla() {
        val a = alice()
        val b = bob()
        val ts = 1_700_000_000_456L
        val env = PrivateChat.seal(
            identity = a,
            peerNoisePublic = b.noisePublic(),
            recipientId = b.peerId(),
            senderNickname = "luna",
            text = "hola",
            timestampMs = ts,
            nonce = ByteArray(12) { 3 },
            messageId = "0123456789abcdef"
        )
        assertNull(
            PrivateChat.open(b, a.noisePublic(), a.peerId(), b.peerId(), ts + 1, env)
        )
        val bad = env.copyOf()
        bad[bad.lastIndex] = (bad[bad.lastIndex].toInt() xor 0xFF).toByte()
        assertNull(
            PrivateChat.open(b, a.noisePublic(), a.peerId(), b.peerId(), ts, bad)
        )
        // Un tercero con otra identidad no puede abrirlo.
        val eve = Identity.fromBytes(ByteArray(32) { 0x33 }, ByteArray(32) { 0x33 })
        assertNull(
            PrivateChat.open(eve, a.noisePublic(), a.peerId(), b.peerId(), ts, env)
        )
    }
}
