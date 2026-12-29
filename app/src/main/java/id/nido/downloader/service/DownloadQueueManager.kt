package id.nido.downloader.service

import id.nido.downloader.core.engine.EngineDownloadParams
import id.nido.downloader.core.engine.EngineDownloadResult
import id.nido.downloader.core.engine.MediaEngine
import id.nido.downloader.core.error.IndonesianErrorMapper
import id.nido.downloader.core.logging.DebugLogStore
import id.nido.downloader.core.model.AdvancedOptions
import id.nido.downloader.core.model.DownloadPreset
import id.nido.downloader.core.model.HistoryStatus
import id.nido.downloader.core.model.MediaPreview
import id.nido.downloader.core.model.Platform
import id.nido.downloader.core.model.QueueStatus
import id.nido.downloader.core.storage.MediaOutputPublisher
import id.nido.downloader.core.util.Formatters
import id.nido.downloader.core.util.PlatformDetector
import id.nido.downloader.core.util.UrlValidator
import id.nido.downloader.data.local.DownloadHistoryEntity
import id.nido.downloader.data.local.DownloadQueueEntity
import id.nido.downloader.data.local.HistoryDao
import id.nido.downloader.data.local.QueueDao
import id.nido.downloader.data.prefs.UserPreferences
import java.io.File
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

sealed interface QueueEvent {
    data class Completed(val title: String, val outputUri: String, val displayPath: String, val mimeType: String) : QueueEvent
    data class Failed(val title: String, val errorTitle: String, val errorMessage: String) : QueueEvent
    data object Idle : QueueEvent
}

