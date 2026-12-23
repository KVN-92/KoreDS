package com.example.feature.emulator

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Upload
import androidx.compose.foundation.background
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.launcher.EmulatorAssignment
import com.example.data.launcher.EmulatorInventorySnapshot
import com.example.data.launcher.EmulatorRecommendationEngine
import com.example.data.launcher.ObtainiumEmulationPackCatalog
import com.example.data.launcher.ObtainiumPackSnapshot
import com.example.data.launcher.RecommendedEmulatorOption
import com.example.data.launcher.ResolutionSource
import com.example.data.launcher.SmartEmulatorResolver
import com.example.data.local.ConsoleOverrideEntity
import com.example.data.local.GameEntity
import com.example.feature.settings.SettingsActionButton
import com.example.feature.settings.SettingsActionButtonStyle
import com.example.feature.shell.GridNavEvent
import com.example.model.ConsoleCatalog
import com.example.model.SecondScreenLaunchPolicy
import com.example.ui.adaptive.KoreAdaptiveLayout
import com.example.ui.components.KoreConsoleIconPill
import com.example.ui.components.KoreConsolePill
import com.example.ui.components.KoreConsoleTokens
import com.example.ui.theme.AlertCrimson
import com.example.ui.theme.CloudEmerald
import com.example.ui.theme.HardcoreGold
import com.example.ui.theme.KoreAmber
import com.example.ui.theme.LocalKoreOsTheme
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.util.HapticHelper
import com.example.util.UiSoundEffect
import com.example.util.UiSoundEngine
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.launch

internal enum class EmulatorManagerZone {
    TOP_ACTION_BAR,
    CONSOLE_LIST,
    DETAIL_PANE
}

private data class DetailCursorRow(
    val colCount: Int,
    val onActivateCol: (Int) -> Unit
)

private sealed class ManagerListItem(val key: String) {
    data class ManufacturerHeader(val manufacturer: String) : ManagerListItem("mfg_$manufacturer")
    data class ConsoleRow(val summary: ConsoleEmulatorRowSummary, val flatRowIndex: Int) :
        ManagerListItem("console_${summary.system.slug}")
}

/**
 * Dedicated controller-first Emulator & RetroArch Core Manager screen opened from Settings.
 *
 * Uses KoreDS's deterministic `gridNavEvents` 3-zone controller state machine:
 * - `CONSOLE_LIST`: D-pad Up/Down steps consoles (Up at row 0 reaches `TOP_ACTION_BAR`),
 *   D-pad Right enters `DETAIL_PANE`, Confirm opens `UnifiedEmulatorPickerDialog`.
 * - `DETAIL_PANE`: D-pad navigates Change / Reset Auto, 2nd-screen policy pills, and per-game
 *   override Edit / Auto buttons; D-pad Left from col 0 returns to `CONSOLE_LIST`.
 * - `TOP_ACTION_BAR`: D-pad Left/Right steps Back, Auto-Scan, Inspector, Reset All, Export JSON,
 *   Import JSON, and Pack Sync; D-pad Down returns to `CONSOLE_LIST`.
 */
