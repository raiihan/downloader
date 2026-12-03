package com.cow.downloader.intent

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ShareIntentParserTest {

    @Test
    fun `extracts URL when surrounded by video title text`() {
        val payload = "Watch this awesome clip! https://youtu.be/abc123XYZ."
        assertEquals("https://youtu.be/abc123XYZ", ShareIntentParser.extractUrlFromText(payload))
    }

    @Test
    fun `returns null for blank shared text`() {
        assertNull(ShareIntentParser.extractUrlFromText(null))
        assertNull(ShareIntentParser.extractUrlFromText("   "))
    }
}
