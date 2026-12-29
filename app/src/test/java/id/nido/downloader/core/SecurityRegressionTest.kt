package id.nido.downloader.core

import id.nido.downloader.core.engine.YtDlpRequestBuilder
import id.nido.downloader.core.error.IndonesianErrorMapper
import id.nido.downloader.core.logging.SecretRedactor
import id.nido.downloader.core.model.AdvancedOptions
import id.nido.downloader.core.model.DownloadPreset
import id.nido.downloader.core.model.Platform
import id.nido.downloader.core.storage.CookiesStore
import id.nido.downloader.core.storage.FilenameSanitizer
import id.nido.downloader.core.util.PlatformDetector
import id.nido.downloader.core.util.UrlValidator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SecurityRegressionTest {

    @Test
    fun `redacts multi-value cookies bearer tokens userinfo and url query secrets`() {
        val raw = """
            Cookie: sid=abc123; csrf=xyz789; theme=dark
            Set-Cookie: session=topsecret; HttpOnly; Secure
            Authorization: Bearer eyJhbGciOiJIUzI1NiJ9.payload.sig
            Fetching https://alice:hunter2@example.com/watch?v=1&token=SECRET_TOK&sig=SIGVAL&keep=ok
            .youtube.com	TRUE	/	TRUE	1893456000	SID	cookie_value_here
        """.trimIndent()

        val redacted = SecretRedactor.redact(raw)
        assertFalse(redacted.contains("abc123"))
        assertFalse(redacted.contains("xyz789"))
        assertFalse(redacted.contains("topsecret"))
        assertFalse(redacted.contains("eyJhbGciOiJIUzI1NiJ9"))
        assertFalse(redacted.contains("hunter2"))
        assertFalse(redacted.contains("SECRET_TOK"))
        assertFalse(redacted.contains("SIGVAL"))
        assertFalse(redacted.contains("cookie_value_here"))
        assertTrue(redacted.contains("keep=ok"))
    }

    @Test
    fun `sanitizes url for logs stripping userinfo query and fragment`() {
        assertEquals(
            "https://example.com/video/123",
            SecretRedactor.sanitizeUrlForLog("https://user:pass@example.com/video/123?token=abc#frag")
        )
    }

    @Test
    fun `error mapper redacts secrets from technicalDetail and truncates`() {
        val huge = "ERROR: Cookie: a=1; b=2; " + "x".repeat(800) + " https://example.com/v?access_token=MY_SECRET"
        val mapped = IndonesianErrorMapper.map(huge)
        assertFalse(mapped.technicalDetail.contains("a=1"))
        assertFalse(mapped.technicalDetail.contains("b=2"))
        assertFalse(mapped.technicalDetail.contains("MY_SECRET"))
        assertTrue(mapped.technicalDetail.length <= 520)
    }

    @Test
    fun `url validator blocks loopback private link-local userinfo and oversized inputs`() {
        assertFalse(UrlValidator.isValidHttpUrl("http://127.0.0.1:8080/admin"))
        assertFalse(UrlValidator.isValidHttpUrl("http://192.168.1.1/status"))
        assertFalse(UrlValidator.isValidHttpUrl("http://10.0.0.5/api"))
        assertFalse(UrlValidator.isValidHttpUrl("http://172.16.0.1/secret"))
        assertFalse(UrlValidator.isValidHttpUrl("http://169.254.169.254/latest/meta-data/"))
        assertFalse(UrlValidator.isValidHttpUrl("http://0.0.0.0/"))
        assertFalse(UrlValidator.isValidHttpUrl("http://[::ffff:127.0.0.1]/"))
        assertFalse(UrlValidator.isValidHttpUrl("https://user:pass@example.com/video"))
        assertFalse(UrlValidator.isValidHttpUrl("http://localhost.localdomain/x"))
        assertTrue(UrlValidator.isValidHttpUrl("https://www.youtube.com/watch?v=dQw4w9WgXcQ"))

        val manyUrls = (1..250).joinToString("\n") { "https://example.com/v/$it" }
        assertEquals(UrlValidator.MAX_EXTRACTED_URLS, UrlValidator.extractUrls(manyUrls).size)
    }

    @Test
    fun `thumbnail url strictly requires public https without userinfo`() {
        assertTrue(UrlValidator.isSafeThumbnailUrl("https://i.ytimg.com/vi/abc/hqdefault.jpg"))
        assertFalse(UrlValidator.isSafeThumbnailUrl("http://i.ytimg.com/vi/abc/hqdefault.jpg"))
        assertFalse(UrlValidator.isSafeThumbnailUrl("file:///data/data/id.nido.downloader/files/cookies/cookies.txt"))
        assertFalse(UrlValidator.isSafeThumbnailUrl("content://id.nido.downloader.fileprovider/app_files/cookies.txt"))
        assertFalse(UrlValidator.isSafeThumbnailUrl("https://192.168.1.1/thumb.jpg"))
        assertFalse(UrlValidator.isSafeThumbnailUrl("https://user:pass@i.ytimg.com/thumb.jpg"))
    }

    @Test
    fun `platform detector avoids substring host spoofing`() {
        assertEquals(Platform.OTHER, PlatformDetector.detect("https://evil-youtube.com/watch?v=1"))
        assertEquals(Platform.YOUTUBE, PlatformDetector.detect("https://m.youtube.com/watch?v=1"))
        assertEquals(Platform.OTHER, PlatformDetector.detect("https://not-tiktok.com/@a/video/1"))
    }

    @Test
    fun `filename sanitizer strips unicode bidi overrides and allowlists extensions`() {
        val spoofed = "video\u202E4pm.exe"
        val cleaned = FilenameSanitizer.sanitize(spoofed)
        assertFalse(cleaned.contains('\u202E'))

        assertEquals("mp4", FilenameSanitizer.sanitizeExtension("MP4"))
        assertEquals("mp3", FilenameSanitizer.sanitizeExtension(".mp3"))
        assertNull(FilenameSanitizer.sanitizeExtension("apk"))
        assertNull(FilenameSanitizer.sanitizeExtension("html"))
        assertNull(FilenameSanitizer.sanitizeExtension("sh"))
        assertNull(FilenameSanitizer.sanitizeExtension("svg"))
        assertNull(FilenameSanitizer.sanitizeExtension("mp4\u202E"))
        assertNotNull(FilenameSanitizer.sanitizeExtension("webm"))
    }

    @Test
    fun `request builder allowlists subtitle languages and strips leading dashes from format id`() {
        assertEquals("id,en", YtDlpRequestBuilder.sanitizeSubtitleLanguages("id,en"))
        assertEquals("id,en", YtDlpRequestBuilder.sanitizeSubtitleLanguages("--exec evil"))
        assertEquals("id,en", YtDlpRequestBuilder.sanitizeSubtitleLanguages(".*(a+)+$"))
        assertEquals("id,en", YtDlpRequestBuilder.sanitizeSubtitleLanguages("a".repeat(80)))

        val selector = YtDlpRequestBuilder.resolveFormatSelector(
            preset = DownloadPreset.BEST_VIDEO,
            platform = Platform.YOUTUBE,
            advancedOptions = AdvancedOptions(selectedFormatId = "--137")
        )
        assertEquals("137+ba/137/b", selector)
    }

    @Test
    fun `cookies validator accepts netscape format and rejects arbitrary text`() {
        val valid = "# Netscape HTTP Cookie File\n.youtube.com\tTRUE\t/\tTRUE\t1893456000\tSID\tval"
        assertTrue(CookiesStore.isValidNetscapeCookies(valid))
        assertFalse(CookiesStore.isValidNetscapeCookies("hello world not cookies"))
        assertFalse(CookiesStore.isValidNetscapeCookies(""))
    }

    @Test
    fun `clip range strictly prevents flag injection and unsafe filename characters`() {
        assertNull(id.nido.downloader.core.util.Formatters.parseTimestampToSeconds("05:00;id"))
        assertNull(id.nido.downloader.core.util.Formatters.parseTimestampToSeconds("--exec=evil"))
        val arg = id.nido.downloader.core.model.ClipRange(300L, 600L).toYtDlpSectionArg()
        assertEquals("*300-600", arg)
        assertFalse(arg.startsWith("-"))
        val tag = id.nido.downloader.core.util.Formatters.formatClipFilenameTag(
            id.nido.downloader.core.model.ClipRange(300L, 600L)
        )
        assertEquals("05m00s-10m00s", tag)
        assertFalse(tag.contains('/'))
        assertFalse(tag.contains(':'))
    }
}
