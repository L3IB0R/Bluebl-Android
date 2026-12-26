package com.l3ib0r.bluebl.ui

import android.app.Application
import android.graphics.Bitmap
import android.net.Uri
import android.widget.Toast
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.l3ib0r.bluebl.crypto.Identity
import com.l3ib0r.bluebl.crypto.Pairing
import com.l3ib0r.bluebl.data.AppConfig
import com.l3ib0r.bluebl.data.ChatLine
import com.l3ib0r.bluebl.data.ChatStore
import com.l3ib0r.bluebl.data.Command
import com.l3ib0r.bluebl.data.Commands
import com.l3ib0r.bluebl.data.ConfigRepository
import com.l3ib0r.bluebl.data.Density
import com.l3ib0r.bluebl.data.FontChoice
import com.l3ib0r.bluebl.data.FontScaleOption
import com.l3ib0r.bluebl.data.GENERAL_CHANNEL
import com.l3ib0r.bluebl.data.LineKind
import com.l3ib0r.bluebl.data.Mentions
import com.l3ib0r.bluebl.data.MeshEvent
import com.l3ib0r.bluebl.data.Panel
import com.l3ib0r.bluebl.data.Peer
import com.l3ib0r.bluebl.data.PrivateThreadSummary
import com.l3ib0r.bluebl.data.RadioCheck
import com.l3ib0r.bluebl.data.WallpaperOption
import com.l3ib0r.bluebl.data.Wallpapers
import com.l3ib0r.bluebl.net.BackgroundPowerHelper
import com.l3ib0r.bluebl.net.BleMeshEngine
import com.l3ib0r.bluebl.net.MeshDiagnostics
import com.l3ib0r.bluebl.net.MeshNodeService
import com.l3ib0r.bluebl.net.MeshNotifier
import com.l3ib0r.bluebl.net.MeshServiceBus
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.util.concurrent.atomic.AtomicInteger
import com.l3ib0r.bluebl.ui.theme.BlueBlThemeDef
import com.l3ib0r.bluebl.ui.theme.Themes
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class SettingsSection(val title: String) {
    Root("Ajustes"),
    Themes("Apariencia y temas"),
    Wallpapers("Fondo del chat"),
    Accessibility("Accesibilidad y lectura"),
    Commands("Ayuda y comandos")
}

/** Botones de la hoja «Atajos del chat» (la carita de la barra de mensajes). */
enum class QuickAction {
    Me,
    Who,
    Fingerprint,
    Health,
    Node,
    Themes,
    Help
}

sealed interface ActiveOverlay {
    data object WelcomeNick : ActiveOverlay
    data object Help : ActiveOverlay
    data class Settings(val section: SettingsSection = SettingsSection.Root) : ActiveOverlay
    data object RadioDeps : ActiveOverlay
    data object NickEditor : ActiveOverlay
    data object DisconnectConfirm : ActiveOverlay
    data object ClearConfirm : ActiveOverlay
    data object BlockedPeers : ActiveOverlay

    data object Health : ActiveOverlay
    data class MessageActions(val line: ChatLine) : ActiveOverlay
}

data class BlueBlUiState(
    val peerIdHex: String = "",
    val nickname: String = "",
    val themeDef: BlueBlThemeDef = Themes.default(),
    val density: Density = Density.Comodo,
    val wallpaper: WallpaperOption = Wallpapers.default(),
    val wallpaperDim: Float = 0.08f,
    val customWallpaperBitmap: Bitmap? = null,
    val fontScale: FontScaleOption = FontScaleOption.Medium,
    val fontChoice: FontChoice = FontChoice.Sans,
    val highContrast: Boolean = false,
    val reduceMotion: Boolean = false,
    val activePanel: Panel = Panel.Pares,
    val lines: List<ChatLine> = emptyList(),
    val peers: List<Peer> = emptyList(),
    val inputText: String = "",
    val radioStatus: String = "Buscando dispositivos…",
    val hasBlePermissions: Boolean = false,
    val hasNotificationPermission: Boolean = true,
    val isIgnoringBatteryOptimizations: Boolean = true,
    val isBackgroundRestricted: Boolean = false,
    val radioReady: Boolean = false,
    val meshEnabled: Boolean = true,
    val radioChecks: List<RadioCheck> = emptyList(),
    val meshDiagnostics: MeshDiagnostics = MeshDiagnostics(),
    val verifiedPeers: List<String> = emptyList(),
    val blockedPeers: List<String> = emptyList(),
    val sendOnEnter: Boolean = true,
    val searchOpen: Boolean = false,
    val searchQuery: String = "",
    val replyTo: ChatLine? = null,
    /** null = #general; si no, peer ID del hilo privado cifrado abierto. */
    val activePeerId: String? = null,
    val overlay: ActiveOverlay? = null
) {
    /** Hilos privados con historial, el más reciente primero. */
    val privateThreads: List<PrivateThreadSummary>
        get() {
            val grouped = lines.filter { it.chatPeerId != null }.groupBy { it.chatPeerId!! }
            return grouped.map { (id, ls) ->
                val last = ls.lastOrNull {
                    it.kind == LineKind.Peer || it.kind == LineKind.Own || it.kind == LineKind.Action
                } ?: ls.last()
                val name = peers.firstOrNull { it.id == id }?.nickname
                    ?: ls.lastOrNull { it.kind == LineKind.Peer && it.sender.isNotBlank() }?.sender
                    ?: id.take(8)
                PrivateThreadSummary(id, name, last.text)
            }.sortedByDescending { summary ->
                lines.lastOrNull { it.chatPeerId == summary.peerId }?.id ?: 0L
            }
        }
}

