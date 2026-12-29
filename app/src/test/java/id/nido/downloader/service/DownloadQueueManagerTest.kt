package id.nido.downloader.service

import id.nido.downloader.core.engine.EngineDownloadParams
import id.nido.downloader.core.engine.EngineDownloadResult
import id.nido.downloader.core.engine.EngineProgress
import id.nido.downloader.core.engine.MediaEngine
import id.nido.downloader.core.logging.DebugLogStore
import id.nido.downloader.core.model.DownloadPreset
import id.nido.downloader.core.model.MediaPreview
import id.nido.downloader.core.model.Platform
import id.nido.downloader.core.model.QueueStatus
import id.nido.downloader.core.storage.MediaOutputPublisher
import id.nido.downloader.core.storage.PublishedMedia
import id.nido.downloader.data.local.DownloadHistoryEntity
import id.nido.downloader.data.local.DownloadQueueEntity
import id.nido.downloader.data.local.HistoryDao
import id.nido.downloader.data.local.QueueDao
import id.nido.downloader.data.prefs.UserPreferences
import java.io.File
import java.util.concurrent.atomic.AtomicInteger
import kotlin.math.max
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class DownloadQueueManagerTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun `failure of one item does not stop remaining queue`() = runBlocking {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        try {
            val queueDao = FakeQueueDao()
            val historyDao = FakeHistoryDao()
            val stagingRoot = tempFolder.newFolder("staging1")
            val engine = FakeMediaEngine { params ->
                if (params.url.contains("fail")) {
                    EngineDownloadResult.Error("ERROR: Private video")
                } else {
                    val out = File(params.outputDir, "ok.mp4").apply { writeText("video") }
                    EngineDownloadResult.Success(out)
                }
            }
            val manager = DownloadQueueManager(
                scope = scope,
                queueDao = queueDao,
                historyDao = historyDao,
                mediaEngine = engine,
                outputPublisher = FakeOutputPublisher(),
                logStore = DebugLogStore(tempFolder.newFile("log1.txt")),
                stagingRootDir = stagingRoot,
                cookiesFileProvider = { null },
                preferencesProvider = { UserPreferences(maxConcurrentDownloads = 1) },
                progressThrottleMs = 0L
            )

            manager.enqueueBatchUrls(
                urls = listOf("https://youtu.be/fail1", "https://youtu.be/ok2"),
                preset = DownloadPreset.BEST_VIDEO
            )

            waitUntil { queueDao.snapshot().count { it.status == QueueStatus.FAILED.name || it.status == QueueStatus.COMPLETED.name } == 2 }

            val statuses = queueDao.snapshot().associate { it.url to it.status }
            assertEquals(QueueStatus.FAILED.name, statuses["https://youtu.be/fail1"])
            assertEquals(QueueStatus.COMPLETED.name, statuses["https://youtu.be/ok2"])
            assertEquals(2, historyDao.snapshot().size)
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun `respects sequential default concurrency of 1`() = runBlocking {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        try {
            val queueDao = FakeQueueDao()
            val historyDao = FakeHistoryDao()
            val active = AtomicInteger(0)
            val maxObserved = AtomicInteger(0)
            val engine = FakeMediaEngine { params ->
                val now = active.incrementAndGet()
                maxObserved.updateAndGet { prev -> max(prev, now) }
                delay(60)
                active.decrementAndGet()
                val out = File(params.outputDir, "done.mp4").apply { writeText("data") }
                EngineDownloadResult.Success(out)
            }
            val manager = DownloadQueueManager(
                scope = scope,
                queueDao = queueDao,
                historyDao = historyDao,
                mediaEngine = engine,
                outputPublisher = FakeOutputPublisher(),
                logStore = DebugLogStore(tempFolder.newFile("log2.txt")),
                stagingRootDir = tempFolder.newFolder("staging2"),
                cookiesFileProvider = { null },
                preferencesProvider = { UserPreferences(maxConcurrentDownloads = 1) },
                progressThrottleMs = 0L
            )

            manager.enqueueBatchUrls(
                urls = listOf("https://youtu.be/a", "https://youtu.be/b", "https://youtu.be/c"),
                preset = DownloadPreset.BEST_VIDEO
            )

            waitUntil { queueDao.snapshot().count { it.status == QueueStatus.COMPLETED.name } == 3 }
            assertEquals(1, maxObserved.get())
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun `cancel cleans up partial staging directory`() = runBlocking {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        try {
            val queueDao = FakeQueueDao()
            val historyDao = FakeHistoryDao()
            val stagingRoot = tempFolder.newFolder("staging3")
            val engine = FakeMediaEngine { params ->
                File(params.outputDir, "video.mp4.part").writeText("partial")
                delay(5_000)
                EngineDownloadResult.Stopped
            }
            val manager = DownloadQueueManager(
                scope = scope,
                queueDao = queueDao,
                historyDao = historyDao,
                mediaEngine = engine,
                outputPublisher = FakeOutputPublisher(),
                logStore = DebugLogStore(tempFolder.newFile("log3.txt")),
                stagingRootDir = stagingRoot,
                cookiesFileProvider = { null },
                preferencesProvider = { UserPreferences(maxConcurrentDownloads = 1) },
                progressThrottleMs = 0L
            )

            manager.enqueueBatchUrls(listOf("https://youtu.be/slow"), DownloadPreset.BEST_VIDEO)
            waitUntil { queueDao.snapshot().any { it.status == QueueStatus.RUNNING.name } }
            val task = queueDao.snapshot().first()
            val taskDir = File(task.stagingDirPath)
            val partFile = File(taskDir, "video.mp4.part")
            waitUntil { partFile.exists() }
            assertTrue(taskDir.exists())

            manager.cancel(task.id)
            assertEquals(QueueStatus.CANCELLED.name, queueDao.getById(task.id)?.status)
            assertFalse(taskDir.exists())
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun `clip range scales estimate persists to history and survives redownload`() = runBlocking {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        try {
            val queueDao = FakeQueueDao()
            val historyDao = FakeHistoryDao()
            val receivedClips = mutableListOf<id.nido.downloader.core.model.ClipRange?>()
            val engine = FakeMediaEngine { params ->
                receivedClips += params.advancedOptions.clipRange
                val out = File(params.outputDir, "clip.mp4").apply { writeText("video") }
                EngineDownloadResult.Success(out)
            }
            val manager = DownloadQueueManager(
                scope = scope,
                queueDao = queueDao,
                historyDao = historyDao,
                mediaEngine = engine,
                outputPublisher = FakeOutputPublisher(),
                logStore = DebugLogStore(tempFolder.newFile("log4.txt")),
                stagingRootDir = tempFolder.newFolder("staging4"),
                cookiesFileProvider = { null },
                preferencesProvider = { UserPreferences(maxConcurrentDownloads = 1) },
                progressThrottleMs = 0L
            )

            val clip = id.nido.downloader.core.model.ClipRange(300L, 600L)
            val preview = MediaPreview(
                url = "https://youtu.be/longvideo",
                title = "Long Video",
                uploader = "Channel",
                platform = Platform.YOUTUBE,
                thumbnailUrl = null,
                durationSeconds = 1200L,
                estimatedSizeByPreset = mapOf(DownloadPreset.BEST_VIDEO to 200_000_000L)
            )
            val queued = manager.enqueueFromPreview(
                preview = preview,
                preset = DownloadPreset.BEST_VIDEO,
                advancedOptions = id.nido.downloader.core.model.AdvancedOptions(clipRange = clip)
            )
            assertEquals(50_000_000L, queued.estimatedSizeBytes)

            waitUntil { historyDao.snapshot().size == 1 }
            val history = historyDao.snapshot().first()
            assertEquals(300L, history.durationSeconds)
            assertEquals(clip, id.nido.downloader.core.model.AdvancedOptions.decodeClipRange(history.advancedOptionsJson))

            manager.enqueueRedownload(history)
            waitUntil { receivedClips.size == 2 }
            assertEquals(listOf(clip, clip), receivedClips)
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun `batch enqueue clears clip range for multi-url batches`() = runBlocking {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        try {
            val queueDao = FakeQueueDao()
            val historyDao = FakeHistoryDao()
            val engine = FakeMediaEngine { params ->
                val out = File(params.outputDir, "ok.mp4").apply { writeText("video") }
                EngineDownloadResult.Success(out)
            }
            val manager = DownloadQueueManager(
                scope = scope,
                queueDao = queueDao,
                historyDao = historyDao,
                mediaEngine = engine,
                outputPublisher = FakeOutputPublisher(),
                logStore = DebugLogStore(tempFolder.newFile("log5.txt")),
                stagingRootDir = tempFolder.newFolder("staging5"),
                cookiesFileProvider = { null },
                preferencesProvider = { UserPreferences(maxConcurrentDownloads = 1) },
                progressThrottleMs = 0L
            )

            manager.enqueueBatchUrls(
                urls = listOf("https://youtu.be/one", "https://youtu.be/two"),
                preset = DownloadPreset.BEST_VIDEO,
                advancedOptions = id.nido.downloader.core.model.AdvancedOptions(
                    clipRange = id.nido.downloader.core.model.ClipRange(60L, 120L)
                )
            )

            val items = queueDao.snapshot()
            assertEquals(2, items.size)
            items.forEach { item ->
                assertEquals(null, id.nido.downloader.core.model.AdvancedOptions.decodeClipRange(item.advancedOptionsJson))
            }
        } finally {
            scope.cancel()
        }
    }

    private suspend fun waitUntil(timeoutMs: Long = 3_000L, predicate: () -> Boolean) {
        val start = System.currentTimeMillis()
        while (!predicate()) {
            if (System.currentTimeMillis() - start > timeoutMs) {
                throw AssertionError("Timed out waiting for queue state")
            }
            delay(15)
        }
    }

    private class FakeMediaEngine(
        private val downloadHandler: suspend (EngineDownloadParams) -> EngineDownloadResult
    ) : MediaEngine {
        override suspend fun initialize(): Result<Unit> = Result.success(Unit)
        override suspend fun fetchMetadata(url: String, cookiesFile: File?): Result<MediaPreview> =
            Result.failure(UnsupportedOperationException())
        override suspend fun download(
            params: EngineDownloadParams,
            onProgress: (EngineProgress) -> Unit
        ): EngineDownloadResult {
            onProgress(EngineProgress(50f, "2.0MiB/s", 5))
            return downloadHandler(params)
        }
        override fun stopProcess(taskId: String): Boolean = true
        override suspend fun updateEngine(): Result<String> = Result.success("2026.12.28")
        override suspend fun getVersion(): String = "2026.12.28"
    }

    private class FakeOutputPublisher : MediaOutputPublisher {
        override fun publish(
            stagingFile: File,
            platform: Platform,
            prefs: UserPreferences,
            stagingRootDir: File?
        ): Result<PublishedMedia> = Result.success(
            PublishedMedia(
                uriString = "content://downloads/nido/${stagingFile.name}",
                displayPath = "Download/Nido",
                mimeType = "video/mp4",
                fileSizeBytes = stagingFile.length()
            )
        )
        override fun deleteOutput(uriString: String): Boolean = true
    }

    private class FakeQueueDao : QueueDao {
        private val state = MutableStateFlow<List<DownloadQueueEntity>>(emptyList())
        fun snapshot(): List<DownloadQueueEntity> = state.value

        override fun observeAll(): Flow<List<DownloadQueueEntity>> = state
        override suspend fun getByStatus(status: String): List<DownloadQueueEntity> =
            state.value.filter { it.status == status }.sortedBy { it.sortOrder }
        override suspend fun getActiveOrQueued(): List<DownloadQueueEntity> =
            state.value.filter { it.status == "QUEUED" || it.status == "RUNNING" }
        override suspend fun getById(id: String): DownloadQueueEntity? =
            state.value.firstOrNull { it.id == id }
        override suspend fun upsert(item: DownloadQueueEntity) {
            state.value = state.value.filterNot { it.id == item.id } + item
        }
        override suspend fun upsertAll(items: List<DownloadQueueEntity>) {
            val ids = items.map { it.id }.toSet()
            state.value = state.value.filterNot { it.id in ids } + items
        }
        override suspend fun updateStatus(id: String, status: String, updatedAt: Long) {
            state.value = state.value.map { if (it.id == id) it.copy(status = status, updatedAtEpochMs = updatedAt) else it }
        }
        override suspend fun updateProgress(id: String, progressPercent: Float, speedText: String, etaSeconds: Long, updatedAt: Long) {
            state.value = state.value.map {
                if (it.id == id) it.copy(progressPercent = progressPercent, speedText = speedText, etaSeconds = etaSeconds, updatedAtEpochMs = updatedAt)
                else it
            }
        }
        override suspend fun markCompleted(id: String, outputUri: String, outputDisplayPath: String, updatedAt: Long) {
            state.value = state.value.map {
                if (it.id == id) it.copy(status = "COMPLETED", progressPercent = 100f, outputUri = outputUri, outputDisplayPath = outputDisplayPath, updatedAtEpochMs = updatedAt)
                else it
            }
        }
        override suspend fun markFailed(id: String, errorTitle: String, errorMessage: String, errorAction: String, errorDetail: String, updatedAt: Long) {
            state.value = state.value.map {
                if (it.id == id) it.copy(status = "FAILED", errorTitle = errorTitle, errorMessage = errorMessage, errorAction = errorAction, errorDetail = errorDetail, updatedAtEpochMs = updatedAt)
                else it
            }
        }
        override suspend fun resetToQueued(id: String, updatedAt: Long) {
            state.value = state.value.map {
                if (it.id == id) it.copy(status = "QUEUED", updatedAtEpochMs = updatedAt) else it
            }
        }
        override suspend fun requeueInterrupted(updatedAt: Long) {
            state.value = state.value.map {
                if (it.status == "RUNNING") it.copy(status = "QUEUED", updatedAtEpochMs = updatedAt) else it
            }
        }
        override suspend fun deleteById(id: String) {
            state.value = state.value.filterNot { it.id == id }
        }
        override suspend fun clearFinished() {
            state.value = state.value.filterNot { it.status == "COMPLETED" || it.status == "CANCELLED" }
        }
        override fun observePendingCount(): Flow<Int> =
            state.map { list -> list.count { it.status == "QUEUED" || it.status == "RUNNING" } }
    }

    private class FakeHistoryDao : HistoryDao {
        private val state = MutableStateFlow<List<DownloadHistoryEntity>>(emptyList())
        fun snapshot(): List<DownloadHistoryEntity> = state.value
        override fun observeAll(): Flow<List<DownloadHistoryEntity>> = state
        override fun search(query: String): Flow<List<DownloadHistoryEntity>> =
            state.map { list -> list.filter { it.title.contains(query, ignoreCase = true) } }
        override suspend fun insert(item: DownloadHistoryEntity) {
            state.value = state.value + item
        }
        override suspend fun deleteById(id: String) {
            state.value = state.value.filterNot { it.id == id }
        }
        override suspend fun deleteAll() {
            state.value = emptyList()
        }
    }
}
