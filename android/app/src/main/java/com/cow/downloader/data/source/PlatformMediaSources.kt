package com.cow.downloader.data.source

import com.cow.downloader.data.network.HttpJsonClient
import com.cow.downloader.data.network.HttpResponseResult
import com.cow.downloader.domain.model.SupportedPlatform
import com.cow.downloader.domain.source.MediaInspectionResult
import com.cow.downloader.domain.source.PlatformMediaSource
import org.json.JSONObject
import java.net.URLEncoder

/**
 * YouTube authorized source integration.
 *
 * Uses YouTube's official public oEmbed endpoint to verify link availability and
 * retrieve the video title without bypassing DRM or platform restrictions.
 * Direct raw video downloads are only offered if an authorized integration
 * endpoint is explicitly configured and reports `download_permitted = true`.
 */
class YouTubeAuthorizedSource(
    private val httpClient: HttpJsonClient,
    private val authorizedResolverEndpoint: String? = null
) : PlatformMediaSource {

    override val platform: SupportedPlatform = SupportedPlatform.YOUTUBE

    override suspend fun inspect(normalizedUrl: String): MediaInspectionResult {
        val encodedUrl = URLEncoder.encode(normalizedUrl, Charsets.UTF_8.name())

        if (!authorizedResolverEndpoint.isNullOrBlank()) {
            val endpoint = "$authorizedResolverEndpoint?platform=youtube&url=$encodedUrl"
            return fetchFromAuthorizedEndpoint(httpClient, endpoint, platform)
        }

        val oEmbedUrl = "https://www.youtube.com/oembed?url=$encodedUrl&format=json"
        return when (val response = httpClient.getJson(oEmbedUrl)) {
            is HttpResponseResult.Success -> {
                val title = try {
                    JSONObject(response.body).optString("title").takeIf { it.isNotBlank() }
                } catch (_: Exception) {
                    null
                }
                MediaInspectionResult.DownloadNotPermitted(
                    title = title,
                    platform = platform,
                    reason = "YouTube link verified${title?.let { " (“$it”)" } ?: ""}, but YouTube does not permit direct unauthenticated video downloads."
                )
            }

            is HttpResponseResult.HttpError -> when (response.code) {
                401, 403 -> MediaInspectionResult.DownloadNotPermitted(
                    title = null,
                    platform = platform,
                    reason = "This YouTube video is private, restricted, or embedding is disabled."
                )
                400, 404 -> MediaInspectionResult.NetworkFailure("YouTube video could not be found.")
                else -> MediaInspectionResult.NetworkFailure("YouTube returned HTTP ${response.code}.")
            }

            HttpResponseResult.Timeout -> MediaInspectionResult.NetworkFailure("Timed out while contacting YouTube.")
            is HttpResponseResult.Failure -> MediaInspectionResult.NetworkFailure(response.message)
        }
    }
}

/**
 * Facebook authorized source integration.
 *
 * Meta Graph API requires an app/user access token and explicit owner permission.
 * Without a configured authorized integration endpoint, Cow honestly reports
 * that direct downloading is not permitted rather than scraping or bypassing controls.
 */
class FacebookAuthorizedSource(
    private val httpClient: HttpJsonClient,
    private val authorizedResolverEndpoint: String? = null
) : PlatformMediaSource {

    override val platform: SupportedPlatform = SupportedPlatform.FACEBOOK

    override suspend fun inspect(normalizedUrl: String): MediaInspectionResult {
        if (!authorizedResolverEndpoint.isNullOrBlank()) {
            val encodedUrl = URLEncoder.encode(normalizedUrl, Charsets.UTF_8.name())
            val endpoint = "$authorizedResolverEndpoint?platform=facebook&url=$encodedUrl"
            return fetchFromAuthorizedEndpoint(httpClient, endpoint, platform)
        }

        return MediaInspectionResult.DownloadNotPermitted(
            title = null,
            platform = platform,
            reason = "Facebook videos require an authorized Graph API integration and owner download permission."
        )
    }
}

/**
 * Instagram authorized source integration.
 *
 * Instagram Graph API requires owner authorization and does not expose public
 * unauthenticated download streams. Cow never bypasses authentication or access controls.
 */
class InstagramAuthorizedSource(
    private val httpClient: HttpJsonClient,
    private val authorizedResolverEndpoint: String? = null
) : PlatformMediaSource {

    override val platform: SupportedPlatform = SupportedPlatform.INSTAGRAM

    override suspend fun inspect(normalizedUrl: String): MediaInspectionResult {
        if (!authorizedResolverEndpoint.isNullOrBlank()) {
            val encodedUrl = URLEncoder.encode(normalizedUrl, Charsets.UTF_8.name())
            val endpoint = "$authorizedResolverEndpoint?platform=instagram&url=$encodedUrl"
            return fetchFromAuthorizedEndpoint(httpClient, endpoint, platform)
        }

        return MediaInspectionResult.DownloadNotPermitted(
            title = null,
            platform = platform,
            reason = "Instagram media requires an authorized Graph API integration and owner download permission."
        )
    }
}
