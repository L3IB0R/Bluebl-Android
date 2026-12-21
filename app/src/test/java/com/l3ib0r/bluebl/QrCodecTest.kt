package com.l3ib0r.bluebl

import com.l3ib0r.bluebl.crypto.Identity
import com.l3ib0r.bluebl.crypto.Pairing
import com.l3ib0r.bluebl.crypto.QrCodec
import com.l3ib0r.bluebl.crypto.toHex
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class QrCodecTest {
    private val now = 1_700_000_000L

    /** Simula el plano Y de la cámara: QR escalado dentro de un marco oscuro. */
    private fun matrixToLuminanceBytes(
        matrix: com.google.zxing.common.BitMatrix,
        frameW: Int,
        frameH: Int,
        scale: Int = 2
    ): ByteArray {
        val out = ByteArray(frameW * frameH) { 24 } // fondo casi negro (como el escritorio)
        val qrW = matrix.width * scale
        val qrH = matrix.height * scale
        val ox = ((frameW - qrW) / 2).coerceAtLeast(0)
        val oy = ((frameH - qrH) / 2).coerceAtLeast(0)
        for (y in 0 until qrH) {
            for (x in 0 until qrW) {
                val fx = ox + x
                val fy = oy + y
                if (fx >= frameW || fy >= frameH) continue
                val on = matrix[x / scale, y / scale]
                out[fy * frameW + fx] = if (on) 0 else 255.toByte()
            }
        }
        return out
    }

    @Test
    fun qrDeEmparejamientoVaYVuelveDesdeElPlanoDeCamara() {
        val id = Identity.generate()
        val url = Pairing.buildVerifyUrl(id, "tecno-kj6", now, ByteArray(16) { 3 })
        val matrix = QrCodec.encodeMatrix(url, 480)
        assertNotNull("ZXing debe generar la matriz", matrix)

        val bytes = matrixToLuminanceBytes(matrix!!, frameW = 1280, frameH = 960, scale = 2)
        val decoded = QrCodec.decodeLuminance(bytes, 1280, 960)
        assertNotNull("El escáner debe leer el QR", decoded)
        assertEquals(url, decoded)

        val scanned = Pairing.parseVerifyUrl(decoded!!, now).getOrThrow()
        assertEquals("tecno-kj6", scanned.nickname)
        assertEquals(id.peerIdHex(), scanned.id)
        assertEquals(id.noisePublic().toHex(), scanned.noisePublic)
    }

    @Test
    fun planoOscuroNoDevuelveNada() {
        val bytes = ByteArray(640 * 480) { 20 }
        assertNull(QrCodec.decodeLuminance(bytes, 640, 480))
        assertNull(QrCodec.decodeLuminance(ByteArray(0), 640, 480))
        assertNull(QrCodec.decodeLuminance(ByteArray(10), 0, 0))
    }
}
