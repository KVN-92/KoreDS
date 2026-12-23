package com.example.feature.home

import android.content.Context
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.LazyColumn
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DashboardCustomize
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Opacity
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.GameEntity
import com.example.data.scanner.InstalledAppInfo
import com.example.feature.library.LocalLibraryUiState
import com.example.feature.library.scrollGridWithLookahead
import com.example.feature.retroachievements.RetroAchievementsUiState
import com.example.feature.shell.GridNavEvent
import com.example.feature.shell.PageShortcutAction
import com.example.model.ConsoleCatalog
import com.example.system.HardwareTelemetrySnapshot
import com.example.system.VoiceSearchState
import com.example.ui.adaptive.KoreAdaptiveLayout
import com.example.ui.components.GamePosterCard
import com.example.ui.components.KoreConsoleIconPill
import com.example.ui.components.KoreConsolePill
import com.example.ui.components.KoreConsoleTokens
import com.example.ui.components.KoreExpandableSearchField
import com.example.ui.theme.LocalKoreOsTheme
import com.example.ui.theme.LuminousIndigo
import com.example.ui.theme.ObsidianDeck
import com.example.ui.theme.SlateCard
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextSecondary
import com.example.util.HapticHelper
import com.example.util.UiSoundEffect
import com.example.util.UiSoundEngine
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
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
            icon = if (searchActive) Icons.Default.Close else Icons.Default.Search,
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
            icon = if (isEditMode) Icons.Default.Check else Icons.Default.DashboardCustomize,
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
 * Reworked Customizable Bento Home Hub (Page 1 & Startup Default).
 *
 * - Responsive 2-column / 4-column Bento grid with Small, Medium, and Wide cards.
 * - Dual-screen partitioning with smooth single-screen fold-in of Companion/Auto widgets.
 * - Search (Y button shortcut) & Edit Home (long-press any widget) hoisted into the top pages bar.
 * - Seamless 2D controller D-pad / stick focus across Bento rows and poster shelves.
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

    fun shelfGamesFor(widget: HomeWidgetItem): List<GameEntity> = when (widget.type) {
        HomeWidgetType.RECENT_GAMES -> uiState.libraryStats.recentGames
        HomeWidgetType.FAVORITE_GAMES -> visibleGames
            .filter { it.isFavorite }
            .sortedBy { it.displayTitle.lowercase(Locale.US) }
        HomeWidgetType.FAVORITE_APPS -> visibleGames
            .filter { it.isAndroidApp }
            .sortedBy { it.displayTitle.lowercase(Locale.US) }
        HomeWidgetType.PINNED_COLLECTION -> {
            val collId = widget.collectionId ?: uiState.collections.firstOrNull()?.id
            if (collId == null) emptyList()
            else {
                val byId = visibleGames.associateBy { it.id }
                uiState.collectionGameRefs
                    .filter { it.collectionId == collId }
                    .mapNotNull { byId[it.gameId] }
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
    val searchGridState = rememberLazyGridState()

    var focusedRowIndex by rememberSaveable { mutableIntStateOf(0) }
    var focusedSlotIndex by rememberSaveable { mutableIntStateOf(0) }
    var focusedShelfItemIndex by rememberSaveable { mutableIntStateOf(0) }
    var searchFocusedIndex by rememberSaveable { mutableIntStateOf(0) }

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

        val currentFocusedGame: GameEntity? = remember(
            isSearchActive,
            searchResults,
            searchFocusedIndex,
            currentFocusedShelfGames,
            focusedShelfItemIndex
        ) {
            if (isSearchActive) {
                searchResults.getOrNull(searchFocusedIndex)
            } else {
                currentFocusedShelfGames.getOrNull(
                    focusedShelfItemIndex.coerceIn(0, (currentFocusedShelfGames.size - 1).coerceAtLeast(0))
                )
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
        val latestSearchResults by rememberUpdatedState(searchResults)
        val latestFocusedGame by rememberUpdatedState(currentFocusedGame)
        val latestHubState by rememberUpdatedState(hubState)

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

        val osAccent = LocalKoreOsTheme.current.accent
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

            AnimatedVisibility(visible = hubState.isEditMode) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = KoreConsoleTokens.GlassTop.copy(alpha = 0.86f),
                    border = BorderStroke(1.dp, osAccent.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 2.dp, bottom = 6.dp)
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
                            icon = Icons.Default.Add,
                            accent = osAccent,
                            onClick = { hubActions.onOpenSheet(HomeHubSheet.AddWidget) },
                            modifier = Modifier.testTag("home_edit_add_widget_button")
                        )
                        EditToolbarPill(
                            label = "Presets",
                            icon = Icons.Default.AutoAwesome,
                            accent = LuminousIndigo,
                            onClick = { hubActions.onOpenSheet(HomeHubSheet.Presets) },
                            modifier = Modifier.testTag("home_edit_presets_button")
                        )
                        EditToolbarPill(
                            label = if (hubState.config.useTransparentCards) "Glass On" else "Glass",
                            icon = Icons.Default.Opacity,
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
                val allWidgetOrder = hubState.config.widgets
                LazyColumn(
                    state = listState,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(start = 6.dp, end = 6.dp, top = 6.dp, bottom = 36.dp),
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

        // 5-second Undo pill bar for widget removal, preset switch, or reset
        AnimatedVisibility(
            visible = hubState.undoBanner != null,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            val banner = hubState.undoBanner
            if (banner != null) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = KoreConsoleTokens.GlassTop.copy(alpha = 0.90f),
                    border = BorderStroke(1.dp, osAccent.copy(alpha = 0.7f)),
                    tonalElevation = 8.dp,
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
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        TextButton(
                            onClick = hubActions.onUndoLastEdit,
                            modifier = Modifier.testTag("home_undo_button")
                        ) {
                            Text(
                                text = "UNDO",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                                color = osAccent
                            )
                        }
                        IconButton(
                            onClick = hubActions.onDismissUndoBanner,
                            modifier = Modifier.testTag("home_undo_dismiss_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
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
private fun EditToolbarPill(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(8.dp)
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
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(15.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = Color.White,
                maxLines = 1
            )
        }
    }
}
