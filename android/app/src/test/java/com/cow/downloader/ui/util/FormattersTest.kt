package com.cow.downloader.ui.util

import org.junit.Assert.assertEquals
import org.junit.Test

class FormattersTest {

    @Test
    fun `formats file sizes accurately`() {
        assertEquals("Unknown size", Formatters.formatFileSize(null))
        assertEquals("Unknown size", Formatters.formatFileSize(0L))
        assertEquals("512 B", Formatters.formatFileSize(512L))
        assertEquals("2 KB", Formatters.formatFileSize(2048L))
        assertEquals("1.5 MB", Formatters.formatFileSize(1_572_864L))
    }

    @Test
    fun `formats download speeds accurately`() {
        assertEquals("0 KB/s", Formatters.formatSpeed(0L))
        assertEquals("500 KB/s", Formatters.formatSpeed(512_000L))
        assertEquals("2.5 MB/s", Formatters.formatSpeed(2_621_440L))
    }
}
