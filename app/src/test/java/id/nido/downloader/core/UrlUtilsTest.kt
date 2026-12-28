package id.nido.downloader.core

import id.nido.downloader.core.model.Platform
import id.nido.downloader.core.util.PlatformDetector
import id.nido.downloader.core.util.UrlValidator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UrlUtilsTest {

    @Test
    fun `extracts single url from share sheet text`() {
        val raw = "Cek video keren ini! https://youtu.be/dQw4w9WgXcQ?si=abc123 mantap banget"
        assertEquals("https://youtu.be/dQw4w9WgXcQ?si=abc123", UrlValidator.extractFirstUrl(raw))
    }

    @Test
    fun `extracts multiple unique urls and trims trailing punctuation`() {
        val raw = """
            Lihat ini https://www.tiktok.com/@user/video/123456.
            Sama ini (https://www.instagram.com/reel/ABC123/),
            dan duplikat https://www.tiktok.com/@user/video/123456
        """.trimIndent()
        val urls = UrlValidator.extractUrls(raw)
        assertEquals(
            listOf(
                "https://www.tiktok.com/@user/video/123456",
                "https://www.instagram.com/reel/ABC123/"
            ),
            urls
        )
    }

    @Test
    fun `rejects invalid and non-http schemes safely`() {
        assertFalse(UrlValidator.isValidHttpUrl(""))
        assertFalse(UrlValidator.isValidHttpUrl("bukan link"))
        assertFalse(UrlValidator.isValidHttpUrl("ftp://example.com/file.mp4"))
        assertFalse(UrlValidator.isValidHttpUrl("javascript:alert(1)"))
        assertNull(UrlValidator.extractFirstUrl("tidak ada url di sini"))
        assertTrue(UrlValidator.isValidHttpUrl("https://x.com/nido/status/1"))
    }

    @Test
    fun `detects five major platforms and falls back to other`() {
        assertEquals(Platform.YOUTUBE, PlatformDetector.detect("https://youtu.be/abc"))
        assertEquals(Platform.YOUTUBE, PlatformDetector.detect("https://m.youtube.com/watch?v=abc"))
        assertEquals(Platform.TIKTOK, PlatformDetector.detect("https://vt.tiktok.com/ZS123/"))
        assertEquals(Platform.INSTAGRAM, PlatformDetector.detect("https://www.instagram.com/reel/xyz/"))
        assertEquals(Platform.X, PlatformDetector.detect("https://x.com/user/status/999"))
        assertEquals(Platform.X, PlatformDetector.detect("https://twitter.com/user/status/999"))
        assertEquals(Platform.FACEBOOK, PlatformDetector.detect("https://fb.watch/abcd/"))
        assertEquals(Platform.OTHER, PlatformDetector.detect("https://vimeo.com/123456"))
    }
}
