package id.nido.downloader.core.logging

import java.net.URI
import java.security.MessageDigest

/**
 * Shared secret redaction and URL sanitization helpers for logs, Room errorDetail, and clipboard copy.
 */
object SecretRedactor {
    private val headerSecretRegex = Regex(
        """(?im)\b(set-cookie|cookie|cookies|authorization|proxy-authorization|x-auth-token|x-api-key|x-csrf-token)\s*[:=]\s*[^\r\n]+"""
    )
    private val bearerRegex = Regex("""(?i)\bBearer\s+[A-Za-z0-9\-._~+/]+=*""")
    private val urlInTextRegex = Regex("""https?://[^\s<>"'\]\)]+""", RegexOption.IGNORE_CASE)
    private val sensitiveQueryParamNames = setOf(
        "token", "access_token", "refresh_token", "id_token", "auth", "authorization",
        "sig", "signature", "lsig", "key", "api_key", "apikey", "password", "passwd",
        "secret", "cookie", "cookies", "session", "sessionid", "sid",
        "x-amz-signature", "x-amz-credential", "x-amz-security-token",
        "x-goog-signature", "x-goog-credential", "policy", "key-pair-id"
    )
    private val netscapeCookieLineRegex = Regex("""(?m)^[^\s#\t]+\t(TRUE|FALSE)\t/\S*\t(TRUE|FALSE)\t\d+\t[^\t\r\n]+\t[^\r\n]+$""")

    fun redact(raw: String?, maxLength: Int = 0): String {
        if (raw.isNullOrEmpty()) return ""
        var text = raw
        text = headerSecretRegex.replace(text) { match ->
            "${match.groupValues[1]}: [REDACTED]"
        }
        text = bearerRegex.replace(text, "Bearer [REDACTED]")
        text = netscapeCookieLineRegex.replace(text, "[REDACTED_COOKIE_LINE]")
        text = urlInTextRegex.replace(text) { match ->
            redactUrlSecrets(match.value)
        }
        return if (maxLength > 0 && text.length > maxLength) {
            text.take(maxLength) + "…[truncated]"
        } else {
            text
        }
    }

    /**
     * Strips userinfo and redacts sensitive query parameter values from a URL string.
     */
    fun redactUrlSecrets(rawUrl: String): String {
        return try {
            val uri = URI(rawUrl.trim())
            val scheme = uri.scheme?.lowercase() ?: return "[URL]"
            val host = uri.host ?: return "[URL]"
            val portPart = if (uri.port != -1) ":${uri.port}" else ""
            val path = uri.rawPath.orEmpty()
            val query = uri.rawQuery
            val sanitizedQuery = if (query.isNullOrBlank()) {
                ""
            } else {
                val redactedPairs = query.split("&").map { pair ->
                    val eqIdx = pair.indexOf('=')
                    if (eqIdx <= 0) {
                        pair
                    } else {
                        val name = pair.substring(0, eqIdx)
                        if (name.lowercase() in sensitiveQueryParamNames) {
                            "$name=[REDACTED]"
                        } else {
                            pair
                        }
                    }
                }
                "?" + redactedPairs.joinToString("&")
            }
            "$scheme://$host$portPart$path$sanitizedQuery"
        } catch (_: Exception) {
            "[URL_REDACTED]"
        }
    }

    /**
     * Logs only scheme + host + path without userinfo, query parameters, or fragments.
     */
    fun sanitizeUrlForLog(rawUrl: String): String {
        return try {
            val uri = URI(rawUrl.trim())
            val scheme = uri.scheme?.lowercase() ?: return "[URL]"
            val host = uri.host ?: return "[URL]"
            val portPart = if (uri.port != -1) ":${uri.port}" else ""
            val path = uri.rawPath.orEmpty().take(80)
            "$scheme://$host$portPart$path"
        } catch (_: Exception) {
            "[URL]"
        }
    }

    fun sha256Hex(value: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(value.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }
}
