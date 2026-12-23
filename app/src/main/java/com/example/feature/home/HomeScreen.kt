package com.example.feature.home

import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.data.local.GameEntity
import com.example.data.scanner.InstalledAppInfo
import com.example.feature.library.LocalLibraryUiState
import com.example.feature.library.scrollGridWithLookahead
import com.example.feature.retroachievements.RetroAchievementsUiState
import com.example.feature.shell.GridNavEvent
import com.example.feature.shell.PageShortcutAction
import com.example.model.ConsoleCatalog
import com.example.system.HardwareTelemetrySnapshot
import com.example.system.PlaytimeTracker
import com.example.system.VoiceSearchState
import com.example.ui.adaptive.KoreAdaptiveLayout
import com.example.ui.components.GamePosterCard
import com.example.ui.components.KoreConsoleIconPill
import com.example.ui.components.KoreConsolePill
import com.example.ui.components.KoreConsoleTokens
import com.example.ui.components.KoreExpandableSearchField
import com.example.ui.components.KoreOsIcons
import com.example.ui.components.koreConsoleFocusHalo
import com.example.ui.theme.CloudEmerald
import com.example.ui.theme.HardcoreGold
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.KoreHardwareShapes
import com.example.ui.theme.LocalKoreOsTheme
import com.example.ui.theme.LuminousIndigo
import com.example.ui.theme.ObsidianDeck
import com.example.ui.theme.SpaceGroteskDisplayFamily
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.consoleAccentColor
import com.example.util.HapticHelper
import com.example.util.UiSoundEffect
import com.example.util.UiSoundEngine
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import java.util.Calendar
import java.util.Locale

@Immutable
data class HomeHubActions(
    val onSetEditMode: (Boolean) -> Unit = {},
    val onToggleEditMode: () -> Unit = {},
    val onToggleCompanionHubPinned: () -> Unit = {},
    val onOpenSheet: (HomeHubSheet) -> Unit = {},
    val onCloseSheet: () -> Unit = {},
    val onAddWidget: (HomeWidgetType, String?) -> Unit = { _, _ -> },
    val onRemoveWidget: (String) -> Unit = {},
    val onMoveWidget: (String, Int) -> Unit = { _, _ -> },
    val onCycleWidgetSize: (String) -> Unit = {},
    val onCycleWidgetTarget: (String) -> Unit = {},
    val onSetWidgetCollection: (String, String?) -> Unit = { _, _ -> },
    val onToggleTransparentCards: () -> Unit = {},
    val onApplyPreset: (HomeHubPreset) -> Unit = {},
    val onResetToDefault: () -> Unit = {},
    val onUpdateClockPrefs: (String?, Boolean?) -> Unit = { _, _ -> },
    val onUpdateCityQuery: (String) -> Unit = {},
    val onSearchCities: () -> Unit = {},
    val onSelectCity: (WeatherCityResult) -> Unit = {},
    val onUseGpsLocation: () -> Unit = {},
    val onToggleWeatherUnits: () -> Unit = {},
    val onRefreshWeather: () -> Unit = {},
    val onSelectCalendarDate: (String) -> Unit = {},
    val onCalendarDayClick: (String) -> Unit = {},
    val onShiftCalendarMonth: (Int) -> Unit = {},
    val onAddReminder: (String, String, String) -> Unit = { _, _, _ -> },
    val onToggleReminder: (String) -> Unit = {},
    val onDeleteReminder: (String) -> Unit = {},
    val onClearCompletedReminders: () -> Unit = {},
    val onSetStartWeekOnMonday: (Boolean) -> Unit = {},
    val onSetSyncAndroidCalendar: (Boolean) -> Unit = {},
    val onUpdateNoteText: (String) -> Unit = {},
    val onAddChecklistItem: (String) -> Unit = {},
    val onToggleChecklistItem: (String) -> Unit = {},
    val onDeleteChecklistItem: (String) -> Unit = {},
    val onResetDailyChecklist: () -> Unit = {},
    val onSetAutoResetDailyChecklist: (Boolean) -> Unit = {},
    val onUndoLastEdit: () -> Unit = {},
    val onDismissUndoBanner: () -> Unit = {}
)

fun HomeHubViewModel.toHomeHubActions(context: Context): HomeHubActions = HomeHubActions(
    onSetEditMode = ::setEditMode,
    onToggleEditMode = ::toggleEditMode,
    onToggleCompanionHubPinned = ::toggleCompanionHubPinned,
    onOpenSheet = ::openSheet,
    onCloseSheet = ::closeSheet,
    onAddWidget = { type, collId -> addWidget(type, collId) },
    onRemoveWidget = ::removeWidget,
    onMoveWidget = ::moveWidget,
    onCycleWidgetSize = ::cycleWidgetSize,
    onCycleWidgetTarget = ::cycleWidgetTarget,
    onSetWidgetCollection = ::setWidgetCollection,
    onToggleTransparentCards = ::toggleTransparentCards,
    onApplyPreset = ::applyPreset,
    onResetToDefault = ::resetToDefault,
    onUpdateClockPrefs = ::updateClockPrefs,
    onUpdateCityQuery = ::updateCitySearchQuery,
    onSearchCities = { searchWeatherCities() },
    onSelectCity = ::selectWeatherCity,
    onUseGpsLocation = { useGpsLocation(context) },
    onToggleWeatherUnits = ::toggleWeatherUnits,
    onRefreshWeather = { refreshWeather(force = true) },
    onSelectCalendarDate = ::selectCalendarDate,
    onCalendarDayClick = ::selectCalendarDateAndOpenSheet,
    onShiftCalendarMonth = ::shiftCalendarMonth,
    onAddReminder = ::addCalendarReminder,
    onToggleReminder = ::toggleCalendarReminder,
    onDeleteReminder = ::deleteCalendarReminder,
    onClearCompletedReminders = ::clearCompletedReminders,
    onSetStartWeekOnMonday = ::setStartWeekOnMonday,
    onSetSyncAndroidCalendar = { enabled -> setSyncAndroidCalendar(enabled, context) },
    onUpdateNoteText = ::updateQuickNoteText,
    onAddChecklistItem = ::addDailyChecklistItem,
    onToggleChecklistItem = ::toggleDailyChecklistItem,
    onDeleteChecklistItem = ::deleteDailyChecklistItem,
    onResetDailyChecklist = ::resetDailyChecklist,
    onSetAutoResetDailyChecklist = ::setAutoResetDailyChecklist,
    onUndoLastEdit = ::undoLastEdit,
    onDismissUndoBanner = ::dismissUndoBanner
)

internal fun HomeWidgetType.usesLazyShelf(): Boolean = when (this) {
    HomeWidgetType.RECENT_GAMES,
    HomeWidgetType.FAVORITE_GAMES,
    HomeWidgetType.FAVORITE_APPS,
    HomeWidgetType.PINNED_COLLECTION -> true
    else -> false
}

/**
 * Compact search and edit-widgets action buttons rendered at the top-right of
 * [com.example.feature.shell.KoreUnifiedSlimTopBar] while on the Home tab.
 */
