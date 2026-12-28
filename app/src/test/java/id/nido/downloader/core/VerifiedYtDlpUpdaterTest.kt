package id.nido.downloader.core

import id.nido.downloader.core.engine.YtDlpVerifier
import java.io.File
import java.security.MessageDigest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class VerifiedYtDlpUpdaterTest {

    @get:Rule
    val tempDir = TemporaryFolder()

    private fun openPinnedKeyStream() =
        listOf(
            File("src/main/res/raw/yt_dlp_public_key.asc"),
            File("app/src/main/res/raw/yt_dlp_public_key.asc")
        ).first { it.exists() }.inputStream()

    private fun loadFixtureBytes(name: String): ByteArray {
        return requireNotNull(javaClass.classLoader?.getResourceAsStream("ytdlp/$name")) {
            "Test fixture ytdlp/$name missing"
        }.use { it.readBytes() }
    }

    @Test
    fun loadPinnedPublicKey_matchesOfficialFingerprint() {
        val key = openPinnedKeyStream().use { YtDlpVerifier.loadPinnedPublicKey(it) }
        val actualFpr = key.fingerprint.joinToString("") { "%02X".format(it) }
        assertEquals(YtDlpVerifier.PINNED_FINGERPRINT_HEX, actualFpr)
    }

    @Test(expected = IllegalStateException::class)
    fun loadPinnedPublicKey_rejectsWrongFingerprint() {
        openPinnedKeyStream().use {
            YtDlpVerifier.loadPinnedPublicKey(it, "0000000000000000000000000000000000000000")
        }
    }

    @Test
    fun verifyDetachedSignature_acceptsGenuineOfficialReleaseAndRejectsTampering() {
        val key = openPinnedKeyStream().use { YtDlpVerifier.loadPinnedPublicKey(it) }
        val sums = loadFixtureBytes("SHA2-256SUMS")
        val sig = loadFixtureBytes("SHA2-256SUMS.sig")

        assertTrue(YtDlpVerifier.verifyDetachedSignature(sums, sig, key))

        // Flip 1 byte in SHA2-256SUMS
        val tamperedSums = sums.copyOf()
        tamperedSums[0] = (tamperedSums[0].toInt() xor 0x01).toByte()
        assertFalse(YtDlpVerifier.verifyDetachedSignature(tamperedSums, sig, key))

        // Corrupt 1 byte in signature
        val tamperedSig = sig.copyOf()
        tamperedSig[tamperedSig.lastIndex] = (tamperedSig[tamperedSig.lastIndex].toInt() xor 0xFF).toByte()
        assertFalse(YtDlpVerifier.verifyDetachedSignature(sums, tamperedSig, key))

        // Garbage bytes
        assertFalse(YtDlpVerifier.verifyDetachedSignature(sums, "not-a-signature".toByteArray(), key))
    }

    @Test
    fun parseExpectedSha256_extractsExactYtDlpAssetFromOfficialSums() {
        val sumsText = loadFixtureBytes("SHA2-256SUMS").toString(Charsets.UTF_8)
        val hash = YtDlpVerifier.parseExpectedSha256(sumsText, "yt-dlp")
        assertNotNull(hash)
        assertEquals(64, hash!!.length)
        assertTrue(hash.all { it in '0'..'9' || it in 'a'..'f' })
    }

    @Test
    fun parseExpectedSha256_handlesBinaryStarPrefixIgnoresOtherAssetsAndRejectsConflicts() {
        val h1 = "a".repeat(64)
        val h2 = "b".repeat(64)
        val sample = """
            $h2  yt-dlp.exe
            $h2  yt-dlp_linux
            $h1 *yt-dlp
        """.trimIndent()
        assertEquals(h1, YtDlpVerifier.parseExpectedSha256(sample, "yt-dlp"))

        val missing = "$h2  yt-dlp.exe\n"
        assertNull(YtDlpVerifier.parseExpectedSha256(missing, "yt-dlp"))

        val conflicting = """
            $h1  yt-dlp
            $h2  yt-dlp
        """.trimIndent()
        assertNull(YtDlpVerifier.parseExpectedSha256(conflicting, "yt-dlp"))
    }

    @Test
    fun verifyFileSha256_checksExactDigest() {
        val file = tempDir.newFile("yt-dlp")
        val content = "fake-yt-dlp-binary-payload".toByteArray()
        file.writeBytes(content)
        val expected = MessageDigest.getInstance("SHA-256")
            .digest(content)
            .joinToString("") { "%02x".format(it) }

        assertTrue(YtDlpVerifier.verifyFileSha256(file, expected))
        assertTrue(YtDlpVerifier.verifyFileSha256(file, expected.uppercase()))

        file.writeBytes("tampered-payload".toByteArray())
        assertFalse(YtDlpVerifier.verifyFileSha256(file, expected))
        assertFalse(YtDlpVerifier.verifyFileSha256(file, "bad-hash"))
    }

    @Test
    fun releaseTagValidationAndRollbackProtection() {
        assertTrue(YtDlpVerifier.isValidReleaseTag("2026.12.12"))
        assertTrue(YtDlpVerifier.isValidReleaseTag("2026.12.12.1"))
        assertFalse(YtDlpVerifier.isValidReleaseTag("v2026.12.12"))
        assertFalse(YtDlpVerifier.isValidReleaseTag("../2026.12.12"))
        assertFalse(YtDlpVerifier.isValidReleaseTag("latest"))

        assertTrue(YtDlpVerifier.isNewerOrEqualTag("2026.12.12", null))
        assertTrue(YtDlpVerifier.isNewerOrEqualTag("2026.12.12", "2026.11.01"))
        assertTrue(YtDlpVerifier.isNewerOrEqualTag("2026.12.12", "2026.12.12"))
        assertTrue(YtDlpVerifier.isNewerOrEqualTag("2026.12.12.1", "2026.12.12"))
        assertFalse(YtDlpVerifier.isNewerOrEqualTag("2026.11.01", "2026.12.12"))
        assertFalse(YtDlpVerifier.isNewerOrEqualTag("2026.12.12", "2026.12.12.1"))
    }

    @Test
    fun allowedDownloadHost_permitsOnlyOfficialGitHubHosts() {
        assertTrue(YtDlpVerifier.isAllowedDownloadHost("api.github.com"))
        assertTrue(YtDlpVerifier.isAllowedDownloadHost("github.com"))
        assertTrue(YtDlpVerifier.isAllowedDownloadHost("objects.githubusercontent.com"))
        assertTrue(YtDlpVerifier.isAllowedDownloadHost("release-assets.githubusercontent.com"))
        assertTrue(YtDlpVerifier.isAllowedDownloadHost("API.GITHUB.COM."))

        assertFalse(YtDlpVerifier.isAllowedDownloadHost("evil.com"))
        assertFalse(YtDlpVerifier.isAllowedDownloadHost("github.com.evil.com"))
        assertFalse(YtDlpVerifier.isAllowedDownloadHost("raw.githubusercontent.com"))
        assertFalse(YtDlpVerifier.isAllowedDownloadHost("127.0.0.1"))
    }
}
