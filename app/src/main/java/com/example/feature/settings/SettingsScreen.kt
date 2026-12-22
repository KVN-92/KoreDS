package com.example.feature.settings

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Gamepad
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.SystemUpdateAlt
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.core.storage.KoreWorkspaceManager
import com.example.data.local.DisplayMode
import com.example.data.local.FaceButtonLayout
import com.example.data.local.GridDensity
import com.example.data.local.LandscapeTopBarMode
import com.example.data.remote.ScrapeProgress
import com.example.data.remote.UpdateCheckState
import com.example.feature.shell.GridNavEvent
import com.example.feature.shell.SettingsCategory
import com.example.feature.shell.SettingsFocusZone
import com.example.system.AppRefreshRate
import com.example.system.RefreshRateController
import com.example.system.SystemPermissionsManager
import com.example.ui.adaptive.KoreAdaptiveLayout
import com.example.ui.components.KoreAlertDialog
import com.example.ui.components.PermissionsHubCard
import com.example.util.HapticHelper
import com.example.util.UiSoundEffect
import com.example.util.UiSoundEngine
import java.io.File
import kotlin.math.roundToInt
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow

private val WhiteIceFocusColor = Color(0xFFF4FAFF)
private val WhiteIceInkColor = Color(0xFF070A0F)

private enum class FolderPickTarget {
    WORKSPACE_ROOT,
    CUSTOM_ROMS,
    CUSTOM_MEDIA,
    SECONDARY_ROMS
}

/**
 * Two-pane master-detail Settings screen featuring a collapsible 30% White-Ice left category rail
 * (General, Controller, Emulators, Storage & Backup, Updates & About) and an independently scrollable
 * 70% right content pane with zero pop-up toast banners.
 */
