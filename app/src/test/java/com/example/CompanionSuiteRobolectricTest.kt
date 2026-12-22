package com.example

import android.view.KeyEvent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.example.data.local.FaceButtonLayout
import com.example.data.local.GameEntity
import com.example.data.local.RommAuthMode
import com.example.data.local.UserSettings
import com.example.feature.gamecompanion.CompanionPlaystylePreset
import com.example.feature.gamecompanion.CompanionSpeedrunWidget
import com.example.feature.gamecompanion.CompanionTweaksConfig
import com.example.feature.gamecompanion.GameCompanionDeck
import com.example.feature.gamecompanion.GameCompanionProfile
import com.example.feature.gamecompanion.GameCompanionSettingsCard
import com.example.feature.gamecompanion.GameCompanionUiState
import com.example.feature.gamecompanion.GameCompanionWidget
import com.example.feature.gamecompanion.PendingShortcutConflict
import com.example.feature.gamecompanion.ShortcutCaptureUiState
import com.example.feature.gamecompanion.ShortcutConflictReport
import com.example.feature.gamecompanion.SpeedrunEngine
import com.example.feature.gamecompanion.SpeedrunExportFormat
import com.example.feature.gamecompanion.SpeedrunImportPreview
import com.example.feature.gamecompanion.SpeedrunInputToken
import com.example.feature.gamecompanion.SpeedrunLiveState
import com.example.feature.gamecompanion.SpeedrunRunData
import com.example.feature.gamecompanion.SpeedrunRunStatus
import com.example.feature.gamecompanion.SpeedrunShortcutAction
import com.example.feature.gamecompanion.SpeedrunShortcutBinding
import com.example.feature.gamecompanion.SpeedrunShortcutsConfig
import com.example.feature.gamecompanion.SpeedrunSplit
import com.example.feature.gamecompanion.SpeedrunTweaks
import com.example.feature.gamecompanion.WalkthroughSearchEngine
import com.example.system.SystemPermissionState
import com.example.system.SystemPermissionsManager
import com.example.ui.theme.KoreDSTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class CompanionSuiteRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun sampleGame(): GameEntity = GameEntity(
        id = "snes::sm",
        consoleSlug = "snes",
        title = "Super Metroid",
        cleanSearchTitle = "super metroid",
        filePath = "/storage/emulated/0/KoreDS/ROMs/snes/Super Metroid.sfc",
        fileName = "Super Metroid.sfc",
        fileSizeBytes = 3_145_728L
    )

    private fun sampleProfile(): GameCompanionProfile = GameCompanionProfile(
        gameId = "snes::sm",
        enabledWidgets = listOf(GameCompanionWidget.SPEEDRUN, GameCompanionWidget.NOTES),
        speedrunGameName = "Super Metroid",
        speedrunCategoryName = "Any%",
        speedrunSplits = listOf(
            SpeedrunSplit("s1", "Ceres", pbSplitTimeMs = 120_000L, bestSegmentMs = 115_000L),
            SpeedrunSplit("s2", "Kraid", pbSplitTimeMs = 480_000L, bestSegmentMs = 340_000L)
        ),
        speedrunPbMs = 480_000L,
        speedrunAttempts = 5
    )

    @Test
    fun speedrunWidget_simpleModeRecordsLapsAndShowsSaveLapsAsSplits() {
        var speedrunState by mutableStateOf(
            SpeedrunLiveState(gameId = "snes::sm", status = SpeedrunRunStatus.RUNNING, elapsedMs = 15_420L)
        )
        var promotedCount = 0

        composeRule.setContent {
            KoreDSTheme {
                CompanionSpeedrunWidget(
                    gameId = "snes::sm",
                    gameTitle = "Super Metroid",
                    profile = sampleProfile(),
                    liveState = speedrunState,
                    tweaks = SpeedrunTweaks(simpleMode = true),
                    shortcutsConfig = SpeedrunShortcutsConfig.DEFAULT,
                    isExternalKeyboardConnected = true,
                    pendingImportPreview = null,
                    onToggleSimpleMode = {},
                    onToggleHotkeysEnabled = {},
                    onStartRun = { speedrunState = speedrunState.copy(status = SpeedrunRunStatus.RUNNING) },
                    onPauseRun = { speedrunState = speedrunState.copy(status = SpeedrunRunStatus.PAUSED) },
                    onSplit = {
                        speedrunState = SpeedrunEngine.recordSimpleLap(speedrunState, speedrunState.elapsedMs + 5_000L)
                        null
                    },
                    onSkipSegment = {},
                    onUndoSplit = {},
                    onRequestReset = {},
                    onConfirmReset = {},
                    onDismissReset = {},
                    onConfirmSavePb = {},
                    onDeclineSavePb = {},
                    onDismissAutoSavedPb = {},
                    onPromoteSimpleLaps = { promotedCount++ },
                    onUpdateMetadata = { _, _, _ -> },
                    onAddSplit = {},
                    onUpdateSplitDetails = { _, _, _, _ -> },
                    onDeleteSplit = {},
                    onMoveSplit = { _, _ -> },
                    onRequestImportFile = {},
                    onApplyImportPreview = {},
                    onDismissImportPreview = {},
                    onRequestExportFormat = {},
                    onDispatchKeyEvent = { _, _, _ -> false },
                    onOpenTweaks = {},
                    onRequestImeFocus = {}
                )
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("speedrun_simple_mode_root").assertIsDisplayed()
        composeRule.onNodeWithTag("speedrun_simple_big_split_pad").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("speedrun_simple_lap_1").assertIsDisplayed()

        // Pause so "Save Laps as Splits" becomes available
        composeRule.onNodeWithTag("speedrun_pause_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("speedrun_save_laps_as_splits_button").assertIsDisplayed().performClick()
        assertEquals(1, promotedCount)
    }

    @Test
    fun speedrunWidget_proModeDisplaysLiveDeltaSkipUndoAndImportPreview() {
        var appliedImport = false
        val preview = SpeedrunImportPreview(
            format = SpeedrunExportFormat.LSS,
            fileName = "super_metroid.lss",
            runData = SpeedrunRunData(
                gameName = "Super Metroid",
                categoryName = "100%",
                attemptCount = 12,
                offsetMs = 0L,
                segments = listOf(SpeedrunSplit("1", "Ceres", pbSplitTimeMs = 120_000L))
            )
        )

        composeRule.setContent {
            KoreDSTheme {
                CompanionSpeedrunWidget(
                    gameId = "snes::sm",
                    gameTitle = "Super Metroid",
                    profile = sampleProfile(),
                    liveState = SpeedrunLiveState(
                        gameId = "snes::sm",
                        status = SpeedrunRunStatus.RUNNING,
                        elapsedMs = 110_000L,
                        currentSplitIndex = 0
                    ),
                    tweaks = SpeedrunTweaks(simpleMode = false),
                    shortcutsConfig = SpeedrunShortcutsConfig.DEFAULT,
                    isExternalKeyboardConnected = true,
                    pendingImportPreview = preview,
                    onToggleSimpleMode = {},
                    onToggleHotkeysEnabled = {},
                    onStartRun = {},
                    onPauseRun = {},
                    onSplit = { null },
                    onSkipSegment = {},
                    onUndoSplit = {},
                    onRequestReset = {},
                    onConfirmReset = {},
                    onDismissReset = {},
                    onConfirmSavePb = {},
                    onDeclineSavePb = {},
                    onDismissAutoSavedPb = {},
                    onPromoteSimpleLaps = {},
                    onUpdateMetadata = { _, _, _ -> },
                    onAddSplit = {},
                    onUpdateSplitDetails = { _, _, _, _ -> },
                    onDeleteSplit = {},
                    onMoveSplit = { _, _ -> },
                    onRequestImportFile = {},
                    onApplyImportPreview = { appliedImport = true },
                    onDismissImportPreview = {},
                    onRequestExportFormat = {},
                    onDispatchKeyEvent = { _, _, _ -> false },
                    onOpenTweaks = {},
                    onRequestImeFocus = {}
                )
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("speedrun_live_delta_pill").assertIsDisplayed()
        composeRule.onNodeWithTag("speedrun_skip_button").assertIsDisplayed()
        composeRule.onNodeWithTag("speedrun_undo_button").assertIsDisplayed()
        composeRule.onNodeWithTag("speedrun_import_preview_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("speedrun_import_apply_button").performClick()
        assertTrue(appliedImport)
    }

    @Test
    fun settingsCard_switchesWidgetCategoriesAppliesPresetsAndShowsShortcutCollisionWarning() {
        val context = RuntimeEnvironment.getApplication()
        val permissionsManager = SystemPermissionsManager(context)
        val settings = UserSettings(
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
        var appliedPreset: CompanionPlaystylePreset? = null
        var savedConflictAnyway = false

        val conflict = PendingShortcutConflict(
            action = SpeedrunShortcutAction.SPLIT,
            report = ShortcutConflictReport(
                binding = SpeedrunShortcutBinding(listOf(SpeedrunInputToken.key(KeyEvent.KEYCODE_BUTTON_A))),
                conflicts = listOf("KoreDS shortcut: Confirm / Launch Game (A)")
            )
        )

        composeRule.setContent {
            KoreDSTheme {
                GameCompanionSettingsCard(
                    settings = settings,
                    permissionState = SystemPermissionState(),
                    permissionsManager = permissionsManager,
                    allGames = listOf(sampleGame()),
                    companionState = GameCompanionUiState(
                        studioSelectedGameId = "snes::sm",
                        shortcutCapture = ShortcutCaptureUiState(
                            pendingConflict = conflict,
                            isExternalKeyboardConnected = true
                        )
                    ),
                    inlineFeedback = null,
                    onSetPersistentOverlay = {},
                    onSelectStudioGame = {},
                    onToggleWidget = { _, _ -> },
                    onMoveWidget = { _, _, _ -> },
                    onCopyLayout = { _, _, _ -> },
                    onResetGameToHomeOnly = {},
                    onOpenLivePreview = {},
                    onUpdateGlobalTweaks = {},
                    onApplyPlaystylePreset = { appliedPreset = it },
                    onResetTweaksCategory = {},
                    onUpdateShortcutsConfig = {},
                    onStartShortcutCapture = {},
                    onCancelShortcutCapture = {},
                    onFeedCapturedToken = {},
                    onCommitCapturedShortcut = {},
                    onSaveConflictingShortcutAnyway = { savedConflictAnyway = true },
                    onDismissShortcutConflict = {},
                    onClearShortcutBinding = {}
                )
            }
        }

        composeRule.waitForIdle()
        // Playstyle preset inside Studio tab
        composeRule.onNodeWithTag("companion_preset_speedrunner").performClick()
        assertEquals(CompanionPlaystylePreset.SPEEDRUNNER, appliedPreset)

        // Switch top category chip to Speedrun and verify collision warning + Save Anyway
        composeRule.onNodeWithTag("companion_settings_chip_SPEEDRUN").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("settings_speedrun_shortcuts_card").assertIsDisplayed()
        composeRule.onNodeWithTag("speedrun_shortcut_conflict_warning").assertIsDisplayed()
        composeRule.onNodeWithTag("speedrun_conflict_save_anyway_button").performClick()
        assertTrue(savedConflictAnyway)
    }

    @Test
    fun companionDeck_opensInlineTweaksSheetAndTogglesPerGameOverride() {
        var overrideEnabled = false
        composeRule.setContent {
            KoreDSTheme {
                GameCompanionDeck(
                    game = sampleGame(),
                    profile = sampleProfile(),
                    sessionElapsedMs = 60_000L,
                    speedrunState = SpeedrunLiveState(gameId = "snes::sm"),
                    tweaks = CompanionTweaksConfig.DEFAULT,
                    isRaConfigured = false,
                    raAchievements = emptyList(),
                    isRaRefreshing = false,
                    activeWalkthroughEngine = WalkthroughSearchEngine.GOOGLE,
                    installedApps = emptyList(),
                    effectiveRomsPath = "/storage/emulated/0/KoreDS/ROMs",
                    isManualOledDimmed = false,
                    onSetPerGameOverride = { overrideEnabled = it },
                    onToggleWidget = {},
                    onMoveWidget = { _, _ -> },
                    onResetHomeOnly = {},
                    onTogglePinAchievement = {},
                    onRefreshRaNow = {},
                    onStartSpeedrun = {},
                    onPauseSpeedrun = {},
                    onSplitSpeedrun = { null },
                    onUndoSpeedrunSplit = {},
                    onRequestResetSpeedrun = {},
                    onConfirmResetSpeedrun = {},
                    onDismissResetSpeedrun = {},
                    onConfirmSavePb = {},
                    onDeclineSavePb = {},
                    onAddSpeedrunSplit = {},
                    onDeleteSpeedrunSplit = {},
                    onMoveSpeedrunSplit = { _, _ -> },
                    onNotesChanged = {},
                    onAppendNoteSnippet = {},
                    onAddChecklistItem = {},
                    onToggleChecklistItem = {},
                    onDeleteChecklistItem = {},
                    onAddPinnedApp = {},
                    onRemovePinnedApp = {},
                    onLaunchAppOnSecondScreen = {},
                    onSelectWalkthroughEngine = {},
                    onLaunchUrlOnSecondScreen = {},
                    onSetManualOledDimmed = {},
                    onReturnToKoreDs = {}
                )
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("home_tweaks_button").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("companion_tweaks_sheet").assertIsDisplayed()
        composeRule.onNodeWithText("Override for This Game Only").assertIsDisplayed()
        composeRule.onNodeWithTag("companion_per_game_override_switch").performClick()
        assertTrue(overrideEnabled)
    }
}
