package com.l3ib0r.bluebl.data

/** Grupo de emotes de texto que se muestran en el selector de la barra de mensajes. */
data class EmoteGroup(
    val title: String,
    val emotes: List<String>
)

/**
 * Catálogo de emotes de texto (sin emojis gráficos) para insertar en los mensajes.
 * Son texto plano: viajan tal cual por la malla y se ven igual en Android y terminal.
 */
object Emotes {
    val groups: List<EmoteGroup> = listOf(
        EmoteGroup(
            title = "Clásicos",
            emotes = listOf(
                ":)", ":-)", ":D", ":P", ";)", ":o", ":(", ":/", ":'(", "xD", "^^", "^.^"
            )
        ),
        EmoteGroup(
            title = "Tiernos",
            emotes = listOf(
                "uwu", "owo", "UwU", "OwO", ":3", ">w<", "x3", "-w-", "<3", "</3"
            )
        ),
        EmoteGroup(
            title = "Kaomoji",
            emotes = listOf(
                "(^_^)", "(>_<)", "(T_T)", "(-_-)", "(o_o)", "(*_*)",
                "\\(^o^)/", "¯\\_(ツ)_/¯", "(╯°□°)╯︵ ┻━┻", "(づ｡◕‿‿◕｡)づ"
            )
        )
    )

    /** Todos los emotes en orden, sin repetidos. */
    val all: List<String> = groups.flatMap { it.emotes }.distinct()

    /**
     * Inserta un emote al final del texto, separándolo con un espacio solo si hace
     * falta. Así «hola» + «uwu» queda «hola uwu» y un campo vacío queda «uwu».
     */
    fun insert(current: String, emote: String): String {
        if (current.isEmpty()) return emote
        if (current.last().isWhitespace()) return current + emote
        return "$current $emote"
    }
}
