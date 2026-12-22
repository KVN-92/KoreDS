package com.example.feature.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Android
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.CollectionsBookmark
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.data.local.GameEntity
import com.example.feature.androidapps.rememberAndroidAppIcon
import com.example.feature.library.LocalLibraryUiState
import com.example.feature.library.scrollGridWithLookahead
import com.example.feature.shell.GridNavEvent
import com.example.feature.shell.PageShortcutAction
import com.example.model.ConsoleCatalog
import com.example.system.PlaytimeTracker
import com.example.system.VoiceSearchState
import com.example.ui.adaptive.KoreAdaptiveLayout
import com.example.ui.components.GamePosterCard
import com.example.ui.components.formatLastPlayed
import com.example.ui.theme.AmoledBlack
import com.example.ui.theme.CloudEmerald
import com.example.ui.theme.HardcoreGold
import com.example.ui.theme.KoreCyan
import com.example.ui.theme.ObsidianDeck
import com.example.ui.theme.consoleAccentColor
import com.example.util.HapticHelper
import com.example.util.UiSoundEffect
import com.example.util.UiSoundEngine
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import java.util.Locale

@Immutable
private data class HomeShelfSpec(
    val id: String,
    val title: String,
    val icon: ImageVector,
    val accentColor: Color,
    val games: List<GameEntity>,
    val isPinnedAndroidShelf: Boolean = false
)

@Immutable
private data class HeroButtonSpec(
    val id: String,
    val label: String,
    val icon: ImageVector,
    val accentColor: Color,
    val isPrimaryFill: Boolean = false,
    val testTag: String,
    val onClick: () -> Unit
)

/**
 * Dedicated Home Dashboard (Page 1 & Startup Default).
 *
 * Features:
 * 1. Recent Games Hero (or Library Spotlight / First-Launch Setup Hero before first play,
 *    respecting `showCloudPage` so hidden pages never appear as cross-links).
 * 2. Non-empty horizontal controller-navigable shelves for:
 *    - Continue Playing
 *    - Favorites
 *    - Pinned Apps (Android apps pinned via Y)
 *    - Custom Collections (each non-empty collection as its own shelf below Pinned Apps)
 * 3. Cross-console game search (`SELECT`) across all retro systems + pinned Android apps.
 * 4. Empty-shelf safety: un-starring, unpinning, or removing an item from Continue Playing
 *    clamps controller focus smoothly to the nearest remaining item or Hero button.
 */
