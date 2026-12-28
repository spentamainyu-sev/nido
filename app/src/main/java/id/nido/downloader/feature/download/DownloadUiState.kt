package id.nido.downloader.feature.download

import id.nido.downloader.core.error.UserFacingError
import id.nido.downloader.core.model.AdvancedOptions
import id.nido.downloader.core.model.DownloadPreset
import id.nido.downloader.core.model.MediaPreview

data class DownloadUiState(
    val urlInput: String = "",
    val detectedBatchUrls: List<String> = emptyList(),
    val clipboardUrlCandidate: String? = null,
    val clipboardHostLabel: String? = null,
    val isLoadingPreview: Boolean = false,
    val preview: MediaPreview? = null,
    val selectedPreset: DownloadPreset = DownloadPreset.BEST_VIDEO,
    val advancedOptions: AdvancedOptions = AdvancedOptions(),
    val hasLocalCookies: Boolean = false,
    val showAdvancedSheet: Boolean = false,
    val isEnqueueing: Boolean = false,
    val error: UserFacingError? = null,
    val inputError: String? = null
) {
    val isBatchMode: Boolean
        get() = detectedBatchUrls.size > 1

    val activeCtaLabel: String
        get() = when {
            isBatchMode -> "Tambahkan ${detectedBatchUrls.size} ke Antrean"
            else -> selectedPreset.ctaLabel
        }

    val hasAdvancedOverrides: Boolean
        get() = !advancedOptions.selectedFormatId.isNullOrBlank() ||
            advancedOptions.downloadSubtitles ||
            advancedOptions.useLocalCookies ||
            advancedOptions.useAria2c
}
