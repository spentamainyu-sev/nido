package id.nido.downloader.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import id.nido.downloader.core.engine.MediaEngine
import id.nido.downloader.core.error.IndonesianErrorMapper
import id.nido.downloader.core.logging.DebugLogStore
import id.nido.downloader.core.model.DownloadPreset
import id.nido.downloader.data.prefs.UserPreferences
import id.nido.downloader.data.prefs.UserPreferencesRepository
import id.nido.downloader.ui.theme.NidoThemePreference
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SettingsViewModel(
    private val preferencesRepository: UserPreferencesRepository,
    private val mediaEngine: MediaEngine,
    private val logStore: DebugLogStore
) : ViewModel() {

    val preferences: StateFlow<UserPreferences> = preferencesRepository.preferences
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = UserPreferences()
        )

    val logs: StateFlow<String> = logStore.recentLogs

    private val _isUpdatingEngine = MutableStateFlow(false)
    val isUpdatingEngine: StateFlow<Boolean> = _isUpdatingEngine

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 16)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    fun setDefaultPreset(preset: DownloadPreset) {
        viewModelScope.launch { preferencesRepository.setDefaultPreset(preset) }
    }

    fun setMaxConcurrentDownloads(count: Int) {
        viewModelScope.launch { preferencesRepository.setMaxConcurrentDownloads(count) }
    }

    fun setCustomOutputFolder(uriString: String?, displayName: String?) {
        viewModelScope.launch {
            preferencesRepository.setCustomOutputFolder(uriString, displayName)
            _messages.tryEmit(
                if (uriString.isNullOrBlank()) "Folder dikembalikan ke Download/Nido"
                else "Folder penyimpanan diperbarui"
            )
        }
    }

    fun setUsePlatformSubfolders(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setUsePlatformSubfolders(enabled) }
    }

    fun setUseDynamicColor(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setUseDynamicColor(enabled) }
    }

    fun setThemePreference(preference: NidoThemePreference) {
        viewModelScope.launch { preferencesRepository.setThemePreference(preference) }
    }

    fun updateEngine() {
        if (_isUpdatingEngine.value) return
        viewModelScope.launch {
            _isUpdatingEngine.value = true
            try {
                mediaEngine.updateEngine()
                    .onSuccess { newVersion ->
                        preferencesRepository.setEngineVersion(newVersion)
                        _messages.tryEmit("Engine berhasil diperbarui ke versi $newVersion")
                    }
                    .onFailure { err ->
                        val mapped = IndonesianErrorMapper.map(err.message, "Gagal memperbarui engine")
                        _messages.tryEmit("${mapped.title}. Engine lama tetap dipakai.")
                    }
            } finally {
                _isUpdatingEngine.value = false
            }
        }
    }

    fun clearLogs() {
        logStore.clear()
        _messages.tryEmit("Log dibersihkan.")
    }
}
