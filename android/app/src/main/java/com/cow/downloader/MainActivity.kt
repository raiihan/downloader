package com.cow.downloader

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cow.downloader.data.download.LocalDownloadedFile
import com.cow.downloader.intent.ShareIntentParser
import com.cow.downloader.ui.components.DownloadsSheet
import com.cow.downloader.ui.screen.HomeScreen
import com.cow.downloader.ui.theme.CowTheme
import com.cow.downloader.ui.viewmodel.CowViewModel

/**
 * Single-activity host for Cow's Jetpack Compose UI.
 *
 * Phase 8 connects [DownloadsSheet] so users can view, open, or delete
 * downloaded video files directly from `Downloads/Cow/` without retaining
 * any internal history database.
 */
class MainActivity : ComponentActivity() {

    private val viewModel: CowViewModel by viewModels {
        CowViewModel.Factory(applicationContext)
    }

    private val legacyStoragePermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            viewModel.onPrimaryActionClicked()
        } else {
            viewModel.onTransientNotice("Storage permission is required on Android 8–9 to save videos to Downloads.")
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        if (savedInstanceState == null) {
            handleIncomingShareIntent(intent)
        }

        setContent {
            CowTheme {
                val uiState by viewModel.uiState.collectAsStateWithLifecycle()

                HomeScreen(
                    uiState = uiState,
                    onUrlChanged = viewModel::onUrlChanged,
                    onPasteUrl = viewModel::onPasteUrl,
                    onClearUrl = viewModel::onClearUrl,
                    onQualitySelected = viewModel::onQualitySelected,
                    onCancelDownload = viewModel::onCancelDownload,
                    onDismissDownloadStatus = viewModel::onDismissDownloadStatus,
                    onTransientNotice = viewModel::onTransientNotice,
                    onDismissError = viewModel::onDismissError,
                    onPrimaryActionClick = {
                        val readyToDownload = uiState.videoMetadata?.sourcePermitsDownload == true &&
                            uiState.selectedOption != null
                        if (readyToDownload && needsLegacyStoragePermission()) {
                            legacyStoragePermissionLauncher.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
                        } else {
                            viewModel.onPrimaryActionClicked()
                        }
                    },
                    onOpenDownloadsClick = viewModel::onOpenDownloadsSheet
                )

                if (uiState.showDownloadsSheet) {
                    DownloadsSheet(
                        files = uiState.downloadedFiles,
                        isLoading = uiState.isLoadingDownloads,
                        onOpenFile = ::openDownloadedFile,
                        onDeleteFile = viewModel::onDeleteDownloadedFile,
                        onDismiss = viewModel::onDismissDownloadsSheet
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingShareIntent(intent)
    }

    private fun openDownloadedFile(file: LocalDownloadedFile) {
        val openIntent = viewModel.buildOpenFileIntent(file)
        try {
            startActivity(Intent.createChooser(openIntent, file.displayName))
        } catch (_: ActivityNotFoundException) {
            viewModel.onTransientNotice("No video player app found to open ${file.displayName}.")
        }
    }

    private fun needsLegacyStoragePermission(): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) return false
        return ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.WRITE_EXTERNAL_STORAGE
        ) != PackageManager.PERMISSION_GRANTED
    }

    private fun handleIncomingShareIntent(incomingIntent: Intent?) {
        if (incomingIntent?.action != Intent.ACTION_SEND) return
        val extracted = ShareIntentParser.extractSharedText(incomingIntent)
        viewModel.onSharedLinkReceived(extracted)
    }
}
