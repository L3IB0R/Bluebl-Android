package com.l3ib0r.bluebl.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.l3ib0r.bluebl.data.CommandCategory
import com.l3ib0r.bluebl.data.CommandSpec
import com.l3ib0r.bluebl.data.Commands
import com.l3ib0r.bluebl.ui.theme.LocalBlueBlPalette

/**
 * Catálogo de comandos agrupado por categoría. Lo comparten la hoja `/help`
 * y la sección «Ayuda y comandos» de Ajustes, siempre a partir de [Commands.catalog].
 */
@Composable
fun CommandHelpGroups(modifier: Modifier = Modifier) {
    val pal = LocalBlueBlPalette.current
    val catalog = remember { Commands.catalog }

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        CommandCategory.entries.forEach { category ->
            val items = remember(category) { catalog.filter { it.category == category } }
            if (items.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = category.title,
                        style = MaterialTheme.typography.labelLarge,
                        color = pal.accent,
                        modifier = Modifier.padding(start = 6.dp)
                    )
                    GlassCard(
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(vertical = 2.dp)) {
                            items.forEachIndexed { index, spec ->
                                CommandHelpRow(spec = spec)
                                if (index < items.lastIndex) {
                                    HorizontalDivider(
                                        color = pal.border.copy(alpha = 0.35f),
                                        modifier = Modifier.padding(horizontal = 14.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CommandHelpRow(spec: CommandSpec) {
    val pal = LocalBlueBlPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = spec.usage,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Bold,
            color = pal.accent,
            modifier = Modifier.width(122.dp)
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Text(
                text = spec.description,
                style = MaterialTheme.typography.bodySmall,
                color = pal.fg
            )
            CommandModeBadge(hasButton = spec.hasButton)
        }
    }
}

@Composable
private fun CommandModeBadge(hasButton: Boolean) {
    val pal = LocalBlueBlPalette.current
    val fg = if (hasButton) pal.accent else pal.dim
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = if (hasButton) pal.accent.copy(alpha = 0.14f) else pal.dim.copy(alpha = 0.10f),
        border = BorderStroke(
            1.dp,
            if (hasButton) pal.accent.copy(alpha = 0.45f) else pal.border.copy(alpha = 0.6f)
        )
    ) {
        Text(
            text = if (hasButton) "Botón" else "Solo texto",
            style = MaterialTheme.typography.labelSmall,
            color = fg,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
        )
    }
}

/** Leyenda breve de cómo se mueven los mensajes, para la ayuda y los ajustes. */
@Composable
fun MeshLegendCard(modifier: Modifier = Modifier) {
    val pal = LocalBlueBlPalette.current
    GlassCard(
        shape = RoundedCornerShape(18.dp),
        highlighted = true,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = "Cómo funciona la malla",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = pal.fg
            )
            Text(
                text = "BlueBl no usa internet ni cuentas: los mensajes viajan por Bluetooth entre los dispositivos que estén cerca.",
                style = MaterialTheme.typography.bodySmall,
                color = pal.fg
            )
            Text(
                text = "Lo que escribes en el chat va a #general, que es público para quienes estén en la malla. Las menciones con @apodo llegarán después; los privados cifrados, cuando estén, serán solo entre dispositivos a alcance directo.",
                style = MaterialTheme.typography.bodySmall,
                color = pal.dim
            )
        }
    }
}

/** Relaciona cada comando con botón del catálogo con su acción de la hoja de atajos. */
fun quickActionForCommand(command: String): QuickAction? = when (command) {
    "/me" -> QuickAction.Me
    "/who" -> QuickAction.Who
    "/fp" -> QuickAction.Fingerprint
    "/salud" -> QuickAction.Health
    "/nodo" -> QuickAction.Node
    "/theme" -> QuickAction.Themes
    "/help" -> QuickAction.Help
    else -> null
}
