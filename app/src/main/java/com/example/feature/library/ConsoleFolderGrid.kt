package com.example.feature.library

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Android
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.ImageSearch
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.NewReleases
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedIconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.GameEntity
import com.example.data.local.GridDensity
import com.example.data.remote.ScrapeProgress
import com.example.feature.shell.GridNavEvent
import com.example.model.ConsoleCatalog
import com.example.system.VoiceSearchState
import com.example.ui.adaptive.KoreAdaptiveLayout
import com.example.ui.components.ConsoleFolderCard
import com.example.ui.components.GamePosterCard
import com.example.ui.components.KoreCompactSearchToggleButton
import com.example.ui.components.KoreExpandableSearchField
import com.example.ui.theme.AmoledBlack
import com.example.util.HapticHelper
import com.example.util.UiSoundEffect
import com.example.util.UiSoundEngine
import kotlinx.coroutines.flow.SharedFlow

@Immutable
data class ExactFitConsoleGridSpec(
    val columns: Int,
    val rows: Int,
    val cardHeight: Dp,
    val spacing: Dp
) {
    val pageSize: Int
        get() = (columns * rows).coerceAtLeast(1)
}

/**
 * Computes an exact-fit `columns × rows` page geometry from the live container dimensions and
 * [GridDensity] so every visible console card fits cleanly on screen with zero vertical cut-off
 * across 16:9 Top Screen, 31:27 Swapped Companion Screen, Single-Screen, and Split postures.
 */
fun computeExactFitConsoleGridSpec(
    availableWidth: Dp,
    availableHeight: Dp,
    consoleMinCellWidth: Dp,
    gridSpacing: Dp,
    gridDensity: GridDensity
): ExactFitConsoleGridSpec {
    val safeWidth = (availableWidth - 16.dp).coerceAtLeast(160.dp)
    // Reserve 12dp vertical breathing room so active 1.03x hover scaling never clips against container edges
    val safeHeight = (availableHeight - 12.dp).coerceAtLeast(64.dp)

    val (minCardHeight, maxCardHeight) = when (gridDensity) {
        GridDensity.COMPACT -> 104.dp to 186.dp
        GridDensity.COZY -> 122.dp to 214.dp
        GridDensity.SPACIOUS -> 144.dp to 240.dp
    }

    val columns = ((safeWidth + gridSpacing) / (consoleMinCellWidth + gridSpacing))
        .toInt()
        .coerceIn(1, 6)

    val rows = ((safeHeight + gridSpacing) / (minCardHeight + gridSpacing))
        .toInt()
        .coerceIn(1, 4)

    val rawRowHeight = (safeHeight - gridSpacing * (rows - 1)) / rows
    val maxPermitted = maxCardHeight.coerceAtMost(rawRowHeight)
    val cardHeight = rawRowHeight.coerceAtMost(maxPermitted).coerceAtLeast(56.dp.coerceAtMost(rawRowHeight))

    return ExactFitConsoleGridSpec(
        columns = columns,
        rows = rows,
        cardHeight = cardHeight,
        spacing = gridSpacing
    )
}

/**
 * Top-level Console Folder grid for Local Library.
 *
 * - Permanently displays only consoles with `gameCount > 0` (or the full Onboarding Hero Card when 0 games exist).
 * - Fits populated consoles dynamically into exact-fit `columns × rows` pages with zero card cut-off,
 *   adapting live when swapping between 16:9 and 31:27 displays.
 * - Supports pressing `Up` from Row 0 of Page 1 to highlight and activate the inline Home shelf actions
 *   in [com.example.feature.shell.KoreUnifiedSlimTopBar].
 */
