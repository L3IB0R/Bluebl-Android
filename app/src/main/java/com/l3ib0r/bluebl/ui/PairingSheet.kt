package com.l3ib0r.bluebl.ui

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.os.Handler
import android.os.Looper
import android.graphics.Color as AndroidColor
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import com.google.zxing.BarcodeFormat
import com.google.zxing.BinaryBitmap
import com.google.zxing.DecodeHintType
import com.google.zxing.MultiFormatReader
import com.google.zxing.PlanarYUVLuminanceSource
import com.google.zxing.common.HybridBinarizer
import com.google.zxing.common.BitMatrix
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import com.l3ib0r.bluebl.crypto.Pairing
import com.l3ib0r.bluebl.ui.theme.LocalBlueBlPalette
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean

private enum class PairingTab { Show, Scan }

/** Genera un bitmap QR nítido a partir de un texto (sin cámara). */
fun generateQrBitmap(content: String, sizePx: Int = 720): Bitmap? {
    return runCatching {
        val hints = mapOf(
            EncodeHintType.MARGIN to 1,
            EncodeHintType.CHARACTER_SET to "UTF-8",
            EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.M
        )
        val matrix: BitMatrix = QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, sizePx, sizePx, hints)
        val pixels = IntArray(sizePx * sizePx)
        for (y in 0 until sizePx) {
            val offset = y * sizePx
            for (x in 0 until sizePx) {
                pixels[offset + x] = if (matrix[x, y]) AndroidColor.BLACK else AndroidColor.WHITE
            }
        }
        Bitmap.createBitmap(pixels, sizePx, sizePx, Bitmap.Config.ARGB_8888)
    }.getOrNull()
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PairingSheet(
    state: BlueBlUiState,
    viewModel: BlueBlViewModel
) {
    val pal = LocalBlueBlPalette.current
    var tab by remember { mutableStateOf(PairingTab.Show) }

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
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "Emparejar por QR",
                style = MaterialTheme.typography.titleLarge,
                color = pal.fg,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Compatible con BlueBl de terminal: un QR firmado que caduca en 5 minutos.",
                style = MaterialTheme.typography.bodySmall,
                color = pal.dim,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PairingTabChip(
                    label = "Mi QR",
                    icon = Icons.Default.QrCode2,
                    selected = tab == PairingTab.Show,
                    modifier = Modifier.weight(1f),
                    onClick = { tab = PairingTab.Show }
                )
                PairingTabChip(
                    label = "Escanear",
                    icon = Icons.Default.CameraAlt,
                    selected = tab == PairingTab.Scan,
                    modifier = Modifier.weight(1f),
                    onClick = { tab = PairingTab.Scan }
                )
            }
            Spacer(Modifier.height(14.dp))

            when (tab) {
                PairingTab.Show -> PairingShowTab(state = state, onRefresh = { viewModel.regeneratePairingQr() })
                PairingTab.Scan -> PairingScanTab(onScanned = { viewModel.handleScannedQr(it) })
            }
        }
    }
}

