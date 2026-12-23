package com.example.feature.companion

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
import androidx.compose.material.icons.filled.Close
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.core.plugins.CompanionDeckMode
import com.example.core.plugins.CompanionDeckResolver
import com.example.core.plugins.KoreTab
import com.example.data.remote.DownloadStatus
import com.example.feature.cloud.CloudLibraryViewModel
import com.example.feature.emulator.EmulatorManagerCompanionView
import com.example.feature.gamecompanion.GameCompanionDeck
import com.example.feature.gamecompanion.GameCompanionUiState
import com.example.feature.gamecompanion.GameCompanionViewModel
import com.example.feature.gamecompanion.ReturnPillSide
import com.example.feature.gamecompanion.ReturnPillSize
import com.example.feature.gamecompanion.SecondaryDisplayLauncher
import com.example.feature.gamecompanion.rememberCompanionSafActions
import com.example.feature.home.HomeHubActions
import com.example.feature.home.HomeHubUiState
import com.example.feature.home.HomeHubViewModel
import com.example.feature.home.toHomeHubActions
import com.example.feature.library.LocalConsoleCompanionView
import com.example.feature.library.LocalGameCompanionView
import com.example.feature.library.LocalLibraryViewModel
import com.example.feature.retroachievements.RetroAchievementsViewModel
import com.example.feature.settings.SettingsViewModel
import com.example.feature.shell.ShellViewModel
import com.example.ui.dualscreen.AndroidAppInspectorCompanionView
import com.example.ui.dualscreen.CloudCompanionView
import com.example.ui.dualscreen.DownloadsCompanionView
import com.example.ui.dualscreen.HomeCompanionView
import com.example.ui.dualscreen.RaCompanionView
import com.example.ui.dualscreen.SettingsCompanionView
import com.example.ui.dualscreen.TouchOnlyCompanionSurface
import com.example.ui.theme.AmoledBlack
import com.example.ui.theme.AndroidGreen
import com.example.ui.theme.CloudEmerald
import com.example.ui.theme.HardcoreGold
import com.example.ui.theme.KoreCyan
import com.example.ui.theme.LuminousIndigo
import com.example.ui.theme.ScrapeLavender
import com.example.ui.theme.SoftcoreSky
import com.example.util.HapticHelper
import kotlinx.coroutines.delay

