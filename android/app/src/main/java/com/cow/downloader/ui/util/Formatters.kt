package com.cow.downloader.ui.util

import java.util.Locale

/**
 * Formats byte counts into compact human-readable strings using binary/SI-friendly units.
 */
object Formatters {

    fun formatFileSize(bytes: Long?): String {
        if (bytes == null || bytes <= 0L) return "Unknown size"
        val kb = 1024.0
        val mb = kb * 1024.0
        val gb = mb * 1024.0
        return when {
            bytes >= gb -> String.format(Locale.US, "%.2f GB", bytes / gb)
            bytes >= mb -> String.format(Locale.US, "%.1f MB", bytes / mb)
            bytes >= kb -> String.format(Locale.US, "%.0f KB", bytes / kb)
            else -> "$bytes B"
        }
    }

    fun formatSpeed(bytesPerSecond: Long): String {
        if (bytesPerSecond <= 0L) return "0 KB/s"
        val kb = 1024.0
        val mb = kb * 1024.0
        return when {
            bytesPerSecond >= mb -> String.format(Locale.US, "%.1f MB/s", bytesPerSecond / mb)
            bytesPerSecond >= kb -> String.format(Locale.US, "%.0f KB/s", bytesPerSecond / kb)
            else -> "$bytesPerSecond B/s"
        }
    }
}
