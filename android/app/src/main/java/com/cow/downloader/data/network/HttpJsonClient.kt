package com.cow.downloader.data.network

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException
import java.net.HttpURLConnection
import java.net.SocketTimeoutException
import java.net.URL

sealed interface HttpResponseResult {
    data class Success(val body: String) : HttpResponseResult
    data class HttpError(val code: Int) : HttpResponseResult
    data object Timeout : HttpResponseResult
    data class Failure(val message: String) : HttpResponseResult
}

/**
 * Minimal, zero-dependency HTTPS JSON client backed by [HttpURLConnection].
 *
 * Caching is explicitly disabled (`useCaches = false`) so queried URLs and
 * responses are not written to an HTTP disk cache.
 */
class HttpJsonClient {

    suspend fun getJson(urlString: String): HttpResponseResult = withContext(Dispatchers.IO) {
        var connection: HttpURLConnection? = null
        try {
            val url = URL(urlString)
            if (!url.protocol.equals("https", ignoreCase = true)) {
                return@withContext HttpResponseResult.Failure("Only HTTPS requests are permitted.")
            }

            connection = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = READ_TIMEOUT_MS
                useCaches = false
                defaultUseCaches = false
                setRequestProperty("Accept", "application/json")
            }

            val code = connection.responseCode
            if (code in 200..299) {
                val body = connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
                HttpResponseResult.Success(body)
            } else {
                HttpResponseResult.HttpError(code)
            }
        } catch (_: SocketTimeoutException) {
            HttpResponseResult.Timeout
        } catch (e: IOException) {
            HttpResponseResult.Failure(e.localizedMessage ?: "Network communication error.")
        } finally {
            connection?.disconnect()
        }
    }

    private companion object {
        const val CONNECT_TIMEOUT_MS = 10_000
        const val READ_TIMEOUT_MS = 15_000
    }
}
