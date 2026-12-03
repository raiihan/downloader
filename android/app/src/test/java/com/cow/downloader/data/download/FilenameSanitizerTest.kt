package com.cow.downloader.data.download

import com.cow.downloader.domain.model.VideoQuality
import org.junit.Assert.assertEquals
import org.junit.Test

class FilenameSanitizerTest {

    @Test
    fun `strips illegal characters and appends quality and extension`() {
        val result = FilenameSanitizer.buildSafeFileName(
            rawTitle = "My: Cool / Video? *2026*",
            quality = VideoQuality.HD_720P,
            mimeType = "video/mp4"
        )
        assertEquals("My Cool Video 2026_720p.mp4", result)
    }

    @Test
    fun `falls back to default filename when title is blank`() {
        val result = FilenameSanitizer.buildSafeFileName(
            rawTitle = "   ///   ",
            quality = VideoQuality.SD_480P,
            mimeType = "video/webm"
        )
        assertEquals("cow_video_480p.webm", result)
    }
}
