package com.cow.downloader.domain.model

/**
 * Supported platforms whose links can be inspected via authorized integrations.
 */
enum class SupportedPlatform(val displayName: String) {
    YOUTUBE("YouTube"),
    FACEBOOK("Facebook"),
    INSTAGRAM("Instagram")
}

/**
 * Result of classifying and validating a user-supplied URL.
 */
sealed interface UrlValidationResult {
    data class Valid(
        val normalizedUrl: String,
        val platform: SupportedPlatform
    ) : UrlValidationResult

    data class UnsupportedPlatform(val host: String?) : UrlValidationResult

    data object InvalidFormat : UrlValidationResult

    data object Empty : UrlValidationResult
}

/**
 * Discrete video quality tiers offered when explicitly exposed by an authorized source.
 */
enum class VideoQuality(val label: String, val heightPx: Int) {
    HD_720P("720p HD", 720),
    SD_480P("480p SD", 480),
    SD_360P("360p", 360)
}

/**
 * Downloadable stream option returned by an authorized media source integration.
 */
data class MediaStreamOption(
    val quality: VideoQuality,
    val downloadUrl: String,
    val mimeType: String,
    val fileSizeBytes: Long? = null
)

/**
 * Ephemeral metadata for a verified, download-permitted media item.
 * Never persisted to disk or cloud storage.
 */
data class AuthorizedVideoMetadata(
    val title: String,
    val platform: SupportedPlatform,
    val sourcePermitsDownload: Boolean,
    val options: List<MediaStreamOption>
)

/**
 * Ephemeral in-memory state of an active download task.
 */
sealed interface ActiveDownloadState {
    data object Idle : ActiveDownloadState

    data class InProgress(
        val downloadId: Long,
        val fileName: String,
        val progressPercent: Int,
        val bytesDownloaded: Long,
        val totalBytes: Long?,
        val speedBytesPerSecond: Long
    ) : ActiveDownloadState

    data class Completed(
        val fileName: String
    ) : ActiveDownloadState

    data class Failed(
        val reason: String
    ) : ActiveDownloadState
}
