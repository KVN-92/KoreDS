package com.example.feature.library

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import com.example.data.launcher.EmulatorAssignment
import com.example.data.local.GameEntity
import com.example.data.scanner.InstalledAppInfo
import com.example.feature.emulator.UnifiedEmulatorPickerDialog
import com.example.feature.retroachievements.Md5VerificationUiState
import com.example.feature.shell.GridNavEvent
import com.example.model.ConsoleCatalog
import com.example.model.SecondScreenLaunchPolicy
import com.example.system.VoiceSearchState
import com.example.ui.adaptive.KoreAdaptiveLayout
import com.example.ui.components.KoreConsoleProgressBar
import com.example.ui.components.KoreConsoleTokens
import com.example.ui.theme.LocalKoreOsTheme
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow

/**
 * Root coordinator for the Local Library tab.
 * Delegates rendering to [ConsoleFolderGrid], [GamePosterGrid], [LocalLibraryDialogs],
 * and [GameActionAndEditorDialogs] while preserving 100% single-screen auto-restore
 * and dual-screen zero-redundancy offloading.
 */
@Composable
fun LocalLibraryScreen(
    uiState: LocalLibraryUiState,
    hasAllFilesAccess: Boolean,
    hapticsEnabled: Boolean,
    modifier: Modifier = Modifier,
    uiSoundsEnabled: Boolean = true,
    hideEmptyConsoles: Boolean = true,
    isRaConfigured: Boolean = false,
    md5VerificationState: Md5VerificationUiState = Md5VerificationUiState.Idle,
    isDualCompanionVisible: Boolean,
    adaptiveLayout: KoreAdaptiveLayout,
    showAndroidPicker: Boolean = false,
    consoleEmulatorDialogSlug: String? = null,
    quickActionGameId: String? = null,
    editingGameId: String? = null,
    showCollectionsManager: Boolean = false,
    surpriseMeGameId: String? = null,
    customCoverPickerRequestSlug: String? = null,
    storagePermissionRequestTick: Int = 0,
    voiceSearchState: VoiceSearchState = VoiceSearchState.Idle,
    gridNavEvents: SharedFlow<GridNavEvent> = remember { MutableSharedFlow() },
    letterJumpEvents: SharedFlow<Int> = remember { MutableSharedFlow() },
    focusSearchRequestTick: Int = 0,
    quickActionBarRequestTick: Int = 0,
    getScrollMemory: (String) -> ConsoleScrollMemory? = { null },
    saveScrollMemory: (String, Int, Int, String?) -> Unit = { _, _, _, _ -> },
    onSearchQueryChanged: (String) -> Unit,
    onVoiceSearchClick: () -> Unit = {},
    onSortOrderChanged: (GameSortOrder) -> Unit,
    onConsoleFocused: (String) -> Unit,
    onOpenConsole: (String) -> Unit,
    onSelectShelf: (LibraryShelf) -> Unit = {},
    onCloseConsole: () -> Unit,
    onGameFocused: (GameEntity) -> Unit,
    onLaunchGame: (GameEntity) -> Unit,
    onToggleFavorite: (GameEntity) -> Unit = {},
    onToggleHidden: (GameEntity) -> Unit = {},
    onRemoveFromContinuePlaying: (GameEntity) -> Unit = {},
    onOpenQuickActions: (GameEntity) -> Unit = {},
    onDismissQuickActions: () -> Unit = {},
    onOpenMetadataEditor: (GameEntity) -> Unit = {},
    onDismissMetadataEditor: () -> Unit = {},
    onSaveGameMetadata: (
        game: GameEntity,
        customTitle: String?,
        customCoverUri: String?,
        clearCustomCover: Boolean,
        isFavorite: Boolean,
        isHidden: Boolean,
        secondScreenPolicy: SecondScreenLaunchPolicy,
        selectedCollectionIds: Set<String>
    ) -> Unit = { _, _, _, _, _, _, _, _ -> },
    onVerifyGameMd5: (GameEntity) -> Unit = {},
    onToggleGameInCollection: (String, String, Boolean) -> Unit = { _, _, _ -> },
    onBatchSetFavorite: (Set<String>, Boolean) -> Unit = { _, _ -> },
    onBatchSetHidden: (Set<String>, Boolean) -> Unit = { _, _ -> },
    onBatchAddToCollection: (Set<String>, String) -> Unit = { _, _ -> },
    onOpenCollectionsManager: () -> Unit = {},
    onDismissCollectionsManager: () -> Unit = {},
    onCreateCollection: (String, Long) -> Unit = { _, _ -> },
    onRenameCollection: (String, String) -> Unit = { _, _ -> },
    onDeleteCollection: (String) -> Unit = {},
    onToggleHideEmptyConsoles: () -> Unit = {},
    onTriggerSurpriseMe: (excludeGameId: String?) -> Unit = {},
    onDismissSurpriseMe: () -> Unit = {},
    onDismissPendingPrompt: () -> Unit = {},
    onInstallDetectedApk: (String) -> Unit = {},
    onScrapeSingleGame: (GameEntity) -> Unit,
    onScrapeConsoleOrAll: (String?) -> Unit,
    onCancelScrape: () -> Unit = {},
    onScanFolders: () -> Unit,
    onGenerateSlugFolders: () -> Unit,
    onToggleAndroidApp: (InstalledAppInfo, Boolean) -> Unit,
    onSetCustomConsoleCover: (String, String?) -> Unit,
    onAssignConsoleEmulator: (String, EmulatorAssignment) -> Unit,
    onAssignGameEmulator: (GameEntity, EmulatorAssignment, Boolean) -> Unit,
    onDismissMissingEmulator: () -> Unit,
    onOpenAndroidPicker: () -> Unit = {},
    onDismissAndroidPicker: () -> Unit = {},
    onOpenConsoleEmulatorDialog: (String) -> Unit = {},
    onDismissConsoleEmulatorDialog: () -> Unit = {},
    onConsumeCustomCoverPickerRequest: () -> Unit = {},
    onNavigateToSettings: () -> Unit,
    onRefreshStoragePermission: () -> Unit,
    topShelfItemCount: Int = 0,
    focusedTopShelfIndex: Int? = null,
    onFocusedTopShelfIndexChanged: (Int?) -> Unit = {},
    onActivateTopShelfItem: (Int) -> Unit = {},
    onConsolePageInfoChanged: (Int, Int) -> Unit = { _, _ -> },
    onCornerOverlapChanged: (Boolean, Boolean) -> Unit = { _, _ -> },
    onSetTextEditing: (Boolean) -> Unit = {},
    onInlineModalChanged: (Boolean) -> Unit = {},
    isDualScreenActive: Boolean = isDualCompanionVisible,
    onConfirmRetroArchCore: (String) -> Unit = {},
    onRevokeConfirmedCore: (String) -> Unit = {},
    onRescanEmulators: () -> Unit = {},
    onExternalInstallAction: () -> Unit = {}
) {
    val context = LocalContext.current
    var singleGameEmulatorPicker by remember { mutableStateOf<GameEntity?>(null) }
    var pendingCoverSlug by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(singleGameEmulatorPicker != null) {
        onInlineModalChanged(singleGameEmulatorPicker != null)
    }
    DisposableEffect(Unit) {
        onDispose { onInlineModalChanged(false) }
    }

    val storagePermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        onRefreshStoragePermission()
        onScanFolders()
    }

    val launchStorageSettings: () -> Unit = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val intent = Intent(
                Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,
                "package:${context.packageName}".toUri()
            )
            runCatching { storagePermissionLauncher.launch(intent) }
                .onFailure {
                    storagePermissionLauncher.launch(
                        Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION)
                    )
                }
        } else {
            onNavigateToSettings()
        }
    }

    val customCoverPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        val slug = pendingCoverSlug ?: uiState.selectedConsoleSlug ?: return@rememberLauncherForActivityResult
        pendingCoverSlug = null
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            onSetCustomConsoleCover(slug, uri.toString())
        }
    }

    // Handle photo picker and storage permission triggers dispatched from the touch-only Companion
    LaunchedEffect(customCoverPickerRequestSlug) {
        val slug = customCoverPickerRequestSlug
        if (slug != null) {
            pendingCoverSlug = slug
            onConsumeCustomCoverPickerRequest()
            customCoverPickerLauncher.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
            )
        }
    }

    LaunchedEffect(storagePermissionRequestTick) {
        if (storagePermissionRequestTick > 0) {
            launchStorageSettings()
        }
    }

    val isShowingGameGrid = uiState.selectedConsoleSlug != null ||
        uiState.activeShelf != LibraryShelf.AllConsoles

    val hasBlockingPickerOrDialog = showAndroidPicker ||
        consoleEmulatorDialogSlug != null ||
        uiState.missingEmulatorPrompt != null ||
        singleGameEmulatorPicker != null ||
        quickActionGameId != null ||
        editingGameId != null ||
        showCollectionsManager ||
        surpriseMeGameId != null
    val idleGridNav = remember { MutableSharedFlow<GridNavEvent>() }
    val idleLetterJump = remember { MutableSharedFlow<Int>() }
    val backgroundGridNav = if (hasBlockingPickerOrDialog) idleGridNav else gridNavEvents
    val backgroundLetterJump = if (hasBlockingPickerOrDialog) idleLetterJump else letterJumpEvents

    if (isShowingGameGrid) {
        BackHandler { onCloseConsole() }
    }

    val osTheme = LocalKoreOsTheme.current
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = adaptiveLayout.screenHorizontalPadding)
    ) {
        if (!isDualCompanionVisible && (uiState.isScanning || uiState.scrapeProgress.isScraping)) {
            Spacer(modifier = Modifier.height(6.dp))
            if (uiState.scrapeProgress.isScraping && uiState.scrapeProgress.total > 0) {
                KoreConsoleProgressBar(
                    progress = uiState.scrapeProgress.completed.toFloat() / uiState.scrapeProgress.total.toFloat(),
                    modifier = Modifier.fillMaxWidth(),
                    accentColor = osTheme.accent,
                    height = 5.dp
                )
            } else {
                LinearProgressIndicator(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .clip(CircleShape),
                    color = osTheme.accent,
                    trackColor = KoreConsoleTokens.TrackBg
                )
            }
        }

        val gridContent: @Composable (Boolean, Modifier) -> Unit = { showingGames, contentModifier ->
            Column(modifier = contentModifier) {
                if (!showingGames) {
                    ConsoleFolderGrid(
                        consoleFolders = uiState.consoleFolders,
                        totalIndexedGames = uiState.consoleFolders.sumOf { it.gameCount },
                        globalSearchGames = uiState.globalSearchGames,
                        pendingChangePrompt = uiState.pendingChangePrompt,
                        scrapeProgress = uiState.scrapeProgress,
                        highlightedConsoleSlug = uiState.highlightedConsoleSlug,
                        highlightedGame = uiState.highlightedGame,
                        searchQuery = uiState.searchQuery,
                        hasAllFilesAccess = hasAllFilesAccess,
                        hapticsEnabled = hapticsEnabled,
                        uiSoundsEnabled = uiSoundsEnabled,
                        isDualCompanionVisible = isDualCompanionVisible,
                        adaptiveLayout = adaptiveLayout,
                        voiceSearchState = voiceSearchState,
                        gridNavEvents = backgroundGridNav,
                        focusSearchRequestTick = focusSearchRequestTick,
                        quickActionBarRequestTick = quickActionBarRequestTick,
                        topShelfItemCount = topShelfItemCount,
                        focusedTopShelfIndex = focusedTopShelfIndex,
                        onFocusedTopShelfIndexChanged = onFocusedTopShelfIndexChanged,
                        onActivateTopShelfItem = onActivateTopShelfItem,
                        onConsolePageInfoChanged = onConsolePageInfoChanged,
                        onCornerOverlapChanged = onCornerOverlapChanged,
                        onSearchQueryChanged = onSearchQueryChanged,
                        onVoiceSearchClick = onVoiceSearchClick,
                        onScanFolders = onScanFolders,
                        onScrapeAll = { onScrapeConsoleOrAll(null) },
                        onCancelScrape = onCancelScrape,
                        onRequestStorageAccess = launchStorageSettings,
                        onGenerateSlugFolders = onGenerateSlugFolders,
                        onOpenAndroidPicker = onOpenAndroidPicker,
                        onNavigateToSettings = onNavigateToSettings,
                        onConsoleFocused = onConsoleFocused,
                        onOpenConsole = onOpenConsole,
                        onOpenCollectionsManager = onOpenCollectionsManager,
                        onSurpriseMe = { onTriggerSurpriseMe(null) },
                        onGameFocused = onGameFocused,
                        onLaunchGame = onLaunchGame,
                        onDismissPendingPrompt = onDismissPendingPrompt,
                        onInstallDetectedApk = onInstallDetectedApk,
                        onSetTextEditing = onSetTextEditing
                    )
                } else {
                    GamePosterGrid(
                        selectedConsoleSlug = uiState.selectedConsoleSlug,
                        activeShelf = uiState.activeShelf,
                        collections = uiState.collections,
                        activeConsoleGames = uiState.activeConsoleGames,
                        highlightedGame = uiState.highlightedGame,
                        sortOrder = uiState.sortOrder,
                        scrapeProgress = uiState.scrapeProgress,
                        hapticsEnabled = hapticsEnabled,
                        uiSoundsEnabled = uiSoundsEnabled,
                        isDualCompanionVisible = isDualCompanionVisible,
                        adaptiveLayout = adaptiveLayout,
                        voiceSearchState = voiceSearchState,
                        gridNavEvents = backgroundGridNav,
                        letterJumpEvents = backgroundLetterJump,
                        focusSearchRequestTick = focusSearchRequestTick,
                        quickActionBarRequestTick = quickActionBarRequestTick,
                        getScrollMemory = getScrollMemory,
                        saveScrollMemory = saveScrollMemory,
                        onCloseConsole = onCloseConsole,
                        onOpenAndroidPicker = onOpenAndroidPicker,
                        onPickCustomCover = {
                            val slug = uiState.selectedConsoleSlug ?: return@GamePosterGrid
                            pendingCoverSlug = slug
                            customCoverPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        onOpenConsoleEmulatorDialog = {
                            uiState.selectedConsoleSlug?.let(onOpenConsoleEmulatorDialog)
                        },
                        onVoiceSearchClick = onVoiceSearchClick,
                        onScrapeConsole = { onScrapeConsoleOrAll(uiState.selectedConsoleSlug) },
                        onCancelScrape = onCancelScrape,
                        onSurpriseMe = { onTriggerSurpriseMe(null) },
                        onSortOrderChanged = onSortOrderChanged,
                        onScanFolders = onScanFolders,
                        onGameFocused = onGameFocused,
                        onLaunchGame = onLaunchGame,
                        onToggleFavorite = onToggleFavorite,
                        onOpenQuickActions = onOpenQuickActions,
                        onScrapeSingleGame = onScrapeSingleGame,
                        onPickSingleGameEmulator = { singleGameEmulatorPicker = it },
                        onBatchSetFavorite = onBatchSetFavorite,
                        onBatchSetHidden = onBatchSetHidden,
                        onBatchAddToCollection = onBatchAddToCollection,
                        onOpenCollectionsManager = onOpenCollectionsManager,
                        onCornerOverlapChanged = onCornerOverlapChanged,
                        onSetTextEditing = onSetTextEditing
                    )
                }
            }
        }

        if (osTheme.reduceMotion) {
            gridContent(isShowingGameGrid, Modifier.weight(1f).fillMaxWidth())
        } else {
            AnimatedContent(
                targetState = isShowingGameGrid,
                transitionSpec = {
                    val enterScale = if (targetState) 0.94f else 1.04f
                    val exitScale = if (targetState) 1.04f else 0.94f
                    (fadeIn(tween(170, easing = androidx.compose.animation.core.FastOutSlowInEasing)) +
                        scaleIn(tween(190, easing = androidx.compose.animation.core.FastOutSlowInEasing), initialScale = enterScale)) togetherWith
                        (fadeOut(tween(130)) +
                            androidx.compose.animation.scaleOut(tween(150, easing = androidx.compose.animation.core.FastOutSlowInEasing), targetScale = exitScale))
                },
                modifier = Modifier.weight(1f).fillMaxWidth(),
                label = "library_folder_game_transition"
            ) { showingGames ->
                gridContent(showingGames, Modifier.fillMaxSize())
            }
        }
    }

    // Quick Game Action Sheet (opened by X on a focused game or dock menu button)
    val quickActionGame = remember(quickActionGameId, uiState.allGames) {
        quickActionGameId?.let { id -> uiState.allGames.firstOrNull { it.id == id } }
    }
    if (quickActionGame != null) {
        val memberIds = remember(quickActionGame.id, uiState.collectionGameRefs) {
            uiState.collectionGameRefs
                .filter { it.gameId == quickActionGame.id }
                .mapTo(HashSet()) { it.collectionId }
        }
        QuickGameActionSheetDialog(
            game = quickActionGame,
            collections = uiState.collections,
            memberCollectionIds = memberIds,
            onLaunch = { onLaunchGame(quickActionGame) },
            onToggleFavorite = { onToggleFavorite(quickActionGame) },
            onOpenMetadataEditor = { onOpenMetadataEditor(quickActionGame) },
            onOpenEmulatorPicker = { singleGameEmulatorPicker = quickActionGame },
            onToggleCollection = { collId, include ->
                onToggleGameInCollection(quickActionGame.id, collId, include)
            },
            onScrapeArt = { onScrapeSingleGame(quickActionGame) },
            onToggleHidden = { onToggleHidden(quickActionGame) },
            onRemoveFromContinuePlaying = if (quickActionGame.lastPlayedAt != null) {
                { onRemoveFromContinuePlaying(quickActionGame) }
            } else {
                null
            },
            onDismiss = onDismissQuickActions,
            gridNavEvents = gridNavEvents
        )
    }

    // Per-Game Metadata Editor Dialog
    val editingGame = remember(editingGameId, uiState.allGames) {
        editingGameId?.let { id -> uiState.allGames.firstOrNull { it.id == id } }
    }
    if (editingGame != null) {
        val memberIds = remember(editingGame.id, uiState.collectionGameRefs) {
            uiState.collectionGameRefs
                .filter { it.gameId == editingGame.id }
                .mapTo(HashSet()) { it.collectionId }
        }
        PerGameMetadataEditorDialog(
            game = editingGame,
            collections = uiState.collections,
            initialCollectionIds = memberIds,
            md5State = md5VerificationState,
            isRaConfigured = isRaConfigured,
            maxContentHeight = adaptiveLayout.maxDialogListHeight,
            onVerifyMd5 = { onVerifyGameMd5(editingGame) },
            onScrapeArt = { onScrapeSingleGame(editingGame) },
            onSave = { customTitle, customCoverUri, clearCover, fav, hidden, policy, collIds ->
                onSaveGameMetadata(editingGame, customTitle, customCoverUri, clearCover, fav, hidden, policy, collIds)
            },
            onDismiss = onDismissMetadataEditor
        )
    }

    // Custom Collections Manager Dialog
    if (showCollectionsManager) {
        CollectionsManagerDialog(
            collections = uiState.collections,
            onCreateCollection = onCreateCollection,
            onRenameCollection = onRenameCollection,
            onDeleteCollection = onDeleteCollection,
            onDismiss = onDismissCollectionsManager
        )
    }

    // Surprise Me Random Game Picker Dialog
    val surpriseGame = remember(surpriseMeGameId, uiState.allGames) {
        surpriseMeGameId?.let { id -> uiState.allGames.firstOrNull { it.id == id } }
    }
    if (surpriseGame != null) {
        SurpriseMeDialog(
            game = surpriseGame,
            onPlayNow = { onLaunchGame(surpriseGame) },
            onRollAgain = { onTriggerSurpriseMe(surpriseGame.id) },
            onDismiss = onDismissSurpriseMe,
            gridNavEvents = gridNavEvents
        )
    }

    // Primary-hosted Library Dialogs (controller + touch accessible even when triggered from Companion)
    if (showAndroidPicker) {
        val includedPackages = remember(uiState.allGames) {
            uiState.allGames.filter { it.isAndroidApp }.map { it.filePath }.toSet()
        }
        InstalledAndroidPickerDialog(
            apps = uiState.installedApps,
            includedPackages = includedPackages,
            maxListHeight = adaptiveLayout.maxDialogListHeight,
            onToggleApp = onToggleAndroidApp,
            onDismiss = onDismissAndroidPicker
        )
    }

    consoleEmulatorDialogSlug?.let { slug ->
        UnifiedEmulatorPickerDialog(
            consoleSlug = slug,
            consoleOverride = uiState.consoleOverrides[slug],
            inventory = uiState.emulatorInventory,
            targetGame = null,
            isMissingAlert = false,
            packSnapshot = uiState.obtainiumPack,
            isDualScreenActive = isDualScreenActive,
            hapticsEnabled = hapticsEnabled,
            uiSoundsEnabled = uiSoundsEnabled,
            maxContentHeight = adaptiveLayout.maxDialogListHeight,
            gridNavEvents = gridNavEvents,
            letterJumpEvents = letterJumpEvents,
            onSetTextEditing = onSetTextEditing,
            onConfirmRetroArchCore = onConfirmRetroArchCore,
            onRevokeConfirmedCore = onRevokeConfirmedCore,
            onRescanNow = onRescanEmulators,
            onExternalInstallAction = onExternalInstallAction,
            onSelectAssignment = { assignment, _ ->
                onAssignConsoleEmulator(slug, assignment)
                onDismissConsoleEmulatorDialog()
            },
            onDismiss = onDismissConsoleEmulatorDialog
        )
    }

    val activeMissingPrompt = uiState.missingEmulatorPrompt
        ?: singleGameEmulatorPicker?.let { game ->
            MissingEmulatorPrompt(
                game = game,
                recommendedPresets = ConsoleCatalog.presetsForConsole(game.consoleSlug),
                installedApps = uiState.installedApps,
                isMissingAlert = false
            )
        }

    if (activeMissingPrompt != null) {
        val promptGame = activeMissingPrompt.game
        UnifiedEmulatorPickerDialog(
            consoleSlug = promptGame.consoleSlug,
            consoleOverride = uiState.consoleOverrides[promptGame.consoleSlug],
            inventory = uiState.emulatorInventory,
            targetGame = promptGame,
            isMissingAlert = activeMissingPrompt.isMissingAlert,
            packSnapshot = uiState.obtainiumPack,
            isDualScreenActive = isDualScreenActive,
            hapticsEnabled = hapticsEnabled,
            uiSoundsEnabled = uiSoundsEnabled,
            maxContentHeight = adaptiveLayout.maxDialogListHeight,
            gridNavEvents = gridNavEvents,
            letterJumpEvents = letterJumpEvents,
            onSetTextEditing = onSetTextEditing,
            onConfirmRetroArchCore = onConfirmRetroArchCore,
            onRevokeConfirmedCore = onRevokeConfirmedCore,
            onRescanNow = onRescanEmulators,
            onExternalInstallAction = onExternalInstallAction,
            onLaunchResolvedNow = {
                singleGameEmulatorPicker = null
                onDismissMissingEmulator()
                onLaunchGame(promptGame)
            },
            onSelectAssignment = { assignment, launchImmediately ->
                singleGameEmulatorPicker = null
                onAssignGameEmulator(promptGame, assignment, launchImmediately)
            },
            onDismiss = {
                singleGameEmulatorPicker = null
                onDismissMissingEmulator()
            }
        )
    }
}
