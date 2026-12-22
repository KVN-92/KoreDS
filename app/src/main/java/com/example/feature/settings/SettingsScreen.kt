package com.example.feature.settings

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import com.example.core.storage.KoreWorkspaceManager
import com.example.data.local.DisplayMode
import com.example.data.local.FaceButtonLayout
import com.example.data.local.GridDensity
import com.example.data.local.LandscapeTopBarMode
import com.example.data.local.RommAuthMode
import com.example.data.remote.ScrapeProgress
import com.example.data.remote.UpdateCheckState
import com.example.feature.shell.GridNavEvent
import com.example.feature.shell.SettingsCategory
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

private enum class FolderPickTarget {
    WORKSPACE_ROOT,
    CUSTOM_ROMS,
    CUSTOM_MEDIA,
    SECONDARY_ROMS
}

/**
 * 5-tab L2/R2-switchable Settings screen (General, Controller, Emulators, Storage & Backup, Accounts)
 * with full row-by-row D-pad & analog-stick navigation, Left/Right option cycling, and Confirm activation.
 */
@Composable
fun SettingsScreen(
    uiState: SettingsUiState,
    modifier: Modifier = Modifier,
    activeCategory: SettingsCategory = SettingsCategory.GENERAL,
    isDualScreenModeActive: Boolean,
    permissionsManager: SystemPermissionsManager,
    scrapeProgress: ScrapeProgress,
    adaptiveLayout: KoreAdaptiveLayout,
    onSelectCategory: (SettingsCategory) -> Unit = {},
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
    onConnectRomm: (String, RommAuthMode, String, String, String) -> Unit,
    onSaveRaAccount: (String, String) -> Unit,
    onSaveGitHubAndCheckUpdates: (String, String, Boolean, Boolean) -> Unit,
    onSetIncludePreReleases: (Boolean) -> Unit,
    onSetAutoCheckUpdates: (Boolean) -> Unit,
    onOpenUpdateDialog: () -> Unit,
    onClearCredentials: () -> Unit,
    onRefreshStoragePermission: () -> Unit,
    onNavigateHome: () -> Unit,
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
    BackHandler { onNavigateHome() }

    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val settings = uiState.settings
    val navigator = remember { SettingsControllerNavigatorState() }
    val verticalScrollState = rememberScrollState()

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

    var rommUrlInput by remember(settings.rommBaseUrl) { mutableStateOf(settings.rommBaseUrl) }
    var rommAuthMode by remember(settings.rommAuthMode) { mutableStateOf(settings.rommAuthMode) }
    var rommUsernameInput by remember(settings.rommUsername) { mutableStateOf(settings.rommUsername) }
    var rommPasswordInput by remember { mutableStateOf("") }
    var rommApiTokenInput by remember(settings.rommApiToken) {
        mutableStateOf(settings.rommApiToken.removePrefix("Bearer ").trim())
    }
    var raUsernameInput by remember(settings.raUsername) { mutableStateOf(settings.raUsername) }
    var raApiKeyInput by remember(settings.raApiKey) { mutableStateOf(settings.raApiKey) }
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

    // Build deterministic ordered SettingsRowSpecs matching every visible row in the active tab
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
                                                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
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
                                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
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
                                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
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

            SettingsCategory.ACCOUNTS -> {
                add(SettingsRowSpec("romm_url_input", SettingsRowBehavior.TextField))
                val authModes = listOf(RommAuthMode.OAUTH, RommAuthMode.API_TOKEN)
                add(
                    SettingsRowSpec(
                        "romm_auth_mode",
                        SettingsRowBehavior.Cycle(
                            optionCount = authModes.size,
                            currentIndex = { authModes.indexOf(rommAuthMode).coerceAtLeast(0) },
                            onSelectIndex = { rommAuthMode = authModes[it] }
                        )
                    )
                )
                if (rommAuthMode == RommAuthMode.OAUTH) {
                    add(SettingsRowSpec("romm_username_input", SettingsRowBehavior.TextField))
                    add(SettingsRowSpec("romm_password_input", SettingsRowBehavior.TextField))
                } else {
                    add(SettingsRowSpec("romm_token_input", SettingsRowBehavior.TextField))
                }
                add(SettingsRowSpec("romm_connect", SettingsRowBehavior.ActionGroup()))
                add(SettingsRowSpec("ra_username_input", SettingsRowBehavior.TextField))
                add(SettingsRowSpec("ra_api_key_input", SettingsRowBehavior.TextField))
                add(SettingsRowSpec("ra_actions", SettingsRowBehavior.ActionGroup(subActionCount = 2)))
                add(SettingsRowSpec("clear_credentials", SettingsRowBehavior.ActionGroup()))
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
            }
        }
    }

    SideEffect {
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
            onSetTextEditing = onSetSettingsTextEditing
        )
    }

    val scraperCard: @Composable () -> Unit = {
        ScraperSettingsCard(
            scrapeProgress = scrapeProgress,
            onScrapeMissing = onScrapeMissing,
            onRescrapeAll = onRescrapeAll,
            onCancelScrape = onCancelScrape
        )
    }

    val backupHubCard: @Composable () -> Unit = {
        BackupAndConfigHubCard(
            workspaceRootPath = settings.workspaceRootPath,
            onExportFullBackup = onExportFullBackup,
            onPrepareFullBackupRestore = onPrepareFullBackupRestore,
            onExportEmulatorConfig = onExportEmulatorConfig,
            onImportEmulatorConfig = onImportEmulatorConfig
        )
    }

    val maintenanceCard: @Composable () -> Unit = {
        StorageMaintenanceCard(
            snapshot = uiState.storageMaintenance,
            onClearImageCache = onClearImageCache,
            onClearUpdateApks = onClearUpdateApks
        )
    }

    val emulatorManagerCard: @Composable () -> Unit = {
        EmulatorManagerSettingsCard(
            installedEmulatorCount = installedEmulatorCount,
            detectedRetroArchCoreCount = detectedRetroArchCoreCount,
            manualOverrideCount = manualOverrideCount,
            isScanningEmulators = isScanningEmulators,
            onOpenEmulatorManager = onOpenEmulatorManager,
            onAutoScanNow = onRescanEmulatorsNow
        )
    }

    val rommCard: @Composable () -> Unit = {
        RommAccountSettingsCard(
            urlInput = rommUrlInput,
            authMode = rommAuthMode,
            usernameInput = rommUsernameInput,
            passwordInput = rommPasswordInput,
            apiTokenInput = rommApiTokenInput,
            onUrlChange = { rommUrlInput = it },
            onAuthModeChange = { rommAuthMode = it },
            onUsernameChange = { rommUsernameInput = it },
            onPasswordChange = { rommPasswordInput = it },
            onApiTokenChange = { rommApiTokenInput = it },
            onConnect = {
                onConnectRomm(
                    rommUrlInput,
                    rommAuthMode,
                    rommUsernameInput,
                    rommPasswordInput,
                    rommApiTokenInput
                )
            },
            onSetTextEditing = onSetSettingsTextEditing
        )
    }

    val raCard: @Composable () -> Unit = {
        RetroAchievementsSettingsCard(
            usernameInput = raUsernameInput,
            apiKeyInput = raApiKeyInput,
            onUsernameChange = { raUsernameInput = it },
            onApiKeyChange = { raApiKeyInput = it },
            onSaveAccount = { onSaveRaAccount(raUsernameInput, raApiKeyInput) },
            onOpenRaSettingsUrl = {
                val browserIntent = Intent(
                    Intent.ACTION_VIEW,
                    "https://retroachievements.org/settings".toUri()
                )
                runCatching { context.startActivity(browserIntent) }
            },
            onClearAllCredentials = {
                rommPasswordInput = ""
                rommApiTokenInput = ""
                raApiKeyInput = ""
                githubTokenInput = ""
                onClearCredentials()
            },
            onSetTextEditing = onSetSettingsTextEditing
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
            onSetTextEditing = onSetSettingsTextEditing
        )
    }

    CompositionLocalProvider(LocalSettingsNavigator provides navigator) {
        Column(
            modifier = modifier
                .fillMaxSize()
                .padding(horizontal = adaptiveLayout.screenHorizontalPadding)
        ) {
            // Sticky L2/R2-switchable 5-Category Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp, bottom = 6.dp)
                    .horizontalScroll(rememberScrollState())
                    .testTag("settings_category_bar"),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Text(
                        text = "L2/R2",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                    )
                }
                SettingsCategory.entries.forEach { category ->
                    FilterChip(
                        selected = activeCategory == category,
                        onClick = { onSelectCategory(category) },
                        label = { Text(category.label) },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("settings_tab_${category.name.lowercase()}")
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(verticalScrollState)
                    .padding(top = 6.dp, bottom = 28.dp)
                    .testTag("settings_list"),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                when (activeCategory) {
                    SettingsCategory.GENERAL -> {
                        if (adaptiveLayout.useTwoColumnSettings) {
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
                        if (adaptiveLayout.useTwoColumnSettings) {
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

                    SettingsCategory.ACCOUNTS -> {
                        if (adaptiveLayout.useTwoColumnSettings) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                Box(modifier = Modifier.weight(1f)) { rommCard() }
                                Box(modifier = Modifier.weight(1f)) { raCard() }
                            }
                            Box(modifier = Modifier.fillMaxWidth().widthIn(max = 760.dp)) { updatesCard() }
                        } else {
                            Box(modifier = Modifier.fillMaxWidth().widthIn(max = 760.dp)) { rommCard() }
                            Box(modifier = Modifier.fillMaxWidth().widthIn(max = 760.dp)) { raCard() }
                            Box(modifier = Modifier.fillMaxWidth().widthIn(max = 760.dp)) { updatesCard() }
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
                        "• ${pendingBackup.collections.size} custom collection(s)\n\n" +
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
