package com.example

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.example.data.remote.ApkUpdateDownloadState
import com.example.data.remote.GitHubReleaseInfo
import com.example.feature.settings.MorphingUpdateActionButton
import com.example.feature.shell.GridNavEvent
import com.example.feature.updates.WhatsNewChangeItem
import com.example.feature.updates.WhatsNewSplashContent
import com.example.feature.updates.WhatsNewSplashOverlay
import com.example.ui.theme.KoreDSTheme
import kotlinx.coroutines.flow.MutableSharedFlow
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class UpdatesUiRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun morphingUpdateButton_transitionsFromDownloadToProgressFillToInstall() {
        val sampleRelease = GitHubReleaseInfo(
            tagName = "v1.5.0",
            name = "KoreDS v1.5.0",
            changelogSummary = "- Faster scans",
            isPreRelease = false,
            publishedAt = "2026-12-22T00:00:00Z",
            htmlUrl = "https://github.com/KVN-92/KoreDS/releases/tag/v1.5.0",
            apkAssetName = "KoreDS-v1.5.0.apk",
            apkAssetSizeBytes = 20_000_000L,
            apkDownloadUrl = "https://github.com/KVN-92/KoreDS/releases/download/v1.5.0/KoreDS.apk",
            isPrivateRepo = false
        )
        var downloading by mutableStateOf<ApkUpdateDownloadState.Downloading?>(null)
        var ready by mutableStateOf<ApkUpdateDownloadState.ReadyToInstall?>(null)
        var clickCount = 0

        composeRule.setContent {
            KoreDSTheme {
                MorphingUpdateActionButton(
                    release = sampleRelease,
                    downloadingState = downloading,
                    readyState = ready,
                    onClick = { clickCount++ }
                )
            }
        }

        // Phase 1: Download
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("settings_github_morph_action_button").assertIsDisplayed()
        composeRule.onNodeWithText("Download").assertIsDisplayed()
        composeRule.onNodeWithTag("settings_github_morph_action_button").performClick()
        assertEquals(1, clickCount)

        // Phase 2: Downloading (button fills like a progress bar)
        composeRule.runOnIdle {
            downloading = ApkUpdateDownloadState.Downloading(
                tagName = "v1.5.0",
                fileName = "KoreDS-v1.5.0.apk",
                downloadedBytes = 10_000_000L,
                totalBytes = 20_000_000L
            )
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("settings_github_download_progress_fill", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithText("50%", substring = true).assertIsDisplayed()

        // Phase 3: Ready -> morphs cleanly to Install
        composeRule.runOnIdle {
            downloading = null
            ready = ApkUpdateDownloadState.ReadyToInstall(
                tagName = "v1.5.0",
                fileName = "KoreDS-v1.5.0.apk",
                apkFilePath = "/tmp/KoreDS-v1.5.0.apk"
            )
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Install").assertIsDisplayed()
        composeRule.onNodeWithTag("settings_github_morph_action_button").performClick()
        assertEquals(2, clickCount)
    }

    @Test
    fun whatsNewSplashOverlay_showsReleaseChangesAndDismissesViaTouchAndController() {
        val navEvents = MutableSharedFlow<GridNavEvent>(extraBufferCapacity = 8)
        var dismissCount = 0
        val content = WhatsNewSplashContent(
            versionLabel = "v1.5.0",
            releaseTitle = "KoreDS v1.5.0",
            items = listOf(
                WhatsNewChangeItem("One-Button Updates", "Download button fills with progress and turns into Install."),
                WhatsNewChangeItem("What's New Screen", "Shows every update's highlights on launch.")
            ),
            isFromCachedRelease = true
        )

        composeRule.setContent {
            KoreDSTheme {
                WhatsNewSplashOverlay(
                    content = content,
                    isControllerMode = true,
                    onDismiss = { dismissCount++ },
                    navEvents = navEvents
                )
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("whats_new_splash_overlay").assertIsDisplayed()
        composeRule.onNodeWithText("Updated to v1.5.0").assertIsDisplayed()
        composeRule.onNodeWithText("One-Button Updates").assertIsDisplayed()

        // Touch Dismiss button works
        composeRule.onNodeWithTag("whats_new_dismiss_button").performClick()
        composeRule.waitForIdle()
        assertEquals(1, dismissCount)

        // Controller Confirm also dismisses cleanly
        composeRule.runOnIdle { navEvents.tryEmit(GridNavEvent.CONFIRM) }
        composeRule.waitForIdle()
        assertEquals(2, dismissCount)
    }
}
