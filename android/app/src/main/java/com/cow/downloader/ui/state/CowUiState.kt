package com.cow.downloader.ui.state

import com.cow.downloader.data.download.LocalDownloadedFile
import com.cow.downloader.domain.model.ActiveDownloadState
import com.cow.downloader.domain.model.AuthorizedVideoMetadata
import com.cow.downloader.domain.model.MediaStreamOption
import com.cow.downloader.domain.model.SupportedPlatform

/**
 * Immutable UI state for Cow.
 *
 * All fields are strictly transient and kept in memory only.
 * Nothing in this state is saved to SharedPreferences, Room, or remote servers.
 */
data class CowUiState(
    val urlInput: String = "",
    val detectedPlatform: SupportedPlatform? = null,
    val isCheckingSource: Boolean = false,
    val videoMetadata: AuthorizedVideoMetadata? = null,
    val selectedOption: MediaStreamOption? = null,
    val activeDownload: ActiveDownloadState = ActiveDownloadState.Idle,
    val showDownloadsSheet: Boolean = false,
    val isLoadingDownloads: Boolean = false,
    val downloadedFiles: List<LocalDownloadedFile> = emptyList(),
    val errorMessage: String? = null
)
