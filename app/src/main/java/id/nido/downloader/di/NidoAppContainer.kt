package id.nido.downloader.di

import android.content.Context
import id.nido.downloader.core.engine.MediaEngine
import id.nido.downloader.core.engine.YoutubeDlAndroidEngine
import id.nido.downloader.core.logging.DebugLogStore
import id.nido.downloader.core.storage.AndroidMediaOutputPublisher
import id.nido.downloader.core.storage.CookiesStore
import id.nido.downloader.core.storage.MediaOutputPublisher
import id.nido.downloader.data.local.NidoDatabase
import id.nido.downloader.data.prefs.UserPreferencesRepository
import id.nido.downloader.service.DownloadQueueManager
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first

class NidoAppContainer(context: Context) {
    private val appContext = context.applicationContext
    val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    val database: NidoDatabase = NidoDatabase.create(appContext)
    val preferencesRepository = UserPreferencesRepository(appContext)
    val logStore = DebugLogStore(File(File(appContext.filesDir, "logs"), "nido_debug.log"))
    val cookiesStore = CookiesStore(appContext)
    val outputPublisher: MediaOutputPublisher = AndroidMediaOutputPublisher(appContext)
    val mediaEngine: MediaEngine = YoutubeDlAndroidEngine(appContext, logStore)

    private val stagingRootDir: File
        get() = File(appContext.noBackupFilesDir, "nido_work").apply { mkdirs() }

    val queueManager = DownloadQueueManager(
        scope = appScope,
        queueDao = database.queueDao(),
        historyDao = database.historyDao(),
        mediaEngine = mediaEngine,
        outputPublisher = outputPublisher,
        logStore = logStore,
        stagingRootDir = stagingRootDir,
        cookiesFileProvider = { cookiesStore.cookiesFile.takeIf { cookiesStore.hasCookies() } },
        preferencesProvider = { preferencesRepository.preferences.first() }
    )
}
