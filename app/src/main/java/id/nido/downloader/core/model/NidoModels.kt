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
data class AdvancedOptions(
    val selectedFormatId: String? = null,
    val selectedFormatLabel: String? = null,
    val downloadSubtitles: Boolean = false,
    val subtitleLanguage: String = "id,en",
    val useLocalCookies: Boolean = false,
    val useAria2c: Boolean = false
)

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
