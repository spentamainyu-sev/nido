package id.nido.downloader.core.storage

import id.nido.downloader.core.model.Platform

object FilenameSanitizer {
    private const val MAX_BASE_LENGTH = 110
    private const val MAX_EXTENSION_LENGTH = 10

    // Strips ASCII/ISO controls, Unicode format/BiDi override characters (\p{Cf}), and illegal filesystem characters.
    private val illegalChars = Regex("""[\\/:*?"<>|\p{Cntrl}\p{Cf}\u202A-\u202E\u2066-\u2069\u200E\u200F\u061C]+""")
    private val multiSpaces = Regex("""\s+""")

    val allowedExtensions: Set<String> = setOf(
        "mp4", "mkv", "webm", "mov", "m4v", "3gp",
        "mp3", "m4a", "opus", "ogg", "wav", "flac", "aac",
        "jpg", "jpeg", "png", "webp",
        "srt", "vtt", "ass", "lrc"
    )

    fun sanitize(rawName: String, fallback: String = "nido_media"): String {
        val cleaned = rawName
            .replace(illegalChars, " ")
            .replace("..", "")
            .replace(multiSpaces, " ")
            .trim(' ', '.', '-', '_')

        if (cleaned.isBlank()) return fallback
        return if (cleaned.length > MAX_BASE_LENGTH) {
            cleaned.substring(0, MAX_BASE_LENGTH).trim(' ', '.', '-', '_')
                .ifBlank { fallback }
        } else {
            cleaned
        }
    }

    /**
     * Sanitizes and allowlists file extensions to block unsafe non-media extensions (.apk, .html, .sh, etc.).
     */
    fun sanitizeExtension(rawExtension: String?): String? {
        if (rawExtension.isNullOrBlank()) return null
        val normalized = rawExtension.lowercase().removePrefix(".")
        if (normalized.isEmpty() || normalized.length > MAX_EXTENSION_LENGTH) return null
        if (!normalized.all { it in 'a'..'z' || it in '0'..'9' }) return null
        return normalized.takeIf { it in allowedExtensions }
    }

    fun buildRelativeFolder(platform: Platform, usePlatformSubfolders: Boolean): String {
        return if (usePlatformSubfolders) {
            "Nido/${platform.folderName}"
        } else {
            "Nido"
        }
    }

    fun resolveMimeType(fileName: String): String {
        return when (fileName.substringAfterLast('.', "").lowercase()) {
            "mp4", "m4v" -> "video/mp4"
            "mkv" -> "video/x-matroska"
            "webm" -> "video/webm"
            "mov" -> "video/quicktime"
            "3gp" -> "video/3gpp"
            "mp3" -> "audio/mpeg"
            "m4a" -> "audio/mp4"
            "aac" -> "audio/aac"
            "opus" -> "audio/opus"
            "ogg" -> "audio/ogg"
            "wav" -> "audio/wav"
            "flac" -> "audio/flac"
            "jpg", "jpeg" -> "image/jpeg"
            "png" -> "image/png"
            "webp" -> "image/webp"
            "srt" -> "application/x-subrip"
            "vtt" -> "text/vtt"
            else -> "application/octet-stream"
        }
    }
}
