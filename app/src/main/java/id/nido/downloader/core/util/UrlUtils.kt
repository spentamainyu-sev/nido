package id.nido.downloader.core.util

import id.nido.downloader.core.model.Platform
import java.net.InetAddress
import java.net.URI

object UrlValidator {
    const val MAX_RAW_INPUT_CHARS = 32_768
    const val MAX_EXTRACTED_URLS = 100

    private val urlRegex = Regex("""https?://[^\s<>"'\]\)]+""", RegexOption.IGNORE_CASE)

    /**
     * Extracts unique valid public HTTP/HTTPS URLs from bounded text (share sheet, clipboard, multi-line paste).
     */
    fun extractUrls(rawText: String?): List<String> {
        if (rawText.isNullOrBlank()) return emptyList()
        val bounded = if (rawText.length > MAX_RAW_INPUT_CHARS) rawText.take(MAX_RAW_INPUT_CHARS) else rawText
        return urlRegex.findAll(bounded)
            .map { it.value.trimEnd('.', ',', ';', '!', '?', ')', ']') }
            .filter { isValidHttpUrl(it) }
            .distinct()
            .take(MAX_EXTRACTED_URLS)
            .toList()
    }

    /**
     * Extracts the first valid HTTP/HTTPS URL from text, or null if none found.
     */
    fun extractFirstUrl(rawText: String?): String? = extractUrls(rawText).firstOrNull()

    fun isValidHttpUrl(candidate: String?): Boolean {
        if (candidate.isNullOrBlank() || candidate.length > 2_048) return false
        return try {
            val uri = URI(candidate.trim())
            val scheme = uri.scheme?.lowercase()
            val host = uri.host?.lowercase()?.trimEnd('.')
            if (scheme != "http" && scheme != "https") return false
            if (!uri.rawUserInfo.isNullOrEmpty()) return false
            if (host.isNullOrBlank() || !host.contains('.')) return false
            if (isBlockedHostOrIp(host)) return false
            true
        } catch (_: Exception) {
            false
        }
    }

    /**
     * Strictly allows only HTTPS non-local thumbnail URLs with no userinfo credentials.
     */
    fun isSafeThumbnailUrl(candidate: String?): Boolean {
        if (candidate.isNullOrBlank() || candidate.length > 2_048) return false
        return try {
            val uri = URI(candidate.trim())
            val scheme = uri.scheme?.lowercase()
            val host = uri.host?.lowercase()?.trimEnd('.')
            if (scheme != "https") return false
            if (!uri.rawUserInfo.isNullOrEmpty()) return false
            if (host.isNullOrBlank() || !host.contains('.')) return false
            !isBlockedHostOrIp(host)
        } catch (_: Exception) {
            false
        }
    }

    /**
     * Rejects loopback, RFC1918 private, link-local, multicast, unspecified, and IPv4-mapped local literals
     * without triggering blocking DNS lookups on the main thread.
     */
    fun isBlockedHostOrIp(rawHost: String): Boolean {
        val host = rawHost.trim().trimStart('[').trimEnd(']').lowercase().trimEnd('.')
        if (host.isBlank()) return true
        if (host == "localhost" || host.endsWith(".localhost") || host.endsWith(".local") || host == "localhost.localdomain") {
            return true
        }
        val isIpLiteral = host.all { it.isDigit() || it == '.' || it == ':' || it in 'a'..'f' } &&
            (host.contains(':') || host.matches(Regex("""^\d{1,3}(\.\d{1,3}){3}$""")))
        if (!isIpLiteral) return false

        return try {
            val addr = InetAddress.getByName(host)
            val bytes = addr.address
            if (addr.isAnyLocalAddress || addr.isLoopbackAddress || addr.isLinkLocalAddress ||
                addr.isSiteLocalAddress || addr.isMulticastAddress
            ) {
                return true
            }
            // Check IPv4-mapped IPv6 addresses (::ffff:a.b.c.d)
            if (bytes.size == 16 && bytes.take(10).all { it == 0.toByte() } &&
                bytes[10] == 0xFF.toByte() && bytes[11] == 0xFF.toByte()
            ) {
                val v4 = InetAddress.getByAddress(bytes.sliceArray(12..15))
                return v4.isAnyLocalAddress || v4.isLoopbackAddress || v4.isLinkLocalAddress ||
                    v4.isSiteLocalAddress || v4.isMulticastAddress
            }
            // Carrier-grade NAT 100.64.0.0/10
            if (bytes.size == 4) {
                val b0 = bytes[0].toInt() and 0xFF
                val b1 = bytes[1].toInt() and 0xFF
                if (b0 == 100 && b1 in 64..127) return true
                if (b0 == 0) return true
            }
            false
        } catch (_: Exception) {
            true
        }
    }

    fun extractHostDisplay(url: String): String {
        return try {
            val host = URI(url.trim()).host?.lowercase().orEmpty()
            host.removePrefix("www.").removePrefix("m.").removePrefix("vm.").removePrefix("vt.")
        } catch (_: Exception) {
            url.take(32)
        }
    }
}

object PlatformDetector {
    fun detect(url: String): Platform {
        val host = try {
            URI(url.trim()).host?.lowercase().orEmpty()
        } catch (_: Exception) {
            url.lowercase()
        }
        return when {
            host == "youtu.be" || host == "youtube.com" || host.endsWith(".youtube.com") || host.endsWith(".youtube-nocookie.com") ->
                Platform.YOUTUBE
            host == "tiktok.com" || host.endsWith(".tiktok.com") || host == "douyin.com" || host.endsWith(".douyin.com") ->
                Platform.TIKTOK
            host == "instagram.com" || host.endsWith(".instagram.com") || host == "instagr.am" ->
                Platform.INSTAGRAM
            host == "x.com" || host.endsWith(".x.com") || host == "twitter.com" || host.endsWith(".twitter.com") || host == "t.co" ->
                Platform.X
            host == "facebook.com" || host.endsWith(".facebook.com") || host == "fb.watch" || host == "fb.com" ->
                Platform.FACEBOOK
            else -> Platform.OTHER
        }
    }
}
