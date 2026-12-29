package id.nido.downloader.core

import id.nido.downloader.core.error.IndonesianErrorMapper
import id.nido.downloader.core.model.ErrorAction
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class IndonesianErrorMapperTest {

    @Test
    fun `maps private video to friendly Indonesian message with advanced action`() {
        val mapped = IndonesianErrorMapper.map("ERROR: Private video. Sign in if you've been granted access")
        assertEquals("Konten ini privat", mapped.title)
        assertEquals(ErrorAction.OPEN_ADVANCED, mapped.suggestedAction)
        assertTrue(mapped.message.contains("privat"))
    }

    @Test
    fun `maps extractor failure to update engine suggestion`() {
        val mapped = IndonesianErrorMapper.map("ERROR: Unable to extract nsig function")
        assertEquals("Engine perlu diperbarui", mapped.title)
        assertEquals(ErrorAction.UPDATE_ENGINE, mapped.suggestedAction)
    }

    @Test
    fun `maps disk full error cleanly`() {
        val mapped = IndonesianErrorMapper.map("OSError: [Errno 28] No space left on device")
        assertEquals("Ruang penyimpanan penuh", mapped.title)
    }

    @Test
    fun `maps drm protected content with no retry action`() {
        val mapped = IndonesianErrorMapper.map("This video is protected by DRM")
        assertEquals("Konten dilindungi", mapped.title)
        assertEquals(ErrorAction.NONE, mapped.suggestedAction)
    }

    @Test
    fun `maps network timeout cleanly`() {
        val mapped = IndonesianErrorMapper.map("Unable to resolve host example.com: No address associated with hostname")
        assertEquals("Koneksi internet bermasalah", mapped.title)
        assertEquals(ErrorAction.RETRY, mapped.suggestedAction)
    }

    @Test
    fun `maps download-sections failure to clip trim message`() {
        val mapped = IndonesianErrorMapper.map("ERROR: --download-sections failed: invalid duration")
        assertEquals("Potong durasi gagal", mapped.title)
        assertEquals(ErrorAction.RETRY, mapped.suggestedAction)
        assertTrue(mapped.message.contains("dipotong"))
    }
}
