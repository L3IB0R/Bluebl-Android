package com.l3ib0r.bluebl.crypto

import com.l3ib0r.bluebl.proto.ChatMessage
import org.bouncycastle.crypto.digests.SHA256Digest
import org.bouncycastle.crypto.generators.HKDFBytesGenerator
import org.bouncycastle.crypto.modes.ChaCha20Poly1305
import org.bouncycastle.crypto.params.AEADParameters
import org.bouncycastle.crypto.params.HKDFParameters
import org.bouncycastle.crypto.params.KeyParameter
import java.security.SecureRandom
import java.util.UUID

/**
 * Mensajes privados cifrados de BlueBl (sobre v1).
 *
 * - Clave: X25519 entre las claves Noise de identidad + HKDF-SHA256.
 * - Cifra: ChaCha20-Poly1305 con nonce aleatorio de 12 bytes.
 * - AAD: versión + emisor + destinatario + timestamp del paquete.
 * - Sobre: `version(1) || nonce(12) || ciphertext || tag(16)`.
 * - El paquete exterior va firmado con Ed25519 y dirigido al peer ID
 *   del destinatario (solo alcance directo, sin relevo).
 */
object PrivateChat {
    const val VERSION: Byte = 1
    const val CAP_PRIVATE: Long = 0x01L
    private val SALT = "bluebl-dm-v1".toByteArray(Charsets.US_ASCII)
    private val INFO_PREFIX = "bluebl-dm-v1".toByteArray(Charsets.US_ASCII)

    fun randomNonce(): ByteArray = ByteArray(12).also { SecureRandom().nextBytes(it) }

    fun deriveKey(sharedSecret: ByteArray, senderId: ByteArray, recipientId: ByteArray): ByteArray {
        require(senderId.size == 8 && recipientId.size == 8)
        val info = INFO_PREFIX + senderId + recipientId
        val gen = HKDFBytesGenerator(SHA256Digest())
        gen.init(HKDFParameters(sharedSecret, SALT, info))
        val key = ByteArray(32)
        gen.generateBytes(key, 0, key.size)
        return key
    }

    fun buildAad(senderId: ByteArray, recipientId: ByteArray, timestampMs: Long): ByteArray {
        val ts = ByteArray(8)
        for (i in 0 until 8) {
            ts[i] = ((timestampMs ushr (56 - i * 8)) and 0xFF).toByte()
        }
        return INFO_PREFIX + senderId + recipientId + ts
    }

    fun encrypt(key: ByteArray, nonce: ByteArray, plaintext: ByteArray, aad: ByteArray): ByteArray {
        require(nonce.size == 12)
        val cipher = ChaCha20Poly1305()
        cipher.init(true, AEADParameters(KeyParameter(key), 128, nonce, aad))
        val out = ByteArray(1 + nonce.size + cipher.getOutputSize(plaintext.size))
        out[0] = VERSION
        System.arraycopy(nonce, 0, out, 1, nonce.size)
        val bodyOff = 1 + nonce.size
        var pos = bodyOff + cipher.processBytes(plaintext, 0, plaintext.size, out, bodyOff)
        // En BouncyCastle doFinal(out, off) escribe el tag en `out[off..]` y
        // devuelve cuántos bytes añadió (16).
        val extra = cipher.doFinal(out, pos)
        pos += extra
        return out.copyOf(pos)
    }

    fun decrypt(key: ByteArray, envelope: ByteArray, aad: ByteArray): ByteArray? {
        if (envelope.size < 1 + 12 + 16) return null
        if (envelope[0] != VERSION) return null
        val nonce = envelope.copyOfRange(1, 13)
        val cipherLen = envelope.size - 13
        val cipher = ChaCha20Poly1305()
        cipher.init(false, AEADParameters(KeyParameter(key), 128, nonce, aad))
        val plain = ByteArray(cipher.getOutputSize(cipherLen))
        return runCatching {
            var pos = cipher.processBytes(envelope, 13, cipherLen, plain, 0)
            pos += cipher.doFinal(plain, pos)
            plain.copyOf(pos)
        }.getOrNull()
    }

    /** Construye el sobre cifrado con un ChatMessage interior. */
    fun seal(
        identity: Identity,
        peerNoisePublic: ByteArray,
        recipientId: ByteArray,
        senderNickname: String,
        text: String,
        timestampMs: Long = System.currentTimeMillis(),
        nonce: ByteArray = randomNonce(),
        messageId: String = UUID.randomUUID().toString().replace("-", "").take(16),
        flagsPrivate: Boolean = true
    ): ByteArray {
        val senderId = identity.peerId()
        val inner = ChatMessage(
            id = messageId,
            sender = senderNickname,
            content = text,
            timestampMs = timestampMs,
            isPrivate = flagsPrivate
        )
        val shared = identity.x25519Shared(peerNoisePublic)
        val key = deriveKey(shared, senderId, recipientId)
        val aad = buildAad(senderId, recipientId, timestampMs)
        return encrypt(key, nonce, inner.encode(), aad)
    }

    /** Descifra y devuelve el ChatMessage interior, o null si es inválido. */
    fun open(
        identity: Identity,
        peerNoisePublic: ByteArray,
        senderId: ByteArray,
        recipientId: ByteArray,
        timestampMs: Long,
        envelope: ByteArray
    ): ChatMessage? {
        val shared = identity.x25519Shared(peerNoisePublic)
        val key = deriveKey(shared, senderId, recipientId)
        val aad = buildAad(senderId, recipientId, timestampMs)
        val plain = decrypt(key, envelope, aad) ?: return null
        return runCatching { ChatMessage.decode(plain) }
            .getOrNull()
            ?.takeIf { it.content.isNotEmpty() && it.sender.isNotEmpty() }
    }
}
