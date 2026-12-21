package com.example.feature.shell

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.speech.RecognizerIntent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.plugins.KoreTab
import com.example.data.remote.GitHubUpdateClient
import com.example.data.remote.UpdateCheckState
import com.example.feature.cloud.CloudLibraryViewModel
import com.example.feature.companion.CompanionDeckHost
import com.example.feature.emulator.DynamicLegendHint
import com.example.feature.emulator.EmulatorManagerScreen
import com.example.feature.library.LibraryShelf
import com.example.feature.library.LocalLibraryScreen
import com.example.feature.library.LocalLibraryViewModel
import com.example.feature.retroachievements.RetroAchievementsViewModel
import com.example.feature.settings.SettingsScreen
import com.example.feature.settings.SettingsViewModel
import com.example.system.VoiceSearchController
import com.example.system.VoiceSearchState
import com.example.ui.adaptive.computeAdaptiveLayout
import com.example.ui.components.AllAppsDrawerDialog
import com.example.ui.components.ControllerPromptBar
import com.example.ui.components.GitHubUpdateBanner
import com.example.ui.components.GitHubUpdateDialog
import com.example.ui.screens.CloudLibraryScreen
import com.example.ui.screens.RetroAchievementsScreen
import java.io.File

/**
 * Root host for the primary display (MainActivity window).
 * Handles Single-Screen mode, Unswapped/Swapped Hardware Dual-Screen mode (with automatic
 * disconnect failsafe back to primary), and Unswapped/Swapped Split Dual-Screen mode.
 */
