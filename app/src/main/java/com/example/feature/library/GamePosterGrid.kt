package com.example.feature.library

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Android
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.ImageSearch
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.CollectionEntity
import com.example.data.local.GameEntity
import com.example.data.remote.ScrapeProgress
import com.example.feature.shell.GridNavEvent
import com.example.model.ConsoleCatalog
import com.example.system.VoiceSearchState
import com.example.ui.adaptive.KoreAdaptiveLayout
import androidx.compose.runtime.derivedStateOf
import com.example.ui.components.GamePosterCard
import com.example.ui.theme.AmoledBlack
import com.example.ui.theme.CloudEmerald
import com.example.ui.theme.HardcoreGold
import com.example.ui.theme.consoleAccentColor
import com.example.util.HapticHelper
import com.example.util.UiSoundEffect
import com.example.util.UiSoundEngine
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.SharedFlow

/**
 * Inside-console or Shelf Game Poster grid with:
 * - True ES-DE folder subtitles (e.g. `/n3ds/`, `/dreamcast/`, `/megadrive/`)
 * - Index-locked D-pad navigation with 1-row lookahead framing and boundary edge thuds
 * - Exact per-console scroll & focus position memory
 * - L2/R2 A-Z letter jump with floating neon HUD overlay
 * - Two-tap touch preview-then-launch vs instant D-pad Confirm launch
 * - Pure-art Dual-Screen posters with compact corner badges in all modes
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ColumnScope.GamePosterGrid(
    selectedConsoleSlug: String?,
    activeShelf: LibraryShelf,
    collections: List<CollectionEntity>,
    activeConsoleGames: List<GameEntity>,
    highlightedGame: GameEntity?,
    sortOrder: GameSortOrder,
    scrapeProgress: ScrapeProgress,
    hapticsEnabled: Boolean,
    uiSoundsEnabled: Boolean,
    isDualCompanionVisible: Boolean,
    adaptiveLayout: KoreAdaptiveLayout,
    voiceSearchState: VoiceSearchState,
    gridNavEvents: SharedFlow<GridNavEvent>,
    letterJumpEvents: SharedFlow<Int>,
    quickActionBarRequestTick: Int,
    getScrollMemory: (String) -> ConsoleScrollMemory?,
    saveScrollMemory: (String, Int, Int, String?) -> Unit,
    onCloseConsole: () -> Unit,
    onOpenAndroidPicker: () -> Unit,
    onPickCustomCover: () -> Unit,
    onOpenConsoleEmulatorDialog: () -> Unit,
    onVoiceSearchClick: () -> Unit,
    onScrapeConsole: () -> Unit,
    onCancelScrape: () -> Unit,
    onSurpriseMe: () -> Unit,
    onSortOrderChanged: (GameSortOrder) -> Unit,
    onScanFolders: () -> Unit,
    onGameFocused: (GameEntity) -> Unit,
    onLaunchGame: (GameEntity) -> Unit,
    onToggleFavorite: (GameEntity) -> Unit,
    onOpenQuickActions: (GameEntity) -> Unit,
    onScrapeSingleGame: (GameEntity) -> Unit,
    onPickSingleGameEmulator: (GameEntity) -> Unit,
    onCornerOverlapChanged: (bottomLeft: Boolean, bottomRight: Boolean) -> Unit = { _, _ -> }
) {
    val context = LocalContext.current
    val system = selectedConsoleSlug?.let { ConsoleCatalog.getBySlug(it) }
    val memoryKey = remember(selectedConsoleSlug, activeShelf) {
        when {
            selectedConsoleSlug != null -> "console::$selectedConsoleSlug"
            activeShelf is LibraryShelf.Favorites -> "shelf::favorites"
            activeShelf is LibraryShelf.ContinuePlaying -> "shelf::continue_playing"
            activeShelf is LibraryShelf.CustomCollection -> "shelf::${activeShelf.collectionId}"
            else -> "shelf::root"
        }
    }
    val initialMemory = remember(memoryKey) { getScrollMemory(memoryKey) }
    val gridState = rememberLazyGridState(
        initialFirstVisibleItemIndex = initialMemory?.firstVisibleItemIndex ?: 0,
        initialFirstVisibleItemScrollOffset = initialMemory?.firstVisibleItemScrollOffset ?: 0
    )

    val shelfCollection = remember(activeShelf, collections) {
        if (activeShelf is LibraryShelf.CustomCollection) {
            collections.firstOrNull { it.id == activeShelf.collectionId }
        } else {
            null
        }
    }

    val headerTitle = when {
        system != null -> system.displayName
        selectedConsoleSlug != null -> selectedConsoleSlug.uppercase()
        activeShelf is LibraryShelf.Favorites -> "Favorites"
        activeShelf is LibraryShelf.ContinuePlaying -> "Continue Playing"
        shelfCollection != null -> shelfCollection.name
        else -> "Games"
    }
    val headerSubtitle = when {
        selectedConsoleSlug != null -> {
            val esdeFolder = ConsoleCatalog.esdeFolderNameFor(selectedConsoleSlug)
            "${activeConsoleGames.size} Games • /$esdeFolder/"
        }
        activeShelf is LibraryShelf.Favorites -> "${activeConsoleGames.size} Favorited Titles"
        activeShelf is LibraryShelf.ContinuePlaying -> "${activeConsoleGames.size} Recently Played Titles"
        shelfCollection != null -> "${activeConsoleGames.size} Titles in Collection"
        else -> "${activeConsoleGames.size} Games"
    }
    val accent = when {
        system != null -> consoleAccentColor(system.accentColorHex)
        activeShelf is LibraryShelf.Favorites -> HardcoreGold
        activeShelf is LibraryShelf.ContinuePlaying -> CloudEmerald
        shelfCollection != null -> consoleAccentColor(shelfCollection.accentColorHex)
        else -> MaterialTheme.colorScheme.primary
    }

    var letterHudChar by remember { mutableStateOf<String?>(null) }
    var letterHudTick by remember { mutableIntStateOf(0) }

    LaunchedEffect(letterHudTick) {
        if (letterHudChar != null) {
            delay(900L)
            letterHudChar = null
        }
    }

    val latestGames by rememberUpdatedState(activeConsoleGames)
    val latestHighlighted by rememberUpdatedState(highlightedGame)
    val latestHaptics by rememberUpdatedState(hapticsEnabled)
    val latestSounds by rememberUpdatedState(uiSoundsEnabled)

    // Auto-focus remembered or first game whenever list enters/changes
    LaunchedEffect(memoryKey, activeConsoleGames) {
        if (activeConsoleGames.isNotEmpty() && activeConsoleGames.none { it.id == highlightedGame?.id }) {
            val remembered = initialMemory?.focusedItemId?.let { id ->
                activeConsoleGames.firstOrNull { it.id == id }
            }
            onGameFocused(remembered ?: activeConsoleGames.first())
        }
    }

    // Start/Menu button inside Game Grid opens Quick Action Sheet on focused game (or Surprise Me)
    LaunchedEffect(quickActionBarRequestTick) {
        if (quickActionBarRequestTick > 0) {
            val focused = latestHighlighted ?: latestGames.firstOrNull()
            if (focused != null) {
                onOpenQuickActions(focused)
            } else {
                onSurpriseMe()
            }
        }
    }

    // Persist exact scroll + focused game ID when leaving this console/shelf
    DisposableEffect(memoryKey) {
        onDispose {
            onCornerOverlapChanged(false, false)
            saveScrollMemory(
                memoryKey,
                gridState.firstVisibleItemIndex,
                gridState.firstVisibleItemScrollOffset,
                latestHighlighted?.id
            )
        }
    }

    Spacer(modifier = Modifier.height(8.dp))
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            IconButton(
                onClick = onCloseConsole,
                modifier = Modifier.testTag("back_to_consoles_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = stringResource(R.string.legend_back)
                )
            }
            Column {
                Text(
                    text = headerTitle,
                    style = MaterialTheme.typography.headlineMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = headerSubtitle,
                    style = MaterialTheme.typography.labelMedium,
                    color = accent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        if (!isDualCompanionVisible) {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                if (activeConsoleGames.size > 1) {
                    IconButton(
                        onClick = onSurpriseMe,
                        modifier = Modifier.testTag("console_surprise_me_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Casino,
                            contentDescription = "Surprise Me",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
                if (system?.isVirtualAndroid == true) {
                    FilledTonalButton(
                        onClick = onOpenAndroidPicker,
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Default.Android, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.local_add_android_games),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                } else if (selectedConsoleSlug != null) {
                    IconButton(
                        onClick = onPickCustomCover,
                        modifier = Modifier.testTag("custom_console_cover_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Image,
                            contentDescription = stringResource(R.string.game_custom_console_cover)
                        )
                    }
                    IconButton(
                        onClick = onOpenConsoleEmulatorDialog,
                        modifier = Modifier.testTag("console_emulator_preset_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Tune,
                            contentDescription = stringResource(R.string.game_change_emulator)
                        )
                    }
                    IconButton(
                        onClick = onVoiceSearchClick,
                        modifier = Modifier.testTag("console_voice_search_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Mic,
                            contentDescription = stringResource(R.string.voice_search_cd),
                            tint = if (voiceSearchState is VoiceSearchState.Listening) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                    }
                    if (scrapeProgress.isScraping) {
                        IconButton(
                            onClick = onCancelScrape,
                            modifier = Modifier.testTag("console_cancel_scrape_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Cancel Scrape",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    } else {
                        IconButton(
                            onClick = onScrapeConsole,
                            modifier = Modifier.testTag("scrape_console_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.ImageSearch,
                                contentDescription = stringResource(R.string.local_scrape_art)
                            )
                        }
                    }
                }
            }
        }
    }

    if (!isDualCompanionVisible) {
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.Center
        ) {
            FilterChip(
                selected = sortOrder == GameSortOrder.TITLE,
                onClick = { onSortOrderChanged(GameSortOrder.TITLE) },
                label = { Text(stringResource(R.string.sort_by_title)) },
                modifier = Modifier.heightIn(min = 48.dp)
            )
            FilterChip(
                selected = sortOrder == GameSortOrder.RECENTLY_PLAYED,
                onClick = { onSortOrderChanged(GameSortOrder.RECENTLY_PLAYED) },
                label = { Text(stringResource(R.string.sort_by_recent)) },
                modifier = Modifier.heightIn(min = 48.dp)
            )
            FilterChip(
                selected = sortOrder == GameSortOrder.MOST_PLAYED,
                onClick = { onSortOrderChanged(GameSortOrder.MOST_PLAYED) },
                label = { Text(stringResource(R.string.sort_by_most_played)) },
                modifier = Modifier.heightIn(min = 48.dp)
            )
        }
    }

    Spacer(modifier = Modifier.height(8.dp))

    if (activeConsoleGames.isEmpty()) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 24.dp),
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surfaceVariant,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = when {
                        system?.isVirtualAndroid == true -> "No native Android games added yet"
                        selectedConsoleSlug != null -> "No ${system?.displayName ?: selectedConsoleSlug} ROMs found"
                        activeShelf is LibraryShelf.Favorites -> "No favorite games yet"
                        activeShelf is LibraryShelf.ContinuePlaying -> "No recently played games yet"
                        else -> "This collection is empty"
                    },
                    style = MaterialTheme.typography.titleLarge
                )
                Text(
                    text = when {
                        system?.isVirtualAndroid == true ->
                            "Tap 'Curate Android Games' to select installed titles to showcase in KoreDS."
                        selectedConsoleSlug != null -> {
                            val esdeName = ConsoleCatalog.esdeFolderNameFor(selectedConsoleSlug)
                            "Drop ${system?.extensions?.joinToString(", ") { ".$it" }.orEmpty()} files into your /$esdeName/ folder or download them from your RomM server in Cloud Library."
                        }
                        activeShelf is LibraryShelf.Favorites ->
                            "Press Y on any highlighted game poster to toggle it as a Favorite."
                        activeShelf is LibraryShelf.ContinuePlaying ->
                            "Launch any game from your consoles and it will appear here for instant resume."
                        else ->
                            "Press X on any highlighted game poster to add it to this collection."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (system?.isVirtualAndroid == true) {
                    Button(
                        onClick = onOpenAndroidPicker,
                        modifier = Modifier.height(48.dp)
                    ) {
                        Text(stringResource(R.string.local_add_android_games))
                    }
                } else if (selectedConsoleSlug != null) {
                    FilledTonalButton(
                        onClick = onScanFolders,
                        modifier = Modifier.height(48.dp)
                    ) {
                        Text(stringResource(R.string.local_scan_library))
                    }
                }
            }
        }
    } else {
        BoxWithConstraints(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            val columns = maxOf(1, (maxWidth / adaptiveLayout.gameMinCellWidth).toInt())
            val latestColumns by rememberUpdatedState(columns)

            val cornerOverlap by remember(activeConsoleGames, highlightedGame?.id, columns) {
                derivedStateOf {
                    val focusedIdx = activeConsoleGames.indexOfFirst { it.id == highlightedGame?.id }
                    if (focusedIdx < 0) {
                        false to false
                    } else {
                        val visible = gridState.layoutInfo.visibleItemsInfo
                        val viewportHeight = gridState.layoutInfo.viewportSize.height
                        val focusedInfo = visible.firstOrNull { it.index == focusedIdx }
                        val nearBottomViewport = if (focusedInfo != null && viewportHeight > 0) {
                            (focusedInfo.offset.y + focusedInfo.size.height) >= (viewportHeight - 96)
                        } else {
                            val totalRows = (activeConsoleGames.size + columns - 1) / columns
                            (focusedIdx / columns) == (totalRows - 1)
                        }
                        val col = focusedIdx % columns
                        (nearBottomViewport && col == 0) to (nearBottomViewport && col == columns - 1)
                    }
                }
            }
            LaunchedEffect(cornerOverlap) {
                onCornerOverlapChanged(cornerOverlap.first, cornerOverlap.second)
            }

            // Index-locked D-pad & Right Stick paging navigation
            LaunchedEffect(gridNavEvents, memoryKey) {
                gridNavEvents.collect { event ->
                    val games = latestGames
                    if (games.isEmpty()) return@collect
                    val cols = latestColumns.coerceAtLeast(1)
                    val currentIndex = games.indexOfFirst { it.id == latestHighlighted?.id }
                        .let { if (it < 0) 0 else it }
                    val row = currentIndex / cols
                    val col = currentIndex % cols
                    val lastIndex = games.lastIndex
                    val totalRows = (games.size + cols - 1) / cols

                    when (event) {
                        GridNavEvent.CONFIRM -> {
                            onLaunchGame(games[currentIndex])
                        }
                        GridNavEvent.MOVE_LEFT -> {
                            if (col == 0) {
                                HapticHelper.performBoundaryThud(context, latestHaptics)
                                UiSoundEngine.play(UiSoundEffect.BOUNDARY, latestSounds)
                            } else {
                                val nextIdx = currentIndex - 1
                                HapticHelper.performFocusTick(context, latestHaptics)
                                UiSoundEngine.play(UiSoundEffect.FOCUS_TICK, latestSounds)
                                onGameFocused(games[nextIdx])
                                scrollGridWithLookahead(gridState, nextIdx, cols, movingDown = false)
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
                                onGameFocused(games[nextIdx])
                                scrollGridWithLookahead(gridState, nextIdx, cols, movingDown = true)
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
                                onGameFocused(games[nextIdx])
                                scrollGridWithLookahead(gridState, nextIdx, cols, movingDown = false)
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
                                onGameFocused(games[nextIdx])
                                scrollGridWithLookahead(gridState, nextIdx, cols, movingDown = true)
                            }
                        }
                        GridNavEvent.PAGE_UP -> {
                            val nextIdx = (currentIndex - cols * 3).coerceAtLeast(0)
                            if (nextIdx == currentIndex) {
                                HapticHelper.performBoundaryThud(context, latestHaptics)
                            } else {
                                HapticHelper.performFocusTick(context, latestHaptics)
                                onGameFocused(games[nextIdx])
                                scrollGridWithLookahead(gridState, nextIdx, cols, movingDown = false)
                            }
                        }
                        GridNavEvent.PAGE_DOWN -> {
                            val nextIdx = (currentIndex + cols * 3).coerceAtMost(lastIndex)
                            if (nextIdx == currentIndex) {
                                HapticHelper.performBoundaryThud(context, latestHaptics)
                            } else {
                                HapticHelper.performFocusTick(context, latestHaptics)
                                onGameFocused(games[nextIdx])
                                scrollGridWithLookahead(gridState, nextIdx, cols, movingDown = true)
                            }
                        }
                    }
                }
            }

            // L2 / R2 A-Z Quick Letter Jump
            LaunchedEffect(letterJumpEvents, memoryKey) {
                letterJumpEvents.collect { delta ->
                    val games = latestGames
                    if (games.isEmpty()) return@collect
                    val buckets = buildLetterJumpIndex(games)
                    if (buckets.isEmpty()) return@collect

                    val currentIndex = games.indexOfFirst { it.id == latestHighlighted?.id }
                        .let { if (it < 0) 0 else it }
                    val currentLetter = letterBucketFor(games[currentIndex].displayTitle)
                    val curBucketIdx = buckets.indexOfFirst { it.first == currentLetter }
                        .let { if (it < 0) 0 else it }
                    val nextBucketIdx = (curBucketIdx + delta).mod(buckets.size)
                    val (targetLetter, targetGameIdx) = buckets[nextBucketIdx]

                    letterHudChar = targetLetter
                    letterHudTick++
                    onGameFocused(games[targetGameIdx])
                    gridState.animateScrollToItem(targetGameIdx)
                }
            }

            LazyVerticalGrid(
                state = gridState,
                columns = GridCells.Fixed(columns),
                verticalArrangement = Arrangement.spacedBy(adaptiveLayout.gridSpacing),
                horizontalArrangement = Arrangement.spacedBy(adaptiveLayout.gridSpacing),
                contentPadding = PaddingValues(bottom = 16.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("console_games_grid")
            ) {
                items(activeConsoleGames, key = { it.id }) { game ->
                    val gameSystem = system ?: ConsoleCatalog.getBySlug(game.consoleSlug)
                    GamePosterCard(
                        game = game,
                        consoleSystem = gameSystem,
                        isHighlighted = highlightedGame?.id == game.id,
                        hapticsEnabled = hapticsEnabled,
                        uiSoundsEnabled = uiSoundsEnabled,
                        pureArtMode = isDualCompanionVisible,
                        onFocused = { onGameFocused(game) },
                        onClick = {
                            if (highlightedGame?.id == game.id) {
                                HapticHelper.performConfirmClick(context, hapticsEnabled)
                                UiSoundEngine.play(UiSoundEffect.CONFIRM, uiSoundsEnabled)
                                onLaunchGame(game)
                            } else {
                                HapticHelper.performFocusTick(context, hapticsEnabled)
                                UiSoundEngine.play(UiSoundEffect.FOCUS_TICK, uiSoundsEnabled)
                                onGameFocused(game)
                            }
                        }
                    )
                }
            }

            // Floating neon A-Z Letter Jump HUD
            androidx.compose.animation.AnimatedVisibility(
                visible = letterHudChar != null,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier
                    .align(Alignment.Center)
                    .testTag("letter_jump_hud")
            ) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = AmoledBlack.copy(alpha = 0.88f),
                    border = BorderStroke(2.dp, MaterialTheme.colorScheme.primary)
                ) {
                    Box(
                        modifier = Modifier
                            .size(72.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = letterHudChar.orEmpty(),
                            style = MaterialTheme.typography.displaySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }

        if (!isDualCompanionVisible && highlightedGame != null) {
            SingleScreenGameDock(
                game = highlightedGame,
                onLaunch = { onLaunchGame(highlightedGame) },
                onToggleFavorite = { onToggleFavorite(highlightedGame) },
                onOpenActions = { onOpenQuickActions(highlightedGame) },
                onScrape = { onScrapeSingleGame(highlightedGame) },
                onSetEmulator = { onPickSingleGameEmulator(highlightedGame) }
            )
            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

private fun letterBucketFor(title: String): String {
    val first = title.trim().firstOrNull()?.uppercaseChar() ?: '#'
    return if (first in 'A'..'Z') first.toString() else "#"
}

private fun buildLetterJumpIndex(games: List<GameEntity>): List<Pair<String, Int>> {
    val seen = LinkedHashMap<String, Int>()
    games.forEachIndexed { idx, game ->
        val bucket = letterBucketFor(game.displayTitle)
        if (!seen.containsKey(bucket)) {
            seen[bucket] = idx
        }
    }
    return seen.entries.map { it.key to it.value }
}

@Composable
private fun SingleScreenGameDock(
    game: GameEntity,
    onLaunch: () -> Unit,
    onToggleFavorite: () -> Unit,
    onOpenActions: () -> Unit,
    onScrape: () -> Unit,
    onSetEmulator: () -> Unit
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = game.displayTitle,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "Played ${game.launchCount}x • Tap Play or press X for Actions",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(
                onClick = onToggleFavorite,
                modifier = Modifier.testTag("single_screen_favorite_button")
            ) {
                Icon(
                    imageVector = if (game.isFavorite) Icons.Default.Star else Icons.Default.StarBorder,
                    contentDescription = "Toggle Favorite",
                    tint = if (game.isFavorite) HardcoreGold else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(
                onClick = onOpenActions,
                modifier = Modifier.testTag("single_screen_actions_button")
            ) {
                Icon(Icons.Default.MoreVert, contentDescription = "Quick Game Actions")
            }
            if (!game.isAndroidApp) {
                IconButton(onClick = onSetEmulator) {
                    Icon(Icons.Default.Tune, contentDescription = stringResource(R.string.game_change_emulator))
                }
            }
            Button(
                onClick = onLaunch,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("single_screen_launch_button")
            ) {
                Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Play", maxLines = 1)
            }
        }
    }
}
