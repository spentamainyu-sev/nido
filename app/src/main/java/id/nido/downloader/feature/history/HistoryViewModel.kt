package id.nido.downloader.feature.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import id.nido.downloader.core.storage.MediaOutputPublisher
import id.nido.downloader.data.local.DownloadHistoryEntity
import id.nido.downloader.data.local.HistoryDao
import id.nido.downloader.service.DownloadQueueManager
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class HistoryViewModel(
    private val historyDao: HistoryDao,
    private val queueManager: DownloadQueueManager,
    private val outputPublisher: MediaOutputPublisher
) : ViewModel() {

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 16)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    val items: StateFlow<List<DownloadHistoryEntity>> = _searchQuery
        .flatMapLatest { query ->
            val trimmed = query.trim()
            if (trimmed.isBlank()) historyDao.observeAll() else historyDao.search(trimmed)
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    fun onSearchQueryChanged(query: String) {
        _searchQuery.value = query
    }

    fun redownload(item: DownloadHistoryEntity) {
        viewModelScope.launch {
            val queued = queueManager.enqueueRedownload(item)
            if (queued != null) {
                _messages.tryEmit("Ditambahkan lagi ke antrean")
            } else {
                _messages.tryEmit("Link riwayat ini tidak valid untuk diunduh ulang.")
            }
        }
    }

    fun deleteHistoryItem(item: DownloadHistoryEntity, alsoDeleteFile: Boolean) {
        viewModelScope.launch {
            if (alsoDeleteFile && !item.outputUri.isNullOrBlank()) {
                val deleted = outputPublisher.deleteOutput(item.outputUri)
                if (!deleted) {
                    _messages.tryEmit("Riwayat dihapus, tapi file tidak ditemukan atau sudah dipindah.")
                } else {
                    _messages.tryEmit("Riwayat dan file dihapus.")
                }
            } else {
                _messages.tryEmit("Dihapus dari riwayat.")
            }
            historyDao.deleteById(item.id)
        }
    }
}
