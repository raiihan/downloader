package com.cow.downloader.data.source

import com.cow.downloader.domain.model.SupportedPlatform
import com.cow.downloader.domain.model.VideoQuality
import com.cow.downloader.domain.source.MediaInspectionResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AuthorizedMediaParserTest {

    @Test
    fun `parses authorized streams sorted descending and excludes non-https urls`() {
        val json = """
            {
              "title": "Sample Creative Commons Clip",
              "download_permitted": true,
              "streams": [
                { "height": 360, "url": "https://cdn.example.org/360.mp4", "mime_type": "video/mp4", "size_bytes": 5242880 },
                { "height": 720, "url": "https://cdn.example.org/720.mp4", "mime_type": "video/mp4", "size_bytes": 15728640 },
                { "height": 480, "url": "http://insecure.example.org/480.mp4", "mime_type": "video/mp4", "size_bytes": 8388608 }
              ]
            }
        """.trimIndent()

        val result = AuthorizedMediaResponseParser.parse(json, SupportedPlatform.YOUTUBE)
        assertTrue(result is MediaInspectionResult.Available)
        val metadata = (result as MediaInspectionResult.Available).metadata

        assertEquals("Sample Creative Commons Clip", metadata.title)
        assertTrue(metadata.sourcePermitsDownload)
        assertEquals(2, metadata.options.size)
        assertEquals(VideoQuality.HD_720P, metadata.options[0].quality)
        assertEquals(VideoQuality.SD_360P, metadata.options[1].quality)
    }

    @Test
    fun `returns DownloadNotPermitted when download_permitted is false`() {
        val json = """
            {
              "title": "Restricted Video",
              "download_permitted": false,
              "reason": "Owner disabled downloads."
            }
        """.trimIndent()

        val result = AuthorizedMediaResponseParser.parse(json, SupportedPlatform.FACEBOOK)
        assertTrue(result is MediaInspectionResult.DownloadNotPermitted)
        assertEquals(
            "Owner disabled downloads.",
            (result as MediaInspectionResult.DownloadNotPermitted).reason
        )
    }

    @Test
    fun `malformed JSON returns NetworkFailure gracefully`() {
        val result = AuthorizedMediaResponseParser.parse("{invalid-json", SupportedPlatform.INSTAGRAM)
        assertTrue(result is MediaInspectionResult.NetworkFailure)
    }
}
