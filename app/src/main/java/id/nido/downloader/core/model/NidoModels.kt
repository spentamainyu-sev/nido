package id.nido.downloader.core.model

import kotlinx.serialization.Serializable

enum class Platform(val displayName: String, val folderName: String) {
    YOUTUBE("YouTube", "YouTube"),
    TIKTOK("TikTok", "TikTok"),
    INSTAGRAM("Instagram", "Instagram"),
    X("X", "X"),
    FACEBOOK("Facebook", "Facebook"),
    OTHER("Lainnya", "Lainnya")
}

enum class DownloadPreset(
    val title: String,
    val subtitle: String,
    val ctaLabel: String,
    val isAudioOnly: Boolean = false,
    val badgeText: String? = null
) {
    BEST_VIDEO(
        title = "Video Terbaik",
        subtitle = "Kualitas paling bagus",
        ctaLabel = "Download Video"
    ),
    DATA_SAVER(
        title = "Hemat Kuota",
        subtitle = "Lebih kecil, tetap jernih",
        ctaLabel = "Download Video"
    ),
    AUDIO_MP3(
        title = "Audio MP3",
        subtitle = "Suara saja",
        ctaLabel = "Download MP3",
        isAudioOnly = true
    ),
    NO_WATERMARK(
        title = "Tanpa Watermark",
        subtitle = "Tanpa tanda air",
        ctaLabel = "Download Video",
        badgeText = "Bersih"
    )
}

enum class QueueStatus(val label: String) {
    QUEUED("Menunggu"),
    RUNNING("Mengunduh"),
    PAUSED("Dijeda"),
    COMPLETED("Selesai"),
    FAILED("Gagal"),
    CANCELLED("Dibatalkan")
}

enum class HistoryStatus(val label: String) {
    COMPLETED("Selesai"),
    FAILED("Gagal")
}

enum class ErrorAction(val label: String) {
    RETRY("Coba lagi"),
    UPDATE_ENGINE("Perbarui engine"),
    OPEN_ADVANCED("Buka Mode Lanjutan"),
    NONE("")
}

@Serializable
data class ClipRange(
    val startSeconds: Long,
    val endSeconds: Long
) {
    val durationSeconds: Long
        get() = (endSeconds - startSeconds).coerceAtLeast(0L)

    fun isValid(totalDurationSeconds: Long? = null): Boolean {
        if (startSeconds < 0L || endSeconds <= startSeconds) return false
        if (endSeconds > MAX_CLIP_SECONDS) return false
        if (totalDurationSeconds != null && totalDurationSeconds > 0L) {
            if (endSeconds > totalDurationSeconds) return false
            if (startSeconds == 0L && endSeconds >= totalDurationSeconds) return false
        }
        return true
    }

    fun toYtDlpSectionArg(): String {
        require(startSeconds >= 0L && endSeconds > startSeconds && endSeconds <= MAX_CLIP_SECONDS) {
            "Invalid clip range"
        }
        return "*$startSeconds-$endSeconds"
    }

    companion object {
        const val MAX_CLIP_SECONDS: Long = 86_400L * 7L // 7 days upper safety bound
    }
}

@Serializable
data class AdvancedOptions(
    val selectedFormatId: String? = null,
    val selectedFormatLabel: String? = null,
    val downloadSubtitles: Boolean = false,
    val subtitleLanguage: String = "id,en",
    val useLocalCookies: Boolean = false,
    val useAria2c: Boolean = false,
    val clipRange: ClipRange? = null,
    val forceKeyframesAtCuts: Boolean = false
) {
    companion object {
        private val lenientJson = kotlinx.serialization.json.Json { ignoreUnknownKeys = true }

        fun decodeClipRange(advancedOptionsJson: String?): ClipRange? {
            if (advancedOptionsJson.isNullOrBlank() || advancedOptionsJson == "{}") return null
            return runCatching {
                lenientJson.decodeFromString<AdvancedOptions>(advancedOptionsJson)
                    .clipRange
                    ?.takeIf { it.isValid() }
            }.getOrNull()
        }
    }
}

data class MediaFormatOption(
    val formatId: String,
    val label: String,
    val ext: String,
    val height: Int?,
    val fileSizeBytes: Long?,
    val hasVideo: Boolean,
    val hasAudio: Boolean
)

data class MediaPreview(
    val url: String,
    val title: String,
    val uploader: String,
    val platform: Platform,
    val thumbnailUrl: String?,
    val durationSeconds: Long,
    val estimatedSizeByPreset: Map<DownloadPreset, Long?> = emptyMap(),
    val availableFormats: List<MediaFormatOption> = emptyList(),
    val supportsNoWatermark: Boolean = false,
    val isPlaylist: Boolean = false,
    val playlistCount: Int = 0
)