@Composable
fun HomeTopBarActions(
    isSearchVisible: Boolean,
    hasSearchQuery: Boolean,
    isEditMode: Boolean,
    onToggleSearch: () -> Unit,
    onToggleEditMode: () -> Unit,
    modifier: Modifier = Modifier
) {
    val searchActive = isSearchVisible || hasSearchQuery
    val osAccent = LocalKoreOsTheme.current.accent
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        KoreConsoleIconPill(
            icon = if (searchActive) KoreOsIcons.Close else KoreOsIcons.Search,
            contentDescription = if (searchActive) "Close search" else "Search games and apps",
            onClick = onToggleSearch,
            size = 32.dp,
            iconSize = 16.dp,
            tint = TextSecondary,
            accentColor = osAccent,
            selected = searchActive,
            modifier = Modifier.testTag("home_search_toggle_button")
        )

        KoreConsoleIconPill(
            icon = if (isEditMode) KoreOsIcons.Check else KoreOsIcons.Widgets,
            contentDescription = if (isEditMode) "Finish editing Home" else "Add or edit Home widgets",
            onClick = onToggleEditMode,
            size = 32.dp,
            iconSize = 16.dp,
            tint = TextSecondary,
            accentColor = osAccent,
            selected = isEditMode,
            modifier = Modifier.testTag("home_edit_toggle_button")
        )
    }
}

