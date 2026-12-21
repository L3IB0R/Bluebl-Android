package com.l3ib0r.bluebl.crypto

import java.io.ByteArrayOutputStream
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64

/** Contacto leído de un QR `bitchat://verify`. */
data class ScannedContact(
    val id: String,
    val nickname: String,
    val noisePublic: String,
    val signingPublic: String
)

/**
 * Emparejamiento compatible con la app de referencia y con BlueBl de terminal:
 * QR `bitchat://verify` firmado con Ed25519 + huella digital (SHA-256 de la
 * clave pública Noise) para comparar a ojo entre dos pantallas.
 */
object Pairing {
    /** Contexto de firma del QR (idéntico al de la app de referencia). */
    const val CONTEXT = "bitchat-verify-v1"

    /** Versión del esquema del QR. */
    const val SCHEMA = 1

    /** Vigencia del QR: se rechazan los mayores de 5 minutos. */
    const val QR_MAX_AGE_SECS = 5 * 60L

    private const val PREFIX = "bitchat://verify?"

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
     * Formatea la huella como la app: mayúsculas, grupos de 4 caracteres y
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

    /**
     * Bytes canónicos que firma el QR: cada campo con su longitud delante
     * (≤255 bytes) y en el orden fijo del esquema.
     */
    private fun canonicalBytes(
        v: Int,
        noise: String,
        sign: String,
        npub: String,
        nick: String,
        ts: Long,
        nonce: String
    ): ByteArray {
        val fields = listOf(
            CONTEXT,
            v.toString(),
            noise.lowercase(),
            sign.lowercase(),
            npub,
            nick,
            ts.toString(),
            nonce
        )
        val out = ByteArrayOutputStream()
        for (field in fields) {
            val bytes = field.toByteArray(Charsets.UTF_8)
            val take = minOf(bytes.size, 255)
            out.write(take)
            out.write(bytes, 0, take)
        }
        return out.toByteArray()
    }

    /** Nonce aleatorio de 16 bytes para un QR nuevo. */
    fun randomNonce(): ByteArray = ByteArray(16).also { SecureRandom().nextBytes(it) }

    /**
     * Construye la URL `bitchat://verify?…` firmada con nuestra clave Ed25519.
     * `tsSecs` en segundos Unix.
     */
    fun buildVerifyUrl(
        identity: Identity,
        nickname: String,
        tsSecs: Long,
        nonce: ByteArray = randomNonce()
    ): String {
        val noise = identity.noisePublic().toHex()
        val sign = identity.signingPublic().toHex()
        val nonceB64 = base64Url(nonce)
        val nick = sanitizeNick(nickname)
        val msg = canonicalBytes(SCHEMA, noise, sign, "", nick, tsSecs, nonceB64)
        val sig = identity.sign(msg).toHex()
        return "$PREFIX" +
            "v=$SCHEMA&noise=$noise&sign=$sign&nick=${percentEncode(nick)}" +
            "&ts=$tsSecs&nonce=$nonceB64&sig=$sig"
    }

