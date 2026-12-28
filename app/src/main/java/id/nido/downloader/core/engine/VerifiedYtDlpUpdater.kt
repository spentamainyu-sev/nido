package id.nido.downloader.core.engine

import android.content.Context
import android.system.Os
import id.nido.downloader.R
import id.nido.downloader.core.logging.DebugLogStore
import java.io.ByteArrayInputStream
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URI
import java.net.URL
import java.security.MessageDigest
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.bouncycastle.jce.provider.BouncyCastleProvider
import org.bouncycastle.openpgp.PGPCompressedData
import org.bouncycastle.openpgp.PGPObjectFactory
import org.bouncycastle.openpgp.PGPPublicKey
import org.bouncycastle.openpgp.PGPPublicKeyRingCollection
import org.bouncycastle.openpgp.PGPSignature
import org.bouncycastle.openpgp.PGPSignatureList
import org.bouncycastle.openpgp.PGPUtil
import org.bouncycastle.openpgp.operator.jcajce.JcaKeyFingerprintCalculator
import org.bouncycastle.openpgp.operator.jcajce.JcaPGPContentVerifierBuilderProvider

/**
 * Cryptographic verifier for official yt-dlp release artifacts.
 * Pure JVM helper so it can be unit-tested directly against real release signatures.
 */
object YtDlpVerifier {
    // Official yt-dlp release signing key (Simon Sawicki <contact@grub4k.xyz>)
    const val PINNED_FINGERPRINT_HEX = "AC0CBBE6848D6A873464AF4E57CF65933B5A7581"

    private val sha256LineRegex = Regex("""^([0-9a-fA-F]{64})\s+[* ]?(.+)$""")
    private val versionTagRegex = Regex("""^\d{4}\.\d{2}\.\d{2}(?:\.\d+)?$""")

    // Dedicated provider instance to avoid colliding with Android's stripped built-in "BC" provider.
    private val bcProvider = BouncyCastleProvider()

    fun loadPinnedPublicKey(
        armoredKeyStream: InputStream,
        expectedFingerprintHex: String = PINNED_FINGERPRINT_HEX
    ): PGPPublicKey {
        val decoderStream = PGPUtil.getDecoderStream(armoredKeyStream)
        val keyRings = PGPPublicKeyRingCollection(decoderStream, JcaKeyFingerprintCalculator())
        val expected = expectedFingerprintHex.uppercase()

        val ringIterator = keyRings.keyRings
        while (ringIterator.hasNext()) {
            val ring = ringIterator.next()
            val keyIterator = ring.publicKeys
            while (keyIterator.hasNext()) {
                val key = keyIterator.next()
                val fpr = key.fingerprint.joinToString("") { "%02X".format(it) }
                if (fpr == expected) {
                    return key
                }
            }
        }
        error("Pinned yt-dlp PGP public key fingerprint tidak ditemukan.")
    }

    fun verifyDetachedSignature(
        dataBytes: ByteArray,
        signatureBytes: ByteArray,
        publicKey: PGPPublicKey
    ): Boolean {
        return runCatching {
            val decodedSig = PGPUtil.getDecoderStream(ByteArrayInputStream(signatureBytes))
            val factory = PGPObjectFactory(decodedSig, JcaKeyFingerprintCalculator())
            var obj = factory.nextObject()
            if (obj is PGPCompressedData) {
                val innerFactory = PGPObjectFactory(obj.dataStream, JcaKeyFingerprintCalculator())
                obj = innerFactory.nextObject()
            }
            val sigList = obj as? PGPSignatureList ?: return false
            val provider = JcaPGPContentVerifierBuilderProvider()
                .setProvider(bcProvider)

            for (i in 0 until sigList.size()) {
                val sig = sigList[i]
                if (sig.keyID != publicKey.keyID) continue
                if (sig.signatureType != PGPSignature.BINARY_DOCUMENT &&
                    sig.signatureType != PGPSignature.CANONICAL_TEXT_DOCUMENT
                ) {
                    continue
                }
                sig.init(provider, publicKey)
                sig.update(dataBytes)
                if (sig.verify()) return true
            }
            false
        }.getOrDefault(false)
    }