/**
 * Console OS Cinema Hero Home:
 * - Upper ~58% open full-bleed stage bathing the screen in the highlighted game's atmosphere,
 *   warm ambient particles, title, telemetry, and inviting `[A] PLAY/RESUME` CTA.
 * - Lower ~42% unobstructed horizontal game ribbon with zero-cutoff posters and trailing
 *   `ALL CONSOLES` quick-jump plate (unfocused items ease to 0.82f alpha so the hero shines).
 * - Dual-Screen mode keeps Bento widgets live on Screen 2; Single-Screen mode slides them up
 *   cleanly in the Hardware Utility Dock via Down, `DESK`, or top-bar Edit Mode.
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
    hubState: HomeHubUiState = HomeHubUiState(),
    hubActions: HomeHubActions = HomeHubActions(),
    raState: RetroAchievementsUiState = RetroAchievementsUiState(),
    telemetry: HardwareTelemetrySnapshot = HardwareTelemetrySnapshot(),
    gridNavEvents: SharedFlow<GridNavEvent> = remember { MutableSharedFlow() },
    pageShortcutEvents: SharedFlow<PageShortcutAction> = remember { MutableSharedFlow() },
    focusSearchRequestTick: Int = 0,
    quickActionBarRequestTick: Int = 0,
    externalSearchBarVisible: Boolean? = null,
    onSearchBarVisibleChanged: ((Boolean) -> Unit)? = null,
    onSearchQueryChanged: (String) -> Unit,
    onVoiceSearchClick: () -> Unit,
    onSetTextEditing: (Boolean) -> Unit,
    onGameFocused: (GameEntity?) -> Unit,
    onHighlightedAndroidPackageChanged: (String?) -> Unit,
    onLaunchGame: (GameEntity) -> Unit,
    onToggleFavorite: (GameEntity) -> Unit,
    onUnpinAndroidApp: (String) -> Unit,
    onTogglePinAndroidApp: (InstalledAppInfo, Boolean) -> Unit = { _, _ -> },
    onOpenQuickActions: (GameEntity) -> Unit,
    onTriggerSurpriseMe: (excludeGameId: String?) -> Unit,
    onOpenCollectionsManager: () -> Unit,
    onScanLibrary: () -> Unit = {},
    onNavigateToLibrary: () -> Unit,
    onNavigateToAndroid: () -> Unit,
    onNavigateToCloud: () -> Unit,
    onNavigateToTrophies: () -> Unit = {},
    onNavigateToStorageSettings: () -> Unit,
    onCornerOverlapChanged: (Boolean, Boolean) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier
) {
    @Suppress("UNUSED_EXPRESSION")
    showCloudPage
    @Suppress("UNUSED_EXPRESSION")
    onNavigateToAndroid
    @Suppress("UNUSED_EXPRESSION")
    onNavigateToCloud

    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val searchFocusRequester = remember { FocusRequester() }
    var localSearchBarVisible by rememberSaveable { mutableStateOf(false) }
    val effectiveSearchBarVisible = externalSearchBarVisible ?: localSearchBarVisible
    fun setSearchBarVisible(visible: Boolean) {
        localSearchBarVisible = visible
        onSearchBarVisibleChanged?.invoke(visible)
    }

    val visibleGames = remember(uiState.allGames, showHiddenGames) {
        if (showHiddenGames) uiState.allGames else uiState.allGames.filterNot { it.isHidden }
    }
    val pinnedAndroidPackages = remember(visibleGames) {
        visibleGames.filter { it.isAndroidApp }.map { it.filePath }.toSet()
    }

    val favoriteGames = remember(visibleGames) {
        visibleGames
            .filter { it.isFavorite }
            .sortedBy { it.displayTitle.lowercase(Locale.US) }
    }
    val pinnedAppGames = remember(visibleGames) {
        visibleGames
            .filter { it.isAndroidApp }
            .sortedBy { it.displayTitle.lowercase(Locale.US) }
    }
    val visibleGamesById = remember(visibleGames) {
        visibleGames.associateBy { it.id }
    }
    val heroRibbonGames = remember(uiState.libraryStats.recentGames, favoriteGames, visibleGames) {
        val seen = LinkedHashSet<String>()
        val result = ArrayList<GameEntity>(16)
        val sources = sequence {
            yieldAll(uiState.libraryStats.recentGames)
            yieldAll(favoriteGames)
            yieldAll(visibleGames.sortedByDescending { it.launchCount })
        }
        for (game in sources) {
            if (seen.add(game.id)) {
                result.add(game)
                if (result.size >= 16) break
            }
        }
        result
    }

    fun shelfGamesFor(widget: HomeWidgetItem): List<GameEntity> = when (widget.type) {
        HomeWidgetType.RECENT_GAMES -> uiState.libraryStats.recentGames
        HomeWidgetType.FAVORITE_GAMES -> favoriteGames
        HomeWidgetType.FAVORITE_APPS -> pinnedAppGames
        HomeWidgetType.PINNED_COLLECTION -> {
            val collId = widget.collectionId ?: uiState.collections.firstOrNull()?.id
            if (collId == null) emptyList()
            else {
                uiState.collectionGameRefs
                    .filter { it.collectionId == collId }
                    .mapNotNull { visibleGamesById[it.gameId] }
                    .sortedBy { it.displayTitle.lowercase(Locale.US) }
            }
        }
        else -> emptyList()
    }

    val searchResults = remember(uiState.searchQuery, uiState.globalSearchGames, visibleGames) {
        val q = uiState.searchQuery.trim()
        if (q.isBlank()) emptyList()
        else if (uiState.globalSearchGames.isNotEmpty()) uiState.globalSearchGames
        else visibleGames.filter {
            it.displayTitle.contains(q, ignoreCase = true) ||
                it.consoleSlug.contains(q, ignoreCase = true)
        }
    }
    val isSearchActive = uiState.searchQuery.isNotBlank()

    LaunchedEffect(effectiveSearchBarVisible) {
        if (effectiveSearchBarVisible) {
            runCatching { searchFocusRequester.requestFocus() }
            keyboardController?.show()
        }
    }

    var lastHandledSearchTick by remember { mutableIntStateOf(focusSearchRequestTick) }
    LaunchedEffect(focusSearchRequestTick) {
        if (focusSearchRequestTick > lastHandledSearchTick) {
            lastHandledSearchTick = focusSearchRequestTick
            setSearchBarVisible(true)
            onSetTextEditing(true)
            runCatching { searchFocusRequester.requestFocus() }
            keyboardController?.show()
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            onSetTextEditing(false)
            onCornerOverlapChanged(false, false)
        }
    }

    val partition = remember(hubState.config.widgets, isDualCompanionVisible) {
        HomeBentoRowPacker.partitionForDisplays(
            widgets = hubState.config.widgets,
            isDualScreenActive = isDualCompanionVisible
        )
    }

    val listState = rememberLazyListState()
    val heroListState = rememberLazyListState()
    val searchGridState = rememberLazyGridState()

    var heroFocusedIndex by rememberSaveable { mutableIntStateOf(0) }
    var isUtilityDockOpen by rememberSaveable { mutableStateOf(false) }
    var focusedRowIndex by rememberSaveable { mutableIntStateOf(0) }
    var focusedSlotIndex by rememberSaveable { mutableIntStateOf(0) }
    var focusedShelfItemIndex by rememberSaveable { mutableIntStateOf(0) }
    var searchFocusedIndex by rememberSaveable { mutableIntStateOf(0) }

    LaunchedEffect(hubState.isEditMode, isDualCompanionVisible) {
        if (hubState.isEditMode && !isDualCompanionVisible) {
            isUtilityDockOpen = true
        }
    }
    LaunchedEffect(isDualCompanionVisible) {
        if (isDualCompanionVisible) {
            isUtilityDockOpen = false
        }
    }
    LaunchedEffect(heroRibbonGames.size) {
        heroFocusedIndex = heroFocusedIndex.coerceIn(0, heroRibbonGames.size)
    }

    BackHandler(enabled = isUtilityDockOpen && !isSearchActive && hubState.activeSheet == HomeHubSheet.None) {
        isUtilityDockOpen = false
        if (hubState.isEditMode) {
            hubActions.onSetEditMode(false)
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .testTag("home_screen")
    ) {
        val bentoColumns = if (maxWidth >= 700.dp) 4 else 2
        val bentoRows = remember(partition.mainWidgets, bentoColumns) {
            HomeBentoRowPacker.packRows(partition.mainWidgets, bentoColumns)
        }
        val searchColumns = (maxWidth.value / adaptiveLayout.gameMinCellWidth.value).toInt().coerceIn(3, 6)

        LaunchedEffect(bentoRows.size) {
            if (bentoRows.isEmpty()) {
                focusedRowIndex = 0
                focusedSlotIndex = 0
                focusedShelfItemIndex = 0
            } else {
                focusedRowIndex = focusedRowIndex.coerceIn(0, bentoRows.lastIndex)
                val row = bentoRows[focusedRowIndex]
                focusedSlotIndex = focusedSlotIndex.coerceIn(0, row.slots.lastIndex)
            }
        }

        val currentFocusedWidget = bentoRows
            .getOrNull(focusedRowIndex)
            ?.slots
            ?.getOrNull(focusedSlotIndex)
            ?.widget

        val currentFocusedShelfGames = remember(
            currentFocusedWidget,
            visibleGames,
            uiState.libraryStats.recentGames,
            uiState.collections,
            uiState.collectionGameRefs
        ) {
            currentFocusedWidget?.let { shelfGamesFor(it) }.orEmpty()
        }

        val focusedHeroGame = remember(heroRibbonGames, heroFocusedIndex) {
            heroRibbonGames.getOrNull(heroFocusedIndex)
        }

        val currentFocusedGame: GameEntity? = remember(
            isSearchActive,
            isUtilityDockOpen,
            searchResults,
            searchFocusedIndex,
            currentFocusedShelfGames,
            focusedShelfItemIndex,
            focusedHeroGame
        ) {
            when {
                isSearchActive -> searchResults.getOrNull(searchFocusedIndex)
                isUtilityDockOpen -> currentFocusedShelfGames.getOrNull(
                    focusedShelfItemIndex.coerceIn(0, (currentFocusedShelfGames.size - 1).coerceAtLeast(0))
                )
                else -> focusedHeroGame
            }
        }

        LaunchedEffect(currentFocusedGame?.id, currentFocusedGame?.filePath) {
            onGameFocused(currentFocusedGame)
            onHighlightedAndroidPackageChanged(
                currentFocusedGame?.takeIf { it.isAndroidApp }?.filePath
            )
        }

        val latestBentoRows by rememberUpdatedState(bentoRows)
        val latestSearchActive by rememberUpdatedState(isSearchActive)
        val latestUtilityDockOpen by rememberUpdatedState(isUtilityDockOpen)
        val latestHeroGames by rememberUpdatedState(heroRibbonGames)
        val latestSearchResults by rememberUpdatedState(searchResults)
        val latestFocusedGame by rememberUpdatedState(currentFocusedGame)
        val latestHubState by rememberUpdatedState(hubState)
        val latestDualVisible by rememberUpdatedState(isDualCompanionVisible)

        LaunchedEffect(gridNavEvents, searchColumns) {
            gridNavEvents.collect { event ->
                if (latestHubState.activeSheet != HomeHubSheet.None) return@collect

                if (latestSearchActive) {
                    val total = latestSearchResults.size
                    if (total == 0) return@collect
                    when (event) {
                        GridNavEvent.MOVE_LEFT -> if (searchFocusedIndex > 0) searchFocusedIndex -= 1
                        GridNavEvent.MOVE_RIGHT -> if (searchFocusedIndex < total - 1) searchFocusedIndex += 1
                        GridNavEvent.MOVE_UP -> searchFocusedIndex = (searchFocusedIndex - searchColumns).coerceAtLeast(0)
                        GridNavEvent.MOVE_DOWN -> searchFocusedIndex = (searchFocusedIndex + searchColumns).coerceAtMost(total - 1)
                        GridNavEvent.PAGE_UP -> searchFocusedIndex = (searchFocusedIndex - searchColumns * 2).coerceAtLeast(0)
                        GridNavEvent.PAGE_DOWN -> searchFocusedIndex = (searchFocusedIndex + searchColumns * 2).coerceAtMost(total - 1)
                        GridNavEvent.CONFIRM -> latestSearchResults.getOrNull(searchFocusedIndex)?.let(onLaunchGame)
                    }
                    HapticHelper.performFocusTick(context, hapticsEnabled)
                    UiSoundEngine.play(UiSoundEffect.FOCUS_TICK, uiSoundsEnabled)
                    scrollGridWithLookahead(
                        gridState = searchGridState,
                        targetFlatIndex = searchFocusedIndex,
                        columns = searchColumns,
                        movingDown = event == GridNavEvent.MOVE_DOWN || event == GridNavEvent.PAGE_DOWN
                    )
                    return@collect
                }

                if (!latestUtilityDockOpen) {
                    val games = latestHeroGames
                    val totalRibbonItems = games.size + 1 // + trailing ALL CONSOLES plate
                    when (event) {
                        GridNavEvent.MOVE_LEFT -> {
                            if (heroFocusedIndex > 0) {
                                heroFocusedIndex -= 1
                                heroListState.animateScrollToItem(heroFocusedIndex)
                            }
                        }

                        GridNavEvent.MOVE_RIGHT -> {
                            if (heroFocusedIndex < totalRibbonItems - 1) {
                                heroFocusedIndex += 1
                                heroListState.animateScrollToItem(heroFocusedIndex)
                            }
                        }

                        GridNavEvent.PAGE_UP -> {
                            heroFocusedIndex = (heroFocusedIndex - 4).coerceAtLeast(0)
                            heroListState.animateScrollToItem(heroFocusedIndex)
                        }

                        GridNavEvent.PAGE_DOWN -> {
                            heroFocusedIndex = (heroFocusedIndex + 4).coerceAtMost(totalRibbonItems - 1)
                            heroListState.animateScrollToItem(heroFocusedIndex)
                        }

                        GridNavEvent.MOVE_DOWN -> {
                            if (!latestDualVisible) {
                                isUtilityDockOpen = true
                            }
                        }

                        GridNavEvent.MOVE_UP -> Unit

                        GridNavEvent.CONFIRM -> {
                            val selected = games.getOrNull(heroFocusedIndex)
                            if (selected != null) {
                                onLaunchGame(selected)
                            } else {
                                onNavigateToLibrary()
                            }
                            UiSoundEngine.play(UiSoundEffect.CONFIRM, uiSoundsEnabled)
                            return@collect
                        }
                    }
                    HapticHelper.performFocusTick(context, hapticsEnabled)
                    UiSoundEngine.play(UiSoundEffect.FOCUS_TICK, uiSoundsEnabled)
                    return@collect
                }

                val rows = latestBentoRows
                if (rows.isEmpty()) return@collect
                val safeRow = focusedRowIndex.coerceIn(0, rows.lastIndex)
                val row = rows[safeRow]
                val safeSlot = focusedSlotIndex.coerceIn(0, row.slots.lastIndex)
                val widget = row.slots[safeSlot].widget
                val shelfGames = shelfGamesFor(widget)

                when (event) {
                    GridNavEvent.MOVE_LEFT -> {
                        if (shelfGames.isNotEmpty() && focusedShelfItemIndex > 0) {
                            focusedShelfItemIndex -= 1
                        } else if (safeSlot > 0) {
                            focusedSlotIndex = safeSlot - 1
                            focusedShelfItemIndex = 0
                        }
                    }

                    GridNavEvent.MOVE_RIGHT -> {
                        if (shelfGames.isNotEmpty() && focusedShelfItemIndex < shelfGames.lastIndex) {
                            focusedShelfItemIndex += 1
                        } else if (safeSlot < row.slots.lastIndex) {
                            focusedSlotIndex = safeSlot + 1
                            focusedShelfItemIndex = 0
                        }
                    }

                    GridNavEvent.MOVE_UP -> {
                        if (safeRow > 0) {
                            focusedRowIndex = safeRow - 1
                            val targetRow = rows[focusedRowIndex]
                            focusedSlotIndex = safeSlot.coerceIn(0, targetRow.slots.lastIndex)
                            focusedShelfItemIndex = 0
                            listState.animateScrollToItem(focusedRowIndex)
                        } else {
                            isUtilityDockOpen = false
                            if (latestHubState.isEditMode) {
                                hubActions.onSetEditMode(false)
                            }
                        }
                    }

                    GridNavEvent.MOVE_DOWN -> {
                        if (safeRow < rows.lastIndex) {
                            focusedRowIndex = safeRow + 1
                            val targetRow = rows[focusedRowIndex]
                            focusedSlotIndex = safeSlot.coerceIn(0, targetRow.slots.lastIndex)
                            focusedShelfItemIndex = 0
                            listState.animateScrollToItem(focusedRowIndex)
                        }
                    }

                    GridNavEvent.PAGE_UP -> {
                        focusedRowIndex = (safeRow - 2).coerceAtLeast(0)
                        focusedSlotIndex = 0
                        focusedShelfItemIndex = 0
                        listState.animateScrollToItem(focusedRowIndex)
                    }

                    GridNavEvent.PAGE_DOWN -> {
                        focusedRowIndex = (safeRow + 2).coerceAtMost(rows.lastIndex)
                        focusedSlotIndex = 0
                        focusedShelfItemIndex = 0
                        listState.animateScrollToItem(focusedRowIndex)
                    }

                    GridNavEvent.CONFIRM -> {
                        if (shelfGames.isNotEmpty()) {
                            shelfGames.getOrNull(focusedShelfItemIndex.coerceIn(0, shelfGames.lastIndex))
                                ?.let(onLaunchGame)
                        } else {
                            when (widget.type) {
                                HomeWidgetType.WEATHER -> hubActions.onOpenSheet(HomeHubSheet.Weather)
                                HomeWidgetType.CALENDAR -> hubActions.onOpenSheet(HomeHubSheet.Calendar)
                                HomeWidgetType.QUICK_NOTES -> hubActions.onOpenSheet(HomeHubSheet.Notes)
                                HomeWidgetType.CLOCK_GREETING -> hubActions.onOpenSheet(HomeHubSheet.WidgetOptions(widget.id))
                                HomeWidgetType.RETRO_ACHIEVEMENTS -> onNavigateToTrophies()
                                HomeWidgetType.QUICK_ACTIONS -> onTriggerSurpriseMe(null)
                                HomeWidgetType.FAVORITE_APPS -> hubActions.onOpenSheet(HomeHubSheet.AddApp)
                                HomeWidgetType.PINNED_COLLECTION -> onOpenCollectionsManager()
                                HomeWidgetType.RECENT_GAMES,
                                HomeWidgetType.FAVORITE_GAMES -> onNavigateToLibrary()
                                HomeWidgetType.DEVICE_VITALS -> Unit
                            }
                        }
                        UiSoundEngine.play(UiSoundEffect.CONFIRM, uiSoundsEnabled)
                        return@collect
                    }
                }
                HapticHelper.performFocusTick(context, hapticsEnabled)
                UiSoundEngine.play(UiSoundEffect.FOCUS_TICK, uiSoundsEnabled)
            }
        }

        LaunchedEffect(pageShortcutEvents) {
            pageShortcutEvents.collect { action ->
                when (action) {
                    PageShortcutAction.SECONDARY_Y -> {
                        val game = latestFocusedGame ?: return@collect
                        if (game.isAndroidApp) {
                            onUnpinAndroidApp(game.filePath)
                        } else {
                            onToggleFavorite(game)
                        }
                    }

                    PageShortcutAction.TERTIARY_X -> onOpenCollectionsManager()
                }
            }
        }

        LaunchedEffect(quickActionBarRequestTick) {
            if (quickActionBarRequestTick > 0) {
                latestFocusedGame?.let(onOpenQuickActions)
            }
        }

        val widgetCallbacks = remember(hubActions, onLaunchGame, onOpenCollectionsManager, onScanLibrary, onNavigateToLibrary, onNavigateToTrophies) {
            HomeBentoCallbacks(
                onEnterEditMode = { hubActions.onSetEditMode(true) },
                onMoveWidget = hubActions.onMoveWidget,
                onCycleWidgetSize = hubActions.onCycleWidgetSize,
                onCycleWidgetTarget = hubActions.onCycleWidgetTarget,
                onRemoveWidget = hubActions.onRemoveWidget,
                onOpenWidgetOptions = { id -> hubActions.onOpenSheet(HomeHubSheet.WidgetOptions(id)) },
                onOpenWeatherSheet = { hubActions.onOpenSheet(HomeHubSheet.Weather) },
                onRefreshWeather = hubActions.onRefreshWeather,
                onOpenCalendarSheet = { hubActions.onOpenSheet(HomeHubSheet.Calendar) },
                onCalendarDayClick = hubActions.onCalendarDayClick,
                onShiftCalendarMonth = hubActions.onShiftCalendarMonth,
                onToggleCalendarReminder = hubActions.onToggleReminder,
                onClearCompletedReminders = hubActions.onClearCompletedReminders,
                onOpenNotesSheet = { hubActions.onOpenSheet(HomeHubSheet.Notes) },
                onToggleChecklistItem = hubActions.onToggleChecklistItem,
                onOpenAddAppPicker = { hubActions.onOpenSheet(HomeHubSheet.AddApp) },
                onLaunchGame = onLaunchGame,
                onFocusGameInShelf = { widgetId, itemIdx, _ ->
                    bentoRows.forEachIndexed { rIdx, r ->
                        r.slots.forEachIndexed { sIdx, slot ->
                            if (slot.widget.id == widgetId) {
                                focusedRowIndex = rIdx
                                focusedSlotIndex = sIdx
                                focusedShelfItemIndex = itemIdx
                            }
                        }
                    }
                },
                onTriggerSurpriseMe = { onTriggerSurpriseMe(null) },
                onOpenCollections = onOpenCollectionsManager,
                onScanLibrary = onScanLibrary,
                onOpenSearch = {
                    setSearchBarVisible(true)
                    onSetTextEditing(true)
                },
                onNavigateToLibrary = onNavigateToLibrary,
                onNavigateToTrophies = onNavigateToTrophies
            )
        }

        val osTheme = LocalKoreOsTheme.current
        val osAccent = osTheme.accent
        val reduceMotion = osTheme.reduceMotion

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = adaptiveLayout.screenHorizontalPadding.coerceAtMost(12.dp))
        ) {
            KoreExpandableSearchField(
                isExpanded = effectiveSearchBarVisible || isSearchActive,
                query = uiState.searchQuery,
                placeholder = "Search games across all consoles & apps…",
                onQueryChange = onSearchQueryChanged,
                onClose = {
                    setSearchBarVisible(false)
                    onSearchQueryChanged("")
                    focusManager.clearFocus()
                    keyboardController?.hide()
                    onSetTextEditing(false)
                },
                focusRequester = searchFocusRequester,
                inputTestTag = "home_search_input",
                accentColor = osAccent,
                onTextEditingChanged = onSetTextEditing,
                showVoiceButton = true,
                isVoiceListening = voiceSearchState is VoiceSearchState.Listening,
                onVoiceSearchClick = onVoiceSearchClick,
                voiceButtonTestTag = "home_voice_search_button",
                modifier = Modifier.padding(top = 2.dp)
            )

            if (isSearchActive) {
                if (searchResults.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "No games or pinned apps matched \"${uiState.searchQuery}\".",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                    }
                } else {
                    LazyVerticalGrid(
                        state = searchGridState,
                        columns = GridCells.Fixed(searchColumns),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(start = 8.dp, end = 8.dp, top = 6.dp, bottom = 36.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        itemsIndexed(searchResults, key = { _, g -> g.id }) { idx, game ->
                            GamePosterCard(
                                game = game,
                                consoleSystem = ConsoleCatalog.getBySlug(game.consoleSlug),
                                isHighlighted = idx == searchFocusedIndex,
                                hapticsEnabled = hapticsEnabled,
                                uiSoundsEnabled = uiSoundsEnabled,
                                onFocused = { searchFocusedIndex = idx },
                                onClick = {
                                    searchFocusedIndex = idx
                                    onLaunchGame(game)
                                }
                            )
                        }
                    }
                }
            } else {
                val content: @Composable (Boolean) -> Unit = { showDock ->
                    if (!showDock) {
                        HomeCinemaHeroStage(
                            heroGames = heroRibbonGames,
                            focusedIndex = heroFocusedIndex,
                            listState = heroListState,
                            isDualCompanionVisible = isDualCompanionVisible,
                            hapticsEnabled = hapticsEnabled,
                            uiSoundsEnabled = uiSoundsEnabled,
                            osAccent = osAccent,
                            reduceMotion = reduceMotion,
                            onFocusIndex = { heroFocusedIndex = it },
                            onLaunchGame = onLaunchGame,
                            onNavigateToLibrary = onNavigateToLibrary,
                            onTriggerSurpriseMe = onTriggerSurpriseMe,
                            onOpenUtilityDock = { isUtilityDockOpen = true },
                            onScanLibrary = onScanLibrary,
                            onNavigateToStorageSettings = onNavigateToStorageSettings
                        )
                    } else {
                        val allWidgetOrder = hubState.config.widgets
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .testTag("home_utility_dock")
                        ) {
                            // Slim Hardware Desk header strip
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 6.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = KoreOsIcons.Widgets,
                                    contentDescription = null,
                                    tint = osAccent,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "HARDWARE DESK",
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontFamily = SpaceGroteskDisplayFamily,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 0.8.sp
                                    ),
                                    color = TextPrimary
                                )
                                Spacer(Modifier.weight(1f))
                                EditToolbarPill(
                                    label = "Stage",
                                    icon = KoreOsIcons.Close,
                                    accent = osAccent,
                                    onClick = {
                                        isUtilityDockOpen = false
                                        if (hubState.isEditMode) {
                                            hubActions.onSetEditMode(false)
                                        }
                                    },
                                    modifier = Modifier.testTag("home_utility_dock_close")
                                )
                            }

                            AnimatedVisibility(visible = hubState.isEditMode) {
                                Surface(
                                    shape = KoreHardwareShapes.Panel,
                                    color = KoreConsoleTokens.GlassTop.copy(alpha = 0.90f),
                                    border = BorderStroke(1.dp, osAccent.copy(alpha = 0.45f)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 2.dp, bottom = 6.dp, start = 6.dp, end = 6.dp)
                                        .testTag("home_edit_toolbar")
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 8.dp, vertical = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        EditToolbarPill(
                                            label = "Add",
                                            icon = KoreOsIcons.Add,
                                            accent = osAccent,
                                            onClick = { hubActions.onOpenSheet(HomeHubSheet.AddWidget) },
                                            modifier = Modifier.testTag("home_edit_add_widget_button")
                                        )
                                        EditToolbarPill(
                                            label = "Presets",
                                            icon = KoreOsIcons.Sparkle,
                                            accent = LuminousIndigo,
                                            onClick = { hubActions.onOpenSheet(HomeHubSheet.Presets) },
                                            modifier = Modifier.testTag("home_edit_presets_button")
                                        )
                                        EditToolbarPill(
                                            label = if (hubState.config.useTransparentCards) "Glass On" else "Glass",
                                            icon = KoreOsIcons.Appearance,
                                            accent = if (hubState.config.useTransparentCards) osAccent else TextSecondary,
                                            onClick = hubActions.onToggleTransparentCards,
                                            modifier = Modifier.testTag("home_edit_glass_toggle")
                                        )
                                        Spacer(Modifier.weight(1f))
                                        KoreConsolePill(
                                            label = "Done",
                                            selected = true,
                                            accentColor = osAccent,
                                            containerColor = osAccent,
                                            contentColor = Color.Black,
                                            height = 30.dp,
                                            onClick = { hubActions.onSetEditMode(false) },
                                            modifier = Modifier.testTag("home_edit_done_button")
                                        )
                                    }
                                }
                            }

                            LazyColumn(
                                state = listState,
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                contentPadding = PaddingValues(start = 6.dp, end = 6.dp, top = 4.dp, bottom = 36.dp),
                                modifier = Modifier
                                    .fillMaxSize()
                                    .testTag("home_bento_grid")
                            ) {
                                itemsIndexed(
                                    items = bentoRows,
                                    key = { idx, row -> "row_${idx}_${row.slots.joinToString("_") { it.widget.id }}" }
                                ) { rowIdx, row ->
                                    val canMatchHeight = row.slots.size > 1 && row.slots.none { it.widget.type.usesLazyShelf() }
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .let { if (canMatchHeight) it.height(IntrinsicSize.Max) else it },
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.Top
                                    ) {
                                        row.slots.forEachIndexed { slotIdx, slot ->
                                            val w = slot.widget
                                            val globalIdx = allWidgetOrder.indexOfFirst { it.id == w.id }
                                            val isSlotFocused = !hubState.isEditMode &&
                                                rowIdx == focusedRowIndex &&
                                                slotIdx == focusedSlotIndex

                                            HomeBentoWidgetRenderer(
                                                widget = w,
                                                hubState = hubState,
                                                libraryState = uiState,
                                                raState = raState,
                                                telemetry = telemetry,
                                                showHiddenGames = showHiddenGames,
                                                isFocused = isSlotFocused,
                                                focusedShelfItemIndex = if (isSlotFocused) focusedShelfItemIndex else null,
                                                canMoveUp = globalIdx > 0,
                                                canMoveDown = globalIdx in 0 until allWidgetOrder.lastIndex,
                                                canRemove = allWidgetOrder.size > 1,
                                                callbacks = widgetCallbacks,
                                                modifier = Modifier
                                                    .weight(slot.weight)
                                                    .let { if (canMatchHeight) it.fillMaxHeight() else it }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                if (reduceMotion) {
                    content(isUtilityDockOpen)
                } else {
                    AnimatedContent(
                        targetState = isUtilityDockOpen,
                        transitionSpec = {
                            if (targetState) {
                                (slideInVertically(tween(220, easing = FastOutSlowInEasing)) { it / 6 } + fadeIn(tween(190))) togetherWith
                                    fadeOut(tween(140))
                            } else {
                                fadeIn(tween(180)) togetherWith
                                    (slideOutVertically(tween(180, easing = FastOutSlowInEasing)) { it / 8 } + fadeOut(tween(140)))
                            }
                        },
                        label = "home_stage_dock_transition",
                        modifier = Modifier.weight(1f).fillMaxWidth()
                    ) { showDock ->
                        content(showDock)
                    }
                }
            }
        }

        // 5-second Undo bar for widget removal, preset switch, or reset
        AnimatedVisibility(
            visible = hubState.undoBanner != null,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            val banner = hubState.undoBanner
            if (banner != null) {
                Surface(
                    shape = KoreHardwareShapes.Panel,
                    color = KoreConsoleTokens.GlassTop.copy(alpha = 0.92f),
                    border = BorderStroke(1.dp, osAccent.copy(alpha = 0.7f)),
                    modifier = Modifier.testTag("home_undo_banner")
                ) {
                    Row(
                        modifier = Modifier.padding(start = 14.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = banner.message,
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        TextButton(
                            onClick = hubActions.onUndoLastEdit,
                            modifier = Modifier.testTag("home_undo_button")
                        ) {
                            Text(
                                text = "UNDO",
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontFamily = JetBrainsMonoFamily,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = osAccent
                            )
                        }
                        IconButton(
                            onClick = hubActions.onDismissUndoBanner,
                            modifier = Modifier.testTag("home_undo_dismiss_button")
                        ) {
                            Icon(
                                imageVector = KoreOsIcons.Close,
                                contentDescription = "Dismiss undo notice",
                                tint = TextSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }

        HomeHubSheetHost(
            hubState = hubState,
            collections = uiState.collections,
            installedApps = uiState.installedApps,
            pinnedAndroidPackages = pinnedAndroidPackages,
            onDismiss = hubActions.onCloseSheet,
            onUpdateCityQuery = hubActions.onUpdateCityQuery,
            onSearchCities = hubActions.onSearchCities,
            onSelectCity = hubActions.onSelectCity,
            onUseGpsLocation = hubActions.onUseGpsLocation,
            onToggleWeatherUnits = hubActions.onToggleWeatherUnits,
            onRefreshWeather = hubActions.onRefreshWeather,
            onSelectCalendarDate = hubActions.onSelectCalendarDate,
            onShiftCalendarMonth = hubActions.onShiftCalendarMonth,
            onAddReminder = hubActions.onAddReminder,
            onToggleReminder = hubActions.onToggleReminder,
            onDeleteReminder = hubActions.onDeleteReminder,
            onClearCompletedReminders = hubActions.onClearCompletedReminders,
            onSetStartWeekOnMonday = hubActions.onSetStartWeekOnMonday,
            onSetSyncAndroidCalendar = hubActions.onSetSyncAndroidCalendar,
            onUpdateNoteText = hubActions.onUpdateNoteText,
            onAddChecklistItem = hubActions.onAddChecklistItem,
            onToggleChecklistItem = hubActions.onToggleChecklistItem,
            onDeleteChecklistItem = hubActions.onDeleteChecklistItem,
            onResetDailyChecklist = hubActions.onResetDailyChecklist,
            onSetAutoResetDailyChecklist = hubActions.onSetAutoResetDailyChecklist,
            onAddWidget = hubActions.onAddWidget,
            onApplyPreset = hubActions.onApplyPreset,
            onToggleTransparentCards = hubActions.onToggleTransparentCards,
            onResetHomeToDefault = hubActions.onResetToDefault,
            onUpdateClockPrefs = hubActions.onUpdateClockPrefs,
            onSetWidgetCollection = hubActions.onSetWidgetCollection,
            onTogglePinAndroidApp = onTogglePinAndroidApp,
            onOpenSheet = hubActions.onOpenSheet
        )
    }
}

@Composable
private fun HomeCinemaHeroStage(
    heroGames: List<GameEntity>,
    focusedIndex: Int,
    listState: androidx.compose.foundation.lazy.LazyListState,
    isDualCompanionVisible: Boolean,
    hapticsEnabled: Boolean,
    uiSoundsEnabled: Boolean,
    osAccent: Color,
    reduceMotion: Boolean,
    onFocusIndex: (Int) -> Unit,
    onLaunchGame: (GameEntity) -> Unit,
    onNavigateToLibrary: () -> Unit,
    onTriggerSurpriseMe: (excludeGameId: String?) -> Unit,
    onOpenUtilityDock: () -> Unit,
    onScanLibrary: () -> Unit,
    onNavigateToStorageSettings: () -> Unit
) {
    val context = LocalContext.current
    val focusedGame = heroGames.getOrNull(focusedIndex)
    val consoleSystem = remember(focusedGame?.consoleSlug) {
        focusedGame?.let { ConsoleCatalog.getBySlug(it.consoleSlug) }
    }
    val heroAccent = consoleSystem?.accentColorHex?.let(::consoleAccentColor) ?: osAccent
    val greeting = remember {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        when (hour) {
            in 5..11 -> "GOOD MORNING"
            in 12..16 -> "GOOD AFTERNOON"
            in 17..21 -> "GOOD EVENING"
            else -> "LATE NIGHT SESSION"
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Upper ~58% Full-Bleed Cinema Hero Showcase
        Box(
            modifier = Modifier
                .weight(0.58f)
                .fillMaxWidth()
                .testTag("home_cinema_hero")
        ) {
            if (focusedGame != null) {
                val heroArtUrl = focusedGame.boxartUrl ?: focusedGame.titleScreenUrl
                if (!heroArtUrl.isNullOrBlank()) {
                    val heroArtRequest = remember(heroArtUrl) {
                        ImageRequest.Builder(context)
                            .data(heroArtUrl)
                            .size(640, 640)
                            .crossfade(true)
                            .build()
                    }
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .fillMaxHeight()
                            .fillMaxWidth(0.52f)
                            .padding(end = 10.dp, top = 6.dp)
                    ) {
                        AsyncImage(
                            model = heroArtRequest,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxSize()
                                .alpha(0.58f)
                        )
                        // Soft horizontal carbon dissolve into hero typography
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.horizontalGradient(
                                        colorStops = arrayOf(
                                            0.0f to KoreConsoleTokens.CanvasBottom.copy(alpha = 0.94f),
                                            0.45f to KoreConsoleTokens.CanvasBottom.copy(alpha = 0.36f),
                                            1.0f to KoreConsoleTokens.CanvasBottom.copy(alpha = 0.14f)
                                        )
                                    )
                                )
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        colorStops = arrayOf(
                                            0.0f to KoreConsoleTokens.CanvasTop.copy(alpha = 0.25f),
                                            0.72f to Color.Transparent,
                                            1.0f to KoreConsoleTokens.CanvasBottom.copy(alpha = 0.96f)
                                        )
                                    )
                                )
                        )
                    }
                }

                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .widthIn(max = 540.dp)
                        .padding(start = 12.dp, end = 12.dp, bottom = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Eyebrow telemetry row
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            shape = KoreHardwareShapes.Tag,
                            color = heroAccent.copy(alpha = 0.20f),
                            border = BorderStroke(1.dp, heroAccent.copy(alpha = 0.72f))
                        ) {
                            Text(
                                text = consoleSystem?.shortBadge ?: focusedGame.consoleSlug.uppercase(Locale.US),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = JetBrainsMonoFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 10.sp
                                ),
                                color = heroAccent,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                        val statusTag = if (focusedGame.lastPlayedAt != null) "CONTINUE PLAYING" else "FEATURED"
                        val playTime = PlaytimeTracker.formatPlayTime(focusedGame.totalPlayTimeMs)
                        val telemetryLine = buildString {
                            append(statusTag)
                            if (playTime.isNotBlank()) {
                                append("  •  ")
                                append(playTime.uppercase(Locale.US))
                            }
                            if (focusedGame.launchCount > 0) {
                                append("  •  ")
                                append("${focusedGame.launchCount}X")
                            }
                        }
                        Text(
                            text = telemetryLine,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 10.5.sp,
                                letterSpacing = 0.7.sp,
                                fontFeatureSettings = "tnum"
                            ),
                            color = TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (focusedGame.raTotalAchievements > 0) {
                            Surface(
                                shape = KoreHardwareShapes.Tag,
                                color = HardcoreGold.copy(alpha = 0.14f),
                                border = BorderStroke(0.8.dp, HardcoreGold.copy(alpha = 0.48f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Icon(
                                        imageVector = KoreOsIcons.Trophies,
                                        contentDescription = null,
                                        tint = HardcoreGold,
                                        modifier = Modifier.size(11.dp)
                                    )
                                    Text(
                                        text = "${maxOf(focusedGame.raUnlockedHardcore, focusedGame.raUnlockedSoftcore)}/${focusedGame.raTotalAchievements}",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = JetBrainsMonoFamily,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            fontFeatureSettings = "tnum"
                                        ),
                                        color = HardcoreGold
                                    )
                                }
                            }
                        }
                    }

                    Text(
                        text = focusedGame.displayTitle,
                        style = MaterialTheme.typography.headlineLarge.copy(
                            fontFamily = SpaceGroteskDisplayFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 28.sp,
                            lineHeight = 33.sp,
                            letterSpacing = (-0.5).sp
                        ),
                        color = TextPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Primary Play/Resume hardware gate button
                        Surface(
                            shape = KoreHardwareShapes.Button,
                            color = heroAccent,
                            modifier = Modifier
                                .clip(KoreHardwareShapes.Button)
                                .clickable {
                                    HapticHelper.performConfirmClick(context, hapticsEnabled)
                                    UiSoundEngine.play(UiSoundEffect.CONFIRM, uiSoundsEnabled)
                                    onLaunchGame(focusedGame)
                                }
                                .testTag("home_resume_last_game_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(7.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .clip(KoreHardwareShapes.Keycap)
                                        .background(Color.Black.copy(alpha = 0.85f))
                                        .padding(horizontal = 5.dp, vertical = 1.dp)
                                ) {
                                    Text(
                                        text = "A",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = JetBrainsMonoFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 10.sp
                                        ),
                                        color = heroAccent
                                    )
                                }
                                Icon(
                                    imageVector = KoreOsIcons.Play,
                                    contentDescription = null,
                                    tint = Color.Black,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = if (focusedGame.lastPlayedAt != null) "RESUME" else "PLAY",
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontFamily = SpaceGroteskDisplayFamily,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 0.8.sp
                                    ),
                                    color = Color.Black
                                )
                            }
                        }

                        HeroSecondaryActionButton(
                            label = "LIBRARY",
                            icon = KoreOsIcons.Library,
                            accent = osAccent,
                            onClick = onNavigateToLibrary
                        )

                        HeroSecondaryActionButton(
                            label = "SURPRISE",
                            icon = KoreOsIcons.Sparkle,
                            accent = LuminousIndigo,
                            onClick = { onTriggerSurpriseMe(focusedGame.id) }
                        )

                        if (!isDualCompanionVisible) {
                            HeroSecondaryActionButton(
                                label = "DESK",
                                icon = KoreOsIcons.Widgets,
                                accent = osAccent,
                                onClick = onOpenUtilityDock,
                                modifier = Modifier.testTag("home_utility_dock_toggle")
                            )
                        }
                    }
                }
            } else {
                // Warm cozy sanctuary greeting when library is empty or browsing ALL CONSOLES
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .widthIn(max = 520.dp)
                        .padding(start = 12.dp, end = 12.dp, bottom = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "$greeting  •  KOREDS SANCTUARY",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 10.5.sp,
                            letterSpacing = 1.4.sp
                        ),
                        color = osAccent.copy(alpha = 0.86f)
                    )
                    Text(
                        text = if (heroGames.isEmpty()) "Welcome to KoreDS" else "All Consoles",
                        style = MaterialTheme.typography.headlineLarge.copy(
                            fontFamily = SpaceGroteskDisplayFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 28.sp
                        ),
                        color = TextPrimary
                    )
                    Text(
                        text = if (heroGames.isEmpty()) {
                            "Point KoreDS to your game library and settle into your dual-screen handheld console."
                        } else {
                            "Browse every platform, studio hardware silhouette, and full cover wall."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (heroGames.isEmpty()) {
                            HeroSecondaryActionButton(
                                label = "SCAN LIBRARY",
                                icon = KoreOsIcons.Sparkle,
                                accent = osAccent,
                                onClick = onScanLibrary
                            )
                            HeroSecondaryActionButton(
                                label = "STORAGE SETUP",
                                icon = KoreOsIcons.Storage,
                                accent = CloudEmerald,
                                onClick = onNavigateToStorageSettings
                            )
                        } else {
                            HeroSecondaryActionButton(
                                label = "OPEN LIBRARY",
                                icon = KoreOsIcons.Library,
                                accent = osAccent,
                                onClick = onNavigateToLibrary
                            )
                        }
                        if (!isDualCompanionVisible) {
                            HeroSecondaryActionButton(
                                label = "DESK",
                                icon = KoreOsIcons.Widgets,
                                accent = osAccent,
                                onClick = onOpenUtilityDock,
                                modifier = Modifier.testTag("home_utility_dock_toggle")
                            )
                        }
                    }
                }
            }
        }

        // Lower ~42% Frameless Horizontal Game Ribbon (Xbox Series / Switch 2 clean shelf)
        Column(
            modifier = Modifier
                .weight(0.42f)
                .fillMaxWidth()
                .testTag("home_hero_ribbon"),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = if (heroGames.any { it.lastPlayedAt != null }) "RECENT & FEATURED" else "GAME DECK",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 10.5.sp,
                        letterSpacing = 1.4.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = TextMuted
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (!isDualCompanionVisible) {
                        Text(
                            text = "↓ DESK",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 10.sp,
                                letterSpacing = 0.8.sp
                            ),
                            color = TextMuted.copy(alpha = 0.85f)
                        )
                    }
                    Text(
                        text = String.format(
                            Locale.US,
                            "%02d / %02d",
                            (focusedIndex + 1).coerceAtMost(heroGames.size + 1),
                            heroGames.size + 1
                        ),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 10.5.sp,
                            fontFeatureSettings = "tnum"
                        ),
                        color = osAccent.copy(alpha = 0.88f)
                    )
                }
            }

            BoxWithConstraints(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                val cardHeight = (maxHeight - 16.dp).coerceIn(96.dp, 188.dp)
                val cardWidth = (cardHeight * 0.74f).coerceIn(78.dp, 146.dp)
                LazyRow(
                    state = listState,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    itemsIndexed(heroGames, key = { _, g -> g.id }) { idx, game ->
                        val isFocusedItem = idx == focusedIndex
                        val itemAlpha by animateFloatAsState(
                            targetValue = if (isFocusedItem) 1.0f else 0.82f,
                            animationSpec = tween(if (reduceMotion) 0 else 160),
                            label = "hero_ribbon_alpha_${game.id}"
                        )
                        GamePosterCard(
                            game = game,
                            consoleSystem = ConsoleCatalog.getBySlug(game.consoleSlug),
                            isHighlighted = isFocusedItem,
                            hapticsEnabled = hapticsEnabled,
                            uiSoundsEnabled = uiSoundsEnabled,
                            pureArtMode = true,
                            cardHeight = cardHeight,
                            onFocused = { onFocusIndex(idx) },
                            onClick = {
                                if (isFocusedItem) {
                                    onLaunchGame(game)
                                } else {
                                    onFocusIndex(idx)
                                    onLaunchGame(game)
                                }
                            },
                            modifier = Modifier
                                .width(cardWidth)
                                .graphicsLayer { alpha = itemAlpha }
                        )
                    }

                    item(key = "home_all_consoles_plate") {
                        val isPlateFocused = focusedIndex == heroGames.size
                        val plateAlpha by animateFloatAsState(
                            targetValue = if (isPlateFocused) 1.0f else 0.82f,
                            animationSpec = tween(if (reduceMotion) 0 else 160),
                            label = "hero_all_consoles_alpha"
                        )
                        Box(
                            modifier = Modifier
                                .width(cardWidth)
                                .height(cardHeight)
                                .graphicsLayer { alpha = plateAlpha }
                                .koreConsoleFocusHalo(
                                    focused = isPlateFocused,
                                    shape = KoreHardwareShapes.ConsolePlate,
                                    accentColor = osAccent,
                                    focusedScale = 1.03f,
                                    restingBorderColor = Color.White.copy(alpha = 0.14f)
                                )
                                .clip(KoreHardwareShapes.ConsolePlate)
                                .background(
                                    Brush.verticalGradient(
                                        listOf(KoreConsoleTokens.GlassTop, KoreConsoleTokens.GlassBottom)
                                    )
                                )
                                .clickable {
                                    onFocusIndex(heroGames.size)
                                    onNavigateToLibrary()
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.padding(10.dp)
                            ) {
                                Icon(
                                    imageVector = KoreOsIcons.Library,
                                    contentDescription = "All Consoles",
                                    tint = if (isPlateFocused) osAccent else TextSecondary,
                                    modifier = Modifier.size(26.dp)
                                )
                                Text(
                                    text = "ALL\nCONSOLES",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = SpaceGroteskDisplayFamily,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 0.8.sp
                                    ),
                                    color = if (isPlateFocused) TextPrimary else TextSecondary,
                                    textAlign = TextAlign.Center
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
private fun HeroSecondaryActionButton(
    label: String,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = KoreHardwareShapes.Button
    Surface(
        shape = shape,
        color = KoreConsoleTokens.GlassTop.copy(alpha = 0.82f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
        modifier = modifier
            .clip(shape)
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(14.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = SpaceGroteskDisplayFamily,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.6.sp
                ),
                color = TextPrimary,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun EditToolbarPill(
    label: String,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = KoreHardwareShapes.Button
    Surface(
        shape = shape,
        color = ObsidianDeck,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
        modifier = modifier
            .clip(shape)
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(14.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontFamily = SpaceGroteskDisplayFamily,
                    fontWeight = FontWeight.Bold
                ),
                color = TextPrimary,
                maxLines = 1
            )
        }
    }
}
