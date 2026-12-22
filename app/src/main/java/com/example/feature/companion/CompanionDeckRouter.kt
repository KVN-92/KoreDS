package com.example.feature.companion

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.os.Build
import android.speech.RecognizerIntent
import androidx.activity.compose.LocalActivityResultRegistryOwner
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BatteryStd
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.core.plugins.CompanionDeckMode
import com.example.core.plugins.CompanionDeckResolver
import com.example.core.plugins.KoreTab
import com.example.data.remote.DownloadStatus
import com.example.data.scanner.InstalledAppInfo
import com.example.feature.cloud.CloudLibraryViewModel
import com.example.feature.emulator.EmulatorManagerCompanionView
import com.example.feature.library.GameSortOrder
import com.example.feature.library.LocalConsoleCompanionView
import com.example.feature.library.LocalGameCompanionView
import com.example.feature.library.LocalLibraryViewModel
import com.example.feature.retroachievements.RetroAchievementsViewModel
import com.example.feature.settings.SettingsViewModel
import com.example.feature.shell.ShellViewModel
import com.example.system.VoiceSearchController
import com.example.system.VoiceSearchState
import com.example.ui.dualscreen.AndroidAppInspectorCompanionView
import com.example.ui.dualscreen.CloudCompanionView
import com.example.ui.dualscreen.CompanionQuickStrip
import com.example.ui.dualscreen.DownloadsCompanionView
import com.example.ui.dualscreen.HomeCompanionView
import com.example.ui.dualscreen.RaCompanionView
import com.example.ui.dualscreen.SettingsCompanionView
import com.example.ui.dualscreen.TouchOnlyCompanionSurface
import com.example.ui.theme.AmoledBlack
import com.example.ui.theme.CloudEmerald
import com.example.ui.theme.HardcoreGold
import com.example.ui.theme.SoftcoreSky
import com.example.util.HapticHelper
import kotlinx.coroutines.delay

/**
 * Context-aware, zero-redundancy, strictly touch-only Companion Deck host.
 * Collects immutable state slices from the dedicated feature ViewModels and delegates rendering
 * cleanly through [CompanionDeckResolver] to each feature's companion surface.
 */