@Composable
fun HomeScreen(
    uiState: LocalLibraryUiState,
    showHiddenGames: Boolean,
    showCloudPage: Boolean,
    hapticsEnabled: Boolean,
    uiSoundsEnabled: Boolean,
    isDualCompanionVisible: Boolean,
    adaptiveLayout: KoreAdaptiveLayout,
    voiceSearchState: VoiceSearchState,
    gridNavEvents: SharedFlow<GridNavEvent> = remember { MutableSharedFlow() },
    pageShortcutEvents: SharedFlow<PageShortcutAction> = remember { MutableSharedFlow() },
    focusSearchRequestTick: Int = 0,
    quickActionBarRequestTick: Int = 0,
    onSearchQueryChanged: (String) -> Unit,
    onVoiceSearchClick: () -> Unit,
    onSetTextEditing: (Boolean) -> Unit,
    onGameFocused: (GameEntity?) -> Unit,
    onHighlightedAndroidPackageChanged: (String?) -> Unit,
    onLaunchGame: (GameEntity) -> Unit,
    onToggleFavorite: (GameEntity) -> Unit,
    onUnpinAndroidApp: (String) -> Unit,
    onOpenQuickActions: (GameEntity) -> Unit,
    onTriggerSurpriseMe: (excludeGameId: String?) -> Unit,
    onOpenCollectionsManager: () -> Unit,
    onNavigateToLibrary: () -> Unit,
    onNavigateToAndroid: () -> Unit,
    onNavigateToCloud: () -> Unit,
    onNavigateToStorageSettings: () -> Unit,
    onCornerOverlapChanged: (Boolean, Boolean) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val searchFocusRequester = remember { FocusRequester() }
    var isSearchBarVisible by rememberSaveable { mutableStateOf(false) }

    val visibleGames = remember(uiState.allGames, showHiddenGames) {
        if (showHiddenGames) uiState.allGames else uiState.allGames.filter { !it.isHidden }
    }

    val continuePlayingGames = uiState.libraryStats.recentGames
    val favoriteGames = remember(visibleGames) {
        visibleGames.filter { it.isFavorite }.sortedBy { it.displayTitle.lowercase(Locale.US) }
    }
    val pinnedAndroidGames = remember(visibleGames) {
        visibleGames.filter { it.isAndroidApp }.sortedBy { it.displayTitle.lowercase(Locale.US) }
    }

    val customCollectionShelves = remember(
        uiState.collections,
        uiState.collectionGameRefs,
        visibleGames
    ) {
        val visibleById = visibleGames.associateBy { it.id }
        val refsByColl = uiState.collectionGameRefs.groupBy { it.collectionId }
        uiState.collections.mapNotNull { coll ->
            val memberGames = refsByColl[coll.id]
                .orEmpty()
                .mapNotNull { ref -> visibleById[ref.gameId] }
                .sortedBy { it.displayTitle.lowercase(Locale.US) }
            if (memberGames.isEmpty()) {
                null
            } else {
                HomeShelfSpec(
                    id = "collection_${coll.id}",
                    title = coll.name,
                    icon = Icons.Default.CollectionsBookmark,
                    accentColor = consoleAccentColor(coll.accentColorHex),
                    games = memberGames
                )
            }
        }
    }

    val shelves = remember(
        continuePlayingGames,
        favoriteGames,
        pinnedAndroidGames,
        customCollectionShelves
    ) {
        buildList {
            if (continuePlayingGames.isNotEmpty()) {
                add(
                    HomeShelfSpec(
                        id = "continue_playing",
                        title = "Continue Playing",
                        icon = Icons.Default.PlayArrow,
                        accentColor = CloudEmerald,
                        games = continuePlayingGames
                    )
                )
            }
            if (favoriteGames.isNotEmpty()) {
                add(
                    HomeShelfSpec(
                        id = "favorites",
                        title = "Favorites",
                        icon = Icons.Default.Star,
                        accentColor = HardcoreGold,
                        games = favoriteGames
                    )
                )
            }
            if (pinnedAndroidGames.isNotEmpty()) {
                add(
                    HomeShelfSpec(
                        id = "pinned_apps",
                        title = "Pinned Apps",
                        icon = Icons.Default.PushPin,
                        accentColor = KoreCyan,
                        games = pinnedAndroidGames,
                        isPinnedAndroidShelf = true
                    )
                )
            }
            addAll(customCollectionShelves)
        }
    }

    val spotlightGame = remember(continuePlayingGames, visibleGames) {
        continuePlayingGames.firstOrNull() ?: visibleGames.firstOrNull()
    }
    val isRecentSpotlight = continuePlayingGames.isNotEmpty()

    val heroButtons = remember(
        spotlightGame,
        isRecentSpotlight,
        visibleGames.size,
        showCloudPage
    ) {
        if (spotlightGame != null) {
            buildList {
                add(
                    HeroButtonSpec(
                        id = "hero_play",
                        label = if (isRecentSpotlight) "Resume" else "Play Now",
                        icon = Icons.Default.PlayArrow,
                        accentColor = KoreCyan,
                        isPrimaryFill = true,
                        testTag = "home_hero_play_button",
                        onClick = { onLaunchGame(spotlightGame) }
                    )
                )
                add(
                    HeroButtonSpec(
                        id = "hero_surprise",
                        label = "Surprise Me",
                        icon = Icons.Default.Casino,
                        accentColor = KoreCyan,
                        testTag = "home_hero_surprise_button",
                        onClick = { onTriggerSurpriseMe(null) }
                    )
                )
                add(
                    HeroButtonSpec(
                        id = "hero_collections",
                        label = "Collections",
                        icon = Icons.Default.CollectionsBookmark,
                        accentColor = HardcoreGold,
                        testTag = "home_hero_collections_button",
                        onClick = onOpenCollectionsManager
                    )
                )
            }
        } else {
            buildList {
                add(
                    HeroButtonSpec(
                        id = "setup_storage",
                        label = "Setup ROM Storage",
                        icon = Icons.Default.FolderOpen,
                        accentColor = KoreCyan,
                        isPrimaryFill = true,
                        testTag = "home_setup_storage_button",
                        onClick = onNavigateToStorageSettings
                    )
                )
                add(
                    HeroButtonSpec(
                        id = "setup_android",
                        label = "Browse Android Apps",
                        icon = Icons.Default.Android,
                        accentColor = CloudEmerald,
                        testTag = "home_setup_android_button",
                        onClick = onNavigateToAndroid
                    )
                )
                if (showCloudPage) {
                    add(
                        HeroButtonSpec(
                            id = "setup_cloud",
                            label = "Connect RomM Cloud",
                            icon = Icons.Default.Cloud,
                            accentColor = CloudEmerald,
                            testTag = "home_setup_cloud_button",
                            onClick = onNavigateToCloud
                        )
                    )
                }
            }
        }
    }

    // Row 0 = Hero buttons; Rows 1..shelves.size = horizontal shelves
    var focusedRow by rememberSaveable { mutableIntStateOf(if (shelves.isNotEmpty()) 1 else 0) }
    var focusedCol by rememberSaveable { mutableIntStateOf(0) }
    var searchFocusedIndex by rememberSaveable { mutableIntStateOf(0) }

    val verticalListState = rememberLazyListState()
    val searchGridState = rememberLazyGridState()

    DisposableEffect(Unit) {
        onDispose {
            onCornerOverlapChanged(false, false)
            onSetTextEditing(false)
        }
    }

    // Clamp focusedRow and focusedCol safely whenever shelves are added/emptied
    val maxRow = shelves.size
    val safeRow = focusedRow.coerceIn(0, maxRow)
    val rowItemCount = if (safeRow == 0) {
        heroButtons.size
    } else {
        shelves.getOrNull(safeRow - 1)?.games?.size ?: 0
    }
    val safeCol = focusedCol.coerceIn(0, (rowItemCount - 1).coerceAtLeast(0))

    LaunchedEffect(maxRow, rowItemCount) {
        if (focusedRow != safeRow) focusedRow = safeRow
        if (focusedCol != safeCol) focusedCol = safeCol
    }

    val isSearching = isSearchBarVisible || uiState.searchQuery.isNotBlank()
    val searchResults = uiState.globalSearchGames

    val activeFocusedGame: GameEntity? = remember(
        isSearching,
        searchResults,
        searchFocusedIndex,
        safeRow,
        safeCol,
        shelves,
        spotlightGame
    ) {
        if (isSearching && uiState.searchQuery.isNotBlank()) {
            searchResults.getOrNull(searchFocusedIndex.coerceIn(0, (searchResults.size - 1).coerceAtLeast(0)))
        } else if (safeRow == 0) {
            spotlightGame
        } else {
            shelves.getOrNull(safeRow - 1)?.games?.getOrNull(safeCol)
        }
    }

    LaunchedEffect(activeFocusedGame?.id, activeFocusedGame?.isAndroidApp, safeRow, isSearching) {
        val companionInspectedGame = if (!isSearching && safeRow == 0) null else activeFocusedGame
        onGameFocused(companionInspectedGame)
        onHighlightedAndroidPackageChanged(
            companionInspectedGame?.takeIf { it.isAndroidApp }?.filePath
        )
    }

    // Tap Y -> open & focus cross-console search bar
    LaunchedEffect(focusSearchRequestTick) {
        if (focusSearchRequestTick > 0) {
            isSearchBarVisible = true
            onSetTextEditing(true)
            runCatching {
                searchFocusRequester.requestFocus()
                keyboardController?.show()
            }
        }
    }

    // Hold START -> Game Quick Actions on focused game (or Collections if none)
    LaunchedEffect(quickActionBarRequestTick) {
        if (quickActionBarRequestTick > 0) {
            val target = activeFocusedGame ?: spotlightGame
            if (target != null) {
                onOpenQuickActions(target)
            } else {
                onOpenCollectionsManager()
            }
        }
    }

    // Keep vertical list scrolled so the active shelf / hero stays comfortably framed
    LaunchedEffect(safeRow, isSearching) {
        if (!isSearching) {
            runCatching { verticalListState.animateScrollToItem(safeRow) }
        }
    }

    val latestIsSearching by rememberUpdatedState(isSearching)
    val latestQuery by rememberUpdatedState(uiState.searchQuery)
    val latestSearchResults by rememberUpdatedState(searchResults)
    val latestSearchIdx by rememberUpdatedState(searchFocusedIndex)
    val latestHeroButtons by rememberUpdatedState(heroButtons)
    val latestShelves by rememberUpdatedState(shelves)
    val latestRow by rememberUpdatedState(safeRow)
    val latestCol by rememberUpdatedState(safeCol)
    val latestHaptics by rememberUpdatedState(hapticsEnabled)
    val latestSounds by rememberUpdatedState(uiSoundsEnabled)
    val latestActiveGame by rememberUpdatedState(activeFocusedGame)

    var searchColumns by remember { mutableIntStateOf(3) }
    val latestSearchCols by rememberUpdatedState(searchColumns)

    LaunchedEffect(gridNavEvents) {
        gridNavEvents.collect { event ->
            if (latestIsSearching && latestQuery.isNotBlank()) {
                val results = latestSearchResults
                if (results.isEmpty()) return@collect
                val cols = latestSearchCols.coerceAtLeast(1)
                val cur = latestSearchIdx.coerceIn(0, results.lastIndex)
                when (event) {
                    GridNavEvent.CONFIRM -> onLaunchGame(results[cur])
                    GridNavEvent.MOVE_LEFT -> {
                        if (cur > 0) {
                            HapticHelper.performFocusTick(context, latestHaptics)
                            UiSoundEngine.play(UiSoundEffect.FOCUS_TICK, latestSounds)
                            searchFocusedIndex = cur - 1
                        }
                    }
                    GridNavEvent.MOVE_RIGHT -> {
                        if (cur < results.lastIndex) {
                            HapticHelper.performFocusTick(context, latestHaptics)
                            UiSoundEngine.play(UiSoundEffect.FOCUS_TICK, latestSounds)
                            searchFocusedIndex = cur + 1
                        }
                    }
                    GridNavEvent.MOVE_UP, GridNavEvent.PAGE_UP -> {
                        val next = (cur - cols).coerceAtLeast(0)
                        if (next != cur) {
                            HapticHelper.performFocusTick(context, latestHaptics)
                            UiSoundEngine.play(UiSoundEffect.FOCUS_TICK, latestSounds)
                            searchFocusedIndex = next
                        }
                    }
                    GridNavEvent.MOVE_DOWN, GridNavEvent.PAGE_DOWN -> {
                        val next = (cur + cols).coerceAtMost(results.lastIndex)
                        if (next != cur) {
                            HapticHelper.performFocusTick(context, latestHaptics)
                            UiSoundEngine.play(UiSoundEffect.FOCUS_TICK, latestSounds)
                            searchFocusedIndex = next
                        }
                    }
                }
                return@collect
            }

            val curShelves = latestShelves
            val curHero = latestHeroButtons
            val curMaxRow = curShelves.size
            val r = latestRow.coerceIn(0, curMaxRow)
            val countInRow = if (r == 0) curHero.size else curShelves.getOrNull(r - 1)?.games?.size ?: 0
            val c = latestCol.coerceIn(0, (countInRow - 1).coerceAtLeast(0))

            when (event) {
                GridNavEvent.CONFIRM -> {
                    if (r == 0) {
                        curHero.getOrNull(c)?.onClick?.invoke()
                    } else {
                        curShelves.getOrNull(r - 1)?.games?.getOrNull(c)?.let(onLaunchGame)
                    }
                }
                GridNavEvent.MOVE_LEFT -> {
                    if (c > 0) {
                        HapticHelper.performFocusTick(context, latestHaptics)
                        UiSoundEngine.play(UiSoundEffect.FOCUS_TICK, latestSounds)
                        focusedCol = c - 1
                    } else {
                        HapticHelper.performBoundaryThud(context, latestHaptics)
                        UiSoundEngine.play(UiSoundEffect.BOUNDARY, latestSounds)
                    }
                }
                GridNavEvent.MOVE_RIGHT -> {
                    if (c < countInRow - 1) {
                        HapticHelper.performFocusTick(context, latestHaptics)
                        UiSoundEngine.play(UiSoundEffect.FOCUS_TICK, latestSounds)
                        focusedCol = c + 1
                    } else {
                        HapticHelper.performBoundaryThud(context, latestHaptics)
                        UiSoundEngine.play(UiSoundEffect.BOUNDARY, latestSounds)
                    }
                }
                GridNavEvent.MOVE_UP, GridNavEvent.PAGE_UP -> {
                    if (r > 0) {
                        val targetRow = r - 1
                        val targetCount = if (targetRow == 0) {
                            curHero.size
                        } else {
                            curShelves.getOrNull(targetRow - 1)?.games?.size ?: 0
                        }
                        HapticHelper.performFocusTick(context, latestHaptics)
                        UiSoundEngine.play(UiSoundEffect.FOCUS_TICK, latestSounds)
                        focusedRow = targetRow
                        focusedCol = c.coerceIn(0, (targetCount - 1).coerceAtLeast(0))
                    } else {
                        HapticHelper.performBoundaryThud(context, latestHaptics)
                        UiSoundEngine.play(UiSoundEffect.BOUNDARY, latestSounds)
                    }
                }
                GridNavEvent.MOVE_DOWN, GridNavEvent.PAGE_DOWN -> {
                    if (r < curMaxRow) {
                        val targetRow = r + 1
                        val targetCount = curShelves.getOrNull(targetRow - 1)?.games?.size ?: 0
                        HapticHelper.performFocusTick(context, latestHaptics)
                        UiSoundEngine.play(UiSoundEffect.FOCUS_TICK, latestSounds)
                        focusedRow = targetRow
                        focusedCol = c.coerceIn(0, (targetCount - 1).coerceAtLeast(0))
                    } else {
                        HapticHelper.performBoundaryThud(context, latestHaptics)
                        UiSoundEngine.play(UiSoundEffect.BOUNDARY, latestSounds)
                    }
                }
            }
        }
    }

    LaunchedEffect(pageShortcutEvents) {
        pageShortcutEvents.collect { shortcut ->
            when (shortcut) {
                PageShortcutAction.SECONDARY_Y -> {
                    val target = latestActiveGame ?: return@collect
                    val shelf = if (!latestIsSearching && latestRow > 0) {
                        latestShelves.getOrNull(latestRow - 1)
                    } else {
                        null
                    }
                    if (shelf?.isPinnedAndroidShelf == true || (target.isAndroidApp && shelf == null)) {
                        onUnpinAndroidApp(target.filePath)
                    } else {
                        onToggleFavorite(target)
                    }
                }
                PageShortcutAction.TERTIARY_X -> {
                    onOpenCollectionsManager()
                }
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = adaptiveLayout.screenHorizontalPadding)
            .testTag("home_screen")
    ) {
        Spacer(modifier = Modifier.height(if (adaptiveLayout.isCompactHeight) 4.dp else 8.dp))

        // Compact Cross-Console Search Bar (opened via SELECT or search chip)
        if (isSearching) {
            val isListening = voiceSearchState is VoiceSearchState.Listening
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = uiState.searchQuery,
                    onValueChange = { q ->
                        searchFocusedIndex = 0
                        onSearchQueryChanged(q)
                    },
                    placeholder = {
                        Text(
                            text = if (isListening) {
                                stringResource(R.string.voice_search_listening)
                            } else {
                                "Search all consoles & pinned apps…"
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    trailingIcon = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = onVoiceSearchClick,
                                modifier = Modifier.testTag("home_voice_search_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Mic,
                                    contentDescription = stringResource(R.string.voice_search_cd),
                                    tint = if (isListening) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(
                                onClick = {
                                    onSearchQueryChanged("")
                                    isSearchBarVisible = false
                                    focusManager.clearFocus()
                                    keyboardController?.hide()
                                    onSetTextEditing(false)
                                },
                                modifier = Modifier.testTag("home_close_search_button")
                            ) {
                                Icon(Icons.Default.Close, contentDescription = "Close search")
                            }
                        }
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(
                        onDone = {
                            focusManager.clearFocus()
                            keyboardController?.hide()
                            onSetTextEditing(false)
                        }
                    ),
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier
                        .weight(1f)
                        .focusRequester(searchFocusRequester)
                        .testTag("home_search_input")
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
        }

        if (uiState.searchQuery.isNotBlank()) {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val cols = maxOf(2, (maxWidth / adaptiveLayout.gameMinCellWidth).toInt())
                LaunchedEffect(cols) { searchColumns = cols }
                val safeSearchIdx = searchFocusedIndex.coerceIn(0, (searchResults.size - 1).coerceAtLeast(0))
                LaunchedEffect(safeSearchIdx, cols) {
                    if (searchResults.isNotEmpty()) {
                        scrollGridWithLookahead(searchGridState, safeSearchIdx, cols, movingDown = true)
                    }
                }

                if (searchResults.isEmpty()) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "No games or pinned apps match \"${uiState.searchQuery}\".",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    LazyVerticalGrid(
                        state = searchGridState,
                        columns = GridCells.Fixed(cols),
                        verticalArrangement = Arrangement.spacedBy(adaptiveLayout.gridSpacing),
                        horizontalArrangement = Arrangement.spacedBy(adaptiveLayout.gridSpacing),
                        contentPadding = PaddingValues(bottom = 24.dp),
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("home_search_results_grid")
                    ) {
                        itemsIndexed(searchResults, key = { _, g -> "home_search_${g.id}" }) { idx, game ->
                            GamePosterCard(
                                game = game,
                                consoleSystem = ConsoleCatalog.getBySlug(game.consoleSlug),
                                isHighlighted = idx == safeSearchIdx,
                                hapticsEnabled = hapticsEnabled,
                                uiSoundsEnabled = uiSoundsEnabled,
                                pureArtMode = isDualCompanionVisible,
                                onFocused = { searchFocusedIndex = idx },
                                onClick = {
                                    searchFocusedIndex = idx
                                    onLaunchGame(game)
                                }
                            )
                        }
                    }
                }
            }
        } else {
            LazyColumn(
                state = verticalListState,
                verticalArrangement = Arrangement.spacedBy(14.dp),
                contentPadding = PaddingValues(bottom = 28.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("home_shelves_list")
            ) {
                item(key = "home_hero") {
                    HomeRecentHeroCard(
                        spotlightGame = spotlightGame,
                        isRecentSpotlight = isRecentSpotlight,
                        heroButtons = heroButtons,
                        isHeroRowFocused = safeRow == 0,
                        focusedHeroCol = safeCol,
                        compactHeight = adaptiveLayout.isCompactHeight,
                        onOpenSearch = {
                            isSearchBarVisible = true
                            onSetTextEditing(true)
                        },
                        onSelectHeroButton = { colIdx, action ->
                            focusedRow = 0
                            focusedCol = colIdx
                            action()
                        }
                    )
                }

                itemsIndexed(shelves, key = { _, s -> s.id }) { shelfIndex, shelf ->
                    val rowIdx = shelfIndex + 1
                    HomeHorizontalShelfSection(
                        shelf = shelf,
                        isRowFocused = safeRow == rowIdx,
                        focusedCol = if (safeRow == rowIdx) safeCol else -1,
                        hapticsEnabled = hapticsEnabled,
                        uiSoundsEnabled = uiSoundsEnabled,
                        isCompactHeight = adaptiveLayout.isCompactHeight,
                        onSelectCard = { colIdx, game ->
                            val wasAlreadyFocused = (safeRow == rowIdx && safeCol == colIdx)
                            focusedRow = rowIdx
                            focusedCol = colIdx
                            if (wasAlreadyFocused) {
                                onLaunchGame(game)
                            }
                        }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HomeRecentHeroCard(
    spotlightGame: GameEntity?,
    isRecentSpotlight: Boolean,
    heroButtons: List<HeroButtonSpec>,
    isHeroRowFocused: Boolean,
    focusedHeroCol: Int,
    compactHeight: Boolean,
    onOpenSearch: () -> Unit,
    onSelectHeroButton: (Int, () -> Unit) -> Unit
) {
    val context = LocalContext.current
    val heroHeight = if (compactHeight) 148.dp else 178.dp
    val consoleSys = spotlightGame?.let { ConsoleCatalog.getBySlug(it.consoleSlug) }
    val accent = consoleAccentColor(consoleSys?.accentColorHex ?: 0xFF00E5FF)
    val coverUri = spotlightGame?.boxartUrl ?: spotlightGame?.titleScreenUrl
    val androidIcon = if (spotlightGame?.isAndroidApp == true && coverUri.isNullOrBlank()) {
        rememberAndroidAppIcon(spotlightGame.filePath)
    } else {
        null
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(
            width = if (isHeroRowFocused) 2.dp else 1.dp,
            color = if (isHeroRowFocused) MaterialTheme.colorScheme.primary.copy(alpha = 0.85f) else MaterialTheme.colorScheme.outline
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("home_hero_card")
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = heroHeight)
        ) {
            if (!coverUri.isNullOrBlank()) {
                val request = remember(coverUri) {
                    ImageRequest.Builder(context)
                        .data(coverUri)
                        .size(960, 540)
                        .crossfade(150)
                        .build()
                }
                AsyncImage(
                    model = request,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.matchParentSize()
                )
            } else if (spotlightGame == null) {
                Image(
                    painter = painterResource(id = R.drawable.img_koreds_hero_1797822169901),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.matchParentSize()
                )
            }

            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                ObsidianDeck.copy(alpha = 0.96f),
                                ObsidianDeck.copy(alpha = 0.86f),
                                accent.copy(alpha = 0.24f)
                            )
                        )
                    )
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = if (compactHeight) 12.dp else 15.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        if (androidIcon != null) {
                            Image(
                                bitmap = androidIcon,
                                contentDescription = spotlightGame?.displayTitle,
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(RoundedCornerShape(12.dp))
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = when {
                                    spotlightGame == null -> "WELCOME TO KOREDS"
                                    isRecentSpotlight -> "RECENTLY PLAYED • ${spotlightGame.consoleSlug.uppercase(Locale.US)}"
                                    else -> "LIBRARY SPOTLIGHT • ${spotlightGame.consoleSlug.uppercase(Locale.US)}"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isRecentSpotlight) CloudEmerald else MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = spotlightGame?.displayTitle ?: "Dual-Screen Handheld Gaming Front-End",
                                style = if (compactHeight) {
                                    MaterialTheme.typography.titleLarge
                                } else {
                                    MaterialTheme.typography.headlineSmall
                                },
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            val metaLine = if (spotlightGame != null) {
                                val playStr = PlaytimeTracker.formatPlayTime(spotlightGame.totalPlayTimeMs)
                                val lastStr = formatLastPlayed(spotlightGame.lastPlayedAt)
                                buildString {
                                    if (playStr.isNotBlank()) {
                                        append(playStr)
                                        append(" • ")
                                    }
                                    append(lastStr)
                                }
                            } else {
                                "Scan your retro ROM folders or pin favorite Android games to start playing."
                            }
                            Text(
                                text = metaLine,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    IconButton(
                        onClick = onOpenSearch,
                        modifier = Modifier.testTag("home_open_search_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = "Search games across all consoles",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    heroButtons.forEachIndexed { idx, btn ->
                        val isBtnFocused = isHeroRowFocused && focusedHeroCol == idx
                        val bgColor = when {
                            isBtnFocused && btn.isPrimaryFill -> btn.accentColor
                            isBtnFocused -> btn.accentColor.copy(alpha = 0.24f)
                            btn.isPrimaryFill -> btn.accentColor.copy(alpha = 0.86f)
                            else -> AmoledBlack.copy(alpha = 0.65f)
                        }
                        val contentColor = when {
                            btn.isPrimaryFill -> AmoledBlack
                            isBtnFocused -> Color.White
                            else -> MaterialTheme.colorScheme.onSurface
                        }
                        val borderColor = when {
                            isBtnFocused -> Color.White
                            btn.isPrimaryFill -> btn.accentColor
                            else -> Color.White.copy(alpha = 0.22f)
                        }

                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = bgColor,
                            border = BorderStroke(if (isBtnFocused) 2.5.dp else 1.dp, borderColor),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onSelectHeroButton(idx, btn.onClick) }
                                .testTag(btn.testTag)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = btn.icon,
                                    contentDescription = null,
                                    tint = contentColor,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = btn.label,
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                    color = contentColor,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeHorizontalShelfSection(
    shelf: HomeShelfSpec,
    isRowFocused: Boolean,
    focusedCol: Int,
    hapticsEnabled: Boolean,
    uiSoundsEnabled: Boolean,
    isCompactHeight: Boolean,
    onSelectCard: (Int, GameEntity) -> Unit
) {
    val rowListState = rememberLazyListState()
    LaunchedEffect(isRowFocused, focusedCol) {
        if (isRowFocused && focusedCol in shelf.games.indices) {
            runCatching { rowListState.animateScrollToItem(focusedCol) }
        }
    }

    val cardWidth = if (isCompactHeight) 136.dp else 154.dp

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("home_shelf_${shelf.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Icon(
                imageVector = shelf.icon,
                contentDescription = null,
                tint = shelf.accentColor,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = shelf.title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = if (isRowFocused) Color.White else MaterialTheme.colorScheme.onSurface
            )
            Surface(
                color = shelf.accentColor.copy(alpha = 0.16f),
                shape = CircleShape,
                border = BorderStroke(1.dp, shelf.accentColor.copy(alpha = 0.45f))
            ) {
                Text(
                    text = "${shelf.games.size}",
                    style = MaterialTheme.typography.labelSmall,
                    color = shelf.accentColor,
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 1.dp)
                )
            }
        }

        LazyRow(
            state = rowListState,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(end = 12.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            itemsIndexed(shelf.games, key = { _, g -> "${shelf.id}_${g.id}" }) { colIdx, game ->
                val isFocused = isRowFocused && focusedCol == colIdx
                if (game.isAndroidApp && game.boxartUrl.isNullOrBlank() && game.titleScreenUrl.isNullOrBlank()) {
                    PinnedAndroidShelfCard(
                        game = game,
                        isHighlighted = isFocused,
                        cardWidth = cardWidth,
                        onClick = { onSelectCard(colIdx, game) }
                    )
                } else {
                    GamePosterCard(
                        game = game,
                        consoleSystem = ConsoleCatalog.getBySlug(game.consoleSlug),
                        isHighlighted = isFocused,
                        hapticsEnabled = hapticsEnabled,
                        uiSoundsEnabled = uiSoundsEnabled,
                        pureArtMode = false,
                        onFocused = { onSelectCard(colIdx, game) },
                        onClick = { onSelectCard(colIdx, game) },
                        modifier = Modifier.width(cardWidth)
                    )
                }
            }
        }
    }
}

@Composable
private fun PinnedAndroidShelfCard(
    game: GameEntity,
    isHighlighted: Boolean,
    cardWidth: androidx.compose.ui.unit.Dp,
    onClick: () -> Unit
) {
    val iconBitmap = rememberAndroidAppIcon(game.filePath)
    val accent = KoreCyan

    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(
            width = if (isHighlighted) 2.5.dp else 1.dp,
            color = if (isHighlighted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
        ),
        modifier = Modifier
            .width(cardWidth)
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick = onClick)
            .testTag("pinned_android_card_${game.filePath}")
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(112.dp)
                    .background(
                        Brush.verticalGradient(
                            listOf(accent.copy(alpha = 0.20f), ObsidianDeck)
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (iconBitmap != null) {
                    Image(
                        bitmap = iconBitmap,
                        contentDescription = game.displayTitle,
                        modifier = Modifier
                            .size(56.dp)
                            .clip(RoundedCornerShape(14.dp))
                    )
                } else {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = accent.copy(alpha = 0.22f),
                        border = BorderStroke(1.dp, accent.copy(alpha = 0.6f)),
                        modifier = Modifier.size(56.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Android,
                                contentDescription = null,
                                tint = accent,
                                modifier = Modifier.size(30.dp)
                            )
                        }
                    }
                }
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 8.dp)
            ) {
                Text(
                    text = game.displayTitle,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                val playLabel = PlaytimeTracker.formatPlayTime(game.totalPlayTimeMs)
                Text(
                    text = if (playLabel.isNotBlank()) playLabel else "ANDROID",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (playLabel.isNotBlank()) CloudEmerald else accent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
