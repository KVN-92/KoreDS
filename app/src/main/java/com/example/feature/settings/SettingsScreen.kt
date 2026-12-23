package com.example.feature.settings

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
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
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onSizeChanged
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
import androidx.compose.ui.unit.sp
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
import com.example.ui.components.KoreOsIcons
import com.example.ui.components.PermissionsHubCard
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.KoreHardwareShapes
import com.example.ui.theme.SpaceGroteskDisplayFamily
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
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
 * Two-pane master-detail Settings screen featuring a collapsible 30% White-Ice left category rail
 * (General, Controller, Emulators, Storage & Backup, Updates & About) and an independently scrollable
 * 70% right content pane with zero pop-up toast banners.
 */
@Composable
fun SettingsScreen(
    uiState: SettingsUiState,
    modifier: Modifier = Modifier,
    activeCategory: SettingsCategory = SettingsCategory.DISPLAY,
    focusZone: SettingsFocusZone = SettingsFocusZone.CATEGORY_RAIL,
    isDualScreenModeActive: Boolean,
    permissionsManager: SystemPermissionsManager,
    scrapeProgress: ScrapeProgress,
    adaptiveLayout: KoreAdaptiveLayout,
    onSelectCategory: (SettingsCategory) -> Unit = {},
    onFocusZoneChanged: (SettingsFocusZone) -> Unit = {},
    onSetPerPageThemesEnabled: (Boolean) -> Unit = {},
    onSetOsThemeAccent: (com.example.data.local.OsThemeAccent) -> Unit = {},
    onSetAtmosphericBackdropEnabled: (Boolean) -> Unit = {},
    onSetConsoleBackdropStyle: (com.example.data.local.ConsoleBackdropStyle) -> Unit = {},
    onSetReduceMotion: (Boolean) -> Unit = {},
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
    onSetShowAppsPage: (Boolean) -> Unit = {},
    onSetShowCloudPage: (Boolean) -> Unit = {},
    onSetShowTrophiesPage: (Boolean) -> Unit = {},
    onSetShowDownloadsPage: (Boolean) -> Unit = {},
    onSetCompanionOledDimSeconds: (Int) -> Unit = {},
    onSetButtonLayout: (FaceButtonLayout) -> Unit,
    onSetSwapPhysicalAbSignals: (Boolean) -> Unit = {},
    onSetFocusHaptics: (Boolean) -> Unit,
    onSetUiSoundsEnabled: (Boolean) -> Unit = {},
    onSetConsoleSoundPack: (com.example.data.local.ConsoleSoundPack) -> Unit = {},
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
    onScanForUpdates: () -> Unit = {},
    onStartUpdateDownload: (com.example.data.remote.GitHubReleaseInfo) -> Unit = {},
    onCancelUpdateDownload: () -> Unit = {},
    onPrepareUpdateInstall: (com.example.data.remote.GitHubReleaseInfo) -> Unit = {},
    onSetIncludePreReleases: (Boolean) -> Unit,
    onSetAutoCheckUpdates: (Boolean) -> Unit,
    onRerunSetupWizard: () -> Unit = {},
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
    onFocusedSettingRowChanged: (String?) -> Unit = {},
    onToggleControllerTestCapturing: (Boolean) -> Unit = {},
    onCornerOverlapChanged: (Boolean, Boolean) -> Unit = { _, _ -> },
    gameCompanionStudioContent: @Composable () -> Unit = {},
    homeHubSettingsContent: @Composable () -> Unit = {}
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
            SettingsCategory.DISPLAY -> {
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
            }

            SettingsCategory.APPEARANCE -> {
                add(SettingsRowSpec("per_page_themes", SettingsRowBehavior.Toggle({ settings.perPageThemesEnabled }, onSetPerPageThemesEnabled)))
                val osAccents = com.example.data.local.OsThemeAccent.entries
                add(
                    SettingsRowSpec(
                        "os_theme_accent",
                        SettingsRowBehavior.Cycle(
                            optionCount = osAccents.size,
                            currentIndex = { osAccents.indexOf(settings.osThemeAccent).coerceAtLeast(0) },
                            onSelectIndex = { onSetOsThemeAccent(osAccents[it]) }
                        )
                    )
                )
                add(SettingsRowSpec("atmospheric_backdrop", SettingsRowBehavior.Toggle({ settings.atmosphericBackdropEnabled }, onSetAtmosphericBackdropEnabled)))
                val backdropStyles = com.example.data.local.ConsoleBackdropStyle.entries
                add(
                    SettingsRowSpec(
                        "console_backdrop_style",
                        SettingsRowBehavior.Cycle(
                            optionCount = backdropStyles.size,
                            currentIndex = { backdropStyles.indexOf(settings.consoleBackdropStyle).coerceAtLeast(0) },
                            onSelectIndex = { onSetConsoleBackdropStyle(backdropStyles[it]) }
                        )
                    )
                )
                add(SettingsRowSpec("reduce_motion", SettingsRowBehavior.Toggle({ settings.reduceMotion }, onSetReduceMotion)))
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
            }

            SettingsCategory.HOME_HUB -> {
                add(SettingsRowSpec("home_hub_presets", SettingsRowBehavior.ActionGroup(subActionCount = com.example.feature.home.HomeHubPreset.entries.size)))
                add(SettingsRowSpec("home_hub_transparent_cards", SettingsRowBehavior.RegisteredToggle))
                add(SettingsRowSpec("home_hub_actions", SettingsRowBehavior.ActionGroup(subActionCount = 2)))
                add(SettingsRowSpec("show_hidden_games", SettingsRowBehavior.Toggle({ settings.showHiddenGames }, onSetShowHiddenGames)))
                add(SettingsRowSpec("show_apps_page", SettingsRowBehavior.Toggle({ settings.showAppsPage }, onSetShowAppsPage)))
                add(SettingsRowSpec("show_cloud_page", SettingsRowBehavior.Toggle({ settings.showCloudPage }, onSetShowCloudPage)))
                add(SettingsRowSpec("show_trophies_page", SettingsRowBehavior.Toggle({ settings.showTrophiesPage }, onSetShowTrophiesPage)))
                add(SettingsRowSpec("show_downloads_page", SettingsRowBehavior.Toggle({ settings.showDownloadsPage }, onSetShowDownloadsPage)))
            }

            SettingsCategory.CONTROLLER -> {
                val buttonLayouts = listOf(FaceButtonLayout.NINTENDO, FaceButtonLayout.AYN, FaceButtonLayout.XBOX)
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
                val soundPacks = com.example.data.local.ConsoleSoundPack.entries
                add(
                    SettingsRowSpec(
                        "console_sound_pack",
                        SettingsRowBehavior.Cycle(
                            optionCount = soundPacks.size,
                            currentIndex = { soundPacks.indexOf(settings.effectiveSoundPack).coerceAtLeast(0) },
                            onSelectIndex = { onSetConsoleSoundPack(soundPacks[it]) }
                        )
                    )
                )
                add(SettingsRowSpec("controller_tester", SettingsRowBehavior.ActionGroup()))
            }

            SettingsCategory.GAME_COMPANION -> {
                // Dynamically registered by GameCompanionSettingsCard across all 8 sub-tabs
            }

            SettingsCategory.EMULATORS -> {
                add(
                    SettingsRowSpec(
                        "emulator_actions",
                        SettingsRowBehavior.ActionGroup(subActionCount = if (isScanningEmulators) 1 else 2)
                    )
                )
            }

            SettingsCategory.STORAGE_ARTWORK -> {
                add(SettingsRowSpec("browse_workspace_root", SettingsRowBehavior.ActionGroup()))
                add(SettingsRowSpec("create_esde_folders", SettingsRowBehavior.ActionGroup(subActionCount = 3)))
                add(SettingsRowSpec("use_custom_roms", SettingsRowBehavior.Toggle({ useCustomRomsInput }, handleToggleCustomRoms)))
                if (useCustomRomsInput) {
                    add(SettingsRowSpec("browse_custom_roms", SettingsRowBehavior.ActionGroup()))
                }
                add(SettingsRowSpec("use_secondary_roms", SettingsRowBehavior.Toggle({ useSecondaryRomsInput }, handleToggleSecondaryRoms)))
                if (useSecondaryRomsInput) {
                    add(
                        SettingsRowSpec(
                            "browse_secondary_roms",
                            SettingsRowBehavior.ActionGroup(subActionCount = 1 + uiState.removableVolumes.size)
                        )
                    )
                }
                add(SettingsRowSpec("use_custom_media", SettingsRowBehavior.Toggle({ useCustomMediaInput }, handleToggleCustomMedia)))
                if (useCustomMediaInput) {
                    add(SettingsRowSpec("browse_custom_media", SettingsRowBehavior.ActionGroup()))
                }
                add(SettingsRowSpec("save_and_scan", SettingsRowBehavior.ActionGroup()))
                add(
                    SettingsRowSpec(
                        "scraper_actions",
                        SettingsRowBehavior.ActionGroup(subActionCount = if (scrapeProgress.isScraping) 1 else 2)
                    )
                )
            }

            SettingsCategory.BACKUP_MAINTENANCE -> {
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

            SettingsCategory.PERMISSIONS -> {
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
                add(SettingsRowSpec("perm_weather_location", SettingsRowBehavior.ActionGroup()))
                add(SettingsRowSpec("perm_calendar_read", SettingsRowBehavior.ActionGroup()))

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

            SettingsCategory.UPDATES_ABOUT -> {
                add(SettingsRowSpec("github_prereleases", SettingsRowBehavior.Toggle({ settings.includePreReleases }, onSetIncludePreReleases)))
                add(SettingsRowSpec("github_autocheck", SettingsRowBehavior.Toggle({ settings.autoCheckUpdates }, onSetAutoCheckUpdates)))
                val availableRelease = (uiState.updateCheckState as? UpdateCheckState.UpdateAvailable)?.release
                val isDownloadingActiveRelease = (uiState.apkDownloadState as? com.example.data.remote.ApkUpdateDownloadState.Downloading)
                    ?.let { availableRelease != null && it.tagName == availableRelease.tagName } == true
                add(
                    SettingsRowSpec(
                        "github_check_actions",
                        SettingsRowBehavior.ActionGroup(
                            subActionCount = when {
                                isDownloadingActiveRelease -> 1
                                availableRelease != null -> 2
                                else -> 1
                            }
                        )
                    )
                )
                add(SettingsRowSpec("rerun_setup_wizard", SettingsRowBehavior.ActionGroup()))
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
        if (activeCategory != SettingsCategory.GAME_COMPANION) {
            navigator.updateRows(categoryRows)
        }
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
            if (navigator.modalEventInterceptor != null) {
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
            } else if (currentFocusZone == SettingsFocusZone.CATEGORY_RAIL) {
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
    val activeFocusedRowId = if (focusZone == SettingsFocusZone.CATEGORY_CONTENT) {
        navigator.focusedRowId
    } else {
        null
    }
    LaunchedEffect(activeFocusedRowId) {
        onFocusedSettingRowChanged(activeFocusedRowId)
    }
    LaunchedEffect(isBottomRowFocused) {
        onCornerOverlapChanged(isBottomRowFocused, isBottomRowFocused)
    }
    DisposableEffect(Unit) {
        onDispose {
            onFocusedSettingRowChanged(null)
            onCornerOverlapChanged(false, false)
            onSetSettingsTextEditing(false)
        }
    }

    val supportedRefreshRatesLabel = remember(context) {
        RefreshRateController.readSupportedRefreshRatesSummary(context)
    }

    val displayCard: @Composable () -> Unit = {
        DisplaySettingsCard(
            settings = settings,
            isDualScreenModeActive = isDualScreenModeActive,
            supportedRefreshRatesLabel = supportedRefreshRatesLabel,
            onSetImmersiveMode = onSetImmersiveMode,
            onSetDisplayMode = onSetDisplayMode,
            onSetSwapPrimaryAndSecondaryScreens = onSetSwapPrimaryAndSecondaryScreens,
            onSetAppRefreshRate = onSetAppRefreshRate,
            onSetCompanionOledDimSeconds = onSetCompanionOledDimSeconds
        )
    }

    val appearanceCard: @Composable () -> Unit = {
        AppearanceSettingsCard(
            settings = settings,
            onSetPerPageThemesEnabled = onSetPerPageThemesEnabled,
            onSetOsThemeAccent = onSetOsThemeAccent,
            onSetAtmosphericBackdropEnabled = onSetAtmosphericBackdropEnabled,
            onSetConsoleBackdropStyle = onSetConsoleBackdropStyle,
            onSetReduceMotion = onSetReduceMotion,
            onSetGridDensity = onSetGridDensity
        )
    }

    val libraryPagesCard: @Composable () -> Unit = {
        LibraryPagesSettingsCard(
            settings = settings,
            onSetShowHiddenGames = onSetShowHiddenGames,
            onSetShowAppsPage = onSetShowAppsPage,
            onSetShowCloudPage = onSetShowCloudPage,
            onSetShowTrophiesPage = onSetShowTrophiesPage,
            onSetShowDownloadsPage = onSetShowDownloadsPage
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
            isControllerTestCapturing = uiState.controllerTesterState.isCapturing,
            onToggleControllerTestCapturing = onToggleControllerTestCapturing,
            onSetButtonLayout = onSetButtonLayout,
            onSetSwapPhysicalAbSignals = onSetSwapPhysicalAbSignals,
            onSetFocusHaptics = onSetFocusHaptics,
            onSetUiSoundsEnabled = onSetUiSoundsEnabled,
            onSetConsoleSoundPack = onSetConsoleSoundPack,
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
            apkDownloadState = uiState.apkDownloadState,
            onSetIncludePreReleases = onSetIncludePreReleases,
            onSetAutoCheckUpdates = onSetAutoCheckUpdates,
            onScanForUpdates = onScanForUpdates,
            onStartDownload = onStartUpdateDownload,
            onCancelDownload = onCancelUpdateDownload,
            onPrepareInstall = onPrepareUpdateInstall,
            inlineFeedback = uiState.inlineFeedback["updates"]
        )
    }

    val aboutCard: @Composable () -> Unit = {
        AboutKoreDsSettingsCard(
            settings = settings,
            isDualScreenModeActive = isDualScreenModeActive,
            onRerunSetupWizard = onRerunSetupWizard,
            onClearAllCredentials = onClearCredentials,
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
                horizontalArrangement = Arrangement.spacedBy(0.dp)
            ) {
                SettingsBorderlessCategoryRail(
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

                // Single clean vertical divider separating left categories from the right pane window
                Box(
                    modifier = Modifier
                        .padding(vertical = 8.dp)
                        .width(1.dp)
                        .fillMaxHeight()
                        .background(Color.White.copy(alpha = 0.11f))
                )

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(verticalScrollState)
                            .padding(start = 16.dp, top = 8.dp, end = 8.dp, bottom = 28.dp)
                            .testTag("settings_list"),
                        verticalArrangement = Arrangement.spacedBy(18.dp),
                        horizontalAlignment = Alignment.Start
                    ) {
                        when (activeCategory) {
                            SettingsCategory.DISPLAY -> {
                                Box(modifier = Modifier.fillMaxWidth()) { displayCard() }
                            }

                            SettingsCategory.APPEARANCE -> {
                                Box(modifier = Modifier.fillMaxWidth()) { appearanceCard() }
                            }

                            SettingsCategory.HOME_HUB -> {
                                Box(modifier = Modifier.fillMaxWidth()) { homeHubSettingsContent() }
                                Box(modifier = Modifier.fillMaxWidth()) { libraryPagesCard() }
                            }

                            SettingsCategory.CONTROLLER -> {
                                Box(modifier = Modifier.fillMaxWidth()) { controllerAudioCard() }
                            }

                            SettingsCategory.GAME_COMPANION -> {
                                Box(modifier = Modifier.fillMaxWidth()) { gameCompanionStudioContent() }
                            }

                            SettingsCategory.EMULATORS -> {
                                Box(modifier = Modifier.fillMaxWidth()) { emulatorManagerCard() }
                            }

                            SettingsCategory.STORAGE_ARTWORK -> {
                                Box(modifier = Modifier.fillMaxWidth()) { storageCard() }
                                Box(modifier = Modifier.fillMaxWidth()) { scraperCard() }
                            }

                            SettingsCategory.BACKUP_MAINTENANCE -> {
                                Box(modifier = Modifier.fillMaxWidth()) { backupHubCard() }
                                Box(modifier = Modifier.fillMaxWidth()) { maintenanceCard() }
                            }

                            SettingsCategory.PERMISSIONS -> {
                                Box(modifier = Modifier.fillMaxWidth()) { permissionsHubCard() }
                            }

                            SettingsCategory.UPDATES_ABOUT -> {
                                Box(modifier = Modifier.fillMaxWidth()) { updatesCard() }
                                Box(modifier = Modifier.fillMaxWidth()) { aboutCard() }
                            }
                        }
                    }
                }
            }
        }
    }

    // Cancel-first confirmation dialog before restoring koreds_backup.json (controller Left/Right + Confirm)
    val pendingBackup = uiState.pendingFullBackupRestore
    if (pendingBackup != null) {
        var dialogFocusedBtn by remember(pendingBackup) { mutableIntStateOf(0) } // 0 = Cancel, 1 = Restore Now
        val currentOnCancel by rememberUpdatedState(onCancelFullBackupRestore)
        val currentOnConfirm by rememberUpdatedState(onConfirmFullBackupRestore)

        DisposableEffect(navigator, pendingBackup) {
            val prev = navigator.modalEventInterceptor
            navigator.modalEventInterceptor = { event ->
                when (event) {
                    GridNavEvent.MOVE_LEFT -> if (dialogFocusedBtn != 0) {
                        dialogFocusedBtn = 0
                        SettingsNavOutcome.MOVED_FOCUS
                    } else SettingsNavOutcome.BOUNDARY

                    GridNavEvent.MOVE_RIGHT -> if (dialogFocusedBtn != 1) {
                        dialogFocusedBtn = 1
                        SettingsNavOutcome.MOVED_FOCUS
                    } else SettingsNavOutcome.BOUNDARY

                    GridNavEvent.CONFIRM -> {
                        if (dialogFocusedBtn == 1) currentOnConfirm() else currentOnCancel()
                        SettingsNavOutcome.ACTIVATED
                    }

                    else -> SettingsNavOutcome.BOUNDARY
                }
            }
            onDispose {
                navigator.modalEventInterceptor = prev
            }
        }

        KoreAlertDialog(
            onDismissRequest = onCancelFullBackupRestore,
            title = { Text("Restore Full Backup?", fontWeight = FontWeight.Bold) },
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
                SettingsActionButton(
                    label = "Cancel",
                    style = SettingsActionButtonStyle.SECONDARY,
                    isSubFocused = dialogFocusedBtn == 0,
                    onClick = onCancelFullBackupRestore
                )
            },
            confirmButton = {
                SettingsActionButton(
                    label = "Restore Now",
                    style = SettingsActionButtonStyle.PRIMARY,
                    isSubFocused = dialogFocusedBtn == 1,
                    onClick = onConfirmFullBackupRestore,
                    modifier = Modifier.testTag("confirm_restore_backup_button")
                )
            }
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SettingsBorderlessCategoryRail(
    activeCategory: SettingsCategory,
    isExpanded: Boolean,
    railWidth: Dp,
    onCategoryTap: (SettingsCategory) -> Unit
) {
    Column(
        modifier = Modifier
            .width(railWidth)
            .fillMaxHeight()
            .verticalScroll(rememberScrollState())
            .padding(
                top = 8.dp,
                bottom = 12.dp,
                start = if (isExpanded) 2.dp else 4.dp,
                end = if (isExpanded) 10.dp else 6.dp
            )
            .testTag("settings_category_rail"),
        verticalArrangement = Arrangement.spacedBy(3.dp),
        horizontalAlignment = if (isExpanded) Alignment.Start else Alignment.CenterHorizontally
    ) {
        if (isExpanded) {
            Text(
                text = "SYSTEM // CONFIG",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.2.sp
                ),
                color = TextMuted,
                maxLines = 1,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
            )
        }

        SettingsCategory.entries.forEachIndexed { idx, category ->
            val isSelected = category == activeCategory
            val icon = categoryIcon(category)
            val indexLabel = String.format(java.util.Locale.US, "%02d", idx + 1)
            val bringIntoViewRequester = remember { BringIntoViewRequester() }
            LaunchedEffect(isSelected) {
                if (isSelected) {
                    runCatching { bringIntoViewRequester.bringIntoView() }
                }
            }

            val tintBg by animateColorAsState(
                targetValue = if (isSelected) {
                    SettingsAccent.copy(alpha = if (isExpanded) 0.12f else 0.15f)
                } else {
                    Color.Transparent
                },
                animationSpec = tween(durationMillis = 160),
                label = "settings_cat_tint_${category.name}"
            )
            val accentBarAlpha by animateFloatAsState(
                targetValue = if (isSelected) 1f else 0f,
                animationSpec = tween(durationMillis = 160),
                label = "settings_cat_bar_${category.name}"
            )
            val iconTint by animateColorAsState(
                targetValue = if (isSelected) SettingsAccent else TextPrimary.copy(alpha = 0.56f),
                animationSpec = tween(durationMillis = 160),
                label = "settings_cat_icon_${category.name}"
            )
            val labelColor by animateColorAsState(
                targetValue = if (isSelected) TextPrimary else TextPrimary.copy(alpha = 0.68f),
                animationSpec = tween(durationMillis = 160),
                label = "settings_cat_label_${category.name}"
            )

            if (isExpanded) {
                var containerWidthPx by remember { mutableIntStateOf(0) }
                var contentWidthPx by remember { mutableIntStateOf(0) }
                val centerProgress by animateFloatAsState(
                    targetValue = if (isSelected) 1f else 0f,
                    animationSpec = spring(
                        dampingRatio = 0.72f,
                        stiffness = Spring.StiffnessMediumLow
                    ),
                    label = "settings_cat_center_glide_${category.name}"
                )
                val contentScale = 1f + (0.03f * centerProgress)

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 40.dp)
                        .bringIntoViewRequester(bringIntoViewRequester)
                        .clip(KoreHardwareShapes.Button)
                        .background(tintBg)
                        .semantics { selected = isSelected }
                        .clickable(role = Role.Tab) { onCategoryTap(category) }
                        .testTag("settings_tab_${category.name.lowercase()}"),
                    contentAlignment = Alignment.CenterStart
                ) {
                    if (accentBarAlpha > 0.01f) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.CenterStart)
                                .width(2.5.dp)
                                .height(22.dp)
                                .background(SettingsAccent.copy(alpha = accentBarAlpha))
                        )
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 7.dp)
                            .onSizeChanged { containerWidthPx = it.width },
                        contentAlignment = Alignment.CenterStart
                    ) {
                        val targetShiftPx = ((containerWidthPx - contentWidthPx) / 2f)
                            .coerceAtLeast(0f) * centerProgress * 0.25f

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier
                                .onSizeChanged { contentWidthPx = it.width }
                                .graphicsLayer {
                                    translationX = targetShiftPx
                                    scaleX = contentScale
                                    scaleY = contentScale
                                }
                        ) {
                            Text(
                                text = indexLabel,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = JetBrainsMonoFamily,
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = if (isSelected) SettingsAccent else TextMuted
                            )
                            Icon(
                                imageVector = icon,
                                contentDescription = category.label,
                                tint = iconTint,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = category.label,
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontFamily = if (isSelected) SpaceGroteskDisplayFamily else MaterialTheme.typography.titleSmall.fontFamily,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                ),
                                color = labelColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 40.dp)
                        .bringIntoViewRequester(bringIntoViewRequester)
                        .clip(KoreHardwareShapes.Button)
                        .background(tintBg)
                        .semantics { selected = isSelected }
                        .clickable(role = Role.Tab) { onCategoryTap(category) }
                        .testTag("settings_tab_${category.name.lowercase()}"),
                    contentAlignment = Alignment.Center
                ) {
                    if (accentBarAlpha > 0.01f) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.CenterStart)
                                .width(2.5.dp)
                                .height(20.dp)
                                .background(SettingsAccent.copy(alpha = accentBarAlpha))
                        )
                    }
                    Icon(
                        imageVector = icon,
                        contentDescription = category.label,
                        tint = iconTint,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(4.dp))
    }
}

private fun categoryIcon(category: SettingsCategory): ImageVector = when (category) {
    SettingsCategory.DISPLAY -> KoreOsIcons.Display
    SettingsCategory.APPEARANCE -> KoreOsIcons.Appearance
    SettingsCategory.HOME_HUB -> KoreOsIcons.Home
    SettingsCategory.CONTROLLER -> KoreOsIcons.Controller
    SettingsCategory.GAME_COMPANION -> KoreOsIcons.Companion
    SettingsCategory.EMULATORS -> KoreOsIcons.Emulator
    SettingsCategory.STORAGE_ARTWORK -> KoreOsIcons.Storage
    SettingsCategory.BACKUP_MAINTENANCE -> KoreOsIcons.Widgets
    SettingsCategory.PERMISSIONS -> KoreOsIcons.Permissions
    SettingsCategory.UPDATES_ABOUT -> KoreOsIcons.Updates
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