@Composable
internal fun ConsoleFolderGrid(
    consoleFolders: List<ConsoleFolderItem>,
    totalIndexedGames: Int,
    globalSearchGames: List<GameEntity>,
    pendingChangePrompt: PendingLibraryChangePrompt?,
    scrapeProgress: ScrapeProgress,
    highlightedConsoleSlug: String?,
    highlightedGame: GameEntity?,
    searchQuery: String,
    hasAllFilesAccess: Boolean,
    hapticsEnabled: Boolean,
    uiSoundsEnabled: Boolean,
    isDualCompanionVisible: Boolean,
    adaptiveLayout: KoreAdaptiveLayout,
    voiceSearchState: VoiceSearchState,
    gridNavEvents: SharedFlow<GridNavEvent>,
    focusSearchRequestTick: Int,
    quickActionBarRequestTick: Int,
    topShelfItemCount: Int,
    focusedTopShelfIndex: Int?,
    onFocusedTopShelfIndexChanged: (Int?) -> Unit,
    onActivateTopShelfItem: (Int) -> Unit,
    onConsolePageInfoChanged: (currentPage1Based: Int, totalPages: Int) -> Unit,
    onCornerOverlapChanged: (bottomLeft: Boolean, bottomRight: Boolean) -> Unit,
    onSearchQueryChanged: (String) -> Unit,
    onVoiceSearchClick: () -> Unit,
    onScanFolders: () -> Unit,
    onScrapeAll: () -> Unit,
    onCancelScrape: () -> Unit,
    onRequestStorageAccess: () -> Unit,
    onGenerateSlugFolders: () -> Unit,
    onOpenAndroidPicker: () -> Unit,
    onNavigateToSettings: () -> Unit,
    onConsoleFocused: (String) -> Unit,
    onOpenConsole: (String) -> Unit,
    onOpenCollectionsManager: () -> Unit,
    onSurpriseMe: () -> Unit,
    onGameFocused: (GameEntity) -> Unit,
    onLaunchGame: (GameEntity) -> Unit,
    onDismissPendingPrompt: () -> Unit,
    onInstallDetectedApk: (String) -> Unit,
    onSetTextEditing: (Boolean) -> Unit = {}
) {
    val context = LocalContext.current
    val searchFocusRequester = remember { FocusRequester() }
    val searchGridState = rememberLazyGridState()
    var isSearchExpanded by remember { mutableStateOf(false) }

    val latestFolders by rememberUpdatedState(consoleFolders)
    val latestHighlightedSlug by rememberUpdatedState(highlightedConsoleSlug)
    val latestHaptics by rememberUpdatedState(hapticsEnabled)
    val latestSounds by rememberUpdatedState(uiSoundsEnabled)
    val latestTopShelfCount by rememberUpdatedState(topShelfItemCount)
    val latestFocusedTopShelfIndex by rememberUpdatedState(focusedTopShelfIndex)

    DisposableEffect(Unit) {
        onDispose {
            onSetTextEditing(false)
            onCornerOverlapChanged(false, false)
        }
    }

    // Auto-focus first or remembered console card whenever folders list mounts/changes
    LaunchedEffect(consoleFolders) {
        if (consoleFolders.isNotEmpty() && consoleFolders.none { it.system.slug == highlightedConsoleSlug }) {
            onConsoleFocused(consoleFolders.first().system.slug)
        }
    }

    // Y button / Search shortcut -> toggle expandable search bar (or trigger Voice Search in Dual-Screen mode)
    var lastHandledSearchTick by remember { mutableIntStateOf(focusSearchRequestTick) }
    LaunchedEffect(focusSearchRequestTick) {
        if (focusSearchRequestTick > lastHandledSearchTick) {
            lastHandledSearchTick = focusSearchRequestTick
            if (!isDualCompanionVisible) {
                isSearchExpanded = true
                runCatching { searchFocusRequester.requestFocus() }
            } else {
                onVoiceSearchClick()
            }
        }
    }

    // Start/Menu button -> Surprise Me when games exist, or Collections quick action
    LaunchedEffect(quickActionBarRequestTick) {
        if (quickActionBarRequestTick > 0) {
            if (totalIndexedGames > 0) {
                onSurpriseMe()
            } else {
                onOpenCollectionsManager()
            }
        }
    }

    Spacer(modifier = Modifier.height(if (adaptiveLayout.isCompactHeight) 4.dp else 8.dp))

    // One-time startup/resume detection banner (New ROMs or Update APK)
    if (pendingChangePrompt != null) {
        PendingLibraryChangeBanner(
            prompt = pendingChangePrompt,
            onScanNow = onScanFolders,
            onInstallApk = onInstallDetectedApk,
            onDismiss = onDismissPendingPrompt
        )
        Spacer(modifier = Modifier.height(6.dp))
    }

    if (!isDualCompanionVisible) {
        SingleScreenConsoleToolbar(
            totalIndexedGames = totalIndexedGames,
            searchQuery = searchQuery,
            isSearchExpanded = isSearchExpanded,
            onToggleSearchExpanded = {
                val next = !(isSearchExpanded || searchQuery.isNotBlank())
                isSearchExpanded = next
                if (!next) {
                    onSearchQueryChanged("")
                    onSetTextEditing(false)
                }
            },
            onCloseSearch = {
                isSearchExpanded = false
                onSearchQueryChanged("")
                onSetTextEditing(false)
            },
            voiceSearchState = voiceSearchState,
            scrapeProgress = scrapeProgress,
            useCompactToolbar = adaptiveLayout.useCompactLocalToolbar,
            searchFocusRequester = searchFocusRequester,
            onSearchQueryChanged = onSearchQueryChanged,
            onVoiceSearchClick = onVoiceSearchClick,
            onScanFolders = onScanFolders,
            onScrapeAll = onScrapeAll,
            onCancelScrape = onCancelScrape,
            onSetTextEditing = onSetTextEditing
        )
        Spacer(modifier = Modifier.height(6.dp))
    }

    when {
        // 1. Zero games indexed across all consoles -> Onboarding Hero Card (both Single & Dual-Screen)
        totalIndexedGames == 0 -> {
            LaunchedEffect(Unit) {
                onConsolePageInfoChanged(1, 1)
                onCornerOverlapChanged(false, false)
            }
            LaunchedEffect(gridNavEvents) {
                gridNavEvents.collect { event ->
                    val shelfIdx = latestFocusedTopShelfIndex
                    if (shelfIdx != null) {
                        handleTopShelfNavEvent(
                            event = event,
                            currentShelfIdx = shelfIdx,
                            shelfCount = latestTopShelfCount,
                            context = context,
                            haptics = latestHaptics,
                            sounds = latestSounds,
                            onFocusedTopShelfIndexChanged = onFocusedTopShelfIndexChanged,
                            onActivateTopShelfItem = onActivateTopShelfItem
                        )
                    } else if (event == GridNavEvent.MOVE_UP && latestTopShelfCount > 0) {
                        HapticHelper.performFocusTick(context, latestHaptics)
                        UiSoundEngine.play(UiSoundEffect.FOCUS_TICK, latestSounds)
                        onFocusedTopShelfIndexChanged(0)
                    }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(bottom = 12.dp)
                    .testTag("console_folders_grid")
            ) {
                OnboardingHeroCard(
                    hasAllFilesAccess = hasAllFilesAccess,
                    heroHeight = adaptiveLayout.onboardingHeroHeight,
                    onRequestAllFilesAccess = onRequestStorageAccess,
                    onGenerateFolders = onGenerateSlugFolders,
                    onCurateAndroidApps = onOpenAndroidPicker,
                    onOpenSettings = onNavigateToSettings
                )
            }
        }

        // 2. Active Global Home Search -> scrollable matching games + matching populated consoles
        searchQuery.isNotBlank() -> {
            LaunchedEffect(Unit) {
                onConsolePageInfoChanged(1, 1)
                onCornerOverlapChanged(false, false)
            }
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val searchColumns = maxOf(1, (maxWidth / adaptiveLayout.consoleMinCellWidth).toInt())
                LazyVerticalGrid(
                    state = searchGridState,
                    columns = GridCells.Fixed(searchColumns),
                    verticalArrangement = Arrangement.spacedBy(adaptiveLayout.gridSpacing),
                    horizontalArrangement = Arrangement.spacedBy(adaptiveLayout.gridSpacing),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("console_folders_grid")
                ) {
                    if (globalSearchGames.isNotEmpty()) {
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            Text(
                                text = "Matching Games (${globalSearchGames.size})",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.testTag("global_search_games_header")
                            )
                        }
                        items(globalSearchGames, key = { "global_${it.id}" }) { game ->
                            GamePosterCard(
                                game = game,
                                consoleSystem = ConsoleCatalog.getBySlug(game.consoleSlug),
                                isHighlighted = highlightedGame?.id == game.id,
                                hapticsEnabled = hapticsEnabled,
                                uiSoundsEnabled = uiSoundsEnabled,
                                pureArtMode = false,
                                onFocused = { onGameFocused(game) },
                                onClick = {
                                    if (highlightedGame?.id == game.id) {
                                        onLaunchGame(game)
                                    } else {
                                        onGameFocused(game)
                                    }
                                }
                            )
                        }
                    }

                    items(consoleFolders, key = { it.system.slug }) { folder ->
                        ConsoleFolderCard(
                            item = folder,
                            isHighlighted = highlightedConsoleSlug == folder.system.slug,
                            hapticsEnabled = hapticsEnabled,
                            uiSoundsEnabled = uiSoundsEnabled,
                            cardHeight = adaptiveLayout.consoleCardHeight,
                            onFocused = { onConsoleFocused(folder.system.slug) },
                            onClick = { onOpenConsole(folder.system.slug) }
                        )
                    }
                }
            }
        }

        // 3. Swap-Aware Exact-Fit Paged Home Console Grid (zero card cut-off)
        else -> {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(bottom = 6.dp)
                    .testTag("console_folders_grid")
            ) {
                val spec = remember(
                    maxWidth,
                    maxHeight,
                    adaptiveLayout.consoleMinCellWidth,
                    adaptiveLayout.gridSpacing,
                    adaptiveLayout.gridDensity
                ) {
                    computeExactFitConsoleGridSpec(
                        availableWidth = maxWidth,
                        availableHeight = maxHeight,
                        consoleMinCellWidth = adaptiveLayout.consoleMinCellWidth,
                        gridSpacing = adaptiveLayout.gridSpacing,
                        gridDensity = adaptiveLayout.gridDensity
                    )
                }

                val pageSize = spec.pageSize
                val totalPages = remember(consoleFolders.size, pageSize) {
                    ((consoleFolders.size + pageSize - 1) / pageSize).coerceAtLeast(1)
                }
                val focusedIndex = remember(consoleFolders, highlightedConsoleSlug) {
                    consoleFolders.indexOfFirst { it.system.slug == highlightedConsoleSlug }
                        .let { if (it < 0) 0 else it }
                }
                val currentPage = (focusedIndex / pageSize).coerceIn(0, totalPages - 1)

                val latestSpec by rememberUpdatedState(spec)
                val latestTotalPages by rememberUpdatedState(totalPages)

                LaunchedEffect(currentPage, totalPages) {
                    onConsolePageInfoChanged(currentPage + 1, totalPages)
                }

                // Report cursor overlap with bottom-left and bottom-right floating corner prompts
                val localIdx = (focusedIndex - currentPage * pageSize).coerceAtLeast(0)
                val localRow = localIdx / spec.columns
                val localCol = localIdx % spec.columns
                val isBottomPhysicalRow = localRow == spec.rows - 1
                val overlapBottomLeft = focusedTopShelfIndex == null &&
                    consoleFolders.isNotEmpty() &&
                    isBottomPhysicalRow &&
                    localCol == 0
                val overlapBottomRight = focusedTopShelfIndex == null &&
                    consoleFolders.isNotEmpty() &&
                    isBottomPhysicalRow &&
                    localCol == spec.columns - 1

                LaunchedEffect(overlapBottomLeft, overlapBottomRight) {
                    onCornerOverlapChanged(overlapBottomLeft, overlapBottomRight)
                }

                // Index-locked D-pad & top-bar shelf navigation across exact-fit pages
                LaunchedEffect(gridNavEvents) {
                    gridNavEvents.collect { event ->
                        val shelfIdx = latestFocusedTopShelfIndex
                        if (shelfIdx != null) {
                            handleTopShelfNavEvent(
                                event = event,
                                currentShelfIdx = shelfIdx,
                                shelfCount = latestTopShelfCount,
                                context = context,
                                haptics = latestHaptics,
                                sounds = latestSounds,
                                onFocusedTopShelfIndexChanged = onFocusedTopShelfIndexChanged,
                                onActivateTopShelfItem = onActivateTopShelfItem
                            )
                            return@collect
                        }

                        val folders = latestFolders
                        if (folders.isEmpty()) return@collect
                        val activeSpec = latestSpec
                        val cols = activeSpec.columns.coerceAtLeast(1)
                        val pSize = activeSpec.pageSize
                        val curIdx = folders.indexOfFirst { it.system.slug == latestHighlightedSlug }
                            .let { if (it < 0) 0 else it }
                        val curPage = (curIdx / pSize).coerceIn(0, (latestTotalPages - 1).coerceAtLeast(0))
                        val curLocalIdx = curIdx - curPage * pSize
                        val curLocalRow = curLocalIdx / cols
                        val curLocalCol = curLocalIdx % cols
                        val lastIndex = folders.lastIndex

                        when (event) {
                            GridNavEvent.CONFIRM -> {
                                onOpenConsole(folders[curIdx].system.slug)
                            }
                            GridNavEvent.MOVE_LEFT -> {
                                if (curLocalCol > 0) {
                                    val nextIdx = curIdx - 1
                                    HapticHelper.performFocusTick(context, latestHaptics)
                                    UiSoundEngine.play(UiSoundEffect.FOCUS_TICK, latestSounds)
                                    onConsoleFocused(folders[nextIdx].system.slug)
                                } else if (curPage > 0) {
                                    val prevPageTarget = ((curPage - 1) * pSize + curLocalRow * cols + (cols - 1))
                                        .coerceAtMost(lastIndex)
                                    HapticHelper.performFocusTick(context, latestHaptics)
                                    UiSoundEngine.play(UiSoundEffect.FOCUS_TICK, latestSounds)
                                    onConsoleFocused(folders[prevPageTarget].system.slug)
                                } else {
                                    HapticHelper.performBoundaryThud(context, latestHaptics)
                                    UiSoundEngine.play(UiSoundEffect.BOUNDARY, latestSounds)
                                }
                            }
                            GridNavEvent.MOVE_RIGHT -> {
                                if (curLocalCol < cols - 1 && curIdx < lastIndex) {
                                    val nextIdx = curIdx + 1
                                    HapticHelper.performFocusTick(context, latestHaptics)
                                    UiSoundEngine.play(UiSoundEffect.FOCUS_TICK, latestSounds)
                                    onConsoleFocused(folders[nextIdx].system.slug)
                                } else if (curPage < latestTotalPages - 1) {
                                    val nextPageTarget = ((curPage + 1) * pSize + curLocalRow * cols)
                                        .coerceAtMost(lastIndex)
                                    HapticHelper.performFocusTick(context, latestHaptics)
                                    UiSoundEngine.play(UiSoundEffect.FOCUS_TICK, latestSounds)
                                    onConsoleFocused(folders[nextPageTarget].system.slug)
                                } else {
                                    HapticHelper.performBoundaryThud(context, latestHaptics)
                                    UiSoundEngine.play(UiSoundEffect.BOUNDARY, latestSounds)
                                }
                            }
                            GridNavEvent.MOVE_UP -> {
                                if (curIdx - cols >= 0) {
                                    val nextIdx = curIdx - cols
                                    HapticHelper.performFocusTick(context, latestHaptics)
                                    UiSoundEngine.play(UiSoundEffect.FOCUS_TICK, latestSounds)
                                    onConsoleFocused(folders[nextIdx].system.slug)
                                } else if (latestTopShelfCount > 0) {
                                    HapticHelper.performFocusTick(context, latestHaptics)
                                    UiSoundEngine.play(UiSoundEffect.FOCUS_TICK, latestSounds)
                                    onFocusedTopShelfIndexChanged(0)
                                } else {
                                    HapticHelper.performBoundaryThud(context, latestHaptics)
                                    UiSoundEngine.play(UiSoundEffect.BOUNDARY, latestSounds)
                                }
                            }
                            GridNavEvent.MOVE_DOWN -> {
                                val directDown = curIdx + cols
                                val curGlobalRow = curIdx / cols
                                val lastGlobalRow = lastIndex / cols
                                if (directDown <= lastIndex) {
                                    HapticHelper.performFocusTick(context, latestHaptics)
                                    UiSoundEngine.play(UiSoundEffect.FOCUS_TICK, latestSounds)
                                    onConsoleFocused(folders[directDown].system.slug)
                                } else if (curGlobalRow < lastGlobalRow) {
                                    HapticHelper.performFocusTick(context, latestHaptics)
                                    UiSoundEngine.play(UiSoundEffect.FOCUS_TICK, latestSounds)
                                    onConsoleFocused(folders[lastIndex].system.slug)
                                } else {
                                    HapticHelper.performBoundaryThud(context, latestHaptics)
                                    UiSoundEngine.play(UiSoundEffect.BOUNDARY, latestSounds)
                                }
                            }
                            GridNavEvent.PAGE_UP -> {
                                val nextIdx = (curIdx - pSize).coerceAtLeast(0)
                                if (nextIdx == curIdx) {
                                    HapticHelper.performBoundaryThud(context, latestHaptics)
                                    UiSoundEngine.play(UiSoundEffect.BOUNDARY, latestSounds)
                                } else {
                                    HapticHelper.performFocusTick(context, latestHaptics)
                                    UiSoundEngine.play(UiSoundEffect.FOCUS_TICK, latestSounds)
                                    onConsoleFocused(folders[nextIdx].system.slug)
                                }
                            }
                            GridNavEvent.PAGE_DOWN -> {
                                val nextIdx = (curIdx + pSize).coerceAtMost(lastIndex)
                                if (nextIdx == curIdx) {
                                    HapticHelper.performBoundaryThud(context, latestHaptics)
                                    UiSoundEngine.play(UiSoundEffect.BOUNDARY, latestSounds)
                                } else {
                                    HapticHelper.performFocusTick(context, latestHaptics)
                                    UiSoundEngine.play(UiSoundEffect.FOCUS_TICK, latestSounds)
                                    onConsoleFocused(folders[nextIdx].system.slug)
                                }
                            }
                        }
                    }
                }

                val density = LocalDensity.current
                val swipeThresholdPx = with(density) { 48.dp.toPx() }
                var accumulatedDragX by remember { mutableFloatStateOf(0f) }

                val pageFolders = remember(consoleFolders, currentPage, pageSize) {
                    consoleFolders.drop(currentPage * pageSize).take(pageSize)
                }

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 8.dp, vertical = 6.dp)
                        .let { base ->
                            if (totalPages > 1) {
                                base.pointerInput(totalPages, currentPage, pageSize, consoleFolders.size) {
                                    detectHorizontalDragGestures(
                                        onDragStart = { accumulatedDragX = 0f },
                                        onDragEnd = {
                                            if (accumulatedDragX <= -swipeThresholdPx && currentPage < totalPages - 1) {
                                                val target = ((currentPage + 1) * pageSize).coerceAtMost(consoleFolders.lastIndex)
                                                onConsoleFocused(consoleFolders[target].system.slug)
                                            } else if (accumulatedDragX >= swipeThresholdPx && currentPage > 0) {
                                                val target = ((currentPage - 1) * pageSize).coerceAtLeast(0)
                                                onConsoleFocused(consoleFolders[target].system.slug)
                                            }
                                            accumulatedDragX = 0f
                                        },
                                        onHorizontalDrag = { _, dragAmount ->
                                            accumulatedDragX += dragAmount
                                        }
                                    )
                                }
                            } else {
                                base
                            }
                        },
                    verticalArrangement = Arrangement.spacedBy(spec.spacing)
                ) {
                    for (rowIdx in 0 until spec.rows) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(spec.spacing)
                        ) {
                            for (colIdx in 0 until spec.columns) {
                                val slotIndex = rowIdx * spec.columns + colIdx
                                val folder = pageFolders.getOrNull(slotIndex)
                                if (folder != null) {
                                    ConsoleFolderCard(
                                        item = folder,
                                        isHighlighted = focusedTopShelfIndex == null &&
                                            highlightedConsoleSlug == folder.system.slug,
                                        hapticsEnabled = hapticsEnabled,
                                        uiSoundsEnabled = uiSoundsEnabled,
                                        cardHeight = spec.cardHeight,
                                        onFocused = {
                                            if (focusedTopShelfIndex != null) {
                                                onFocusedTopShelfIndexChanged(null)
                                            }
                                            onConsoleFocused(folder.system.slug)
                                        },
                                        onClick = {
                                            if (focusedTopShelfIndex != null) {
                                                onFocusedTopShelfIndexChanged(null)
                                            }
                                            onOpenConsole(folder.system.slug)
                                        },
                                        modifier = Modifier.weight(1f)
                                    )
                                } else {
                                    Spacer(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(spec.cardHeight)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun handleTopShelfNavEvent(
    event: GridNavEvent,
    currentShelfIdx: Int,
    shelfCount: Int,
    context: android.content.Context,
    haptics: Boolean,
    sounds: Boolean,
    onFocusedTopShelfIndexChanged: (Int?) -> Unit,
    onActivateTopShelfItem: (Int) -> Unit
) {
    if (shelfCount <= 0) {
        onFocusedTopShelfIndexChanged(null)
        return
    }
    val safeIdx = currentShelfIdx.coerceIn(0, shelfCount - 1)
    when (event) {
        GridNavEvent.MOVE_LEFT -> {
            if (safeIdx > 0) {
                HapticHelper.performFocusTick(context, haptics)
                UiSoundEngine.play(UiSoundEffect.FOCUS_TICK, sounds)
                onFocusedTopShelfIndexChanged(safeIdx - 1)
            } else {
                HapticHelper.performBoundaryThud(context, haptics)
                UiSoundEngine.play(UiSoundEffect.BOUNDARY, sounds)
            }
        }
        GridNavEvent.MOVE_RIGHT -> {
            if (safeIdx < shelfCount - 1) {
                HapticHelper.performFocusTick(context, haptics)
                UiSoundEngine.play(UiSoundEffect.FOCUS_TICK, sounds)
                onFocusedTopShelfIndexChanged(safeIdx + 1)
            } else {
                HapticHelper.performBoundaryThud(context, haptics)
                UiSoundEngine.play(UiSoundEffect.BOUNDARY, sounds)
            }
        }
        GridNavEvent.CONFIRM -> {
            HapticHelper.performConfirmClick(context, haptics)
            UiSoundEngine.play(UiSoundEffect.CONFIRM, sounds)
            onActivateTopShelfItem(safeIdx)
        }
        GridNavEvent.MOVE_DOWN,
        GridNavEvent.PAGE_DOWN -> {
            HapticHelper.performFocusTick(context, haptics)
            UiSoundEngine.play(UiSoundEffect.FOCUS_TICK, sounds)
            onFocusedTopShelfIndexChanged(null)
        }
        GridNavEvent.MOVE_UP,
        GridNavEvent.PAGE_UP -> {
            HapticHelper.performBoundaryThud(context, haptics)
            UiSoundEngine.play(UiSoundEffect.BOUNDARY, sounds)
        }
    }
}

/**
 * Keeps the focused grid row comfortably framed with 1 row lookahead margin above/below.
 */
internal suspend fun scrollGridWithLookahead(
    gridState: LazyGridState,
    targetFlatIndex: Int,
    columns: Int,
    movingDown: Boolean
) {
    val layoutInfo = gridState.layoutInfo
    val visible = layoutInfo.visibleItemsInfo
    if (visible.isEmpty()) {
        gridState.animateScrollToItem(targetFlatIndex.coerceAtLeast(0))
        return
    }
    val targetInfo = visible.firstOrNull { it.index == targetFlatIndex }
    val viewportStart = layoutInfo.viewportStartOffset
    val viewportEnd = layoutInfo.viewportEndOffset
    val isFullyVisible = targetInfo != null &&
        targetInfo.offset.y >= viewportStart &&
        (targetInfo.offset.y + targetInfo.size.height) <= viewportEnd
    if (isFullyVisible) return

    val firstVisible = visible.first().index
    val cols = columns.coerceAtLeast(1)
    val rowStart = (targetFlatIndex / cols) * cols
    if (movingDown) {
        val desiredTop = (firstVisible + cols).coerceAtMost(rowStart)
        gridState.animateScrollToItem(desiredTop.coerceAtLeast(0))
    } else {
        gridState.animateScrollToItem(rowStart.coerceAtLeast(0))
    }
}

@Composable
private fun PendingLibraryChangeBanner(
    prompt: PendingLibraryChangePrompt,
    onScanNow: () -> Unit,
    onInstallApk: (String) -> Unit,
    onDismiss: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = com.example.ui.components.KoreConsoleTokens.GlassTop.copy(alpha = 0.86f),
        border = BorderStroke(1.dp, com.example.ui.theme.LocalKoreOsTheme.current.accent.copy(alpha = 0.45f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("pending_library_change_banner")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Default.NewReleases,
                contentDescription = null,
                tint = com.example.ui.theme.LocalKoreOsTheme.current.accent,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = when (prompt) {
                    is PendingLibraryChangePrompt.NewRomsDetected -> "New ROM files detected in your library folders."
                    is PendingLibraryChangePrompt.NewUpdateApkDetected -> "Update APK ready: ${prompt.apkFileName}"
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            com.example.ui.components.KoreConsolePill(
                label = when (prompt) {
                    is PendingLibraryChangePrompt.NewRomsDetected -> "Scan Now"
                    is PendingLibraryChangePrompt.NewUpdateApkDetected -> "Install"
                },
                selected = true,
                height = 30.dp,
                onClick = {
                    when (prompt) {
                        is PendingLibraryChangePrompt.NewRomsDetected -> onScanNow()
                        is PendingLibraryChangePrompt.NewUpdateApkDetected -> onInstallApk(prompt.apkFilePath)
                    }
                }
            )
            com.example.ui.components.KoreConsoleIconPill(
                icon = Icons.Default.Close,
                contentDescription = "Dismiss prompt",
                size = 28.dp,
                iconSize = 15.dp,
                onClick = onDismiss
            )
        }
    }
}

@Composable
private fun SingleScreenConsoleToolbar(
    totalIndexedGames: Int,
    searchQuery: String,
    isSearchExpanded: Boolean,
    onToggleSearchExpanded: () -> Unit,
    onCloseSearch: () -> Unit,
    voiceSearchState: VoiceSearchState,
    scrapeProgress: ScrapeProgress,
    useCompactToolbar: Boolean,
    searchFocusRequester: FocusRequester,
    onSearchQueryChanged: (String) -> Unit,
    onVoiceSearchClick: () -> Unit,
    onScanFolders: () -> Unit,
    onScrapeAll: () -> Unit,
    onCancelScrape: () -> Unit,
    onSetTextEditing: (Boolean) -> Unit = {}
) {
    val isListening = voiceSearchState is VoiceSearchState.Listening
    val osAccent = com.example.ui.theme.LocalKoreOsTheme.current.accent
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = com.example.ui.components.KoreConsoleTokens.GlassTop.copy(alpha = 0.72f),
            border = BorderStroke(1.dp, androidx.compose.ui.graphics.Color.White.copy(alpha = 0.10f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 38.dp)
                    .padding(horizontal = 10.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Library",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (totalIndexedGames > 0) {
                        Text(
                            text = "$totalIndexedGames games",
                            style = MaterialTheme.typography.labelSmall,
                            color = osAccent.copy(alpha = 0.90f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    KoreCompactSearchToggleButton(
                        isExpanded = isSearchExpanded,
                        hasActiveQuery = searchQuery.isNotBlank(),
                        onToggle = onToggleSearchExpanded,
                        testTag = "local_search_toggle_button",
                        contentDescription = stringResource(R.string.search_games_hint),
                        accentColor = osAccent
                    )

                    if (useCompactToolbar) {
                        com.example.ui.components.KoreConsoleIconPill(
                            icon = Icons.Default.Refresh,
                            contentDescription = stringResource(R.string.local_scan_library),
                            onClick = onScanFolders,
                            size = 32.dp,
                            iconSize = 16.dp,
                            accentColor = osAccent,
                            modifier = Modifier.testTag("scan_folders_button")
                        )
                        if (scrapeProgress.isScraping) {
                            com.example.ui.components.KoreConsoleIconPill(
                                icon = Icons.Default.Close,
                                contentDescription = "Cancel Scrape",
                                onClick = onCancelScrape,
                                size = 32.dp,
                                iconSize = 16.dp,
                                tint = MaterialTheme.colorScheme.error,
                                accentColor = MaterialTheme.colorScheme.error,
                                modifier = Modifier.testTag("cancel_scrape_button")
                            )
                        } else {
                            com.example.ui.components.KoreConsoleIconPill(
                                icon = Icons.Default.ImageSearch,
                                contentDescription = stringResource(R.string.local_scrape_art),
                                onClick = onScrapeAll,
                                size = 32.dp,
                                iconSize = 16.dp,
                                accentColor = osAccent,
                                modifier = Modifier.testTag("scrape_all_button")
                            )
                        }
                    } else {
                        com.example.ui.components.KoreConsolePill(
                            label = stringResource(R.string.local_scan_library),
                            icon = Icons.Default.Refresh,
                            selected = true,
                            accentColor = osAccent,
                            height = 30.dp,
                            onClick = onScanFolders,
                            modifier = Modifier.testTag("scan_folders_button")
                        )

                        if (scrapeProgress.isScraping) {
                            com.example.ui.components.KoreConsolePill(
                                label = "Cancel",
                                icon = Icons.Default.Close,
                                accentColor = MaterialTheme.colorScheme.error,
                                contentColor = MaterialTheme.colorScheme.error,
                                height = 30.dp,
                                onClick = onCancelScrape,
                                modifier = Modifier.testTag("cancel_scrape_button")
                            )
                        } else {
                            com.example.ui.components.KoreConsolePill(
                                label = stringResource(R.string.local_scrape_art),
                                icon = Icons.Default.ImageSearch,
                                accentColor = osAccent,
                                height = 30.dp,
                                onClick = onScrapeAll,
                                modifier = Modifier.testTag("scrape_all_button")
                            )
                        }
                    }
                }
            }
        }

        KoreExpandableSearchField(
            isExpanded = isSearchExpanded,
            query = searchQuery,
            placeholder = if (isListening) {
                stringResource(R.string.voice_search_listening)
            } else {
                stringResource(R.string.search_games_hint)
            },
            onQueryChange = onSearchQueryChanged,
            onClose = onCloseSearch,
            focusRequester = searchFocusRequester,
            inputTestTag = "local_search_input",
            onTextEditingChanged = onSetTextEditing,
            showVoiceButton = true,
            isVoiceListening = isListening,
            onVoiceSearchClick = onVoiceSearchClick,
            voiceButtonTestTag = "local_voice_search_button"
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun OnboardingHeroCard(
    hasAllFilesAccess: Boolean,
    heroHeight: Dp,
    onRequestAllFilesAccess: () -> Unit,
    onGenerateFolders: () -> Unit,
    onCurateAndroidApps: () -> Unit,
    onOpenSettings: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = com.example.ui.components.KoreConsoleTokens.GlassTop.copy(alpha = 0.80f),
        border = BorderStroke(1.dp, androidx.compose.ui.graphics.Color.White.copy(alpha = 0.12f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(heroHeight)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_koreds_hero_1797822169901),
                    contentDescription = "KoreDS Dual-Screen Illustration",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(AmoledBlack.copy(alpha = 0.15f), AmoledBlack.copy(alpha = 0.92f))
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(16.dp)
                ) {
                    Text(
                        text = stringResource(R.string.app_subtitle),
                        style = MaterialTheme.typography.labelMedium,
                        color = com.example.ui.theme.LocalKoreOsTheme.current.accent
                    )
                    Text(
                        text = stringResource(R.string.local_empty_title),
                        style = MaterialTheme.typography.headlineMedium
                    )
                }
            }

            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = stringResource(R.string.local_empty_body),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (!hasAllFilesAccess) {
                        com.example.feature.settings.SettingsActionButton(
                            label = stringResource(R.string.local_grant_storage),
                            icon = Icons.Default.FolderOpen,
                            style = com.example.feature.settings.SettingsActionButtonStyle.PRIMARY,
                            onClick = onRequestAllFilesAccess,
                            modifier = Modifier.testTag("grant_storage_button")
                        )
                    }

                    com.example.feature.settings.SettingsActionButton(
                        label = stringResource(R.string.local_create_folder_structure),
                        icon = Icons.Default.CreateNewFolder,
                        style = com.example.feature.settings.SettingsActionButtonStyle.SECONDARY,
                        onClick = onGenerateFolders,
                        modifier = Modifier.testTag("generate_slugs_button")
                    )

                    com.example.feature.settings.SettingsActionButton(
                        label = stringResource(R.string.local_add_android_games),
                        icon = Icons.Default.Android,
                        style = com.example.feature.settings.SettingsActionButtonStyle.SECONDARY,
                        onClick = onCurateAndroidApps,
                        modifier = Modifier.testTag("hero_curate_android_button")
                    )

                    com.example.ui.components.KoreConsolePill(
                        label = stringResource(R.string.local_configure_folder),
                        height = 40.dp,
                        onClick = onOpenSettings
                    )
                }
            }
        }
    }
}
