package com.l3ib0r.bluebl.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Mood
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.l3ib0r.bluebl.R
import com.l3ib0r.bluebl.data.ChatLine
import com.l3ib0r.bluebl.data.Commands
import com.l3ib0r.bluebl.data.Density
import com.l3ib0r.bluebl.data.LineKind
import com.l3ib0r.bluebl.data.Panel
import com.l3ib0r.bluebl.ui.theme.BlueBlTheme
import com.l3ib0r.bluebl.ui.theme.LocalBlueBlPalette
import com.l3ib0r.bluebl.ui.theme.LocalHighContrast
import com.l3ib0r.bluebl.ui.theme.LocalReduceMotion
import com.l3ib0r.bluebl.ui.theme.Themes
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BlueBlAppScreen(
    viewModel: BlueBlViewModel,
    onRequestBlePermissions: () -> Unit,
    onRequestNotificationPermission: () -> Unit,
    onRequestBatteryAndBackground: () -> Unit,
    onDisconnectAndExit: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    BlueBlTheme(
        themeDef = state.themeDef,
        fontChoice = state.fontChoice,
        fontScale = state.fontScale,
        highContrast = state.highContrast,
        reduceMotion = state.reduceMotion
    ) {
        val pal = LocalBlueBlPalette.current
        val reduceMotion = LocalReduceMotion.current

        if (state.overlay != null) {
            BackHandler { viewModel.dismissOverlay() }
        } else if (state.activePanel == Panel.Chat && state.searchOpen) {
            BackHandler { viewModel.toggleSearch() }
        } else if (state.activePanel == Panel.Chat) {
            BackHandler { viewModel.switchPanel(Panel.Pares) }
        }

        // Pantalla completa: la cabecera llega hasta arriba sin reservar la barra de estado
        // ni el alto del recorte de cámara en vertical. Respetamos laterales (recorte en
        // horizontal) y el borde inferior (navegación/teclado).
        val contentWindowInsets = WindowInsets.safeDrawing
            .only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom)

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = pal.bg,
            contentColor = pal.fg,
            contentWindowInsets = contentWindowInsets
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .consumeWindowInsets(innerPadding)
            ) {
                BoxWithConstraints(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    val isWide = maxWidth >= 720.dp

                    Column(modifier = Modifier.fillMaxSize()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    Brush.linearGradient(
                                        listOf(pal.headerGradientStart, pal.headerGradientEnd)
                                    )
                                )
                        ) {
                            TopMessengerHeader(
                                state = state,
                                onStatusClick = { viewModel.openRadioDeps() },
                                onDisconnectClick = { viewModel.openDisconnectConfirm() },
                                onSettingsClick = { viewModel.openSettings() }
                            )
                            if (!isWide) {
                                MessengerTabBar(
                                    activePanel = state.activePanel,
                                    peerCount = state.peers.size,
                                    onSelect = viewModel::switchPanel
                                )
                            }
                            HorizontalDivider(color = pal.border.copy(alpha = 0.55f))
                        }

                        when {
                            !state.hasBlePermissions -> {
                                PermissionBanner(
                                    icon = Icons.Rounded.Bluetooth,
                                    text = "Activa el permiso de Bluetooth cercano para descubrir dispositivos alrededor.",
                                    buttonText = "Activar",
                                    buttonTag = "grant_ble_banner_button",
                                    onRequest = onRequestBlePermissions
                                )
                            }
                            !state.hasNotificationPermission -> {
                                PermissionBanner(
                                    icon = Icons.Rounded.Notifications,
                                    text = "Permite las notificaciones para mantener la malla Bluetooth estable en segundo plano.",
                                    buttonText = "Permitir",
                                    buttonTag = "grant_notif_banner_button",
                                    onRequest = onRequestNotificationPermission
                                )
                            }
                            !state.isIgnoringBatteryOptimizations || state.isBackgroundRestricted -> {
                                PermissionBanner(
                                    icon = Icons.Rounded.BatteryChargingFull,
                                    text = "Permite ejecución en segundo plano sin optimización de batería para no perder conexión.",
                                    buttonText = "Permitir",
                                    buttonTag = "grant_battery_banner_button",
                                    onRequest = onRequestBatteryAndBackground
                                )
                            }
                        }

                        if (isWide) {
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                            ) {
                                Box(
                                    modifier = Modifier
                                        .width(320.dp)
                                        .fillMaxHeight()
                                ) {
                                    PeersPane(
                                        peers = state.peers,
                                        recentLines = state.lines,
                                        showOpenChatAction = false,
                                        onOpenChatClick = { },
                                        onRefreshDiscoveryClick = { viewModel.restartRadioDiscovery() },
                                        meshEnabled = state.meshEnabled,
                                        onEnableMeshClick = { viewModel.setMeshEnabled(true) },
                                        blockedPeers = state.blockedPeers,
                                        onBlockPeer = viewModel::blockPeer,
                                        onUnblockPeer = viewModel::unblockPeer,
                                        onOpenPrivateChat = viewModel::openPrivateChat,
                                        privateThreads = state.privateThreads
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .width(1.dp)
                                        .fillMaxHeight()
                                        .background(pal.border.copy(alpha = 0.55f))
                                )
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                ) {
                                    ChatPane(
                                        state = state,
                                        onInputChanged = viewModel::onInputChanged,
                                        onSend = viewModel::submitInput,
                                        onSuggestionClick = { viewModel.onInputChanged(it) },
                                        onToggleSearch = viewModel::toggleSearch,
                                        onSearchQueryChanged = viewModel::onSearchQueryChanged,
                                        onMessageLongPress = viewModel::openMessageActions,
                                        onCancelReply = viewModel::cancelReply,
                                        onClearChat = viewModel::openClearConfirm,
                                        onQuickAction = viewModel::runQuickAction,
                                        onSendAction = viewModel::performAction,
                                        onOpenGeneral = viewModel::openGeneralChat
                                    )
                                }
                            }
                        } else {
                            AnimatedContent(
                                targetState = state.activePanel,
                                transitionSpec = {
                                    if (reduceMotion) {
                                        EnterTransition.None togetherWith ExitTransition.None
                                    } else {
                                        fadeIn(tween(180)) togetherWith fadeOut(tween(150))
                                    }
                                },
                                label = "panel_switch",
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                            ) { panel ->
                                when (panel) {
                                    Panel.Pares -> PeersPane(
                                        peers = state.peers,
                                        recentLines = state.lines,
                                        showOpenChatAction = true,
                                        onOpenChatClick = { viewModel.openGeneralChat() },
                                        onRefreshDiscoveryClick = { viewModel.restartRadioDiscovery() },
                                        meshEnabled = state.meshEnabled,
                                        onEnableMeshClick = { viewModel.setMeshEnabled(true) },
                                        blockedPeers = state.blockedPeers,
                                        onBlockPeer = viewModel::blockPeer,
                                        onUnblockPeer = viewModel::unblockPeer,
                                        onOpenPrivateChat = viewModel::openPrivateChat,
                                        privateThreads = state.privateThreads
                                    )
                                    Panel.Chat -> ChatPane(
                                        state = state,
                                        onInputChanged = viewModel::onInputChanged,
                                        onSend = viewModel::submitInput,
                                        onSuggestionClick = { viewModel.onInputChanged(it) },
                                        onToggleSearch = viewModel::toggleSearch,
                                        onSearchQueryChanged = viewModel::onSearchQueryChanged,
                                        onMessageLongPress = viewModel::openMessageActions,
                                        onCancelReply = viewModel::cancelReply,
                                        onClearChat = viewModel::openClearConfirm,
                                        onQuickAction = viewModel::runQuickAction,
                                        onSendAction = viewModel::performAction,
                                        onOpenGeneral = viewModel::openGeneralChat
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        BlueBlOverlayHost(
            state = state,
            viewModel = viewModel,
            onRequestBlePermissions = onRequestBlePermissions,
            onRequestNotificationPermission = onRequestNotificationPermission,
            onRequestBatteryAndBackground = onRequestBatteryAndBackground,
            onDisconnectAndExit = onDisconnectAndExit
        )
    }
}

@Composable
private fun TopMessengerHeader(
    state: BlueBlUiState,
    onStatusClick: () -> Unit,
    onDisconnectClick: () -> Unit,
    onSettingsClick: () -> Unit
) {
    val pal = LocalBlueBlPalette.current
    val reduceMotion = LocalReduceMotion.current

    val pulseAlpha = if (!reduceMotion && state.meshEnabled && state.radioReady && state.peers.isEmpty()) {
        val infiniteTransition = rememberInfiniteTransition(label = "ble_pulse")
        val a by infiniteTransition.animateFloat(
            initialValue = 0.35f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(1100),
                repeatMode = RepeatMode.Reverse
            ),
            label = "ble_dot_alpha"
        )
        a
    } else {
        1f
    }

    val subtitle = when {
        !state.meshEnabled -> "Malla Bluetooth apagada · Toca aquí"
        !state.hasBlePermissions -> "Permiso Bluetooth necesario"
        !state.radioReady -> state.radioStatus
        state.peers.isEmpty() -> "Buscando dispositivos…"
        state.peers.size == 1 -> "1 dispositivo disponible · Bluetooth activo"
        else -> "${state.peers.size} dispositivos disponibles · Bluetooth activo"
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 14.dp, end = 6.dp, top = 10.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Image(
            painter = painterResource(id = R.drawable.ic_bluebl_logo),
            contentDescription = "Logo de BlueBl",
            modifier = Modifier.size(42.dp)
        )

        Spacer(Modifier.width(12.dp))

        Column(
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(10.dp))
                .clickable(onClick = onStatusClick)
                .padding(vertical = 2.dp)
                .testTag("header_status_diagnostics_button")
        ) {
            Text(
                text = "BlueBl",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = pal.headerFg,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .alpha(pulseAlpha)
                        .clip(CircleShape)
                        .background(
                            when {
                                !state.meshEnabled -> pal.dim
                                !state.radioReady -> pal.error
                                state.peers.isNotEmpty() -> Color(0xFF22C55E)
                                else -> pal.accent
                            }
                        )
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = pal.headerSub,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        IconButton(
            onClick = onDisconnectClick,
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .testTag("header_disconnect_button")
        ) {
            Icon(
                imageVector = Icons.Rounded.PowerSettingsNew,
                contentDescription = "Desconectar y cerrar",
                tint = pal.error
            )
        }

        IconButton(
            onClick = onSettingsClick,
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .testTag("header_settings_button")
        ) {
            Icon(
                imageVector = Icons.Rounded.Settings,
                contentDescription = "Ajustes",
                tint = pal.headerFg
            )
        }
    }
}

@Composable
private fun PermissionBanner(
    icon: ImageVector,
    text: String,
    buttonText: String,
    buttonTag: String,
    onRequest: () -> Unit
) {
    val pal = LocalBlueBlPalette.current
    Surface(
        color = pal.accent.copy(alpha = 0.12f),
        border = BorderStroke(1.dp, pal.accent.copy(alpha = 0.45f)),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = pal.accent,
                modifier = Modifier.size(22.dp)
            )
            Spacer(Modifier.width(10.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.bodySmall,
                color = pal.fg,
                modifier = Modifier.weight(1f)
            )
            Spacer(Modifier.width(8.dp))
            GradientButton(
                onClick = onRequest,
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                modifier = Modifier.testTag(buttonTag)
            ) {
                Text(buttonText, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun MessengerTabBar(
    activePanel: Panel,
    peerCount: Int,
    onSelect: (Panel) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        MessengerTabPill(
            label = if (peerCount > 0) "Personas cerca ($peerCount)" else "Personas cerca",
            icon = Icons.Rounded.People,
            selected = activePanel == Panel.Pares,
            onClick = { onSelect(Panel.Pares) },
            testTag = "tab_peers",
            modifier = Modifier.weight(1f)
        )
        MessengerTabPill(
            label = Panel.Chat.title,
            icon = Icons.AutoMirrored.Rounded.Chat,
            selected = activePanel == Panel.Chat,
            onClick = { onSelect(Panel.Chat) },
            testTag = "tab_chat",
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun MessengerTabPill(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    val pal = LocalBlueBlPalette.current
    val highContrast = LocalHighContrast.current
    val shape = RoundedCornerShape(16.dp)
    val fgColor = if (selected) pal.onAccent else pal.fg.copy(alpha = 0.80f)

    val bgBrush = when {
        selected && highContrast -> Brush.horizontalGradient(listOf(pal.accent, pal.accent))
        selected -> Brush.horizontalGradient(listOf(pal.accentGradientStart, pal.accentGradientEnd))
        highContrast -> Brush.horizontalGradient(listOf(pal.peerBubbleBg, pal.peerBubbleBg))
        else -> Brush.horizontalGradient(listOf(pal.glassSurface, pal.glassSurface))
    }

    val borderStroke = when {
        selected && highContrast -> BorderStroke(1.2.dp, pal.border)
        selected -> BorderStroke(0.75.dp, Color.White.copy(alpha = if (pal.isLight) 0.38f else 0.18f))
        highContrast -> BorderStroke(1.dp, pal.border)
        else -> BorderStroke(1.dp, pal.glassBorder)
    }

    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(shape)
            .background(bgBrush)
            .border(borderStroke, shape)
            .testTag(testTag)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = fgColor,
                modifier = Modifier.size(17.dp)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = fgColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ChatPane(
    state: BlueBlUiState,
    onInputChanged: (String) -> Unit,
    onSend: () -> Unit,
    onSuggestionClick: (String) -> Unit,
    onToggleSearch: () -> Unit = {},
    onSearchQueryChanged: (String) -> Unit = {},
    onMessageLongPress: (ChatLine) -> Unit = {},
    onCancelReply: () -> Unit = {},
    onClearChat: () -> Unit = {},
    onQuickAction: (QuickAction) -> Unit = {},
    onSendAction: (String) -> Unit = {},
    onOpenGeneral: () -> Unit = {}
) {
    val pal = LocalBlueBlPalette.current
    val reduceMotion = LocalReduceMotion.current
    val highContrast = LocalHighContrast.current
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    var inputFocused by remember { mutableStateOf(false) }
    var showQuickSheet by remember { mutableStateOf(false) }
    val searchFocus = remember { FocusRequester() }

    LaunchedEffect(state.searchOpen) {
        if (state.searchOpen) {
            runCatching { searchFocus.requestFocus() }
        }
    }

    val activePeerId = state.activePeerId
    val activePeer = state.peers.firstOrNull { it.id == activePeerId }
    val activePeerName = activePeer?.nickname ?: activePeerId?.take(8) ?: ""
    val directNow = activePeer?.direct == true
    val canPrivateNow = activePeer?.canPrivate != false
    val canSendPrivate = activePeerId == null || (directNow && canPrivateNow)
    val threadLines = remember(state.lines, activePeerId) {
        state.lines.filter { it.chatPeerId == activePeerId }
    }

    val query = state.searchQuery.trim()
    val visibleLines = remember(threadLines, query) {
        if (query.isEmpty()) threadLines
        else threadLines.filter { it.text.contains(query, true) || it.sender.contains(query, true) }
    }

    val hasConversationMessages = remember(visibleLines) {
        visibleLines.any { it.kind == LineKind.Own || it.kind == LineKind.Peer || it.kind == LineKind.Action }
    }

    val showScrollToBottom by remember {
        derivedStateOf {
            val total = listState.layoutInfo.totalItemsCount
            val lastVisible = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            total > 4 && lastVisible < total - 2
        }
    }

    LaunchedEffect(visibleLines.size) {
        if (visibleLines.isNotEmpty()) {
            // Offset grande para dejar el final de la última burbuja visible,
            // no solo su parte superior.
            if (reduceMotion) {
                listState.scrollToItem(visibleLines.lastIndex, scrollOffset = 100_000)
            } else {
                listState.animateScrollToItem(visibleLines.lastIndex, scrollOffset = 100_000)
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        if (activePeerId != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(pal.composerBg)
                    .padding(start = 4.dp, end = 12.dp, top = 4.dp, bottom = 6.dp)
                    .testTag("private_chat_banner"),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onOpenGeneral,
                    modifier = Modifier.testTag("private_chat_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Volver al chat general",
                        tint = pal.accent
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Privado con $activePeerName",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = pal.fg,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = null,
                            tint = if (directNow && canPrivateNow) Color(0xFF22C55E) else pal.error,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = when {
                                !canPrivateNow -> "Cifrado · la otra app no admite privados"
                                directNow -> "Cifrado · solo alcance directo · enlace activo"
                                else -> "Sin enlace directo · acércate para enviar"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = if (directNow && canPrivateNow) pal.dim else pal.error,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
            HorizontalDivider(color = pal.border.copy(alpha = 0.35f))
        }

        AnimatedVisibility(visible = state.searchOpen) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(pal.composerBg)
                    .padding(start = 16.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                BasicTextField(
                    value = state.searchQuery,
                    onValueChange = onSearchQueryChanged,
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(color = pal.fg),
                    cursorBrush = SolidColor(pal.accent),
                    modifier = Modifier
                        .weight(1f)
                        .focusRequester(searchFocus)
                        .testTag("chat_search_field"),
                    decorationBox = { inner ->
                        Box {
                            if (state.searchQuery.isEmpty()) {
                                Text(
                                    text = "Buscar en el chat…",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = pal.dim
                                )
                            }
                            inner()
                        }
                    }
                )
                if (query.isNotEmpty()) {
                    Text(
                        text = "${visibleLines.size} resultados",
                        style = MaterialTheme.typography.labelSmall,
                        color = pal.accent,
                        modifier = Modifier.padding(horizontal = 6.dp)
                    )
                }
                IconButton(onClick = onToggleSearch) {
                    Icon(Icons.Rounded.Close, contentDescription = "Cerrar búsqueda", tint = pal.dim)
                }
            }
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            ChatWallpaperLayer(
                wallpaper = state.wallpaper,
                dim = state.wallpaperDim,
                customBitmap = state.customWallpaperBitmap,
                pal = pal,
                modifier = Modifier.fillMaxSize()
            )

            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 14.dp)
            ) {
                if (!hasConversationMessages && query.isEmpty()) {
                    item(key = if (activePeerId != null) "empty_private_card" else "empty_hero_card") {
                        if (activePeerId != null) {
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = pal.glassSurface,
                                border = BorderStroke(1.dp, pal.glassBorder),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 12.dp)
                                    .testTag("private_chat_empty_card")
                            ) {
                                Column(
                                    modifier = Modifier.padding(18.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Rounded.Lock,
                                            contentDescription = null,
                                            tint = pal.accent,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            text = "Privado cifrado con $activePeerName",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = pal.fg
                                        )
                                    }
                                    Text(
                                        text = "Solo tú y $activePeerName pueden leerlo (X25519 + ChaCha20-Poly1305). " +
                                            "Viaja únicamente por enlace directo: sin relevo, sin guardarse en nodos intermedios.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = pal.dim
                                    )
                                }
                            }
                        } else {
                            EmptyChatWelcomeCard(
                                modifier = Modifier.padding(bottom = 12.dp)
                            )
                        }
                    }
                }
                if (query.isNotEmpty() && visibleLines.isEmpty()) {
                    item(key = "search_no_results") {
                        Text(
                            text = "Sin resultados para «$query»",
                            style = MaterialTheme.typography.bodyMedium,
                            color = pal.dim,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 24.dp)
                        )
                    }
                }

                itemsIndexed(visibleLines, key = { _, line -> line.id }) { index, line ->
                    val prev = visibleLines.getOrNull(index - 1)
                    val next = visibleLines.getOrNull(index + 1)

                    val isSameAsPrev = prev != null &&
                        prev.kind == line.kind &&
                        (line.kind == LineKind.Own || line.kind == LineKind.Peer) &&
                        prev.sender == line.sender &&
                        prev.senderId == line.senderId

                    val isSameAsNext = next != null &&
                        next.kind == line.kind &&
                        (line.kind == LineKind.Own || line.kind == LineKind.Peer) &&
                        next.sender == line.sender &&
                        next.senderId == line.senderId

                    val topGap: Dp = when (state.density) {
                        Density.Compacto -> if (isSameAsPrev) 2.dp else 6.dp
                        Density.Comodo -> if (isSameAsPrev) 3.dp else 10.dp
                        Density.Grande -> if (isSameAsPrev) 5.dp else 14.dp
                    }

                    AnimatedBubbleContainer(reduceMotion = reduceMotion) {
                        ChatBubbleRow(
                            line = line,
                            isFirstInGroup = !isSameAsPrev,
                            isLastInGroup = !isSameAsNext,
                            density = state.density,
                            modifier = Modifier.padding(top = topGap),
                            highlight = query,
                            onLongPress = onMessageLongPress,
                            verified = state.verifiedPeers.contains(line.senderId.lowercase()),
                            privateThread = line.chatPeerId != null
                        )
                    }
                }
            }

            androidx.compose.animation.AnimatedVisibility(
                visible = showScrollToBottom,
                enter = if (reduceMotion) EnterTransition.None else fadeIn() + scaleIn(initialScale = 0.85f),
                exit = if (reduceMotion) ExitTransition.None else fadeOut() + scaleOut(targetScale = 0.85f),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(16.dp)
            ) {
                Surface(
                    onClick = {
                        scope.launch {
                            if (visibleLines.isNotEmpty()) {
                                listState.animateScrollToItem(visibleLines.lastIndex, scrollOffset = 100_000)
                            }
                        }
                    },
                    shape = CircleShape,
                    color = if (highContrast) pal.headerBg else pal.glassSurface,
                    border = BorderStroke(1.dp, if (highContrast) pal.border else pal.glassBorder),
                    shadowElevation = 0.dp,
                    modifier = Modifier.size(48.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.KeyboardArrowDown,
                            contentDescription = "Ir al último mensaje",
                            tint = pal.accent
                        )
                    }
                }
            }
        }

        // Composer bar (IME insets are already applied once by Scaffold safeDrawing + consumeWindowInsets)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            pal.composerBg.copy(alpha = 0.94f),
                            pal.composerBg
                        )
                    )
                )
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                HorizontalDivider(color = pal.border.copy(alpha = 0.35f))

                state.replyTo?.let { reply ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 14.dp, end = 4.dp, top = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "↳ Respondiendo a ${reply.sender}: ${reply.text.replace("\n", " ").take(60)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = pal.dim,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = onCancelReply) {
                            Icon(Icons.Rounded.Close, contentDescription = "Cancelar respuesta", tint = pal.accent)
                        }
                    }
                }

                // Slash command autocomplete bar
                AnimatedVisibility(visible = state.inputText.startsWith('/')) {
                    val filtered = Commands.slashSuggestions.filter {
                        it.startsWith(state.inputText.lowercase()) || state.inputText == "/"
                    }
                    if (filtered.isNotEmpty()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            filtered.forEach { cmd ->
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = pal.glassSurface,
                                    border = BorderStroke(1.dp, pal.accent.copy(alpha = 0.45f)),
                                    modifier = Modifier.clickable { onSuggestionClick(cmd) }
                                ) {
                                    Text(
                                        text = cmd.trim(),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = pal.accent,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IconButton(
                        onClick = onClearChat,
                        enabled = threadLines.isNotEmpty(),
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("chat_clear_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteSweep,
                            contentDescription = "Borrar conversación",
                            tint = if (threadLines.isNotEmpty()) pal.error else pal.dim.copy(alpha = 0.35f)
                        )
                    }
                    IconButton(
                        onClick = onToggleSearch,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("chat_search_toggle")
                    ) {
                        Icon(
                            imageVector = if (state.searchOpen) Icons.Rounded.Close else Icons.Rounded.Search,
                            contentDescription = "Buscar en el chat",
                            tint = if (state.searchOpen) pal.accent else pal.dim
                        )
                    }
                    val inputBorderColor = if (inputFocused) pal.accent else pal.border.copy(alpha = 0.7f)
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = pal.composerFieldBg,
                        border = BorderStroke(if (inputFocused) 1.5.dp else 1.dp, inputBorderColor),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp, max = 140.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 16.dp, end = 2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(vertical = 6.dp),
                                contentAlignment = Alignment.CenterStart
                            ) {
                                if (state.inputText.isEmpty()) {
                                    Text(
                                        text = when {
                                            activePeerId == null -> "Escribe un mensaje…"
                                            !canPrivateNow -> "La otra app no admite privados cifrados"
                                            !directNow -> "Sin enlace directo: acércate para enviar"
                                            else -> "Mensaje privado para $activePeerName…"
                                        },
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = pal.dim,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                BasicTextField(
                                    value = state.inputText,
                                    onValueChange = onInputChanged,
                                    textStyle = MaterialTheme.typography.bodyLarge.copy(color = pal.fg),
                                    cursorBrush = SolidColor(pal.accent),
                                    singleLine = state.density == Density.Compacto && state.sendOnEnter,
                                    maxLines = when (state.density) {
                                        Density.Compacto -> if (state.sendOnEnter) 1 else 4
                                        Density.Comodo -> 4
                                        Density.Grande -> 5
                                    },
                                    keyboardOptions = KeyboardOptions(
                                        capitalization = KeyboardCapitalization.Sentences,
                                        imeAction = if (state.sendOnEnter) ImeAction.Send else ImeAction.Default
                                    ),
                                    keyboardActions = KeyboardActions(onSend = { if (state.sendOnEnter) onSend() }),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .onFocusChanged { inputFocused = it.isFocused }
                                        .testTag("chat_input_field")
                                )
                            }
                            IconButton(
                                onClick = { showQuickSheet = true },
                                modifier = Modifier
                                    .size(44.dp)
                                    .testTag("chat_quick_commands_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Mood,
                                    contentDescription = "Atajos del chat",
                                    tint = if (showQuickSheet) pal.accent else pal.dim
                                )
                            }
                        }
                    }

                    val hasText = state.inputText.isNotBlank()
                    val canSendNow = hasText && canSendPrivate
                    val sendScale by animateFloatAsState(
                        targetValue = if (canSendNow || reduceMotion) 1f else 0.94f,
                        animationSpec = spring(stiffness = Spring.StiffnessMedium),
                        label = "send_scale"
                    )

                    val sendBrush = if (highContrast) {
                        Brush.linearGradient(
                            listOf(
                                pal.accent.copy(alpha = if (canSendNow) 1f else 0.55f),
                                pal.accent.copy(alpha = if (canSendNow) 1f else 0.55f)
                            )
                        )
                    } else {
                        Brush.linearGradient(
                            listOf(
                                pal.accentGradientStart.copy(alpha = if (canSendNow) 1f else 0.55f),
                                pal.accentGradientEnd.copy(alpha = if (canSendNow) 1f else 0.55f)
                            )
                        )
                    }

                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .scale(sendScale)
                            .clip(CircleShape)
                            .background(sendBrush)
                            .border(
                                BorderStroke(
                                    0.75.dp,
                                    if (highContrast) pal.border else Color.White.copy(alpha = if (pal.isLight) 0.45f else 0.2f)
                                ),
                                CircleShape
                            )
                            .testTag("send_message_button")
                            .clickable(onClick = onSend),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Send,
                            contentDescription = "Enviar mensaje",
                            tint = pal.onAccent,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }
        }
    }

    if (showQuickSheet) {
        QuickCommandsSheet(
            onDismiss = { showQuickSheet = false },
            onAction = onQuickAction,
            onSendAction = onSendAction
        )
    }
}

@Composable
private fun EmptyChatIllustration() {
    val pal = LocalBlueBlPalette.current
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(136.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(
                Brush.linearGradient(
                    listOf(
                        pal.accentGradientStart.copy(alpha = 0.18f),
                        pal.peerBubbleBg.copy(alpha = 0.92f),
                        pal.accentGradientEnd.copy(alpha = 0.14f)
                    )
                )
            )
            .border(1.dp, pal.glassBorder, RoundedCornerShape(16.dp)),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val center = Offset(size.width * 0.5f, size.height * 0.52f)
            val base = minOf(size.width, size.height)
            listOf(0.38f, 0.62f, 0.88f).forEachIndexed { index, ratio ->
                drawCircle(
                    color = pal.accent.copy(alpha = 0.26f - index * 0.07f),
                    radius = base * ratio,
                    center = center,
                    style = Stroke(width = 1.4.dp.toPx())
                )
            }
        }

        // Burbuja recibida (izquierda)
        Column(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .padding(start = 20.dp)
                .offset(y = (-12).dp)
                .width(96.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(pal.peerBubbleBg.copy(alpha = 0.94f))
                .border(1.dp, pal.glassBorder, RoundedCornerShape(14.dp))
                .padding(horizontal = 10.dp, vertical = 9.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Box(
                Modifier
                    .width(56.dp)
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(pal.dim.copy(alpha = 0.55f))
            )
            Box(
                Modifier
                    .width(34.dp)
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(pal.dim.copy(alpha = 0.32f))
            )
        }

        // Burbuja propia (derecha), con el degradado coral del tema
        Column(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 20.dp)
                .offset(y = 14.dp)
                .width(86.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(
                    Brush.linearGradient(
                        listOf(pal.accentGradientStart, pal.accentGradientEnd)
                    )
                )
                .padding(horizontal = 10.dp, vertical = 9.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Box(
                Modifier
                    .width(48.dp)
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(pal.onAccent.copy(alpha = 0.82f))
            )
            Box(
                Modifier
                    .width(30.dp)
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(pal.onAccent.copy(alpha = 0.5f))
            )
        }

        // Logo de marca en el centro
        Image(
            painter = painterResource(id = R.drawable.ic_bluebl_logo),
            contentDescription = null,
            modifier = Modifier
                .size(60.dp)
                .clip(RoundedCornerShape(16.dp))
        )
    }
}

@Composable
private fun EmptyChatWelcomeCard(
    modifier: Modifier = Modifier
) {
    val pal = LocalBlueBlPalette.current
    Box(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center
    ) {
        GlassCard(
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier.widthIn(max = 360.dp)
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                EmptyChatIllustration()
                Text(
                    text = "Conversa sin internet",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = pal.fg,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "Envía un mensaje a los dispositivos cercanos por Bluetooth.",
                    style = MaterialTheme.typography.bodySmall,
                    color = pal.dim,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
private fun AnimatedBubbleContainer(
    reduceMotion: Boolean,
    content: @Composable () -> Unit
) {
    if (reduceMotion) {
        content()
        return
    }
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { visible = true }
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(180)) +
            slideInVertically(
                animationSpec = spring(
                    dampingRatio = 0.85f,
                    stiffness = Spring.StiffnessMediumLow
                ),
                initialOffsetY = { it / 3 }
            )
    ) {
        content()
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ChatBubbleRow(
    line: ChatLine,
    isFirstInGroup: Boolean,
    isLastInGroup: Boolean,
    density: Density,
    modifier: Modifier = Modifier,
    highlight: String = "",
    onLongPress: (ChatLine) -> Unit = {},
    verified: Boolean = false,
    privateThread: Boolean = false
) {
    val pal = LocalBlueBlPalette.current
    val highContrast = LocalHighContrast.current
    val bubblePadH = when (density) {
        Density.Compacto -> 10.dp
        Density.Comodo -> 13.dp
        Density.Grande -> 16.dp
    }
    val bubblePadV = when (density) {
        Density.Compacto -> 6.dp
        Density.Comodo -> 8.dp
        Density.Grande -> 11.dp
    }
    val peerBorder = if (highContrast) {
        BorderStroke(1.2.dp, pal.border)
    } else {
        BorderStroke(0.9.dp, pal.glassBorder)
    }
    val ownBorder = if (highContrast) {
        BorderStroke(1.2.dp, pal.border)
    } else {
        BorderStroke(0.75.dp, pal.glassBorder.copy(alpha = 0.7f))
    }

    when (line.kind) {
        LineKind.Own -> {
            val shape = RoundedCornerShape(
                topStart = 18.dp,
                topEnd = if (isFirstInGroup) 5.dp else 10.dp,
                bottomEnd = if (isLastInGroup) 18.dp else 10.dp,
                bottomStart = 18.dp
            )
            Row(
                modifier = modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                Box(
                    modifier = Modifier
                        .widthIn(min = 84.dp, max = 300.dp)
                        .clip(shape)
                        .background(
                            if (highContrast) {
                                Brush.linearGradient(listOf(pal.ownBubbleBg, pal.ownBubbleBg))
                            } else {
                                Brush.linearGradient(
                                    listOf(pal.ownBubbleGradientStart, pal.ownBubbleGradientEnd)
                                )
                            }
                        )
                        .border(ownBorder, shape)
                        .combinedClickable(
                            onClick = {},
                            onLongClick = { onLongPress(line) }
                        )
                ) {
                    Column(modifier = Modifier.padding(horizontal = bubblePadH, vertical = bubblePadV)) {
                        HighlightedMessageText(
                            text = line.text,
                            highlight = highlight,
                            color = pal.ownBubbleFg,
                            highlightBg = pal.ownBubbleFg.copy(alpha = 0.22f)
                        )
                        Spacer(Modifier.height(2.dp))
                        Row(
                            modifier = Modifier.align(Alignment.End),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            if (privateThread) {
                                Icon(
                                    imageVector = Icons.Rounded.Lock,
                                    contentDescription = "Privado cifrado",
                                    tint = pal.ownBubbleMeta,
                                    modifier = Modifier.size(13.dp)
                                )
                            }
                            Text(
                                text = line.time,
                                style = MaterialTheme.typography.labelSmall,
                                color = pal.ownBubbleMeta
                            )
                            Icon(
                                imageVector = Icons.Rounded.DoneAll,
                                contentDescription = "Enviado",
                                tint = pal.accent,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }
            }
        }

        LineKind.Peer -> {
            val shape = RoundedCornerShape(
                topStart = if (isFirstInGroup) 5.dp else 10.dp,
                topEnd = 18.dp,
                bottomEnd = 18.dp,
                bottomStart = if (isLastInGroup) 18.dp else 10.dp
            )
            val senderColor = Themes.avatarColorFor(line.senderId.ifBlank { line.sender }, pal.isLight)
            val mentioned = line.mentionedMe
            val bubbleColor = when {
                mentioned && highContrast -> pal.accent.copy(alpha = 0.32f)
                mentioned -> pal.accent.copy(alpha = 0.16f)
                highContrast -> pal.peerBubbleBg
                else -> pal.glassSurface
            }
            val bubbleBorder = if (mentioned) BorderStroke(1.4.dp, pal.accent) else peerBorder
            Row(
                modifier = modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Start,
                verticalAlignment = Alignment.Top
            ) {
                Surface(
                    shape = shape,
                    color = bubbleColor,
                    shadowElevation = 0.dp,
                    border = bubbleBorder,
                    modifier = Modifier
                        .widthIn(min = 88.dp, max = 300.dp)
                        .combinedClickable(
                            onClick = {},
                            onLongClick = { onLongPress(line) }
                        )
                ) {
                    Column(modifier = Modifier.padding(horizontal = bubblePadH, vertical = bubblePadV)) {
                        if (mentioned) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = pal.accent,
                                modifier = Modifier.padding(bottom = 5.dp)
                            ) {
                                Text(
                                    text = "te mencionó",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = pal.onAccent,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                        }
                        if (isFirstInGroup) {
                            Text(
                                text = "${if (verified) "★ " else ""}${line.sender}",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = senderColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.height(2.dp))
                        }
                        HighlightedMessageText(
                            text = line.text,
                            highlight = highlight,
                            color = pal.peerBubbleFg,
                            highlightBg = pal.accent.copy(alpha = 0.30f)
                        )
                        Spacer(Modifier.height(2.dp))
                        Row(
                            modifier = Modifier.align(Alignment.End),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            if (privateThread) {
                                Icon(
                                    imageVector = Icons.Rounded.Lock,
                                    contentDescription = "Privado cifrado",
                                    tint = pal.peerBubbleMeta,
                                    modifier = Modifier.size(13.dp)
                                )
                            }
                            Text(
                                text = line.time,
                                style = MaterialTheme.typography.labelSmall,
                                color = pal.peerBubbleMeta
                            )
                        }
                    }
                }
            }
        }

        LineKind.System -> {
            Box(
                modifier = modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = pal.systemPillBg,
                    border = peerBorder,
                    modifier = Modifier.widthIn(max = 320.dp)
                ) {
                    Text(
                        text = line.text,
                        style = MaterialTheme.typography.labelMedium,
                        color = pal.systemPillFg,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                    )
                }
            }
        }

        LineKind.Error -> {
            Box(
                modifier = modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = pal.error.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, pal.error.copy(alpha = 0.6f)),
                    modifier = Modifier.widthIn(max = 320.dp)
                ) {
                    Text(
                        text = line.text,
                        style = MaterialTheme.typography.labelMedium,
                        color = pal.error,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                    )
                }
            }
        }

        LineKind.Action -> {
            Box(
                modifier = modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = pal.accent.copy(alpha = 0.14f),
                    border = peerBorder
                ) {
                    Text(
                        text = "${line.sender} ${line.text}",
                        style = MaterialTheme.typography.bodySmall,
                        fontStyle = FontStyle.Italic,
                        color = pal.fg,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                    )
                }
            }
        }
    }
}

/** Texto de burbuja con resaltado de coincidencias de búsqueda. */
@Composable
private fun HighlightedMessageText(
    text: String,
    highlight: String,
    color: Color,
    highlightBg: Color,
    style: TextStyle = MaterialTheme.typography.bodyLarge
) {
    val q = highlight.trim()
    if (q.isEmpty() || !text.contains(q, ignoreCase = true)) {
        Text(text = text, style = style, color = color)
        return
    }
    val annotated = buildAnnotatedString {
        val lower = text.lowercase()
        val needle = q.lowercase()
        var start = 0
        while (start < text.length) {
            val idx = lower.indexOf(needle, start)
            if (idx < 0) {
                append(text.substring(start))
                break
            }
            if (idx > start) append(text.substring(start, idx))
            val end = (idx + needle.length).coerceAtMost(text.length)
            withStyle(SpanStyle(background = highlightBg, color = color)) {
                append(text.substring(idx, end))
            }
            start = end
        }
    }
    Text(text = annotated, style = style, color = color)
}
