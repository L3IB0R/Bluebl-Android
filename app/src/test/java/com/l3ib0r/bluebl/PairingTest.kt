package com.l3ib0r.bluebl

import com.l3ib0r.bluebl.crypto.Identity
import com.l3ib0r.bluebl.crypto.Pairing
import com.l3ib0r.bluebl.crypto.toHex
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.security.MessageDigest

class PairingTest {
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
}