class DownloadQueueManager(
    private val scope: CoroutineScope,
    private val queueDao: QueueDao,
    private val historyDao: HistoryDao,
    private val mediaEngine: MediaEngine,
    private val outputPublisher: MediaOutputPublisher,
    private val logStore: DebugLogStore,
    private val stagingRootDir: File,
    private val cookiesFileProvider: () -> File?,
    private val preferencesProvider: suspend () -> UserPreferences,
    private val progressThrottleMs: Long = 250L
) {
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    private val coordinatorMutex = Mutex()
    private val runningJobs = ConcurrentHashMap<String, Job>()
    private val pauseRequests = ConcurrentHashMap.newKeySet<String>()
    private val cancelRequests = ConcurrentHashMap.newKeySet<String>()

    private val _events = MutableSharedFlow<QueueEvent>(extraBufferCapacity = 32)
    val events: SharedFlow<QueueEvent> = _events.asSharedFlow()

    val queueItems = queueDao.observeAll()
    val pendingCount = queueDao.observePendingCount()

    suspend fun enqueueFromPreview(
        preview: MediaPreview,
        preset: DownloadPreset,
        advancedOptions: AdvancedOptions = AdvancedOptions()
    ): DownloadQueueEntity {
        val id = UUID.randomUUID().toString()
        val stagingDir = File(stagingRootDir, id)
        val now = System.currentTimeMillis()
        val normalizedClip = advancedOptions.clipRange?.takeIf { it.isValid(preview.durationSeconds) }
        val normalizedAdvanced = advancedOptions.copy(clipRange = normalizedClip)
        val estimatedSize = Formatters.estimateClippedSizeBytes(
            fullSizeBytes = preview.estimatedSizeByPreset[preset],
            totalDurationSeconds = preview.durationSeconds,
            clipRange = normalizedClip
        )
        val entity = DownloadQueueEntity(
            id = id,
            url = preview.url,
            platform = preview.platform.name,
            title = preview.title,
            uploader = preview.uploader,
            thumbnailUrl = preview.thumbnailUrl,
            durationSeconds = preview.durationSeconds,
            preset = preset.name,
            estimatedSizeBytes = estimatedSize,
            advancedOptionsJson = json.encodeToString(normalizedAdvanced),
            status = QueueStatus.QUEUED.name,
            stagingDirPath = stagingDir.absolutePath,
            createdAtEpochMs = now,
            updatedAtEpochMs = now,
            sortOrder = now
        )
        queueDao.upsert(entity)
        triggerProcessing()
        return entity
    }

    suspend fun enqueueBatchUrls(
        urls: List<String>,
        preset: DownloadPreset,
        advancedOptions: AdvancedOptions = AdvancedOptions()
    ): Int {
        val validUrls = urls.map { it.trim() }.filter { UrlValidator.isValidHttpUrl(it) }.distinct()
        if (validUrls.isEmpty()) return 0
        val effectiveAdvanced = if (validUrls.size > 1) {
            advancedOptions.copy(clipRange = null)
        } else {
            advancedOptions.copy(clipRange = advancedOptions.clipRange?.takeIf { it.isValid() })
        }
        val now = System.currentTimeMillis()
        val entities = validUrls.mapIndexed { index, url ->
            val id = UUID.randomUUID().toString()
            val platform = PlatformDetector.detect(url)
            val stagingDir = File(stagingRootDir, id)
            DownloadQueueEntity(
                id = id,
                url = url,
                platform = platform.name,
                title = "${platform.displayName} • ${UrlValidator.extractHostDisplay(url)}",
                uploader = platform.displayName,
                preset = preset.name,
                advancedOptionsJson = json.encodeToString(effectiveAdvanced),
                status = QueueStatus.QUEUED.name,
                stagingDirPath = stagingDir.absolutePath,
                createdAtEpochMs = now + index,
                updatedAtEpochMs = now + index,
                sortOrder = now + index
            )
        }
        queueDao.upsertAll(entities)
        triggerProcessing()
        return entities.size
    }

    suspend fun enqueueRedownload(historyItem: DownloadHistoryEntity): DownloadQueueEntity? {
        if (!UrlValidator.isValidHttpUrl(historyItem.url)) {
            logStore.log("QUEUE", "Skipped invalid redownload URL for history id=${historyItem.id}")
            return null
        }
        val id = UUID.randomUUID().toString()
        val now = System.currentTimeMillis()
        val stagingDir = File(stagingRootDir, id)
        val entity = DownloadQueueEntity(
            id = id,
            url = historyItem.url,
            platform = historyItem.platform,
            title = historyItem.title,
            uploader = historyItem.uploader,
            thumbnailUrl = historyItem.thumbnailUrl?.takeIf { UrlValidator.isSafeThumbnailUrl(it) },
            durationSeconds = historyItem.durationSeconds,
            preset = historyItem.preset,
            estimatedSizeBytes = historyItem.fileSizeBytes,
            advancedOptionsJson = historyItem.advancedOptionsJson.ifBlank { "{}" },
            status = QueueStatus.QUEUED.name,
            stagingDirPath = stagingDir.absolutePath,
            createdAtEpochMs = now,
            updatedAtEpochMs = now,
            sortOrder = now
        )
        queueDao.upsert(entity)
        triggerProcessing()
        return entity
    }

    suspend fun recoverInterruptedTasks() {
        queueDao.requeueInterrupted()
        triggerProcessing()
    }

    suspend fun pause(taskId: String) {
        pauseRequests.add(taskId)
        queueDao.updateStatus(taskId, QueueStatus.PAUSED.name)
        mediaEngine.stopProcess(taskId)
    }

    suspend fun resume(taskId: String) {
        pauseRequests.remove(taskId)
        cancelRequests.remove(taskId)
        queueDao.resetToQueued(taskId)
        triggerProcessing()
    }

    suspend fun cancel(taskId: String) {
        cancelRequests.add(taskId)
        pauseRequests.remove(taskId)
        val existing = queueDao.getById(taskId)
        mediaEngine.stopProcess(taskId)
        runningJobs[taskId]?.cancel()
        queueDao.updateStatus(taskId, QueueStatus.CANCELLED.name)
        cleanStagingDir(existing?.stagingDirPath, taskId)
        triggerProcessing()
    }

    suspend fun retry(taskId: String) {
        pauseRequests.remove(taskId)
        cancelRequests.remove(taskId)
        queueDao.resetToQueued(taskId)
        triggerProcessing()
    }

    suspend fun remove(taskId: String) {
        val existing = queueDao.getById(taskId)
        if (existing?.status == QueueStatus.RUNNING.name) {
            cancel(taskId)
        }
        cleanStagingDir(existing?.stagingDirPath, taskId)
        queueDao.deleteById(taskId)
    }

    suspend fun clearFinished() {
        queueDao.clearFinished()
    }

    fun hasActiveWork(): Boolean = runningJobs.isNotEmpty()

    suspend fun triggerProcessing() {
        coordinatorMutex.withLock {
            val prefs = preferencesProvider()
            val maxConcurrent = prefs.maxConcurrentDownloads.coerceIn(1, 3)
            val availableSlots = maxConcurrent - runningJobs.size
            if (availableSlots <= 0) return

            val queued = queueDao.getByStatus(QueueStatus.QUEUED.name)
                .filterNot { runningJobs.containsKey(it.id) }
                .take(availableSlots)

            if (queued.isEmpty()) {
                if (runningJobs.isEmpty()) {
                    _events.tryEmit(QueueEvent.Idle)
                }
                return
            }

            queued.forEach { item ->
                queueDao.updateStatus(item.id, QueueStatus.RUNNING.name)
                val job = scope.launch {
                    try {
                        executeTask(item, prefs)
                    } finally {
                        runningJobs.remove(item.id)
                        triggerProcessing()
                    }
                }
                runningJobs[item.id] = job
            }
        }
    }

    private suspend fun executeTask(item: DownloadQueueEntity, prefs: UserPreferences) {
        val stagingDir = File(item.stagingDirPath.ifBlank { File(stagingRootDir, item.id).absolutePath })
        stagingDir.mkdirs()

        val preset = runCatching { DownloadPreset.valueOf(item.preset) }.getOrDefault(DownloadPreset.BEST_VIDEO)
        val platform = runCatching { Platform.valueOf(item.platform) }.getOrDefault(PlatformDetector.detect(item.url))
        val advanced = runCatching {
            json.decodeFromString<AdvancedOptions>(item.advancedOptionsJson)
        }.getOrDefault(AdvancedOptions())

        var lastProgressWriteMs = 0L
        val result = mediaEngine.download(
            params = EngineDownloadParams(
                taskId = item.id,
                url = item.url,
                platform = platform,
                preset = preset,
                advancedOptions = advanced,
                outputDir = stagingDir,
                cookiesFile = cookiesFileProvider()
            ),
            onProgress = { progress ->
                val now = System.currentTimeMillis()
                if (now - lastProgressWriteMs >= progressThrottleMs || progress.percent >= 99.9f) {
                    lastProgressWriteMs = now
                    scope.launch {
                        if (!pauseRequests.contains(item.id) && !cancelRequests.contains(item.id)) {
                            queueDao.updateProgress(
                                id = item.id,
                                progressPercent = progress.percent,
                                speedText = progress.speedText,
                                etaSeconds = progress.etaSeconds,
                                updatedAt = now
                            )
                        }
                    }
                }
            }
        )

        when {
            cancelRequests.remove(item.id) -> {
                queueDao.updateStatus(item.id, QueueStatus.CANCELLED.name)
                cleanStagingDir(stagingDir.absolutePath, item.id)
            }

            pauseRequests.remove(item.id) -> {
                // Keep stagingDir and .part files so --continue resumes later.
                queueDao.updateStatus(item.id, QueueStatus.PAUSED.name)
            }

            result is EngineDownloadResult.Stopped -> {
                queueDao.updateStatus(item.id, QueueStatus.PAUSED.name)
            }

            result is EngineDownloadResult.Success -> {
                val latestPrefs = preferencesProvider()
                val publishedResult = outputPublisher.publish(
                    stagingFile = result.outputFile,
                    platform = platform,
                    prefs = latestPrefs,
                    stagingRootDir = stagingRootDir
                )
                publishedResult.onSuccess { published ->
                    queueDao.markCompleted(
                        id = item.id,
                        outputUri = published.uriString,
                        outputDisplayPath = published.displayPath
                    )
                    val activeClip = advanced.clipRange?.takeIf { it.isValid() }
                    historyDao.insert(
                        DownloadHistoryEntity(
                            id = UUID.randomUUID().toString(),
                            queueItemId = item.id,
                            url = item.url,
                            platform = platform.name,
                            title = item.title,
                            uploader = item.uploader,
                            thumbnailUrl = item.thumbnailUrl?.takeIf { UrlValidator.isSafeThumbnailUrl(it) },
                            durationSeconds = activeClip?.durationSeconds ?: item.durationSeconds,
                            preset = preset.name,
                            status = HistoryStatus.COMPLETED.name,
                            fileSizeBytes = published.fileSizeBytes,
                            mimeType = published.mimeType,
                            outputUri = published.uriString,
                            outputDisplayPath = published.displayPath,
                            advancedOptionsJson = item.advancedOptionsJson,
                            createdAtEpochMs = System.currentTimeMillis()
                        )
                    )
                    cleanStagingDir(stagingDir.absolutePath, item.id)
                    _events.tryEmit(
                        QueueEvent.Completed(
                            title = item.title,
                            outputUri = published.uriString,
                            displayPath = published.displayPath,
                            mimeType = published.mimeType
                        )
                    )
                }.onFailure { err ->
                    val mapped = IndonesianErrorMapper.map(err.message, "Gagal menyimpan file")
                    recordFailure(item, platform, preset, mapped.title, mapped.message, mapped.suggestedAction.name, mapped.technicalDetail)
                    cleanStagingDir(stagingDir.absolutePath, item.id)
                }
            }

            result is EngineDownloadResult.Error -> {
                val mapped = IndonesianErrorMapper.map(result.rawMessage)
                logStore.log("QUEUE", "Task failed id=${item.id} err=${mapped.title} detail=${mapped.technicalDetail}")
                recordFailure(
                    item = item,
                    platform = platform,
                    preset = preset,
                    errorTitle = mapped.title,
                    errorMessage = mapped.message,
                    errorAction = mapped.suggestedAction.name,
                    technicalDetail = mapped.technicalDetail
                )
            }
        }
    }

    private suspend fun recordFailure(
        item: DownloadQueueEntity,
        platform: Platform,
        preset: DownloadPreset,
        errorTitle: String,
        errorMessage: String,
        errorAction: String,
        technicalDetail: String
    ) {
        queueDao.markFailed(
            id = item.id,
            errorTitle = errorTitle,
            errorMessage = errorMessage,
            errorAction = errorAction,
            errorDetail = technicalDetail
        )
        val activeClip = runCatching {
            json.decodeFromString<AdvancedOptions>(item.advancedOptionsJson).clipRange?.takeIf { it.isValid() }
        }.getOrNull()
        historyDao.insert(
            DownloadHistoryEntity(
                id = UUID.randomUUID().toString(),
                queueItemId = item.id,
                url = item.url,
                platform = platform.name,
                title = item.title,
                uploader = item.uploader,
                thumbnailUrl = item.thumbnailUrl?.takeIf { UrlValidator.isSafeThumbnailUrl(it) },
                durationSeconds = activeClip?.durationSeconds ?: item.durationSeconds,
                preset = preset.name,
                status = HistoryStatus.FAILED.name,
                errorTitle = errorTitle,
                errorMessage = errorMessage,
                errorDetail = technicalDetail,
                advancedOptionsJson = item.advancedOptionsJson,
                createdAtEpochMs = System.currentTimeMillis()
            )
        )
        _events.tryEmit(QueueEvent.Failed(item.title, errorTitle, errorMessage))
    }

    private fun cleanStagingDir(stagingDirPath: String?, taskId: String) {
        runCatching {
            val rootCanonical = stagingRootDir.canonicalPath + File.separator
            val dir = File(stagingDirPath?.takeIf { it.isNotBlank() } ?: File(stagingRootDir, taskId).absolutePath)
            if (dir.canonicalPath.startsWith(rootCanonical) && dir.exists()) {
                dir.deleteRecursively()
            }
        }
    }
}