    /**
     * Lee una URL `bitchat://verify?…`: valida firma y frescura (±5 min) y
     * deriva el peer ID de la clave pública (misma regla canónica que el announce).
     */
    fun parseVerifyUrl(url: String, nowSecs: Long): Result<ScannedContact> {
        val trimmed = url.trim()
        if (!trimmed.startsWith(PREFIX)) {
            return Result.failure(IllegalArgumentException("no es un QR de bitchat (esperaba bitchat://verify?…)"))
        }
        val rest = trimmed.removePrefix(PREFIX)

        var v: Int? = null
        var noise: String? = null
        var sign: String? = null
        var nick: String? = null
        var ts: Long? = null
        var nonce: String? = null
        var sig: String? = null

        for (pair in rest.split('&')) {
            val eq = pair.indexOf('=')
            val k = if (eq >= 0) pair.substring(0, eq) else pair
            val rawVal = if (eq >= 0) pair.substring(eq + 1) else ""
            val value = runCatching { percentDecode(rawVal) }.getOrElse {
                return Result.failure(IllegalArgumentException("URL malformada: ${it.message}"))
            }
            when (k) {
                "v" -> v = value.toIntOrNull()
                "noise" -> noise = value.lowercase()
                "sign" -> sign = value.lowercase()
                "nick" -> nick = value
                "ts" -> ts = value.toLongOrNull()
                "nonce" -> nonce = value
                "sig" -> sig = value.lowercase()
                else -> {} // npub y compañía: ignorados
            }
        }

        if (v == null || noise == null || sign == null || nick == null || ts == null || nonce == null || sig == null) {
            return Result.failure(IllegalArgumentException("falta un campo del QR"))
        }
        if (v != SCHEMA) {
            return Result.failure(IllegalArgumentException("versión de QR no soportada: $v"))
        }
        // Frescura en ambos sentidos: un QR fechado en el futuro no gana ventana.
        if (kotlin.math.abs(nowSecs - ts) > QR_MAX_AGE_SECS) {
            return Result.failure(IllegalStateException("el QR caducó (dura 5 min) — genera uno nuevo con /pair"))
        }
        val noiseBytes = hexFixed(noise, 32)
            ?: return Result.failure(IllegalArgumentException("clave pública con tamaño distinto de 32 bytes"))
        val signBytes = hexFixed(sign, 32)
            ?: return Result.failure(IllegalArgumentException("clave pública con tamaño distinto de 32 bytes"))
        val sigBytes = hexFixed(sig, 64)
            ?: return Result.failure(IllegalArgumentException("firma con tamaño distinto de 64 bytes"))

        val msg = canonicalBytes(v, noise, sign, "", nick, ts, nonce)
        if (!Identity.verifySignature(sigBytes, msg, signBytes)) {
            return Result.failure(IllegalStateException("la firma del QR no coincide con su clave pública"))
        }
        return Result.success(
            ScannedContact(
                id = Identity.derivePeerId(noiseBytes).toHex(),
                nickname = nick,
                noisePublic = noise,
                signingPublic = sign
            )
        )
    }

    /** Apodo apto para el QR: igual que el original, `|` se vuelve `_`. */
    private fun sanitizeNick(nick: String): String {
        val clean = nick.map { if (it == '|') '_' else it }.joinToString("")
        return if (clean.trim().isEmpty()) "bluebl" else clean
    }

    /** Percent-encoding RFC 3986 (lo que hace URLComponents). */
    private fun percentEncode(s: String): String {
        val out = StringBuilder()
        for (b in s.toByteArray(Charsets.UTF_8)) {
            val c = b.toInt() and 0xFF
            val ch = c.toChar()
            if (ch in 'A'..'Z' || ch in 'a'..'z' || ch in '0'..'9' || ch == '-' || ch == '.' || ch == '_' || ch == '~') {
                out.append(ch)
            } else {
                out.append('%').append("%02X".format(c))
            }
        }
        return out.toString()
    }

    /** Percent-decoding (sólo %XX; «+» se queda como «+»). */
    private fun percentDecode(s: String): String {
        val bytes = s.toByteArray(Charsets.UTF_8)
        val out = ByteArrayOutputStream(bytes.size)
        var i = 0
        while (i < bytes.size) {
            if (bytes[i] == '%'.code.toByte()) {
                if (i + 3 > bytes.size) throw IllegalArgumentException("URL malformada (% suelto)")
                val hex = String(bytes, i + 1, 2, Charsets.US_ASCII)
                val value = hex.toIntOrNull(16) ?: throw IllegalArgumentException("URL malformada: %$hex no es hex")
                out.write(value)
                i += 3
            } else {
                out.write(bytes[i].toInt())
                i += 1
            }
        }
        return out.toString(Charsets.UTF_8.name())
    }

    /** Base64 URL-safe sin relleno (16 bytes → 22 caracteres). */
    private fun base64Url(data: ByteArray): String =
        Base64.getUrlEncoder().withoutPadding().encodeToString(data)

    private fun hexFixed(s: String, bytes: Int): ByteArray? {
        if (s.length != bytes * 2) return null
        val decoded = s.hexToBytesOrNull() ?: return null
        return if (decoded.size == bytes) decoded else null
    }
}
