package id.nido.downloader.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import id.nido.downloader.core.model.DownloadPreset
import id.nido.downloader.core.model.ErrorAction
import id.nido.downloader.core.model.HistoryStatus
import id.nido.downloader.core.model.Platform
import id.nido.downloader.core.model.QueueStatus

@Entity(
    tableName = "download_queue",
    indices = [
        Index(value = ["status", "sortOrder"]),
        Index(value = ["createdAtEpochMs"])
    ]
)
data class DownloadQueueEntity(
    @PrimaryKey val id: String,
    val url: String,
    val platform: String = Platform.OTHER.name,
    val title: String,
    val uploader: String = "",
    val thumbnailUrl: String? = null,
    val durationSeconds: Long = 0L,
    val preset: String = DownloadPreset.BEST_VIDEO.name,
    val estimatedSizeBytes: Long? = null,
    val advancedOptionsJson: String = "{}",
    val status: String = QueueStatus.QUEUED.name,
    val progressPercent: Float = 0f,
    val speedText: String = "",
    val etaSeconds: Long = 0L,
    val errorTitle: String? = null,
    val errorMessage: String? = null,
    val errorAction: String = ErrorAction.NONE.name,
    val errorDetail: String? = null,
    val stagingDirPath: String = "",
    val outputUri: String? = null,
    val outputDisplayPath: String? = null,
    val createdAtEpochMs: Long = System.currentTimeMillis(),
    val updatedAtEpochMs: Long = System.currentTimeMillis(),
    val sortOrder: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "download_history",
    indices = [
        Index(value = ["createdAtEpochMs"]),
        Index(value = ["platform"]),
        Index(value = ["title"])
    ]
)
data class DownloadHistoryEntity(
    @PrimaryKey val id: String,
    val queueItemId: String? = null,
    val url: String,
    val platform: String = Platform.OTHER.name,
    val title: String,
    val uploader: String = "",
    val thumbnailUrl: String? = null,
    val durationSeconds: Long = 0L,
    val preset: String = DownloadPreset.BEST_VIDEO.name,
    val status: String = HistoryStatus.COMPLETED.name,
    val fileSizeBytes: Long? = null,
    val mimeType: String? = null,
    val outputUri: String? = null,
    val outputDisplayPath: String? = null,
    val errorTitle: String? = null,
    val errorMessage: String? = null,
    val errorDetail: String? = null,
    val advancedOptionsJson: String = "{}",
    val createdAtEpochMs: Long = System.currentTimeMillis()
)
