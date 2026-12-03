package com.cow.downloader.data.download

import android.app.DownloadManager
import android.content.Context
import android.database.Cursor
import android.net.Uri
import android.os.Environment
import com.cow.downloader.domain.model.ActiveDownloadState
import com.cow.downloader.domain.model.VideoQuality
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.isActive

/**
 * Lightweight download orchestrator backed by Android's system [DownloadManager].
 *
 * Saves authorized media streams directly to `Downloads/Cow/` without keeping
 * any local URL history or persistent tracking database.
 */
class VideoDownloadManager(context: Context) {

    private val appContext = context.applicationContext
    private val downloadManager =
        appContext.getSystemService(Context.DOWNLOAD_SERVICE) as? DownloadManager

    fun enqueueAndObserve(
        downloadUrl: String,
        title: String,
        quality: VideoQuality,
        mimeType: String
    ): Flow<ActiveDownloadState> = flow {
        val manager = downloadManager
        if (manager == null) {
            emit(ActiveDownloadState.Failed("System DownloadManager is unavailable on this device."))
            return@flow
        }

        if (!downloadUrl.startsWith("https://", ignoreCase = true)) {
            emit(ActiveDownloadState.Failed("Only HTTPS authorized media streams can be downloaded."))
            return@flow
        }

        val safeFileName = FilenameSanitizer.buildSafeFileName(title, quality, mimeType)

        val downloadId = try {
            val request = DownloadManager.Request(Uri.parse(downloadUrl)).apply {
                setTitle(safeFileName)
                setMimeType(mimeType)
                setAllowedOverMetered(true)
                setAllowedOverRoaming(true)
                setNotificationVisibility(
                    DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED
                )
                setDestinationInExternalPublicDir(
                    Environment.DIRECTORY_DOWNLOADS,
                    "$SUBFOLDER_NAME/$safeFileName"
                )
            }
            manager.enqueue(request)
        } catch (e: Exception) {
            emit(
                ActiveDownloadState.Failed(
                    e.localizedMessage ?: "Unable to start download."
                )
            )
            return@flow
        }

        emit(
            ActiveDownloadState.InProgress(
                downloadId = downloadId,
                fileName = safeFileName,
                progressPercent = 0,
                bytesDownloaded = 0L,
                totalBytes = null,
                speedBytesPerSecond = 0L
            )
        )

        var previousBytes = 0L
        var previousTimestampMs = System.currentTimeMillis()
        var smoothedSpeed = 0L

        while (currentCoroutineContext().isActive) {
            val snapshot = queryDownload(manager, downloadId)
            if (snapshot == null) {
                emit(ActiveDownloadState.Failed("Download was cancelled or removed."))
                break
            }

            when (snapshot.status) {
                DownloadManager.STATUS_SUCCESSFUL -> {
                    emit(ActiveDownloadState.Completed(fileName = safeFileName))
                    break
                }

                DownloadManager.STATUS_FAILED -> {
                    emit(ActiveDownloadState.Failed(mapFailureReason(snapshot.reason)))
                    break
                }

                else -> {
                    val nowMs = System.currentTimeMillis()
                    val elapsedMs = (nowMs - previousTimestampMs).coerceAtLeast(1L)
                    val deltaBytes = (snapshot.bytesDownloaded - previousBytes).coerceAtLeast(0L)
                    val instantSpeed = (deltaBytes * 1000L) / elapsedMs

                    smoothedSpeed = if (smoothedSpeed == 0L) {
                        instantSpeed
                    } else {
                        ((smoothedSpeed * 6L) + (instantSpeed * 4L)) / 10L
                    }

                    previousBytes = snapshot.bytesDownloaded
                    previousTimestampMs = nowMs

                    val total = snapshot.totalBytes.takeIf { it > 0L }
                    val percent = if (total != null) {
                        ((snapshot.bytesDownloaded * 100L) / total).toInt().coerceIn(0, 100)
                    } else {
                        0
                    }

                    emit(
                        ActiveDownloadState.InProgress(
                            downloadId = downloadId,
                            fileName = safeFileName,
                            progressPercent = percent,
                            bytesDownloaded = snapshot.bytesDownloaded,
                            totalBytes = total,
                            speedBytesPerSecond = smoothedSpeed
                        )
                    )
                }
            }

            delay(POLL_INTERVAL_MS)
        }
    }.flowOn(Dispatchers.IO)

    fun cancelDownload(downloadId: Long) {
        if (downloadId >= 0L) {
            downloadManager?.remove(downloadId)
        }
    }

    private fun queryDownload(manager: DownloadManager, downloadId: Long): DownloadSnapshot? {
        val query = DownloadManager.Query().setFilterById(downloadId)
        var cursor: Cursor? = null
        return try {
            cursor = manager.query(query)
            if (cursor == null || !cursor.moveToFirst()) {
                null
            } else {
                val statusIdx = cursor.getColumnIndex(DownloadManager.COLUMN_STATUS)
                val reasonIdx = cursor.getColumnIndex(DownloadManager.COLUMN_REASON)
                val downloadedIdx = cursor.getColumnIndex(DownloadManager.COLUMN_BYTES_DOWNLOADED_SO_FAR)
                val totalIdx = cursor.getColumnIndex(DownloadManager.COLUMN_TOTAL_SIZE_BYTES)

                DownloadSnapshot(
                    status = if (statusIdx >= 0) cursor.getInt(statusIdx) else DownloadManager.STATUS_FAILED,
                    reason = if (reasonIdx >= 0) cursor.getInt(reasonIdx) else 0,
                    bytesDownloaded = if (downloadedIdx >= 0) cursor.getLong(downloadedIdx) else 0L,
                    totalBytes = if (totalIdx >= 0) cursor.getLong(totalIdx) else -1L
                )
            }
        } finally {
            cursor?.close()
        }
    }

    private fun mapFailureReason(reason: Int): String = when (reason) {
        DownloadManager.ERROR_INSUFFICIENT_SPACE -> "Not enough storage space on device."
        DownloadManager.ERROR_HTTP_DATA_ERROR,
        DownloadManager.ERROR_CANNOT_RESUME -> "Connection interrupted while downloading."
        DownloadManager.ERROR_TOO_MANY_REDIRECTS -> "Source redirected too many times."
        DownloadManager.ERROR_FILE_ERROR -> "Could not write file to Downloads folder."
        else -> "Download failed (code $reason)."
    }

    private data class DownloadSnapshot(
        val status: Int,
        val reason: Int,
        val bytesDownloaded: Long,
        val totalBytes: Long
    )

    companion object {
        const val SUBFOLDER_NAME = "QuickSave"
        private const val POLL_INTERVAL_MS = 350L
    }
}