    fun parseExpectedSha256(sumsText: String, targetAssetName: String = "yt-dlp"): String? {
        val matches = mutableSetOf<String>()
        for (rawLine in sumsText.lineSequence()) {
            val line = rawLine.trim()
            if (line.isEmpty()) continue
            val match = sha256LineRegex.matchEntire(line) ?: continue
            val hash = match.groupValues[1].lowercase()
            val fileName = match.groupValues[2].trim()
            if (fileName == targetAssetName) {
                matches.add(hash)
            }
        }
        return matches.singleOrNull()
    }

    fun verifyFileSha256(file: File, expectedHex: String): Boolean {
        if (!file.exists() || !file.isFile) return false
        val expectedBytes = hexToBytes(expectedHex) ?: return false
        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { input ->
            val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
            while (true) {
                val read = input.read(buffer)
                if (read < 0) break
                digest.update(buffer, 0, read)
            }
        }
        val actualBytes = digest.digest()
        return MessageDigest.isEqual(actualBytes, expectedBytes)
    }

    fun isValidReleaseTag(tag: String): Boolean = versionTagRegex.matches(tag.trim())

    fun isAllowedDownloadHost(host: String): Boolean {
        val h = host.lowercase().trimEnd('.')
        return h == "api.github.com" ||
            h == "github.com" ||
            h == "objects.githubusercontent.com" ||
            h == "release-assets.githubusercontent.com"
    }

    fun isNewerOrEqualTag(candidateTag: String, currentTag: String?): Boolean {
        if (currentTag.isNullOrBlank()) return true
        if (!isValidReleaseTag(currentTag)) return true
        val cParts = candidateTag.split('.').mapNotNull { it.toIntOrNull() }
        val oParts = currentTag.split('.').mapNotNull { it.toIntOrNull() }
        val maxLen = maxOf(cParts.size, oParts.size)
        for (i in 0 until maxLen) {
            val c = cParts.getOrElse(i) { 0 }
            val o = oParts.getOrElse(i) { 0 }
            if (c != o) return c > o
        }
        return true
    }

    private fun hexToBytes(hex: String): ByteArray? {
        if (hex.length != 64) return null
        return runCatching {
            ByteArray(32) { idx ->
                hex.substring(idx * 2, idx * 2 + 2).toInt(16).toByte()
            }
        }.getOrNull()
    }
}

/**
 * Cryptographically verified in-app yt-dlp updater:
 * 1. Downloads SHA2-256SUMS, SHA2-256SUMS.sig, and yt-dlp over HTTPS from allowlisted GitHub hosts.
 * 2. Verifies detached OpenPGP signature against the pinned official yt-dlp public key.
 * 3. Verifies SHA-256 digest of the downloaded yt-dlp binary in constant time.
 * 4. Checks release version tag against rollback.
 * 5. Atomically swaps noBackupFilesDir/youtubedl-android/yt-dlp/yt-dlp (preserving the old binary on any error).
 */
