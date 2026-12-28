package id.nido.downloader.core

import id.nido.downloader.core.engine.YtDlpRequestBuilder
import id.nido.downloader.core.model.AdvancedOptions
import id.nido.downloader.core.model.DownloadPreset
import id.nido.downloader.core.model.Platform
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class YtDlpRequestBuilderTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun `maps audio mp3 preset with extraction flags`() {
        val outDir = tempFolder.newFolder("mp3")
        val spec = YtDlpRequestBuilder.buildDownloadSpec(
            url = "https://youtu.be/abc",
            preset = DownloadPreset.AUDIO_MP3,
            platform = Platform.YOUTUBE,
            outputDir = outDir
        )
        assertTrue(spec.hasOption("-x"))
        assertEquals("mp3", spec.getOptionValue("--audio-format"))
        assertTrue(spec.hasOption("--embed-thumbnail"))
        assertTrue(spec.hasOption("--add-metadata"))
        assertTrue(spec.hasOption("--continue"))
    }

    @Test
    fun `maps data saver preset to 720p cap`() {
        val selector = YtDlpRequestBuilder.resolveFormatSelector(
            preset = DownloadPreset.DATA_SAVER,
            platform = Platform.YOUTUBE,
            advancedOptions = AdvancedOptions()
        )
        assertTrue(selector.contains("height<=720"))
    }

    @Test
    fun `maps no watermark preset on tiktok`() {
        val selector = YtDlpRequestBuilder.resolveFormatSelector(
            preset = DownloadPreset.NO_WATERMARK,
            platform = Platform.TIKTOK,
            advancedOptions = AdvancedOptions()
        )
        assertTrue(selector.contains("watermark"))
    }

    @Test
    fun `applies advanced options for manual format subtitles aria2c and cookies`() {
        val outDir = tempFolder.newFolder("adv")
        val cookies = tempFolder.newFile("cookies.txt").apply { writeText("# Netscape HTTP Cookie File\n") }

        val spec = YtDlpRequestBuilder.buildDownloadSpec(
            url = "https://www.youtube.com/watch?v=123",
            preset = DownloadPreset.BEST_VIDEO,
            platform = Platform.YOUTUBE,
            outputDir = outDir,
            advancedOptions = AdvancedOptions(
                selectedFormatId = "137",
                downloadSubtitles = true,
                subtitleLanguage = "id,en",
                useLocalCookies = true,
                useAria2c = true
            ),
            cookiesFile = cookies
        )

        assertEquals("137+ba/137/b", spec.getOptionValue("-f"))
        assertTrue(spec.hasOption("--write-subs"))
        assertEquals("id,en", spec.getOptionValue("--sub-langs"))
        assertEquals(cookies.absolutePath, spec.getOptionValue("--cookies"))
        assertEquals("libaria2c.so", spec.getOptionValue("--downloader"))
    }

    @Test
    fun `ignores cookies option when file missing or empty`() {
        val outDir = tempFolder.newFolder("nocookies")
        val missing = File(tempFolder.root, "does-not-exist.txt")

        val spec = YtDlpRequestBuilder.buildDownloadSpec(
            url = "https://www.youtube.com/watch?v=123",
            preset = DownloadPreset.BEST_VIDEO,
            platform = Platform.YOUTUBE,
            outputDir = outDir,
            advancedOptions = AdvancedOptions(useLocalCookies = true),
            cookiesFile = missing
        )

        assertFalse(spec.hasOption("--cookies"))
    }

    @Test
    fun `parses yt-dlp download speed line`() {
        assertEquals(
            "3.45MiB/s",
            YtDlpRequestBuilder.parseSpeed("[download]  45.2% of 20.00MiB at 3.45MiB/s ETA 00:03")
        )
        assertEquals("", YtDlpRequestBuilder.parseSpeed("Merging formats into output.mp4"))
    }
}
