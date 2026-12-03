package com.cow.downloader.data.download

import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Ephemeral UI model representing a video file currently stored in `Downloads/Cow/`.
 */
data class LocalDownloadedFile(
    val contentUri: Uri,
    val displayName: String,
    val sizeBytes: Long,
    val mimeType: String,
    val dateModifiedSeconds: Long,
    val legacyFilePath: String? = null
)

/**
 * Reads, opens, and deletes video files directly from `Downloads/Cow/` via
 * Android's [MediaStore.Downloads] (API 29+) or [FileProvider] (API 26–28).
 *
 * Maintains no persistent history database; listings are queried live from device storage.
 */
class LocalDownloadsRepository(context: Context) {

    private val appContext = context.applicationContext

    suspend fun listDownloadedFiles(): List<LocalDownloadedFile> = withContext(Dispatchers.IO) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            queryViaMediaStore()
        } else {
            queryLegacyDirectory()
        }
    }

    suspend fun deleteFile(file: LocalDownloadedFile): Boolean = withContext(Dispatchers.IO) {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                appContext.contentResolver.delete(file.contentUri, null, null) > 0
            } else {
                val path = file.legacyFilePath
                if (path != null) {
                    File(path).delete()
                } else {
                    appContext.contentResolver.delete(file.contentUri, null, null) > 0
                }
            }
        } catch (_: Exception) {
            false
        }
    }

    fun buildOpenIntent(file: LocalDownloadedFile): Intent {
        return Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(file.contentUri, file.mimeType)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }

    private fun queryViaMediaStore(): List<LocalDownloadedFile> {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return emptyList()

        val results = mutableListOf<LocalDownloadedFile>()
        val collection = MediaStore.Downloads.EXTERNAL_CONTENT_URI
        val projection = arrayOf(
            MediaStore.Downloads._ID,
            MediaStore.Downloads.DISPLAY_NAME,
            MediaStore.Downloads.SIZE,
            MediaStore.Downloads.MIME_TYPE,
            MediaStore.Downloads.DATE_MODIFIED,
            MediaStore.Downloads.RELATIVE_PATH
        )

        val selection = "${MediaStore.Downloads.RELATIVE_PATH} LIKE ?"
        val selectionArgs = arrayOf("%${Environment.DIRECTORY_DOWNLOADS}/${VideoDownloadManager.SUBFOLDER_NAME}%")
        val sortOrder = "${MediaStore.Downloads.DATE_MODIFIED} DESC"

        appContext.contentResolver.query(
            collection,
            projection,
            selection,
            selectionArgs,
            sortOrder
        )?.use { cursor ->
            val idCol = cursor.getColumnIndexOrThrow(MediaStore.Downloads._ID)
            val nameCol = cursor.getColumnIndexOrThrow(MediaStore.Downloads.DISPLAY_NAME)
            val sizeCol = cursor.getColumnIndexOrThrow(MediaStore.Downloads.SIZE)
            val mimeCol = cursor.getColumnIndexOrThrow(MediaStore.Downloads.MIME_TYPE)
            val dateCol = cursor.getColumnIndexOrThrow(MediaStore.Downloads.DATE_MODIFIED)

            while (cursor.moveToNext()) {
                val id = cursor.getLong(idCol)
                val name = cursor.getString(nameCol) ?: continue
                val size = cursor.getLong(sizeCol)
                val mime = cursor.getString(mimeCol)?.takeIf { it.isNotBlank() } ?: "video/mp4"
                val modified = cursor.getLong(dateCol)
                val contentUri = ContentUris.withAppendedId(collection, id)

                results.add(
                    LocalDownloadedFile(
                        contentUri = contentUri,
                        displayName = name,
                        sizeBytes = size,
                        mimeType = mime,
                        dateModifiedSeconds = modified
                    )
                )
            }
        }
        return results
    }

    @Suppress("DEPRECATION")
    private fun queryLegacyDirectory(): List<LocalDownloadedFile> {
        val downloadsDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
        val cowDir = File(downloadsDir, VideoDownloadManager.SUBFOLDER_NAME)
        if (!cowDir.exists() || !cowDir.isDirectory) return emptyList()

        val authority = "${appContext.packageName}.fileprovider"
        return cowDir.listFiles()
            ?.filter { it.isFile }
            ?.sortedByDescending { it.lastModified() }
            ?.mapNotNull { file ->
                val uri = try {
                    FileProvider.getUriForFile(appContext, authority, file)
                } catch (_: Exception) {
                    null
                } ?: return@mapNotNull null

                val mime = when (file.extension.lowercase()) {
                    "webm" -> "video/webm"
                    "3gp" -> "video/3gpp"
                    else -> "video/mp4"
                }

                LocalDownloadedFile(
                    contentUri = uri,
                    displayName = file.name,
                    sizeBytes = file.length(),
                    mimeType = mime,
                    dateModifiedSeconds = file.lastModified() / 1000L,
                    legacyFilePath = file.absolutePath
                )
            }
            .orEmpty()
    }
}