/**
 * Context-aware, zero-redundancy, strictly touch-only Companion Deck host.
 * Collects immutable state slices from the dedicated feature ViewModels and delegates rendering
 * cleanly through [CompanionDeckResolver] to each feature's pure companion inspector.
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
    gameCompanionViewModel: GameCompanionViewModel? = null,
    homeHubViewModel: HomeHubViewModel? = null,
    onToggleSecondaryManualSleep: () -> Unit = {},
    onSetOverlayImeFocusable: (Boolean) -> Unit = {},
    onSetOverlayMinimizedToPill: (minimized: Boolean, alignLeft: Boolean) -> Unit = { _, _ -> },
    getSecondaryDisplayId: () -> Int? = { null },
    onReturnToKoreDs: () -> Unit = {},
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
    val companionActivityTick by shellViewModel.companionActivityTick.collectAsStateWithLifecycle()
    val gameCompanionState = gameCompanionViewModel?.uiState?.collectAsStateWithLifecycle()?.value
        ?: GameCompanionUiState()
    val homeHubState = homeHubViewModel?.uiState?.collectAsStateWithLifecycle()?.value
        ?: HomeHubUiState()
    val homeHubActions = remember(homeHubViewModel, context) {
        homeHubViewModel?.toHomeHubActions(context) ?: HomeHubActions()
    }

    val effectiveHardwareSecondary = shellState.hardwareSecondaryConnected || simulatedHardwareSecondary
    val settings = settingsState.settings
    var localTouchTick by remember { mutableLongStateOf(0L) }
    var isOledDimmed by remember { mutableStateOf(false) }

    val activeCompanionGame = when {
        forceLocalGameOverlay && gameCompanionState.isLiveSessionActive && gameCompanionState.activeSessionGame != null ->
            gameCompanionState.activeSessionGame
        gameCompanionState.isLivePreviewOpen && gameCompanionState.previewGame != null ->
            gameCompanionState.previewGame
        else -> null
    }
    val isGameCompanionActive = gameCompanionViewModel != null && activeCompanionGame != null
    val isPreviewMode = isGameCompanionActive && !forceLocalGameOverlay && gameCompanionState.isLivePreviewOpen

    // Keep Game Companion's RetroAchievements list synced whenever RA loads detail for the active game
    LaunchedEffect(
        activeCompanionGame?.id,
        raState.highlightedLocalGameDetail,
        raState.isLoadingLocalGameDetail
    ) {
        if (gameCompanionViewModel != null && activeCompanionGame != null) {
            gameCompanionViewModel.updateActiveRaAchievements(
                items = raState.highlightedLocalGameDetail?.achievements.orEmpty(),
                isRefreshing = raState.isLoadingLocalGameDetail
            )
        }
    }

    // 100% Pure Full-Screen In-Game Companion bypasses launcher header strip & outer padding completely
    if (isGameCompanionActive && activeCompanionGame != null && gameCompanionViewModel != null) {
        val profile = gameCompanionState.profileFor(activeCompanionGame.id)
        val effectiveTweaks = gameCompanionState.effectiveTweaksFor(activeCompanionGame.id)
        val pillTweaks = effectiveTweaks.quickApps
        val alignPillLeft = pillTweaks.returnPillSide == ReturnPillSide.LEFT

        if (forceLocalGameOverlay && gameCompanionState.isOverlayMinimizedToPill) {
            var pillFaded by remember(activeCompanionGame.id, pillTweaks.returnPillAutoFade) {
                mutableStateOf(false)
            }
            LaunchedEffect(activeCompanionGame.id, pillTweaks.returnPillAutoFade) {
                pillFaded = false
                if (pillTweaks.returnPillAutoFade) {
                    delay(4_000L)
                    pillFaded = true
                }
            }
            val pillAlpha = if (pillFaded) {
                (pillTweaks.returnPillOpacity * 0.45f).coerceIn(0.22f, 1f)
            } else {
                pillTweaks.returnPillOpacity.coerceIn(0.35f, 1f)
            }
            val pillShape = if (alignPillLeft) {
                androidx.compose.foundation.shape.RoundedCornerShape(topEnd = 999.dp, bottomEnd = 999.dp)
            } else {
                androidx.compose.foundation.shape.RoundedCornerShape(topStart = 999.dp, bottomStart = 999.dp)
            }
            val (padH, padV, iconDp) = when (pillTweaks.returnPillSize) {
                ReturnPillSize.MINI -> Triple(9.dp, 10.dp, 16.dp)
                ReturnPillSize.STANDARD -> Triple(12.dp, 14.dp, 18.dp)
            }
            androidx.compose.material3.Surface(
                shape = pillShape,
                color = com.example.ui.theme.ObsidianDeck.copy(alpha = pillAlpha),
                border = androidx.compose.foundation.BorderStroke(1.5.dp, KoreCyan.copy(alpha = pillAlpha)),
                shadowElevation = 8.dp,
                modifier = Modifier
                    .clickable {
                        onSetOverlayMinimizedToPill(false, alignPillLeft)
                        gameCompanionViewModel.setOverlayMinimizedToPill(false)
                    }
                    .testTag("companion_floating_edge_return_pill")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = padH, vertical = padV),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = androidx.compose.material.icons.Icons.Filled.Visibility,
                        contentDescription = "Return to Game Companion",
                        tint = KoreCyan,
                        modifier = Modifier.size(iconDp)
                    )
                    Text(
                        text = "Kore",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = androidx.compose.ui.graphics.Color.White.copy(alpha = pillAlpha)
                    )
                }
            }
            return
        }

        val safActions = rememberCompanionSafActions(
            gameId = activeCompanionGame.id,
            gameTitle = activeCompanionGame.displayTitle,
            profile = profile,
            viewModel = gameCompanionViewModel
        )

        GameCompanionDeck(
            game = activeCompanionGame,
            profile = profile,
            sessionElapsedMs = gameCompanionState.sessionElapsedMs,
            speedrunState = gameCompanionState.speedrunState,
            tweaks = effectiveTweaks,
            shortcutsConfig = gameCompanionState.shortcutsConfig,
            isExternalKeyboardConnected = gameCompanionState.shortcutCapture.isExternalKeyboardConnected,
            pendingImportPreview = gameCompanionState.pendingImportPreview,
            companionNotice = gameCompanionState.companionNotice,
            recentQuickApps = gameCompanionState.recentQuickApps,
            recentWalkthroughQueries = gameCompanionState.recentWalkthroughQueries,
            focusHapticsEnabled = settings.focusHapticsEnabled,
            isRaConfigured = settings.showTrophiesPage && settings.isRaConfigured,
            raAchievements = gameCompanionState.activeRaAchievements,
            isRaRefreshing = gameCompanionState.isRaRefreshing,
            activeWalkthroughEngine = gameCompanionState.activeWalkthroughEngine,
            installedApps = libraryState.installedApps,
            effectiveRomsPath = settings.effectiveRomsPath,
            isManualOledDimmed = gameCompanionState.isManualOledDimmed,
            isPreviewMode = isPreviewMode,
            onSetPerGameOverride = { enabled ->
                gameCompanionViewModel.setGameTweaksOverrideEnabled(activeCompanionGame.id, enabled)
            },
            onUpdateEffectiveTweaks = { transform ->
                gameCompanionViewModel.updateEffectiveTweaks(activeCompanionGame.id, transform)
            },
            onResetTweaksCategory = { category ->
                gameCompanionViewModel.resetTweaksCategory(category, activeCompanionGame.id)
            },
            onToggleHotkeysEnabled = { enabled ->
                gameCompanionViewModel.updateShortcutsConfig { it.copy(hotkeysEnabled = enabled) }
            },
            onDismissCompanionNotice = gameCompanionViewModel::dismissCompanionNotice,
            onToggleWidget = { widget -> gameCompanionViewModel.toggleWidget(activeCompanionGame.id, widget) },
            onMoveWidget = { from, to -> gameCompanionViewModel.moveWidget(activeCompanionGame.id, from, to) },
            onResetHomeOnly = { gameCompanionViewModel.resetGameToHomeOnly(activeCompanionGame.id) },
            onTogglePinAchievement = { id -> gameCompanionViewModel.togglePinnedAchievement(activeCompanionGame.id, id) },
            onRefreshRaNow = {
                gameCompanionViewModel.setRaRefreshing(true)
                raViewModel.onLocalGameHighlighted(activeCompanionGame, settings)
            },
            onStartSpeedrun = { gameCompanionViewModel.startSpeedrun(activeCompanionGame.id) },
            onPauseSpeedrun = gameCompanionViewModel::pauseSpeedrun,
            onSplitSpeedrun = { gameCompanionViewModel.recordSpeedrunSplit(activeCompanionGame.id) },
            onSkipSpeedrunSegment = { gameCompanionViewModel.skipSpeedrunSegment(activeCompanionGame.id) },
            onUndoSpeedrunSplit = gameCompanionViewModel::undoLastSpeedrunSplit,
            onRequestResetSpeedrun = { gameCompanionViewModel.requestResetSpeedrun(activeCompanionGame.id) },
            onConfirmResetSpeedrun = { gameCompanionViewModel.confirmResetSpeedrun(activeCompanionGame.id) },
            onDismissResetSpeedrun = gameCompanionViewModel::dismissResetSpeedrunDialog,
            onConfirmSavePb = { gameCompanionViewModel.confirmSaveNewPb(activeCompanionGame.id) },
            onDeclineSavePb = { gameCompanionViewModel.declineSaveNewPb(activeCompanionGame.id) },
            onDismissAutoSavedPb = gameCompanionViewModel::dismissAutoSavedPbBanner,
            onPromoteSimpleLaps = { gameCompanionViewModel.promoteSimpleLapsToSplits(activeCompanionGame.id) },
            onUpdateSpeedrunMetadata = { gName, cat, offsetMs ->
                gameCompanionViewModel.updateSpeedrunMetadata(activeCompanionGame.id, gName, cat, offsetMs)
            },
            onAddSpeedrunSplit = { name -> gameCompanionViewModel.addSpeedrunSplit(activeCompanionGame.id, name) },
            onUpdateSpeedrunSplitDetails = { id, name, pbMs, bestMs ->
                gameCompanionViewModel.updateSpeedrunSplitDetails(activeCompanionGame.id, id, name, pbMs, bestMs)
            },
            onDeleteSpeedrunSplit = { id -> gameCompanionViewModel.deleteSpeedrunSplit(activeCompanionGame.id, id) },
            onMoveSpeedrunSplit = { from, to -> gameCompanionViewModel.moveSpeedrunSplit(activeCompanionGame.id, from, to) },
            onRequestSpeedrunImportFile = safActions.launchSpeedrunImport,
            onApplySpeedrunImportPreview = { gameCompanionViewModel.applySpeedrunImportPreview(activeCompanionGame.id) },
            onDismissSpeedrunImportPreview = gameCompanionViewModel::dismissSpeedrunImportPreview,
            onRequestSpeedrunExportFormat = safActions.launchSpeedrunExport,
            onDispatchSpeedrunKeyEvent = { code, action, repeatCount ->
                gameCompanionViewModel.dispatchLiveSpeedrunKeyEvent(activeCompanionGame.id, code, action, repeatCount)
            },
            onNotesChanged = { text -> gameCompanionViewModel.updateNotesText(activeCompanionGame.id, text) },
            onAppendNoteSnippet = { snippet -> gameCompanionViewModel.appendNoteSnippet(activeCompanionGame.id, snippet) },
            onAddNotePage = { title -> gameCompanionViewModel.addNotePage(activeCompanionGame.id, title) },
            onDeleteNotePage = { pageId -> gameCompanionViewModel.deleteNotePage(activeCompanionGame.id, pageId) },
            onUpdateNotePageBody = { pageId, body ->
                gameCompanionViewModel.updateNotePageBody(activeCompanionGame.id, pageId, body)
            },
            onAppendNotePageSnippet = { pageId, snippet ->
                gameCompanionViewModel.appendNotePageSnippet(activeCompanionGame.id, pageId, snippet)
            },
            onAddChecklistItem = { text -> gameCompanionViewModel.addChecklistItem(activeCompanionGame.id, text) },
            onToggleChecklistItem = { id -> gameCompanionViewModel.toggleChecklistItem(activeCompanionGame.id, id) },
            onDeleteChecklistItem = { id -> gameCompanionViewModel.deleteChecklistItem(activeCompanionGame.id, id) },
            onResetAllChecklist = { gameCompanionViewModel.resetAllChecklistItems(activeCompanionGame.id) },
            onExportNotes = safActions.launchNotesExport,
            onAddPinnedApp = { pkg -> gameCompanionViewModel.addPinnedApp(activeCompanionGame.id, pkg) },
            onRemovePinnedApp = { pkg -> gameCompanionViewModel.removePinnedApp(activeCompanionGame.id, pkg) },
            onMovePinnedApp = { from, to -> gameCompanionViewModel.movePinnedApp(activeCompanionGame.id, from, to) },
            onLaunchAppOnSecondScreen = { pkg ->
                val targetDisplay = getSecondaryDisplayId()
                gameCompanionViewModel.recordQuickAppLaunch(pkg)
                if (forceLocalGameOverlay) {
                    onSetOverlayImeFocusable(false)
                    onSetOverlayMinimizedToPill(true, alignPillLeft)
                    gameCompanionViewModel.setOverlayMinimizedToPill(true)
                }
                SecondaryDisplayLauncher.launchAppOnDisplay(context, pkg, targetDisplay)
            },
            onSelectWalkthroughEngine = { engine -> gameCompanionViewModel.setWalkthroughEngine(engine) },
            onLaunchUrlOnSecondScreen = { url ->
                val targetDisplay = if (effectiveTweaks.guides.openOnSecondScreen) getSecondaryDisplayId() else null
                if (forceLocalGameOverlay && effectiveTweaks.guides.openOnSecondScreen) {
                    onSetOverlayImeFocusable(false)
                    onSetOverlayMinimizedToPill(true, alignPillLeft)
                    gameCompanionViewModel.setOverlayMinimizedToPill(true)
                }
                SecondaryDisplayLauncher.launchUrlOnDisplay(context, url, targetDisplay)
            },
            onRecordWalkthroughSearch = gameCompanionViewModel::recordWalkthroughSearch,
            onClearWalkthroughHistory = gameCompanionViewModel::clearWalkthroughHistory,
            onAddGuideBookmark = { title, url ->
                gameCompanionViewModel.addGuideBookmark(activeCompanionGame.id, title, url)
            },
            onDeleteGuideBookmark = { bookmarkId ->
                gameCompanionViewModel.deleteGuideBookmark(activeCompanionGame.id, bookmarkId)
            },
            onSetManualOledDimmed = gameCompanionViewModel::setManualOledDimmed,
            onReturnToKoreDs = {
                onSetOverlayImeFocusable(false)
                onSetOverlayMinimizedToPill(false, alignPillLeft)
                gameCompanionViewModel.endLiveSession()
                onReturnToKoreDs()
            },
            onClosePreview = {
                onSetOverlayImeFocusable(false)
                gameCompanionViewModel.closeLivePreview()
            },
            onRequestImeFocus = { focusable ->
                if (forceLocalGameOverlay) {
                    onSetOverlayImeFocusable(focusable)
                } else {
                    shellViewModel.setCompanionSearchEditing(focusable)
                }
            },
            modifier = modifier.fillMaxSize()
        )
        return
    }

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

    val activeAndroidPkg = when (shellState.currentTab) {
        KoreTab.ANDROID_APPS -> shellState.highlightedAndroidPackage
        KoreTab.HOME -> shellState.highlightedAndroidPackage
            ?: libraryState.highlightedGame?.takeIf { it.isAndroidApp }?.filePath
        else -> null
    }

    val resolvedMode = CompanionDeckResolver.resolve(
        activeTab = shellState.currentTab,
        hasOpenLocalFolder = libraryState.selectedConsoleSlug != null,
        hasHighlightedLocalGame = libraryState.highlightedGame != null,
        hasHighlightedAndroidApp = !activeAndroidPkg.isNullOrBlank(),
        forceLocalGameOverlay = forceLocalGameOverlay,
        isEmulatorManagerOpen = shellState.showEmulatorManager,
        isGameCompanionActive = false
    )
    // Respect Pin Hub lock while browsing games on Home
    val activeMode = if (
        shellState.currentTab == KoreTab.HOME &&
        homeHubState.isCompanionHubPinned &&
        !forceLocalGameOverlay &&
        !shellState.showEmulatorManager
    ) {
        CompanionDeckMode.HOME
    } else {
        resolvedMode
    }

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
                                HomeCompanionView(
                                    libraryStats = libraryState.libraryStats,
                                    isScanning = libraryState.isScanning,
                                    hapticsEnabled = settings.focusHapticsEnabled,
                                    hubState = homeHubState,
                                    hubActions = homeHubActions,
                                    libraryState = libraryState,
                                    raState = raState,
                                    telemetry = settingsState.hardwareTelemetry,
                                    showHiddenGames = settings.showHiddenGames,
                                    onLaunchGame = { game ->
                                        gameCompanionViewModel?.startLiveSession(game)
                                        raViewModel.onLocalGameHighlighted(game, settings)
                                        libraryViewModel.launchGame(
                                            game = game,
                                            currentSettings = settings,
                                            onQuickStatusChanged = shellViewModel::refreshQuickStatus,
                                            onPrepareSecondaryDisplay = onPrepareSecondaryDisplay
                                        )
                                    },
                                    onSurpriseMe = {
                                        libraryViewModel.pickRandomGame()?.let { pick ->
                                            shellViewModel.openSurpriseMeDialog(pick.id)
                                        }
                                    },
                                    onOpenCollections = shellViewModel::openCollectionsManager,
                                    onScanLibrary = { libraryViewModel.scanLibrary(silent = false) },
                                    onOpenSearch = { shellViewModel.requestSearchFocus() },
                                    onNavigateToLibrary = {
                                        shellViewModel.selectTab(KoreTab.LOCAL_LIBRARY)
                                    },
                                    onNavigateToTrophies = {
                                        if (settings.showTrophiesPage) {
                                            shellViewModel.selectTab(KoreTab.RETRO_ACHIEVEMENTS)
                                        }
                                    }
                                )
                            }

                            CompanionDeckMode.LOCAL_CONSOLE -> {
                                LocalConsoleCompanionView(
                                    highlightedConsole = highlightedFolder,
                                    allGames = libraryState.allGames,
                                    consoleOverrides = libraryState.consoleOverrides,
                                    emulatorInventory = libraryState.emulatorInventory,
                                    hasAllFilesAccess = settingsState.hasAllFilesAccess,
                                    hapticsEnabled = settings.focusHapticsEnabled,
                                    onGenerateSlugFolders = {
                                        libraryViewModel.createFullWorkspace(
                                            onWorkspaceChanged = { settingsViewModel.refreshWorkspaceStatus() }
                                        )
                                    },
                                    onRequestStoragePermission = shellViewModel::requestStoragePermissionFromCompanion,
                                    companionScrollDelta = shellViewModel.companionScrollDelta
                                )
                            }

                            CompanionDeckMode.LOCAL_GAME -> {
                                val game = libraryState.highlightedGame
                                if (game != null) {
                                    LocalGameCompanionView(
                                        game = game,
                                        raDetail = raState.highlightedLocalGameDetail,
                                        isLoadingRa = raState.isLoadingLocalGameDetail,
                                        isRaConfigured = settings.showTrophiesPage && settings.isRaConfigured,
                                        companionScrollDelta = shellViewModel.companionScrollDelta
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
                                    isHidden = isHidden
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
                                    onFinishTouchEditing = { shellViewModel.setCompanionSearchEditing(false) }
                                )
                            }

                            CompanionDeckMode.RETRO_ACHIEVEMENTS -> {
                                RaCompanionView(
                                    isConfigured = settings.isRaConfigured,
                                    initialUsername = settings.raUsername,
                                    isAuthenticating = raState.isLoading,
                                    authErrorMessage = raState.errorMessage,
                                    highlightedGame = raState.highlightedPlayedGame,
                                    gameDetail = raState.highlightedTabDetail,
                                    isLoadingDetail = raState.isLoadingTabDetail,
                                    hapticsEnabled = settings.focusHapticsEnabled,
                                    onLogin = raViewModel::saveAndSync,
                                    onStartTouchEditing = { shellViewModel.setCompanionSearchEditing(true) },
                                    onFinishTouchEditing = { shellViewModel.setCompanionSearchEditing(false) },
                                    companionScrollDelta = shellViewModel.companionScrollDelta
                                )
                            }

                            CompanionDeckMode.DOWNLOADS -> {
                                DownloadsCompanionView(
                                    downloads = cloudState.downloads,
                                    scrapeProgress = libraryState.scrapeProgress,
                                    telemetry = settingsState.hardwareTelemetry,
                                    totalRomBytes = libraryState.libraryStats.totalRomBytes
                                )
                            }

                            CompanionDeckMode.SETTINGS -> {
                                SettingsCompanionView(
                                    activeCategory = shellState.activeSettingsCategory,
                                    focusedSettingRowId = settingsState.focusedSettingRowId,
                                    settings = settings,
                                    permissionState = settingsState.permissionState,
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
                                    inventory = libraryState.emulatorInventory
                                )
                            }

                            CompanionDeckMode.GAME_COMPANION -> Unit
                        }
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
            CompanionDeckMode.GAME_COMPANION -> "Game Companion"
        }
        val headerAccent = when (activeMode) {
            CompanionDeckMode.HOME,
            CompanionDeckMode.GAME_COMPANION -> KoreCyan
            CompanionDeckMode.LOCAL_CONSOLE,
            CompanionDeckMode.LOCAL_GAME,
            CompanionDeckMode.EMULATOR_MANAGER -> LuminousIndigo
            CompanionDeckMode.ANDROID_APPS,
            CompanionDeckMode.ANDROID_APP_INSPECTOR -> AndroidGreen
            CompanionDeckMode.CLOUD -> CloudEmerald
            CompanionDeckMode.RETRO_ACHIEVEMENTS -> HardcoreGold
            CompanionDeckMode.DOWNLOADS -> SoftcoreSky
            CompanionDeckMode.SETTINGS -> ScrapeLavender
        }
        Text(
            text = headerTitle,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
            color = headerAccent,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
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
                color = ScrapeLavender,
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
            color = ScrapeLavender,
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
