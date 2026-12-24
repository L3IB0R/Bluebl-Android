package com.l3ib0r.bluebl.crypto

import java.security.MessageDigest

/**
 * Verificación de identidad entre dispositivos: huella digital (SHA-256 de la
 * clave pública Noise) para comparar a ojo entre dos pantallas.
 * El QR/cámara se retiró para reducir permisos y complejidad.
 */
object Pairing {
    /** Huella digital: SHA-256 de la clave pública Noise en hex minúsculas. */
    fun fingerprint(noisePublic: ByteArray): String =
        MessageDigest.getInstance("SHA-256").digest(noisePublic).toHex()

    /** Huella a partir de la clave pública Noise en hex (como viaja en el announce). */
    fun fingerprintFromHex(noiseHex: String): String? {
        val bytes = noiseHex.hexToBytesOrNull() ?: return null
        if (bytes.size != 32) return null
        return fingerprint(bytes)
    }

    /**
     * Formatea la huella como mayúsculas, grupos de 4 caracteres y
     * cuatro grupos por línea (64 hex → 4 líneas de 16).
     */
    fun formatFingerprint(fp: String): String {
        val upper = fp.uppercase()
        return buildString {
            upper.forEachIndexed { i, ch ->
                if (i > 0) {
                    if (i % 16 == 0) append('\n') else if (i % 4 == 0) append(' ')
                }
                append(ch)
            }
        }
    }
}
