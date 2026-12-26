package com.l3ib0r.bluebl.data

/**
 * Menciones `@apodo` dentro del chat público.
 *
 * Una mención sólo cuenta si coincide con el apodo de alguien activo en la
 * malla (sin distinguir mayúsculas). Si el texto no menciona a nadie del
 * catálogo, se envía como texto plano para no romper la compatibilidad.
 */
object Mentions {
    private val MENTION_REGEX = Regex("(?<![\\p{L}\\p{N}_.-])@([\\p{L}\\p{N}_-]+)")

    /** Devuelve los apodos activos mencionados en [text], en orden y sin repetir. */
    fun extract(text: String, activeNicks: List<String>): List<String> {
        val byLower = LinkedHashMap<String, String>()
        activeNicks.forEach { raw ->
            val nick = raw.trim()
            if (nick.isNotEmpty()) {
                byLower.putIfAbsent(nick.lowercase(), nick)
            }
        }
        if (byLower.isEmpty() || !text.contains('@')) return emptyList()
        val found = LinkedHashMap<String, String>()
        MENTION_REGEX.findAll(text).forEach { match ->
            val token = match.groupValues[1].lowercase()
            val canonical = byLower[token]
            if (canonical != null) {
                found.putIfAbsent(canonical.lowercase(), canonical)
            }
        }
        return found.values.toList()
    }

    /** ¿La lista [mentions] incluye el apodo propio? */
    fun mentionsMe(mentions: List<String>, myNick: String): Boolean {
        val mine = myNick.trim()
        if (mine.isEmpty()) return false
        return mentions.any { it.trim().equals(mine, ignoreCase = true) }
    }

    /** Quita las menciones del listado antes de mostrarlo (mantiene el texto intacto). */
    fun normalize(list: List<String>): List<String> =
        list.map { it.trim() }.filter { it.isNotEmpty() }.distinctBy { it.lowercase() }
}
