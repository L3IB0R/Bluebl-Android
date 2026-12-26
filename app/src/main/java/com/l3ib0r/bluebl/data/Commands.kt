package com.l3ib0r.bluebl.data

sealed interface Command {
    data object Help : Command
    data object Quit : Command
    data class Nick(val name: String) : Command
    data class Me(val action: String) : Command
    data object Who : Command
    data class Theme(val id: String?) : Command
    data class DensityCmd(val name: String) : Command
    data object Clear : Command
    data object Peers : Command
    data object Deps : Command
    data class Fp(val name: String) : Command
    data class Accept(val name: String) : Command
    data object Node : Command
    data object Health : Command
    data class Dm(val name: String) : Command
    data object General : Command
    data class Unknown(val name: String) : Command
}

enum class CommandCategory(val title: String) {
    Conversar("Conversar"),
    Malla("Malla"),
    Apariencia("Apariencia"),
    Chat("Chat")
}

/**
 * Ficha de un comando del chat. De este catálogo único salen el parser de ayuda,
 * las sugerencias al escribir `/`, la hoja de atajos con botón y la sección
 * «Ayuda y comandos» de Ajustes, para que nunca se desincronicen.
 */
data class CommandSpec(
    val command: String,
    val usage: String,
    val title: String,
    val description: String,
    val category: CommandCategory,
    val hasButton: Boolean = false,
    val slashSuggestion: String? = null
)

object Commands {
    val catalog: List<CommandSpec> = listOf(
        CommandSpec(
            command = "/me",
            usage = "/me ACCIÓN",
            title = "Acción",
            description = "Enviar una acción en tercera persona",
            category = CommandCategory.Conversar,
            hasButton = true,
            slashSuggestion = "/me "
        ),
        CommandSpec(
            command = "/who",
            usage = "/who · /peers",
            title = "Personas",
            description = "Ver los dispositivos cercanos disponibles",
            category = CommandCategory.Conversar,
            hasButton = true,
            slashSuggestion = "/who"
        ),
        CommandSpec(
            command = "/fp",
            usage = "/fp [apodo]",
            title = "Huella",
            description = "Ver tu huella digital o la de alguien cercano",
            category = CommandCategory.Conversar,
            hasButton = true,
            slashSuggestion = "/fp"
        ),
        CommandSpec(
            command = "/help",
            usage = "/help",
            title = "Ayuda",
            description = "Mostrar esta lista de comandos",
            category = CommandCategory.Conversar,
            hasButton = true,
            slashSuggestion = "/help"
        ),
        CommandSpec(
            command = "/nick",
            usage = "/nick NOMBRE",
            title = "Nombre",
            description = "Cambiar tu nombre visible en el chat",
            category = CommandCategory.Conversar,
            slashSuggestion = "/nick "
        ),
        CommandSpec(
            command = "/accept",
            usage = "/accept APODO",
            title = "Verificar",
            description = "Marcar como verificado (★) tras comparar la huella",
            category = CommandCategory.Conversar,
            slashSuggestion = "/accept "
        ),
        CommandSpec(
            command = "/dm",
            usage = "/dm APODO",
            title = "Privado",
            description = "Abrir un chat privado cifrado (solo alcance directo)",
            category = CommandCategory.Conversar,
            slashSuggestion = "/dm "
        ),
        CommandSpec(
            command = "/general",
            usage = "/general",
            title = "General",
            description = "Volver al chat público #general",
            category = CommandCategory.Conversar,
            slashSuggestion = "/general"
        ),
        CommandSpec(
            command = "/salud",
            usage = "/salud",
            title = "Salud",
            description = "Ver salud de la malla: enlaces, paquetes y reconexiones",
            category = CommandCategory.Malla,
            hasButton = true,
            slashSuggestion = "/salud"
        ),
        CommandSpec(
            command = "/nodo",
            usage = "/nodo",
            title = "Nodo",
            description = "Modo repetidor: reenvía mensajes públicos en segundo plano",
            category = CommandCategory.Malla,
            hasButton = true,
            slashSuggestion = "/nodo"
        ),
        CommandSpec(
            command = "/deps",
            usage = "/deps",
            title = "Radio",
            description = "Comprobar el estado de la radio Bluetooth",
            category = CommandCategory.Malla
        ),
        CommandSpec(
            command = "/theme",
            usage = "/theme [ID]",
            title = "Temas",
            description = "Abrir el selector de temas o aplicar uno",
            category = CommandCategory.Apariencia,
            hasButton = true,
            slashSuggestion = "/theme"
        ),
        CommandSpec(
            command = "/density",
            usage = "/density N",
            title = "Espaciado",
            description = "Compacto · cómodo · amplio",
            category = CommandCategory.Apariencia
        ),
        CommandSpec(
            command = "/clear",
            usage = "/clear",
            title = "Limpiar",
            description = "Borrar los mensajes de la conversación actual y su historial",
            category = CommandCategory.Chat,
            slashSuggestion = "/clear"
        ),
        CommandSpec(
            command = "/quit",
            usage = "/quit",
            title = "Salir",
            description = "Salir de BlueBl (en Android también sirve el botón atrás)",
            category = CommandCategory.Chat
        )
    )

    /** Sugerencias que aparecen sobre la barra al escribir `/`. */
    val slashSuggestions: List<String> = catalog.mapNotNull { it.slashSuggestion }

    fun specsFor(category: CommandCategory): List<CommandSpec> =
        catalog.filter { it.category == category }

    fun specFor(command: String): CommandSpec? =
        catalog.firstOrNull { it.command.equals(command, ignoreCase = true) }

    fun parse(input: String): Command? {
        if (!input.startsWith('/')) return null
        val rest = input.substring(1)
        if (rest.isEmpty()) return Command.Help
        val spaceIdx = rest.indexOf(' ')
        val cmd = (if (spaceIdx >= 0) rest.substring(0, spaceIdx) else rest).lowercase()
        val args = (if (spaceIdx >= 0) rest.substring(spaceIdx + 1) else "").trim()

        return when (cmd) {
            "help", "?" -> Command.Help
            "quit", "exit", "q" -> Command.Quit
            "nick" -> Command.Nick(args)
            "me" -> Command.Me(args)
            "who", "w" -> Command.Who
            "theme", "t" -> Command.Theme(args.ifEmpty { null })
            "density", "d" -> Command.DensityCmd(args)
            "clear" -> Command.Clear
            "peers", "nicks" -> Command.Peers
            "deps", "doctor" -> Command.Deps
            "fp", "huella" -> Command.Fp(args)
            "accept", "aceptar" -> Command.Accept(args)
            "nodo", "node", "relay" -> Command.Node
            "salud", "health", "mesh" -> Command.Health
            "dm", "privado", "private" -> Command.Dm(args)
            "general", "g", "sala" -> Command.General
            else -> Command.Unknown(cmd)
        }
    }

    /** Lista plana uso → descripción (se deriva del catálogo). */
    fun helpEntries(): List<Pair<String, String>> =
        catalog.map { it.usage to it.description }
}