@Composable
fun CompanionDeckHost(
    shellViewModel: ShellViewModel,
    libraryViewModel: LocalLibraryViewModel,
    cloudViewModel: CloudLibraryViewModel,
    raViewModel: RetroAchievementsViewModel,
    settingsViewModel: SettingsViewModel,
    onPrepareSecondaryDisplay: (
        consoleSlug: String,
        allowPersistentOverlay: Boolean,
        forceReleaseSecondScreen: Boolean?
    ) -> Unit,
    modifier: Modifier = Modifier,
    onToggleSecondaryManualSleep: () -> Unit = {},
    allowRuntimePermissionLaunchers: Boolean,
    forceLocalGameOverlay: Boolean = false,
    simulatedHardwareSecondary: Boolean = false
) {
    val context = LocalContext.current
    val shellState by shellViewModel.uiState.collectAsStateWithLifecycle()
    val libraryState by libraryViewModel.uiState.collectAsStateWithLifecycle()
    val cloudState by cloudViewModel.uiState.collectAsStateWithLifecycle()
    val raState by raViewModel.uiState.collectAsStateWithLifecycle()
    val settingsState by settingsViewModel.uiState.collectAsStateWithLifecycle()
    val companionMedia by shellViewModel.companionMedia.collectAsStateWithLifecycle()
    val companionNotifications by shellViewModel.companionNotifications.collectAsStateWithLifecycle()
    val companionActivityTick by shellViewModel.companionActivityTick.collectAsStateWithLifecycle()

    val effectiveHardwareSecondary = shellState.hardwareSecondaryConnected || simulatedHardwareSecondary
    val settings = settingsState.settings
    var localTouchTick by remember { mutableLongStateOf(0L) }
    var isOledDimmed by remember { mutableStateOf(false) }

    LaunchedEffect(
        settings.companionOledDimSeconds,
        companionActivityTick,
        localTouchTick,
        shellState.isCompanionSearchEditing
    ) {
        isOledDimmed = false
        val dimSeconds = settings.companionOledDimSeconds
        if (dimSeconds > 0 && !shellState.isCompanionSearchEditing) {
            delay(dimSeconds * 1000L)
            isOledDimmed = true
        }
    }

    val highlightedFolder = libraryState.consoleFolders.firstOrNull {
        it.system.slug == libraryState.highlightedConsoleSlug
    }

    val refreshPermissionsAndStatus = {
        settingsViewModel.refreshPermissions()
        shellViewModel.refreshQuickStatus()
    }

    val selectTabCoordinated: (KoreTab) -> Unit = { tab ->
        shellViewModel.selectTab(
            tab = tab,
            onLeavingSettings = { settingsViewModel.setControllerTestCapturing(false) },
            onEnteringSettings = { settingsViewModel.refreshHardwareTelemetry() }
        )
    }

    val canUseLaunchers = allowRuntimePermissionLaunchers &&
        LocalActivityResultRegistryOwner.current != null

    val voiceFallbackLauncher = if (canUseLaunchers) {
        rememberLauncherForActivityResult(
            contract = ActivityResultContracts.StartActivityForResult()
        ) { result ->
            if (result.resultCode == Activity.RESULT_OK) {
                val spoken = result.data
                    ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                    ?.firstOrNull()
                if (!spoken.isNullOrBlank()) {
                    shellViewModel.applyVoiceSearchResult(spoken, libraryViewModel::setSearchQuery)
                }
            }
        }
    } else {
        null
    }

    val recordAudioPermissionLauncher = if (canUseLaunchers) {
        rememberLauncherForActivityResult(
            contract = ActivityResultContracts.RequestPermission()
        ) { granted ->
            refreshPermissionsAndStatus()
            if (granted && !shellViewModel.startVoiceSearch()) {
                runCatching { voiceFallbackLauncher?.launch(VoiceSearchController.createSpeechIntent()) }
            }
        }
    } else {
        null
    }

    val bluetoothPermissionLauncher = if (canUseLaunchers) {
        rememberLauncherForActivityResult(
            contract = ActivityResultContracts.RequestPermission()
        ) {
            refreshPermissionsAndStatus()
        }
    } else {
        null
    }

    val triggerVoiceSearch: () -> Unit = {
        if (shellState.voiceSearchState is VoiceSearchState.Listening) {
            shellViewModel.stopVoiceSearch()
        } else if (!settingsState.permissionState.hasRecordAudioPermission) {
            if (recordAudioPermissionLauncher != null) {
                recordAudioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
            } else {
                selectTabCoordinated(KoreTab.SETTINGS)
            }
        } else if (!shellViewModel.startVoiceSearch()) {
            if (voiceFallbackLauncher != null) {
                runCatching { voiceFallbackLauncher.launch(VoiceSearchController.createSpeechIntent()) }
            } else {
                selectTabCoordinated(KoreTab.SETTINGS)
            }
        }
    }

    val activeAndroidPkg = when (shellState.currentTab) {
        KoreTab.ANDROID_APPS -> shellState.highlightedAndroidPackage
        KoreTab.HOME -> shellState.highlightedAndroidPackage
            ?: libraryState.highlightedGame?.takeIf { it.isAndroidApp }?.filePath
        else -> null
    }

    val activeMode = CompanionDeckResolver.resolve(
        activeTab = shellState.currentTab,
        hasOpenLocalFolder = libraryState.selectedConsoleSlug != null,
        hasHighlightedLocalGame = libraryState.highlightedGame != null,
        hasHighlightedAndroidApp = !activeAndroidPkg.isNullOrBlank(),
        forceLocalGameOverlay = forceLocalGameOverlay,
        isEmulatorManagerOpen = shellState.showEmulatorManager
    )

    val showPinnedQuickStrip = forceLocalGameOverlay ||
        activeMode == CompanionDeckMode.HOME ||
        activeMode == CompanionDeckMode.LOCAL_CONSOLE ||
        activeMode == CompanionDeckMode.LOCAL_GAME

    TouchOnlyCompanionSurface(
        allowImeFocus = shellState.isCompanionSearchEditing,
        modifier = modifier
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    awaitPointerEventScope {
                        while (true) {
                            awaitPointerEvent(PointerEventPass.Initial)
                            localTouchTick = System.currentTimeMillis()
                        }
                    }
                }
        ) {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val isNarrowContainer = maxWidth < 430.dp
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(if (isNarrowContainer) 10.dp else 12.dp)
                ) {
                    CompanionDeckHeaderStrip(
                        activeMode = activeMode,
                        scrapeProgress = libraryState.scrapeProgress,
                        downloads = cloudState.downloads,
                        deviceQuickStatus = shellState.deviceQuickStatus,
                        batteryPercent = settingsState.hardwareTelemetry.batteryPercent,
                        showSleepSecondScreenButton = effectiveHardwareSecondary,
                        isSecondaryManuallySleeping = shellState.isSecondaryManuallySleeping,
                        hapticsEnabled = settings.focusHapticsEnabled,
                        onToggleSecondaryManualSleep = onToggleSecondaryManualSleep
                    )

                    CompanionLiveTransferStrip(
                        activeMode = activeMode,
                        scrapeProgress = libraryState.scrapeProgress,
                        downloads = cloudState.downloads,
                        onCancelScrape = libraryViewModel::cancelActiveScrape
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    AnimatedContent(
                        targetState = activeMode,
                        transitionSpec = {
                            (fadeIn(tween(220)) + slideInVertically(tween(220)) { it / 28 })
                                .togetherWith(fadeOut(tween(180)))
                        },
                        label = "companion_deck_mode_transition",
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                    ) { mode ->
                        when (mode) {
                            CompanionDeckMode.HOME -> {
                                val pinnedAndroidCount = libraryState.allGames.count {
                                    it.isAndroidApp && !it.isHidden
                                }
                                HomeCompanionView(
                                    libraryStats = libraryState.libraryStats,
                                    pinnedAndroidCount = pinnedAndroidCount,
                                    isScanning = libraryState.isScanning,
                                    onSurpriseMe = {
                                        libraryViewModel.pickRandomGame()?.let { pick ->
                                            shellViewModel.openSurpriseMeDialog(pick.id)
                                        }
                                    },
                                    onOpenCollections = shellViewModel::openCollectionsManager,
                                    onScanLibrary = { libraryViewModel.scanLibrary(silent = false) }
                                )
                            }

                            CompanionDeckMode.LOCAL_CONSOLE -> {
                                LocalConsoleCompanionView(
                                    highlightedConsole = highlightedFolder,
                                    libraryStats = libraryState.libraryStats,
                                    hasAllFilesAccess = settingsState.hasAllFilesAccess,
                                    isScanning = libraryState.isScanning,
                                    isScraping = libraryState.scrapeProgress.isScraping,
                                    searchQuery = libraryState.searchQuery,
                                    isSearchEditing = shellState.isCompanionSearchEditing,
                                    voiceSearchState = shellState.voiceSearchState,
                                    hapticsEnabled = settings.focusHapticsEnabled,
                                    onSearchQueryChanged = libraryViewModel::setSearchQuery,
                                    onStartSearchEditing = { shellViewModel.setCompanionSearchEditing(true) },
                                    onFinishSearchEditing = { shellViewModel.setCompanionSearchEditing(false) },
                                    onVoiceSearchClick = triggerVoiceSearch,
                                    onScanFolders = { libraryViewModel.scanLibrary(silent = false) },
                                    onScrapeAllMissing = { libraryViewModel.scrapeAllGames(onlyMissing = true) },
                                    onGenerateSlugFolders = {
                                        libraryViewModel.createFullWorkspace(
                                            onWorkspaceChanged = { settingsViewModel.refreshWorkspaceStatus() }
                                        )
                                    },
                                    onRequestStoragePermission = shellViewModel::requestStoragePermissionFromCompanion,
                                    onLaunchRecentGame = { game ->
                                        libraryViewModel.launchGame(
                                            game = game,
                                            currentSettings = settings,
                                            onQuickStatusChanged = shellViewModel::refreshQuickStatus,
                                            onPrepareSecondaryDisplay = onPrepareSecondaryDisplay
                                        )
                                    },
                                    onOpenConsole = { slug ->
                                        selectTabCoordinated(KoreTab.LOCAL_LIBRARY)
                                        libraryViewModel.openConsoleFolder(slug) { game ->
                                            raViewModel.onLocalGameHighlighted(game, settings)
                                        }
                                    },
                                    companionScrollDelta = shellViewModel.companionScrollDelta,
                                    onCancelScrape = libraryViewModel::cancelActiveScrape
                                )
                            }

                            CompanionDeckMode.LOCAL_GAME -> {
                                val game = libraryState.highlightedGame
                                if (game != null) {
                                    LocalGameCompanionView(
                                        game = game,
                                        selectedConsoleSlug = libraryState.selectedConsoleSlug,
                                        raDetail = raState.highlightedLocalGameDetail,
                                        isLoadingRa = raState.isLoadingLocalGameDetail,
                                        isRaConfigured = settings.showTrophiesPage && settings.isRaConfigured,
                                        sortOrder = libraryState.sortOrder,
                                        searchQuery = libraryState.searchQuery,
                                        isSearchEditing = shellState.isCompanionSearchEditing,
                                        voiceSearchState = shellState.voiceSearchState,
                                        isNarrowContainer = isNarrowContainer,
                                        isOverlayOnly = forceLocalGameOverlay,
                                        hapticsEnabled = settings.focusHapticsEnabled,
                                        onSearchQueryChanged = libraryViewModel::setSearchQuery,
                                        onStartSearchEditing = { shellViewModel.setCompanionSearchEditing(true) },
                                        onFinishSearchEditing = { shellViewModel.setCompanionSearchEditing(false) },
                                        onVoiceSearchClick = triggerVoiceSearch,
                                        onCycleSortOrder = {
                                            val entries = GameSortOrder.entries
                                            val next = entries[(entries.indexOf(libraryState.sortOrder) + 1) % entries.size]
                                            libraryViewModel.setSortOrder(next)
                                        },
                                        onRequestCustomConsoleCover = shellViewModel::requestCustomCoverPicker,
                                        onOpenConsoleEmulatorDialog = shellViewModel::openConsoleEmulatorDialog,
                                        onOpenAndroidPickerDialog = shellViewModel::openAndroidPickerDialog,
                                        onLaunchGame = {
                                            libraryViewModel.launchGame(
                                                game = game,
                                                currentSettings = settings,
                                                onQuickStatusChanged = shellViewModel::refreshQuickStatus,
                                                onPrepareSecondaryDisplay = onPrepareSecondaryDisplay
                                            )
                                        },
                                        onScrapeGame = { libraryViewModel.scrapeSingleGame(game) },
                                        onPickEmulator = { libraryViewModel.openEmulatorPickerForGame(game) },
                                        companionScrollDelta = shellViewModel.companionScrollDelta,
                                        onToggleFavorite = { libraryViewModel.toggleGameFavorite(game) },
                                        onEditGame = { shellViewModel.openGameMetadataEditor(game.id) }
                                    )
                                }
                            }

                            CompanionDeckMode.ANDROID_APPS,
                            CompanionDeckMode.ANDROID_APP_INSPECTOR -> {
                                val matchedApp = libraryState.installedApps.firstOrNull {
                                    it.packageName == activeAndroidPkg
                                }
                                val matchedPinnedGame = libraryState.allGames.firstOrNull {
                                    it.isAndroidApp && it.filePath == activeAndroidPkg
                                }
                                val pkg = activeAndroidPkg.orEmpty()
                                val isHidden = pkg.isNotBlank() && pkg in settings.hiddenAndroidPackages

                                AndroidAppInspectorCompanionView(
                                    app = matchedApp,
                                    pinnedGame = matchedPinnedGame,
                                    isHidden = isHidden,
                                    onLaunch = {
                                        when {
                                            matchedPinnedGame != null -> {
                                                libraryViewModel.launchGame(
                                                    game = matchedPinnedGame,
                                                    currentSettings = settings,
                                                    onQuickStatusChanged = shellViewModel::refreshQuickStatus,
                                                    onPrepareSecondaryDisplay = onPrepareSecondaryDisplay
                                                )
                                            }
                                            matchedApp != null -> {
                                                shellViewModel.launchInstalledAppFromDrawer(
                                                    app = matchedApp,
                                                    persistentSecondaryOverlay = settings.persistentSecondaryOverlay,
                                                    onPrepareSecondaryDisplay = onPrepareSecondaryDisplay
                                                )
                                            }
                                        }
                                    },
                                    onTogglePin = {
                                        when {
                                            matchedApp != null -> {
                                                libraryViewModel.toggleInstalledAndroidGame(
                                                    matchedApp,
                                                    matchedPinnedGame == null
                                                )
                                            }
                                            matchedPinnedGame != null -> {
                                                libraryViewModel.toggleInstalledAndroidGame(
                                                    InstalledAppInfo(
                                                        packageName = matchedPinnedGame.filePath,
                                                        label = matchedPinnedGame.displayTitle
                                                    ),
                                                    false
                                                )
                                            }
                                        }
                                    },
                                    onToggleHidden = {
                                        if (pkg.isNotBlank()) {
                                            settingsViewModel.setAndroidPackageHidden(pkg, !isHidden)
                                        }
                                    }
                                )
                            }

                            CompanionDeckMode.CLOUD -> {
                                CloudCompanionView(
                                    isRommConfigured = settings.isRommConfigured,
                                    initialBaseUrl = settings.rommBaseUrl,
                                    initialAuthMode = settings.rommAuthMode,
                                    initialUsername = settings.rommUsername,
                                    isAuthenticating = cloudState.isLoading,
                                    authErrorMessage = cloudState.errorMessage,
                                    selectedPlatform = cloudState.selectedPlatform,
                                    highlightedPlatform = cloudState.highlightedPlatform,
                                    highlightedRom = cloudState.highlightedRom,
                                    isLoadingRomDetail = cloudState.isLoadingRomDetail,
                                    localGames = libraryState.allGames,
                                    downloads = cloudState.downloads,
                                    hapticsEnabled = settings.focusHapticsEnabled,
                                    onLogin = cloudViewModel::login,
                                    onStartTouchEditing = { shellViewModel.setCompanionSearchEditing(true) },
                                    onFinishTouchEditing = { shellViewModel.setCompanionSearchEditing(false) },
                                    onOpenPlatform = { platform ->
                                        cloudViewModel.openPlatform(platform, settings)
                                    },
                                    onDownloadRom = { rom ->
                                        cloudViewModel.downloadRom(
                                            rom = rom,
                                            currentSettings = settings,
                                            onDownloaded = libraryViewModel::indexDownloadedRom
                                        )
                                    }
                                )
                            }

                            CompanionDeckMode.RETRO_ACHIEVEMENTS -> {
                                RaCompanionView(
                                    isConfigured = settings.isRaConfigured,
                                    initialUsername = settings.raUsername,
                                    isAuthenticating = raState.isLoading,
                                    authErrorMessage = raState.errorMessage,
                                    profile = raState.profile,
                                    highlightedGame = raState.highlightedPlayedGame,
                                    gameDetail = raState.highlightedTabDetail,
                                    isLoadingDetail = raState.isLoadingTabDetail,
                                    hapticsEnabled = settings.focusHapticsEnabled,
                                    onLogin = raViewModel::saveAndSync,
                                    onStartTouchEditing = { shellViewModel.setCompanionSearchEditing(true) },
                                    onFinishTouchEditing = { shellViewModel.setCompanionSearchEditing(false) },
                                    onRefreshProfile = {
                                        raViewModel.refreshProfile(
                                            settingsSnapshot = settings,
                                            highlightedLocalGame = libraryState.highlightedGame
                                        )
                                    },
                                    companionScrollDelta = shellViewModel.companionScrollDelta
                                )
                            }

                            CompanionDeckMode.DOWNLOADS -> {
                                DownloadsCompanionView(
                                    downloads = cloudState.downloads,
                                    scrapeProgress = libraryState.scrapeProgress,
                                    freeStorageBytes = settingsState.hardwareTelemetry.storageFreeBytes,
                                    onClearFinishedDownloads = cloudViewModel::clearFinishedDownloads,
                                    onScrapeMissing = { libraryViewModel.scrapeAllGames(onlyMissing = true) },
                                    onCheckUpdates = { settingsViewModel.checkForGitHubUpdates(manual = true) }
                                )
                            }

                            CompanionDeckMode.SETTINGS -> {
                                SettingsCompanionView(
                                    telemetry = settingsState.hardwareTelemetry,
                                    libraryStats = libraryState.libraryStats,
                                    targetRefreshRate = settings.appRefreshRate,
                                    hardwareSecondaryConnected = effectiveHardwareSecondary,
                                    swapScreensActive = settings.swapPrimaryAndSecondaryScreens,
                                    buttonLayout = settings.buttonLayout,
                                    controllerTesterState = settingsState.controllerTesterState,
                                    hapticsEnabled = settings.focusHapticsEnabled,
                                    onTogglePadTestCapture = settingsViewModel::setControllerTestCapturing
                                )
                            }

                            CompanionDeckMode.EMULATOR_MANAGER -> {
                                EmulatorManagerCompanionView(
                                    focusedConsoleSlug = shellState.focusedEmulatorManagerSlug,
                                    allGames = libraryState.allGames,
                                    consoleOverrides = libraryState.consoleOverrides,
                                    inventory = libraryState.emulatorInventory,
                                    isScanningEmulators = libraryState.isScanningEmulators,
                                    hapticsEnabled = settings.focusHapticsEnabled,
                                    onRescanNow = { libraryViewModel.rescanEmulators(silent = false) },
                                    onCycleSecondScreenPolicy = libraryViewModel::cycleConsoleSecondScreenPolicy,
                                    onResetFocusedToAuto = libraryViewModel::resetConsoleEmulatorToAuto
                                )
                            }
                        }
                    }

                    if (showPinnedQuickStrip) {
                        Spacer(modifier = Modifier.height(8.dp))
                        CompanionQuickStrip(
                            permissionState = settingsState.permissionState,
                            deviceQuickStatus = shellState.deviceQuickStatus,
                            mediaState = companionMedia,
                            recentNotifications = companionNotifications,
                            showMediaAndTicker = settings.showCompanionTicker,
                            voiceSearchState = shellState.voiceSearchState,
                            hapticsEnabled = settings.focusHapticsEnabled,
                            showVoiceButton = forceLocalGameOverlay,
                            onVoiceSearchClick = triggerVoiceSearch,
                            onBrightnessChanged = shellViewModel::setSystemBrightness,
                            onRequestBrightnessPermission = {
                                runCatching {
                                    context.startActivity(
                                        shellViewModel.permissionsManager.createWriteSettingsIntent()
                                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                    )
                                }
                            },
                            onBluetoothAction = {
                                if (!settingsState.permissionState.hasBluetoothConnect &&
                                    Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                                    bluetoothPermissionLauncher != null
                                ) {
                                    bluetoothPermissionLauncher.launch(Manifest.permission.BLUETOOTH_CONNECT)
                                } else {
                                    runCatching {
                                        context.startActivity(
                                            shellViewModel.permissionsManager.createBluetoothSettingsIntent()
                                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                        )
                                    }
                                }
                            },
                            onMediaPrev = shellViewModel::skipMediaPrevious,
                            onMediaPlayPause = shellViewModel::toggleMediaPlayPause,
                            onMediaNext = shellViewModel::skipMediaNext,
                            onDismissNotification = shellViewModel::dismissCompanionNotification
                        )
                    }
                }
            }

            AnimatedVisibility(
                visible = isOledDimmed,
                enter = fadeIn(tween(350)),
                exit = fadeOut(tween(150)),
                modifier = Modifier.fillMaxSize()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(AmoledBlack.copy(alpha = 0.94f))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) {
                            isOledDimmed = false
                            localTouchTick = System.currentTimeMillis()
                            shellViewModel.notifyCompanionActivity()
                        }
                        .testTag("companion_oled_dim_scrim"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "OLED Saver • Tap or move stick to wake",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
                    )
                }
            }
        }
    }
}