@Composable
fun SettingsScreen(
    uiState: SettingsUiState,
    modifier: Modifier = Modifier,
    activeCategory: SettingsCategory = SettingsCategory.GENERAL,
    focusZone: SettingsFocusZone = SettingsFocusZone.CATEGORY_RAIL,
    isDualScreenModeActive: Boolean,
    permissionsManager: SystemPermissionsManager,
    scrapeProgress: ScrapeProgress,
    adaptiveLayout: KoreAdaptiveLayout,
    onSelectCategory: (SettingsCategory) -> Unit = {},
    onFocusZoneChanged: (SettingsFocusZone) -> Unit = {},
    onSetImmersiveMode: (Boolean) -> Unit = {},
    onSetDisplayMode: (DisplayMode) -> Unit,
    onSetSwapPrimaryAndSecondaryScreens: (Boolean) -> Unit,
    onSetAppRefreshRate: (AppRefreshRate) -> Unit,
    onSetGridDensity: (GridDensity) -> Unit,
    @Suppress("UNUSED_PARAMETER")
    onSetLandscapeTopBarMode: (LandscapeTopBarMode) -> Unit = {},
    @Suppress("UNUSED_PARAMETER")
    onSetHideEmptyConsoles: (Boolean) -> Unit = {},
    onSetShowHiddenGames: (Boolean) -> Unit = {},
    onSetShowCloudPage: (Boolean) -> Unit = {},
    onSetShowTrophiesPage: (Boolean) -> Unit = {},
    onSetCompanionOledDimSeconds: (Int) -> Unit = {},
    onSetButtonLayout: (FaceButtonLayout) -> Unit,
    onSetSwapPhysicalAbSignals: (Boolean) -> Unit = {},
    onSetFocusHaptics: (Boolean) -> Unit,
    onSetUiSoundsEnabled: (Boolean) -> Unit = {},
    onSetSmoothRepeatScroll: (Boolean) -> Unit = {},
    onSetAnalogDeadzone: (Float) -> Unit = {},
    onSetPersistentSecondaryOverlay: (Boolean) -> Unit,
    onSetAutoGamingDnd: (Boolean) -> Unit,
    onSetShowCompanionTicker: (Boolean) -> Unit,
    onSaveWorkspaceAndScan: (
        workspaceRootPath: String,
        useCustomRoms: Boolean,
        customRomsPath: String,
        useCustomMedia: Boolean,
        customMediaPath: String,
        useSecondaryRoms: Boolean,
        secondaryRomsPath: String
    ) -> Unit,
    onCreateFullWorkspace: (
        workspaceRootPath: String,
        useCustomRoms: Boolean,
        customRomsPath: String,
        useCustomMedia: Boolean,
        customMediaPath: String
    ) -> Unit,
    onCreateEsdeRomFolders: (effectiveRomsPath: String) -> Unit,
    onCreateEsdeMediaFolders: (effectiveMediaPath: String) -> Unit,
    onScrapeMissing: () -> Unit,
    onRescrapeAll: () -> Unit,
    onCancelScrape: () -> Unit = {},
    onExportFullBackup: () -> Unit = {},
    onPrepareFullBackupRestore: () -> Unit = {},
    onConfirmFullBackupRestore: () -> Unit = {},
    onCancelFullBackupRestore: () -> Unit = {},
    onExportEmulatorConfig: () -> Unit = {},
    onImportEmulatorConfig: () -> Unit = {},
    onClearImageCache: () -> Unit = {},
    onClearUpdateApks: () -> Unit = {},
    onSaveGitHubAndCheckUpdates: (String, String, Boolean, Boolean) -> Unit,
    onSetIncludePreReleases: (Boolean) -> Unit,
    onSetAutoCheckUpdates: (Boolean) -> Unit,
    onOpenUpdateDialog: () -> Unit,
    onClearCredentials: () -> Unit,
    onRefreshStoragePermission: () -> Unit,
    installedEmulatorCount: Int = 0,
    detectedRetroArchCoreCount: Int = 0,
    manualOverrideCount: Int = 0,
    isScanningEmulators: Boolean = false,
    onOpenEmulatorManager: () -> Unit = {},
    onRescanEmulatorsNow: () -> Unit = {},
    isSettingsTextEditing: Boolean = false,
    settingsNavEvents: SharedFlow<GridNavEvent> = remember { MutableSharedFlow() },
    onSetSettingsTextEditing: (Boolean) -> Unit = {},
    onCornerOverlapChanged: (Boolean, Boolean) -> Unit = { _, _ -> }
) {
    // Back inside right pane returns focus to the 30% category rail; Back on the rail is a strict no-op (never jumps pages).
    BackHandler(enabled = focusZone == SettingsFocusZone.CATEGORY_CONTENT && !isSettingsTextEditing) {
        onFocusZoneChanged(SettingsFocusZone.CATEGORY_RAIL)
    }

    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val settings = uiState.settings
    val navigator = remember { SettingsControllerNavigatorState() }
    val verticalScrollState = rememberScrollState()

    val currentActiveCategory by rememberUpdatedState(activeCategory)
    val currentFocusZone by rememberUpdatedState(focusZone)
    val currentOnSelectCategory by rememberUpdatedState(onSelectCategory)
    val currentOnFocusZoneChanged by rememberUpdatedState(onFocusZoneChanged)

    var workspaceRootInput by remember(settings.workspaceRootPath) {
        mutableStateOf(settings.workspaceRootPath)
    }
    var useCustomRomsInput by remember(settings.useCustomRomsPath) {
        mutableStateOf(settings.useCustomRomsPath)
    }
    var customRomsInput by remember(settings.rootRomsPath) {
        mutableStateOf(settings.rootRomsPath)
    }
    var useCustomMediaInput by remember(settings.useCustomMediaPath) {
        mutableStateOf(settings.useCustomMediaPath)
    }
    var customMediaInput by remember(settings.customMediaPath) {
        mutableStateOf(settings.customMediaPath)
    }
    var useSecondaryRomsInput by remember(settings.useSecondaryRomsPath) {
        mutableStateOf(settings.useSecondaryRomsPath)
    }
    var secondaryRomsInput by remember(settings.secondaryRomsPath) {
        mutableStateOf(settings.secondaryRomsPath)
    }
    var pendingPickTarget by remember { mutableStateOf(FolderPickTarget.WORKSPACE_ROOT) }

    var githubRepoInput by remember(settings.githubRepo) { mutableStateOf(settings.githubRepo) }
    var githubTokenInput by remember(settings.githubToken) { mutableStateOf(settings.githubToken) }

    LaunchedEffect(
        settings.workspaceRootPath,
        settings.useCustomRomsPath,
        settings.rootRomsPath,
        settings.useCustomMediaPath,
        settings.customMediaPath,
        settings.useSecondaryRomsPath,
        settings.secondaryRomsPath
    ) {
        workspaceRootInput = settings.workspaceRootPath
        useCustomRomsInput = settings.useCustomRomsPath
        customRomsInput = settings.rootRomsPath
        useCustomMediaInput = settings.useCustomMediaPath
        customMediaInput = settings.customMediaPath
        useSecondaryRomsInput = settings.useSecondaryRomsPath
        secondaryRomsInput = settings.secondaryRomsPath
    }

    val computeEffectiveRoms: () -> String = {
        if (useCustomRomsInput && customRomsInput.isNotBlank()) {
            customRomsInput.trim()
        } else {
            File(workspaceRootInput.trim().ifBlank { "/storage/emulated/0/KoreDS" }, KoreWorkspaceManager.ROMS_DIR_NAME).path
        }
    }

    val computeEffectiveMedia: () -> String = {
        if (useCustomMediaInput && customMediaInput.isNotBlank()) {
            customMediaInput.trim()
        } else {
            File(workspaceRootInput.trim().ifBlank { "/storage/emulated/0/KoreDS" }, KoreWorkspaceManager.MEDIA_DIR_NAME).path
        }
    }

    val handleToggleCustomRoms: (Boolean) -> Unit = { enabled ->
        useCustomRomsInput = enabled
        if (enabled && customRomsInput.isBlank()) {
            customRomsInput = computeEffectiveRoms()
        }
    }

    val handleToggleCustomMedia: (Boolean) -> Unit = { enabled ->
        useCustomMediaInput = enabled
        if (enabled && customMediaInput.isBlank()) {
            customMediaInput = computeEffectiveMedia()
        }
    }

    val handleToggleSecondaryRoms: (Boolean) -> Unit = { enabled ->
        useSecondaryRomsInput = enabled
        if (enabled && secondaryRomsInput.isBlank() && uiState.removableVolumes.isNotEmpty()) {
            secondaryRomsInput = File(uiState.removableVolumes.first(), "ROMs").path
        }
    }

    val folderTreeLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { treeUri ->
        if (treeUri != null) {
            val resolved = resolveDirectoryPathFromTreeUri(treeUri)
            if (resolved != null) {
                when (pendingPickTarget) {
                    FolderPickTarget.WORKSPACE_ROOT -> workspaceRootInput = resolved
                    FolderPickTarget.CUSTOM_ROMS -> {
                        useCustomRomsInput = true
                        customRomsInput = resolved
                    }
                    FolderPickTarget.CUSTOM_MEDIA -> {
                        useCustomMediaInput = true
                        customMediaInput = resolved
                    }
                    FolderPickTarget.SECONDARY_ROMS -> {
                        useSecondaryRomsInput = true
                        secondaryRomsInput = resolved
                    }
                }
                onSaveWorkspaceAndScan(
                    workspaceRootInput,
                    useCustomRomsInput,
                    customRomsInput,
                    useCustomMediaInput,
                    customMediaInput,
                    useSecondaryRomsInput,
                    secondaryRomsInput
                )
            }
        }
    }

    // Build deterministic ordered SettingsRowSpecs matching every visible row in the active category
    val categoryRows = buildList {
        when (activeCategory) {
            SettingsCategory.GENERAL -> {
                add(SettingsRowSpec("immersive_mode", SettingsRowBehavior.Toggle({ settings.immersiveMode }, onSetImmersiveMode)))
                val displayModes = listOf(DisplayMode.AUTO, DisplayMode.SINGLE_SCREEN, DisplayMode.DUAL_SCREEN)
                add(
                    SettingsRowSpec(
                        "display_mode",
                        SettingsRowBehavior.Cycle(
                            optionCount = displayModes.size,
                            currentIndex = { displayModes.indexOf(settings.displayMode).coerceAtLeast(0) },
                            onSelectIndex = { onSetDisplayMode(displayModes[it]) }
                        )
                    )
                )
                if (isDualScreenModeActive) {
                    add(
                        SettingsRowSpec(
                            "swap_screens",
                            SettingsRowBehavior.Toggle({ settings.swapPrimaryAndSecondaryScreens }, onSetSwapPrimaryAndSecondaryScreens)
                        )
                    )
                    val dimOptions = listOf(0, 30, 60, 120, 300)
                    add(
                        SettingsRowSpec(
                            "companion_oled_dim",
                            SettingsRowBehavior.Cycle(
                                optionCount = dimOptions.size,
                                currentIndex = { dimOptions.indexOf(settings.companionOledDimSeconds).coerceAtLeast(0) },
                                onSelectIndex = { onSetCompanionOledDimSeconds(dimOptions[it]) }
                            )
                        )
                    )
                }
                val refreshRates = listOf(AppRefreshRate.HZ_30, AppRefreshRate.HZ_60, AppRefreshRate.HZ_120)
                add(
                    SettingsRowSpec(
                        "refresh_rate",
                        SettingsRowBehavior.Cycle(
                            optionCount = refreshRates.size,
                            currentIndex = { refreshRates.indexOf(settings.appRefreshRate).coerceAtLeast(0) },
                            onSelectIndex = { onSetAppRefreshRate(refreshRates[it]) }
                        )
                    )
                )
                val densities = listOf(GridDensity.COMPACT, GridDensity.COZY, GridDensity.SPACIOUS)
                add(
                    SettingsRowSpec(
                        "grid_density",
                        SettingsRowBehavior.Cycle(
                            optionCount = densities.size,
                            currentIndex = { densities.indexOf(settings.gridDensity).coerceAtLeast(0) },
                            onSelectIndex = { onSetGridDensity(densities[it]) }
                        )
                    )
                )
                add(SettingsRowSpec("show_hidden_games", SettingsRowBehavior.Toggle({ settings.showHiddenGames }, onSetShowHiddenGames)))
                add(SettingsRowSpec("show_cloud_page", SettingsRowBehavior.Toggle({ settings.showCloudPage }, onSetShowCloudPage)))
                add(SettingsRowSpec("show_trophies_page", SettingsRowBehavior.Toggle({ settings.showTrophiesPage }, onSetShowTrophiesPage)))

                // Permissions Hub rows
                add(SettingsRowSpec("perm_default_home", SettingsRowBehavior.ActionGroup(subActionCount = 2)))
                add(SettingsRowSpec("perm_storage", SettingsRowBehavior.ActionGroup()))
                add(SettingsRowSpec("perm_install_apk", SettingsRowBehavior.ActionGroup()))
                add(SettingsRowSpec("perm_usage_stats", SettingsRowBehavior.ActionGroup()))
                add(SettingsRowSpec("perm_notifications", SettingsRowBehavior.ActionGroup()))
                add(SettingsRowSpec("perm_battery", SettingsRowBehavior.ActionGroup()))
                if (isDualScreenModeActive) {
                    add(SettingsRowSpec("perm_overlay", SettingsRowBehavior.ActionGroup()))
                }
                add(SettingsRowSpec("perm_dnd", SettingsRowBehavior.ActionGroup()))
                add(SettingsRowSpec("perm_brightness", SettingsRowBehavior.ActionGroup()))
                add(SettingsRowSpec("perm_bluetooth", SettingsRowBehavior.ActionGroup()))
                add(SettingsRowSpec("perm_notification_listener", SettingsRowBehavior.ActionGroup()))
                add(SettingsRowSpec("perm_microphone", SettingsRowBehavior.ActionGroup()))

                if (isDualScreenModeActive) {
                    add(
                        SettingsRowSpec(
                            "perm_toggle_persistent_overlay",
                            SettingsRowBehavior.Toggle(
                                currentValue = { settings.persistentSecondaryOverlay },
                                onSetValue = { enable ->
                                    if (enable && !uiState.permissionState.canDrawOverlays) {
                                        runCatching {
                                            context.startActivity(
                                                permissionsManager.createOverlayPermissionIntent()
                                                    .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                                            )
                                        }
                                    }
                                    onSetPersistentSecondaryOverlay(enable)
                                }
                            )
                        )
                    )
                }
                add(
                    SettingsRowSpec(
                        "perm_toggle_auto_dnd",
                        SettingsRowBehavior.Toggle(
                            currentValue = { settings.autoGamingDnd },
                            onSetValue = { enable ->
                                if (enable && !uiState.permissionState.hasDndPolicyAccess) {
                                    runCatching {
                                        context.startActivity(
                                            permissionsManager.createDndAccessIntent()
                                                .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                                        )
                                    }
                                }
                                onSetAutoGamingDnd(enable)
                            }
                        )
                    )
                )
                add(
                    SettingsRowSpec(
                        "perm_toggle_companion_ticker",
                        SettingsRowBehavior.Toggle(
                            currentValue = { settings.showCompanionTicker },
                            onSetValue = { enable ->
                                if (enable && !uiState.permissionState.hasNotificationListenerAccess) {
                                    runCatching {
                                        context.startActivity(
                                            permissionsManager.createNotificationListenerIntent()
                                                .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                                        )
                                    }
                                }
                                onSetShowCompanionTicker(enable)
                            }
                        )
                    )
                )
            }

            SettingsCategory.CONTROLLER -> {
                val buttonLayouts = listOf(FaceButtonLayout.NINTENDO, FaceButtonLayout.XBOX)
                add(
                    SettingsRowSpec(
                        "button_layout",
                        SettingsRowBehavior.Cycle(
                            optionCount = buttonLayouts.size,
                            currentIndex = { buttonLayouts.indexOf(settings.buttonLayout).coerceAtLeast(0) },
                            onSelectIndex = { onSetButtonLayout(buttonLayouts[it]) }
                        )
                    )
                )
                add(
                    SettingsRowSpec(
                        "swap_ab_signals",
                        SettingsRowBehavior.Toggle({ settings.swapPhysicalAbSignals }, onSetSwapPhysicalAbSignals)
                    )
                )
                add(
                    SettingsRowSpec(
                        "analog_deadzone",
                        SettingsRowBehavior.Stepper(
                            onStepLeft = {
                                if (settings.analogDeadzone > 0.11f) {
                                    val next = ((settings.analogDeadzone - 0.05f) * 20f).roundToInt() / 20f
                                    onSetAnalogDeadzone(next.coerceIn(0.10f, 0.45f))
                                    true
                                } else {
                                    false
                                }
                            },
                            onStepRight = {
                                if (settings.analogDeadzone < 0.44f) {
                                    val next = ((settings.analogDeadzone + 0.05f) * 20f).roundToInt() / 20f
                                    onSetAnalogDeadzone(next.coerceIn(0.10f, 0.45f))
                                    true
                                } else {
                                    false
                                }
                            }
                        )
                    )
                )
                add(SettingsRowSpec("smooth_repeat", SettingsRowBehavior.Toggle({ settings.smoothRepeatScroll }, onSetSmoothRepeatScroll)))
                add(SettingsRowSpec("focus_haptics", SettingsRowBehavior.Toggle({ settings.focusHapticsEnabled }, onSetFocusHaptics)))
                add(SettingsRowSpec("ui_sounds", SettingsRowBehavior.Toggle({ settings.uiSoundsEnabled }, onSetUiSoundsEnabled)))
            }

            SettingsCategory.EMULATORS -> {
                add(
                    SettingsRowSpec(
                        "emulator_actions",
                        SettingsRowBehavior.ActionGroup(subActionCount = if (isScanningEmulators) 1 else 2)
                    )
                )
            }

            SettingsCategory.STORAGE_BACKUP -> {
                add(SettingsRowSpec("workspace_root_input", SettingsRowBehavior.TextField))
                add(SettingsRowSpec("browse_workspace_root", SettingsRowBehavior.ActionGroup()))
                add(SettingsRowSpec("create_esde_folders", SettingsRowBehavior.ActionGroup(subActionCount = 3)))
                add(SettingsRowSpec("use_custom_roms", SettingsRowBehavior.Toggle({ useCustomRomsInput }, handleToggleCustomRoms)))
                if (useCustomRomsInput) {
                    add(SettingsRowSpec("custom_roms_input", SettingsRowBehavior.TextField))
                    add(SettingsRowSpec("browse_custom_roms", SettingsRowBehavior.ActionGroup()))
                }
                add(SettingsRowSpec("use_secondary_roms", SettingsRowBehavior.Toggle({ useSecondaryRomsInput }, handleToggleSecondaryRoms)))
                if (useSecondaryRomsInput) {
                    add(SettingsRowSpec("secondary_roms_input", SettingsRowBehavior.TextField))
                    add(
                        SettingsRowSpec(
                            "browse_secondary_roms",
                            SettingsRowBehavior.ActionGroup(subActionCount = 1 + uiState.removableVolumes.size)
                        )
                    )
                }
                add(SettingsRowSpec("use_custom_media", SettingsRowBehavior.Toggle({ useCustomMediaInput }, handleToggleCustomMedia)))
                if (useCustomMediaInput) {
                    add(SettingsRowSpec("custom_media_input", SettingsRowBehavior.TextField))
                    add(SettingsRowSpec("browse_custom_media", SettingsRowBehavior.ActionGroup()))
                }
                add(SettingsRowSpec("save_and_scan", SettingsRowBehavior.ActionGroup()))
                add(
                    SettingsRowSpec(
                        "scraper_actions",
                        SettingsRowBehavior.ActionGroup(subActionCount = if (scrapeProgress.isScraping) 1 else 2)
                    )
                )
                add(SettingsRowSpec("full_backup_actions", SettingsRowBehavior.ActionGroup(subActionCount = 2)))
                add(SettingsRowSpec("emulator_json_actions", SettingsRowBehavior.ActionGroup(subActionCount = 2)))
                add(
                    SettingsRowSpec(
                        "storage_maintenance_actions",
                        SettingsRowBehavior.ActionGroup(
                            subActionCount = if (uiState.storageMaintenance.updateApksCount > 0) 2 else 1
                        )
                    )
                )
            }

            SettingsCategory.UPDATES_ABOUT -> {
                add(SettingsRowSpec("github_repo_input", SettingsRowBehavior.TextField))
                add(SettingsRowSpec("github_token_input", SettingsRowBehavior.TextField))
                add(SettingsRowSpec("github_prereleases", SettingsRowBehavior.Toggle({ settings.includePreReleases }, onSetIncludePreReleases)))
                add(SettingsRowSpec("github_autocheck", SettingsRowBehavior.Toggle({ settings.autoCheckUpdates }, onSetAutoCheckUpdates)))
                add(
                    SettingsRowSpec(
                        "github_check_actions",
                        SettingsRowBehavior.ActionGroup(
                            subActionCount = if (uiState.updateCheckState is UpdateCheckState.UpdateAvailable) 2 else 1
                        )
                    )
                )
                add(SettingsRowSpec("clear_credentials", SettingsRowBehavior.ActionGroup()))
            }
        }
    }

    SideEffect {
        navigator.isContentFocused = (focusZone == SettingsFocusZone.CATEGORY_CONTENT)
        navigator.onRowInteracted = {
            if (currentFocusZone != SettingsFocusZone.CATEGORY_CONTENT) {
                currentOnFocusZoneChanged(SettingsFocusZone.CATEGORY_CONTENT)
            }
        }
        navigator.updateRows(categoryRows)
    }

    LaunchedEffect(activeCategory) {
        focusManager.clearFocus(force = true)
        onSetSettingsTextEditing(false)
        navigator.resetForCategoryChange()
        verticalScrollState.scrollTo(0)
    }

    LaunchedEffect(isSettingsTextEditing) {
        if (!isSettingsTextEditing) {
            focusManager.clearFocus(force = true)
        }
    }

    LaunchedEffect(settingsNavEvents, settings.focusHapticsEnabled, settings.uiSoundsEnabled) {
        settingsNavEvents.collect { event ->
            if (currentFocusZone == SettingsFocusZone.CATEGORY_RAIL) {
                val categories = SettingsCategory.entries
                val curIdx = categories.indexOf(currentActiveCategory).coerceAtLeast(0)
                when (event) {
                    GridNavEvent.MOVE_UP,
                    GridNavEvent.PAGE_UP -> {
                        if (curIdx > 0) {
                            currentOnSelectCategory(categories[curIdx - 1])
                            HapticHelper.performFocusTick(context, settings.focusHapticsEnabled)
                            UiSoundEngine.play(UiSoundEffect.FOCUS_TICK, settings.uiSoundsEnabled)
                        } else {
                            HapticHelper.performBoundaryThud(context, settings.focusHapticsEnabled)
                            UiSoundEngine.play(UiSoundEffect.BOUNDARY, settings.uiSoundsEnabled)
                        }
                    }

                    GridNavEvent.MOVE_DOWN,
                    GridNavEvent.PAGE_DOWN -> {
                        if (curIdx < categories.lastIndex) {
                            currentOnSelectCategory(categories[curIdx + 1])
                            HapticHelper.performFocusTick(context, settings.focusHapticsEnabled)
                            UiSoundEngine.play(UiSoundEffect.FOCUS_TICK, settings.uiSoundsEnabled)
                        } else {
                            HapticHelper.performBoundaryThud(context, settings.focusHapticsEnabled)
                            UiSoundEngine.play(UiSoundEffect.BOUNDARY, settings.uiSoundsEnabled)
                        }
                    }

                    GridNavEvent.CONFIRM,
                    GridNavEvent.MOVE_RIGHT -> {
                        navigator.resetForCategoryChange()
                        currentOnFocusZoneChanged(SettingsFocusZone.CATEGORY_CONTENT)
                        HapticHelper.performConfirmClick(context, settings.focusHapticsEnabled)
                        UiSoundEngine.play(UiSoundEffect.CONFIRM, settings.uiSoundsEnabled)
                    }

                    GridNavEvent.MOVE_LEFT -> {
                        HapticHelper.performBoundaryThud(context, settings.focusHapticsEnabled)
                        UiSoundEngine.play(UiSoundEffect.BOUNDARY, settings.uiSoundsEnabled)
                    }
                }
            } else {
                when (navigator.dispatch(event)) {
                    SettingsNavOutcome.MOVED_FOCUS,
                    SettingsNavOutcome.ADJUSTED_VALUE -> {
                        HapticHelper.performFocusTick(context, settings.focusHapticsEnabled)
                        UiSoundEngine.play(UiSoundEffect.FOCUS_TICK, settings.uiSoundsEnabled)
                    }

                    SettingsNavOutcome.ACTIVATED -> {
                        HapticHelper.performConfirmClick(context, settings.focusHapticsEnabled)
                        UiSoundEngine.play(UiSoundEffect.CONFIRM, settings.uiSoundsEnabled)
                    }

                    SettingsNavOutcome.BOUNDARY -> {
                        HapticHelper.performBoundaryThud(context, settings.focusHapticsEnabled)
                        UiSoundEngine.play(UiSoundEffect.BOUNDARY, settings.uiSoundsEnabled)
                    }
                }
            }
        }
    }

    val isBottomRowFocused = navigator.isOnBottomRow
    LaunchedEffect(isBottomRowFocused) {
        onCornerOverlapChanged(isBottomRowFocused, isBottomRowFocused)
    }
    DisposableEffect(Unit) {
        onDispose {
            onCornerOverlapChanged(false, false)
            onSetSettingsTextEditing(false)
        }
    }

    val supportedRefreshRatesLabel = remember(context) {
        RefreshRateController.readSupportedRefreshRatesSummary(context)
    }

    val displayAndControlsCard: @Composable () -> Unit = {
        DisplayInputSettingsCard(
            settings = settings,
            isDualScreenModeActive = isDualScreenModeActive,
            supportedRefreshRatesLabel = supportedRefreshRatesLabel,
            onSetImmersiveMode = onSetImmersiveMode,
            onSetDisplayMode = onSetDisplayMode,
            onSetSwapPrimaryAndSecondaryScreens = onSetSwapPrimaryAndSecondaryScreens,
            onSetAppRefreshRate = onSetAppRefreshRate,
            onSetGridDensity = onSetGridDensity,
            onSetShowHiddenGames = onSetShowHiddenGames,
            onSetShowCloudPage = onSetShowCloudPage,
            onSetShowTrophiesPage = onSetShowTrophiesPage,
            onSetCompanionOledDimSeconds = onSetCompanionOledDimSeconds
        )
    }

    val permissionsHubCard: @Composable () -> Unit = {
        PermissionsHubCard(
            permissionState = uiState.permissionState,
            settings = settings,
            permissionsManager = permissionsManager,
            onRefreshPermissions = onRefreshStoragePermission,
            onSetPersistentSecondaryOverlay = onSetPersistentSecondaryOverlay,
            onSetAutoGamingDnd = onSetAutoGamingDnd,
            onSetShowCompanionTicker = onSetShowCompanionTicker,
            showDualScreenPermissions = isDualScreenModeActive
        )
    }

    val controllerAudioCard: @Composable () -> Unit = {
        ControllerAudioSettingsCard(
            settings = settings,
            onSetButtonLayout = onSetButtonLayout,
            onSetSwapPhysicalAbSignals = onSetSwapPhysicalAbSignals,
            onSetFocusHaptics = onSetFocusHaptics,
            onSetUiSoundsEnabled = onSetUiSoundsEnabled,
            onSetSmoothRepeatScroll = onSetSmoothRepeatScroll,
            onSetAnalogDeadzone = onSetAnalogDeadzone
        )
    }

    val storageCard: @Composable () -> Unit = {
        StorageSettingsCard(
            workspaceStatus = uiState.workspaceStatus,
            workspaceRootInput = workspaceRootInput,
            useCustomRomsInput = useCustomRomsInput,
            customRomsInput = customRomsInput,
            useCustomMediaInput = useCustomMediaInput,
            customMediaInput = customMediaInput,
            useSecondaryRomsInput = useSecondaryRomsInput,
            secondaryRomsInput = secondaryRomsInput,
            removableVolumes = uiState.removableVolumes,
            onWorkspaceRootChange = { workspaceRootInput = it },
            onToggleCustomRoms = handleToggleCustomRoms,
            onCustomRomsChange = { customRomsInput = it },
            onToggleCustomMedia = handleToggleCustomMedia,
            onCustomMediaChange = { customMediaInput = it },
            onToggleSecondaryRoms = handleToggleSecondaryRoms,
            onSecondaryRomsChange = { secondaryRomsInput = it },
            onBrowseWorkspaceRoot = {
                pendingPickTarget = FolderPickTarget.WORKSPACE_ROOT
                folderTreeLauncher.launch(null)
            },
            onBrowseCustomRoms = {
                pendingPickTarget = FolderPickTarget.CUSTOM_ROMS
                folderTreeLauncher.launch(null)
            },
            onBrowseCustomMedia = {
                pendingPickTarget = FolderPickTarget.CUSTOM_MEDIA
                folderTreeLauncher.launch(null)
            },
            onBrowseSecondaryRoms = {
                pendingPickTarget = FolderPickTarget.SECONDARY_ROMS
                folderTreeLauncher.launch(null)
            },
            onCreateAllFolders = {
                onCreateFullWorkspace(
                    workspaceRootInput,
                    useCustomRomsInput,
                    customRomsInput,
                    useCustomMediaInput,
                    customMediaInput
                )
            },
            onCreateRomFolders = {
                onCreateEsdeRomFolders(computeEffectiveRoms())
            },
            onCreateMediaFolders = {
                onCreateEsdeMediaFolders(computeEffectiveMedia())
            },
            onSaveAndScan = {
                onSaveWorkspaceAndScan(
                    workspaceRootInput,
                    useCustomRomsInput,
                    customRomsInput,
                    useCustomMediaInput,
                    customMediaInput,
                    useSecondaryRomsInput,
                    secondaryRomsInput
                )
            },
            inlineFeedback = uiState.inlineFeedback["storage"],
            onSetTextEditing = onSetSettingsTextEditing
        )
    }

    val scraperCard: @Composable () -> Unit = {
        ScraperSettingsCard(
            scrapeProgress = scrapeProgress,
            onScrapeMissing = onScrapeMissing,
            onRescrapeAll = onRescrapeAll,
            onCancelScrape = onCancelScrape,
            inlineFeedback = uiState.inlineFeedback["scraper"]
        )
    }

    val backupHubCard: @Composable () -> Unit = {
        BackupAndConfigHubCard(
            workspaceRootPath = settings.workspaceRootPath,
            onExportFullBackup = onExportFullBackup,
            onPrepareFullBackupRestore = onPrepareFullBackupRestore,
            onExportEmulatorConfig = onExportEmulatorConfig,
            onImportEmulatorConfig = onImportEmulatorConfig,
            inlineFeedback = uiState.inlineFeedback["backup"]
        )
    }

    val maintenanceCard: @Composable () -> Unit = {
        StorageMaintenanceCard(
            snapshot = uiState.storageMaintenance,
            onClearImageCache = onClearImageCache,
            onClearUpdateApks = onClearUpdateApks,
            inlineFeedback = uiState.inlineFeedback["maintenance"]
        )
    }

    val emulatorManagerCard: @Composable () -> Unit = {
        EmulatorManagerSettingsCard(
            installedEmulatorCount = installedEmulatorCount,
            detectedRetroArchCoreCount = detectedRetroArchCoreCount,
            manualOverrideCount = manualOverrideCount,
            isScanningEmulators = isScanningEmulators,
            onOpenEmulatorManager = onOpenEmulatorManager,
            onAutoScanNow = onRescanEmulatorsNow,
            inlineFeedback = uiState.inlineFeedback["emulators"]
        )
    }

    val updatesCard: @Composable () -> Unit = {
        GitHubUpdatesSettingsCard(
            settings = settings,
            updateCheckState = uiState.updateCheckState,
            githubRepoInput = githubRepoInput,
            githubTokenInput = githubTokenInput,
            onRepoChange = { githubRepoInput = it },
            onTokenChange = { githubTokenInput = it },
            onSetIncludePreReleases = onSetIncludePreReleases,
            onSetAutoCheckUpdates = onSetAutoCheckUpdates,
            onSaveAndCheck = {
                onSaveGitHubAndCheckUpdates(
                    githubRepoInput,
                    githubTokenInput,
                    settings.includePreReleases,
                    settings.autoCheckUpdates
                )
            },
            onOpenUpdateDialog = onOpenUpdateDialog,
            inlineFeedback = uiState.inlineFeedback["updates"],
            onSetTextEditing = onSetSettingsTextEditing
        )
    }

    val aboutCard: @Composable () -> Unit = {
        AboutKoreDsSettingsCard(
            settings = settings,
            isDualScreenModeActive = isDualScreenModeActive,
            onClearAllCredentials = {
                githubTokenInput = ""
                onClearCredentials()
            },
            inlineFeedback = uiState.inlineFeedback["about"]
        )
    }

    CompositionLocalProvider(LocalSettingsNavigator provides navigator) {
        BoxWithConstraints(
            modifier = modifier
                .fillMaxSize()
                .padding(horizontal = adaptiveLayout.screenHorizontalPadding)
        ) {
            val isRailExpanded = focusZone == SettingsFocusZone.CATEGORY_RAIL
            val expandedRailWidth = (maxWidth * 0.30f).coerceIn(160.dp, 300.dp)
            val targetRailWidth = if (isRailExpanded) expandedRailWidth else 56.dp
            val railWidth by animateDpAsState(
                targetValue = targetRailWidth,
                animationSpec = tween(durationMillis = 180),
                label = "settings_white_ice_rail_width"
            )

            Row(
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                SettingsCollapsibleWhiteIceRail(
                    activeCategory = activeCategory,
                    isExpanded = isRailExpanded,
                    railWidth = railWidth,
                    onCategoryTap = { tappedCategory ->
                        HapticHelper.performFocusTick(context, settings.focusHapticsEnabled)
                        if (isRailExpanded) {
                            onSelectCategory(tappedCategory)
                            onFocusZoneChanged(SettingsFocusZone.CATEGORY_CONTENT)
                        } else {
                            // Re-expand the 30% rail whenever any icon is tapped while shrunk
                            onSelectCategory(tappedCategory)
                            onFocusZoneChanged(SettingsFocusZone.CATEGORY_RAIL)
                        }
                    }
                )

                BoxWithConstraints(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                ) {
                    val useTwoColumnsInPane = maxWidth >= 720.dp

                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(verticalScrollState)
                            .padding(top = 8.dp, bottom = 28.dp)
                            .testTag("settings_list"),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        when (activeCategory) {
                            SettingsCategory.GENERAL -> {
                                if (useTwoColumnsInPane) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                                    ) {
                                        Box(modifier = Modifier.weight(1f)) { displayAndControlsCard() }
                                        Box(modifier = Modifier.weight(1f)) { permissionsHubCard() }
                                    }
                                } else {
                                    Box(modifier = Modifier.fillMaxWidth().widthIn(max = 760.dp)) { displayAndControlsCard() }
                                    Box(modifier = Modifier.fillMaxWidth().widthIn(max = 760.dp)) { permissionsHubCard() }
                                }
                            }

                            SettingsCategory.CONTROLLER -> {
                                Box(modifier = Modifier.fillMaxWidth().widthIn(max = 760.dp)) { controllerAudioCard() }
                            }

                            SettingsCategory.EMULATORS -> {
                                Box(modifier = Modifier.fillMaxWidth().widthIn(max = 760.dp)) { emulatorManagerCard() }
                            }

                            SettingsCategory.STORAGE_BACKUP -> {
                                if (useTwoColumnsInPane) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                                    ) {
                                        Box(modifier = Modifier.weight(1f)) { storageCard() }
                                        Box(modifier = Modifier.weight(1f)) { scraperCard() }
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                                    ) {
                                        Box(modifier = Modifier.weight(1f)) { backupHubCard() }
                                        Box(modifier = Modifier.weight(1f)) { maintenanceCard() }
                                    }
                                } else {
                                    Box(modifier = Modifier.fillMaxWidth().widthIn(max = 760.dp)) { storageCard() }
                                    Box(modifier = Modifier.fillMaxWidth().widthIn(max = 760.dp)) { scraperCard() }
                                    Box(modifier = Modifier.fillMaxWidth().widthIn(max = 760.dp)) { backupHubCard() }
                                    Box(modifier = Modifier.fillMaxWidth().widthIn(max = 760.dp)) { maintenanceCard() }
                                }
                            }

                            SettingsCategory.UPDATES_ABOUT -> {
                                if (useTwoColumnsInPane) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                                    ) {
                                        Box(modifier = Modifier.weight(1f)) { updatesCard() }
                                        Box(modifier = Modifier.weight(1f)) { aboutCard() }
                                    }
                                } else {
                                    Box(modifier = Modifier.fillMaxWidth().widthIn(max = 760.dp)) { updatesCard() }
                                    Box(modifier = Modifier.fillMaxWidth().widthIn(max = 760.dp)) { aboutCard() }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Cancel-first confirmation dialog before restoring koreds_backup.json
    val pendingBackup = uiState.pendingFullBackupRestore
    if (pendingBackup != null) {
        KoreAlertDialog(
            onDismissRequest = onCancelFullBackupRestore,
            title = { Text("Restore Full Backup?") },
            text = {
                Text(
                    "Found koreds_backup.json containing:\n" +
                        "• ${pendingBackup.consoleOverrides.size} console emulator rule(s)\n" +
                        "• ${pendingBackup.games.size} game metadata / playtime / favorite record(s)\n" +
                        "• ${pendingBackup.collections.size} custom collection(s)\n" +
                        "• ${pendingBackup.pinnedAndroidPackages.size} pinned Android app(s)\n\n" +
                        "Your API keys and login tokens will stay untouched."
                )
            },
            dismissButton = {
                TextButton(
                    onClick = onCancelFullBackupRestore,
                    modifier = Modifier.height(48.dp)
                ) {
                    Text("Cancel")
                }
            },
            confirmButton = {
                Button(
                    onClick = onConfirmFullBackupRestore,
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("confirm_restore_backup_button")
                ) {
                    Text("Restore Now")
                }
            }
        )
    }
}

@Composable
private fun SettingsCollapsibleWhiteIceRail(
    activeCategory: SettingsCategory,
    isExpanded: Boolean,
    railWidth: Dp,
    onCategoryTap: (SettingsCategory) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.78f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier
            .width(railWidth)
            .fillMaxHeight()
            .padding(vertical = 8.dp)
            .testTag("settings_category_rail")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(vertical = 10.dp, horizontal = if (isExpanded) 8.dp else 4.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            horizontalAlignment = if (isExpanded) Alignment.Start else Alignment.CenterHorizontally
        ) {
            if (isExpanded) {
                Text(
                    text = "SETTINGS",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }

            SettingsCategory.entries.forEach { category ->
                val isSelected = category == activeCategory
                val icon = categoryIcon(category)

                if (isExpanded) {
                    val glowAlpha by animateFloatAsState(
                        targetValue = if (isSelected) 1f else 0f,
                        animationSpec = tween(durationMillis = 190),
                        label = "settings_category_2d_feather_${category.name}"
                    )
                    // Unclipped 2D elliptical radial White-Ice glow feathering smoothly to 0% on all 4 edges
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .drawBehind {
                                if (glowAlpha > 0.005f && size.width > 1f && size.height > 1f) {
                                    val rx = (size.width * 0.52f).coerceAtLeast(1f)
                                    val ry = (size.height * 0.58f).coerceAtLeast(1f)
                                    withTransform({
                                        scale(
                                            scaleX = 1f,
                                            scaleY = (ry / rx).coerceAtLeast(0.05f),
                                            pivot = center
                                        )
                                    }) {
                                        drawCircle(
                                            brush = Brush.radialGradient(
                                                0.00f to WhiteIceFocusColor.copy(alpha = 0.96f * glowAlpha),
                                                0.34f to WhiteIceFocusColor.copy(alpha = 0.86f * glowAlpha),
                                                0.62f to WhiteIceFocusColor.copy(alpha = 0.46f * glowAlpha),
                                                0.84f to WhiteIceFocusColor.copy(alpha = 0.14f * glowAlpha),
                                                1.00f to Color.Transparent,
                                                center = center,
                                                radius = rx
                                            ),
                                            radius = rx,
                                            center = center
                                        )
                                    }
                                }
                            }
                            .clip(RoundedCornerShape(14.dp))
                            .semantics { selected = isSelected }
                            .clickable(role = Role.Tab) { onCategoryTap(category) }
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                            .testTag("settings_tab_${category.name.lowercase()}"),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = category.label,
                                tint = if (isSelected) {
                                    WhiteIceInkColor
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = category.label,
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                ),
                                color = if (isSelected) {
                                    WhiteIceInkColor
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                } else {
                    // Shrunk 56.dp icons-only rail: active icon keeps a 100% solid White-Ice rounded fill;
                    // tapping ANY icon re-expands the 30% rail and selects that category.
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .semantics { selected = isSelected }
                            .clickable(role = Role.Tab) { onCategoryTap(category) }
                            .testTag("settings_tab_${category.name.lowercase()}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    if (isSelected) WhiteIceFocusColor else Color.Transparent
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = category.label,
                                tint = if (isSelected) {
                                    WhiteIceInkColor
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
        }
    }
}

private fun categoryIcon(category: SettingsCategory): ImageVector = when (category) {
    SettingsCategory.GENERAL -> Icons.Default.Tune
    SettingsCategory.CONTROLLER -> Icons.Default.Gamepad
    SettingsCategory.EMULATORS -> Icons.Default.Memory
    SettingsCategory.STORAGE_BACKUP -> Icons.Default.FolderOpen
    SettingsCategory.UPDATES_ABOUT -> Icons.Default.SystemUpdateAlt
}

@Composable
internal fun SettingsCard(
    title: String,
    icon: @Composable () -> Unit,
    content: @Composable () -> Unit
) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                icon()
                Text(text = title, style = MaterialTheme.typography.titleLarge)
            }
            content()
        }
    }
}

internal fun resolveDirectoryPathFromTreeUri(treeUri: Uri): String? {
    val seg = treeUri.lastPathSegment ?: return null
    return when {
        seg.startsWith("primary:") -> "/storage/emulated/0/${seg.removePrefix("primary:")}"
        seg.contains(":") -> {
            val parts = seg.split(":", limit = 2)
            "/storage/${parts[0]}/${parts[1]}"
        }
        else -> null
    }
}
