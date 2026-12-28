package id.nido.downloader.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import id.nido.downloader.MainActivity
import id.nido.downloader.R
import id.nido.downloader.core.util.Formatters
import id.nido.downloader.data.local.DownloadQueueEntity

object DownloadNotifications {
    const val CHANNEL_PROGRESS_ID = "nido_download_progress"
    const val CHANNEL_STATUS_ID = "nido_download_status"
    const val FOREGROUND_NOTIFICATION_ID = 1001

    fun ensureChannels(context: Context) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        val progressChannel = NotificationChannel(
            CHANNEL_PROGRESS_ID,
            context.getString(R.string.notification_channel_progress_name),
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = context.getString(R.string.notification_channel_progress_desc)
            setShowBadge(false)
        }

        val statusChannel = NotificationChannel(
            CHANNEL_STATUS_ID,
            context.getString(R.string.notification_channel_status_name),
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = context.getString(R.string.notification_channel_status_desc)
        }

        manager.createNotificationChannel(progressChannel)
        manager.createNotificationChannel(statusChannel)
    }

    fun buildProgressNotification(
        context: Context,
        activeItems: List<DownloadQueueEntity>,
        queuedCount: Int
    ): Notification {
        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(MainActivity.EXTRA_OPEN_TAB, "queue")
        }
        val contentPendingIntent = PendingIntent.getActivity(
            context,
            0,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val primary = activeItems.firstOrNull()
        val title = when {
            primary == null -> "Menyiapkan antrean…"
            activeItems.size == 1 -> primary.title
            else -> "Mengunduh ${activeItems.size} file (${queuedCount} menunggu)"
        }

        val percent = primary?.progressPercent?.toInt()?.coerceIn(0, 100) ?: 0
        val detailParts = buildList {
            if (primary != null) {
                add("$percent%")
                if (primary.speedText.isNotBlank()) add(primary.speedText)
                val eta = Formatters.formatEta(primary.etaSeconds)
                if (eta.isNotBlank()) add(eta)
            }
            if (queuedCount > 0 && activeItems.size == 1) {
                add("+$queuedCount antre")
            }
        }
        val contentText = detailParts.joinToString(" • ").ifBlank { "Sedang memproses…" }

        val builder = NotificationCompat.Builder(context, CHANNEL_PROGRESS_ID)
            .setSmallIcon(R.drawable.ic_stat_nido)
            .setContentTitle(title)
            .setContentText(contentText)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(contentPendingIntent)
            .setProgress(100, percent, primary == null || percent == 0)

        if (primary != null) {
            val cancelIntent = DownloadForegroundService.buildActionIntent(
                context = context,
                action = DownloadForegroundService.ACTION_CANCEL,
                taskId = primary.id
            )
            val cancelPendingIntent = PendingIntent.getService(
                context,
                primary.id.hashCode(),
                cancelIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            builder.addAction(
                0,
                context.getString(R.string.action_cancel),
                cancelPendingIntent
            )
        }

        return builder.build()
    }

    fun showCompletedNotification(
        context: Context,
        title: String,
        displayPath: String,
        outputUri: String,
        mimeType: String
    ) {
        val parsedUri = Uri.parse(outputUri)
        val canOpenDirectly = parsedUri.scheme == "content" && mimeType != "application/octet-stream"
        val pendingIntent = if (canOpenDirectly) {
            val viewIntent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(parsedUri, mimeType)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooserIntent = Intent.createChooser(viewIntent, context.getString(R.string.action_open)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            PendingIntent.getActivity(
                context,
                outputUri.hashCode(),
                chooserIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        } else {
            val openHistory = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra(MainActivity.EXTRA_OPEN_TAB, "history")
            }
            PendingIntent.getActivity(
                context,
                outputUri.hashCode(),
                openHistory,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }

        val builder = NotificationCompat.Builder(context, CHANNEL_STATUS_ID)
            .setSmallIcon(R.drawable.ic_stat_nido)
            .setContentTitle("Unduhan selesai")
            .setContentText("$title • Tersimpan di $displayPath")
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)

        if (canOpenDirectly) {
            builder.addAction(0, context.getString(R.string.action_open), pendingIntent)
        }

        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.notify((title.hashCode() and 0x7FFFFFFF) + 2000, builder.build())
    }

    fun showFailedNotification(context: Context, title: String, errorTitle: String) {
        val openQueue = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(MainActivity.EXTRA_OPEN_TAB, "queue")
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            title.hashCode(),
            openQueue,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_STATUS_ID)
            .setSmallIcon(R.drawable.ic_stat_nido)
            .setContentTitle(errorTitle)
            .setContentText(title)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.notify((title.hashCode() and 0x7FFFFFFF) + 4000, notification)
    }
}