@Composable
private fun CompanionDeckHeaderStrip(
    activeMode: CompanionDeckMode,
    scrapeProgress: com.example.data.remote.ScrapeProgress,
    downloads: List<com.example.data.remote.RommDownloadTask>,
    deviceQuickStatus: com.example.system.DeviceQuickStatus,
    batteryPercent: Int,
    showSleepSecondScreenButton: Boolean,
    isSecondaryManuallySleeping: Boolean,
    hapticsEnabled: Boolean,
    onToggleSecondaryManualSleep: () -> Unit
) {
    val context = LocalContext.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        val headerTitle = when (activeMode) {
            CompanionDeckMode.HOME -> stringResource(R.string.companion_tab_home)
            CompanionDeckMode.LOCAL_CONSOLE -> stringResource(R.string.companion_tab_local_console)
            CompanionDeckMode.LOCAL_GAME -> stringResource(R.string.companion_tab_local_game)
            CompanionDeckMode.ANDROID_APPS -> stringResource(R.string.companion_tab_android)
            CompanionDeckMode.ANDROID_APP_INSPECTOR -> stringResource(R.string.companion_tab_android_inspector)
            CompanionDeckMode.CLOUD -> stringResource(R.string.companion_tab_cloud)
            CompanionDeckMode.RETRO_ACHIEVEMENTS -> stringResource(R.string.companion_tab_ra)
            CompanionDeckMode.DOWNLOADS -> stringResource(R.string.companion_tab_downloads)
            CompanionDeckMode.SETTINGS -> stringResource(R.string.companion_tab_settings)
            CompanionDeckMode.EMULATOR_MANAGER -> stringResource(R.string.companion_tab_emulator_manager)
        }
        Text(
            text = headerTitle,
            style = MaterialTheme.typography.labelMedium,
            color = when (activeMode) {
                CompanionDeckMode.CLOUD -> CloudEmerald
                CompanionDeckMode.RETRO_ACHIEVEMENTS -> HardcoreGold
                else -> MaterialTheme.colorScheme.primary
            },
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            val activeDownloads = downloads.count {
                it.status == DownloadStatus.DOWNLOADING || it.status == DownloadStatus.QUEUED
            }
            if (scrapeProgress.isScraping) {
                Text(
                    text = "ART ${scrapeProgress.completed}/${scrapeProgress.total}",
                    style = MaterialTheme.typography.labelSmall,
                    color = SoftcoreSky
                )
            } else if (activeDownloads > 0 &&
                activeMode != CompanionDeckMode.CLOUD &&
                activeMode != CompanionDeckMode.DOWNLOADS
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.CloudDownload,
                        contentDescription = null,
                        tint = CloudEmerald,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = "$activeDownloads DL",
                        style = MaterialTheme.typography.labelSmall,
                        color = CloudEmerald
                    )
                }
            } else if (activeMode != CompanionDeckMode.SETTINGS) {
                val connectedBt = deviceQuickStatus.connectedBluetoothDevices.firstOrNull()
                if (connectedBt != null) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Bluetooth,
                            contentDescription = null,
                            tint = CloudEmerald,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = connectedBt.batteryPercent?.let { "$it%" } ?: "BT",
                            style = MaterialTheme.typography.labelSmall,
                            color = CloudEmerald
                        )
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.BatteryStd,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = "$batteryPercent%",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (showSleepSecondScreenButton) {
                IconButton(
                    onClick = {
                        HapticHelper.performFocusTick(context, hapticsEnabled)
                        onToggleSecondaryManualSleep()
                    },
                    modifier = Modifier
                        .focusProperties { canFocus = false }
                        .testTag("companion_sleep_screen_button")
                ) {
                    Icon(
                        imageVector = if (isSecondaryManuallySleeping) {
                            Icons.Default.Visibility
                        } else {
                            Icons.Default.Bedtime
                        },
                        contentDescription = if (isSecondaryManuallySleeping) {
                            "Reclaim 2nd screen"
                        } else {
                            "Sleep 2nd screen"
                        },
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun CompanionLiveTransferStrip(
    activeMode: CompanionDeckMode,
    scrapeProgress: com.example.data.remote.ScrapeProgress,
    downloads: List<com.example.data.remote.RommDownloadTask>,
    onCancelScrape: () -> Unit
) {
    if (scrapeProgress.isScraping &&
        scrapeProgress.total > 0 &&
        activeMode != CompanionDeckMode.DOWNLOADS
    ) {
        Spacer(modifier = Modifier.height(4.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = "Scraping ${scrapeProgress.currentTitle} (${scrapeProgress.completed}/${scrapeProgress.total} • ${scrapeProgress.hits} matched)",
                style = MaterialTheme.typography.labelSmall,
                color = SoftcoreSky,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            TextButton(
                onClick = onCancelScrape,
                modifier = Modifier
                    .focusProperties { canFocus = false }
                    .testTag("companion_cancel_scrape_button")
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Cancel scrape",
                    modifier = Modifier.size(14.dp)
                )
                Text("Cancel", style = MaterialTheme.typography.labelSmall)
            }
        }
        Spacer(modifier = Modifier.height(2.dp))
        LinearProgressIndicator(
            progress = { scrapeProgress.completed.toFloat() / scrapeProgress.total.toFloat() },
            color = SoftcoreSky,
            modifier = Modifier.fillMaxWidth()
        )
    }

    val currentDownload = downloads.firstOrNull { it.status == DownloadStatus.DOWNLOADING }
    if (currentDownload != null &&
        activeMode != CompanionDeckMode.CLOUD &&
        activeMode != CompanionDeckMode.DOWNLOADS
    ) {
        Spacer(modifier = Modifier.height(4.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "RomM: ${currentDownload.title}",
                style = MaterialTheme.typography.bodySmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = "${(currentDownload.progressFraction * 100).toInt()}%",
                style = MaterialTheme.typography.labelSmall,
                color = CloudEmerald
            )
        }
        Spacer(modifier = Modifier.height(2.dp))
        LinearProgressIndicator(
            progress = { currentDownload.progressFraction },
            color = CloudEmerald,
            modifier = Modifier.fillMaxWidth()
        )
    }
}
