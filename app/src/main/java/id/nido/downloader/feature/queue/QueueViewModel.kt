package id.nido.downloader.feature.queue

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import id.nido.downloader.data.local.DownloadQueueEntity
import id.nido.downloader.service.DownloadQueueManager
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class QueueViewModel(
    private val queueManager: DownloadQueueManager
) : ViewModel() {

    val items: StateFlow<List<DownloadQueueEntity>> = queueManager.queueItems
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    fun pause(taskId: String) {
        viewModelScope.launch { queueManager.pause(taskId) }
    }

    fun resume(taskId: String) {
        viewModelScope.launch { queueManager.resume(taskId) }
    }

    fun cancel(taskId: String) {
        viewModelScope.launch { queueManager.cancel(taskId) }
    }

    fun retry(taskId: String) {
        viewModelScope.launch { queueManager.retry(taskId) }
    }

    fun remove(taskId: String) {
        viewModelScope.launch { queueManager.remove(taskId) }
    }

    fun clearFinished() {
        viewModelScope.launch { queueManager.clearFinished() }
    }
}
