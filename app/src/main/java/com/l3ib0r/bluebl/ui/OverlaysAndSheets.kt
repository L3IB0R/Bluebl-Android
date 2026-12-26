package com.l3ib0r.bluebl.ui

import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.MonitorHeart
import androidx.compose.material.icons.rounded.Mood
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.Sensors
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.l3ib0r.bluebl.R
import com.l3ib0r.bluebl.data.AppConfig
import com.l3ib0r.bluebl.data.Commands
import com.l3ib0r.bluebl.ui.theme.LocalBlueBlPalette
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BlueBlOverlayHost(
    state: BlueBlUiState,
    viewModel: BlueBlViewModel,
    onRequestBlePermissions: () -> Unit,
    onRequestNotificationPermission: () -> Unit,
    onRequestBatteryAndBackground: () -> Unit,
    onDisconnectAndExit: () -> Unit
) {
    val overlay = state.overlay ?: return
    val pal = LocalBlueBlPalette.current

    when (overlay) {
        ActiveOverlay.WelcomeNick -> {
            WelcomeNickSheet(onConfirm = { viewModel.completeOnboarding(it) })
        }

        is ActiveOverlay.Settings -> {
            SettingsFullScreen(
                state = state,
                initialSection = overlay.section,
                viewModel = viewModel,
                onRequestNotificationPermission = onRequestNotificationPermission,
                onRequestBatteryAndBackground = onRequestBatteryAndBackground
            )
        }

        ActiveOverlay.Help -> {
            ModalBottomSheet(
                onDismissRequest = { viewModel.dismissOverlay() },
                containerColor = pal.bg,
                contentColor = pal.fg
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                        .padding(bottom = 28.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    Text(
                        text = "Comandos del chat",
                        style = MaterialTheme.typography.titleLarge,
                        color = pal.fg
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Escríbelos en la barra después de / o toca la carita para abrir los atajos con botón.",
                        style = MaterialTheme.typography.bodySmall,
                        color = pal.dim
                    )
                    Spacer(Modifier.height(14.dp))
                    CommandHelpGroups()
                    Spacer(Modifier.height(14.dp))
                    MeshLegendCard()
                }
            }
        }

        ActiveOverlay.RadioDeps -> {
            RadioDepsSheet(
                state = state,
                onRefresh = { viewModel.refreshRadioDiagnostics() },
                onRestartDiscovery = {
                    viewModel.restartRadioDiscovery()
                    viewModel.refreshRadioDiagnostics()
                },
                onToggleMesh = { viewModel.setMeshEnabled(!state.meshEnabled) },
                onRequestPermissions = onRequestBlePermissions,
                onRequestNotificationPermission = onRequestNotificationPermission,
                onRequestBatteryAndBackground = onRequestBatteryAndBackground,
                onDisconnectAndExit = onDisconnectAndExit,
                onDismiss = { viewModel.dismissOverlay() }
            )
        }

        ActiveOverlay.NickEditor -> {
            var nickInput by remember(state.nickname) { mutableStateOf(state.nickname) }
            AlertDialog(
                onDismissRequest = { viewModel.dismissOverlay() },
                containerColor = pal.bg,
                titleContentColor = pal.fg,
                textContentColor = pal.fg,
                shape = RoundedCornerShape(24.dp),
                title = { Text("Tu nombre en BlueBl") },
                text = {
                    OutlinedTextField(
                        value = nickInput,
                        onValueChange = { nickInput = it },
                        singleLine = true,
                        label = { Text("Cómo te verán los dispositivos cerca") },
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = pal.accent,
                            unfocusedBorderColor = pal.border,
                            focusedTextColor = pal.fg,
                            unfocusedTextColor = pal.fg
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("nick_input")
                    )
                },
                confirmButton = {
                    GradientButton(
                        onClick = {
                            viewModel.updateNickname(nickInput)
                            viewModel.dismissOverlay()
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.testTag("nick_save_button")
                    ) {
                        Text("Guardar")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { viewModel.dismissOverlay() }) {
                        Text("Cancelar", color = pal.dim)
                    }
                }
            )
        }
        ActiveOverlay.Health -> {
            HealthSheet(
                state = state,
                onRefresh = { viewModel.refreshRadioDiagnostics() },
                onRetryRadio = {
                    viewModel.restartRadioDiscovery()
                    viewModel.refreshRadioDiagnostics()
                },
                onDismiss = { viewModel.dismissOverlay() }
            )
        }

        is ActiveOverlay.MessageActions -> {
            val isPeerLine = overlay.line.kind == com.l3ib0r.bluebl.data.LineKind.Peer &&
                overlay.line.senderId.isNotBlank()
            MessageActionsSheet(
                line = overlay.line,
                onDismiss = { viewModel.dismissOverlay() },
                onReply = { viewModel.startReply(overlay.line) },
                onBlock = if (isPeerLine) {
                    { viewModel.blockPeer(overlay.line.senderId, overlay.line.sender) }
                } else null
            )
        }

        ActiveOverlay.ClearConfirm -> {
            AlertDialog(
                onDismissRequest = { viewModel.dismissOverlay() },
                containerColor = pal.bg,
                titleContentColor = pal.fg,
                textContentColor = pal.fg,
                shape = RoundedCornerShape(24.dp),
                icon = {
                    Icon(
                        imageVector = Icons.Default.DeleteSweep,
                        contentDescription = null,
                        tint = pal.error,
                        modifier = Modifier.size(28.dp)
                    )
                },
                title = {
                    val dm = state.activePeerId
                    val dmName = dm?.let { id ->
                        state.peers.firstOrNull { it.id.equals(id, true) }?.nickname ?: id.take(8)
                    }
                    Text(if (dm == null) "¿Borrar conversación?" else "¿Borrar privado con $dmName?")
                },
                text = {
                    val dm = state.activePeerId
                    val dmName = dm?.let { id ->
                        state.peers.firstOrNull { it.id.equals(id, true) }?.nickname ?: id.take(8)
                    }
                    Text(
                        text = if (dm == null) {
                            "Se borrarán todos los mensajes de #general de la pantalla y del historial guardado. La malla, tus contactos verificados y los ajustes no se tocan."
                        } else {
                            "Se borrarán los mensajes del privado cifrado con $dmName de la pantalla y del historial guardado. Los demás chats, tus contactos verificados y los ajustes no se tocan."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = pal.dim
                    )
                },
                confirmButton = {
                    androidx.compose.material3.Button(
                        onClick = { viewModel.confirmClearConversation() },
                        colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                            containerColor = pal.error,
                            contentColor = androidx.compose.ui.graphics.Color.White
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.testTag("confirm_clear_chat_button")
                    ) {
                        Text("Borrar conversación", fontWeight = FontWeight.SemiBold)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { viewModel.dismissOverlay() }) {
                        Text("Cancelar", color = pal.dim)
                    }
                }
            )
        }

        ActiveOverlay.BlockedPeers -> {
            AlertDialog(
                onDismissRequest = { viewModel.dismissOverlay() },
                containerColor = pal.bg,
                titleContentColor = pal.fg,
                textContentColor = pal.fg,
                shape = RoundedCornerShape(24.dp),
                icon = {
                    Icon(
                        imageVector = Icons.Default.Block,
                        contentDescription = null,
                        tint = pal.error,
                        modifier = Modifier.size(28.dp)
                    )
                },
                title = { Text("Contactos bloqueados") },
                text = {
                    if (state.blockedPeers.isEmpty()) {
                        Text(
                            text = "No has bloqueado a nadie. Mantén pulsado un mensaje o toca un dispositivo en Personas cerca para bloquearlo.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = pal.dim
                        )
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            state.blockedPeers.forEach { id ->
                                val label = state.peers.firstOrNull { it.id.equals(id, true) }?.nickname
                                    ?: state.lines.lastOrNull { it.senderId.equals(id, true) && it.sender.isNotBlank() }?.sender
                                    ?: id.take(8)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("blocked_peer_row_${id.take(8)}"),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = pal.fg,
                                        modifier = Modifier.weight(1f)
                                    )
                                    TextButton(
                                        onClick = { viewModel.unblockPeer(id) },
                                        modifier = Modifier.testTag("unblock_peer_button")
                                    ) {
                                        Text("Desbloquear", color = pal.accent)
                                    }
                                }
                            }
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = { viewModel.dismissOverlay() }) {
                        Text("Cerrar", color = pal.accent)
                    }
                }
            )
        }

        ActiveOverlay.DisconnectConfirm -> {
            AlertDialog(
                onDismissRequest = { viewModel.dismissOverlay() },
                containerColor = pal.bg,
                titleContentColor = pal.fg,
                textContentColor = pal.fg,
                shape = RoundedCornerShape(24.dp),
                icon = {
                    Icon(
                        imageVector = Icons.Default.PowerSettingsNew,
                        contentDescription = null,
                        tint = pal.error,
                        modifier = Modifier.size(28.dp)
                    )
                },
                title = { Text("¿Desconectar BlueBl?") },
                text = {
                    Text(
                        text = "Se detendrá la búsqueda Bluetooth en segundo plano, se quitará la notificación activa y se cerrará la aplicación.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = pal.dim
                    )
                },
                confirmButton = {
                    androidx.compose.material3.Button(
                        onClick = onDisconnectAndExit,
                        colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                            containerColor = pal.error,
                            contentColor = androidx.compose.ui.graphics.Color.White
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.testTag("confirm_disconnect_exit_button")
                    ) {
                        Text("Desconectar y salir", fontWeight = FontWeight.SemiBold)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { viewModel.dismissOverlay() }) {
                        Text("Cancelar", color = pal.dim)
                    }
                }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RadioDepsSheet(
    state: BlueBlUiState,
    onRefresh: () -> Unit,
    onRestartDiscovery: () -> Unit,
    onToggleMesh: () -> Unit,
    onRequestPermissions: () -> Unit,
    onRequestNotificationPermission: () -> Unit,
    onRequestBatteryAndBackground: () -> Unit,
    onDisconnectAndExit: () -> Unit,
    onDismiss: () -> Unit
) {
    val pal = LocalBlueBlPalette.current
    val context = LocalContext.current
    val diag = state.meshDiagnostics

    LaunchedEffect(Unit) {
        while (true) {
            delay(2000)
            onRefresh()
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = pal.bg,
        contentColor = pal.fg
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Bluetooth, contentDescription = null, tint = pal.accent)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Estado de radio Bluetooth",
                        style = MaterialTheme.typography.titleMedium,
                        color = pal.fg
                    )
                }
                IconButton(
                    onClick = onRefresh,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = "Actualizar diagnóstico", tint = pal.fg)
                }
            }

            state.radioChecks.forEach { check ->
                GlassCard(
                    shape = RoundedCornerShape(14.dp),
                    highlighted = check.ok
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (check.ok) Icons.Default.CheckCircle else Icons.Default.ErrorOutline,
                            contentDescription = null,
                            tint = if (check.ok) pal.accent2 else pal.error,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = check.name,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                color = pal.fg
                            )
                            Text(
                                text = check.detail,
                                style = MaterialTheme.typography.bodySmall,
                                color = pal.dim
                            )
                        }
                    }
                }
            }

            GlassCard(
                shape = RoundedCornerShape(14.dp),
                highlighted = state.meshEnabled
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "Actividad BLE en vivo",
                        style = MaterialTheme.typography.labelLarge,
                        color = pal.accent
                    )
                    Text(
                        text = "Anuncio: ${diag.advertisingState} · Escaneo: ${diag.scanningState}",
                        style = MaterialTheme.typography.bodySmall,
                        color = pal.fg
                    )
                    Text(
                        text = "Nodos detectados: ${diag.seenCandidates} · Enlaces GATT: ${diag.connectedGattLinks} · Paquetes: ${diag.packetsReceived}",
                        style = MaterialTheme.typography.bodySmall,
                        color = pal.dim
                    )
                    Text(
                        text = "Último evento: ${diag.lastEvent}",
                        style = MaterialTheme.typography.bodySmall,
                        color = pal.dim
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (!state.hasBlePermissions) {
                    GradientButton(
                        onClick = onRequestPermissions,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("grant_ble_permissions_button")
                    ) {
                        Text("Conceder permisos")
                    }
                } else {
                    GradientButton(
                        onClick = onRestartDiscovery,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("restart_ble_discovery_button")
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (state.meshEnabled) "Reiniciar búsqueda" else "Encender malla")
                    }
                }
                OutlinedButton(
                    onClick = {
                        runCatching {
                            context.startActivity(Intent(Settings.ACTION_BLUETOOTH_SETTINGS))
                        }
                    },
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, pal.border),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                ) {
                    Icon(Icons.Default.Settings, contentDescription = null, tint = pal.fg, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Ajustes Bluetooth", color = pal.fg)
                }
            }

            if (!state.hasNotificationPermission) {
                OutlinedButton(
                    onClick = onRequestNotificationPermission,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, pal.accent),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("sheet_grant_notifications_button")
                ) {
                    Icon(Icons.Default.Notifications, contentDescription = null, tint = pal.accent, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Permitir notificaciones", color = pal.accent, fontWeight = FontWeight.SemiBold)
                }
            }

            if (!state.isIgnoringBatteryOptimizations || state.isBackgroundRestricted) {
                OutlinedButton(
                    onClick = onRequestBatteryAndBackground,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, pal.accent),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("sheet_grant_battery_button")
                ) {
                    Icon(Icons.Default.BatteryChargingFull, contentDescription = null, tint = pal.accent, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Permitir segundo plano y batería", color = pal.accent, fontWeight = FontWeight.SemiBold)
                }
            }

            if (state.hasBlePermissions) {
                OutlinedButton(
                    onClick = onToggleMesh,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, if (state.meshEnabled) pal.accent.copy(alpha = 0.7f) else pal.accent),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("toggle_mesh_service_button")
                ) {
                    Text(
                        text = if (state.meshEnabled) "Pausar búsqueda Bluetooth" else "Encender búsqueda Bluetooth",
                        color = pal.accent,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            OutlinedButton(
                onClick = onDisconnectAndExit,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, pal.error.copy(alpha = 0.8f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("sheet_disconnect_exit_button")
            ) {
                Icon(Icons.Default.PowerSettingsNew, contentDescription = null, tint = pal.error, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "Desconectar y cerrar app",
                    color = pal.error,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HealthSheet(
    state: BlueBlUiState,
    onRefresh: () -> Unit,
    onRetryRadio: () -> Unit,
    onDismiss: () -> Unit
) {
    val pal = LocalBlueBlPalette.current
    val diag = state.meshDiagnostics

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = pal.bg,
        contentColor = pal.fg
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
                .verticalScroll(rememberScrollState())
        ) {
            Text(
                text = "Salud de la malla",
                style = MaterialTheme.typography.titleLarge,
                color = pal.fg
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Lo que ve la radio Bluetooth ahora mismo. Se actualiza al abrir y al tocar Comprobar.",
                style = MaterialTheme.typography.bodySmall,
                color = pal.dim
            )
            Spacer(Modifier.height(14.dp))

            Text("Radio", style = MaterialTheme.typography.labelLarge, color = pal.accent)
            Spacer(Modifier.height(6.dp))
            HealthRow("Anuncio (periférico)", diag.advertisingState)
            HealthRow("Escaneo (central)", diag.scanningState)
            HealthRow("Dispositivos detectados", diag.seenCandidates.toString())
            HealthRow("Enlaces GATT activos", diag.connectedGattLinks.toString())

            Spacer(Modifier.height(12.dp))
            Text("Paquetes", style = MaterialTheme.typography.labelLarge, color = pal.accent)
            Spacer(Modifier.height(6.dp))
            HealthRow("Recibidos", diag.packetsReceived.toString())
            HealthRow("Enviados", diag.packetsSent.toString())
            HealthRow("Reenviados (malla)", diag.packetsRelayed.toString())
            HealthRow("TTL máximo visto", diag.maxTtlSeen.toString())

            Spacer(Modifier.height(12.dp))
            Text("Reconexión", style = MaterialTheme.typography.labelLarge, color = pal.accent)
            Spacer(Modifier.height(6.dp))
            HealthRow("Reintentos programados", diag.reconnectAttempts.toString())
            HealthRow("Conexiones logradas", diag.reconnectSuccesses.toString())

            Spacer(Modifier.height(12.dp))
            Text("Último evento", style = MaterialTheme.typography.labelLarge, color = pal.accent)
            Spacer(Modifier.height(4.dp))
            Text(
                text = diag.lastEvent,
                style = MaterialTheme.typography.bodySmall,
                color = pal.dim
            )

            Spacer(Modifier.height(16.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onRefresh,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text("Comprobar", color = pal.accent)
                }
                OutlinedButton(
                    onClick = onRetryRadio,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text("Reintentar radio", color = pal.accent)
                }
            }
        }
    }
}

@Composable
private fun HealthRow(label: String, value: String) {
    val pal = LocalBlueBlPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, style = MaterialTheme.typography.bodyMedium, color = pal.fg)
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            color = pal.accent
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MessageActionsSheet(
    line: com.l3ib0r.bluebl.data.ChatLine,
    onDismiss: () -> Unit,
    onReply: () -> Unit,
    onBlock: (() -> Unit)? = null
) {
    val pal = LocalBlueBlPalette.current
    val context = LocalContext.current
    val clipboard = androidx.compose.ui.platform.LocalClipboardManager.current

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = pal.bg,
        contentColor = pal.fg
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
        ) {
            Text(
                text = "Mensaje de ${line.sender.ifBlank { "BlueBl" }}",
                style = MaterialTheme.typography.titleMedium,
                color = pal.fg
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = line.text,
                style = MaterialTheme.typography.bodyMedium,
                color = pal.dim,
                maxLines = 3
            )
            Spacer(Modifier.height(14.dp))
            OutlinedButton(
                onClick = onReply,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text("Citar y responder", color = pal.accent)
            }
            Spacer(Modifier.height(8.dp))
            OutlinedButton(
                onClick = {
                    clipboard.setText(androidx.compose.ui.text.AnnotatedString(line.text))
                    android.widget.Toast.makeText(context, "Mensaje copiado", android.widget.Toast.LENGTH_SHORT).show()
                    onDismiss()
                },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text("Copiar texto", color = pal.accent)
            }
            if (onBlock != null) {
                Spacer(Modifier.height(8.dp))
                OutlinedButton(
                    onClick = onBlock,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("message_block_button"),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, pal.error.copy(alpha = 0.7f))
                ) {
                    Text(
                        text = "Bloquear a ${line.sender.ifBlank { "este contacto" }}",
                        color = pal.error
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun WelcomeNickSheet(onConfirm: (String) -> Unit) {
    val pal = LocalBlueBlPalette.current
    val deviceModel = remember {
        android.os.Build.MODEL?.trim().orEmpty().ifEmpty { "Android" }
    }
    var nick by remember { mutableStateOf(AppConfig.suggestNick()) }
    val clean = nick.trim()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = { onConfirm(nick) },
        sheetState = sheetState,
        containerColor = pal.bg,
        contentColor = pal.fg
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 22.dp)
                .padding(bottom = 28.dp)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Image(
                painter = painterResource(id = R.drawable.ic_bluebl_logo),
                contentDescription = null,
                modifier = Modifier.size(52.dp)
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Bienvenida a BlueBl",
                style = MaterialTheme.typography.titleLarge,
                color = pal.fg,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "De fábrica tu teléfono sería «$deviceModel», y hay muchos iguales. Elige un apodo para que te distingan en la malla:",
                style = MaterialTheme.typography.bodyMedium,
                color = pal.dim,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = nick,
                onValueChange = { nick = it.replace("\n", " ").take(32) },
                singleLine = true,
                label = { Text("Tu nombre en la malla") },
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = pal.accent,
                    unfocusedBorderColor = pal.border,
                    focusedTextColor = pal.fg,
                    unfocusedTextColor = pal.fg,
                    focusedLabelColor = pal.accent,
                    unfocusedLabelColor = pal.dim
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("welcome_nick_input")
            )
            Spacer(Modifier.height(8.dp))
            OutlinedButton(
                onClick = { nick = AppConfig.suggestNick() },
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, pal.accent.copy(alpha = 0.6f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("welcome_nick_dice")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Casino,
                    contentDescription = null,
                    tint = pal.accent,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text("Otro al azar", color = pal.accent)
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = "Puedes cambiarlo cuando quieras con /nick.",
                style = MaterialTheme.typography.bodySmall,
                color = pal.dim,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(12.dp))
            GradientButton(
                onClick = { onConfirm(nick) },
                enabled = clean.isNotEmpty(),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("welcome_start_button")
            ) {
                Text("Empezar en la malla", fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun QuickCommandsSheet(
    onDismiss: () -> Unit,
    onAction: (QuickAction) -> Unit,
    onSendAction: (String) -> Unit
) {
    val pal = LocalBlueBlPalette.current
    var showActionEditor by remember { mutableStateOf(false) }
    var actionText by remember { mutableStateOf("") }
    val scrollState = rememberScrollState()
    val quickSpecs = remember {
        Commands.catalog.filter { it.hasButton && quickActionForCommand(it.command) != null }
    }

    LaunchedEffect(showActionEditor) {
        if (showActionEditor) {
            delay(150)
            scrollState.animateScrollTo(scrollState.maxValue)
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = pal.bg,
        contentColor = pal.fg
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
                .imePadding()
                .verticalScroll(scrollState)
        ) {
            Text(
                text = "Atajos del chat",
                style = MaterialTheme.typography.titleLarge,
                color = pal.fg
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Toca uno para usarlo sin escribir el comando.",
                style = MaterialTheme.typography.bodySmall,
                color = pal.dim
            )
            Spacer(Modifier.height(14.dp))

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                quickSpecs.forEach { spec ->
                    val action = quickActionForCommand(spec.command) ?: return@forEach
                    val icon: ImageVector = when (action) {
                        QuickAction.Me -> Icons.Rounded.Mood
                        QuickAction.Who -> Icons.Rounded.People
                        QuickAction.Fingerprint -> Icons.Rounded.Fingerprint
                        QuickAction.Health -> Icons.Rounded.MonitorHeart
                        QuickAction.Node -> Icons.Rounded.Sensors
                        QuickAction.Themes -> Icons.Rounded.Palette
                        QuickAction.Help -> Icons.AutoMirrored.Filled.HelpOutline
                    }
                    val selected = action == QuickAction.Me && showActionEditor
                    Surface(
                        onClick = {
                            if (action == QuickAction.Me) {
                                showActionEditor = !showActionEditor
                            } else {
                                onDismiss()
                                onAction(action)
                            }
                        },
                        shape = RoundedCornerShape(16.dp),
                        color = if (selected) pal.accent.copy(alpha = 0.20f) else pal.glassSurface,
                        border = BorderStroke(
                            1.dp,
                            if (selected) pal.accent else pal.accent.copy(alpha = 0.40f)
                        ),
                        modifier = Modifier.testTag("quick_command_${spec.command.trimStart('/')}")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = pal.accent,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = spec.title,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = pal.fg
                            )
                        }
                    }
                }
            }

            if (showActionEditor) {
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = actionText,
                    onValueChange = { actionText = it.replace("\n", " ").take(120) },
                    singleLine = true,
                    label = { Text("¿Qué estás haciendo?") },
                    placeholder = { Text("ej. sonríe a la cámara") },
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = pal.accent,
                        unfocusedBorderColor = pal.border,
                        focusedTextColor = pal.fg,
                        unfocusedTextColor = pal.fg,
                        focusedLabelColor = pal.accent,
                        unfocusedLabelColor = pal.dim
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("quick_me_input")
                )
                Spacer(Modifier.height(8.dp))
                GradientButton(
                    onClick = {
                        val clean = actionText.trim()
                        if (clean.isNotEmpty()) {
                            onDismiss()
                            onSendAction(clean)
                        }
                    },
                    enabled = actionText.isNotBlank(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("quick_me_send")
                ) {
                    Text("Enviar acción", fontWeight = FontWeight.SemiBold)
                }
            }

            Spacer(Modifier.height(14.dp))
            Text(
                text = "Los demás comandos están en Ajustes › Ayuda y comandos.",
                style = MaterialTheme.typography.bodySmall,
                color = pal.dim
            )
        }
    }
}
