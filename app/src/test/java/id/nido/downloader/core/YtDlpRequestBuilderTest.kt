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

    @Test
    fun `maps clip range to download sections disables aria2c and continue and adds filename tag`() {
        val outDir = tempFolder.newFolder("clip")
        val spec = YtDlpRequestBuilder.buildDownloadSpec(
            url = "https://www.youtube.com/watch?v=abc",
            preset = DownloadPreset.BEST_VIDEO,
            platform = Platform.YOUTUBE,
            outputDir = outDir,
            advancedOptions = AdvancedOptions(
                clipRange = id.nido.downloader.core.model.ClipRange(300L, 600L),
                useAria2c = true
            )
        )

        assertEquals("*300-600", spec.getOptionValue("--download-sections"))
        assertFalse(spec.hasOption("--force-keyframes-at-cuts"))
        assertFalse(spec.hasOption("--downloader"))
        assertFalse(spec.hasOption("--continue"))
        assertTrue(spec.getOptionValue("-o").orEmpty().contains("[05m00s-10m00s]"))
    }

    @Test
    fun `applies force keyframes at cuts only for non-audio clips`() {
        val outDir = tempFolder.newFolder("clip_precise")
        val videoSpec = YtDlpRequestBuilder.buildDownloadSpec(
            url = "https://www.youtube.com/watch?v=abc",
            preset = DownloadPreset.BEST_VIDEO,
            platform = Platform.YOUTUBE,
            outputDir = outDir,
            advancedOptions = AdvancedOptions(
                clipRange = id.nido.downloader.core.model.ClipRange(60L, 120L),
                forceKeyframesAtCuts = true
            )
        )
        assertTrue(videoSpec.hasOption("--force-keyframes-at-cuts"))

        val audioSpec = YtDlpRequestBuilder.buildDownloadSpec(
            url = "https://www.youtube.com/watch?v=abc",
            preset = DownloadPreset.AUDIO_MP3,
            platform = Platform.YOUTUBE,
            outputDir = outDir,
            advancedOptions = AdvancedOptions(
                clipRange = id.nido.downloader.core.model.ClipRange(60L, 120L),
                forceKeyframesAtCuts = true
            )
        )
        assertFalse(audioSpec.hasOption("--force-keyframes-at-cuts"))
        assertEquals("*60-120", audioSpec.getOptionValue("--download-sections"))
        assertTrue(audioSpec.hasOption("-x"))
    }

    @Test
    fun `parses ffmpeg time and speed progress line`() {
        val parsed = YtDlpRequestBuilder.parseFfmpegProgress(
            "frame= 120 fps=40 q=-1.0 size= 5120kB time=00:01:30.50 bitrate= 460.0kbits/s speed=2.4x"
        )
        assertEquals(90.5, parsed!!.elapsedSeconds, 0.01)
        assertEquals("2.4x", parsed.speedText)
        assertEquals(2.4, parsed.speedMultiplier!!, 0.01)
        assertEquals(null, YtDlpRequestBuilder.parseFfmpegProgress("size=0kB time=N/A bitrate=N/A"))
    }
}
