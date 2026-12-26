package com.l3ib0r.bluebl.net

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.RemoteInput
import com.l3ib0r.bluebl.MainActivity
import com.l3ib0r.bluebl.R
import java.util.concurrent.ConcurrentHashMap

/**
 * Notificaciones de mensajes nuevos de #general con respuesta rápida.
 * Canal propio, separado de la notificación persistente del servicio de malla.
 */
object MeshNotifier {
    const val CHANNEL_MESSAGES = "bluebl_messages"
    const val KEY_REPLY_TEXT = "reply_text"

    /** Lo controla MainActivity: con la app en primer plano no se notifica. */
    @Volatile
    var appInForeground: Boolean = false

    private const val BASE_ID = 6100
    private const val REPLY_REQUEST_OFFSET = 100_000
    private val activeIds = ConcurrentHashMap.newKeySet<Int>()

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val mgr = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        if (mgr.getNotificationChannel(CHANNEL_MESSAGES) != null) return
        val channel = NotificationChannel(
            CHANNEL_MESSAGES,
            context.getString(R.string.messages_channel_name),
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = context.getString(R.string.messages_channel_desc)
            enableVibration(true)
        }
        mgr.createNotificationChannel(channel)
    }

    private fun idFor(peerKey: String): Int =
        BASE_ID + (peerKey.hashCode() and 0x7fffffff) % 800

    fun notifyMessage(
        context: Context,
        senderName: String,
        text: String,
        peerKey: String,
        mentionedMe: Boolean = false,
        privateThread: Boolean = false
    ) {
        ensureChannel(context)
        val mgr = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        val id = idFor(peerKey)
        activeIds.add(id)

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(MainActivity.EXTRA_OPEN_CHAT, true)
            if (privateThread) putExtra(MainActivity.EXTRA_PRIVATE_PEER, peerKey)
        }
        val contentPending = PendingIntent.getActivity(
            context,
            id,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        // PendingIntent directo a MainActivity: el sistema permite abrir la
        // actividad desde la notificación y entrega el texto en RemoteInput.
        val replyIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(MainActivity.EXTRA_OPEN_CHAT, true)
            if (privateThread) putExtra(MainActivity.EXTRA_PRIVATE_PEER, peerKey)
        }
        val replyPending = PendingIntent.getActivity(
            context,
            id + REPLY_REQUEST_OFFSET,
            replyIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
        )
        val remoteInput = RemoteInput.Builder(KEY_REPLY_TEXT)
            .setLabel(context.getString(R.string.messages_reply_hint))
            .build()
        val replyAction = NotificationCompat.Action.Builder(
            R.drawable.ic_mesh_notification,
            context.getString(R.string.messages_reply_action),
            replyPending
        )
            .addRemoteInput(remoteInput)
            .setAllowGeneratedReplies(true)
            .build()

        val title = when {
            privateThread -> "$senderName · privado"
            mentionedMe -> "$senderName · te mencionó"
            else -> senderName
        }
        val notification = NotificationCompat.Builder(context, CHANNEL_MESSAGES)
            .setSmallIcon(R.drawable.ic_mesh_notification)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setCategory(NotificationCompat.CATEGORY_MESSAGE)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setOnlyAlertOnce(false)
            .setContentIntent(contentPending)
            .addAction(replyAction)
            .build()

        runCatching { mgr.notify(id, notification) }
    }

    fun cancelMessage(context: Context, id: Int) {
        activeIds.remove(id)
        val mgr = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        runCatching { mgr?.cancel(id) }
    }

    fun clearMessages(context: Context) {
        if (activeIds.isEmpty()) return
        val mgr = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        activeIds.forEach { runCatching { mgr.cancel(it) } }
        activeIds.clear()
    }
}
