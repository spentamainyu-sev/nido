package id.nido.downloader.feature.download

import id.nido.downloader.core.error.UserFacingError
import id.nido.downloader.core.model.AdvancedOptions
import id.nido.downloader.core.model.ClipRange
import id.nido.downloader.core.model.DownloadPreset
import id.nido.downloader.core.model.MediaPreview
import id.nido.downloader.core.util.Formatters

data class DownloadUiState(
    val urlInput: String = "",
    val detectedBatchUrls: List<String> = emptyList(),
    val clipboardUrlCandidate: String? = null,
    val clipboardHostLabel: String? = null,
    val isLoadingPreview: Boolean = false,
    val preview: MediaPreview? = null,
    val selectedPreset: DownloadPreset = DownloadPreset.BEST_VIDEO,
    val advancedOptions: AdvancedOptions = AdvancedOptions(),
    val isClipEnabled: Boolean = false,
    val clipStartInput: String = "00:00",
    val clipEndInput: String = "",
    val clipStartSeconds: Long = 0L,
    val clipEndSeconds: Long = 0L,
    val clipInputError: String? = null,
    val hasLocalCookies: Boolean = false,
    val showAdvancedSheet: Boolean = false,
    val isEnqueueing: Boolean = false,
    val error: UserFacingError? = null,
    val inputError: String? = null
) {
    val isBatchMode: Boolean
        get() = detectedBatchUrls.size > 1

    val activeClipRange: ClipRange?
        get() {
            if (!isClipEnabled || isBatchMode || clipInputError != null) return null
            val candidate = ClipRange(clipStartSeconds, clipEndSeconds)
            val totalDuration = preview?.durationSeconds?.takeIf { it > 0L }
            return candidate.takeIf { it.isValid(totalDuration) }
        }

    val activeCtaLabel: String
        get() {
            val clip = activeClipRange
            return when {
                isBatchMode -> "Tambahkan ${detectedBatchUrls.size} ke Antrean"
                clip != null && selectedPreset.isAudioOnly ->
                    "Download MP3 (${Formatters.formatClipRangeLabel(clip)})"
                clip != null ->
                    "Download Klip (${Formatters.formatClipRangeLabel(clip)})"
                else -> selectedPreset.ctaLabel
            }
        }

    val hasAdvancedOverrides: Boolean
        get() = !advancedOptions.selectedFormatId.isNullOrBlank() ||
            advancedOptions.downloadSubtitles ||
            advancedOptions.useLocalCookies ||
            advancedOptions.useAria2c ||
            advancedOptions.forceKeyframesAtCuts
}
