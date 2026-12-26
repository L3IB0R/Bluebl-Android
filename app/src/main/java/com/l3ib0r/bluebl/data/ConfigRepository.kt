package com.l3ib0r.bluebl.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import com.l3ib0r.bluebl.crypto.Identity
import java.io.File
import java.io.FileOutputStream
import kotlin.math.max
import kotlin.random.Random

data class AppConfig(
    val nick: String = defaultNick(),
    val theme: String = "la-red",
    val density: String = "comodo",
    val wallpaperId: String = "patron-doodle",
    val wallpaperDim: Float = 0.08f,
    val fontScale: String = "m",
    val fontChoice: String = "sans",
    val highContrast: Boolean = false,
    val reduceMotion: Boolean = false,
    val sendOnEnter: Boolean = true,
    val verifiedPeers: List<String> = emptyList(),
    val blockedPeers: List<String> = emptyList(),
    val onboarded: Boolean = false
) {
    companion object {
        private const val NICK_SUFFIX_CHARS = "abcdefghjkmnpqrstuvwxyz23456789"

        fun defaultNick(): String {
            val model = Build.MODEL?.trim()?.replace(" ", "-")?.take(14)
            return if (!model.isNullOrBlank()) model.lowercase() else "bluebl"
        }

        /** Base del apodo a partir del modelo del teléfono, sin espacios ni símbolos raros. */
        fun sanitizeNickBase(model: String?): String {
            val cleaned = model.orEmpty().trim().lowercase()
                .map { ch -> if (ch.isLetterOrDigit()) ch else '-' }
                .joinToString("")
                .trim('-')
                .replace(Regex("-+"), "-")
            return cleaned.take(12).trim('-').ifEmpty { "bluebl" }
        }

        /**
         * Apodo sugerido en el primer arranque: modelo del teléfono + sufijo corto al azar.
         * Muchos móviles comparten modelo, así que el sufijo ayuda a distinguirlos de entrada.
         */
        fun suggestNick(model: String? = Build.MODEL, random: Random = Random.Default): String {
            val base = sanitizeNickBase(model)
            val suffix = (1..2)
                .map { NICK_SUFFIX_CHARS[random.nextInt(NICK_SUFFIX_CHARS.length)] }
                .joinToString("")
            return "$base-$suffix"
        }
    }
}

class ConfigRepository(private val filesDir: File) {
    constructor(context: Context) : this(context.filesDir)

    private val configFile = File(filesDir, "config")
    private val identityFile = File(filesDir, "identity")
    private val customWallpaperFile = File(filesDir, "custom_wallpaper.jpg")
    private val themeDefaultMigrationMarker = File(filesDir, "theme_default_v2.done")

    fun loadOrGenerateIdentity(): Identity = Identity.loadOrGenerate(identityFile)

    fun loadConfig(): AppConfig {
        val hadConfigFile = configFile.exists()
        var sawOnboardedFlag = false
        var cfg = AppConfig()
        if (hadConfigFile) {
            val text = runCatching { configFile.readText() }.getOrNull()
            if (text != null) {
                for (rawLine in text.lines()) {
                    val line = rawLine.trim()
                    if (line.isEmpty() || line.startsWith('#')) continue
                    val idx = line.indexOf('=')
                    if (idx < 0) continue
                    val key = line.substring(0, idx).trim()
                    val value = line.substring(idx + 1).trim()
                    when (key) {
                        "nick" -> if (value.isNotEmpty()) cfg = cfg.copy(nick = value)
                        "theme" -> if (value.isNotEmpty()) cfg = cfg.copy(theme = value)
                        "density" -> if (value.isNotEmpty()) cfg = cfg.copy(density = value)
                        "wallpaper_id" -> if (value.isNotEmpty()) cfg = cfg.copy(wallpaperId = value)
                        "wallpaper_dim" -> value.toFloatOrNull()?.let {
                            cfg = cfg.copy(wallpaperDim = it.coerceIn(0f, 0.75f))
                        }
                        "font_scale" -> if (value.isNotEmpty()) cfg = cfg.copy(fontScale = value)
                        "font_choice" -> if (value.isNotEmpty()) cfg = cfg.copy(fontChoice = value)
                        "high_contrast" -> cfg = cfg.copy(highContrast = value.equals("true", ignoreCase = true))
                        "reduce_motion" -> cfg = cfg.copy(reduceMotion = value.equals("true", ignoreCase = true))
                        "send_on_enter" -> cfg = cfg.copy(sendOnEnter = value.equals("true", ignoreCase = true))
                        "verified_peers" -> cfg = cfg.copy(
                            verifiedPeers = value.split(',').map { it.trim().lowercase() }.filter { it.isNotEmpty() }
                        )
                        "blocked_peers" -> cfg = cfg.copy(
                            blockedPeers = value.split(',').map { it.trim().lowercase() }.filter { it.isNotEmpty() }
                        )
                        "onboarded" -> {
                            sawOnboardedFlag = true
                            cfg = cfg.copy(onboarded = value.equals("true", ignoreCase = true))
                        }
                    }
                }
            }
        }
        // Quien ya tenía BlueBl instalado no vuelve a ver la bienvenida de primer arranque.
        // Solo una instalación nueva (sin archivo de configuración) entra con onboarded=false.
        if (hadConfigFile && !sawOnboardedFlag) {
            cfg = cfg.copy(onboarded = true)
        }
        // El tema por defecto pasa de WhatsApp Día a La Red una sola vez.
        // La marca evita revertir una elección manual posterior de WhatsApp Día.
        if (!themeDefaultMigrationMarker.exists()) {
            val previousTheme = cfg.theme
            if (previousTheme == "whatsapp-dia") {
                cfg = cfg.copy(theme = "la-red")
                if (configFile.exists()) saveConfig(cfg)
            }
            runCatching {
                filesDir.mkdirs()
                themeDefaultMigrationMarker.writeText("1")
            }
        }
        return cfg
    }

