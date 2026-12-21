package com.example.feature.library

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Android
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CollectionsBookmark
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.ImageSearch
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.NewReleases
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.data.local.CollectionEntity
import com.example.data.local.GameEntity
import com.example.data.remote.ScrapeProgress
import com.example.feature.shell.GridNavEvent
import com.example.model.ConsoleCatalog
import com.example.system.PlaytimeTracker
import com.example.system.VoiceSearchState
import com.example.ui.adaptive.KoreAdaptiveLayout
import com.example.ui.components.ConsoleFolderCard
import com.example.ui.components.GamePosterCard
import com.example.ui.theme.AmoledBlack
import com.example.ui.theme.CloudEmerald
import com.example.ui.theme.HardcoreGold
import com.example.ui.theme.ObsidianDeck
import com.example.ui.theme.consoleAccentColor
import com.example.util.HapticHelper
import com.example.util.UiSoundEffect
import com.example.util.UiSoundEngine
import kotlinx.coroutines.flow.SharedFlow

/**
 * Top-level Console Folder grid for Local Library.
 * Features index-locked D-pad navigation with 1-row lookahead framing & edge boundary thuds,
 * Favorites/Custom Collection shelves, Show Empty toggle, Single-Screen Continue Playing strip,
 * Global Home Search across all consoles, Surprise Me, and startup new-ROM/APK prompt banners.
 */
