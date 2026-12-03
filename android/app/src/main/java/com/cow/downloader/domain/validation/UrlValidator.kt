package com.cow.downloader.domain.validation

import com.cow.downloader.domain.model.SupportedPlatform
import com.cow.downloader.domain.model.UrlValidationResult
import java.net.URI
import java.util.Locale

/**
 * Pure Kotlin URL validator and platform classifier for Cow.
 *
 * Only YouTube, Facebook, and Instagram video links are accepted.
 * Unsupported platforms and malformed URLs are explicitly rejected.
 */
object UrlValidator {

    private val youtubeHosts = setOf(
        "youtube.com",
        "youtu.be",
        "youtube-nocookie.com",
        "music.youtube.com"
    )

    private val facebookHosts = setOf(
        "facebook.com",
        "fb.watch",
        "fb.com"
    )

    private val instagramHosts = setOf(
        "instagram.com",
        "instagr.am"
    )

    fun validate(rawInput: String): UrlValidationResult {
        val trimmed = rawInput.trim()
        if (trimmed.isEmpty()) return UrlValidationResult.Empty

        val candidate = normalizeScheme(trimmed) ?: return UrlValidationResult.InvalidFormat

        val uri = try {
            URI(candidate)
        } catch (_: Exception) {
            return UrlValidationResult.InvalidFormat
        }

        val scheme = uri.scheme?.lowercase(Locale.ROOT)
        if (scheme != "https" && scheme != "http") {
            return UrlValidationResult.InvalidFormat
        }

        val rawHost = uri.host?.lowercase(Locale.ROOT)?.trimEnd('.') ?: return UrlValidationResult.InvalidFormat
        if (!rawHost.contains('.') || rawHost.startsWith('.') || rawHost.contains("..")) {
            return UrlValidationResult.InvalidFormat
        }

        val canonicalHost = stripCommonSubdomains(rawHost)
        val httpsNormalizedUrl = if (scheme == "http") {
            "https://${candidate.removePrefix("http://")}"
        } else {
            candidate
        }

        val platform = detectPlatform(canonicalHost)
            ?: return UrlValidationResult.UnsupportedPlatform(rawHost)

        if (!hasValidVideoPath(platform, canonicalHost, uri)) {
            return UrlValidationResult.InvalidFormat
        }

        return UrlValidationResult.Valid(
            normalizedUrl = httpsNormalizedUrl,
            platform = platform
        )
    }

    private fun normalizeScheme(input: String): String? {
        if (input.contains(' ')) return null
        return if (input.contains("://")) {
            input
        } else {
            val firstSegment = input.substringBefore('/')
            if (firstSegment.contains('.')) "https://$input" else null
        }
    }

    private fun stripCommonSubdomains(host: String): String {
        val prefixes = listOf("www.", "m.", "mobile.", "web.", "l.")
        var current = host
        var changed = true
        while (changed) {
            changed = false
            for (prefix in prefixes) {
                if (current.startsWith(prefix)) {
                    current = current.removePrefix(prefix)
                    changed = true
                    break
                }
            }
        }
        return current
    }

    private fun detectPlatform(canonicalHost: String): SupportedPlatform? = when {
        canonicalHost in youtubeHosts -> SupportedPlatform.YOUTUBE
        canonicalHost in facebookHosts -> SupportedPlatform.FACEBOOK
        canonicalHost in instagramHosts -> SupportedPlatform.INSTAGRAM
        else -> null
    }

    private fun hasValidVideoPath(
        platform: SupportedPlatform,
        canonicalHost: String,
        uri: URI
    ): Boolean {
        val path = uri.rawPath.orEmpty().trimEnd('/')
        val query = uri.rawQuery.orEmpty()

        return when (platform) {
            SupportedPlatform.YOUTUBE -> {
                if (canonicalHost == "youtu.be") {
                    path.length > 1
                } else {
                    val hasWatchParam = path == "/watch" && query.split('&').any {
                        it.startsWith("v=") && it.length > 2
                    }
                    hasWatchParam ||
                        path.startsWith("/shorts/") && path.length > "/shorts/".length ||
                        path.startsWith("/live/") && path.length > "/live/".length ||
                        path.startsWith("/embed/") && path.length > "/embed/".length
                }
            }

            SupportedPlatform.FACEBOOK -> {
                if (canonicalHost == "fb.watch") {
                    path.length > 1
                } else {
                    val hasVideoParam = query.split('&').any {
                        it.startsWith("v=") && it.length > 2
                    }
                    hasVideoParam ||
                        path.startsWith("/watch") && hasVideoParam ||
                        path.startsWith("/reel/") && path.length > "/reel/".length ||
                        path.startsWith("/reels/") && path.length > "/reels/".length ||
                        path.contains("/videos/") ||
                        path.startsWith("/share/v/") && path.length > "/share/v/".length ||
                        path.startsWith("/share/r/") && path.length > "/share/r/".length
                }
            }

            SupportedPlatform.INSTAGRAM -> {
                path.startsWith("/reel/") && path.length > "/reel/".length ||
                    path.startsWith("/reels/") && path.length > "/reels/".length ||
                    path.startsWith("/p/") && path.length > "/p/".length ||
                    path.startsWith("/tv/") && path.length > "/tv/".length ||
                    path.startsWith("/share/reel/") && path.length > "/share/reel/".length
            }
        }
    }
}