@Composable
fun EmulatorManagerScreen(
    allGames: List<GameEntity>,
    consoleOverrides: Map<String, ConsoleOverrideEntity>,
    inventory: EmulatorInventorySnapshot,
    isScanningEmulators: Boolean,
    focusedConsoleSlug: String,
    activeFilter: EmulatorManagerFilter,
    shortcutEvent: Pair<Long, EmulatorManagerShortcut>?,
    isDualScreenModeActive: Boolean,
    hapticsEnabled: Boolean,
    adaptiveLayout: KoreAdaptiveLayout,
    onFocusedConsoleChanged: (String) -> Unit,
    onFilterSelected: (EmulatorManagerFilter) -> Unit,
    onConsumeShortcut: () -> Unit,
    onRescanNow: () -> Unit,
    onAssignConsoleEmulator: (slug: String, assignment: EmulatorAssignment) -> Unit,
    onResetConsoleToAuto: (slug: String) -> Unit,
    onSetSecondScreenPolicy: (slug: String, policy: SecondScreenLaunchPolicy) -> Unit,
    onCycleSecondScreenPolicy: (slug: String) -> Unit,
    onAssignGameEmulator: (game: GameEntity, assignment: EmulatorAssignment) -> Unit,
    onResetGameToAuto: (game: GameEntity) -> Unit,
    onResetAllOverrides: () -> Unit,
    onExportConfigJson: () -> Unit,
    onImportConfigJson: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    packSnapshot: ObtainiumPackSnapshot = ObtainiumPackSnapshot.empty(),
    isRefreshingObtainiumPack: Boolean = false,
    onRefreshObtainiumPack: () -> Unit = {},
    onConfirmRetroArchCore: (String) -> Unit = {},
    onRevokeConfirmedCore: (String) -> Unit = {},
    onClearConfirmedCores: () -> Unit = {},
    onExternalInstallAction: () -> Unit = {},
    uiSoundsEnabled: Boolean = true,
    gridNavEvents: SharedFlow<GridNavEvent> = remember { MutableSharedFlow() },
    letterJumpEvents: SharedFlow<Int> = remember { MutableSharedFlow() },
    onSetTextEditing: (Boolean) -> Unit = {},
    onRegisterSubZoneBackHandler: (((() -> Boolean)?) -> Unit) = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    val topBarScrollState = rememberScrollState()

    val allRows = remember(allGames, consoleOverrides, inventory, isDualScreenModeActive) {
        EmulatorManagerDomain.buildAllConsoleRows(
            allGames = allGames,
            overrides = consoleOverrides,
            inventory = inventory,
            isDualScreenActive = isDualScreenModeActive
        )
    }
    val filteredRows = remember(allRows, activeFilter) {
        EmulatorManagerDomain.filterRows(allRows, activeFilter)
    }
    val groupedSections = remember(filteredRows) {
        EmulatorManagerDomain.groupByManufacturer(filteredRows)
    }

    val flatListItems = remember(groupedSections) {
        val result = mutableListOf<ManagerListItem>()
        var consoleCounter = 0
        groupedSections.forEach { section ->
            result.add(ManagerListItem.ManufacturerHeader(section.manufacturer))
            section.rows.forEach { row ->
                result.add(ManagerListItem.ConsoleRow(row, consoleCounter))
                consoleCounter++
            }
        }
        result
    }
    val orderedConsoleSlugs = remember(flatListItems) {
        flatListItems.filterIsInstance<ManagerListItem.ConsoleRow>().map { it.summary.system.slug }
    }
    val slugToLazyIndex = remember(flatListItems) {
        buildMap {
            flatListItems.forEachIndexed { idx, item ->
                if (item is ManagerListItem.ConsoleRow) {
                    put(item.summary.system.slug, idx)
                }
            }
        }
    }

    val focusedSummary = remember(allRows, filteredRows, focusedConsoleSlug) {
        filteredRows.firstOrNull { it.system.slug == focusedConsoleSlug }
            ?: filteredRows.firstOrNull()
            ?: allRows.firstOrNull { it.system.slug == focusedConsoleSlug }
            ?: allRows.firstOrNull()
    }

    var pickerConsoleSlug by remember { mutableStateOf<String?>(null) }
    var pickerTargetGame by remember { mutableStateOf<GameEntity?>(null) }
    var showInspectorDialog by remember { mutableStateOf(false) }
    var showConfirmResetAll by remember { mutableStateOf(false) }
    var showConfirmImportJson by remember { mutableStateOf(false) }

    var activeZone by remember {
        mutableStateOf(
            if (orderedConsoleSlugs.isNotEmpty()) {
                EmulatorManagerZone.CONSOLE_LIST
            } else {
                EmulatorManagerZone.TOP_ACTION_BAR
            }
        )
    }
    var topBarCol by remember { mutableIntStateOf(1) } // Default on Auto-Scan when entering top bar
    var detailRow by remember { mutableIntStateOf(0) }
    var detailCol by remember { mutableIntStateOf(0) }
    var isSplitPaneActive by remember { mutableStateOf(true) }

    val scrollConsoleIntoView: (String) -> Unit = { slug ->
        val lazyIdx = slugToLazyIndex[slug]
        if (lazyIdx != null) {
            scope.launch {
                val viewport = listState.layoutInfo.viewportSize.height
                val centerOffset = -(viewport / 3).coerceAtLeast(0)
                runCatching { listState.animateScrollToItem(lazyIdx, centerOffset) }
            }
        }
    }

    // Keep focused slug and active zone valid when switching L2/R2 filter pills or scanning
    LaunchedEffect(activeFilter, orderedConsoleSlugs) {
        if (orderedConsoleSlugs.isEmpty()) {
            activeZone = EmulatorManagerZone.TOP_ACTION_BAR
        } else {
            if (focusedConsoleSlug !in orderedConsoleSlugs) {
                onFocusedConsoleChanged(orderedConsoleSlugs.first())
            }
            if (activeZone == EmulatorManagerZone.TOP_ACTION_BAR && orderedConsoleSlugs.isNotEmpty()) {
                // Keep user in TOP_ACTION_BAR if they explicitly navigated there, unless focusedSummary was null
            }
        }
    }

    // Build deterministic detail pane rows for both split landscape and compact focused strip
    val detailCursorRows: List<DetailCursorRow> = remember(
        focusedSummary,
        isSplitPaneActive,
        isDualScreenModeActive
    ) {
        val summary = focusedSummary ?: return@remember emptyList()
        val slug = summary.system.slug
        val hasManualConsoleOverride = summary.consoleOverride?.hasManualEmulatorOverride == true
        if (isSplitPaneActive) {
            buildList {
                // Row 0: Change [+ Reset Auto if manual]
                add(
                    DetailCursorRow(
                        colCount = if (hasManualConsoleOverride) 2 else 1,
                        onActivateCol = { col ->
                            if (col == 0) {
                                pickerTargetGame = null
                                pickerConsoleSlug = slug
                            } else {
                                onResetConsoleToAuto(slug)
                            }
                        }
                    )
                )
                // Row 1: 2nd-Screen Launch Policy Pills (Smart, Release, Overlay)
                val policies = SecondScreenLaunchPolicy.entries
                add(
                    DetailCursorRow(
                        colCount = policies.size,
                        onActivateCol = { col ->
                            policies.getOrNull(col)?.let { policy ->
                                onSetSecondScreenPolicy(slug, policy)
                            }
                        }
                    )
                )
                // Rows 2+: Per-game overrides (Edit, Auto)
                summary.perGameOverrides.forEach { game ->
                    add(
                        DetailCursorRow(
                            colCount = 2,
                            onActivateCol = { col ->
                                if (col == 0) {
                                    pickerTargetGame = game
                                    pickerConsoleSlug = game.consoleSlug
                                } else {
                                    onResetGameToAuto(game)
                                }
                            }
                        )
                    )
                }
            }
        } else {
            // Compact focused strip above console list
            val stripColCount = when {
                hasManualConsoleOverride -> 2
                isDualScreenModeActive -> 2
                else -> 1
            }
            listOf(
                DetailCursorRow(
                    colCount = stripColCount,
                    onActivateCol = { col ->
                        if (col == 0) {
                            pickerTargetGame = null
                            pickerConsoleSlug = slug
                        } else if (hasManualConsoleOverride) {
                            onResetConsoleToAuto(slug)
                        } else if (isDualScreenModeActive) {
                            onCycleSecondScreenPolicy(slug)
                        }
                    }
                )
            )
        }
    }

    LaunchedEffect(detailCursorRows, activeZone) {
        if (activeZone == EmulatorManagerZone.DETAIL_PANE) {
            if (detailCursorRows.isEmpty()) {
                activeZone = if (orderedConsoleSlugs.isNotEmpty()) {
                    EmulatorManagerZone.CONSOLE_LIST
                } else {
                    EmulatorManagerZone.TOP_ACTION_BAR
                }
            } else {
                detailRow = detailRow.coerceIn(0, detailCursorRows.lastIndex)
                detailCol = detailCol.coerceIn(0, (detailCursorRows[detailRow].colCount - 1).coerceAtLeast(0))
            }
        }
    }

    val handleSubZoneBack: () -> Boolean = {
        if (activeZone != EmulatorManagerZone.CONSOLE_LIST && orderedConsoleSlugs.isNotEmpty()) {
            activeZone = EmulatorManagerZone.CONSOLE_LIST
            HapticHelper.performFocusTick(context, hapticsEnabled)
            UiSoundEngine.play(UiSoundEffect.BACK, uiSoundsEnabled)
            true
        } else {
            false
        }
    }

    val currentSubZoneBackState = rememberUpdatedState(handleSubZoneBack)
    SideEffect {
        onRegisterSubZoneBackHandler { currentSubZoneBackState.value() }
    }
    DisposableEffect(Unit) {
        onDispose {
            onRegisterSubZoneBackHandler(null)
        }
    }

    BackHandler {
        if (!handleSubZoneBack()) {
            onClose()
        }
    }

    // Handle controller shortcuts dispatched by MainActivity / ControllerInputRouter
    LaunchedEffect(shortcutEvent) {
        val event = shortcutEvent ?: return@LaunchedEffect
        val targetSlug = focusedSummary?.system?.slug
        when (event.second) {
            EmulatorManagerShortcut.RESET_FOCUSED_TO_AUTO -> {
                if (targetSlug != null) {
                    HapticHelper.performFocusTick(context, hapticsEnabled)
                    UiSoundEngine.play(UiSoundEffect.CONFIRM, uiSoundsEnabled)
                    onResetConsoleToAuto(targetSlug)
                }
            }
            EmulatorManagerShortcut.SECONDARY_ACTION_Y -> {
                HapticHelper.performFocusTick(context, hapticsEnabled)
                UiSoundEngine.play(UiSoundEffect.CONFIRM, uiSoundsEnabled)
                if (isDualScreenModeActive && targetSlug != null) {
                    onCycleSecondScreenPolicy(targetSlug)
                } else {
                    showInspectorDialog = true
                }
            }
            EmulatorManagerShortcut.JUMP_TO_ACTION_BAR -> {
                activeZone = EmulatorManagerZone.TOP_ACTION_BAR
                topBarCol = 1
                HapticHelper.performFocusTick(context, hapticsEnabled)
                UiSoundEngine.play(UiSoundEffect.FOCUS_TICK, uiSoundsEnabled)
            }
        }
        onConsumeShortcut()
    }

    val activateTopBarAction: (Int) -> Unit = { col ->
        when (col) {
            0 -> onClose()
            1 -> if (!isScanningEmulators) onRescanNow()
            2 -> showInspectorDialog = true
            3 -> showConfirmResetAll = true
            4 -> onExportConfigJson()
            5 -> showConfirmImportJson = true
            6 -> if (!isRefreshingObtainiumPack) onRefreshObtainiumPack()
        }
    }

    val hasSubModal = pickerConsoleSlug != null ||
        showInspectorDialog ||
        showConfirmResetAll ||
        showConfirmImportJson

    val currentHasSubModalState = rememberUpdatedState(hasSubModal)
    val currentSlugsState = rememberUpdatedState(orderedConsoleSlugs)
    val currentFocusedSummaryState = rememberUpdatedState(focusedSummary)
    val currentDetailRowsState = rememberUpdatedState(detailCursorRows)
    val currentIsSplitState = rememberUpdatedState(isSplitPaneActive)
    val currentActivateTopBarState = rememberUpdatedState(activateTopBarAction)

    LaunchedEffect(gridNavEvents) {
        gridNavEvents.collect { event ->
            if (currentHasSubModalState.value) return@collect
            val slugs = currentSlugsState.value
            val summary = currentFocusedSummaryState.value
            val detailRows = currentDetailRowsState.value

            when (activeZone) {
                EmulatorManagerZone.TOP_ACTION_BAR -> {
                    when (event) {
                        GridNavEvent.MOVE_LEFT -> {
                            if (topBarCol > 0) {
                                topBarCol -= 1
                                if (topBarCol <= 1) {
                                    scope.launch { runCatching { topBarScrollState.animateScrollTo(0) } }
                                }
                                HapticHelper.performFocusTick(context, hapticsEnabled)
                                UiSoundEngine.play(UiSoundEffect.FOCUS_TICK, uiSoundsEnabled)
                            }
                        }
                        GridNavEvent.MOVE_RIGHT -> {
                            if (topBarCol < 6) {
                                topBarCol += 1
                                if (topBarCol >= 4) {
                                    scope.launch {
                                        runCatching { topBarScrollState.animateScrollTo(topBarScrollState.maxValue) }
                                    }
                                }
                                HapticHelper.performFocusTick(context, hapticsEnabled)
                                UiSoundEngine.play(UiSoundEffect.FOCUS_TICK, uiSoundsEnabled)
                            }
                        }
                        GridNavEvent.MOVE_DOWN -> {
                            if (slugs.isNotEmpty()) {
                                activeZone = EmulatorManagerZone.CONSOLE_LIST
                                val targetSlug = summary?.system?.slug?.takeIf { it in slugs } ?: slugs.first()
                                onFocusedConsoleChanged(targetSlug)
                                scrollConsoleIntoView(targetSlug)
                                HapticHelper.performFocusTick(context, hapticsEnabled)
                                UiSoundEngine.play(UiSoundEffect.FOCUS_TICK, uiSoundsEnabled)
                            }
                        }
                        GridNavEvent.CONFIRM -> {
                            HapticHelper.performFocusTick(context, hapticsEnabled)
                            UiSoundEngine.play(UiSoundEffect.CONFIRM, uiSoundsEnabled)
                            currentActivateTopBarState.value(topBarCol)
                        }
                        GridNavEvent.MOVE_UP,
                        GridNavEvent.PAGE_UP,
                        GridNavEvent.PAGE_DOWN -> Unit
                    }
                }

                EmulatorManagerZone.CONSOLE_LIST -> {
                    if (slugs.isEmpty()) {
                        activeZone = EmulatorManagerZone.TOP_ACTION_BAR
                        return@collect
                    }
                    val curIdx = slugs.indexOf(summary?.system?.slug).takeIf { it >= 0 } ?: 0
                    when (event) {
                        GridNavEvent.MOVE_UP -> {
                            if (curIdx > 0) {
                                val nextSlug = slugs[curIdx - 1]
                                onFocusedConsoleChanged(nextSlug)
                                scrollConsoleIntoView(nextSlug)
                            } else {
                                activeZone = EmulatorManagerZone.TOP_ACTION_BAR
                            }
                            HapticHelper.performFocusTick(context, hapticsEnabled)
                            UiSoundEngine.play(UiSoundEffect.FOCUS_TICK, uiSoundsEnabled)
                        }
                        GridNavEvent.MOVE_DOWN -> {
                            val nextIdx = if (curIdx < slugs.lastIndex) curIdx + 1 else 0
                            if (nextIdx != curIdx) {
                                val nextSlug = slugs[nextIdx]
                                onFocusedConsoleChanged(nextSlug)
                                scrollConsoleIntoView(nextSlug)
                                HapticHelper.performFocusTick(context, hapticsEnabled)
                                UiSoundEngine.play(UiSoundEffect.FOCUS_TICK, uiSoundsEnabled)
                            }
                        }
                        GridNavEvent.MOVE_RIGHT -> {
                            if (detailRows.isNotEmpty()) {
                                activeZone = EmulatorManagerZone.DETAIL_PANE
                                detailRow = 0
                                detailCol = 0
                                HapticHelper.performFocusTick(context, hapticsEnabled)
                                UiSoundEngine.play(UiSoundEffect.FOCUS_TICK, uiSoundsEnabled)
                            }
                        }
                        GridNavEvent.PAGE_UP -> {
                            val nextIdx = (curIdx - 5).coerceAtLeast(0)
                            if (nextIdx != curIdx) {
                                val nextSlug = slugs[nextIdx]
                                onFocusedConsoleChanged(nextSlug)
                                scrollConsoleIntoView(nextSlug)
                                HapticHelper.performFocusTick(context, hapticsEnabled)
                            }
                        }
                        GridNavEvent.PAGE_DOWN -> {
                            val nextIdx = (curIdx + 5).coerceAtMost(slugs.lastIndex)
                            if (nextIdx != curIdx) {
                                val nextSlug = slugs[nextIdx]
                                onFocusedConsoleChanged(nextSlug)
                                scrollConsoleIntoView(nextSlug)
                                HapticHelper.performFocusTick(context, hapticsEnabled)
                            }
                        }
                        GridNavEvent.CONFIRM -> {
                            val targetSlug = summary?.system?.slug ?: slugs[curIdx]
                            HapticHelper.performFocusTick(context, hapticsEnabled)
                            UiSoundEngine.play(UiSoundEffect.CONFIRM, uiSoundsEnabled)
                            onFocusedConsoleChanged(targetSlug)
                            pickerTargetGame = null
                            pickerConsoleSlug = targetSlug
                        }
                        GridNavEvent.MOVE_LEFT -> Unit
                    }
                }

                EmulatorManagerZone.DETAIL_PANE -> {
                    if (detailRows.isEmpty()) {
                        activeZone = if (slugs.isNotEmpty()) {
                            EmulatorManagerZone.CONSOLE_LIST
                        } else {
                            EmulatorManagerZone.TOP_ACTION_BAR
                        }
                        return@collect
                    }
                    val safeRow = detailRow.coerceIn(0, detailRows.lastIndex)
                    val curRowModel = detailRows[safeRow]
                    val safeCol = detailCol.coerceIn(0, (curRowModel.colCount - 1).coerceAtLeast(0))

                    when (event) {
                        GridNavEvent.MOVE_LEFT -> {
                            if (safeCol > 0) {
                                detailRow = safeRow
                                detailCol = safeCol - 1
                                HapticHelper.performFocusTick(context, hapticsEnabled)
                                UiSoundEngine.play(UiSoundEffect.FOCUS_TICK, uiSoundsEnabled)
                            } else if (slugs.isNotEmpty()) {
                                activeZone = EmulatorManagerZone.CONSOLE_LIST
                                HapticHelper.performFocusTick(context, hapticsEnabled)
                                UiSoundEngine.play(UiSoundEffect.FOCUS_TICK, uiSoundsEnabled)
                            }
                        }
                        GridNavEvent.MOVE_RIGHT -> {
                            if (safeCol < curRowModel.colCount - 1) {
                                detailRow = safeRow
                                detailCol = safeCol + 1
                                HapticHelper.performFocusTick(context, hapticsEnabled)
                                UiSoundEngine.play(UiSoundEffect.FOCUS_TICK, uiSoundsEnabled)
                            }
                        }
                        GridNavEvent.MOVE_UP -> {
                            if (safeRow > 0) {
                                val nextRow = safeRow - 1
                                detailRow = nextRow
                                detailCol = safeCol.coerceIn(0, (detailRows[nextRow].colCount - 1).coerceAtLeast(0))
                            } else {
                                activeZone = EmulatorManagerZone.TOP_ACTION_BAR
                            }
                            HapticHelper.performFocusTick(context, hapticsEnabled)
                            UiSoundEngine.play(UiSoundEffect.FOCUS_TICK, uiSoundsEnabled)
                        }
                        GridNavEvent.MOVE_DOWN -> {
                            if (safeRow < detailRows.lastIndex) {
                                val nextRow = safeRow + 1
                                detailRow = nextRow
                                detailCol = safeCol.coerceIn(0, (detailRows[nextRow].colCount - 1).coerceAtLeast(0))
                                HapticHelper.performFocusTick(context, hapticsEnabled)
                                UiSoundEngine.play(UiSoundEffect.FOCUS_TICK, uiSoundsEnabled)
                            } else if (!currentIsSplitState.value && slugs.isNotEmpty()) {
                                activeZone = EmulatorManagerZone.CONSOLE_LIST
                                HapticHelper.performFocusTick(context, hapticsEnabled)
                                UiSoundEngine.play(UiSoundEffect.FOCUS_TICK, uiSoundsEnabled)
                            }
                        }
                        GridNavEvent.PAGE_UP -> {
                            detailRow = 0
                            detailCol = 0
                            HapticHelper.performFocusTick(context, hapticsEnabled)
                        }
                        GridNavEvent.PAGE_DOWN -> {
                            detailRow = detailRows.lastIndex
                            detailCol = 0
                            HapticHelper.performFocusTick(context, hapticsEnabled)
                        }
                        GridNavEvent.CONFIRM -> {
                            HapticHelper.performFocusTick(context, hapticsEnabled)
                            UiSoundEngine.play(UiSoundEffect.CONFIRM, uiSoundsEnabled)
                            curRowModel.onActivateCol(safeCol)
                        }
                    }
                }
            }
        }
    }

    val osAccent = LocalKoreOsTheme.current.accent
    val isTopBarActive = activeZone == EmulatorManagerZone.TOP_ACTION_BAR

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = adaptiveLayout.screenHorizontalPadding, vertical = 8.dp)
            .testTag("emulator_manager_screen")
    ) {
        // 1. Sticky Compact Top Action Bar (jumpable via D-pad Up or Start / Menu)
        val actionBarShape = RoundedCornerShape(14.dp)
        Surface(
            shape = actionBarShape,
            color = Color.Transparent,
            border = BorderStroke(
                width = if (isTopBarActive) 1.5.dp else 1.dp,
                color = if (isTopBarActive) osAccent.copy(alpha = 0.78f) else Color.White.copy(alpha = 0.10f)
            ),
            modifier = Modifier
                .fillMaxWidth()
                .clip(actionBarShape)
                .background(
                    Brush.verticalGradient(
                        listOf(
                            KoreConsoleTokens.GlassTop.copy(alpha = 0.82f),
                            KoreConsoleTokens.GlassBottom.copy(alpha = 0.90f)
                        )
                    )
                )
                .testTag("emulator_manager_action_bar")
        ) {
            Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val isBackHighlighted = isTopBarActive && topBarCol == 0
                    KoreConsoleIconPill(
                        icon = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back to Settings",
                        selected = isBackHighlighted,
                        accentColor = osAccent,
                        onClick = onClose,
                        size = 34.dp,
                        modifier = Modifier.testTag("emulator_manager_back_button")
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Smart Emulator Manager",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${inventory.installedStandalone.size + inventory.installedRetroArch.size} emulators • ${inventory.detectedCores.size} RA cores • ${allRows.count { it.hasAnyManualOverride }} manual",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(topBarScrollState),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    KoreConsolePill(
                        label = if (isScanningEmulators) "Scanning…" else "Auto-Scan",
                        icon = Icons.Default.Refresh,
                        selected = isTopBarActive && topBarCol == 1,
                        enabled = !isScanningEmulators,
                        accentColor = osAccent,
                        onClick = {
                            activeZone = EmulatorManagerZone.TOP_ACTION_BAR
                            topBarCol = 1
                            HapticHelper.performFocusTick(context, hapticsEnabled)
                            onRescanNow()
                        },
                        height = 32.dp,
                        modifier = Modifier.testTag("manager_autoscan_button")
                    )
                    KoreConsolePill(
                        label = "Inspector",
                        icon = Icons.Default.Info,
                        selected = isTopBarActive && topBarCol == 2,
                        accentColor = osAccent,
                        onClick = {
                            activeZone = EmulatorManagerZone.TOP_ACTION_BAR
                            topBarCol = 2
                            HapticHelper.performFocusTick(context, hapticsEnabled)
                            showInspectorDialog = true
                        },
                        height = 32.dp,
                        modifier = Modifier.testTag("manager_inspector_button")
                    )
                    KoreConsolePill(
                        label = "Reset All",
                        icon = Icons.Default.RestartAlt,
                        selected = isTopBarActive && topBarCol == 3,
                        accentColor = osAccent,
                        onClick = {
                            activeZone = EmulatorManagerZone.TOP_ACTION_BAR
                            topBarCol = 3
                            HapticHelper.performFocusTick(context, hapticsEnabled)
                            showConfirmResetAll = true
                        },
                        height = 32.dp,
                        modifier = Modifier.testTag("manager_reset_all_button")
                    )
                    KoreConsolePill(
                        label = "Export JSON",
                        icon = Icons.Default.Upload,
                        selected = isTopBarActive && topBarCol == 4,
                        accentColor = osAccent,
                        onClick = {
                            activeZone = EmulatorManagerZone.TOP_ACTION_BAR
                            topBarCol = 4
                            HapticHelper.performFocusTick(context, hapticsEnabled)
                            onExportConfigJson()
                        },
                        height = 32.dp,
                        modifier = Modifier.testTag("manager_export_json_button")
                    )
                    KoreConsolePill(
                        label = "Import JSON",
                        icon = Icons.Default.Download,
                        selected = isTopBarActive && topBarCol == 5,
                        accentColor = osAccent,
                        onClick = {
                            activeZone = EmulatorManagerZone.TOP_ACTION_BAR
                            topBarCol = 5
                            HapticHelper.performFocusTick(context, hapticsEnabled)
                            showConfirmImportJson = true
                        },
                        height = 32.dp,
                        modifier = Modifier.testTag("manager_import_json_button")
                    )
                    KoreConsolePill(
                        label = if (isRefreshingObtainiumPack) "Syncing…" else "Pack ${packSnapshot.versionTag}",
                        icon = Icons.Default.Refresh,
                        selected = isTopBarActive && topBarCol == 6,
                        enabled = !isRefreshingObtainiumPack,
                        accentColor = osAccent,
                        onClick = {
                            activeZone = EmulatorManagerZone.TOP_ACTION_BAR
                            topBarCol = 6
                            HapticHelper.performFocusTick(context, hapticsEnabled)
                            onRefreshObtainiumPack()
                        },
                        height = 32.dp,
                        modifier = Modifier.testTag("manager_refresh_pack_button")
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // 2. Filter Pills Row (LB / RB switchable, also supports L2 / R2)
        val filterCounts = remember(allRows) {
            EmulatorManagerFilter.entries.associateWith { filter ->
                EmulatorManagerDomain.filterCount(allRows, filter)
            }
        }
        com.example.feature.settings.SettingsTopPillsBar(
            items = EmulatorManagerFilter.entries,
            selectedItem = activeFilter,
            labelFor = { it.label },
            countFor = { filterCounts[it] },
            testTagFor = { "manager_filter_${it.name.lowercase()}" },
            onSelect = { filter ->
                HapticHelper.performFocusTick(context, hapticsEnabled)
                onFilterSelected(filter)
            },
            showShoulderBadges = true,
            accentColor = osAccent
        )

        Spacer(modifier = Modifier.height(8.dp))

        // 3. Adaptive Split (16:9 & Swapped 31:27 >= 560.dp) vs Single Vertical List (Narrow Portrait)
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            val useSplitLayout = maxWidth >= 560.dp
            SideEffect {
                isSplitPaneActive = useSplitLayout
            }

            val consoleListComposable: @Composable (Modifier) -> Unit = { listModifier ->
                if (flatListItems.isEmpty()) {
                    val emptyShape = RoundedCornerShape(14.dp)
                    Surface(
                        shape = emptyShape,
                        color = KoreConsoleTokens.GlassTop.copy(alpha = 0.72f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.10f)),
                        modifier = listModifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(20.dp),
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Default.AutoAwesome,
                                contentDescription = null,
                                tint = osAccent,
                                modifier = Modifier.size(32.dp)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = if (allRows.isEmpty()) {
                                    "No consoles with indexed games yet"
                                } else {
                                    "No consoles match '${activeFilter.label}'"
                                },
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = if (allRows.isEmpty()) {
                                    "Scan your ROM folders on Home so KoreDS can show emulator assignments for your consoles."
                                } else {
                                    "Press L1 / R1 or tap All to view your ${allRows.size} populated console(s)."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        state = listState,
                        modifier = listModifier.testTag("emulator_manager_console_list"),
                        contentPadding = PaddingValues(bottom = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        itemsIndexed(flatListItems, key = { _, item -> item.key }) { _, item ->
                            when (item) {
                                is ManagerListItem.ManufacturerHeader -> {
                                    Text(
                                        text = item.manufacturer.uppercase(),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = osAccent,
                                        modifier = Modifier.padding(top = 6.dp, start = 4.dp, bottom = 2.dp)
                                    )
                                }
                                is ManagerListItem.ConsoleRow -> {
                                    val summary = item.summary
                                    val slug = summary.system.slug
                                    val isSelectedRow = focusedSummary?.system?.slug == slug
                                    val isHighlightedRow =
                                        activeZone == EmulatorManagerZone.CONSOLE_LIST && isSelectedRow

                                    ConsoleEmulatorManagerRow(
                                        summary = summary,
                                        isSelectedInPane = isSelectedRow,
                                        isControllerHighlighted = isHighlightedRow,
                                        hapticsEnabled = hapticsEnabled,
                                        onClick = {
                                            activeZone = EmulatorManagerZone.CONSOLE_LIST
                                            onFocusedConsoleChanged(slug)
                                            pickerTargetGame = null
                                            pickerConsoleSlug = slug
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (useSplitLayout) {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    consoleListComposable(
                        Modifier
                            .weight(0.52f)
                            .fillMaxHeight()
                    )
                    if (focusedSummary != null) {
                        ConsoleEmulatorDetailPane(
                            summary = focusedSummary,
                            inventory = inventory,
                            packSnapshot = packSnapshot,
                            isDualScreenModeActive = isDualScreenModeActive,
                            hapticsEnabled = hapticsEnabled,
                            highlightedRowCol = if (activeZone == EmulatorManagerZone.DETAIL_PANE) {
                                detailRow to detailCol
                            } else {
                                null
                            },
                            onOpenConsolePicker = {
                                activeZone = EmulatorManagerZone.DETAIL_PANE
                                detailRow = 0
                                detailCol = 0
                                pickerTargetGame = null
                                pickerConsoleSlug = focusedSummary.system.slug
                            },
                            onResetConsoleToAuto = {
                                activeZone = EmulatorManagerZone.DETAIL_PANE
                                detailRow = 0
                                detailCol = 0
                                onResetConsoleToAuto(focusedSummary.system.slug)
                            },
                            onSetSecondScreenPolicy = { policy ->
                                activeZone = EmulatorManagerZone.DETAIL_PANE
                                detailRow = 1
                                detailCol = SecondScreenLaunchPolicy.entries.indexOf(policy).coerceAtLeast(0)
                                onSetSecondScreenPolicy(focusedSummary.system.slug, policy)
                            },
                            onOpenGamePicker = { game ->
                                pickerTargetGame = game
                                pickerConsoleSlug = game.consoleSlug
                            },
                            onResetGameToAuto = onResetGameToAuto,
                            onConfirmRetroArchCore = onConfirmRetroArchCore,
                            onExternalInstallAction = onExternalInstallAction,
                            modifier = Modifier
                                .weight(0.48f)
                                .fillMaxHeight()
                        )
                    }
                }
            } else {
                Column(modifier = Modifier.fillMaxSize()) {
                    if (focusedSummary != null) {
                        PortraitFocusedConsoleStrip(
                            summary = focusedSummary,
                            isDualScreenModeActive = isDualScreenModeActive,
                            highlightedCol = if (activeZone == EmulatorManagerZone.DETAIL_PANE) {
                                detailCol
                            } else {
                                null
                            },
                            onChangeEmulator = {
                                activeZone = EmulatorManagerZone.DETAIL_PANE
                                detailRow = 0
                                detailCol = 0
                                pickerTargetGame = null
                                pickerConsoleSlug = focusedSummary.system.slug
                            },
                            onResetToAuto = { onResetConsoleToAuto(focusedSummary.system.slug) },
                            onCycleSecondScreen = { onCycleSecondScreenPolicy(focusedSummary.system.slug) }
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                    }
                    consoleListComposable(
                        Modifier
                            .fillMaxWidth()
                            .weight(1f)
                    )
                }
            }
        }
    }

    // Unified Tabbed Picker Modal (Console or Per-Game)
    val activePickerSlug = pickerConsoleSlug
    if (activePickerSlug != null) {
        val activeGame = pickerTargetGame
        UnifiedEmulatorPickerDialog(
            consoleSlug = activePickerSlug,
            consoleOverride = consoleOverrides[activePickerSlug],
            inventory = inventory,
            targetGame = activeGame,
            isMissingAlert = false,
            packSnapshot = packSnapshot,
            isDualScreenActive = isDualScreenModeActive,
            hapticsEnabled = hapticsEnabled,
            uiSoundsEnabled = uiSoundsEnabled,
            maxContentHeight = adaptiveLayout.maxDialogListHeight,
            gridNavEvents = gridNavEvents,
            letterJumpEvents = letterJumpEvents,
            onSetTextEditing = onSetTextEditing,
            onConfirmRetroArchCore = onConfirmRetroArchCore,
            onRevokeConfirmedCore = onRevokeConfirmedCore,
            onRescanNow = onRescanNow,
            onExternalInstallAction = onExternalInstallAction,
            onSelectAssignment = { assignment, _ ->
                if (activeGame != null) {
                    onAssignGameEmulator(activeGame, assignment)
                } else {
                    onAssignConsoleEmulator(activePickerSlug, assignment)
                }
                pickerConsoleSlug = null
                pickerTargetGame = null
            },
            onDismiss = {
                pickerConsoleSlug = null
                pickerTargetGame = null
            }
        )
    }

    if (showInspectorDialog) {
        EmulatorInspectorDialog(
            inventory = inventory,
            isScanning = isScanningEmulators,
            packSnapshot = packSnapshot,
            maxContentHeight = adaptiveLayout.maxDialogListHeight,
            hapticsEnabled = hapticsEnabled,
            gridNavEvents = gridNavEvents,
            onRevokeConfirmedCore = onRevokeConfirmedCore,
            onClearConfirmedCores = onClearConfirmedCores,
            onExternalInstallAction = onExternalInstallAction,
            onRescanNow = onRescanNow,
            onDismiss = {
                showInspectorDialog = false
            }
        )
    }

    if (showConfirmResetAll) {
        SafeConfirmActionDialog(
            title = "Reset All Emulator Overrides?",
            message = "This clears every manual per-console and per-game override so all ${ConsoleCatalog.supportedRomSystems.size} systems return to Smart Auto-Match.",
            confirmLabel = "Reset All",
            testTagPrefix = "confirm_reset_all",
            hapticsEnabled = hapticsEnabled,
            gridNavEvents = gridNavEvents,
            onConfirm = onResetAllOverrides,
            onDismiss = {
                showConfirmResetAll = false
            }
        )
    }

    if (showConfirmImportJson) {
        SafeConfirmActionDialog(
            title = "Import emulators.json?",
            message = "This applies console rules, per-game overrides, RetroArch core choices, and 2nd-screen settings from emulators.json in your KoreDS Root.",
            confirmLabel = "Import",
            testTagPrefix = "confirm_import_json",
            hapticsEnabled = hapticsEnabled,
            gridNavEvents = gridNavEvents,
            onConfirm = onImportConfigJson,
            onDismiss = {
                showConfirmImportJson = false
            }
        )
    }
}

@Composable
private fun ConsoleEmulatorManagerRow(
    summary: ConsoleEmulatorRowSummary,
    isSelectedInPane: Boolean,
    isControllerHighlighted: Boolean,
    hapticsEnabled: Boolean,
    onClick: () -> Unit
) {
    val context = LocalContext.current
    val osAccent = LocalKoreOsTheme.current.accent
    val accent = remember(summary.system.accentColorHex) { Color(summary.system.accentColorHex) }
    val scale by animateFloatAsState(
        targetValue = if (isControllerHighlighted) 1.015f else 1f,
        animationSpec = tween(120),
        label = "emu_row_focus_scale"
    )

    val statusColor = when (summary.resolved.resolutionSource) {
        ResolutionSource.PER_CONSOLE_OVERRIDE,
        ResolutionSource.PER_GAME_OVERRIDE -> HardcoreGold
        ResolutionSource.SMART_AUTO_MATCH -> osAccent
        ResolutionSource.AUTO_FALLBACK -> KoreAmber
        ResolutionSource.UNASSIGNED -> AlertCrimson
    }

    val rowShape = RoundedCornerShape(14.dp)
    Surface(
        shape = rowShape,
        color = Color.Transparent,
        border = BorderStroke(
            width = if (isControllerHighlighted) 2.dp else 1.dp,
            color = when {
                isControllerHighlighted -> accent
                isSelectedInPane -> accent.copy(alpha = 0.55f)
                else -> Color.White.copy(alpha = 0.10f)
            }
        ),
        shadowElevation = if (isControllerHighlighted) 8.dp else 0.dp,
        modifier = Modifier
            .fillMaxWidth()
            .scale(scale)
            .clip(rowShape)
            .background(
                when {
                    isControllerHighlighted -> Brush.horizontalGradient(
                        listOf(accent.copy(alpha = 0.24f), KoreConsoleTokens.GlassBottom.copy(alpha = 0.90f))
                    )
                    isSelectedInPane -> Brush.verticalGradient(
                        listOf(KoreConsoleTokens.GlassTop.copy(alpha = 0.92f), KoreConsoleTokens.GlassBottom.copy(alpha = 0.94f))
                    )
                    else -> Brush.verticalGradient(
                        listOf(KoreConsoleTokens.GlassTop.copy(alpha = 0.72f), KoreConsoleTokens.GlassBottom.copy(alpha = 0.86f))
                    )
                }
            )
            .heightIn(min = 64.dp)
            .clickable {
                HapticHelper.performFocusTick(context, hapticsEnabled)
                onClick()
            }
            .testTag("manager_console_row_${summary.system.slug}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = accent.copy(alpha = 0.2f),
                border = BorderStroke(1.dp, accent.copy(alpha = 0.6f))
            ) {
                Text(
                    text = summary.system.shortBadge,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = accent,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = summary.system.displayName,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (summary.gameCount > 0) {
                        Text(
                            text = "${summary.gameCount}",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                    }
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = summary.resolved.displayName,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (summary.resolved.isInstalled) TextPrimary.copy(alpha = 0.88f) else KoreAmber,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (summary.perGameOverrides.isNotEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = HardcoreGold.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, HardcoreGold.copy(alpha = 0.45f))
                        ) {
                            Text(
                                text = "${summary.perGameOverrides.size} game",
                                style = MaterialTheme.typography.labelSmall,
                                color = HardcoreGold,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = statusColor.copy(alpha = 0.18f),
                        border = BorderStroke(1.dp, statusColor.copy(alpha = 0.55f))
                    ) {
                        Text(
                            text = summary.resolved.resolutionSource.badgeLabel,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = statusColor,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
                Text(
                    text = "${summary.installedMatchCount} ready",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (summary.installedMatchCount > 0) CloudEmerald else TextSecondary
                )
            }
        }
    }
}

@Composable
private fun ConsoleEmulatorDetailPane(
    summary: ConsoleEmulatorRowSummary,
    inventory: EmulatorInventorySnapshot,
    packSnapshot: ObtainiumPackSnapshot = ObtainiumPackSnapshot.empty(),
    isDualScreenModeActive: Boolean,
    hapticsEnabled: Boolean,
    highlightedRowCol: Pair<Int, Int>?,
    onOpenConsolePicker: () -> Unit,
    onResetConsoleToAuto: () -> Unit,
    onSetSecondScreenPolicy: (SecondScreenLaunchPolicy) -> Unit,
    onOpenGamePicker: (GameEntity) -> Unit,
    onResetGameToAuto: (GameEntity) -> Unit,
    onConfirmRetroArchCore: (String) -> Unit = {},
    onExternalInstallAction: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val osAccent = LocalKoreOsTheme.current.accent
    val accent = remember(summary.system.accentColorHex) { Color(summary.system.accentColorHex) }
    val resolved = summary.resolved
    val recPlan = remember(summary.system.slug, inventory, packSnapshot, isDualScreenModeActive) {
        if (!resolved.isInstalled) {
            EmulatorRecommendationEngine.buildRecommendations(
                consoleSlug = summary.system.slug,
                inventory = inventory,
                packSnapshot = packSnapshot,
                isDualScreenActive = isDualScreenModeActive
            )
        } else {
            null
        }
    }
    val isDetailFocused = highlightedRowCol != null
    val paneShape = RoundedCornerShape(16.dp)

    Surface(
        shape = paneShape,
        color = Color.Transparent,
        border = BorderStroke(
            width = if (isDetailFocused) 1.75.dp else 1.dp,
            color = if (isDetailFocused) accent else accent.copy(alpha = 0.42f)
        ),
        modifier = modifier
            .clip(paneShape)
            .background(
                Brush.verticalGradient(
                    listOf(
                        KoreConsoleTokens.GlassTop.copy(alpha = 0.84f),
                        KoreConsoleTokens.GlassBottom.copy(alpha = 0.92f)
                    )
                )
            )
            .testTag("emulator_manager_detail_pane")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = accent.copy(alpha = 0.22f),
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.6f))
                ) {
                    Text(
                        text = summary.system.shortBadge,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = accent,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = summary.system.displayName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${summary.system.manufacturer} • ${summary.gameCount} ROM(s) • ${summary.installedMatchCount} installed match(es)",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )
                }
            }

            // Active Assignment Card
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = KoreConsoleTokens.GlassBottom.copy(alpha = 0.72f),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "ACTIVE TARGET (${resolved.resolutionSource.badgeLabel})",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = accent
                    )
                    Text(
                        text = resolved.displayName,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                    Text(
                        text = resolved.matchReason,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (resolved.isInstalled) CloudEmerald else KoreAmber
                    )
                    resolved.packageName?.let { pkg ->
                        Text(
                            text = "Package: $pkg • Recipe: ${resolved.launchRecipe.name}",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    resolved.retroArchCoreName?.let { core ->
                        Text(
                            text = "RetroArch Core: $core",
                            style = MaterialTheme.typography.labelSmall,
                            color = osAccent,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            if (recPlan != null && recPlan.hasAnyRecommendation) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("detail_recommended_to_install"),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "RECOMMENDED TO INSTALL",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = KoreAmber
                    )
                    recPlan.orderedTopOptions.forEach { option ->
                        when (option) {
                            is RecommendedEmulatorOption.StandaloneObtainium -> {
                                RecommendedStandaloneCard(
                                    option = option,
                                    isObtainiumInstalled = inventory.isObtainiumInstalled,
                                    accent = accent,
                                    compact = true,
                                    onAddInObtainium = {
                                        launchObtainiumAppInstall(
                                            context = context,
                                            entry = option.entry,
                                            isObtainiumInstalled = inventory.isObtainiumInstalled,
                                            onExternalAction = onExternalInstallAction
                                        )
                                    },
                                    onOpenOfficialRelease = {
                                        launchExternalUrl(
                                            context = context,
                                            url = option.entry.url,
                                            onExternalAction = onExternalInstallAction
                                        )
                                    }
                                )
                            }
                            is RecommendedEmulatorOption.RetroArchCoreOption -> {
                                RecommendedRetroArchCoreCard(
                                    option = option,
                                    isObtainiumInstalled = inventory.isObtainiumInstalled,
                                    accent = accent,
                                    compact = true,
                                    onOpenRetroArch = {
                                        launchRetroArchApp(
                                            context = context,
                                            retroArchPackage = inventory.preferredRetroArch?.variant?.packageName,
                                            onExternalAction = onExternalInstallAction
                                        )
                                    },
                                    onConfirmInstalled = { onConfirmRetroArchCore(option.coreFileName) },
                                    onGetRetroArch = {
                                        val entry = option.retroArchObtainiumEntry
                                        if (entry != null) {
                                            launchObtainiumAppInstall(
                                                context = context,
                                                entry = entry,
                                                isObtainiumInstalled = inventory.isObtainiumInstalled,
                                                onExternalAction = onExternalInstallAction
                                            )
                                        } else {
                                            launchExternalUrl(
                                                context = context,
                                                url = ObtainiumEmulationPackCatalog.OBTAINIUM_RELEASES_URL,
                                                onExternalAction = onExternalInstallAction
                                            )
                                        }
                                    }
                                )
                            }
                        }
                    }
                    ObtainiumPackAttributionFooter(
                        packVersionTag = packSnapshot.versionTag,
                        isObtainiumInstalled = inventory.isObtainiumInstalled,
                        onOpenFullPack = {
                            launchExternalUrl(
                                context = context,
                                url = ObtainiumEmulationPackCatalog.OBTAINIUM_RELEASES_URL,
                                onExternalAction = onExternalInstallAction
                            )
                        },
                        onGetObtainium = {
                            launchExternalUrl(
                                context = context,
                                url = ObtainiumEmulationPackCatalog.OBTAINIUM_APP_URL,
                                onExternalAction = onExternalInstallAction
                            )
                        }
                    )
                }
            }

            val isChangeHighlighted = highlightedRowCol == (0 to 0)
            val isResetHighlighted = highlightedRowCol == (0 to 1)
            val hasManualOverride = summary.consoleOverride?.hasManualEmulatorOverride == true

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SettingsActionButton(
                    label = "Change",
                    icon = Icons.Default.SwapHoriz,
                    style = SettingsActionButtonStyle.PRIMARY,
                    isSubFocused = isChangeHighlighted,
                    accentColor = accent,
                    onClick = {
                        HapticHelper.performFocusTick(context, hapticsEnabled)
                        onOpenConsolePicker()
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(42.dp)
                        .testTag("detail_change_emulator_button")
                )
                SettingsActionButton(
                    label = "Reset Auto",
                    icon = Icons.Default.AutoAwesome,
                    style = SettingsActionButtonStyle.SECONDARY,
                    enabled = hasManualOverride,
                    isSubFocused = isResetHighlighted,
                    accentColor = osAccent,
                    onClick = {
                        HapticHelper.performFocusTick(context, hapticsEnabled)
                        onResetConsoleToAuto()
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(42.dp)
                        .testTag("detail_reset_auto_button")
                )
            }

            // AYN Thor 2nd-Screen Launch Policy Override
            HorizontalDivider(color = Color.White.copy(alpha = 0.08f))
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = if (isDualScreenModeActive) {
                        "AYN THOR 2ND-SCREEN LAUNCH POLICY"
                    } else {
                        "DUAL-SCREEN LAUNCH POLICY (OPTIONAL)"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = TextSecondary
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    SecondScreenLaunchPolicy.entries.forEachIndexed { idx, policy ->
                        val isChosen = summary.secondScreenPolicy == policy
                        val isPolicyHighlighted = highlightedRowCol == (1 to idx)
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = when {
                                isPolicyHighlighted -> accent.copy(alpha = 0.3f)
                                isChosen -> accent.copy(alpha = 0.22f)
                                else -> KoreConsoleTokens.GlassTop.copy(alpha = 0.65f)
                            },
                            border = BorderStroke(
                                width = when {
                                    isPolicyHighlighted -> 2.dp
                                    isChosen -> 1.5.dp
                                    else -> 1.dp
                                },
                                color = when {
                                    isPolicyHighlighted -> Color.White
                                    isChosen -> accent
                                    else -> Color.White.copy(alpha = 0.12f)
                                }
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 40.dp)
                                .clickable {
                                    HapticHelper.performFocusTick(context, hapticsEnabled)
                                    onSetSecondScreenPolicy(policy)
                                }
                                .testTag("policy_${summary.system.slug}_${policy.name.lowercase()}")
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = when (policy) {
                                        SecondScreenLaunchPolicy.AUTO -> "Smart"
                                        SecondScreenLaunchPolicy.RELEASE_SECOND_SCREEN -> "Release"
                                        SecondScreenLaunchPolicy.KEEP_COMPANION_OVERLAY -> "Overlay"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = if (isChosen || isPolicyHighlighted) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isChosen || isPolicyHighlighted) accent else TextPrimary
                                )
                            }
                        }
                    }
                }
                Text(
                    text = if (resolved.releasesSecondScreen) {
                        "Currently releases bottom screen to emulator on launch."
                    } else {
                        "Currently keeps KoreDS Companion overlay available on launch."
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary
                )
            }

            // Per-Game Overrides Audit List
            if (summary.perGameOverrides.isNotEmpty()) {
                HorizontalDivider(color = Color.White.copy(alpha = 0.08f))
                Text(
                    text = "PER-GAME OVERRIDES (${summary.perGameOverrides.size})",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = HardcoreGold
                )
                summary.perGameOverrides.forEachIndexed { gameIdx, game ->
                    val rowIndex = 2 + gameIdx
                    val isEditHighlighted = highlightedRowCol == (rowIndex to 0)
                    val isAutoHighlighted = highlightedRowCol == (rowIndex to 1)
                    val isRowHighlighted = isEditHighlighted || isAutoHighlighted
                    val gameResolved = remember(game, summary.consoleOverride, inventory, isDualScreenModeActive) {
                        SmartEmulatorResolver.resolveForGame(
                            game = game,
                            consoleOverride = summary.consoleOverride,
                            inventory = inventory,
                            isDualScreenActive = isDualScreenModeActive
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = KoreConsoleTokens.GlassBottom.copy(alpha = 0.72f),
                        border = BorderStroke(
                            width = if (isRowHighlighted) 1.5.dp else 1.dp,
                            color = if (isRowHighlighted) HardcoreGold else HardcoreGold.copy(alpha = 0.35f)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = game.title,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = gameResolved.displayName,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = HardcoreGold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            KoreConsolePill(
                                label = "Edit",
                                selected = isEditHighlighted,
                                accentColor = osAccent,
                                onClick = { onOpenGamePicker(game) },
                                height = 32.dp
                            )
                            KoreConsolePill(
                                label = "Auto",
                                selected = isAutoHighlighted,
                                accentColor = osAccent,
                                onClick = { onResetGameToAuto(game) },
                                height = 32.dp
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PortraitFocusedConsoleStrip(
    summary: ConsoleEmulatorRowSummary,
    isDualScreenModeActive: Boolean,
    highlightedCol: Int?,
    onChangeEmulator: () -> Unit,
    onResetToAuto: () -> Unit,
    onCycleSecondScreen: () -> Unit
) {
    val osAccent = LocalKoreOsTheme.current.accent
    val accent = remember(summary.system.accentColorHex) { Color(summary.system.accentColorHex) }
    val isStripFocused = highlightedCol != null
    val stripShape = RoundedCornerShape(12.dp)
    Surface(
        shape = stripShape,
        color = Color.Transparent,
        border = BorderStroke(
            width = if (isStripFocused) 1.75.dp else 1.dp,
            color = if (isStripFocused) accent else accent.copy(alpha = 0.45f)
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clip(stripShape)
            .background(
                Brush.verticalGradient(
                    listOf(
                        KoreConsoleTokens.GlassTop.copy(alpha = 0.85f),
                        KoreConsoleTokens.GlassBottom.copy(alpha = 0.92f)
                    )
                )
            )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${summary.system.shortBadge}: ${summary.resolved.displayName}",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${summary.resolved.matchReason} • 2nd: ${summary.secondScreenPolicy.label}",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            KoreConsolePill(
                label = "Pick",
                selected = highlightedCol == 0 || highlightedCol == null,
                accentColor = accent,
                onClick = onChangeEmulator,
                height = 34.dp
            )
            if (summary.consoleOverride?.hasManualEmulatorOverride == true) {
                KoreConsolePill(
                    label = "Auto",
                    selected = highlightedCol == 1,
                    accentColor = osAccent,
                    onClick = onResetToAuto,
                    height = 34.dp
                )
            } else if (isDualScreenModeActive) {
                KoreConsolePill(
                    label = "2nd",
                    selected = highlightedCol == 1,
                    accentColor = osAccent,
                    onClick = onCycleSecondScreen,
                    height = 34.dp
                )
            }
        }
    }
}
