package id.nido.downloader.core.engine

import android.content.Context
import com.yausername.aria2c.Aria2c
import com.yausername.ffmpeg.FFmpeg
import com.yausername.youtubedl_android.YoutubeDL
import com.yausername.youtubedl_android.YoutubeDLRequest
import com.yausername.youtubedl_android.mapper.VideoFormat
import id.nido.downloader.core.logging.DebugLogStore
import id.nido.downloader.core.logging.SecretRedactor
import id.nido.downloader.core.model.DownloadPreset
import id.nido.downloader.core.model.MediaFormatOption
import id.nido.downloader.core.model.MediaPreview
import id.nido.downloader.core.model.Platform
import id.nido.downloader.core.storage.FilenameSanitizer
import id.nido.downloader.core.util.PlatformDetector
import id.nido.downloader.core.util.UrlValidator
import java.io.File
import java.nio.file.Files
import java.util.concurrent.atomic.AtomicBoolean
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

class YoutubeDlAndroidEngine(
    private val context: Context,
    private val logStore: DebugLogStore
) : MediaEngine {

    private val initialized = AtomicBoolean(false)
    private val initMutex = Mutex()
    private val aria2cAvailable = AtomicBoolean(false)

    override suspend fun initialize(): Result<Unit> = withContext(Dispatchers.IO) {
        if (initialized.get()) return@withContext Result.success(Unit)
        initMutex.withLock {
            if (initialized.get()) return@withContext Result.success(Unit)
            runCatching {
                val appContext = context.applicationContext
                YoutubeDL.getInstance().init(appContext)
                FFmpeg.getInstance().init(appContext)
                runCatching {
                    Aria2c.getInstance().init(appContext)
                    aria2cAvailable.set(true)
                }.onFailure { err ->
                    logStore.log("ENGINE", "aria2c optional init skipped: ${err.message}")
                }
                initialized.set(true)
                val version = YoutubeDL.getInstance().version(appContext).orEmpty()
                logStore.log("ENGINE", "Engine siap. versi yt-dlp=${version.ifBlank { "unknown" }}")
            }.onFailure { err ->
                logStore.log("ENGINE", "Gagal inisialisasi engine: ${err.message}")
            }
        }
    }

    override suspend fun fetchMetadata(url: String, cookiesFile: File?): Result<MediaPreview> =
        withContext(Dispatchers.IO) {
            initialize().onFailure { return@withContext Result.failure(it) }
            runCatching {
                val spec = YtDlpRequestBuilder.buildMetadataSpec(url, cookiesFile)
                val request = toYoutubeDLRequest(spec)
                val info = YoutubeDL.getInstance().getInfo(request)
                val platform = PlatformDetector.detect(url)
                val formats = info.formats.orEmpty()

                val videoFormatOptions = formats
                    .filter { !it.formatId.isNullOrBlank() && (it.height > 0 || it.acodec != "none") }
                    .map { fmt ->
                        val hasVideo = fmt.vcodec != null && fmt.vcodec != "none" && fmt.height > 0
                        val hasAudio = fmt.acodec != null && fmt.acodec != "none"
                        val size = fmt.fileSize.takeIf { it > 0L } ?: fmt.fileSizeApproximate.takeIf { it > 0L }
                        MediaFormatOption(
                            formatId = fmt.formatId.orEmpty(),
                            label = buildFormatLabel(fmt, hasVideo, hasAudio),
                            ext = fmt.ext.orEmpty().ifBlank { if (hasVideo) "mp4" else "m4a" },
                            height = fmt.height.takeIf { it > 0 },
                            fileSizeBytes = size,
                            hasVideo = hasVideo,
                            hasAudio = hasAudio
                        )
                    }
                    .sortedWith(
                        compareByDescending<MediaFormatOption> { it.hasVideo }
                            .thenByDescending { it.height ?: 0 }
                            .thenByDescending { it.fileSizeBytes ?: 0L }
                    )
                    .distinctBy { if (it.hasVideo) "v_${it.height}_${it.ext}" else "a_${it.ext}" }
                    .take(12)

                val estimatedByPreset = estimateSizes(formats, info.duration.toLong())
                val supportsNoWatermark = platform == Platform.TIKTOK ||
                    formats.any { (it.formatId ?: "").contains("no_watermark", ignoreCase = true) }

                MediaPreview(
                    url = url.trim(),
                    title = info.title?.takeIf { it.isNotBlank() } ?: "Media tanpa judul",
                    uploader = info.uploader?.takeIf { it.isNotBlank() } ?: platform.displayName,
                    platform = platform,
                    thumbnailUrl = info.thumbnail?.takeIf { UrlValidator.isSafeThumbnailUrl(it) },
                    durationSeconds = info.duration.toLong().coerceAtLeast(0L),
                    estimatedSizeByPreset = estimatedByPreset,
                    availableFormats = videoFormatOptions,
                    supportsNoWatermark = supportsNoWatermark
                )
            }.onFailure { err ->
                logStore.log("META", "Gagal ambil metadata ${SecretRedactor.sanitizeUrlForLog(url)}: ${err.message}")
            }
        }

    override suspend fun download(
        params: EngineDownloadParams,
        onProgress: (EngineProgress) -> Unit
    ): EngineDownloadResult = withContext(Dispatchers.IO) {
        initialize().onFailure { err ->
            return@withContext EngineDownloadResult.Error(err.message ?: "Gagal menyiapkan engine", err)
        }

        try {
            params.outputDir.mkdirs()
            val effectiveAdvanced = if (params.advancedOptions.useAria2c && !aria2cAvailable.get()) {
                params.advancedOptions.copy(useAria2c = false)
            } else {
                params.advancedOptions
            }

            val spec = YtDlpRequestBuilder.buildDownloadSpec(
                url = params.url,
                preset = params.preset,
                platform = params.platform,
                outputDir = params.outputDir,
                advancedOptions = effectiveAdvanced,
                cookiesFile = params.cookiesFile
            )
            val request = toYoutubeDLRequest(spec)
            val activeClip = effectiveAdvanced.clipRange?.takeIf { it.isValid() }
            val clipLog = activeClip?.let { " clip=${it.startSeconds}-${it.endSeconds}s" }.orEmpty()
            logStore.log("DL", "Start task=${params.taskId} preset=${params.preset.name}$clipLog url=${SecretRedactor.sanitizeUrlForLog(params.url)}")

            val response = YoutubeDL.getInstance().execute(
                request = request,
                processId = params.taskId
            ) { progress, etaInSeconds, line ->
                val ffmpegProgress = if (activeClip != null && progress < 0f) {
                    YtDlpRequestBuilder.parseFfmpegProgress(line)
                } else {
                    null
                }
                if (ffmpegProgress != null && activeClip != null && activeClip.durationSeconds > 0L) {
                    val clipDuration = activeClip.durationSeconds.toDouble()
                    val computedPercent = ((ffmpegProgress.elapsedSeconds / clipDuration) * 100.0)
                        .toFloat()
                        .coerceIn(0f, 99f)
                    val remaining = (clipDuration - ffmpegProgress.elapsedSeconds).coerceAtLeast(0.0)
                    val computedEta = ffmpegProgress.speedMultiplier?.let { speed ->
                        (remaining / speed).toLong()
                    } ?: etaInSeconds.coerceAtLeast(0L)
                    onProgress(
                        EngineProgress(
                            percent = computedPercent,
                            speedText = ffmpegProgress.speedText,
                            etaSeconds = computedEta.coerceAtLeast(0L)
                        )
                    )
                } else {
                    val speed = YtDlpRequestBuilder.parseSpeed(line)
                    onProgress(
                        EngineProgress(
                            percent = progress.coerceIn(0f, 100f),
                            speedText = speed,
                            etaSeconds = etaInSeconds.coerceAtLeast(0L)
                        )
                    )
                }
            }

            val finalFile = findDownloadedFile(params.outputDir)
            if (finalFile != null && finalFile.exists()) {
                logStore.log("DL", "Done task=${params.taskId} size=${finalFile.length()}")
                EngineDownloadResult.Success(finalFile)
            } else {
                val errOutput = SecretRedactor.redact(response.err.ifBlank { response.out }.takeLast(600))
                logStore.log("DL", "Output file missing task=${params.taskId}: $errOutput")
                EngineDownloadResult.Error("File hasil unduhan tidak ditemukan. $errOutput")
            }
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: YoutubeDL.CanceledException) {
            logStore.log("DL", "Stopped task=${params.taskId}")
            EngineDownloadResult.Stopped
        } catch (t: Throwable) {
            val message = SecretRedactor.redact(t.message.orEmpty())
            if (message.contains("canceled", ignoreCase = true) ||
                message.contains("cancelled", ignoreCase = true) ||
                message.contains("destroyed", ignoreCase = true)
            ) {
                logStore.log("DL", "Stopped task=${params.taskId}")
                EngineDownloadResult.Stopped
            } else {
                logStore.log("DL", "Error task=${params.taskId}: $message")
                EngineDownloadResult.Error(message.ifBlank { t.javaClass.simpleName }, t)
            }
        }
    }

    override fun stopProcess(taskId: String): Boolean {
        return runCatching {
            YoutubeDL.getInstance().destroyProcessById(taskId)
        }.getOrDefault(false)
    }

    private val verifiedUpdater by lazy {
        VerifiedYtDlpUpdater(context.applicationContext, logStore)
    }

    override suspend fun updateEngine(): Result<String> = withContext(Dispatchers.IO) {
        initialize().onFailure { return@withContext Result.failure(it) }
        verifiedUpdater.update().onFailure { err ->
            logStore.log("UPDATE", "Gagal update engine (engine lama tetap dipakai): ${err.message}")
        }
    }

    override suspend fun getVersion(): String = withContext(Dispatchers.IO) {
        if (!initialized.get()) {
            initialize().onFailure { return@withContext "Belum tersedia" }
        }
        runCatching {
            YoutubeDL.getInstance().version(context.applicationContext)
                ?.takeIf { it.isNotBlank() } ?: "Tidak diketahui"
        }.getOrDefault("Tidak diketahui")
    }

    private fun toYoutubeDLRequest(spec: YtDlpCommandSpec): YoutubeDLRequest {
        return YoutubeDLRequest(spec.url).apply {
            spec.options.forEach { (key, value) ->
                if (value == null) addOption(key) else addOption(key, value)
            }
            // Terminate options before user-supplied URLs (YoutubeDLRequest.buildCommand does not insert "--").
            addCommands(listOf("--"))
        }
    }

    private fun buildFormatLabel(fmt: VideoFormat, hasVideo: Boolean, hasAudio: Boolean): String {
        val extLabel = fmt.ext.orEmpty().uppercase().ifBlank { "MEDIA" }
        return when {
            hasVideo && fmt.height > 0 -> "${fmt.height}p • $extLabel"
            hasAudio -> "Audio • $extLabel"
            else -> extLabel
        }
    }

    private fun estimateSizes(
        formats: List<VideoFormat>,
        durationSeconds: Long
    ): Map<DownloadPreset, Long?> {
        fun formatSize(fmt: VideoFormat?): Long? {
            if (fmt == null) return null
            return fmt.fileSize.takeIf { it > 0L }
                ?: fmt.fileSizeApproximate.takeIf { it > 0L }
        }

        val bestAudio = formats
            .filter { it.vcodec == "none" && it.acodec != "none" }
            .maxByOrNull { it.tbr }
        val audioSize = formatSize(bestAudio) ?: if (durationSeconds > 0) durationSeconds * 24_000L else null

        val bestVideo = formats
            .filter { it.vcodec != "none" && it.height > 0 }
            .maxByOrNull { it.height }
        val bestVideoSize = formatSize(bestVideo)?.let { vSize ->
            if (bestVideo?.acodec == "none" && audioSize != null) vSize + audioSize else vSize
        }

        val saverVideo = formats
            .filter { it.vcodec != "none" && it.height in 1..720 }
            .maxByOrNull { it.height }
        val saverVideoSize = formatSize(saverVideo)?.let { vSize ->
            if (saverVideo?.acodec == "none" && audioSize != null) vSize + audioSize else vSize
        }

        return mapOf(
            DownloadPreset.BEST_VIDEO to bestVideoSize,
            DownloadPreset.DATA_SAVER to saverVideoSize,
            DownloadPreset.AUDIO_MP3 to audioSize,
            DownloadPreset.NO_WATERMARK to bestVideoSize
        )
    }

    private fun findDownloadedFile(outputDir: File): File? {
        val rootCanonical = runCatching { outputDir.canonicalPath + File.separator }.getOrNull() ?: return null
        val candidates = outputDir.listFiles()
            .orEmpty()
            .filter { file ->
                val isSymlink = runCatching { Files.isSymbolicLink(file.toPath()) }.getOrDefault(true)
                val insideRoot = runCatching { file.canonicalPath.startsWith(rootCanonical) }.getOrDefault(false)
                val validExt = FilenameSanitizer.sanitizeExtension(file.extension) != null
                !isSymlink &&
                    insideRoot &&
                    validExt &&
                    file.isFile &&
                    !file.name.endsWith(".part") &&
                    !file.name.endsWith(".ytdl") &&
                    !file.name.endsWith(".temp") &&
                    !file.name.endsWith(".aria2")
            }
        return candidates.maxByOrNull { it.lastModified() }
    }
}
