package com.l3ib0r.bluebl

import com.l3ib0r.bluebl.crypto.Identity
import com.l3ib0r.bluebl.crypto.Pairing
import com.l3ib0r.bluebl.crypto.toHex
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.security.MessageDigest

class PairingTest {
    private val now = 1_700_000_000L

    private fun urlDe(id: Identity, nick: String, ts: Long = now): String =
        Pairing.buildVerifyUrl(id, nick, ts, ByteArray(16) { 7 })

    @Test
    fun urlSeLeeConLaPropiaFirma() {
        val id = Identity.generate()
        val url = urlDe(id, "kaomi")
        val sc = Pairing.parseVerifyUrl(url, now).getOrThrow()
        assertEquals("kaomi", sc.nickname)
        assertEquals(id.noisePublic().toHex(), sc.noisePublic)
        assertEquals(id.signingPublic().toHex(), sc.signingPublic)
        assertEquals(id.peerIdHex(), sc.id)
    }

    @Test
    fun firmaTampeadaSeRechaza() {
        val id = Identity.generate()
        val url = urlDe(id, "kaomi")
        val last = url.last()
        val bad = url.dropLast(1) + if (last == '0') '1' else '0'
        assertTrue(Pairing.parseVerifyUrl(bad, now).isFailure)
    }

    @Test
    fun qrCaducadoSeRechaza() {
        val id = Identity.generate()
        val url = urlDe(id, "kaomi")
        assertTrue(Pairing.parseVerifyUrl(url, now + 301).isFailure)
        assertTrue(Pairing.parseVerifyUrl(url, now - 301).isFailure)
        assertTrue(Pairing.parseVerifyUrl(url, now + 299).isSuccess)
    }

    @Test
    fun nickConCaracteresRarosSobrevive() {
        val id = Identity.generate()
        val url = urlDe(id, "luna nube&ñ=1")
        val sc = Pairing.parseVerifyUrl(url, now).getOrThrow()
        assertEquals("luna nube&ñ=1", sc.nickname)
    }

    @Test
    fun urlQueNoEsBitchatSeRechaza() {
        assertTrue(Pairing.parseVerifyUrl("https://ejemplo.com", now).isFailure)
        assertTrue(Pairing.parseVerifyUrl("", now).isFailure)
    }

    @Test
    fun huellaComoLaApp() {
        val id = Identity.generate()
        val fp = Pairing.fingerprint(id.noisePublic())
        assertEquals(64, fp.length)
        val expected = MessageDigest.getInstance("SHA-256").digest(id.noisePublic()).toHex()
        assertEquals(expected, fp)

        val pretty = Pairing.formatFingerprint(fp)
        val lines = pretty.lines()
        assertEquals(4, lines.size)
        assertEquals(19, lines[0].length)
        assertTrue(pretty.all { it.isUpperCase() || it.isDigit() || it == ' ' || it == '\n' })
        assertEquals(fp, Pairing.fingerprintFromHex(id.noisePublic().toHex()))
    }

    @Test
    fun formatoDeHuellaConocido() {
        val fp = "00112233445566778899aabbccddeeff00112233445566778899aabbccddeeff"
        val pretty = Pairing.formatFingerprint(fp)
        assertEquals(
            "0011 2233 4455 6677\n8899 AABB CCDD EEFF\n0011 2233 4455 6677\n8899 AABB CCDD EEFF",
            pretty
        )
    }

    @Test
    fun urlCabeEnUnQrComodo() {
        val id = Identity.generate()
        val url = urlDe(id, "Kaomi")
        assertTrue("URL larga: ${url.length}", url.length < 400)
    }

    @Test
    fun nonceAleatorioDistinto() {
        val a = Pairing.randomNonce()
        val b = Pairing.randomNonce()
        assertEquals(16, a.size)
        assertNotNull(a)
        assertTrue(!a.contentEquals(b))
    }
}
