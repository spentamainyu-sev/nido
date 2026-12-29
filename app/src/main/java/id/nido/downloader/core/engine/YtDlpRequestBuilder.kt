package id.nido.downloader.core.engine

import id.nido.downloader.core.model.AdvancedOptions
import id.nido.downloader.core.model.DownloadPreset
import id.nido.downloader.core.model.Platform
import id.nido.downloader.core.util.Formatters
import java.io.File

data class ParsedFfmpegProgress(
    val elapsedSeconds: Double,
    val speedText: String,
    val speedMultiplier: Double?
)

data class YtDlpCommandSpec(
    val url: String,
    val options: List<Pair<String, String?>>
) {
    fun hasOption(flag: String): Boolean = options.any { it.first == flag }
    fun getOptionValue(flag: String): String? = options.firstOrNull { it.first == flag }?.second
}

object YtDlpRequestBuilder {

    fun buildDownloadSpec(
        url: String,
        preset: DownloadPreset,
        platform: Platform,
        outputDir: File,
        advancedOptions: AdvancedOptions = AdvancedOptions(),
        cookiesFile: File? = null
    ): YtDlpCommandSpec {
        val opts = mutableListOf<Pair<String, String?>>()
        val activeClip = advancedOptions.clipRange?.takeIf { it.isValid() }

        opts += "--no-playlist" to null
        if (activeClip == null) {
            opts += "--continue" to null
        }
        opts += "--no-mtime" to null
        opts += "--newline" to null
        opts += "-P" to outputDir.absolutePath
        if (activeClip != null) {
            val clipTag = Formatters.formatClipFilenameTag(activeClip)
            opts += "-o" to "%(title).75s [%(id)s] [$clipTag].%(ext)s"
            opts += "--download-sections" to activeClip.toYtDlpSectionArg()
            if (advancedOptions.forceKeyframesAtCuts && !preset.isAudioOnly) {
                opts += "--force-keyframes-at-cuts" to null
            }
        } else {
            opts += "-o" to "%(title).100s [%(id)s].%(ext)s"
        }

        val formatSelector = resolveFormatSelector(preset, platform, advancedOptions)
        opts += "-f" to formatSelector

        if (preset == DownloadPreset.AUDIO_MP3 && advancedOptions.selectedFormatId.isNullOrBlank()) {
            opts += "-x" to null
            opts += "--audio-format" to "mp3"
            opts += "--audio-quality" to "0"
            opts += "--embed-thumbnail" to null
            opts += "--add-metadata" to null
        } else {
            opts += "--merge-output-format" to "mp4"
        }

        if (advancedOptions.downloadSubtitles && !preset.isAudioOnly) {
            val lang = sanitizeSubtitleLanguages(advancedOptions.subtitleLanguage)
            opts += "--write-subs" to null
            opts += "--write-auto-subs" to null
            opts += "--sub-langs" to lang
            opts += "--embed-subs" to null
        }

        if (advancedOptions.useLocalCookies && cookiesFile != null && cookiesFile.exists() && cookiesFile.length() > 0L) {
            opts += "--cookies" to cookiesFile.absolutePath
        }

        if (advancedOptions.useAria2c && activeClip == null) {
            opts += "--downloader" to "libaria2c.so"
            opts += "--downloader-args" to "aria2c:--summary-interval=1 --max-connection-per-server=4 --min-split-size=1M"
        }

        // Security: YoutubeDlAndroidEngine.toYoutubeDLRequest explicitly appends "--" before the URL.
        return YtDlpCommandSpec(url = url.trim(), options = opts)
    }

    fun buildMetadataSpec(
        url: String,
        cookiesFile: File? = null
    ): YtDlpCommandSpec {
        val opts = mutableListOf<Pair<String, String?>>()
        opts += "--no-playlist" to null
        opts += "--no-warnings" to null
        if (cookiesFile != null && cookiesFile.exists() && cookiesFile.length() > 0L) {
            opts += "--cookies" to cookiesFile.absolutePath
        }
        return YtDlpCommandSpec(url = url.trim(), options = opts)
    }

    private val subtitleLangRegex = Regex("""^[A-Za-z0-9_-]{1,16}(,[A-Za-z0-9_-]{1,16})*$""")

    fun sanitizeSubtitleLanguages(raw: String?): String {
        val candidate = raw?.trim().orEmpty()
        return if (candidate.isNotEmpty() && candidate.length <= 64 && subtitleLangRegex.matches(candidate)) {
            candidate
        } else {
            "id,en"
        }
    }

    fun resolveFormatSelector(
        preset: DownloadPreset,
        platform: Platform,
        advancedOptions: AdvancedOptions
    ): String {
        val manualId = advancedOptions.selectedFormatId?.trim()
        if (!manualId.isNullOrBlank()) {
            val safeId = manualId
                .filter { it.isLetterOrDigit() || it == '-' || it == '_' || it == '.' }
                .trimStart('-', '.')
            if (safeId.isNotBlank()) {
                return if (preset.isAudioOnly) safeId else "$safeId+ba/$safeId/b"
            }
        }

        return when (preset) {
            DownloadPreset.BEST_VIDEO ->
                "bv*[ext=mp4]+ba[ext=m4a]/bv*+ba/b"
            DownloadPreset.DATA_SAVER ->
                "bv*[height<=720][ext=mp4]+ba[ext=m4a]/bv*[height<=720]+ba/b[height<=720]/b"
            DownloadPreset.AUDIO_MP3 ->
                "ba/b"
            DownloadPreset.NO_WATERMARK -> when (platform) {
                Platform.TIKTOK ->
                    "bv*[format_id!*=watermark][ext=mp4]+ba/b[format_id!*=watermark]/bv*+ba/b"
                else ->
                    "bv*[ext=mp4]+ba[ext=m4a]/bv*+ba/b"
            }
        }
    }

    private val speedRegex = Regex("""at\s+([0-9.]+\s*[KMGTP]?i?B/s)""", RegexOption.IGNORE_CASE)
    private val ffmpegTimeRegex = Regex("""time=\s*(\d{1,3}):(\d{2}):(\d{2}(?:\.\d+)?)""")
    private val ffmpegSpeedRegex = Regex("""speed=\s*([0-9]+(?:\.[0-9]+)?x)""", RegexOption.IGNORE_CASE)

    fun parseSpeed(line: String?): String {
        if (line.isNullOrBlank()) return ""
        return speedRegex.find(line)?.groupValues?.getOrNull(1)?.trim().orEmpty()
    }

    fun parseFfmpegProgress(line: String?): ParsedFfmpegProgress? {
        if (line.isNullOrBlank()) return null
        val match = ffmpegTimeRegex.find(line) ?: return null
        val hours = match.groupValues[1].toDoubleOrNull() ?: return null
        val minutes = match.groupValues[2].toDoubleOrNull() ?: return null
        val seconds = match.groupValues[3].toDoubleOrNull() ?: return null
        val elapsed = (hours * 3600.0) + (minutes * 60.0) + seconds
        if (!elapsed.isFinite() || elapsed < 0.0) return null

        val speedText = ffmpegSpeedRegex.find(line)?.groupValues?.getOrNull(1)?.trim().orEmpty()
        val multiplier = speedText.removeSuffix("x").removeSuffix("X").toDoubleOrNull()?.takeIf { it > 0.0 }
        return ParsedFfmpegProgress(
            elapsedSeconds = elapsed,
            speedText = speedText,
            speedMultiplier = multiplier
        )
    }
}
