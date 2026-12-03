package com.cow.downloader.data.download

import com.cow.downloader.domain.model.VideoQuality

/**
 * Produces safe, filesystem-compatible filenames for saving into Downloads/Cow.
 */
object FilenameSanitizer {

    private val unsafeCharsRegex = Regex("""[\\/:*?"<>|\r\n\t]+""")
    private val multiSpaceRegex = Regex("""\s+""")

    fun buildSafeFileName(
        rawTitle: String,
        quality: VideoQuality,
        mimeType: String
    ): String {
        val cleaned = rawTitle
            .replace(unsafeCharsRegex, " ")
            .replace(multiSpaceRegex, " ")
            .trim()
            .take(56)
            .trimEnd('.', ' ')
            .ifEmpty { "cow_video" }

        val extension = when {
            mimeType.contains("webm", ignoreCase = true) -> "webm"
            mimeType.contains("3gpp", ignoreCase = true) -> "3gp"
            else -> "mp4"
        }

        val qualityTag = "${quality.heightPx}p"
        return "${cleaned}_$qualityTag.$extension"
    }
}