@Composable
internal fun ConsoleFolderGrid(
    consoleFolders: List<ConsoleFolderItem>,
    hiddenEmptyConsoleCount: Int,
    hideEmptyConsoles: Boolean,
    totalIndexedGames: Int,
    favoritesCount: Int,
    recentGames: List<GameEntity>,
    globalSearchGames: List<GameEntity>,
    collections: List<CollectionEntity>,
    activeShelf: LibraryShelf,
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
    onSelectShelf: (LibraryShelf) -> Unit,
    onOpenCollectionsManager: () -> Unit,
    onToggleHideEmptyConsoles: () -> Unit,
    onSurpriseMe: () -> Unit,
    onGameFocused: (GameEntity) -> Unit,
    onLaunchGame: (GameEntity) -> Unit,
    onDismissPendingPrompt: () -> Unit,
    onInstallDetectedApk: (String) -> Unit
) {
    val context = LocalContext.current
    val searchFocusRequester = remember { FocusRequester() }
    val gridState = rememberLazyGridState()

    val latestFolders by rememberUpdatedState(consoleFolders)
    val latestHighlightedSlug by rememberUpdatedState(highlightedConsoleSlug)
    val latestHaptics by rememberUpdatedState(hapticsEnabled)
    val latestSounds by rememberUpdatedState(uiSoundsEnabled)

    // Auto-focus first or remembered console card whenever folders list mounts/changes
    LaunchedEffect(consoleFolders) {
        if (consoleFolders.isNotEmpty() && consoleFolders.none { it.system.slug == highlightedConsoleSlug }) {
            onConsoleFocused(consoleFolders.first().system.slug)
        }
    }

    // Select/View button -> focus search box (or trigger Voice Search in Dual-Screen mode)
    LaunchedEffect(focusSearchRequestTick) {
        if (focusSearchRequestTick > 0) {
            if (!isDualCompanionVisible) {
                runCatching { searchFocusRequester.requestFocus() }
            } else {
                onVoiceSearchClick()
            }
        }
    }

    // Start/Menu button -> Surprise Me when games exist, or All Apps/Collections quick action
    LaunchedEffect(quickActionBarRequestTick) {
        if (quickActionBarRequestTick > 0) {
            if (totalIndexedGames > 0) {
                onSurpriseMe()
            } else {
                onOpenCollectionsManager()
            }
        }
    }

    Spacer(modifier = Modifier.height(if (adaptiveLayout.isCompactHeight) 6.dp else 10.dp))

    // One-time startup/resume detection banner (New ROMs or Update APK)
    if (pendingChangePrompt != null) {
        PendingLibraryChangeBanner(
            prompt = pendingChangePrompt,
            onScanNow = onScanFolders,
            onInstallApk = onInstallDetectedApk,
            onDismiss = onDismissPendingPrompt
        )
        Spacer(modifier = Modifier.height(8.dp))
    }

    if (!isDualCompanionVisible) {
        SingleScreenConsoleToolbar(
            searchQuery = searchQuery,
            voiceSearchState = voiceSearchState,
            scrapeProgress = scrapeProgress,
            useCompactToolbar = adaptiveLayout.useCompactLocalToolbar,
            searchFocusRequester = searchFocusRequester,
            onSearchQueryChanged = onSearchQueryChanged,
            onVoiceSearchClick = onVoiceSearchClick,
            onScanFolders = onScanFolders,
            onScrapeAll = onScrapeAll,
            onCancelScrape = onCancelScrape
        )
        Spacer(modifier = Modifier.height(6.dp))
    }

    // Compact Shelves + Show Empty + Surprise Me strip
    LibraryShelvesStrip(
        activeShelf = activeShelf,
        favoritesCount = favoritesCount,
        collections = collections,
        hiddenEmptyConsoleCount = hiddenEmptyConsoleCount,
        hideEmptyConsoles = hideEmptyConsoles,
        hasAnyGames = totalIndexedGames > 0,
        onSelectShelf = onSelectShelf,
        onOpenCollectionsManager = onOpenCollectionsManager,
        onToggleHideEmptyConsoles = onToggleHideEmptyConsoles,
        onSurpriseMe = onSurpriseMe
    )
    Spacer(modifier = Modifier.height(6.dp))

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val columns = maxOf(1, (maxWidth / adaptiveLayout.consoleMinCellWidth).toInt())
        val latestColumns by rememberUpdatedState(columns)

        val showOnboardingHeader = totalIndexedGames == 0 && !isDualCompanionVisible
        val showContinueStrip = !isDualCompanionVisible && recentGames.isNotEmpty() && searchQuery.isBlank()
        val showGlobalGamesSection = searchQuery.isNotBlank() && globalSearchGames.isNotEmpty()
        val showConsolesTitleRow = totalIndexedGames > 0 && !isDualCompanionVisible

        val headerItemOffset = remember(
            showOnboardingHeader,
            showContinueStrip,
            showGlobalGamesSection,
            globalSearchGames.size,
            showConsolesTitleRow
        ) {
            var count = 0
            if (showOnboardingHeader) count++
            if (showContinueStrip) count++
            if (showGlobalGamesSection) count += 1 + globalSearchGames.size
            if (showConsolesTitleRow) count++
            count
        }
        val latestHeaderOffset by rememberUpdatedState(headerItemOffset)

        // Index-locked D-pad navigation with 1-row lookahead framing & hard-stop row edges
        LaunchedEffect(gridNavEvents) {
            gridNavEvents.collect { event ->
                val folders = latestFolders
                if (folders.isEmpty()) return@collect
                val cols = latestColumns.coerceAtLeast(1)
                val currentIndex = folders.indexOfFirst { it.system.slug == latestHighlightedSlug }
                    .let { if (it < 0) 0 else it }
                val row = currentIndex / cols
                val col = currentIndex % cols
                val lastIndex = folders.lastIndex
                val totalRows = (folders.size + cols - 1) / cols

                when (event) {
                    GridNavEvent.CONFIRM -> {
                        onOpenConsole(folders[currentIndex].system.slug)
                    }
                    GridNavEvent.MOVE_LEFT -> {
                        if (col == 0) {
                            HapticHelper.performBoundaryThud(context, latestHaptics)
                            UiSoundEngine.play(UiSoundEffect.BOUNDARY, latestSounds)
                        } else {
                            val nextIdx = currentIndex - 1
                            HapticHelper.performFocusTick(context, latestHaptics)
                            UiSoundEngine.play(UiSoundEffect.FOCUS_TICK, latestSounds)
                            onConsoleFocused(folders[nextIdx].system.slug)
                            scrollGridWithLookahead(gridState, nextIdx + latestHeaderOffset, cols, movingDown = false)
                        }
                    }
                    GridNavEvent.MOVE_RIGHT -> {
                        if (col == cols - 1 || currentIndex == lastIndex) {
                            HapticHelper.performBoundaryThud(context, latestHaptics)
                            UiSoundEngine.play(UiSoundEffect.BOUNDARY, latestSounds)
                        } else {
                            val nextIdx = currentIndex + 1
                            HapticHelper.performFocusTick(context, latestHaptics)
                            UiSoundEngine.play(UiSoundEffect.FOCUS_TICK, latestSounds)
                            onConsoleFocused(folders[nextIdx].system.slug)
                            scrollGridWithLookahead(gridState, nextIdx + latestHeaderOffset, cols, movingDown = true)
                        }
                    }
                    GridNavEvent.MOVE_UP -> {
                        if (row == 0) {
                            HapticHelper.performBoundaryThud(context, latestHaptics)
                            UiSoundEngine.play(UiSoundEffect.BOUNDARY, latestSounds)
                        } else {
                            val nextIdx = (currentIndex - cols).coerceAtLeast(0)
                            HapticHelper.performFocusTick(context, latestHaptics)
                            UiSoundEngine.play(UiSoundEffect.FOCUS_TICK, latestSounds)
                            onConsoleFocused(folders[nextIdx].system.slug)
                            scrollGridWithLookahead(gridState, nextIdx + latestHeaderOffset, cols, movingDown = false)
                        }
                    }
                    GridNavEvent.MOVE_DOWN -> {
                        if (row >= totalRows - 1) {
                            HapticHelper.performBoundaryThud(context, latestHaptics)
                            UiSoundEngine.play(UiSoundEffect.BOUNDARY, latestSounds)
                        } else {
                            val nextIdx = (currentIndex + cols).coerceAtMost(lastIndex)
                            HapticHelper.performFocusTick(context, latestHaptics)
                            UiSoundEngine.play(UiSoundEffect.FOCUS_TICK, latestSounds)
                            onConsoleFocused(folders[nextIdx].system.slug)
                            scrollGridWithLookahead(gridState, nextIdx + latestHeaderOffset, cols, movingDown = true)
                        }
                    }
                    GridNavEvent.PAGE_UP -> {
                        val nextIdx = (currentIndex - cols * 3).coerceAtLeast(0)
                        if (nextIdx == currentIndex) {
                            HapticHelper.performBoundaryThud(context, latestHaptics)
                        } else {
                            HapticHelper.performFocusTick(context, latestHaptics)
                            onConsoleFocused(folders[nextIdx].system.slug)
                            scrollGridWithLookahead(gridState, nextIdx + latestHeaderOffset, cols, movingDown = false)
                        }
                    }
                    GridNavEvent.PAGE_DOWN -> {
                        val nextIdx = (currentIndex + cols * 3).coerceAtMost(lastIndex)
                        if (nextIdx == currentIndex) {
                            HapticHelper.performBoundaryThud(context, latestHaptics)
                        } else {
                            HapticHelper.performFocusTick(context, latestHaptics)
                            onConsoleFocused(folders[nextIdx].system.slug)
                            scrollGridWithLookahead(gridState, nextIdx + latestHeaderOffset, cols, movingDown = true)
                        }
                    }
                }
            }
        }

        LazyVerticalGrid(
            state = gridState,
            columns = GridCells.Fixed(columns),
            verticalArrangement = Arrangement.spacedBy(adaptiveLayout.gridSpacing),
            horizontalArrangement = Arrangement.spacedBy(adaptiveLayout.gridSpacing),
            contentPadding = PaddingValues(bottom = 20.dp),
            modifier = Modifier
                .fillMaxSize()
                .testTag("console_folders_grid")
        ) {
            if (showOnboardingHeader) {
                item(span = { GridItemSpan(maxLineSpan) }) {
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

            // Single-Screen Continue Playing Quick-Resume Strip
            if (showContinueStrip) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    ContinuePlayingStrip(
                        recentGames = recentGames,
                        onLaunchGame = onLaunchGame
                    )
                }
            }

            // Global Home Search across ALL consoles
            if (showGlobalGamesSection) {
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

            if (showConsolesTitleRow) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${stringResource(R.string.local_consoles_header)} • $totalIndexedGames Titles",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(
                            onClick = onOpenAndroidPicker,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("curate_android_button")
                        ) {
                            Icon(Icons.Default.Android, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.local_add_android_games),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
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

/**
 * Keeps the focused grid row comfortably framed with 1 row lookahead margin above/below.
 */
internal suspend fun scrollGridWithLookahead(
    gridState: LazyGridState,
    targetFlatIndex: Int,
    columns: Int,
    movingDown: Boolean
) {
    val visible = gridState.layoutInfo.visibleItemsInfo
    if (visible.isEmpty()) {
        gridState.animateScrollToItem(targetFlatIndex.coerceAtLeast(0))
        return
    }
    val firstVisible = visible.first().index
    val lastVisible = visible.last().index
    val margin = columns.coerceAtLeast(1)
    if (movingDown && targetFlatIndex >= lastVisible - margin) {
        val desiredTop = (firstVisible + columns).coerceAtMost(targetFlatIndex)
        gridState.animateScrollToItem(desiredTop.coerceAtLeast(0))
    } else if (!movingDown && targetFlatIndex <= firstVisible + margin) {
        val desiredTop = (targetFlatIndex - columns).coerceAtLeast(0)
        gridState.animateScrollToItem(desiredTop)
    } else if (targetFlatIndex < firstVisible || targetFlatIndex > lastVisible) {
        gridState.animateScrollToItem((targetFlatIndex - columns).coerceAtLeast(0))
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
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("pending_library_change_banner")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Default.NewReleases,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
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
            FilledTonalButton(
                onClick = {
                    when (prompt) {
                        is PendingLibraryChangePrompt.NewRomsDetected -> onScanNow()
                        is PendingLibraryChangePrompt.NewUpdateApkDetected -> onInstallApk(prompt.apkFilePath)
                    }
                },
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text(
                    text = when (prompt) {
                        is PendingLibraryChangePrompt.NewRomsDetected -> "Scan Now"
                        is PendingLibraryChangePrompt.NewUpdateApkDetected -> "Install"
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(onClick = onDismiss) {
                Icon(Icons.Default.Close, contentDescription = "Dismiss prompt", modifier = Modifier.size(18.dp))
            }
        }
    }
}

@Composable
private fun LibraryShelvesStrip(
    activeShelf: LibraryShelf,
    favoritesCount: Int,
    collections: List<CollectionEntity>,
    hiddenEmptyConsoleCount: Int,
    hideEmptyConsoles: Boolean,
    hasAnyGames: Boolean,
    onSelectShelf: (LibraryShelf) -> Unit,
    onOpenCollectionsManager: () -> Unit,
    onToggleHideEmptyConsoles: () -> Unit,
    onSurpriseMe: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .testTag("library_shelves_strip"),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        FilterChip(
            selected = activeShelf == LibraryShelf.AllConsoles,
            onClick = { onSelectShelf(LibraryShelf.AllConsoles) },
            label = { Text("Consoles") },
            modifier = Modifier
                .heightIn(min = 48.dp)
                .testTag("shelf_all_consoles_chip")
        )
        FilterChip(
            selected = activeShelf == LibraryShelf.Favorites,
            onClick = { onSelectShelf(LibraryShelf.Favorites) },
            leadingIcon = {
                Icon(
                    Icons.Default.Star,
                    contentDescription = null,
                    tint = HardcoreGold,
                    modifier = Modifier.size(16.dp)
                )
            },
            label = { Text("Favorites ($favoritesCount)") },
            modifier = Modifier
                .heightIn(min = 48.dp)
                .testTag("shelf_favorites_chip")
        )
        collections.forEach { coll ->
            FilterChip(
                selected = activeShelf == LibraryShelf.CustomCollection(coll.id),
                onClick = { onSelectShelf(LibraryShelf.CustomCollection(coll.id)) },
                label = { Text(coll.name) },
                modifier = Modifier.heightIn(min = 48.dp)
            )
        }
        FilterChip(
            selected = false,
            onClick = onOpenCollectionsManager,
            leadingIcon = {
                Icon(Icons.Default.CollectionsBookmark, contentDescription = null, modifier = Modifier.size(16.dp))
            },
            label = { Text("Collections") },
            modifier = Modifier
                .heightIn(min = 48.dp)
                .testTag("manage_collections_chip")
        )
        if (hasAnyGames && (hiddenEmptyConsoleCount > 0 || !hideEmptyConsoles)) {
            FilterChip(
                selected = !hideEmptyConsoles,
                onClick = onToggleHideEmptyConsoles,
                leadingIcon = {
                    Icon(
                        imageVector = if (hideEmptyConsoles) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                },
                label = {
                    Text(
                        if (hideEmptyConsoles) "Show Empty ($hiddenEmptyConsoleCount)"
                        else "Hide Empty"
                    )
                },
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("toggle_empty_consoles_chip")
            )
        }
        if (hasAnyGames) {
            FilterChip(
                selected = false,
                onClick = onSurpriseMe,
                leadingIcon = {
                    Icon(
                        Icons.Default.Casino,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                },
                label = { Text("Surprise Me") },
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("surprise_me_chip")
            )
        }
    }
}

@Composable
private fun ContinuePlayingStrip(
    recentGames: List<GameEntity>,
    onLaunchGame: (GameEntity) -> Unit
) {
    val context = LocalContext.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("single_screen_continue_playing_strip"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = "Continue Playing",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary
        )
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(recentGames.take(6), key = { "recent_${it.id}" }) { game ->
                val sys = ConsoleCatalog.getBySlug(game.consoleSlug)
                val accent = consoleAccentColor(sys?.accentColorHex ?: 0xFF00E5FF)
                val cover = game.boxartUrl ?: game.titleScreenUrl
                val coverReq = remember(cover) {
                    cover?.let {
                        ImageRequest.Builder(context)
                            .data(it)
                            .size(200, 260)
                            .crossfade(100)
                            .build()
                    }
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .width(224.dp)
                        .heightIn(min = 78.dp)
                        .clickable { onLaunchGame(game) }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = ObsidianDeck,
                            modifier = Modifier
                                .height(60.dp)
                                .aspectRatio(0.8f)
                        ) {
                            if (coverReq != null) {
                                AsyncImage(
                                    model = coverReq,
                                    contentDescription = game.displayTitle,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                                    Icon(Icons.Default.PlayArrow, contentDescription = null, tint = accent)
                                }
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = game.displayTitle,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onBackground,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            val pt = PlaytimeTracker.formatPlayTime(game.totalPlayTimeMs).ifBlank { "${game.launchCount}x" }
                            Text(
                                text = "${sys?.shortBadge ?: game.consoleSlug.uppercase()} • $pt",
                                style = MaterialTheme.typography.labelSmall,
                                color = CloudEmerald,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Icon(
                            imageVector = Icons.Default.PlayArrow,
                            contentDescription = "Resume ${game.displayTitle}",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SingleScreenConsoleToolbar(
    searchQuery: String,
    voiceSearchState: VoiceSearchState,
    scrapeProgress: ScrapeProgress,
    useCompactToolbar: Boolean,
    searchFocusRequester: FocusRequester,
    onSearchQueryChanged: (String) -> Unit,
    onVoiceSearchClick: () -> Unit,
    onScanFolders: () -> Unit,
    onScrapeAll: () -> Unit,
    onCancelScrape: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        val isListening = voiceSearchState is VoiceSearchState.Listening
        OutlinedTextField(
            value = searchQuery,
            onValueChange = onSearchQueryChanged,
            placeholder = {
                Text(
                    text = if (isListening) {
                        stringResource(R.string.voice_search_listening)
                    } else {
                        stringResource(R.string.search_games_hint)
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            trailingIcon = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (searchQuery.isNotBlank()) {
                        IconButton(onClick = { onSearchQueryChanged("") }) {
                            Icon(Icons.Default.Close, contentDescription = "Clear search", modifier = Modifier.size(18.dp))
                        }
                    }
                    IconButton(
                        onClick = onVoiceSearchClick,
                        modifier = Modifier.testTag("local_voice_search_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Mic,
                            contentDescription = stringResource(R.string.voice_search_cd),
                            tint = if (isListening) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                    }
                }
            },
            singleLine = true,
            shape = MaterialTheme.shapes.medium,
            modifier = Modifier
                .weight(1f)
                .focusRequester(searchFocusRequester)
                .testTag("local_search_input")
        )

        if (useCompactToolbar) {
            FilledTonalIconButton(
                onClick = onScanFolders,
                modifier = Modifier.testTag("scan_folders_button")
            ) {
                Icon(
                    imageVector = Icons.Default.Refresh,
                    contentDescription = stringResource(R.string.local_scan_library),
                    modifier = Modifier.size(20.dp)
                )
            }
            if (scrapeProgress.isScraping) {
                OutlinedIconButton(
                    onClick = onCancelScrape,
                    modifier = Modifier.testTag("cancel_scrape_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Cancel Scrape",
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(20.dp)
                    )
                }
            } else {
                OutlinedIconButton(
                    onClick = onScrapeAll,
                    modifier = Modifier.testTag("scrape_all_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.ImageSearch,
                        contentDescription = stringResource(R.string.local_scrape_art),
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        } else {
            FilledTonalButton(
                onClick = onScanFolders,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("scan_folders_button"),
                contentPadding = PaddingValues(horizontal = 14.dp)
            ) {
                Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(stringResource(R.string.local_scan_library), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }

            if (scrapeProgress.isScraping) {
                OutlinedButton(
                    onClick = onCancelScrape,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("cancel_scrape_button"),
                    contentPadding = PaddingValues(horizontal = 14.dp)
                ) {
                    Icon(Icons.Default.Close, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Cancel", maxLines = 1)
                }
            } else {
                OutlinedButton(
                    onClick = onScrapeAll,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("scrape_all_button"),
                    contentPadding = PaddingValues(horizontal = 14.dp)
                ) {
                    Icon(Icons.Default.ImageSearch, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.local_scrape_art), maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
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
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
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
                        color = MaterialTheme.colorScheme.primary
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
                        Button(
                            onClick = onRequestAllFilesAccess,
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("grant_storage_button")
                        ) {
                            Icon(Icons.Default.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(R.string.local_grant_storage))
                        }
                    }

                    FilledTonalButton(
                        onClick = onGenerateFolders,
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("generate_slugs_button")
                    ) {
                        Icon(Icons.Default.CreateNewFolder, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.local_create_folder_structure))
                    }

                    OutlinedButton(
                        onClick = onCurateAndroidApps,
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("hero_curate_android_button")
                    ) {
                        Icon(Icons.Default.Android, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.local_add_android_games))
                    }

                    TextButton(
                        onClick = onOpenSettings,
                        modifier = Modifier.height(48.dp)
                    ) {
                        Text(stringResource(R.string.local_configure_folder))
                    }
                }
            }
        }
    }
}
