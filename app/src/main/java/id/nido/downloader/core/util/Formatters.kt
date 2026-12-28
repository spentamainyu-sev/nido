package id.nido.downloader.core.util

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

object Formatters {
    private val indonesianLocale = Locale("id", "ID")

    fun formatDuration(totalSeconds: Long): String {
        if (totalSeconds <= 0L) return "0:00"
        val hours = totalSeconds / 3600
        val minutes = (totalSeconds % 3600) / 60
        val seconds = totalSeconds % 60
        return if (hours > 0) {
            String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
        } else {
            String.format(Locale.US, "%d:%02d", minutes, seconds)
        }
    }

    fun formatFileSize(bytes: Long?): String {
        if (bytes == null || bytes <= 0L) return "Ukuran belum diketahui"
        val kb = 1024.0
        val mb = kb * 1024.0
        val gb = mb * 1024.0
        return when {
            bytes >= gb -> String.format(indonesianLocale, "%.2f GB", bytes / gb)
            bytes >= mb -> String.format(indonesianLocale, "%.1f MB", bytes / mb)
            bytes >= kb -> "${(bytes / kb).roundToInt()} KB"
            else -> "$bytes B"
        }
    }

    fun formatEta(etaSeconds: Long): String {
        if (etaSeconds <= 0L) return ""
        val minutes = etaSeconds / 60
        val seconds = etaSeconds % 60
        return when {
            minutes >= 60 -> {
                val hours = minutes / 60
                val remMin = minutes % 60
                "${hours}j ${remMin}m lagi"
            }
            minutes > 0 -> "${minutes}m ${seconds}d lagi"
            else -> "${seconds}d lagi"
        }
    }

    fun formatDate(epochMs: Long): String {
        if (epochMs <= 0L) return "-"
        val formatter = SimpleDateFormat("d MMM yyyy, HH.mm", indonesianLocale)
        return formatter.format(Date(epochMs))
    }

    fun formatShortDate(epochMs: Long): String {
        if (epochMs <= 0L) return "-"
        val formatter = SimpleDateFormat("d MMM yyyy", indonesianLocale)
        return formatter.format(Date(epochMs))
    }
}
