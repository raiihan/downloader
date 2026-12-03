package com.cow.downloader.ui.screen

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import com.cow.downloader.domain.model.SupportedPlatform
import com.cow.downloader.ui.state.CowUiState
import com.cow.downloader.ui.theme.CowTheme
import org.junit.Rule
import org.junit.Test

class HomeScreenTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun homeScreenDisplaysCoreControlsAndDetectedPlatformBadge() {
        composeTestRule.setContent {
            CowTheme {
                HomeScreen(
                    uiState = CowUiState(
                        urlInput = "https://youtu.be/dQw4w9WgXcQ",
                        detectedPlatform = SupportedPlatform.YOUTUBE
                    ),
                    onUrlChanged = {},
                    onPasteUrl = {},
                    onClearUrl = {},
                    onQualitySelected = {},
                    onCancelDownload = {},
                    onDismissDownloadStatus = {},
                    onTransientNotice = {},
                    onDismissError = {},
                    onPrimaryActionClick = {},
                    onOpenDownloadsClick = {}
                )
            }
        }

        composeTestRule.onNodeWithText("Cow").assertIsDisplayed()
        composeTestRule.onNodeWithText("YouTube").assertIsDisplayed()
        composeTestRule.onNodeWithText("Paste").assertIsDisplayed()
        composeTestRule.onNodeWithText("Clear").assertIsDisplayed()
        composeTestRule.onNodeWithText("Check & Download").assertIsDisplayed()
    }
}
