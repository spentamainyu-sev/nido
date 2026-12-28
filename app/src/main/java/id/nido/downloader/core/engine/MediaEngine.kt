package id.nido.downloader.core.engine

import id.nido.downloader.core.model.AdvancedOptions
import id.nido.downloader.core.model.DownloadPreset
import id.nido.downloader.core.model.MediaPreview
import id.nido.downloader.core.model.Platform
import java.io.File

data class EngineProgress(
    val percent: Float,
    val speedText: String,
    val etaSeconds: Long
)

sealed interface EngineDownloadResult {
    data class Success(val outputFile: File) : EngineDownloadResult
    data object Stopped : EngineDownloadResult
    data class Error(val rawMessage: String, val cause: Throwable? = null) : EngineDownloadResult
}

data class EngineDownloadParams(
    val taskId: String,
    val url: String,
    val platform: Platform,
    val preset: DownloadPreset,
    val advancedOptions: AdvancedOptions,
    val outputDir: File,
    val cookiesFile: File?
)

interface MediaEngine {
    suspend fun initialize(): Result<Unit>
    suspend fun fetchMetadata(url: String, cookiesFile: File? = null): Result<MediaPreview>
    suspend fun download(
        params: EngineDownloadParams,
        onProgress: (EngineProgress) -> Unit
    ): EngineDownloadResult
    fun stopProcess(taskId: String): Boolean
    suspend fun updateEngine(): Result<String>
    suspend fun getVersion(): String
}
