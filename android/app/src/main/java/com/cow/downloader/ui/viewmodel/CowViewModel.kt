package com.cow.downloader.ui.viewmodel

import android.content.Context
import android.content.Intent
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.cow.downloader.data.download.LocalDownloadedFile
import com.cow.downloader.data.download.LocalDownloadsRepository
import com.cow.downloader.data.download.VideoDownloadManager
import com.cow.downloader.data.network.HttpJsonClient
import com.cow.downloader.data.network.NetworkMonitor
import com.cow.downloader.data.source.AuthorizedMediaRepository
import com.cow.downloader.data.source.FacebookAuthorizedSource
import com.cow.downloader.data.source.InstagramAuthorizedSource
import com.cow.downloader.data.source.YouTubeAuthorizedSource
import com.cow.downloader.domain.model.ActiveDownloadState
import com.cow.downloader.domain.model.AuthorizedVideoMetadata
import com.cow.downloader.domain.model.MediaStreamOption
import com.cow.downloader.domain.model.UrlValidationResult
import com.cow.downloader.domain.model.VideoQuality
import com.cow.downloader.domain.source.MediaInspectionResult
import com.cow.downloader.domain.validation.UrlValidator
import com.cow.downloader.ui.state.CowUiState
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * MVVM ViewModel managing Cow's ephemeral in-memory state.
 *
 * Phase 8 integrates [LocalDownloadsRepository] so users can inspect, open,
 * and delete video files stored in `Downloads/Cow/` without retaining any
 * internal history database.
 */
