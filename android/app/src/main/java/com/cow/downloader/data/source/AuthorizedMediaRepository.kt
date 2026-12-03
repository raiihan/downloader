package com.cow.downloader.data.source

import com.cow.downloader.data.network.NetworkMonitor
import com.cow.downloader.domain.model.SupportedPlatform
import com.cow.downloader.domain.source.MediaInspectionResult
import com.cow.downloader.domain.source.PlatformMediaSource

/**
 * Coordinates connectivity checks and routes validated links to the matching
 * authorized [PlatformMediaSource].
 *
 * Operates strictly in memory with no URL logging or history persistence.
 */
class AuthorizedMediaRepository(
    private val networkMonitor: NetworkMonitor,
    sources: List<PlatformMediaSource>
) {
    private val sourcesByPlatform: Map<SupportedPlatform, PlatformMediaSource> =
        sources.associateBy { it.platform }

    suspend fun inspectMedia(
        normalizedUrl: String,
        platform: SupportedPlatform
    ): MediaInspectionResult {
        if (!networkMonitor.isOnline()) {
            return MediaInspectionResult.NetworkFailure(
                "No internet connection. Check your network and try again."
            )
        }

        val source = sourcesByPlatform[platform]
            ?: return MediaInspectionResult.NetworkFailure(
                "No authorized integration configured for ${platform.displayName}."
            )

        return source.inspect(normalizedUrl)
    }
}
