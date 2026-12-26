package com.l3ib0r.bluebl.data

import java.io.File
import java.util.Base64

/**
 * Historial persistente de #general en `filesDir/chat_history.ndjson`.
 *
 * Cada línea es un registro con campos codificados en Base64 (sin problemas
 * de escapes con emojis, tabuladores o saltos de línea):
 * `kind<TAB>b64(time)<TAB>b64(sender)<TAB>b64(text)<TAB>b64(senderId)`
 */
class ChatStore(filesDir: File, val maxLines: Int = DEFAULT_MAX_LINES) {
    private val file = File(filesDir, FILE_NAME)

    @Synchronized
    fun load(): List<ChatLine> {
        if (!file.exists()) return emptyList()
        val text = runCatching { file.readText() }.getOrNull() ?: return emptyList()
        return text.lineSequence()
            .mapNotNull { decodeLine(it) }
            .toList()
            .takeLast(maxLines)
    }

    @Synchronized
    fun save(lines: List<ChatLine>) {
        runCatching {
            file.parentFile?.mkdirs()
            val kept = lines.takeLast(maxLines)
            val body = kept.joinToString("\n") { encodeLine(it) }
            val tmp = File(file.parentFile, "$FILE_NAME.tmp")
            tmp.writeText(body)
            if (!tmp.renameTo(file)) {
                file.writeText(body)
                tmp.delete()
            }
        }
    }

    @Synchronized
    fun clear() {
        runCatching { if (file.exists()) file.delete() }
    }

    companion object {
        const val FILE_NAME = "chat_history.ndjson"
        const val DEFAULT_MAX_LINES = 500

        private fun b64(s: String): String =
            Base64.getEncoder().encodeToString(s.toByteArray(Charsets.UTF_8))

        private fun unb64(s: String): String? = runCatching {
            String(Base64.getDecoder().decode(s), Charsets.UTF_8)
        }.getOrNull()

        fun encodeLine(line: ChatLine): String = listOf(
            line.kind.name,
            b64(line.time),
            b64(line.sender),
            b64(line.text),
            b64(line.senderId),
            if (line.mentionedMe) "1" else "0",
            if (line.chatPeerId == null) "-" else b64(line.chatPeerId)
        ).joinToString("\t")

        fun decodeLine(raw: String): ChatLine? {
            if (raw.isBlank()) return null
            val parts = raw.split('\t')
            if (parts.size !in 5..7) return null
            val kind = runCatching { LineKind.valueOf(parts[0]) }.getOrNull() ?: return null
            val time = unb64(parts[1]) ?: return null
            val sender = unb64(parts[2]) ?: return null
            val text = unb64(parts[3]) ?: return null
            val senderId = unb64(parts[4]) ?: return null
            val mentionedMe = parts.size >= 6 && parts[5] == "1"
            val chatPeerId = if (parts.size >= 7 && parts[6] != "-") unb64(parts[6]) else null
            return ChatLine(
                time = time,
                kind = kind,
                sender = sender,
                text = text,
                senderId = senderId,
                mentionedMe = mentionedMe,
                chatPeerId = chatPeerId
            )
        }
    }
}