class CowViewModel(
    private val mediaRepository: AuthorizedMediaRepository,
    private val videoDownloadManager: VideoDownloadManager,
    private val localDownloadsRepository: LocalDownloadsRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(CowUiState())
    val uiState: StateFlow<CowUiState> = _uiState.asStateFlow()

    private var inspectionJob: Job? = null
    private var downloadJob: Job? = null

    fun onUrlChanged(newValue: String) {
        inspectionJob?.cancel()
        val validation = UrlValidator.validate(newValue)
        val detected = (validation as? UrlValidationResult.Valid)?.platform

        _uiState.update { current ->
            current.copy(
                urlInput = newValue,
                detectedPlatform = detected,
                isCheckingSource = false,
                videoMetadata = null,
                selectedOption = null,
                errorMessage = null
            )
        }
    }

    fun onPasteUrl(pastedText: String) {
        applyIncomingUrl(pastedText.trim())
    }

    fun onSharedLinkReceived(extractedUrl: String?) {
        if (extractedUrl.isNullOrBlank()) {
            _uiState.update { current ->
                current.copy(errorMessage = "Shared item did not contain a readable link.")
            }
            return
        }
        applyIncomingUrl(extractedUrl.trim())
    }

    private fun applyIncomingUrl(rawUrl: String) {
        inspectionJob?.cancel()
        val existingDownload = _uiState.value.activeDownload
        when (val result = UrlValidator.validate(rawUrl)) {
            is UrlValidationResult.Valid -> {
                _uiState.update {
                    CowUiState(
                        urlInput = result.normalizedUrl,
                        detectedPlatform = result.platform,
                        activeDownload = existingDownload
                    )
                }
            }

            is UrlValidationResult.UnsupportedPlatform -> {
                val hostLabel = result.host ?: "unknown host"
                _uiState.update {
                    CowUiState(
                        urlInput = rawUrl,
                        activeDownload = existingDownload,
                        errorMessage = "Unsupported platform ($hostLabel). Only YouTube, Facebook, and Instagram video links are supported."
                    )
                }
            }

            UrlValidationResult.InvalidFormat -> {
                _uiState.update {
                    CowUiState(
                        urlInput = rawUrl,
                        activeDownload = existingDownload,
                        errorMessage = "Enter a valid YouTube, Facebook, or Instagram video link."
                    )
                }
            }

            UrlValidationResult.Empty -> {
                _uiState.update {
                    CowUiState(activeDownload = existingDownload)
                }
            }
        }
    }

    fun onQualitySelected(option: MediaStreamOption) {
        _uiState.update { current ->
            current.copy(
                selectedOption = option,
                errorMessage = null
            )
        }
    }

    fun onClearUrl() {
        inspectionJob?.cancel()
        _uiState.update { current ->
            CowUiState(activeDownload = current.activeDownload)
        }
    }

    fun onTransientNotice(message: String) {
        _uiState.update { it.copy(errorMessage = message) }
    }

    fun onDismissError() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    fun onCancelDownload() {
        val currentDownload = _uiState.value.activeDownload
        if (currentDownload is ActiveDownloadState.InProgress) {
            videoDownloadManager.cancelDownload(currentDownload.downloadId)
        }
        downloadJob?.cancel()
        _uiState.update { it.copy(activeDownload = ActiveDownloadState.Idle) }
    }

    fun onDismissDownloadStatus() {
        _uiState.update { it.copy(activeDownload = ActiveDownloadState.Idle) }
    }

    fun onOpenDownloadsSheet() {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    showDownloadsSheet = true,
                    isLoadingDownloads = true,
                    downloadedFiles = emptyList()
                )
            }
            val files = localDownloadsRepository.listDownloadedFiles()
            _uiState.update {
                it.copy(
                    isLoadingDownloads = false,
                    downloadedFiles = files
                )
            }
        }
    }

    fun onDismissDownloadsSheet() {
        _uiState.update {
            it.copy(
                showDownloadsSheet = false,
                isLoadingDownloads = false,
                downloadedFiles = emptyList()
            )
        }
    }

    fun buildOpenFileIntent(file: LocalDownloadedFile): Intent {
        return localDownloadsRepository.buildOpenIntent(file)
    }

    fun onDeleteDownloadedFile(file: LocalDownloadedFile) {
        viewModelScope.launch {
            val deleted = localDownloadsRepository.deleteFile(file)
            if (deleted) {
                val updated = localDownloadsRepository.listDownloadedFiles()
                _uiState.update { it.copy(downloadedFiles = updated) }
            } else {
                _uiState.update {
                    it.copy(errorMessage = "Could not delete ${file.displayName}.")
                }
            }
        }
    }

    /**
     * If an authorized quality is already selected, initiates download.
     * Otherwise validates the URL and inspects the authorized media source.
     */
    fun onPrimaryActionClicked() {
        val currentState = _uiState.value
        val metadata = currentState.videoMetadata
        val selected = currentState.selectedOption

        if (metadata != null && metadata.sourcePermitsDownload && selected != null) {
            initiateAuthorizedDownload(metadata, selected)
            return
        }

        when (val result = UrlValidator.validate(currentState.urlInput)) {
            UrlValidationResult.Empty -> {
                _uiState.update {
                    it.copy(errorMessage = "Paste or share a video link first.")
                }
            }

            UrlValidationResult.InvalidFormat -> {
                _uiState.update {
                    it.copy(
                        detectedPlatform = null,
                        videoMetadata = null,
                        selectedOption = null,
                        errorMessage = "Enter a valid YouTube, Facebook, or Instagram video link."
                    )
                }
            }

            is UrlValidationResult.UnsupportedPlatform -> {
                val hostLabel = result.host ?: "unknown host"
                _uiState.update {
                    it.copy(
                        detectedPlatform = null,
                        videoMetadata = null,
                        selectedOption = null,
                        errorMessage = "Unsupported platform ($hostLabel). Only YouTube, Facebook, and Instagram video links are supported."
                    )
                }
            }

            is UrlValidationResult.Valid -> {
                inspectAuthorizedSource(result)
            }
        }
    }

    private fun initiateAuthorizedDownload(
        metadata: AuthorizedVideoMetadata,
        option: MediaStreamOption
    ) {
        if (!metadata.sourcePermitsDownload) {
            _uiState.update {
                it.copy(errorMessage = "This source does not permit downloading.")
            }
            return
        }

        downloadJob?.cancel()
        downloadJob = viewModelScope.launch {
            videoDownloadManager.enqueueAndObserve(
                downloadUrl = option.downloadUrl,
                title = metadata.title,
                quality = option.quality,
                mimeType = option.mimeType
            ).collect { downloadState ->
                _uiState.update { current ->
                    when (downloadState) {
                        is ActiveDownloadState.Completed -> {
                            CowUiState(activeDownload = downloadState)
                        }

                        else -> current.copy(
                            activeDownload = downloadState,
                            errorMessage = null
                        )
                    }
                }
            }
        }
    }

    private fun inspectAuthorizedSource(validUrl: UrlValidationResult.Valid) {
        inspectionJob?.cancel()
        inspectionJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    urlInput = validUrl.normalizedUrl,
                    detectedPlatform = validUrl.platform,
                    isCheckingSource = true,
                    videoMetadata = null,
                    selectedOption = null,
                    errorMessage = null
                )
            }

            when (val inspection = mediaRepository.inspectMedia(validUrl.normalizedUrl, validUrl.platform)) {
                is MediaInspectionResult.Available -> {
                    val preferredOption = inspection.metadata.options
                        .firstOrNull { it.quality == VideoQuality.HD_720P }
                        ?: inspection.metadata.options.firstOrNull()

                    _uiState.update {
                        it.copy(
                            isCheckingSource = false,
                            videoMetadata = inspection.metadata,
                            selectedOption = preferredOption,
                            errorMessage = null
                        )
                    }
                }

                is MediaInspectionResult.DownloadNotPermitted -> {
                    _uiState.update {
                        it.copy(
                            isCheckingSource = false,
                            videoMetadata = null,
                            selectedOption = null,
                            errorMessage = inspection.reason
                        )
                    }
                }

                is MediaInspectionResult.NetworkFailure -> {
                    _uiState.update {
                        it.copy(
                            isCheckingSource = false,
                            videoMetadata = null,
                            selectedOption = null,
                            errorMessage = inspection.message
                        )
                    }
                }
            }
        }
    }

    /**
     * Purges all transient URL input, metadata, and error state from memory.
     */
    fun clearTransientState() {
        inspectionJob?.cancel()
        downloadJob?.cancel()
        _uiState.update { CowUiState() }
    }

    override fun onCleared() {
        clearTransientState()
        super.onCleared()
    }

    class Factory(
        context: Context,
        private val authorizedResolverEndpoint: String? = null
    ) : ViewModelProvider.Factory {
        private val appContext = context.applicationContext

        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            val httpClient = HttpJsonClient()
            val networkMonitor = NetworkMonitor(appContext)
            val repository = AuthorizedMediaRepository(
                networkMonitor = networkMonitor,
                sources = listOf(
                    YouTubeAuthorizedSource(httpClient, authorizedResolverEndpoint),
                    FacebookAuthorizedSource(httpClient, authorizedResolverEndpoint),
                    InstagramAuthorizedSource(httpClient, authorizedResolverEndpoint)
                )
            )
            val downloadManager = VideoDownloadManager(appContext)
            val localDownloadsRepository = LocalDownloadsRepository(appContext)
            return CowViewModel(repository, downloadManager, localDownloadsRepository) as T
        }
    }
}
