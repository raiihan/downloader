package com.cow.downloader.intent

import android.content.Intent

/**
 * Extracts shared URL text from incoming Android Share Intents ([Intent.ACTION_SEND]).
 *
 * Operates strictly in memory; no shared payload is logged or persisted.
 */
object ShareIntentParser {

    private val urlExtractRegex = Regex("""https?://[^\s<>"']+""", RegexOption.IGNORE_CASE)

    /**
     * Returns the extracted URL (or trimmed raw text if no scheme was matched so
     * validation can report a helpful error), or null if the intent is not a
     * share intent or contains no text.
     */
    fun extractSharedText(intent: Intent?): String? {
        if (intent == null || intent.action != Intent.ACTION_SEND) return null
        val mimeType = intent.type ?: return null
        if (!mimeType.startsWith("text/", ignoreCase = true)) return null

        val extraText = intent.getStringExtra(Intent.EXTRA_TEXT)
        val clipText = if (extraText.isNullOrBlank()) {
            intent.clipData?.takeIf { it.itemCount > 0 }
                ?.getItemAt(0)
                ?.text
                ?.toString()
        } else {
            null
        }

        val rawText = (extraText ?: clipText)?.trim().orEmpty()
        return extractUrlFromText(rawText)
    }

    /**
     * Pure Kotlin extraction helper for shared text payloads.
     */
    fun extractUrlFromText(rawText: String?): String? {
        val trimmed = rawText?.trim().orEmpty()
        if (trimmed.isEmpty()) return null

        // Apps like YouTube often include a video title before the URL in EXTRA_TEXT.
        val matchedUrl = urlExtractRegex.find(trimmed)?.value
        return (matchedUrl ?: trimmed).trimEnd('.', ',', ';', ')', ']')
    }
}
