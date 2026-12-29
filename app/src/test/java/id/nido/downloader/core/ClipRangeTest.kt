package id.nido.downloader.core

import id.nido.downloader.core.model.AdvancedOptions
import id.nido.downloader.core.model.ClipRange
import id.nido.downloader.core.util.Formatters
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ClipRangeTest {

    @Test
    fun `parses valid timestamp formats`() {
        assertEquals(300L, Formatters.parseTimestampToSeconds("05:00"))
        assertEquals(300L, Formatters.parseTimestampToSeconds("5:00"))
        assertEquals(3930L, Formatters.parseTimestampToSeconds("1:05:30"))
        assertEquals(45L, Formatters.parseTimestampToSeconds("45"))
        assertEquals(90L, Formatters.parseTimestampToSeconds(" 90 "))
    }

    @Test
    fun `rejects invalid or unsafe timestamps`() {
        assertNull(Formatters.parseTimestampToSeconds(""))
        assertNull(Formatters.parseTimestampToSeconds("abc"))
        assertNull(Formatters.parseTimestampToSeconds("05:99"))
        assertNull(Formatters.parseTimestampToSeconds("1:75:00"))
        assertNull(Formatters.parseTimestampToSeconds("-10"))
        assertNull(Formatters.parseTimestampToSeconds("05:00 --exec"))
        assertNull(Formatters.parseTimestampToSeconds("99999999"))
    }

    @Test
    fun `validates clip range bounds against total duration`() {
        assertTrue(ClipRange(300L, 600L).isValid(totalDurationSeconds = 1200L))
        assertTrue(ClipRange(0L, 600L).isValid(totalDurationSeconds = 1200L))
        assertTrue(ClipRange(300L, 600L).isValid(totalDurationSeconds = null))

        assertFalse(ClipRange(-1L, 10L).isValid(totalDurationSeconds = 1200L))
        assertFalse(ClipRange(600L, 600L).isValid(totalDurationSeconds = 1200L))
        assertFalse(ClipRange(700L, 600L).isValid(totalDurationSeconds = 1200L))
        assertFalse(ClipRange(300L, 1201L).isValid(totalDurationSeconds = 1200L))
        // Full video range (0..totalDuration) is treated as no clip.
        assertFalse(ClipRange(0L, 1200L).isValid(totalDurationSeconds = 1200L))
    }

    @Test
    fun `formats labels and safe filename tags without colons`() {
        val shortClip = ClipRange(300L, 600L)
        assertEquals("05:00–10:00", Formatters.formatClipRangeLabel(shortClip))
        assertEquals("05m00s-10m00s", Formatters.formatClipFilenameTag(shortClip))
        assertFalse(Formatters.formatClipFilenameTag(shortClip).contains(':'))

        val longClip = ClipRange(3900L, 4205L)
        assertEquals("1:05:00–1:10:05", Formatters.formatClipRangeLabel(longClip))
        assertEquals("1h05m00s-1h10m05s", Formatters.formatClipFilenameTag(longClip))
    }

    @Test
    fun `estimates clipped file size proportionally`() {
        val fullSize = 200_000_000L
        assertEquals(
            50_000_000L,
            Formatters.estimateClippedSizeBytes(fullSize, totalDurationSeconds = 1200L, clipRange = ClipRange(300L, 600L))
        )
        assertEquals(
            fullSize,
            Formatters.estimateClippedSizeBytes(fullSize, totalDurationSeconds = 1200L, clipRange = null)
        )
        assertNull(Formatters.estimateClippedSizeBytes(null, totalDurationSeconds = 1200L, clipRange = ClipRange(300L, 600L)))
    }

    @Test
    fun `decodes clip range from serialized advanced options json safely`() {
        val encoded = Json.encodeToString(AdvancedOptions(clipRange = ClipRange(300L, 600L)))
        assertEquals(ClipRange(300L, 600L), AdvancedOptions.decodeClipRange(encoded))
        assertNull(AdvancedOptions.decodeClipRange("{}"))
        assertNull(AdvancedOptions.decodeClipRange("not-json"))
        assertNull(AdvancedOptions.decodeClipRange(Json.encodeToString(AdvancedOptions(clipRange = ClipRange(600L, 300L)))))
    }
}
