package id.nido.downloader.core.logging

import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Local ring-buffer debug log store (max 512 KB) for FR-10 technical details.
 * Sensitive cookies content is automatically redacted.
 */
class DebugLogStore(private val logFile: File) {
    private val maxBytes = 512 * 1024L
    private val lock = Any()
    private val dateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US)

    private val _recentLogs = MutableStateFlow(readAllSafe())
    val recentLogs: StateFlow<String> = _recentLogs.asStateFlow()

    fun log(tag: String, message: String) {
        val redacted = redactSensitive(message)
        val timestamp = synchronized(dateFormat) { dateFormat.format(Date()) }
        val line = "[$timestamp] [$tag] $redacted\n"
        synchronized(lock) {
            try {
                logFile.parentFile?.mkdirs()
                logFile.appendText(line)
                trimIfNeeded()
                _recentLogs.value = readAllLocked()
            } catch (_: Exception) {
                // Logging must never crash the app.
            }
        }
    }

    fun clear() {
        synchronized(lock) {
            try {
                if (logFile.exists()) logFile.writeText("")
                _recentLogs.value = ""
            } catch (_: Exception) {
                // Ignore
            }
        }
    }

    private fun readAllSafe(): String = synchronized(lock) { readAllLocked() }

    private fun readAllLocked(): String {
        return try {
            if (logFile.exists()) logFile.readText() else ""
        } catch (_: Exception) {
            ""
        }
    }

    private fun trimIfNeeded() {
        if (!logFile.exists() || logFile.length() <= maxBytes) return
        val content = logFile.readText()
        val keepFrom = (content.length - (maxBytes * 0.7).toInt()).coerceAtLeast(0)
        val newlineIndex = content.indexOf('\n', keepFrom)
        val trimmed = if (newlineIndex >= 0) content.substring(newlineIndex + 1) else content.substring(keepFrom)
        logFile.writeText(trimmed)
    }

    private fun redactSensitive(input: String): String = SecretRedactor.redact(input)
}
