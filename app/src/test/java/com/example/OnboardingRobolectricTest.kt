package com.example

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.example.core.storage.WorkspaceStatusSnapshot
import com.example.data.local.FaceButtonLayout
import com.example.data.local.RommAuthMode
import com.example.data.local.UserSettings
import com.example.feature.cloud.CloudLibraryUiState
import com.example.feature.onboarding.OnboardingAccountModal
import com.example.feature.onboarding.OnboardingCompanionView
import com.example.feature.onboarding.OnboardingSessionState
import com.example.feature.onboarding.OnboardingStep
import com.example.feature.onboarding.OnboardingWizardOverlay
import com.example.feature.retroachievements.RetroAchievementsUiState
import com.example.system.SystemPermissionState
import com.example.system.SystemPermissionsManager
import com.example.ui.theme.KoreDSTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w960dp-h720dp-land")
class OnboardingRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun sampleSettings() = UserSettings(
        rootRomsPath = "/storage/emulated/0/KoreDS/ROMs",
        buttonLayout = FaceButtonLayout.NINTENDO,
        focusHapticsEnabled = true,
        rommBaseUrl = "",
        rommAuthMode = RommAuthMode.OAUTH,
        rommUsername = "",
        rommAccessToken = "",
        rommApiToken = "",
        raUsername = "",
        raApiKey = ""
    )

    @Test
    fun onboardingWizard_walksAllEightStepsWithCompanionGuidePermissionsAndAccountModal() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val permissionsManager = SystemPermissionsManager(context)
        var state by mutableStateOf(
            OnboardingSessionState(
                isActive = true,
                isRerunFromSettings = false,
                currentStep = OnboardingStep.WELCOME,
                highestStepReached = 0
            )
        )
        var settings by mutableStateOf(sampleSettings())
        var finishCount = 0

        composeRule.setContent {
            KoreDSTheme {
                Column(modifier = Modifier.fillMaxSize()) {
                    OnboardingWizardOverlay(
                        onboardingState = state,
                        settings = settings,
                        permissionState = SystemPermissionState(),
                        workspaceStatus = WorkspaceStatusSnapshot(),
                        permissionsManager = permissionsManager,
                        cloudState = CloudLibraryUiState(),
                        raState = RetroAchievementsUiState(),
                        installedEmulatorCount = 3,
                        detectedCoreCount = 12,
                        isScanningEmulators = false,
                        isDualScreenActive = true,
                        useTransparentCards = true,
                        isControllerMode = false,
                        onSelectStep = { next ->
                            state = state.copy(
                                currentStep = next,
                                highestStepReached = maxOf(state.highestStepReached, next.index),
                                focusedItemId = null
                            )
                        },
                        onFocusedItemChanged = { id -> state = state.copy(focusedItemId = id) },
                        onShowSkipConfirm = { show -> state = state.copy(showSkipConfirmDialog = show) },
                        onSetAccountModal = { modal -> state = state.copy(activeAccountModal = modal) },
                        onToggleMorePermissions = {
                            state = state.copy(showMorePermissions = !state.showMorePermissions)
                        },
                        onRefreshPermissions = {},
                        onSetButtonLayout = { settings = settings.copy(buttonLayout = it) },
                        onSetHaptics = { settings = settings.copy(focusHapticsEnabled = it) },
                        onSetUiSounds = { settings = settings.copy(uiSoundsEnabled = it) },
                        onSetDisplayMode = { settings = settings.copy(displayMode = it) },
                        onSetRefreshRate = { settings = settings.copy(appRefreshRate = it) },
                        onSetPerPageThemes = { settings = settings.copy(perPageThemesEnabled = it) },
                        onSetOsAccent = { settings = settings.copy(osThemeAccent = it) },
                        onSetBackdrop = { settings = settings.copy(atmosphericBackdropEnabled = it) },
                        onApplyWorkspaceFolder = {},
                        onApplyMicroSdFolder = {},
                        onCreateConsoleFolders = {},
                        onRescanEmulators = {},
                        onApplyHomePreset = {},
                        onSetTransparentCards = {},
                        onSetShowAppsPage = { settings = settings.copy(showAppsPage = it) },
                        onSetShowCloudPage = { settings = settings.copy(showCloudPage = it) },
                        onSetShowTrophiesPage = { settings = settings.copy(showTrophiesPage = it) },
                        onSetShowDownloadsPage = { settings = settings.copy(showDownloadsPage = it) },
                        onRommLogin = { _, _, _, _, _ -> },
                        onRaSaveAndSync = { _, _ -> },
                        onSetTextEditing = {},
                        onFinish = { finishCount++ },
                        onExitBackToSettings = {},
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                    )
                    OnboardingCompanionView(
                        onboardingState = state,
                        settings = settings,
                        permissionState = SystemPermissionState(),
                        isDualScreenActive = true,
                        onSelectStep = { next ->
                            state = state.copy(
                                currentStep = next,
                                highestStepReached = maxOf(state.highestStepReached, next.index)
                            )
                        },
                        onStepBack = {
                            state = state.copy(currentStep = OnboardingStep.fromIndex(state.currentStep.index - 1))
                        },
                        onStepNext = {
                            val next = OnboardingStep.fromIndex(state.currentStep.index + 1)
                            state = state.copy(
                                currentStep = next,
                                highestStepReached = maxOf(state.highestStepReached, next.index)
                            )
                        },
                        onFinish = { finishCount++ },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(220.dp)
                    )
                }
            }
        }

        // 1. Welcome step + gentle Skip confirmation modal
        composeRule.onNodeWithTag("onboarding_wizard_overlay").assertIsDisplayed()
        composeRule.onNodeWithTag("onboarding_companion_view").assertIsDisplayed()
        composeRule.onNodeWithText("Welcome home, player").assertIsDisplayed()
        composeRule.onNodeWithTag("onboarding_skip_button").performClick()
        composeRule.onNodeWithTag("onboarding_skip_confirm_dialog").assertIsDisplayed()
        composeRule.onNodeWithText("Keep Setting Up").performClick()
        composeRule.onNodeWithTag("onboarding_skip_confirm_dialog").assertDoesNotExist()

        // 2. Controls step
        composeRule.onNodeWithTag("onboarding_start_button").performClick()
        composeRule.onNodeWithTag("onboarding_layout_xbox").performScrollTo().performClick()
        assertEquals(FaceButtonLayout.XBOX, settings.buttonLayout)

        // 3. Display & Theme step
        composeRule.onNodeWithTag("onboarding_next_button").performClick()
        composeRule.onNodeWithText("Display & Console Look").assertIsDisplayed()

        // 4. Permissions step (Essential + Recommended + expandable More Optional + Set Up Later)
        composeRule.onNodeWithTag("onboarding_next_button").performClick()
        composeRule.onNodeWithTag("onboarding_perm_storage").assertIsDisplayed()
        composeRule.onNodeWithTag("onboarding_perm_overlay").assertIsDisplayed()
        composeRule.onNodeWithTag("onboarding_perm_home").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("onboarding_more_permissions_toggle").performScrollTo().performClick()
        composeRule.onNodeWithText("Home Weather Location").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Set Up Later").assertIsDisplayed()

        // 5. Folders & Emulators step
        composeRule.onNodeWithTag("onboarding_next_button").performClick()
        composeRule.onNodeWithTag("onboarding_pick_workspace_button").assertIsDisplayed()
        composeRule.onNodeWithTag("onboarding_create_folders_button").performScrollTo().assertIsDisplayed()

        // 6. Home Hub & Pages step
        composeRule.onNodeWithTag("onboarding_next_button").performClick()
        composeRule.onNodeWithTag("onboarding_preset_balanced_hub").assertIsDisplayed()

        // 7. Accounts step (optional modal open & close)
        composeRule.onNodeWithTag("onboarding_next_button").performClick()
        composeRule.onNodeWithTag("onboarding_connect_romm_button").performClick()
        composeRule.onNodeWithTag("onboarding_romm_login_dialog").assertIsDisplayed()
        composeRule.onNodeWithText("Close").performClick()
        composeRule.onNodeWithTag("onboarding_connect_ra_button").performClick()
        composeRule.onNodeWithTag("onboarding_ra_login_dialog").assertIsDisplayed()
        composeRule.onNodeWithText("Close").performClick()

        // 8. Ready step -> Enter KoreDS
        composeRule.onNodeWithTag("onboarding_next_button").performClick()
        composeRule.onNodeWithTag("onboarding_finish_button").performScrollTo().performClick()
        assertEquals(1, finishCount)
        assertTrue(state.highestStepReached == 7)
    }
}