class BlueBlViewModel(application: Application) : AndroidViewModel(application) {
    private val repo = ConfigRepository(application)
    private val chatStore = ChatStore(application.filesDir)
    private val historyMutex = Mutex()
    private val historyGeneration = AtomicInteger(0)
    private var config: AppConfig = repo.loadConfig()
    private val identity: Identity = repo.loadOrGenerateIdentity()

    private val meshEngine = BleMeshEngine(
        context = application.applicationContext,
        identity = identity,
        initialNickname = config.nick
    )

    private val _uiState = MutableStateFlow(createInitialState())
    val uiState: StateFlow<BlueBlUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            meshEngine.events.collect { event ->
                handleMeshEvent(event)
            }
        }
        viewModelScope.launch {
            MeshServiceBus.stopRequests.collect {
                handleNotificationStopRequest()
            }
        }
        viewModelScope.launch(Dispatchers.IO) {
            val savedBitmap = repo.loadCustomWallpaperBitmap()
            if (savedBitmap != null) {
                _uiState.update { it.copy(customWallpaperBitmap = savedBitmap) }
            }
        }
        viewModelScope.launch(Dispatchers.IO) {
            val savedLines = chatStore.load()
                .filterNot { it.kind == LineKind.System && it.text == "Chat sin internet listo" }
            if (savedLines.isNotEmpty()) {
                _uiState.update { st ->
                    st.copy(lines = savedLines.takeLast(2000))
                }
            }
        }
        refreshRadioDiagnostics()
    }

    private fun createInitialState(): BlueBlUiState {
        val theme = Themes.find(config.theme) ?: Themes.default()
        val density = Density.parse(config.density) ?: Density.Comodo
        val wallpaper = Wallpapers.find(config.wallpaperId)
        val fontScale = FontScaleOption.parse(config.fontScale)
        val fontChoice = FontChoice.parse(config.fontChoice)
        val appCtx = getApplication<Application>()
        val checks = BleMeshEngine.checkRadioDependencies(appCtx)
        val perms = BleMeshEngine.hasBlePermissions(appCtx)
        val notifOk = BackgroundPowerHelper.hasNotificationPermission(appCtx)
        val batteryOk = BackgroundPowerHelper.isIgnoringBatteryOptimizations(appCtx)
        val bgRestricted = BackgroundPowerHelper.isBackgroundRestricted(appCtx)
        val ready = isBluetoothRadioReady(checks)

        val welcome = ChatLine(
            time = nowHm(),
            kind = LineKind.System,
            sender = "",
            text = "Chat sin internet listo"
        )
        val initialStatus = when {
            !perms -> "Activa Bluetooth cercano"
            !ready -> "Bluetooth desactivado"
            else -> "Buscando dispositivos…"
        }

        return BlueBlUiState(
            peerIdHex = identity.peerIdHex(),
            nickname = config.nick,
            themeDef = theme,
            density = density,
            wallpaper = wallpaper,
            wallpaperDim = config.wallpaperDim,
            fontScale = fontScale,
            fontChoice = fontChoice,
            highContrast = config.highContrast,
            reduceMotion = config.reduceMotion,
            lines = listOf(welcome),
            radioStatus = initialStatus,
            hasBlePermissions = perms,
            hasNotificationPermission = notifOk,
            isIgnoringBatteryOptimizations = batteryOk,
            isBackgroundRestricted = bgRestricted,
            radioReady = ready,
            radioChecks = checks,
            verifiedPeers = config.verifiedPeers,
            blockedPeers = config.blockedPeers,
            sendOnEnter = config.sendOnEnter,
            overlay = if (!config.onboarded) ActiveOverlay.WelcomeNick else null
        )
    }

    private fun isBluetoothRadioReady(checks: List<RadioCheck>): Boolean {
        return checks
            .filterNot { it.name == "Notificaciones" || it.name == "Segundo plano y batería" }
            .all { it.ok }
    }

    fun onPermissionsResult() {
        refreshRadioDiagnostics()
    }

    fun refreshRadioDiagnostics() {
        val appCtx = getApplication<Application>()
        val checks = BleMeshEngine.checkRadioDependencies(appCtx)
        val perms = BleMeshEngine.hasBlePermissions(appCtx)
        val notifOk = BackgroundPowerHelper.hasNotificationPermission(appCtx)
        val batteryOk = BackgroundPowerHelper.isIgnoringBatteryOptimizations(appCtx)
        val bgRestricted = BackgroundPowerHelper.isBackgroundRestricted(appCtx)
        val ready = isBluetoothRadioReady(checks)
        val enabled = _uiState.value.meshEnabled
        val peerCount = _uiState.value.peers.size

        if (enabled && perms && ready) {
            MeshNodeService.start(appCtx, peerCount = peerCount)
            meshEngine.start()
        } else if (!enabled) {
            meshEngine.stop()
            MeshNodeService.stop(appCtx)
        }

        val diag = meshEngine.diagnostics()
        _uiState.update { st ->
            val updatedStatus = when {
                !st.meshEnabled -> "Malla Bluetooth apagada"
                !perms -> "Activa Bluetooth cercano"
                !ready -> "Bluetooth desactivado"
                else -> "Buscando dispositivos…"
            }
            st.copy(
                hasBlePermissions = perms,
                hasNotificationPermission = notifOk,
                isIgnoringBatteryOptimizations = batteryOk,
                isBackgroundRestricted = bgRestricted,
                radioReady = ready,
                radioChecks = checks,
                meshDiagnostics = diag,
                radioStatus = updatedStatus
            )
        }
    }

    fun setMeshEnabled(enabled: Boolean) {
        if (enabled) {
            _uiState.update { it.copy(meshEnabled = true) }
            refreshRadioDiagnostics()
            if (_uiState.value.hasBlePermissions && _uiState.value.radioReady) {
                pushSystem("Malla Bluetooth encendida")
            }
        } else {
            meshEngine.stop()
            MeshNodeService.stop(getApplication())
            _uiState.update {
                it.copy(
                    meshEnabled = false,
                    peers = emptyList(),
                    meshDiagnostics = meshEngine.diagnostics(),
                    radioStatus = "Malla Bluetooth apagada"
                )
            }
            pushSystem("Malla Bluetooth apagada")
        }
    }

    private fun handleNotificationStopRequest() {
        if (!_uiState.value.meshEnabled) return
        meshEngine.stop()
        _uiState.update {
            it.copy(
                meshEnabled = false,
                peers = emptyList(),
                meshDiagnostics = meshEngine.diagnostics(),
                radioStatus = "Malla Bluetooth apagada"
            )
        }
        pushSystem("Malla Bluetooth apagada desde la notificación")
    }

    fun restartRadioDiscovery() {
        if (!_uiState.value.meshEnabled) {
            setMeshEnabled(true)
            return
        }
        refreshRadioDiagnostics()
        if (BleMeshEngine.hasBlePermissions(getApplication())) {
            meshEngine.restartDiscovery()
        }
    }

    fun onInputChanged(text: String) {
        _uiState.update { it.copy(inputText = text) }
    }

    fun switchPanel(panel: Panel) {
        _uiState.update { it.copy(activePanel = panel) }
    }

    fun dismissOverlay() {
        if (_uiState.value.overlay == ActiveOverlay.WelcomeNick) {
            completeOnboarding(_uiState.value.nickname)
            return
        }
        _uiState.update { it.copy(overlay = null) }
    }

    /** Cierra la bienvenida de primer arranque guardando el apodo elegido. */
    fun completeOnboarding(rawNick: String) {
        val current = _uiState.value.nickname
        val clean = rawNick.trim().take(32)
        val chosen = clean.ifEmpty { current }
        config = config.copy(nick = chosen, onboarded = true)
        repo.saveConfig(config)
        if (chosen != current) {
            meshEngine.setNickname(chosen)
        }
        _uiState.update { it.copy(nickname = chosen, overlay = null) }
    }

    fun openSettings(section: SettingsSection = SettingsSection.Root) {
        _uiState.update { it.copy(overlay = ActiveOverlay.Settings(section)) }
    }

    fun navigateSettingsBack() {
        val current = _uiState.value.overlay as? ActiveOverlay.Settings ?: return
        if (current.section == SettingsSection.Root) {
            dismissOverlay()
        } else {
            _uiState.update { it.copy(overlay = ActiveOverlay.Settings(SettingsSection.Root)) }
        }
    }

    fun openHelp() {
        _uiState.update { it.copy(overlay = ActiveOverlay.Help) }
    }

    fun openThemes() {
        openSettings(SettingsSection.Themes)
    }

    fun openRadioDeps() {
        refreshRadioDiagnostics()
        _uiState.update { it.copy(overlay = ActiveOverlay.RadioDeps) }
    }

    fun openNickEditor() {
        _uiState.update { it.copy(overlay = ActiveOverlay.NickEditor) }
    }

    fun openDisconnectConfirm() {
        _uiState.update { it.copy(overlay = ActiveOverlay.DisconnectConfirm) }
    }

    fun openClearConfirm() {
        _uiState.update { it.copy(overlay = ActiveOverlay.ClearConfirm) }
    }

    fun openBlockedPeers() {
        _uiState.update { it.copy(overlay = ActiveOverlay.BlockedPeers) }
    }

    /** Bloquea localmente a un contacto: oculta sus mensajes y silencia sus notificaciones. */
    fun blockPeer(peerId: String, nickname: String) {
        val id = peerId.trim().lowercase()
        if (id.isEmpty()) return
        val label = nickname.ifBlank { labelForPeer(id) }
        if (config.blockedPeers.contains(id)) {
            _uiState.update { it.copy(overlay = null) }
            return
        }
        config = config.copy(blockedPeers = (config.blockedPeers + id).distinct())
        repo.saveConfig(config)
        historyGeneration.incrementAndGet()
        _uiState.update { st ->
            st.copy(
                blockedPeers = config.blockedPeers,
                lines = st.lines.filterNot {
                    it.senderId.equals(id, ignoreCase = true) ||
                        it.chatPeerId.equals(id, ignoreCase = true)
                },
                replyTo = st.replyTo?.takeIf { !it.senderId.equals(id, ignoreCase = true) },
                activePeerId = st.activePeerId?.takeIf { !it.equals(id, ignoreCase = true) },
                overlay = null
            )
        }
        persistActiveLines()
        pushSystem("Bloqueaste a $label. Sus mensajes no se mostrarán.")
    }

    fun unblockPeer(peerId: String) {
        val id = peerId.trim().lowercase()
        if (!config.blockedPeers.contains(id)) {
            _uiState.update { it.copy(overlay = null) }
            return
        }
        val label = labelForPeer(id)
        config = config.copy(blockedPeers = config.blockedPeers.filterNot { it == id })
        repo.saveConfig(config)
        _uiState.update { st ->
            st.copy(
                blockedPeers = config.blockedPeers,
                overlay = if (st.overlay is ActiveOverlay.BlockedPeers) null else st.overlay
            )
        }
        pushSystem("Desbloqueaste a $label.")
    }

    /** Si un peer aparece con apodo, corrige mensajes antiguos guardados solo con su id. */
    private fun renamePeerLines(peerId: String, nickname: String) {
        if (nickname.isBlank()) return
        var changed = false
        var snapshot: List<ChatLine> = emptyList()
        _uiState.update { st ->
            val updated = st.lines.map { line ->
                if (line.kind == LineKind.Peer &&
                    line.senderId.equals(peerId, ignoreCase = true) &&
                    line.sender != nickname
                ) {
                    changed = true
                    line.copy(sender = nickname)
                } else {
                    line
                }
            }
            if (changed) {
                snapshot = updated
                st.copy(lines = updated)
            } else {
                st
            }
        }
        if (!changed) return
        val generation = historyGeneration.get()
        viewModelScope.launch(Dispatchers.IO) {
            historyMutex.withLock {
                if (generation == historyGeneration.get()) chatStore.save(snapshot)
            }
        }
    }

    private fun labelForPeer(id: String): String {
        val st = _uiState.value
        return st.peers.firstOrNull { it.id.equals(id, ignoreCase = true) }?.nickname
            ?: st.lines.lastOrNull { it.senderId.equals(id, ignoreCase = true) && it.sender.isNotBlank() }?.sender
            ?: id.take(8)
    }

    /** Borra solo la conversación abierta (#general o el privado activo). */
    fun confirmClearConversation() {
        val active = _uiState.value.activePeerId
        historyGeneration.incrementAndGet()
        val generation = historyGeneration.get()
        var snapshot: List<ChatLine> = emptyList()
        _uiState.update { st ->
            val kept = st.lines.filterNot { it.chatPeerId == active }
            snapshot = kept
            st.copy(
                lines = kept,
                searchOpen = false,
                searchQuery = "",
                replyTo = null,
                overlay = null
            )
        }
        viewModelScope.launch(Dispatchers.IO) {
            historyMutex.withLock {
                if (generation == historyGeneration.get()) {
                    if (snapshot.isEmpty()) chatStore.clear() else chatStore.save(snapshot)
                }
            }
        }
    }

    private fun persistActiveLines() {
        val snapshot = _uiState.value.lines
        val generation = historyGeneration.get()
        viewModelScope.launch(Dispatchers.IO) {
            historyMutex.withLock {
                if (generation == historyGeneration.get()) {
                    if (snapshot.isEmpty()) chatStore.clear() else chatStore.save(snapshot)
                }
            }
        }
    }

    /** Abre el hilo privado cifrado con esa persona. */
    fun openPrivateChat(peerId: String) {
        val id = peerId.trim().lowercase()
        if (id.isEmpty()) return
        _uiState.update {
            it.copy(
                activePeerId = id,
                activePanel = Panel.Chat,
                replyTo = null,
                searchOpen = false,
                searchQuery = "",
                overlay = null
            )
        }
    }

    /** Vuelve al chat público #general. */
    fun openGeneralChat() {
        _uiState.update {
            it.copy(
                activePeerId = null,
                activePanel = Panel.Chat,
                replyTo = null,
                searchOpen = false,
                searchQuery = ""
            )
        }
    }

    fun disconnectAndShutDown() {
        meshEngine.shutdown()
        MeshNodeService.stop(getApplication())
        _uiState.update {
            it.copy(
                meshEnabled = false,
                peers = emptyList(),
                overlay = null,
                meshDiagnostics = meshEngine.diagnostics(),
                radioStatus = "Desconectado"
            )
        }
    }

    fun submitInput() {
        val raw = _uiState.value.inputText
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return

        if (trimmed.startsWith('/')) {
            _uiState.update { it.copy(inputText = "") }
            val cmd = Commands.parse(trimmed)
            if (cmd != null) {
                runCommand(cmd)
            } else {
                pushError("Comando incompleto — escribe /help para ver opciones")
            }
        } else {
            val activePeer = _uiState.value.activePeerId
            if (activePeer != null) {
                val peer = _uiState.value.peers.firstOrNull { it.id == activePeer }
                val name = peer?.nickname ?: labelForPeer(activePeer)
                if (peer == null || !peer.direct) {
                    _uiState.update { it.copy(inputText = "") }
                    pushError("Sin enlace directo con $name: los privados solo viajan a quien está cerca")
                    return
                }
                if (!peer.canPrivate) {
                    _uiState.update { it.copy(inputText = "") }
                    pushError("$name usa una versión sin privados cifrados; pídele actualizar BlueBl")
                    return
                }
                val reply = _uiState.value.replyTo
                val body = if (reply != null) {
                    val quoted = reply.text.replace("\n", " ").take(80)
                    "↳ ${reply.sender}: $quoted\n$trimmed"
                } else {
                    trimmed
                }
                _uiState.update { it.copy(inputText = "", replyTo = null) }
                val sent = meshEngine.sendPrivateText(peer.id, peer.noisePublic, body)
                if (sent) {
                    pushLine(
                        ChatLine(
                            time = nowHm(),
                            kind = LineKind.Own,
                            sender = _uiState.value.nickname,
                            text = body,
                            senderId = identity.peerIdHex(),
                            chatPeerId = activePeer
                        )
                    )
                } else {
                    pushError("No se pudo enviar el privado a $name en este momento")
                }
                return
            }
            val reply = _uiState.value.replyTo
            val body = if (reply != null) {
                val quoted = reply.text.replace("\n", " ").take(80)
                "↳ ${reply.sender}: $quoted\n$trimmed"
            } else {
                trimmed
            }
            _uiState.update { it.copy(inputText = "", replyTo = null) }
            _uiState.update { it.copy(activePanel = Panel.Chat) }
            pushLine(
                ChatLine(
                    time = nowHm(),
                    kind = LineKind.Own,
                    sender = _uiState.value.nickname,
                    text = body,
                    senderId = identity.peerIdHex()
                )
            )
            val activeNicks = _uiState.value.peers.map { it.nickname }
            val mentions = Mentions.extract(body, activeNicks)
            val sent = meshEngine.sendBroadcastText(body, mentions)
            if (!sent && _uiState.value.radioReady) {
                pushError("No se pudo enviar el mensaje por Bluetooth en este momento")
            }
        }
    }

    /** Texto recibido desde la respuesta rápida de una notificación (va a su hilo). */
    fun sendExternalText(text: String, privatePeerId: String? = null) {
        val clean = text.trim()
        if (clean.isEmpty()) return
        if (privatePeerId != null) openPrivateChat(privatePeerId) else openGeneralChat()
        onInputChanged(clean)
        submitInput()
    }

    /** Abre el chat (general o el hilo privado) al llegar desde una notificación. */
    fun openChatFromNotification(privatePeerId: String? = null) {
        if (privatePeerId != null) openPrivateChat(privatePeerId)
        else {
            _uiState.update {
                it.copy(activePanel = Panel.Chat, activePeerId = null)
            }
        }
    }

    fun runCommand(cmd: Command) {
        when (cmd) {
            Command.Help -> openHelp()
            Command.Quit -> {
                pushSystem("Usa el botón atrás para salir de BlueBl.")
            }
            is Command.Nick -> {
                if (cmd.name.isEmpty()) {
                    pushSystem("Tu nombre visible es ${_uiState.value.nickname}")
                } else {
                    updateNickname(cmd.name)
                }
            }
            is Command.Me -> {
                performAction(cmd.action)
            }
            Command.Who, Command.Peers -> {
                val peers = _uiState.value.peers
                if (peers.isEmpty()) {
                    pushSystem("Todavía no hay dispositivos cerca")
                } else {
                    val summary = peers.joinToString(", ") { it.nickname }
                    pushSystem("${peers.size} dispositivos cerca: $summary")
                }
            }
            is Command.Theme -> {
                if (cmd.id == null) {
                    openThemes()
                } else {
                    val found = Themes.find(cmd.id)
                    if (found != null) {
                        selectTheme(found)
                    } else {
                        pushError("Tema no encontrado: ${cmd.id}")
                    }
                }
            }
            is Command.DensityCmd -> {
                val d = Density.parse(cmd.name)
                if (d != null) {
                    selectDensity(d)
                } else {
                    pushError("Opciones de espaciado: compacto, cómodo o amplio")
                }
            }
            Command.Clear -> {
                confirmClearConversation()
            }
            Command.Deps -> {
                refreshRadioDiagnostics()
                openRadioDeps()
            }
            is Command.Fp -> {
                showFingerprint(cmd.name)
            }
            is Command.Accept -> {
                acceptPeer(cmd.name)
            }
            Command.Node -> {
                val app = getApplication<Application>()
                val st = _uiState.value
                if (!st.meshEnabled) {
                    pushError("La malla está apagada — enciéndela primero")
                } else {
                    MeshNodeService.start(app, peerCount = st.peers.size)
                    pushSystem("Modo nodo activo: BlueBl reenvía los paquetes públicos de la malla en segundo plano mientras siga encendida.")
                }
            }
            Command.Health -> {
                refreshRadioDiagnostics()
                _uiState.update { it.copy(overlay = ActiveOverlay.Health) }
            }
            is Command.Dm -> {
                val target = cmd.name.trim()
                if (target.isEmpty()) {
                    pushError("Uso: /dm APODO — prueba /who para ver quién está cerca")
                    return
                }
                val lower = target.lowercase()
                val peer = _uiState.value.peers.firstOrNull {
                    it.nickname.equals(target, ignoreCase = true) ||
                        it.id.equals(lower, ignoreCase = true) ||
                        (lower.length >= 4 && it.id.startsWith(lower))
                }
                when {
                    peer == null -> pushError("No veo a «$target» cerca. Prueba /who")
                    !peer.canPrivate -> pushError(
                        "${peer.nickname} usa una versión sin privados cifrados; pídele actualizar BlueBl"
                    )
                    else -> openPrivateChat(peer.id)
                }
            }
            Command.General -> openGeneralChat()
            is Command.Unknown -> {
                pushError("Comando desconocido: /${cmd.name}")
            }
        }
    }

    fun openHealth() {
        refreshRadioDiagnostics()
        _uiState.update { it.copy(overlay = ActiveOverlay.Health) }
    }

    /** Envía una acción en tercera persona (`/me`), también desde el botón de atajos. */
    fun performAction(action: String) {
        val clean = action.trim()
        if (clean.isEmpty()) {
            pushError("Escribe una acción después de /me")
            return
        }
        pushLine(
            ChatLine(
                time = nowHm(),
                kind = LineKind.Action,
                sender = _uiState.value.nickname,
                text = clean,
                senderId = identity.peerIdHex()
            )
        )
        meshEngine.sendBroadcastText("* ${_uiState.value.nickname} $clean")
    }

    /** Ejecuta un botón de la hoja de atajos. `/me` se escribe en la propia hoja. */
    fun runQuickAction(action: QuickAction) {
        when (action) {
            QuickAction.Me -> Unit
            QuickAction.Who -> runCommand(Command.Who)
            QuickAction.Fingerprint -> runCommand(Command.Fp(""))
            QuickAction.Health -> runCommand(Command.Health)
            QuickAction.Node -> runCommand(Command.Node)
            QuickAction.Themes -> runCommand(Command.Theme(null))
            QuickAction.Help -> runCommand(Command.Help)
        }
    }

    private fun showFingerprint(nameArg: String) {
        val name = nameArg.trim()
        if (name.isEmpty()) {
            val fp = Pairing.fingerprint(identity.noisePublic())
            pushSystem("Tu huella digital (compárala en voz alta):\n${Pairing.formatFingerprint(fp)}")
            return
        }
        val peer = findPeer(name)
        if (peer == null) {
            pushError("No veo a nadie llamado «$name» cerca. Prueba /who")
            return
        }
        val fp = Pairing.fingerprintFromHex(peer.noisePublic)
        if (fp == null) {
            pushError("La huella de ${peer.nickname} no es legible")
            return
        }
        val star = if (peer.verified) " ★" else ""
        pushSystem("Huella de ${peer.nickname}${star} (${peer.id.take(8)}):\n${Pairing.formatFingerprint(fp)}")
    }

    private fun acceptPeer(nameArg: String) {
        val name = nameArg.trim()
        if (name.isEmpty()) {
            pushError("Uso: /accept APODO — el apodo de alguien de /who")
            return
        }
        val peer = findPeer(name)
        if (peer == null) {
            pushError("No veo a nadie llamado «$name» cerca. Prueba /who")
            return
        }
        markVerified(peer.id)
        pushSystem("★ ${peer.nickname} verificado (${peer.id.take(8)})")
    }

    private fun findPeer(nameOrId: String): Peer? {
        val q = nameOrId.trim().lowercase()
        if (q.isEmpty()) return null
        val peers = _uiState.value.peers
        return peers.firstOrNull { it.id.lowercase().startsWith(q) }
            ?: peers.firstOrNull { it.nickname.lowercase() == q }
            ?: peers.firstOrNull { it.nickname.lowercase().startsWith(q) }
    }

    private fun markVerified(peerId: String) {
        val id = peerId.lowercase()
        if (id.isEmpty()) return
        val updated = (config.verifiedPeers + id).distinct()
        config = config.copy(verifiedPeers = updated)
        repo.saveConfig(config)
        _uiState.update { st ->
            st.copy(
                verifiedPeers = updated,
                peers = st.peers.map { if (it.id == id) it.copy(verified = true) else it }
            )
        }
    }

    fun updateNickname(newNick: String) {
        val clean = newNick.trim()
        if (clean.isEmpty()) return
        val old = _uiState.value.nickname
        config = config.copy(nick = clean)
        repo.saveConfig(config)
        meshEngine.setNickname(clean)
        _uiState.update { it.copy(nickname = clean) }
        if (old != clean) {
            pushSystem("Ahora te muestras como $clean")
        }
    }

    fun selectTheme(theme: BlueBlThemeDef) {
        config = config.copy(theme = theme.id)
        repo.saveConfig(config)
        _uiState.update { it.copy(themeDef = theme) }
    }

    fun selectDensity(density: Density) {
        config = config.copy(density = density.id)
        repo.saveConfig(config)
        _uiState.update { it.copy(density = density) }
    }

    fun selectWallpaper(option: WallpaperOption) {
        config = config.copy(wallpaperId = option.id)
        repo.saveConfig(config)
        _uiState.update { it.copy(wallpaper = option) }
    }

    fun setWallpaperDim(dim: Float) {
        val clamped = dim.coerceIn(0f, 0.75f)
        config = config.copy(wallpaperDim = clamped)
        repo.saveConfig(config)
        _uiState.update { it.copy(wallpaperDim = clamped) }
    }

    fun importGalleryWallpaper(uri: Uri) {
        viewModelScope.launch {
            val bmp = withContext(Dispatchers.IO) {
                repo.saveCustomWallpaperFromUri(getApplication(), uri)
            }
            if (bmp != null) {
                val galleryOption = Wallpapers.find("foto-galeria")
                config = config.copy(wallpaperId = galleryOption.id)
                repo.saveConfig(config)
                _uiState.update {
                    it.copy(
                        customWallpaperBitmap = bmp,
                        wallpaper = galleryOption
                    )
                }
                Toast.makeText(getApplication(), "Foto aplicada como fondo del chat", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(getApplication(), "No se pudo cargar esa imagen", Toast.LENGTH_SHORT).show()
                pushError("No se pudo cargar la imagen seleccionada")
            }
        }
    }

    fun clearGalleryWallpaper() {
        viewModelScope.launch(Dispatchers.IO) {
            repo.deleteCustomWallpaper()
        }
        val fallback = Wallpapers.default()
        config = config.copy(wallpaperId = fallback.id)
        repo.saveConfig(config)
        _uiState.update {
            it.copy(
                customWallpaperBitmap = null,
                wallpaper = fallback
            )
        }
    }

    fun setFontScale(scale: FontScaleOption) {
        config = config.copy(fontScale = scale.id)
        repo.saveConfig(config)
        _uiState.update { it.copy(fontScale = scale) }
    }

    fun setFontChoice(choice: FontChoice) {
        config = config.copy(fontChoice = choice.id)
        repo.saveConfig(config)
        _uiState.update { it.copy(fontChoice = choice) }
    }

    fun setHighContrast(enabled: Boolean) {
        config = config.copy(highContrast = enabled)
        repo.saveConfig(config)
        _uiState.update { it.copy(highContrast = enabled) }
    }

    fun setReduceMotion(enabled: Boolean) {
        config = config.copy(reduceMotion = enabled)
        repo.saveConfig(config)
        _uiState.update { it.copy(reduceMotion = enabled) }
    }

    fun setSendOnEnter(enabled: Boolean) {
        config = config.copy(sendOnEnter = enabled)
        repo.saveConfig(config)
        _uiState.update { it.copy(sendOnEnter = enabled) }
    }

    fun toggleSearch() {
        _uiState.update { st ->
            if (st.searchOpen) st.copy(searchOpen = false, searchQuery = "")
            else st.copy(searchOpen = true)
        }
    }

    fun onSearchQueryChanged(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun openMessageActions(line: ChatLine) {
        _uiState.update { it.copy(overlay = ActiveOverlay.MessageActions(line)) }
    }

    fun startReply(line: ChatLine) {
        _uiState.update { it.copy(overlay = null, replyTo = line) }
    }

    fun cancelReply() {
        _uiState.update { it.copy(replyTo = null) }
    }

    private fun handleMeshEvent(event: MeshEvent) {
        when (event) {
            is MeshEvent.PeerJoined -> {
                if (event.id.equals(identity.peerIdHex(), ignoreCase = true)) return
                val existingIdx = _uiState.value.peers.indexOfFirst { it.id == event.id }
                if (existingIdx < 0) {
                    val newPeer = Peer(
                        id = event.id,
                        nickname = event.nickname,
                        noisePublic = event.noisePublic,
                        signingPublic = event.signingPublic,
                        verified = config.verifiedPeers.contains(event.id.lowercase()),
                        direct = meshEngine.hasDirectLink(event.id),
                        canPrivate = event.canPrivate
                    )
                    _uiState.update {
                        it.copy(
                            peers = it.peers + newPeer,
                            meshDiagnostics = meshEngine.diagnostics()
                        )
                    }
                    MeshNodeService.updateStatus(
                        getApplication(),
                        peerCount = _uiState.value.peers.size
                    )
                } else {
                    _uiState.update { st ->
                        val updated = st.peers.toMutableList()
                        updated[existingIdx] = updated[existingIdx].copy(
                            nickname = event.nickname,
                            noisePublic = event.noisePublic,
                            signingPublic = event.signingPublic,
                            lastSeenMs = System.currentTimeMillis(),
                            verified = config.verifiedPeers.contains(event.id.lowercase()),
                            direct = meshEngine.hasDirectLink(event.id),
                            canPrivate = event.canPrivate
                        )
                        st.copy(
                            peers = updated,
                            meshDiagnostics = meshEngine.diagnostics()
                        )
                    }
                }
                renamePeerLines(event.id, event.nickname)
            }
            is MeshEvent.PeerLink -> {
                _uiState.update { st ->
                    st.copy(
                        peers = st.peers.map {
                            if (it.id.equals(event.id, ignoreCase = true)) {
                                it.copy(direct = event.direct)
                            } else it
                        }
                    )
                }
            }
            is MeshEvent.PrivateMessage -> {
                if (event.from.equals(identity.peerIdHex(), ignoreCase = true)) return
                if (config.blockedPeers.contains(event.from.lowercase())) return
                val senderName = _uiState.value.peers.firstOrNull {
                    it.id.equals(event.from, ignoreCase = true)
                }?.nickname ?: event.nick?.takeIf { it.isNotEmpty() } ?: event.from.take(8)
                pushLine(
                    ChatLine(
                        time = nowHm(),
                        kind = LineKind.Peer,
                        sender = senderName,
                        text = event.text,
                        senderId = event.from,
                        chatPeerId = event.from.lowercase()
                    )
                )
                // Si estás en otra conversación, aviso discreto en #general.
                val activeNow = _uiState.value.activePeerId
                if (activeNow == null || !activeNow.equals(event.from, ignoreCase = true)) {
                    pushLine(
                        ChatLine(
                            time = nowHm(),
                            kind = LineKind.System,
                            sender = "",
                            text = "🔒 Mensaje privado de $senderName — ábrelo en Personas cerca",
                            chatPeerId = null
                        ),
                        toActiveConversation = false
                    )
                }
                val app = getApplication<Application>()
                if (!MeshNotifier.appInForeground && BackgroundPowerHelper.hasNotificationPermission(app)) {
                    MeshNotifier.notifyMessage(
                        context = app,
                        senderName = senderName,
                        text = event.text,
                        peerKey = event.from,
                        privateThread = true
                    )
                }
            }
            is MeshEvent.PeerLeft -> {
                val leaving = _uiState.value.peers.firstOrNull { it.id == event.id }
                if (leaving != null) {
                    _uiState.update { st ->
                        st.copy(
                            peers = st.peers.filterNot { it.id == event.id },
                            meshDiagnostics = meshEngine.diagnostics()
                        )
                    }
                    MeshNodeService.updateStatus(
                        getApplication(),
                        peerCount = _uiState.value.peers.size
                    )
                }
            }
            is MeshEvent.Message -> {
                if (event.from == identity.peerIdHex()) return
                if (config.blockedPeers.contains(event.from.lowercase())) return
                if (event.channel != null && event.channel != GENERAL_CHANNEL) return
                val senderName = _uiState.value.peers.firstOrNull { it.id == event.from }?.nickname
                    ?: event.nick?.takeIf { it.isNotEmpty() }
                    ?: event.from.take(8)
                val mentionedMe = Mentions.mentionsMe(event.mentions, _uiState.value.nickname)
                pushLine(
                    ChatLine(
                        time = nowHm(),
                        kind = LineKind.Peer,
                        sender = senderName,
                        text = event.text,
                        senderId = event.from,
                        mentionedMe = mentionedMe
                    ),
                    toActiveConversation = false
                )
                val app = getApplication<Application>()
                if (!MeshNotifier.appInForeground && BackgroundPowerHelper.hasNotificationPermission(app)) {
                    MeshNotifier.notifyMessage(
                        context = app,
                        senderName = senderName,
                        text = event.text,
                        peerKey = event.from,
                        mentionedMe = mentionedMe
                    )
                }
            }
            is MeshEvent.Status -> {
                val friendly = when {
                    !_uiState.value.meshEnabled -> "Malla Bluetooth apagada"
                    event.text.contains("activa", ignoreCase = true) -> "Buscando dispositivos…"
                    event.text.contains("apagado", ignoreCase = true) -> "Bluetooth apagado"
                    event.text.contains("permisos", ignoreCase = true) -> "Activa Bluetooth cercano"
                    event.text.contains("sin hardware", ignoreCase = true) -> "Bluetooth no disponible"
                    else -> event.text.replaceFirstChar { it.uppercase() }
                }
                _uiState.update { st ->
                    st.copy(
                        radioStatus = friendly,
                        meshDiagnostics = meshEngine.diagnostics()
                    )
                }
            }
        }
    }

    private fun pushSystem(text: String) {
        pushLine(ChatLine(time = nowHm(), kind = LineKind.System, sender = "", text = text))
    }

    private fun pushError(text: String) {
        pushLine(ChatLine(time = nowHm(), kind = LineKind.Error, sender = "", text = text))
    }

    private fun pushLine(line: ChatLine, toActiveConversation: Boolean = true) {
        var snapshot: List<ChatLine> = emptyList()
        _uiState.update { st ->
            val routed = if (line.chatPeerId == null && toActiveConversation) {
                line.copy(chatPeerId = st.activePeerId)
            } else line
            val next = (st.lines + routed).let {
                if (it.size > 2000) it.takeLast(2000) else it
            }
            snapshot = next
            st.copy(lines = next)
        }
        val generation = historyGeneration.get()
        viewModelScope.launch(Dispatchers.IO) {
            historyMutex.withLock {
                // Si mientras tanto se borró la conversación, no resucitamos el historial.
                if (generation == historyGeneration.get()) {
                    chatStore.save(snapshot)
                }
            }
        }
    }

    private fun nowHm(): String {
        val sdf = SimpleDateFormat("HH:mm", Locale.getDefault())
        return sdf.format(Date())
    }

    override fun onCleared() {
        super.onCleared()
        MeshNodeService.stop(getApplication())
        meshEngine.shutdown()
    }
}
