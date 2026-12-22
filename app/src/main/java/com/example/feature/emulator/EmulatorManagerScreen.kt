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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.launcher.EmulatorAssignment
import com.example.data.launcher.EmulatorInventorySnapshot
import com.example.data.launcher.ResolutionSource
import com.example.data.launcher.SmartEmulatorResolver
import com.example.data.local.ConsoleOverrideEntity
import com.example.data.local.GameEntity
import com.example.feature.shell.GridNavEvent
import com.example.model.SecondScreenLaunchPolicy
import com.example.ui.adaptive.KoreAdaptiveLayout
import com.example.ui.theme.CloudEmerald
import com.example.ui.theme.HardcoreGold
import com.example.ui.theme.KoreAmber
import com.example.ui.theme.KoreCyan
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
 *   and Import JSON; D-pad Down returns to `CONSOLE_LIST`.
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

    val allRows = remember(allGames, consoleOverrides, inventory) {
        EmulatorManagerDomain.buildAllConsoleRows(allGames, consoleOverrides, inventory)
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
                            if (topBarCol < 5) {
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

    val isTopBarActive = activeZone == EmulatorManagerZone.TOP_ACTION_BAR

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = adaptiveLayout.screenHorizontalPadding, vertical = 8.dp)
            .testTag("emulator_manager_screen")
    ) {
        // 1. Sticky Compact Top Action Bar (jumpable via D-pad Up or Start / Menu)
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(
                width = if (isTopBarActive) 1.5.dp else 1.dp,
                color = if (isTopBarActive) {
                    KoreCyan.copy(alpha = 0.7f)
                } else {
                    MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
                }
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("emulator_manager_action_bar")
        ) {
            Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val isBackHighlighted = isTopBarActive && topBarCol == 0
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (isBackHighlighted) KoreCyan.copy(alpha = 0.2f) else Color.Transparent,
                        border = if (isBackHighlighted) BorderStroke(2.dp, KoreCyan) else null
                    ) {
                        IconButton(
                            onClick = onClose,
                            modifier = Modifier.testTag("emulator_manager_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back to Settings",
                                tint = if (isBackHighlighted) KoreCyan else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Smart Emulator Manager",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${inventory.installedStandalone.size + inventory.installedRetroArch.size} emulators • ${inventory.detectedCores.size} RA cores • ${allRows.count { it.hasAnyManualOverride }} manual",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(topBarScrollState),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val isScanHighlighted = isTopBarActive && topBarCol == 1
                    FilledTonalButton(
                        onClick = {
                            activeZone = EmulatorManagerZone.TOP_ACTION_BAR
                            topBarCol = 1
                            HapticHelper.performFocusTick(context, hapticsEnabled)
                            onRescanNow()
                        },
                        enabled = !isScanningEmulators,
                        border = if (isScanHighlighted) BorderStroke(2.dp, KoreCyan) else null,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("manager_autoscan_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (isScanningEmulators) "Scanning…" else "Auto-Scan")
                    }

                    val isInspectorHighlighted = isTopBarActive && topBarCol == 2
                    OutlinedButton(
                        onClick = {
                            activeZone = EmulatorManagerZone.TOP_ACTION_BAR
                            topBarCol = 2
                            HapticHelper.performFocusTick(context, hapticsEnabled)
                            showInspectorDialog = true
                        },
                        border = BorderStroke(
                            width = if (isInspectorHighlighted) 2.dp else 1.dp,
                            color = if (isInspectorHighlighted) KoreCyan else MaterialTheme.colorScheme.outline
                        ),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("manager_inspector_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Info,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Inspector")
                    }

                    val isResetAllHighlighted = isTopBarActive && topBarCol == 3
                    OutlinedButton(
                        onClick = {
                            activeZone = EmulatorManagerZone.TOP_ACTION_BAR
                            topBarCol = 3
                            HapticHelper.performFocusTick(context, hapticsEnabled)
                            showConfirmResetAll = true
                        },
                        border = BorderStroke(
                            width = if (isResetAllHighlighted) 2.dp else 1.dp,
                            color = if (isResetAllHighlighted) KoreCyan else MaterialTheme.colorScheme.outline
                        ),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("manager_reset_all_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.RestartAlt,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Reset All")
                    }

                    val isExportHighlighted = isTopBarActive && topBarCol == 4
                    OutlinedButton(
                        onClick = {
                            activeZone = EmulatorManagerZone.TOP_ACTION_BAR
                            topBarCol = 4
                            HapticHelper.performFocusTick(context, hapticsEnabled)
                            onExportConfigJson()
                        },
                        border = BorderStroke(
                            width = if (isExportHighlighted) 2.dp else 1.dp,
                            color = if (isExportHighlighted) KoreCyan else MaterialTheme.colorScheme.outline
                        ),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("manager_export_json_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Upload,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Export JSON")
                    }

                    val isImportHighlighted = isTopBarActive && topBarCol == 5
                    OutlinedButton(
                        onClick = {
                            activeZone = EmulatorManagerZone.TOP_ACTION_BAR
                            topBarCol = 5
                            HapticHelper.performFocusTick(context, hapticsEnabled)
                            showConfirmImportJson = true
                        },
                        border = BorderStroke(
                            width = if (isImportHighlighted) 2.dp else 1.dp,
                            color = if (isImportHighlighted) KoreCyan else MaterialTheme.colorScheme.outline
                        ),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("manager_import_json_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Download,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Import JSON")
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // 2. Filter Pills Row (L2 / R2 switchable)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            EmulatorManagerFilter.entries.forEach { filter ->
                val count = remember(allRows, filter) {
                    EmulatorManagerDomain.filterCount(allRows, filter)
                }
                val isSelected = activeFilter == filter
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (isSelected) KoreCyan.copy(alpha = 0.22f) else MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(
                        width = if (isSelected) 1.5.dp else 1.dp,
                        color = if (isSelected) KoreCyan else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
                    ),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clickable {
                            HapticHelper.performFocusTick(context, hapticsEnabled)
                            onFilterSelected(filter)
                        }
                        .testTag("manager_filter_${filter.name.lowercase()}")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = filter.label,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = if (isSelected) KoreCyan else MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = count.toString(),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isSelected) KoreCyan else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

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
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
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
                                tint = KoreCyan,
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
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = if (allRows.isEmpty()) {
                                    "Scan your ROM folders on Home so KoreDS can show emulator assignments for your consoles."
                                } else {
                                    "Press L2 / R2 or tap All to view your ${allRows.size} populated console(s)."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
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
                                        color = MaterialTheme.colorScheme.primary,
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
            hapticsEnabled = hapticsEnabled,
            uiSoundsEnabled = uiSoundsEnabled,
            maxContentHeight = adaptiveLayout.maxDialogListHeight,
            gridNavEvents = gridNavEvents,
            letterJumpEvents = letterJumpEvents,
            onSetTextEditing = onSetTextEditing,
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
            maxContentHeight = adaptiveLayout.maxDialogListHeight,
            hapticsEnabled = hapticsEnabled,
            gridNavEvents = gridNavEvents,
            onRescanNow = onRescanNow,
            onDismiss = {
                showInspectorDialog = false
            }
        )
    }

    if (showConfirmResetAll) {
        SafeConfirmActionDialog(
            title = "Reset All Emulator Overrides?",
            message = "This clears every manual per-console and per-game override so all 18 systems return to Smart Auto-Match.",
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
    val accent = remember(summary.system.accentColorHex) { Color(summary.system.accentColorHex) }
    val scale by animateFloatAsState(
        targetValue = if (isControllerHighlighted) 1.015f else 1f,
        animationSpec = tween(120),
        label = "emu_row_focus_scale"
    )

    val statusColor = when (summary.resolved.resolutionSource) {
        ResolutionSource.PER_CONSOLE_OVERRIDE,
        ResolutionSource.PER_GAME_OVERRIDE -> HardcoreGold
        ResolutionSource.SMART_AUTO_MATCH -> KoreCyan
        ResolutionSource.AUTO_FALLBACK -> KoreAmber
        ResolutionSource.UNASSIGNED -> Color(0xFFFF6B6B)
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = when {
            isControllerHighlighted -> accent.copy(alpha = 0.18f)
            isSelectedInPane -> MaterialTheme.colorScheme.surfaceContainerHigh
            else -> MaterialTheme.colorScheme.surfaceContainer
        },
        border = BorderStroke(
            width = if (isControllerHighlighted) 2.dp else 1.dp,
            color = when {
                isControllerHighlighted -> accent
                isSelectedInPane -> accent.copy(alpha = 0.55f)
                else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
            }
        ),
        shadowElevation = if (isControllerHighlighted) 8.dp else 0.dp,
        modifier = Modifier
            .fillMaxWidth()
            .scale(scale)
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
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (summary.gameCount > 0) {
                        Text(
                            text = "${summary.gameCount}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = summary.resolved.displayName,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (summary.resolved.isInstalled) MaterialTheme.colorScheme.onSurface else KoreAmber,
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
                    color = if (summary.installedMatchCount > 0) CloudEmerald else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun ConsoleEmulatorDetailPane(
    summary: ConsoleEmulatorRowSummary,
    inventory: EmulatorInventorySnapshot,
    isDualScreenModeActive: Boolean,
    hapticsEnabled: Boolean,
    highlightedRowCol: Pair<Int, Int>?,
    onOpenConsolePicker: () -> Unit,
    onResetConsoleToAuto: () -> Unit,
    onSetSecondScreenPolicy: (SecondScreenLaunchPolicy) -> Unit,
    onOpenGamePicker: (GameEntity) -> Unit,
    onResetGameToAuto: (GameEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val accent = remember(summary.system.accentColorHex) { Color(summary.system.accentColorHex) }
    val resolved = summary.resolved
    val isDetailFocused = highlightedRowCol != null

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(
            width = if (isDetailFocused) 1.75.dp else 1.dp,
            color = if (isDetailFocused) accent else accent.copy(alpha = 0.45f)
        ),
        modifier = modifier.testTag("emulator_manager_detail_pane")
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
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${summary.system.manufacturer} • ${summary.gameCount} ROM(s) • ${summary.installedMatchCount} installed match(es)",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Active Assignment Card
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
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
                        fontWeight = FontWeight.Bold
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
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    resolved.retroArchCoreName?.let { core ->
                        Text(
                            text = "RetroArch Core: $core",
                            style = MaterialTheme.typography.labelSmall,
                            color = KoreCyan,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            val isChangeHighlighted = highlightedRowCol == (0 to 0)
            val isResetHighlighted = highlightedRowCol == (0 to 1)
            val hasManualOverride = summary.consoleOverride?.hasManualEmulatorOverride == true

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = {
                        HapticHelper.performFocusTick(context, hapticsEnabled)
                        onOpenConsolePicker()
                    },
                    border = if (isChangeHighlighted) BorderStroke(2.5.dp, Color.White) else null,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = accent,
                        contentColor = Color.Black
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("detail_change_emulator_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.SwapHoriz,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Change", fontWeight = FontWeight.Bold)
                }
                OutlinedButton(
                    onClick = {
                        HapticHelper.performFocusTick(context, hapticsEnabled)
                        onResetConsoleToAuto()
                    },
                    enabled = hasManualOverride,
                    border = BorderStroke(
                        width = if (isResetHighlighted) 2.dp else 1.dp,
                        color = when {
                            isResetHighlighted -> Color.White
                            hasManualOverride -> MaterialTheme.colorScheme.outline
                            else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
                        }
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("detail_reset_auto_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.AutoAwesome,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Reset Auto")
                }
            }

            // AYN Thor 2nd-Screen Launch Policy Override
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = if (isDualScreenModeActive) {
                        "AYN THOR 2ND-SCREEN LAUNCH POLICY"
                    } else {
                        "DUAL-SCREEN LAUNCH POLICY (OPTIONAL)"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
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
                                else -> MaterialTheme.colorScheme.surfaceContainerHigh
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
                                    else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                                }
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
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
                                    color = if (isChosen || isPolicyHighlighted) accent else MaterialTheme.colorScheme.onSurface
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
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Per-Game Overrides Audit List
            if (summary.perGameOverrides.isNotEmpty()) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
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
                    val gameResolved = remember(game, summary.consoleOverride, inventory) {
                        SmartEmulatorResolver.resolveForGame(game, summary.consoleOverride, inventory)
                    }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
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
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = game.title,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold,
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
                            OutlinedButton(
                                onClick = { onOpenGamePicker(game) },
                                border = BorderStroke(
                                    width = if (isEditHighlighted) 2.dp else 1.dp,
                                    color = if (isEditHighlighted) Color.White else MaterialTheme.colorScheme.outline
                                ),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Text("Edit", style = MaterialTheme.typography.labelSmall)
                            }
                            OutlinedButton(
                                onClick = { onResetGameToAuto(game) },
                                border = BorderStroke(
                                    width = if (isAutoHighlighted) 2.dp else 1.dp,
                                    color = if (isAutoHighlighted) Color.White else MaterialTheme.colorScheme.outline
                                ),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Text("Auto", style = MaterialTheme.typography.labelSmall)
                            }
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
    val accent = remember(summary.system.accentColorHex) { Color(summary.system.accentColorHex) }
    val isStripFocused = highlightedCol != null
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(
            width = if (isStripFocused) 1.75.dp else 1.dp,
            color = if (isStripFocused) accent else accent.copy(alpha = 0.5f)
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
                    text = "${summary.system.shortBadge}: ${summary.resolved.displayName}",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${summary.resolved.matchReason} • 2nd: ${summary.secondScreenPolicy.label}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            FilledTonalButton(
                onClick = onChangeEmulator,
                border = if (highlightedCol == 0) BorderStroke(2.dp, Color.White) else null,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text("Pick", style = MaterialTheme.typography.labelSmall)
            }
            if (summary.consoleOverride?.hasManualEmulatorOverride == true) {
                OutlinedButton(
                    onClick = onResetToAuto,
                    border = BorderStroke(
                        width = if (highlightedCol == 1) 2.dp else 1.dp,
                        color = if (highlightedCol == 1) Color.White else MaterialTheme.colorScheme.outline
                    ),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Auto", style = MaterialTheme.typography.labelSmall)
                }
            } else if (isDualScreenModeActive) {
                OutlinedButton(
                    onClick = onCycleSecondScreen,
                    border = BorderStroke(
                        width = if (highlightedCol == 1) 2.dp else 1.dp,
                        color = if (highlightedCol == 1) Color.White else MaterialTheme.colorScheme.outline
                    ),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("2nd", style = MaterialTheme.typography.labelSmall)
                }
            }
        }
    }
}
