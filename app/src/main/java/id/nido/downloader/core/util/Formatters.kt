package id.nido.downloader.core.util

import id.nido.downloader.core.model.ClipRange
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt
import kotlin.math.roundToLong

object Formatters {
    private val indonesianLocale = Locale("id", "ID")
    private val pureDigitsRegex = Regex("""^\d{1,7}$""")
    private val mmSsRegex = Regex("""^(\d{1,3}):([0-5]\d)$""")
    private val hhMmSsRegex = Regex("""^(\d{1,3}):([0-5]\d):([0-5]\d)$""")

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

    fun formatClipTimestamp(totalSeconds: Long, forceHours: Boolean = false): String {
        val safe = totalSeconds.coerceAtLeast(0L)
        val hours = safe / 3600
        val minutes = (safe % 3600) / 60
        val seconds = safe % 60
        return if (forceHours || hours > 0) {
            String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
        } else {
            String.format(Locale.US, "%02d:%02d", minutes, seconds)
        }
    }

    fun parseTimestampToSeconds(raw: String?): Long? {
        val trimmed = raw?.trim().orEmpty()
        if (trimmed.isEmpty() || trimmed.length > 16) return null

        val total = when {
            hhMmSsRegex.matches(trimmed) -> {
                val m = hhMmSsRegex.matchEntire(trimmed) ?: return null
                val h = m.groupValues[1].toLongOrNull() ?: return null
                val min = m.groupValues[2].toLongOrNull() ?: return null
                val sec = m.groupValues[3].toLongOrNull() ?: return null
                h * 3600L + min * 60L + sec
            }
            mmSsRegex.matches(trimmed) -> {
                val m = mmSsRegex.matchEntire(trimmed) ?: return null
                val min = m.groupValues[1].toLongOrNull() ?: return null
                val sec = m.groupValues[2].toLongOrNull() ?: return null
                min * 60L + sec
            }
            pureDigitsRegex.matches(trimmed) -> trimmed.toLongOrNull() ?: return null
            else -> return null
        }

        return total.takeIf { it in 0L..ClipRange.MAX_CLIP_SECONDS }
    }

    fun formatClipRangeLabel(clip: ClipRange): String {
        val useHours = clip.endSeconds >= 3600L
        return "${formatClipTimestamp(clip.startSeconds, useHours)}–${formatClipTimestamp(clip.endSeconds, useHours)}"
    }

    fun formatClipFilenameTag(clip: ClipRange): String {
        val useHours = clip.endSeconds >= 3600L
        fun part(totalSeconds: Long): String {
            val safe = totalSeconds.coerceAtLeast(0L)
            val h = safe / 3600
            val m = (safe % 3600) / 60
            val s = safe % 60
            return if (useHours) {
                String.format(Locale.US, "%dh%02dm%02ds", h, m, s)
            } else {
                String.format(Locale.US, "%02dm%02ds", m, s)
            }
        }
        return "${part(clip.startSeconds)}-${part(clip.endSeconds)}"
    }

    fun estimateClippedSizeBytes(
        fullSizeBytes: Long?,
        totalDurationSeconds: Long,
        clipRange: ClipRange?
    ): Long? {
        if (fullSizeBytes == null || fullSizeBytes <= 0L) return null
        if (clipRange == null || totalDurationSeconds <= 0L || !clipRange.isValid(totalDurationSeconds)) {
            return fullSizeBytes
        }
        val ratio = (clipRange.durationSeconds.toDouble() / totalDurationSeconds.toDouble()).coerceIn(0.0, 1.0)
        return (fullSizeBytes.toDouble() * ratio).roundToLong().coerceAtLeast(1L)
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
