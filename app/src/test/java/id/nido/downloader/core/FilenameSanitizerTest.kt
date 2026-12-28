package id.nido.downloader.core

import id.nido.downloader.core.model.Platform
import id.nido.downloader.core.storage.FilenameSanitizer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FilenameSanitizerTest {

    @Test
    fun `removes illegal characters and path traversal`() {
        val result = FilenameSanitizer.sanitize("../Video: Terbaik* 2026? <HD>|ok")
        assertFalse(result.contains(".."))
        assertFalse(result.contains("/"))
        assertFalse(result.contains(":"))
        assertFalse(result.contains("*"))
        assertFalse(result.contains("?"))
        assertFalse(result.contains("<"))
        assertFalse(result.contains(">"))
        assertFalse(result.contains("|"))
    }

    @Test
    fun `truncates overly long names and handles blank input`() {
        val longName = "a".repeat(250)
        assertTrue(FilenameSanitizer.sanitize(longName).length <= 110)
        assertEquals("nido_media", FilenameSanitizer.sanitize("   ///   "))
    }

    @Test
    fun `builds relative folder respecting platform subfolder flag`() {
        assertEquals("Nido", FilenameSanitizer.buildRelativeFolder(Platform.YOUTUBE, false))
        assertEquals("Nido/TikTok", FilenameSanitizer.buildRelativeFolder(Platform.TIKTOK, true))
    }

    @Test
    fun `resolves common media mime types`() {
        assertEquals("video/mp4", FilenameSanitizer.resolveMimeType("klip.mp4"))
        assertEquals("audio/mpeg", FilenameSanitizer.resolveMimeType("lagu.mp3"))
        assertEquals("audio/mp4", FilenameSanitizer.resolveMimeType("audio.m4a"))
    }
}