class VerifiedYtDlpUpdater(
    private val context: Context,
    private val logStore: DebugLogStore
) {
    private val json = Json { ignoreUnknownKeys = true }

    fun update(): Result<String> = runCatching {
        val currentVersion = readInstalledVersion()
        val releaseMetaBytes = downloadToBytes(LATEST_RELEASE_API_URL, MAX_METADATA_BYTES)
        val releaseObj = json.parseToJsonElement(releaseMetaBytes.toString(Charsets.UTF_8)).jsonObject
        val tagName = releaseObj["tag_name"]?.jsonPrimitive?.content?.trim()
            ?: error("Tag rilis yt-dlp tidak ditemukan.")
        require(YtDlpVerifier.isValidReleaseTag(tagName)) {
            "Format tag rilis tidak valid: $tagName"
        }
        if (currentVersion == tagName) {
            logStore.log("UPDATE", "Engine sudah versi terbaru ($tagName)")
            return@runCatching tagName
        }
        require(YtDlpVerifier.isNewerOrEqualTag(tagName, currentVersion)) {
            "Versi rilis ($tagName) lebih lama dari versi aktif ($currentVersion); pembaruan ditolak."
        }

        val assets = releaseObj["assets"]?.jsonArray ?: error("Daftar aset rilis kosong.")
        val assetUrls = mutableMapOf<String, String>()
        for (asset in assets) {
            val obj = asset.jsonObject
            val name = obj["name"]?.jsonPrimitive?.content ?: continue
            val url = obj["browser_download_url"]?.jsonPrimitive?.content ?: continue
            if (name == ASSET_BINARY || name == ASSET_SUMS || name == ASSET_SIG) {
                assetUrls[name] = url
            }
        }

        val binaryUrl = assetUrls[ASSET_BINARY] ?: error("Aset yt-dlp tidak ditemukan di rilis $tagName.")
        val sumsUrl = assetUrls[ASSET_SUMS] ?: error("Aset SHA2-256SUMS tidak ditemukan di rilis $tagName.")
        val sigUrl = assetUrls[ASSET_SIG] ?: error("Aset SHA2-256SUMS.sig tidak ditemukan di rilis $tagName.")

        val tempDir = File(context.noBackupFilesDir, "ytdlp_update_tmp").apply {
            if (exists()) deleteRecursively()
            mkdirs()
        }

        try {
            // 1. Download checksum manifest & detached signature
            val sumsBytes = downloadToBytes(sumsUrl, MAX_SUMS_BYTES)
            val sigBytes = downloadToBytes(sigUrl, MAX_SIG_BYTES)

            // 2. Verify OpenPGP signature against pinned yt-dlp public key
            val pinnedKey = context.resources.openRawResource(R.raw.yt_dlp_public_key).use { stream ->
                YtDlpVerifier.loadPinnedPublicKey(stream)
            }
            require(YtDlpVerifier.verifyDetachedSignature(sumsBytes, sigBytes, pinnedKey)) {
                "Verifikasi tanda tangan PGP SHA2-256SUMS gagal! Pembaruan dibatalkan."
            }

            // 3. Parse expected SHA-256 for yt-dlp binary from verified manifest
            val expectedHash = YtDlpVerifier.parseExpectedSha256(
                sumsText = sumsBytes.toString(Charsets.UTF_8),
                targetAssetName = ASSET_BINARY
            ) ?: error("Checksum untuk yt-dlp tidak ditemukan di SHA2-256SUMS.")

            // 4. Download binary to isolated temp file and verify SHA-256
            val tempBinary = File(tempDir, "yt-dlp.new")
            downloadToFile(binaryUrl, tempBinary, MAX_BINARY_BYTES)
            require(YtDlpVerifier.verifyFileSha256(tempBinary, expectedHash)) {
                "Verifikasi SHA-256 binary yt-dlp gagal! Pembaruan dibatalkan."
            }

            // 5. Atomically replace the active binary used by youtubedl-android
            // (YoutubeDLUpdater.getYoutubeDLDir resolves to noBackupFilesDir/youtubedl-android/yt-dlp,
            // and the executable itself lives at noBackupFilesDir/youtubedl-android/yt-dlp/yt-dlp).
            val targetDir = File(File(context.noBackupFilesDir, "youtubedl-android"), ASSET_BINARY).apply {
                mkdirs()
            }
            val targetBinary = File(targetDir, ASSET_BINARY)
            val backupBinary = File(targetDir, "$ASSET_BINARY.bak")
            if (backupBinary.exists()) backupBinary.delete()

            runCatching { Os.chmod(tempBinary.absolutePath, 0b111_000_000) } // 0700
            tempBinary.setExecutable(true, true)

            if (targetBinary.exists()) {
                require(targetBinary.renameTo(backupBinary)) {
                    "Gagal mencadangkan binary yt-dlp lama."
                }
            }
            if (!tempBinary.renameTo(targetBinary)) {
                val copyOk = runCatching {
                    tempBinary.copyTo(targetBinary, overwrite = true)
                    runCatching { Os.chmod(targetBinary.absolutePath, 0b111_000_000) }
                    targetBinary.setExecutable(true, true)
                }.isSuccess
                if (!copyOk) {
                    if (backupBinary.exists()) backupBinary.renameTo(targetBinary)
                    error("Gagal mengganti binary yt-dlp aktif.")
                }
            }
            if (backupBinary.exists()) backupBinary.delete()

            saveInstalledVersion(tagName)
            logStore.log("UPDATE", "Engine yt-dlp berhasil diperbarui & terverifikasi PGP+SHA256 ke versi $tagName")
            tagName
        } finally {
            tempDir.deleteRecursively()
        }
    }

    private fun readInstalledVersion(): String? {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(PREF_VERSION, null)
    }

    private fun saveInstalledVersion(tagName: String) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(PREF_VERSION, tagName)
            .putString(PREF_VERSION_NAME, tagName)
            .apply()
    }

    private fun downloadToBytes(rawUrl: String, maxBytes: Long): ByteArray {
        val conn = openSafeHttpsConnection(rawUrl)
        try {
            conn.inputStream.use { input ->
                val out = java.io.ByteArrayOutputStream()
                val buf = ByteArray(DEFAULT_BUFFER_SIZE)
                var total = 0L
                while (true) {
                    val read = input.read(buf)
                    if (read < 0) break
                    total += read
                    require(total <= maxBytes) { "Ukuran unduhan melebihi batas keamanan." }
                    out.write(buf, 0, read)
                }
                return out.toByteArray()
            }
        } finally {
            conn.disconnect()
        }
    }

    private fun downloadToFile(rawUrl: String, destination: File, maxBytes: Long) {
        val conn = openSafeHttpsConnection(rawUrl)
        try {
            conn.inputStream.use { input ->
                FileOutputStream(destination).use { output ->
                    val buf = ByteArray(DEFAULT_BUFFER_SIZE)
                    var total = 0L
                    while (true) {
                        val read = input.read(buf)
                        if (read < 0) break
                        total += read
                        require(total <= maxBytes) { "Ukuran binary yt-dlp melebihi batas keamanan." }
                        output.write(buf, 0, read)
                    }
                    output.flush()
                }
            }
        } finally {
            conn.disconnect()
        }
    }

    private fun openSafeHttpsConnection(initialUrl: String): HttpURLConnection {
        var currentUrl = initialUrl
        repeat(MAX_REDIRECTS + 1) {
            val uri = URI(currentUrl)
            require(uri.scheme?.lowercase() == "https") { "Pembaruan hanya diizinkan lewat HTTPS." }
            require(uri.userInfo == null) { "URL pembaruan tidak boleh memuat kredensial." }
            val host = uri.host ?: error("Host pembaruan tidak valid.")
            require(YtDlpVerifier.isAllowedDownloadHost(host)) { "Host pembaruan tidak diizinkan: $host" }

            val conn = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                instanceFollowRedirects = false
                connectTimeout = 15_000
                readTimeout = 30_000
                setRequestProperty("User-Agent", "Nido-Android-Updater/0.1")
                if (host.equals("api.github.com", ignoreCase = true)) {
                    setRequestProperty("Accept", "application/vnd.github+json")
                }
            }

            val code = conn.responseCode
            if (code in listOf(301, 302, 303, 307, 308)) {
                val location = conn.getHeaderField("Location")
                conn.disconnect()
                require(!location.isNullOrBlank()) { "Redirect pembaruan kosong." }
                currentUrl = location
            } else if (code in 200..299) {
                return conn
            } else {
                conn.disconnect()
                error("Server pembaruan mengembalikan HTTP $code.")
            }
        }
        error("Terlalu banyak redirect saat memperbarui engine.")
    }

    companion object {
        private const val LATEST_RELEASE_API_URL = "https://api.github.com/repos/yt-dlp/yt-dlp/releases/latest"
        private const val ASSET_BINARY = "yt-dlp"
        private const val ASSET_SUMS = "SHA2-256SUMS"
        private const val ASSET_SIG = "SHA2-256SUMS.sig"
        private const val PREFS_NAME = "youtubedl-android"
        private const val PREF_VERSION = "dlpVersion"
        private const val PREF_VERSION_NAME = "dlpVersionName"
        private const val MAX_REDIRECTS = 5
        private const val MAX_METADATA_BYTES = 512L * 1024L
        private const val MAX_SUMS_BYTES = 256L * 1024L
        private const val MAX_SIG_BYTES = 64L * 1024L
        private const val MAX_BINARY_BYTES = 25L * 1024L * 1024L
    }
}
