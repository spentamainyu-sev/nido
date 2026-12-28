package id.nido.downloader.core.storage

import android.content.Context
import android.net.Uri
import android.system.Os
import java.io.File
import java.io.FileOutputStream

/**
 * Stores user-imported Netscape cookies.txt strictly inside app-private storage (0600).
 * Never backed up or shared externally.
 */
class CookiesStore(private val context: Context) {
    private val cookiesDir: File
        get() = File(context.filesDir, "cookies")

    val cookiesFile: File
        get() = File(cookiesDir, "cookies.txt")

    fun hasCookies(): Boolean = cookiesFile.exists() && cookiesFile.length() > 0L

    fun importFromUri(uri: Uri): Result<Unit> = runCatching {
        require(uri.scheme == "content") { "Hanya file dari pemilih dokumen Android yang diizinkan." }
        val authority = uri.authority.orEmpty()
        require(!authority.startsWith(context.packageName)) {
            "Tidak boleh mengimpor file dari penyimpanan internal aplikasi."
        }

        val parent = cookiesDir
        if (!parent.exists()) parent.mkdirs()
        runCatching { Os.chmod(parent.absolutePath, 0b111_000_000) } // 0700

        val tempFile = File.createTempFile("cookies_import_", ".tmp", parent)
        try {
            // Restrict permissions before writing sensitive cookie bytes.
            runCatching { Os.chmod(tempFile.absolutePath, 0b110_000_000) } // 0600
            tempFile.setReadable(false, false)
            tempFile.setReadable(true, true)
            tempFile.setWritable(false, false)
            tempFile.setWritable(true, true)

            var totalBytes = 0L
            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(tempFile).use { output ->
                    val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                    while (true) {
                        val read = input.read(buffer)
                        if (read < 0) break
                        totalBytes += read
                        require(totalBytes <= MAX_COOKIES_BYTES) {
                            "Ukuran file cookies terlalu besar (maks. 2 MB)."
                        }
                        output.write(buffer, 0, read)
                    }
                    output.flush()
                }
            } ?: error("Tidak bisa membaca file cookies yang dipilih.")

            require(totalBytes > 0L) { "File cookies kosong." }
            val content = tempFile.readText(Charsets.UTF_8)
            require(isValidNetscapeCookies(content)) {
                "Format file bukan Netscape cookies.txt yang valid."
            }

            if (!tempFile.renameTo(cookiesFile)) {
                tempFile.copyTo(cookiesFile, overwrite = true)
                tempFile.delete()
            }
            runCatching { Os.chmod(cookiesFile.absolutePath, 0b110_000_000) } // 0600
        } catch (t: Throwable) {
            tempFile.delete()
            throw t
        }
    }

    fun delete() {
        if (cookiesFile.exists()) {
            cookiesFile.delete()
        }
    }

    companion object {
        const val MAX_COOKIES_BYTES = 2L * 1024L * 1024L // 2 MB

        fun isValidNetscapeCookies(content: String): Boolean {
            val lines = content.lineSequence()
                .map { it.trimEnd('\r') }
                .filter { it.isNotBlank() }
                .toList()
            if (lines.isEmpty()) return false
            val hasHeader = lines.first().startsWith("# Netscape HTTP Cookie File") ||
                lines.first().startsWith("# HTTP Cookie File")
            val hasCookieRow = lines.any { line ->
                val effective = if (line.startsWith("#HttpOnly_")) line.removePrefix("#HttpOnly_") else line
                if (effective.startsWith("#")) return@any false
                val cols = effective.split('\t')
                cols.size >= 7 && (cols[1] == "TRUE" || cols[1] == "FALSE") && (cols[3] == "TRUE" || cols[3] == "FALSE")
            }
            return hasHeader || hasCookieRow
        }
    }
}