@Composable
fun PrimaryDisplayHost(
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
    onToggleSecondaryManualSleep: () -> Unit = {}
) {
    val settings by settingsViewModel.settings.collectAsStateWithLifecycle()
    val hardwareSecondary by shellViewModel.hardwareSecondaryConnected.collectAsStateWithLifecycle()
    val voiceTranscript by shellViewModel.voiceTranscript.collectAsStateWithLifecycle()

    // Route live SpeechRecognizer transcript results cleanly into Local Library search
    LaunchedEffect(voiceTranscript) {
        val spoken = shellViewModel.consumeVoiceTranscript()
        if (!spoken.isNullOrBlank()) {
            libraryViewModel.setSearchQuery(spoken)
        }
    }

    val isDualScreenActive = settings.isDualScreenModeActive(hardwareSecondary)
    val useHardwareDualScreen = isDualScreenActive && hardwareSecondary
    val useSplitDualScreen = isDualScreenActive && !hardwareSecondary
    val swapActive = isDualScreenActive && settings.swapPrimaryAndSecondaryScreens

    when {
        useHardwareDualScreen && swapActive -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background)
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .testTag("primary_swapped_companion_host")
            ) {
                CompanionDeckHost(
                    shellViewModel = shellViewModel,
                    libraryViewModel = libraryViewModel,
                    cloudViewModel = cloudViewModel,
                    raViewModel = raViewModel,
                    settingsViewModel = settingsViewModel,
                    onPrepareSecondaryDisplay = onPrepareSecondaryDisplay,
                    onToggleSecondaryManualSleep = onToggleSecondaryManualSleep,
                    isSidePane = false,
                    allowRuntimePermissionLaunchers = true,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }

        useSplitDualScreen -> {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background)
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .testTag("split_dual_screen_host")
            ) {
                if (swapActive) {
                    CompanionDeckHost(
                        shellViewModel = shellViewModel,
                        libraryViewModel = libraryViewModel,
                        cloudViewModel = cloudViewModel,
                        raViewModel = raViewModel,
                        settingsViewModel = settingsViewModel,
                        onPrepareSecondaryDisplay = onPrepareSecondaryDisplay,
                        onToggleSecondaryManualSleep = onToggleSecondaryManualSleep,
                        isSidePane = false,
                        allowRuntimePermissionLaunchers = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(0.43f)
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .background(MaterialTheme.colorScheme.outline)
                    )
                    MainAppDeck(
                        shellViewModel = shellViewModel,
                        libraryViewModel = libraryViewModel,
                        cloudViewModel = cloudViewModel,
                        raViewModel = raViewModel,
                        settingsViewModel = settingsViewModel,
                        onPrepareSecondaryDisplay = onPrepareSecondaryDisplay,
                        onToggleSecondaryManualSleep = onToggleSecondaryManualSleep,
                        applySafeDrawingInsets = false,
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(0.57f)
                    )
                } else {
                    MainAppDeck(
                        shellViewModel = shellViewModel,
                        libraryViewModel = libraryViewModel,
                        cloudViewModel = cloudViewModel,
                        raViewModel = raViewModel,
                        settingsViewModel = settingsViewModel,
                        onPrepareSecondaryDisplay = onPrepareSecondaryDisplay,
                        onToggleSecondaryManualSleep = onToggleSecondaryManualSleep,
                        applySafeDrawingInsets = false,
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(0.57f)
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .background(MaterialTheme.colorScheme.outline)
                    )
                    CompanionDeckHost(
                        shellViewModel = shellViewModel,
                        libraryViewModel = libraryViewModel,
                        cloudViewModel = cloudViewModel,
                        raViewModel = raViewModel,
                        settingsViewModel = settingsViewModel,
                        onPrepareSecondaryDisplay = onPrepareSecondaryDisplay,
                        onToggleSecondaryManualSleep = onToggleSecondaryManualSleep,
                        isSidePane = false,
                        allowRuntimePermissionLaunchers = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(0.43f)
                    )
                }
            }
        }

        else -> {
            MainAppDeck(
                shellViewModel = shellViewModel,
                libraryViewModel = libraryViewModel,
                cloudViewModel = cloudViewModel,
                raViewModel = raViewModel,
                settingsViewModel = settingsViewModel,
                onPrepareSecondaryDisplay = onPrepareSecondaryDisplay,
                onToggleSecondaryManualSleep = onToggleSecondaryManualSleep,
                applySafeDrawingInsets = true,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

/**
 * Root host for the hardware secondary Presentation display (e.g., AYN Thor 3.92" bottom screen).
 */
@Composable
fun SecondaryDisplayHost(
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
    onToggleSecondaryManualSleep: () -> Unit = {}
) {
    val settings by settingsViewModel.settings.collectAsStateWithLifecycle()
    val hardwareSecondary by shellViewModel.hardwareSecondaryConnected.collectAsStateWithLifecycle()
    val isDualScreenActive = settings.isDualScreenModeActive(hardwareSecondary)
    val swapActive = isDualScreenActive && settings.swapPrimaryAndSecondaryScreens

    if (swapActive) {
        MainAppDeck(
            shellViewModel = shellViewModel,
            libraryViewModel = libraryViewModel,
            cloudViewModel = cloudViewModel,
            raViewModel = raViewModel,
            settingsViewModel = settingsViewModel,
            onPrepareSecondaryDisplay = onPrepareSecondaryDisplay,
            onToggleSecondaryManualSleep = onToggleSecondaryManualSleep,
            applySafeDrawingInsets = false,
            modifier = Modifier
                .fillMaxSize()
                .testTag("secondary_swapped_main_host")
        )
    } else {
        CompanionDeckHost(
            shellViewModel = shellViewModel,
            libraryViewModel = libraryViewModel,
            cloudViewModel = cloudViewModel,
            raViewModel = raViewModel,
            settingsViewModel = settingsViewModel,
            onPrepareSecondaryDisplay = onPrepareSecondaryDisplay,
            onToggleSecondaryManualSleep = onToggleSecondaryManualSleep,
            isSidePane = false,
            allowRuntimePermissionLaunchers = true,
            modifier = Modifier.fillMaxSize()
        )
    }
}

@Composable
fun MainAppDeck(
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
    applySafeDrawingInsets: Boolean = true
) {
    // Root Back Guard: consume system/gesture/B Back at root so KoreDS never closes accidentally
    BackHandler(enabled = true) {
        if (!shellViewModel.handleShellLevelBack() && shellViewModel.currentTab.value != KoreTab.LOCAL_LIBRARY) {
            shellViewModel.selectTab(
                tab = KoreTab.LOCAL_LIBRARY,
                onLeavingSettings = { settingsViewModel.setControllerTestCapturing(false) }
            )
        }
    }

    val context = LocalContext.current
    val shellState by shellViewModel.uiState.collectAsStateWithLifecycle()
    val libraryState by libraryViewModel.uiState.collectAsStateWithLifecycle()
    val cloudState by cloudViewModel.uiState.collectAsStateWithLifecycle()
    val raState by raViewModel.uiState.collectAsStateWithLifecycle()
    val md5VerificationState by raViewModel.md5VerificationState.collectAsStateWithLifecycle()
    val settingsState by settingsViewModel.uiState.collectAsStateWithLifecycle()
    val focusSearchRequestTick by shellViewModel.focusSearchRequestTick.collectAsStateWithLifecycle()
    val quickActionBarRequestTick by shellViewModel.quickActionBarRequestTick.collectAsStateWithLifecycle()

    val settings = settingsState.settings
    val availableRelease = (settingsState.updateCheckState as? UpdateCheckState.UpdateAvailable)?.release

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

    val voiceFallbackLauncher = rememberLauncherForActivityResult(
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

    val recordAudioPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        refreshPermissionsAndStatus()
        if (granted && !shellViewModel.startVoiceSearch()) {
            runCatching { voiceFallbackLauncher.launch(VoiceSearchController.createSpeechIntent()) }
        }
    }

    val triggerVoiceSearch: () -> Unit = {
        if (shellState.voiceSearchState is VoiceSearchState.Listening) {
            shellViewModel.stopVoiceSearch()
        } else if (!settingsState.permissionState.hasRecordAudioPermission) {
            recordAudioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        } else if (!shellViewModel.startVoiceSearch()) {
            runCatching { voiceFallbackLauncher.launch(VoiceSearchController.createSpeechIntent()) }
        }
    }

    val isDualScreenActive = settings.isDualScreenModeActive(shellState.hardwareSecondaryConnected)
    val useHardwareDualScreen = isDualScreenActive && shellState.hardwareSecondaryConnected
    val useSplitDualScreen = isDualScreenActive && !shellState.hardwareSecondaryConnected
    val swapActive = isDualScreenActive && settings.swapPrimaryAndSecondaryScreens

    BoxWithConstraints(
        modifier = modifier
            .background(MaterialTheme.colorScheme.background)
            .testTag("main_app_deck")
    ) {
        val adaptiveLayout = computeAdaptiveLayout(
            maxWidth = maxWidth,
            maxHeight = maxHeight,
            gridDensity = settings.gridDensity,
            hardwareSecondaryConnected = useHardwareDualScreen,
            splitSimulatorActive = useSplitDualScreen
        )

        val sidePaneAllowedForTab = adaptiveLayout.showSideDetailPane &&
            shellViewModel.supportsWideSidePane(shellState.currentTab)
        val isAnyDualCompanionVisible = isDualScreenActive || sidePaneAllowedForTab
        val edgeProgressState = remember(
            libraryState.isScanning,
            libraryState.scrapeProgress,
            cloudState.downloads,
            settingsState.updateCheckState,
            settingsState.apkDownloadState
        ) {
            PrimaryEdgeProgressResolver.resolve(
                isScanning = libraryState.isScanning,
                scrapeProgress = libraryState.scrapeProgress,
                downloads = cloudState.downloads,
                updateCheckState = settingsState.updateCheckState,
                apkDownloadState = settingsState.apkDownloadState
            )
        }

        val mainContentBody: @Composable (Modifier) -> Unit = { contentModifier ->
            Column(modifier = contentModifier) {

                AnimatedVisibility(
                    visible = availableRelease != null &&
                        availableRelease.tagName != settings.dismissedUpdateTag
                ) {
                    availableRelease?.let { release ->
                        GitHubUpdateBanner(
                            release = release,
                            apkDownloadState = settingsState.apkDownloadState,
                            onViewUpdate = settingsViewModel::openUpdateDialog,
                            onDismissForBuild = { settingsViewModel.dismissUpdateForTag(release.tagName) },
                            horizontalPadding = adaptiveLayout.screenHorizontalPadding
                        )
                    }
                }

                AnimatedVisibility(visible = shellState.statusBanner != null) {
                    shellState.statusBanner?.let { msg ->
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = adaptiveLayout.screenHorizontalPadding, vertical = 5.dp),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = msg,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onBackground,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(onClick = shellViewModel::clearStatusBanner) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = "Dismiss notification",
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                ) {
                    val renderActiveTab: @Composable (Modifier) -> Unit = { tabModifier ->
                        when (shellState.currentTab) {
                            KoreTab.LOCAL_LIBRARY -> LocalLibraryScreen(
                                uiState = libraryState,
                                hasAllFilesAccess = settingsState.hasAllFilesAccess,
                                hapticsEnabled = settings.focusHapticsEnabled,
                                uiSoundsEnabled = settings.uiSoundsEnabled,
                                hideEmptyConsoles = settings.hideEmptyConsoles,
                                isRaConfigured = settings.isRaConfigured,
                                md5VerificationState = md5VerificationState,
                                isDualCompanionVisible = isAnyDualCompanionVisible,
                                adaptiveLayout = adaptiveLayout,
                                showAndroidPicker = shellState.dialogs.showAndroidPickerDialog,
                                consoleEmulatorDialogSlug = shellState.dialogs.consoleEmulatorDialogSlug,
                                quickActionGameId = shellState.dialogs.quickActionGameId,
                                editingGameId = shellState.dialogs.editingGameId,
                                showCollectionsManager = shellState.dialogs.showCollectionsManager,
                                surpriseMeGameId = shellState.dialogs.surpriseMeGameId,
                                customCoverPickerRequestSlug = shellState.dialogs.customCoverPickerRequestSlug,
                                storagePermissionRequestTick = shellState.dialogs.storagePermissionRequestTick,
                                voiceSearchState = shellState.voiceSearchState,
                                gridNavEvents = shellViewModel.gridNavEvents,
                                letterJumpEvents = shellViewModel.letterJumpEvents,
                                focusSearchRequestTick = focusSearchRequestTick,
                                quickActionBarRequestTick = quickActionBarRequestTick,
                                getScrollMemory = libraryViewModel::getScrollMemory,
                                saveScrollMemory = libraryViewModel::saveScrollMemory,
                                onSearchQueryChanged = libraryViewModel::setSearchQuery,
                                onVoiceSearchClick = triggerVoiceSearch,
                                onSortOrderChanged = libraryViewModel::setSortOrder,
                                onConsoleFocused = libraryViewModel::onConsoleHighlighted,
                                onOpenConsole = { slug ->
                                    libraryViewModel.openConsoleFolder(slug) { game ->
                                        raViewModel.onLocalGameHighlighted(game, settings)
                                    }
                                },
                                onSelectShelf = { shelf ->
                                    libraryViewModel.selectShelf(shelf) { game ->
                                        raViewModel.onLocalGameHighlighted(game, settings)
                                    }
                                },
                                onCloseConsole = {
                                    libraryViewModel.closeConsoleFolder(raViewModel::clearLocalGamePreview)
                                },
                                onGameFocused = { game ->
                                    libraryViewModel.setHighlightedGame(game) { highlighted ->
                                        raViewModel.onLocalGameHighlighted(highlighted, settings)
                                    }
                                },
                                onLaunchGame = { game ->
                                    libraryViewModel.launchGame(
                                        game = game,
                                        currentSettings = settings,
                                        onQuickStatusChanged = shellViewModel::refreshQuickStatus,
                                        onPrepareSecondaryDisplay = onPrepareSecondaryDisplay
                                    )
                                },
                                onToggleFavorite = { game -> libraryViewModel.toggleGameFavorite(game) },
                                onToggleHidden = { game ->
                                    libraryViewModel.setGameHidden(game, !game.isHidden)
                                },
                                onOpenQuickActions = { game ->
                                    shellViewModel.openQuickActionSheet(game.id)
                                },
                                onDismissQuickActions = shellViewModel::closeQuickActionSheet,
                                onOpenMetadataEditor = { game ->
                                    raViewModel.clearMd5VerificationState()
                                    shellViewModel.openGameMetadataEditor(game.id)
                                },
                                onDismissMetadataEditor = {
                                    raViewModel.clearMd5VerificationState()
                                    shellViewModel.closeGameMetadataEditor()
                                },
                                onSaveGameMetadata = libraryViewModel::saveGameMetadata,
                                onVerifyGameMd5 = { game ->
                                    raViewModel.verifyGameByMd5(game, settings)
                                },
                                onToggleGameInCollection = libraryViewModel::toggleGameInCollection,
                                onOpenCollectionsManager = shellViewModel::openCollectionsManager,
                                onDismissCollectionsManager = shellViewModel::closeCollectionsManager,
                                onCreateCollection = libraryViewModel::createCollection,
                                onRenameCollection = libraryViewModel::renameCollection,
                                onDeleteCollection = libraryViewModel::deleteCollection,
                                onToggleHideEmptyConsoles = {
                                    settingsViewModel.setHideEmptyConsoles(!settings.hideEmptyConsoles)
                                },
                                onTriggerSurpriseMe = { excludeId ->
                                    val picked = libraryViewModel.pickRandomGame(excludeId)
                                    if (picked != null) {
                                        shellViewModel.openSurpriseMeDialog(picked.id)
                                    }
                                },
                                onDismissSurpriseMe = shellViewModel::closeSurpriseMeDialog,
                                onDismissPendingPrompt = libraryViewModel::dismissPendingLibraryChangePrompt,
                                onInstallDetectedApk = { apkPath ->
                                    libraryViewModel.dismissPendingLibraryChangePrompt()
                                    runCatching {
                                        val intent = GitHubUpdateClient.createInstallApkIntent(
                                            context = context,
                                            apkFile = File(apkPath)
                                        )
                                        context.startActivity(intent)
                                    }
                                },
                                onScrapeSingleGame = libraryViewModel::scrapeSingleGame,
                                onScrapeConsoleOrAll = { slug ->
                                    libraryViewModel.scrapeAllGames(onlyMissing = true, consoleSlugFilter = slug)
                                },
                                onCancelScrape = libraryViewModel::cancelActiveScrape,
                                onScanFolders = { libraryViewModel.scanLibrary(silent = false) },
                                onGenerateSlugFolders = {
                                    libraryViewModel.createFullWorkspace(
                                        onWorkspaceChanged = { settingsViewModel.refreshWorkspaceStatus() }
                                    )
                                },
                                onToggleAndroidApp = libraryViewModel::toggleInstalledAndroidGame,
                                onSetCustomConsoleCover = libraryViewModel::setCustomConsoleCover,
                                onAssignConsoleEmulator = libraryViewModel::assignConsoleEmulator,
                                onAssignGameEmulator = { game, assignment, launchImmediately ->
                                    libraryViewModel.assignGameEmulator(
                                        game = game,
                                        assignment = assignment,
                                        launchImmediately = launchImmediately,
                                        currentSettings = settings,
                                        onQuickStatusChanged = shellViewModel::refreshQuickStatus,
                                        onPrepareSecondaryDisplay = onPrepareSecondaryDisplay
                                    )
                                },
                                onDismissMissingEmulator = libraryViewModel::dismissMissingEmulatorPrompt,
                                onOpenAndroidPicker = shellViewModel::openAndroidPickerDialog,
                                onDismissAndroidPicker = shellViewModel::closeAndroidPickerDialog,
                                onOpenConsoleEmulatorDialog = shellViewModel::openConsoleEmulatorDialog,
                                onDismissConsoleEmulatorDialog = shellViewModel::closeConsoleEmulatorDialog,
                                onConsumeCustomCoverPickerRequest = shellViewModel::consumeCustomCoverPickerRequest,
                                onNavigateToSettings = { selectTabCoordinated(KoreTab.SETTINGS) },
                                onRefreshStoragePermission = refreshPermissionsAndStatus,
                                modifier = tabModifier
                            )

                            KoreTab.CLOUD_LIBRARY -> CloudLibraryScreen(
                                isRommConfigured = settings.isRommConfigured,
                                rommServerUrl = settings.rommBaseUrl,
                                platforms = cloudState.platforms,
                                selectedPlatform = cloudState.selectedPlatform,
                                cloudRoms = cloudState.roms,
                                localGames = libraryState.allGames,
                                downloads = cloudState.downloads,
                                isLoading = cloudState.isLoading,
                                errorMessage = cloudState.errorMessage,
                                hapticsEnabled = settings.focusHapticsEnabled,
                                isDualCompanionVisible = isAnyDualCompanionVisible,
                                highlightedPlatformId = cloudState.highlightedPlatform?.id,
                                highlightedRomId = cloudState.highlightedRom?.id,
                                adaptiveLayout = adaptiveLayout,
                                onPlatformFocused = cloudViewModel::onPlatformHighlighted,
                                onRomFocused = { rom -> cloudViewModel.onRomHighlighted(rom, settings) },
                                onRefreshPlatforms = { cloudViewModel.refreshPlatforms(settingsSnapshot = settings) },
                                onOpenPlatform = { platform -> cloudViewModel.openPlatform(platform, settings) },
                                onClosePlatform = cloudViewModel::closePlatform,
                                onDownloadRom = { rom ->
                                    cloudViewModel.downloadRom(
                                        rom = rom,
                                        currentSettings = settings,
                                        onDownloaded = libraryViewModel::indexDownloadedRom
                                    )
                                },
                                onNavigateToSettings = { selectTabCoordinated(KoreTab.SETTINGS) },
                                onNavigateHome = { selectTabCoordinated(KoreTab.LOCAL_LIBRARY) },
                                modifier = tabModifier
                            )

                            KoreTab.RETRO_ACHIEVEMENTS -> RetroAchievementsScreen(
                                isConfigured = settings.isRaConfigured,
                                profile = raState.profile,
                                isLoading = raState.isLoading,
                                errorMessage = raState.errorMessage,
                                isDualCompanionVisible = isAnyDualCompanionVisible,
                                highlightedGameId = raState.highlightedPlayedGame?.gameId,
                                hapticsEnabled = settings.focusHapticsEnabled,
                                adaptiveLayout = adaptiveLayout,
                                onPlayedGameFocused = { played ->
                                    raViewModel.onPlayedGameHighlighted(played, settings)
                                },
                                onRefresh = {
                                    raViewModel.refreshProfile(
                                        settingsSnapshot = settings,
                                        highlightedLocalGame = libraryState.highlightedGame
                                    )
                                },
                                onNavigateToSettings = { selectTabCoordinated(KoreTab.SETTINGS) },
                                onNavigateHome = { selectTabCoordinated(KoreTab.LOCAL_LIBRARY) },
                                modifier = tabModifier
                            )

                            KoreTab.SETTINGS -> {
                                if (shellState.showEmulatorManager) {
                                    EmulatorManagerScreen(
                                        allGames = libraryState.allGames,
                                        consoleOverrides = libraryState.consoleOverrides,
                                        inventory = libraryState.emulatorInventory,
                                        isScanningEmulators = libraryState.isScanningEmulators,
                                        focusedConsoleSlug = shellState.focusedEmulatorManagerSlug,
                                        activeFilter = shellState.emulatorManagerFilter,
                                        shortcutEvent = shellState.emulatorManagerShortcutEvent,
                                        isDualScreenModeActive = isDualScreenActive,
                                        hapticsEnabled = settings.focusHapticsEnabled,
                                        adaptiveLayout = adaptiveLayout,
                                        onFocusedConsoleChanged = shellViewModel::setFocusedEmulatorManagerSlug,
                                        onFilterSelected = shellViewModel::setEmulatorManagerFilter,
                                        onConsumeShortcut = shellViewModel::consumeEmulatorManagerShortcut,
                                        onRescanNow = { libraryViewModel.rescanEmulators(silent = false) },
                                        onAssignConsoleEmulator = libraryViewModel::assignConsoleEmulator,
                                        onResetConsoleToAuto = libraryViewModel::resetConsoleEmulatorToAuto,
                                        onSetSecondScreenPolicy = libraryViewModel::setConsoleSecondScreenPolicy,
                                        onCycleSecondScreenPolicy = libraryViewModel::cycleConsoleSecondScreenPolicy,
                                        onAssignGameEmulator = { game, assignment ->
                                            libraryViewModel.assignGameEmulator(
                                                game = game,
                                                assignment = assignment,
                                                launchImmediately = false,
                                                currentSettings = settings,
                                                onQuickStatusChanged = shellViewModel::refreshQuickStatus,
                                                onPrepareSecondaryDisplay = onPrepareSecondaryDisplay
                                            )
                                        },
                                        onResetGameToAuto = libraryViewModel::resetGameEmulatorToAuto,
                                        onResetAllOverrides = libraryViewModel::resetAllEmulatorOverrides,
                                        onExportConfigJson = libraryViewModel::exportEmulatorConfigJson,
                                        onImportConfigJson = libraryViewModel::importEmulatorConfigJson,
                                        onClose = shellViewModel::closeEmulatorManager,
                                        modifier = tabModifier
                                    )
                                } else {
                                    val emuCount = libraryState.emulatorInventory.installedStandalone.size +
                                        libraryState.emulatorInventory.installedRetroArch.size
                                    val manualCount = libraryState.consoleOverrides.values.count {
                                        it.hasManualEmulatorOverride
                                    } + libraryState.allGames.count {
                                        !it.isAndroidApp && it.hasManualEmulatorOverride
                                    }
                                    SettingsScreen(
                                        uiState = settingsState,
                                        activeCategory = shellState.activeSettingsCategory,
                                        isDualScreenModeActive = isDualScreenActive,
                                        permissionsManager = shellViewModel.permissionsManager,
                                        scrapeProgress = libraryState.scrapeProgress,
                                        adaptiveLayout = adaptiveLayout,
                                        onSelectCategory = shellViewModel::selectSettingsCategory,
                                        onSetDisplayMode = settingsViewModel::setDisplayMode,
                                        onSetSwapPrimaryAndSecondaryScreens = settingsViewModel::setSwapPrimaryAndSecondaryScreens,
                                        onSetAppRefreshRate = settingsViewModel::setAppRefreshRate,
                                        onSetGridDensity = settingsViewModel::setGridDensity,
                                        onSetHideEmptyConsoles = settingsViewModel::setHideEmptyConsoles,
                                        onSetShowHiddenGames = settingsViewModel::setShowHiddenGames,
                                        onSetCompanionOledDimSeconds = settingsViewModel::setCompanionOledDimSeconds,
                                        onSetButtonLayout = settingsViewModel::setButtonLayout,
                                        onSetFocusHaptics = settingsViewModel::setFocusHaptics,
                                        onSetUiSoundsEnabled = settingsViewModel::setUiSoundsEnabled,
                                        onSetSmoothRepeatScroll = settingsViewModel::setSmoothRepeatScroll,
                                        onSetAnalogDeadzone = settingsViewModel::setAnalogDeadzone,
                                        onSetPersistentSecondaryOverlay = settingsViewModel::setPersistentSecondaryOverlay,
                                        onSetAutoGamingDnd = settingsViewModel::setAutoGamingDnd,
                                        onSetShowCompanionTicker = settingsViewModel::setShowCompanionTicker,
                                        onSaveWorkspaceAndScan = { root, useCustomRoms, customRoms, useCustomMedia, customMedia, useSecondaryRoms, secondaryRoms ->
                                            libraryViewModel.saveWorkspaceAndScan(
                                                workspaceRootPath = root,
                                                useCustomRomsPath = useCustomRoms,
                                                customRomsPath = customRoms,
                                                useCustomMediaPath = useCustomMedia,
                                                customMediaPath = customMedia,
                                                useSecondaryRomsPath = useSecondaryRoms,
                                                secondaryRomsPath = secondaryRoms,
                                                onWorkspaceChanged = { settingsViewModel.refreshWorkspaceStatus() }
                                            )
                                        },
                                        onCreateFullWorkspace = { root, useCustomRoms, customRoms, useCustomMedia, customMedia ->
                                            libraryViewModel.createFullWorkspace(
                                                workspaceRootPath = root,
                                                useCustomRomsPath = useCustomRoms,
                                                customRomsPath = customRoms,
                                                useCustomMediaPath = useCustomMedia,
                                                customMediaPath = customMedia,
                                                onWorkspaceChanged = { settingsViewModel.refreshWorkspaceStatus() }
                                            )
                                        },
                                        onCreateEsdeRomFolders = { romsPath ->
                                            libraryViewModel.createEsdeRomFolders(
                                                explicitRomsPath = romsPath,
                                                onWorkspaceChanged = { settingsViewModel.refreshWorkspaceStatus() }
                                            )
                                        },
                                        onCreateEsdeMediaFolders = { mediaPath ->
                                            libraryViewModel.createEsdeMediaFolders(
                                                explicitMediaPath = mediaPath,
                                                onWorkspaceChanged = { settingsViewModel.refreshWorkspaceStatus() }
                                            )
                                        },
                                        onScrapeMissing = { libraryViewModel.scrapeAllGames(onlyMissing = true) },
                                        onRescrapeAll = { libraryViewModel.scrapeAllGames(onlyMissing = false) },
                                        onCancelScrape = libraryViewModel::cancelActiveScrape,
                                        onExportFullBackup = settingsViewModel::exportFullBackup,
                                        onPrepareFullBackupRestore = settingsViewModel::prepareFullBackupRestore,
                                        onConfirmFullBackupRestore = {
                                            settingsViewModel.confirmFullBackupRestore(
                                                onRestored = { libraryViewModel.rescanEmulators(silent = true) }
                                            )
                                        },
                                        onCancelFullBackupRestore = settingsViewModel::cancelFullBackupRestore,
                                        onExportEmulatorConfig = libraryViewModel::exportEmulatorConfigJson,
                                        onImportEmulatorConfig = libraryViewModel::importEmulatorConfigJson,
                                        onClearImageCache = settingsViewModel::clearImageCache,
                                        onClearUpdateApks = settingsViewModel::clearUpdateApks,
                                        onConnectRomm = cloudViewModel::login,
                                        onSaveRaAccount = raViewModel::saveAndSync,
                                        onSaveGitHubAndCheckUpdates = settingsViewModel::saveGitHubUpdateSettingsAndCheck,
                                        onSetIncludePreReleases = settingsViewModel::setIncludePreReleases,
                                        onSetAutoCheckUpdates = settingsViewModel::setAutoCheckUpdates,
                                        onOpenUpdateDialog = settingsViewModel::openUpdateDialog,
                                        onClearCredentials = {
                                            settingsViewModel.clearSavedCredentials {
                                                cloudViewModel.clearSession()
                                                raViewModel.clearSession()
                                            }
                                        },
                                        onRefreshStoragePermission = refreshPermissionsAndStatus,
                                        onNavigateHome = { selectTabCoordinated(KoreTab.LOCAL_LIBRARY) },
                                        installedEmulatorCount = emuCount,
                                        detectedRetroArchCoreCount = libraryState.emulatorInventory.detectedCores.size,
                                        manualOverrideCount = manualCount,
                                        isScanningEmulators = libraryState.isScanningEmulators,
                                        onOpenEmulatorManager = { shellViewModel.openEmulatorManager() },
                                        onRescanEmulatorsNow = { libraryViewModel.rescanEmulators(silent = false) },
                                        modifier = tabModifier
                                    )
                                }
                            }
                        }
                    }

                    if (sidePaneAllowedForTab) {
                        Row(modifier = Modifier.fillMaxSize()) {
                            renderActiveTab(
                                Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                            )
                            Box(
                                modifier = Modifier
                                    .width(1.dp)
                                    .fillMaxHeight()
                                    .background(MaterialTheme.colorScheme.outline)
                            )
                            Box(
                                modifier = Modifier
                                    .width(adaptiveLayout.sideDetailPaneWidth)
                                    .fillMaxHeight()
                                    .testTag("side_companion_pane")
                            ) {
                                CompanionDeckHost(
                                    shellViewModel = shellViewModel,
                                    libraryViewModel = libraryViewModel,
                                    cloudViewModel = cloudViewModel,
                                    raViewModel = raViewModel,
                                    settingsViewModel = settingsViewModel,
                                    onPrepareSecondaryDisplay = onPrepareSecondaryDisplay,
                                    onToggleSecondaryManualSleep = onToggleSecondaryManualSleep,
                                    isSidePane = true,
                                    allowRuntimePermissionLaunchers = true,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }
                    } else {
                        renderActiveTab(Modifier.fillMaxSize())
                    }
                }
            }
        }

        val insets = if (applySafeDrawingInsets) WindowInsets.safeDrawing else WindowInsets(0, 0, 0, 0)

        val (dynamicLegendHints, dynamicConfirmLabel, dynamicBackLabel) = remember(
            shellState.currentTab,
            shellState.showEmulatorManager,
            libraryState.selectedConsoleSlug,
            libraryState.activeShelf,
            libraryState.highlightedGame,
            isDualScreenActive
        ) {
            val isInGameGrid = libraryState.selectedConsoleSlug != null ||
                libraryState.activeShelf != LibraryShelf.AllConsoles
            when {
                shellState.currentTab == KoreTab.SETTINGS && shellState.showEmulatorManager -> Triple(
                    listOf(
                        DynamicLegendHint("L2/R2", "Filter"),
                        DynamicLegendHint("X", "Reset Auto"),
                        DynamicLegendHint("Y", if (isDualScreenActive) "2nd Screen" else "Inspector"),
                        DynamicLegendHint("START", "Tools")
                    ),
                    "Pick Core",
                    "Settings"
                )
                shellState.currentTab == KoreTab.SETTINGS -> Triple(
                    listOf(DynamicLegendHint("L2/R2", "Category")),
                    null,
                    "Home"
                )
                shellState.currentTab == KoreTab.LOCAL_LIBRARY && isInGameGrid -> Triple(
                    listOf(
                        DynamicLegendHint("L2/R2", "A–Z"),
                        DynamicLegendHint("X", "Actions"),
                        DynamicLegendHint("Y", "Fav"),
                        DynamicLegendHint("SELECT", "Search")
                    ),
                    "Launch",
                    "Consoles"
                )
                shellState.currentTab == KoreTab.LOCAL_LIBRARY -> Triple(
                    listOf(
                        DynamicLegendHint("SELECT", "Search"),
                        DynamicLegendHint("START", "Surprise")
                    ),
                    "Open",
                    null
                )
                else -> Triple(emptyList(), null, null)
            }
        }

        if (adaptiveLayout.useNavigationRail) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(insets)
            ) {
                KoreNavigationRail(
                    tabs = shellState.tabs,
                    currentTab = shellState.currentTab,
                    compactHeight = adaptiveLayout.isCompactHeight,
                    onSelectTab = selectTabCoordinated
                )
                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .fillMaxHeight()
                        .background(MaterialTheme.colorScheme.outline)
                )
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                ) {
                    KoreTopDeckHeader(
                        useHardwareDualScreen = useHardwareDualScreen,
                        useSplitDualScreen = useSplitDualScreen,
                        swapActive = swapActive,
                        overlayActive = shellState.isSecondaryOverlayActive,
                        sidePaneActive = sidePaneAllowedForTab,
                        compactHeight = adaptiveLayout.isCompactHeight,
                        showHeaderAllAppsFallback = !isAnyDualCompanionVisible,
                        deviceQuickStatus = shellState.deviceQuickStatus,
                        onOpenAllApps = {
                            shellViewModel.openAllAppsSheet(libraryViewModel::ensureInstalledAppsLoaded)
                        }
                    )
                    mainContentBody(
                        Modifier
                            .fillMaxWidth()
                            .weight(1f)
                    )
                    ControllerPromptBar(
                        buttonLayout = settings.buttonLayout,
                        compactMode = adaptiveLayout.showCompactPromptBar,
                        extraHints = dynamicLegendHints,
                        confirmActionLabel = dynamicConfirmLabel,
                        backActionLabel = dynamicBackLabel
                    )
                }
            }
        } else {
            Scaffold(
                modifier = Modifier.fillMaxSize(),
                containerColor = MaterialTheme.colorScheme.background,
                contentWindowInsets = insets,
                topBar = {
                    KoreTopDeckHeader(
                        useHardwareDualScreen = useHardwareDualScreen,
                        useSplitDualScreen = useSplitDualScreen,
                        swapActive = swapActive,
                        overlayActive = shellState.isSecondaryOverlayActive,
                        sidePaneActive = false,
                        compactHeight = adaptiveLayout.isCompactHeight,
                        showHeaderAllAppsFallback = !isAnyDualCompanionVisible,
                        deviceQuickStatus = shellState.deviceQuickStatus,
                        onOpenAllApps = {
                            shellViewModel.openAllAppsSheet(libraryViewModel::ensureInstalledAppsLoaded)
                        }
                    )
                },
                bottomBar = {
                    Column {
                        ControllerPromptBar(
                            buttonLayout = settings.buttonLayout,
                            compactMode = adaptiveLayout.showCompactPromptBar,
                            extraHints = dynamicLegendHints,
                            confirmActionLabel = dynamicConfirmLabel,
                            backActionLabel = dynamicBackLabel
                        )
                        KoreBottomNavigationBar(
                            tabs = shellState.tabs,
                            currentTab = shellState.currentTab,
                            onSelectTab = selectTabCoordinated
                        )
                    }
                }
            ) { innerPadding ->
                mainContentBody(
                    Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                )
            }
        }

        // Edge-to-edge ambient AMOLED progress lines along top (Cyan) and bottom (Green + Light Purple)
        PrimaryEdgeProgressOverlay(
            state = edgeProgressState,
            insets = insets,
            modifier = Modifier.fillMaxSize()
        )

        if (shellState.dialogs.showAllAppsSheet) {
            val pinnedPackages = libraryState.allGames
                .filter { it.isAndroidApp }
                .map { it.filePath }
                .toSet()
            AllAppsDrawerDialog(
                installedApps = libraryState.installedApps,
                pinnedAndroidPackages = pinnedPackages,
                maxListHeight = adaptiveLayout.maxDialogListHeight,
                onLaunchApp = { app ->
                    shellViewModel.launchInstalledAppFromDrawer(
                        app = app,
                        persistentSecondaryOverlay = settings.persistentSecondaryOverlay,
                        onPrepareSecondaryDisplay = onPrepareSecondaryDisplay
                    )
                },
                onTogglePinToAndroidFolder = libraryViewModel::toggleInstalledAndroidGame,
                onOpenAndroidSettings = {
                    shellViewModel.closeAllAppsSheet()
                    runCatching {
                        context.startActivity(
                            shellViewModel.permissionsManager.createSystemSettingsIntent()
                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        )
                    }
                },
                onSwitchDefaultLauncher = {
                    shellViewModel.closeAllAppsSheet()
                    runCatching {
                        context.startActivity(
                            shellViewModel.permissionsManager.createSwitchHomeLauncherIntent()
                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        )
                    }
                },
                onDismiss = shellViewModel::closeAllAppsSheet
            )
        }

        if (settingsState.showUpdateDialog && availableRelease != null) {
            GitHubUpdateDialog(
                release = availableRelease,
                apkDownloadState = settingsState.apkDownloadState,
                maxContentHeight = adaptiveLayout.maxDialogListHeight,
                isSafeUrl = settingsViewModel::isSafeGitHubUrl,
                onStartDownload = settingsViewModel::downloadApkUpdate,
                onCancelDownload = settingsViewModel::cancelApkUpdateDownload,
                onSkipThisBuild = { settingsViewModel.dismissUpdateForTag(availableRelease.tagName) },
                onDismiss = settingsViewModel::closeUpdateDialog
            )
        }
    }
}
