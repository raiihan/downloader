package com.cow.downloader.data.source

import com.cow.downloader.data.network.HttpJsonClient
import com.cow.downloader.data.network.HttpResponseResult
import com.cow.downloader.domain.model.AuthorizedVideoMetadata
import com.cow.downloader.domain.model.MediaStreamOption
import com.cow.downloader.domain.model.SupportedPlatform
import com.cow.downloader.domain.model.VideoQuality
import com.cow.downloader.domain.source.MediaInspectionResult
import org.json.JSONObject

/**
 * Parses authorized JSON responses returned by an official or owner-authorized
 * media endpoint without bypassing platform restrictions.
 *
 * Expected authorized JSON schema:
 * {
 *   "title": "...",
 *   "download_permitted": true,
 *   "streams": [
 *     { "height": 720, "url": "https://...", "mime_type": "video/mp4", "size_bytes": 1234567 }
 *   ]
 * }
 */
internal object AuthorizedMediaResponseParser {

    fun parse(
        jsonBody: String,
        platform: SupportedPlatform
    ): MediaInspectionResult {
        return try {
            val root = JSONObject(jsonBody)
            val title = root.optString("title").takeIf { it.isNotBlank() } ?: "${platform.displayName} video"
            val downloadPermitted = root.optBoolean("download_permitted", false)

            if (!downloadPermitted) {
                val reason = root.optString("reason")
                    .takeIf { it.isNotBlank() }
                    ?: "The source does not permit downloading this ${platform.displayName} video."
                return MediaInspectionResult.DownloadNotPermitted(
                    title = title,
                    platform = platform,
                    reason = reason
                )
            }

            val streamsArray = root.optJSONArray("streams")
                ?: return MediaInspectionResult.DownloadNotPermitted(
                    title = title,
                    platform = platform,
                    reason = "No authorized downloadable streams were provided by the source."
                )

            val options = buildList {
                for (i in 0 until streamsArray.length()) {
                    val item = streamsArray.optJSONObject(i) ?: continue
                    val streamUrl = item.optString("url")
                    if (!streamUrl.startsWith("https://", ignoreCase = true)) continue

                    val height = item.optInt("height", 0)
                    val quality = mapQuality(height) ?: continue
                    val mimeType = item.optString("mime_type").ifBlank { "video/mp4" }
                    val sizeBytes = item.optLong("size_bytes", -1L).takeIf { it > 0L }

                    add(
                        MediaStreamOption(
                            quality = quality,
                            downloadUrl = streamUrl,
                            mimeType = mimeType,
                            fileSizeBytes = sizeBytes
                        )
                    )
                }
            }.distinctBy { it.quality }.sortedByDescending { it.quality.heightPx }

            if (options.isEmpty()) {
                return MediaInspectionResult.DownloadNotPermitted(
                    title = title,
                    platform = platform,
                    reason = "No supported video quality streams were returned by the authorized source."
                )
            }

            MediaInspectionResult.Available(
                AuthorizedVideoMetadata(
                    title = title,
                    platform = platform,
                    sourcePermitsDownload = true,
                    options = options
                )
            )
        } catch (_: Exception) {
            MediaInspectionResult.NetworkFailure("Received an unreadable response from the media source.")
        }
    }

    private fun mapQuality(heightPx: Int): VideoQuality? = when (heightPx) {
        720 -> VideoQuality.HD_720P
        480 -> VideoQuality.SD_480P
        360 -> VideoQuality.SD_360P
        else -> null
    }
}

/**
 * Helper to query an external authorized integration endpoint if configured.
 */
internal suspend fun fetchFromAuthorizedEndpoint(
    httpClient: HttpJsonClient,
    endpointUrl: String,
    platform: SupportedPlatform
): MediaInspectionResult {
    return when (val response = httpClient.getJson(endpointUrl)) {
        is HttpResponseResult.Success -> AuthorizedMediaResponseParser.parse(response.body, platform)
        is HttpResponseResult.HttpError -> when (response.code) {
            401, 403 -> MediaInspectionResult.DownloadNotPermitted(
                title = null,
                platform = platform,
                reason = "Source requires authorization or does not permit downloading."
            )
            404 -> MediaInspectionResult.NetworkFailure("Video was not found or is no longer available.")
            else -> MediaInspectionResult.NetworkFailure("Source returned HTTP ${response.code}.")
        }
        HttpResponseResult.Timeout -> MediaInspectionResult.NetworkFailure("Request timed out. Please try again.")
        is HttpResponseResult.Failure -> MediaInspectionResult.NetworkFailure(response.message)
    }
}
