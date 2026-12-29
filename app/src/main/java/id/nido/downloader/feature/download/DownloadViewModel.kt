package id.nido.downloader.feature.download

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import id.nido.downloader.core.engine.MediaEngine
import id.nido.downloader.core.error.IndonesianErrorMapper
import id.nido.downloader.core.model.AdvancedOptions
import id.nido.downloader.core.model.ClipRange
import id.nido.downloader.core.model.DownloadPreset
import id.nido.downloader.core.model.MediaFormatOption
import id.nido.downloader.core.storage.CookiesStore
import id.nido.downloader.core.util.Formatters
import id.nido.downloader.core.util.UrlValidator
import id.nido.downloader.data.prefs.UserPreferencesRepository
import id.nido.downloader.service.DownloadQueueManager
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface DownloadOneShotEvent {
    data class Enqueued(val message: String, val startService: Boolean = true) : DownloadOneShotEvent
    data class Message(val message: String) : DownloadOneShotEvent
}

class DownloadViewModel(
    private val mediaEngine: MediaEngine,
    private val queueManager: DownloadQueueManager,
    private val preferencesRepository: UserPreferencesRepository,
    private val cookiesStore: CookiesStore
) : ViewModel() {

    private val _uiState = MutableStateFlow(DownloadUiState())
    val uiState: StateFlow<DownloadUiState> = _uiState

    private val _events = MutableSharedFlow<DownloadOneShotEvent>(extraBufferCapacity = 16)
    val events: SharedFlow<DownloadOneShotEvent> = _events.asSharedFlow()

    private var fetchPreviewJob: Job? = null
    private var defaultPresetApplied = false

    init {
        viewModelScope.launch {
            preferencesRepository.preferences.collect { prefs ->
                _uiState.update { current ->
                    current.copy(
                        selectedPreset = if (!defaultPresetApplied) prefs.defaultPreset else current.selectedPreset,
                        hasLocalCookies = prefs.hasCookiesFile || cookiesStore.hasCookies()
                    )
                }
                defaultPresetApplied = true
            }
        }
    }

    fun onUrlInputChanged(newValue: String) {
        val bounded = newValue.take(UrlValidator.MAX_RAW_INPUT_CHARS)
        val urls = UrlValidator.extractUrls(bounded)
        val currentPreviewUrl = _uiState.value.preview?.url
        val shouldClearPreview = bounded.isBlank() || urls.size > 1 ||
            (currentPreviewUrl != null && urls.firstOrNull() != currentPreviewUrl)
        _uiState.update {
            it.copy(
                urlInput = bounded,
                detectedBatchUrls = urls,
                inputError = null,
                error = null,
                preview = if (shouldClearPreview) null else it.preview,
                isClipEnabled = if (shouldClearPreview) false else it.isClipEnabled,
                clipStartInput = if (shouldClearPreview) "00:00" else it.clipStartInput,
                clipEndInput = if (shouldClearPreview) "" else it.clipEndInput,
                clipStartSeconds = if (shouldClearPreview) 0L else it.clipStartSeconds,
                clipEndSeconds = if (shouldClearPreview) 0L else it.clipEndSeconds,
                clipInputError = if (shouldClearPreview) null else it.clipInputError,
                advancedOptions = if (shouldClearPreview) {
                    it.advancedOptions.copy(clipRange = null)
                } else {
                    it.advancedOptions
                }
            )
        }
    }

    fun clearUrlInput() {
        fetchPreviewJob?.cancel()
        _uiState.update {
            it.copy(
                urlInput = "",
                detectedBatchUrls = emptyList(),
                preview = null,
                isLoadingPreview = false,
                error = null,
                inputError = null,
                isClipEnabled = false,
                clipStartInput = "00:00",
                clipEndInput = "",
                clipStartSeconds = 0L,
                clipEndSeconds = 0L,
                clipInputError = null,
                advancedOptions = it.advancedOptions.copy(
                    selectedFormatId = null,
                    selectedFormatLabel = null,
                    useLocalCookies = false,
                    clipRange = null
                )
            )
        }
    }

    fun onClipboardTextChecked(rawClipboardText: String?) {
        val url = UrlValidator.extractFirstUrl(rawClipboardText) ?: return
        val urlHash = id.nido.downloader.core.logging.SecretRedactor.sha256Hex(url)
        viewModelScope.launch {
            val prefs = preferencesRepository.preferences.first()
            val currentInputUrl = UrlValidator.extractFirstUrl(_uiState.value.urlInput)
            if (urlHash == prefs.lastDismissedClipboardUrl || url == prefs.lastDismissedClipboardUrl || url == currentInputUrl) {
                return@launch
            }
            _uiState.update {
                it.copy(
                    clipboardUrlCandidate = url,
                    clipboardHostLabel = UrlValidator.extractHostDisplay(url)
                )
            }
        }
    }

    fun useClipboardLink() {
        val url = _uiState.value.clipboardUrlCandidate ?: return
        _uiState.update {
            it.copy(
                clipboardUrlCandidate = null,
                clipboardHostLabel = null
            )
        }
        applyExternalUrl(url, autoFetch = true)
    }

    fun dismissClipboardBanner() {
        val url = _uiState.value.clipboardUrlCandidate
        _uiState.update { it.copy(clipboardUrlCandidate = null, clipboardHostLabel = null) }
        if (!url.isNullOrBlank()) {
            val hash = id.nido.downloader.core.logging.SecretRedactor.sha256Hex(url)
            viewModelScope.launch {
                preferencesRepository.setLastDismissedClipboardUrl(hash)
            }
        }
    }

    fun pasteFromClipboard(rawText: String?) {
        val urls = UrlValidator.extractUrls(rawText)
        if (urls.isEmpty()) {
            _uiState.update {
                it.copy(inputError = "Tidak ada link valid di clipboard kamu.")
            }
            return
        }
        if (urls.size > 1) {
            onUrlInputChanged(urls.joinToString("\n"))
        } else {
            applyExternalUrl(urls.first(), autoFetch = true)
        }
    }

    fun applyExternalUrl(rawText: String, autoFetch: Boolean = false) {
        val bounded = rawText.take(UrlValidator.MAX_RAW_INPUT_CHARS)
        val urls = UrlValidator.extractUrls(bounded)
        if (urls.isEmpty()) {
            _uiState.update {
                it.copy(
                    urlInput = bounded.take(512),
                    preview = null,
                    detectedBatchUrls = emptyList(),
                    inputError = "Link ini belum terlihat valid. Pastikan diawali https:// atau http:// dan bukan alamat lokal.",
                    isClipEnabled = false,
                    clipStartInput = "00:00",
                    clipEndInput = "",
                    clipStartSeconds = 0L,
                    clipEndSeconds = 0L,
                    clipInputError = null,
                    advancedOptions = it.advancedOptions.copy(
                        selectedFormatId = null,
                        selectedFormatLabel = null,
                        useLocalCookies = false,
                        clipRange = null
                    )
                )
            }
            return
        }
        if (urls.size > 1) {
            _uiState.update {
                it.copy(
                    urlInput = urls.joinToString("\n"),
                    detectedBatchUrls = urls,
                    preview = null,
                    error = null,
                    inputError = null,
                    clipboardUrlCandidate = null,
                    isClipEnabled = false,
                    clipStartInput = "00:00",
                    clipEndInput = "",
                    clipStartSeconds = 0L,
                    clipEndSeconds = 0L,
                    clipInputError = null,
                    advancedOptions = it.advancedOptions.copy(
                        selectedFormatId = null,
                        selectedFormatLabel = null,
                        useLocalCookies = false,
                        clipRange = null
                    )
                )
            }
            return
        }

        val url = urls.first()
        fetchPreviewJob?.cancel()
        _uiState.update {
            it.copy(
                urlInput = url,
                detectedBatchUrls = listOf(url),
                preview = null,
                isLoadingPreview = false,
                error = null,
                inputError = null,
                clipboardUrlCandidate = null,
                isClipEnabled = false,
                clipStartInput = "00:00",
                clipEndInput = "",
                clipStartSeconds = 0L,
                clipEndSeconds = 0L,
                clipInputError = null,
                advancedOptions = it.advancedOptions.copy(
                    selectedFormatId = null,
                    selectedFormatLabel = null,
                    useLocalCookies = false,
                    clipRange = null
                )
            )
        }
        if (autoFetch) {
            fetchPreview(url)
        }
    }

    fun fetchPreview(overrideUrl: String? = null) {
        val target = overrideUrl?.trim()
            ?: UrlValidator.extractFirstUrl(_uiState.value.urlInput)
        if (target.isNullOrBlank() || !UrlValidator.isValidHttpUrl(target)) {
            _uiState.update {
                it.copy(inputError = "Masukkan link video yang valid dulu, ya.")
            }
            return
        }

        fetchPreviewJob?.cancel()
        fetchPreviewJob = viewModelScope.launch {
            _uiState.update { it.copy(isLoadingPreview = true, error = null, inputError = null) }
            val cookies = cookiesStore.cookiesFile.takeIf {
                _uiState.value.advancedOptions.useLocalCookies && cookiesStore.hasCookies()
            }
            val result = mediaEngine.fetchMetadata(target, cookies)
            result.onSuccess { preview ->
                _uiState.update { current ->
                    val total = preview.durationSeconds.coerceAtLeast(0L)
                    if (current.isClipEnabled) {
                        val endInput = current.clipEndInput.ifBlank {
                            if (total > 0L) Formatters.formatClipTimestamp(total, total >= 3600L) else ""
                        }
                        applyClipInputs(
                            state = current.copy(isLoadingPreview = false, preview = preview, error = null),
                            startRaw = current.clipStartInput,
                            endRaw = endInput
                        )
                    } else {
                        current.copy(
                            isLoadingPreview = false,
                            preview = preview,
                            error = null,
                            clipStartSeconds = 0L,
                            clipEndSeconds = total,
                            clipStartInput = Formatters.formatClipTimestamp(0L, total >= 3600L),
                            clipEndInput = if (total > 0L) Formatters.formatClipTimestamp(total, total >= 3600L) else "",
                            clipInputError = null
                        )
                    }
                }
            }.onFailure { err ->
                val mapped = IndonesianErrorMapper.map(err.message, "Info media belum bisa dimuat")
                _uiState.update {
                    it.copy(
                        isLoadingPreview = false,
                        preview = null,
                        error = mapped
                    )
                }
            }
        }
    }

    fun selectPreset(preset: DownloadPreset) {
        _uiState.update {
            it.copy(
                selectedPreset = preset,
                advancedOptions = it.advancedOptions.copy(selectedFormatId = null, selectedFormatLabel = null)
            )
        }
    }

    fun toggleClipEnabled(enabled: Boolean) {
        _uiState.update { current ->
            if (!enabled) {
                current.copy(
                    isClipEnabled = false,
                    clipInputError = null,
                    advancedOptions = current.advancedOptions.copy(clipRange = null)
                )
            } else {
                val total = current.preview?.durationSeconds?.coerceAtLeast(0L) ?: 0L
                val useHours = total >= 3600L
                val startSec = if (total > 0L) current.clipStartSeconds.coerceIn(0L, (total - 1L).coerceAtLeast(0L)) else current.clipStartSeconds
                val endSec = when {
                    total > 0L && current.clipEndSeconds in (startSec + 1L)..total -> current.clipEndSeconds
                    total > 0L -> total
                    else -> current.clipEndSeconds
                }
                val startText = current.clipStartInput.ifBlank { Formatters.formatClipTimestamp(startSec, useHours) }
                val endText = current.clipEndInput.ifBlank {
                    if (total > 0L) Formatters.formatClipTimestamp(endSec, useHours) else ""
                }
                val next = current.copy(
                    isClipEnabled = true,
                    clipStartSeconds = startSec,
                    clipEndSeconds = endSec,
                    clipStartInput = startText,
                    clipEndInput = endText,
                    clipInputError = null
                )
                if (endText.isBlank()) {
                    next.copy(advancedOptions = next.advancedOptions.copy(clipRange = null))
                } else {
                    applyClipInputs(next, startText, endText)
                }
            }
        }
    }

    fun onClipSliderChanged(startSeconds: Long, endSeconds: Long) {
        _uiState.update { current ->
            val total = current.preview?.durationSeconds?.coerceAtLeast(0L) ?: 0L
            if (total < 2L) return@update current
            val safeStart = startSeconds.coerceIn(0L, total - 1L)
            val safeEnd = endSeconds.coerceIn(safeStart + 1L, total)
            val useHours = total >= 3600L
            val candidate = ClipRange(safeStart, safeEnd)
            val activeClip = candidate.takeIf { it.isValid(total) }
            current.copy(
                clipStartSeconds = safeStart,
                clipEndSeconds = safeEnd,
                clipStartInput = Formatters.formatClipTimestamp(safeStart, useHours),
                clipEndInput = Formatters.formatClipTimestamp(safeEnd, useHours),
                clipInputError = null,
                advancedOptions = current.advancedOptions.copy(clipRange = activeClip)
            )
        }
    }

    fun onClipStartInputChanged(raw: String) {
        val bounded = raw.take(12)
        _uiState.update { current ->
            applyClipInputs(current, startRaw = bounded, endRaw = current.clipEndInput)
        }
    }

    fun onClipEndInputChanged(raw: String) {
        val bounded = raw.take(12)
        _uiState.update { current ->
            applyClipInputs(current, startRaw = current.clipStartInput, endRaw = bounded)
        }
    }

    fun resetClipRange() {
        _uiState.update { current ->
            val total = current.preview?.durationSeconds?.coerceAtLeast(0L) ?: 0L
            val useHours = total >= 3600L
            current.copy(
                clipStartSeconds = 0L,
                clipEndSeconds = total,
                clipStartInput = Formatters.formatClipTimestamp(0L, useHours),
                clipEndInput = if (total > 0L) Formatters.formatClipTimestamp(total, useHours) else "",
                clipInputError = null,
                advancedOptions = current.advancedOptions.copy(clipRange = null)
            )
        }
    }

    private fun applyClipInputs(
        state: DownloadUiState,
        startRaw: String,
        endRaw: String
    ): DownloadUiState {
        val total = state.preview?.durationSeconds?.takeIf { it > 0L }
        val startTrimmed = startRaw.trim()
        val endTrimmed = endRaw.trim()

        if (startTrimmed.isEmpty() || endTrimmed.isEmpty()) {
            return state.copy(
                clipStartInput = startRaw,
                clipEndInput = endRaw,
                clipInputError = if (endTrimmed.isEmpty() && total == null) null else "Isi waktu mulai dan selesai (mis. 05:00)",
                advancedOptions = state.advancedOptions.copy(clipRange = null)
            )
        }

        val parsedStart = Formatters.parseTimestampToSeconds(startTrimmed)
        val parsedEnd = Formatters.parseTimestampToSeconds(endTrimmed)
        if (parsedStart == null || parsedEnd == null) {
            return state.copy(
                clipStartInput = startRaw,
                clipEndInput = endRaw,
                clipInputError = "Format waktu: MM:SS atau JJ:MM:DD",
                advancedOptions = state.advancedOptions.copy(clipRange = null)
            )
        }
        if (parsedEnd <= parsedStart) {
            return state.copy(
                clipStartInput = startRaw,
                clipEndInput = endRaw,
                clipStartSeconds = parsedStart,
                clipEndSeconds = parsedEnd,
                clipInputError = "Waktu selesai harus lebih besar dari waktu mulai",
                advancedOptions = state.advancedOptions.copy(clipRange = null)
            )
        }
        if (total != null && parsedEnd > total) {
            return state.copy(
                clipStartInput = startRaw,
                clipEndInput = endRaw,
                clipStartSeconds = parsedStart,
                clipEndSeconds = parsedEnd,
                clipInputError = "Melebihi durasi video (${Formatters.formatDuration(total)})",
                advancedOptions = state.advancedOptions.copy(clipRange = null)
            )
        }

        val activeClip = ClipRange(parsedStart, parsedEnd).takeIf { it.isValid(total) }
        return state.copy(
            clipStartInput = startRaw,
            clipEndInput = endRaw,
            clipStartSeconds = parsedStart,
            clipEndSeconds = parsedEnd,
            clipInputError = null,
            advancedOptions = state.advancedOptions.copy(clipRange = activeClip)
        )
    }

    fun openAdvancedSheet() {
        _uiState.update { it.copy(showAdvancedSheet = true) }
    }

    fun closeAdvancedSheet() {
        _uiState.update { it.copy(showAdvancedSheet = false) }
    }

    fun updateAdvancedOptions(options: AdvancedOptions) {
        _uiState.update { it.copy(advancedOptions = options) }
    }

    fun selectManualFormat(format: MediaFormatOption?) {
        _uiState.update {
            it.copy(
                advancedOptions = it.advancedOptions.copy(
                    selectedFormatId = format?.formatId,
                    selectedFormatLabel = format?.label
                )
            )
        }
    }

    fun importCookiesFile(uri: Uri) {
        viewModelScope.launch {
            cookiesStore.importFromUri(uri).onSuccess {
                preferencesRepository.setHasCookiesFile(true)
                _uiState.update {
                    it.copy(
                        hasLocalCookies = true,
                        advancedOptions = it.advancedOptions.copy(useLocalCookies = true)
                    )
                }
                _events.tryEmit(DownloadOneShotEvent.Message("Cookies tersimpan aman di perangkatmu."))
            }.onFailure { err ->
                _events.tryEmit(DownloadOneShotEvent.Message(err.message ?: "Gagal membaca file cookies."))
            }
        }
    }

    fun deleteCookiesFile() {
        viewModelScope.launch {
            cookiesStore.delete()
            preferencesRepository.setHasCookiesFile(false)
            _uiState.update {
                it.copy(
                    hasLocalCookies = false,
                    advancedOptions = it.advancedOptions.copy(useLocalCookies = false)
                )
            }
            _events.tryEmit(DownloadOneShotEvent.Message("File cookies dihapus."))
        }
    }

    fun startDownload() {
        val state = _uiState.value
        if (state.isEnqueueing) return

        if (!state.isBatchMode && state.isClipEnabled) {
            if (state.clipInputError != null) {
                return
            }
            if (state.clipEndInput.isBlank()) {
                _uiState.update { it.copy(clipInputError = "Masukkan waktu selesai dulu, ya.") }
                return
            }
        }

        val effectiveOptions = state.advancedOptions.copy(
            clipRange = if (state.isBatchMode) null else state.activeClipRange
        )

        viewModelScope.launch {
            _uiState.update { it.copy(isEnqueueing = true, inputError = null) }
            try {
                if (state.isBatchMode) {
                    val count = queueManager.enqueueBatchUrls(
                        urls = state.detectedBatchUrls,
                        preset = state.selectedPreset,
                        advancedOptions = effectiveOptions
                    )
                    if (count > 0) {
                        clearUrlInput()
                        _events.tryEmit(
                            DownloadOneShotEvent.Enqueued("$count link ditambahkan ke antrean")
                        )
                    } else {
                        _uiState.update { it.copy(inputError = "Tidak ada link valid untuk diantrekan.") }
                    }
                } else {
                    val preview = state.preview
                    if (preview != null) {
                        queueManager.enqueueFromPreview(
                            preview = preview,
                            preset = state.selectedPreset,
                            advancedOptions = effectiveOptions
                        )
                        clearUrlInput()
                        _events.tryEmit(
                            DownloadOneShotEvent.Enqueued("Mulai mengunduh ke antrean")
                        )
                    } else {
                        val url = UrlValidator.extractFirstUrl(state.urlInput)
                        if (url == null) {
                            _uiState.update { it.copy(inputError = "Tempel link video yang valid dulu, ya.") }
                        } else {
                            // Direct enqueue works even if user didn't wait for metadata preview.
                            queueManager.enqueueBatchUrls(
                                urls = listOf(url),
                                preset = state.selectedPreset,
                                advancedOptions = effectiveOptions
                            )
                            clearUrlInput()
                            _events.tryEmit(
                                DownloadOneShotEvent.Enqueued("Ditambahkan ke antrean")
                            )
                        }
                    }
                }
            } finally {
                _uiState.update { it.copy(isEnqueueing = false) }
            }
        }
    }
}