@Composable
private fun PairingTabChip(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val pal = LocalBlueBlPalette.current
    Row(
        modifier = modifier
            .background(
                if (selected) pal.accent else pal.glassSurface,
                RoundedCornerShape(16.dp)
            )
            .border(
                BorderStroke(1.dp, if (selected) pal.accent else pal.border),
                RoundedCornerShape(16.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (selected) pal.onAccent else pal.fg,
            modifier = Modifier.width(18.dp)
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) pal.onAccent else pal.fg,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun PairingShowTab(state: BlueBlUiState, onRefresh: () -> Unit) {
    val pal = LocalBlueBlPalette.current
    val qrBitmap = remember(state.pairingUrl) { generateQrBitmap(state.pairingUrl) }
    val ownFp = state.pairingFingerprint

    if (qrBitmap != null) {
        Box(
            modifier = Modifier
                .fillMaxWidth(0.82f)
                .aspectRatio(1f)
                .background(androidx.compose.ui.graphics.Color.White, RoundedCornerShape(20.dp))
                .padding(10.dp)
                .testTag("pairing_qr_image")
        ) {
            Image(
                bitmap = qrBitmap.asImageBitmap(),
                contentDescription = "Tu código QR de emparejamiento",
                modifier = Modifier.fillMaxWidth().aspectRatio(1f)
            )
        }
    } else {
        Text("No se pudo generar el QR", color = pal.error)
    }

    Spacer(Modifier.height(10.dp))
    Text(
        text = "${state.nickname} · ${state.peerIdHex.take(8)}",
        style = MaterialTheme.typography.titleSmall,
        color = pal.fg
    )
    Spacer(Modifier.height(8.dp))
    Text(
        text = "Tu huella digital",
        style = MaterialTheme.typography.labelMedium,
        color = pal.dim
    )
    Text(
        text = ownFp,
        style = MaterialTheme.typography.bodyMedium,
        fontFamily = FontFamily.Monospace,
        color = pal.accent,
        textAlign = TextAlign.Center,
        modifier = Modifier.padding(top = 4.dp)
    )
    Spacer(Modifier.height(12.dp))
    OutlinedButton(
        onClick = onRefresh,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, pal.accent.copy(alpha = 0.6f))
    ) {
        Icon(Icons.Default.Refresh, contentDescription = null, tint = pal.accent)
        Spacer(Modifier.width(6.dp))
        Text("Generar QR nuevo", color = pal.accent)
    }
}

@Composable
private fun PairingScanTab(onScanned: (String) -> Unit) {
    val pal = LocalBlueBlPalette.current
    val context = LocalContext.current
    var hasPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        )
    }
    var status by remember { mutableStateOf("Apunta al QR que muestra la otra persona") }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted -> hasPermission = granted }

    if (!hasPermission) {
        Text(
            text = "BlueBl necesita la cámara solo para leer el QR de emparejamiento.",
            style = MaterialTheme.typography.bodyMedium,
            color = pal.fg,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(12.dp))
        OutlinedButton(
            onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) },
            shape = RoundedCornerShape(14.dp)
        ) {
            Icon(Icons.Default.CameraAlt, contentDescription = null, tint = pal.accent)
            Spacer(Modifier.width(6.dp))
            Text("Permitir cámara", color = pal.accent)
        }
        return
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    val scanner = remember { QrScanner() }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .background(pal.glassSurface, RoundedCornerShape(20.dp))
            .border(BorderStroke(1.dp, pal.border), RoundedCornerShape(20.dp))
    ) {
        AndroidView(
            factory = { ctx ->
                val previewView = PreviewView(ctx)
                val cameraProviderFuture = ProcessCameraProvider.getInstance(ctx)
                cameraProviderFuture.addListener({
                    val cameraProvider = cameraProviderFuture.get()
                    val preview = Preview.Builder().build().also {
                        it.setSurfaceProvider(previewView.surfaceProvider)
                    }
                    val analysis = ImageAnalysis.Builder()
                        .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                        .build()
                        .also { it.setAnalyzer(scanner.executor, scanner) }
                    runCatching {
                        cameraProvider.unbindAll()
                        cameraProvider.bindToLifecycle(
                            lifecycleOwner,
                            CameraSelector.DEFAULT_BACK_CAMERA,
                            preview,
                            analysis
                        )
                    }
                }, ContextCompat.getMainExecutor(ctx))
                previewView
            },
            modifier = Modifier.fillMaxWidth().aspectRatio(1f)
        )
    }
    Spacer(Modifier.height(8.dp))
    Text(text = status, style = MaterialTheme.typography.bodySmall, color = pal.dim)

    val mainHandler = remember { Handler(Looper.getMainLooper()) }
    DisposableEffect(Unit) {
        scanner.running.set(true)
        scanner.onResult = { raw ->
            mainHandler.post {
                status = "QR detectado, comprobando firma…"
                onScanned(raw)
            }
        }
        onDispose { scanner.release() }
    }
}

/**
 * Analizador CameraX que decodifica QR con ZXing reutilizando el lector
 * entre frames. Ignora frames mientras ya se procesó uno correcto.
 */
private class QrScanner : ImageAnalysis.Analyzer {
    val executor = Executors.newSingleThreadExecutor()
    val running = AtomicBoolean(false)
    private val reader = MultiFormatReader().apply {
        setHints(
            mapOf(
                DecodeHintType.POSSIBLE_FORMATS to listOf(BarcodeFormat.QR_CODE),
                DecodeHintType.TRY_HARDER to true
            )
        )
    }
    private var lastDecodeAt = 0L
    var onResult: ((String) -> Unit)? = null

    override fun analyze(image: ImageProxy) {
        try {
            if (!running.get() || onResult == null) return
            val now = System.currentTimeMillis()
            if (now - lastDecodeAt < 250L) return
            lastDecodeAt = now
            val plane = image.planes.firstOrNull() ?: return
            val buffer = plane.buffer
            val w = image.width
            val h = image.height
            val rowStride = plane.rowStride
            if (rowStride <= 0 || w <= 0 || h <= 0) return
            if (buffer.remaining() < rowStride * (h - 1) + w) return
            val data = ByteArray(w * h)
            for (row in 0 until h) {
                buffer.position(row * rowStride)
                buffer.get(data, row * w, w)
            }
            val source = PlanarYUVLuminanceSource(data, w, h, 0, 0, w, h, false)
            val bitmap = BinaryBitmap(HybridBinarizer(source))
            val text = runCatching { reader.decodeWithState(bitmap).text }.getOrNull()
            if (!text.isNullOrBlank()) {
                val cb = onResult
                onResult = null // un solo disparo por apertura
                cb?.invoke(text)
            }
        } catch (_: Throwable) {
            // frame ilegible: seguimos con el siguiente
        } finally {
            runCatching { reader.reset() }
            image.close()
        }
    }

    fun release() {
        running.set(false)
        onResult = null
        runCatching { executor.shutdown() }
    }
}