    fun saveConfig(config: AppConfig) {
        runCatching {
            filesDir.mkdirs()
            val body = buildString {
                appendLine("# BlueBl — configuración")
                appendLine("nick=${config.nick}")
                appendLine("theme=${config.theme}")
                appendLine("density=${config.density}")
                appendLine("wallpaper_id=${config.wallpaperId}")
                appendLine("wallpaper_dim=${config.wallpaperDim}")
                appendLine("font_scale=${config.fontScale}")
                appendLine("font_choice=${config.fontChoice}")
                appendLine("high_contrast=${config.highContrast}")
                appendLine("reduce_motion=${config.reduceMotion}")
                appendLine("send_on_enter=${config.sendOnEnter}")
                appendLine("verified_peers=${config.verifiedPeers.joinToString(",")}")
                appendLine("blocked_peers=${config.blockedPeers.joinToString(",")}")
                appendLine("onboarded=${config.onboarded}")
            }
            configFile.writeText(body)
        }
    }

    fun saveCustomWallpaperFromUri(context: Context, uri: Uri): Bitmap? {
        return runCatching {
            filesDir.mkdirs()
            val maxDim = 1440
            val finalBitmap: Bitmap = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val source = ImageDecoder.createSource(context.contentResolver, uri)
                ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                    decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                    val largest = max(info.size.width, info.size.height)
                    if (largest > maxDim && largest > 0) {
                        val scale = maxDim.toFloat() / largest.toFloat()
                        val w = (info.size.width * scale).toInt().coerceAtLeast(1)
                        val h = (info.size.height * scale).toInt().coerceAtLeast(1)
                        decoder.setTargetSize(w, h)
                    }
                }
            } else {
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                val opened = context.contentResolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream, null, bounds)
                    true
                } ?: false
                if (!opened || bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

                var sampleSize = 1
                val largest = max(bounds.outWidth, bounds.outHeight)
                while (largest / sampleSize > maxDim * 2) {
                    sampleSize *= 2
                }

                val decodeOpts = BitmapFactory.Options().apply {
                    inSampleSize = sampleSize
                    inPreferredConfig = Bitmap.Config.ARGB_8888
                }
                val decoded = context.contentResolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream, null, decodeOpts)
                } ?: return null

                if (max(decoded.width, decoded.height) > maxDim) {
                    val scale = maxDim.toFloat() / max(decoded.width, decoded.height).toFloat()
                    val targetW = (decoded.width * scale).toInt().coerceAtLeast(1)
                    val targetH = (decoded.height * scale).toInt().coerceAtLeast(1)
                    Bitmap.createScaledBitmap(decoded, targetW, targetH, true).also {
                        if (it !== decoded) decoded.recycle()
                    }
                } else {
                    decoded
                }
            }

            FileOutputStream(customWallpaperFile).use { out ->
                finalBitmap.compress(Bitmap.CompressFormat.JPEG, 90, out)
            }
            finalBitmap
        }.getOrNull()
    }

    fun loadCustomWallpaperBitmap(): Bitmap? {
        if (!customWallpaperFile.exists()) return null
        return runCatching {
            BitmapFactory.decodeFile(customWallpaperFile.absolutePath)
        }.getOrNull()
    }

    fun deleteCustomWallpaper() {
        runCatching {
            if (customWallpaperFile.exists()) {
                customWallpaperFile.delete()
            }
        }
    }
}
