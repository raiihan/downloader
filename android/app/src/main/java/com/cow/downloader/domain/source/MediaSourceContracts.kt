package com.cow.downloader.domain.source

import com.cow.downloader.domain.model.AuthorizedVideoMetadata
import com.cow.downloader.domain.model.SupportedPlatform

/**
 * Result of inspecting a validated video URL via an authorized integration.
 */
sealed interface MediaInspectionResult {
    /**
     * Source explicitly permits downloading and provides verified stream options.
     */
    data class Available(val metadata: AuthorizedVideoMetadata) : MediaInspectionResult

    /**
     * Source was identified or inspected, but downloading is not permitted
     * (e.g., DRM, missing owner authorization, or platform download restriction).
     */
    data class DownloadNotPermitted(
        val title: String?,
        val platform: SupportedPlatform,
        val reason: String
    ) : MediaInspectionResult

    /**
     * Request failed due to connectivity, timeout, or upstream HTTP error.
     */
    data class NetworkFailure(val message: String) : MediaInspectionResult
}

/**
 * Contract for platform-specific authorized media inspection.
 */
interface PlatformMediaSource {
    val platform: SupportedPlatform
    suspend fun inspect(normalizedUrl: String): MediaInspectionResult
}
