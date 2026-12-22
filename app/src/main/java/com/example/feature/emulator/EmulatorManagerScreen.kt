package com.example.feature.emulator

import android.view.KeyEvent
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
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
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.SettingsEthernet
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Tune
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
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
import com.example.model.SecondScreenLaunchPolicy
import com.example.ui.adaptive.KoreAdaptiveLayout
import com.example.ui.theme.CloudEmerald
import com.example.ui.theme.HardcoreGold
import com.example.ui.theme.KoreAmber
import com.example.ui.theme.KoreCyan
import com.example.util.HapticHelper
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private sealed class ManagerListItem(val key: String) {
    data class ManufacturerHeader(val manufacturer: String) : ManagerListItem("mfg_$manufacturer")
    data class ConsoleRow(val summary: ConsoleEmulatorRowSummary, val flatRowIndex: Int) :
        ManagerListItem("console_${summary.system.slug}")
}

/**
 * Dedicated controller-first Emulator & RetroArch Core Manager screen opened from Settings.
 * Features a sticky compact top action bar (Start/Menu jump), L2/R2 filter pills, manufacturer
 * grouping, left–right adaptive landscape split, auto-centering wrap-around D-pad list with focus
 * restoration on Back, glowing console-colored focus frames, and Cancel-first destructive guards.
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
    modifier: Modifier = Modifier
) {
    BackHandler { onClose() }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    val topActionBarFocusRequester = remember { FocusRequester() }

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
    val rowFocusRequesters = remember(orderedConsoleSlugs) {
        orderedConsoleSlugs.associateWith { FocusRequester() }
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
    var restoreFocusTick by remember { mutableIntStateOf(0) }

    val requestFocusOnSlug: (String) -> Unit = { slug ->
        val lazyIdx = slugToLazyIndex[slug]
        scope.launch {
            if (lazyIdx != null) {
                val viewport = listState.layoutInfo.viewportSize.height
                val centerOffset = -(viewport / 3).coerceAtLeast(0)
                runCatching { listState.animateScrollToItem(lazyIdx, centerOffset) }
            }
            delay(40L)
            runCatching { rowFocusRequesters[slug]?.requestFocus() }
        }
    }

    // Restore controller focus cleanly onto the remembered console row whenever a modal closes
    LaunchedEffect(restoreFocusTick) {
        if (restoreFocusTick > 0) {
            val targetSlug = if (focusedConsoleSlug in rowFocusRequesters) {
                focusedConsoleSlug
            } else {
                orderedConsoleSlugs.firstOrNull()
            }
            if (targetSlug != null) {
                requestFocusOnSlug(targetSlug)
            }
        }
    }

    // Keep focused slug valid when switching filter tabs
    LaunchedEffect(activeFilter, orderedConsoleSlugs) {
        if (orderedConsoleSlugs.isNotEmpty() && focusedConsoleSlug !in orderedConsoleSlugs) {
            onFocusedConsoleChanged(orderedConsoleSlugs.first())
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
                    onResetConsoleToAuto(targetSlug)
                }
            }
            EmulatorManagerShortcut.SECONDARY_ACTION_Y -> {
                HapticHelper.performFocusTick(context, hapticsEnabled)
                if (isDualScreenModeActive && targetSlug != null) {
                    onCycleSecondScreenPolicy(targetSlug)
                } else {
                    showInspectorDialog = true
                }
            }
            EmulatorManagerShortcut.JUMP_TO_ACTION_BAR -> {
                HapticHelper.performFocusTick(context, hapticsEnabled)
                runCatching { topActionBarFocusRequester.requestFocus() }
            }
        }
        onConsumeShortcut()
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = adaptiveLayout.screenHorizontalPadding, vertical = 8.dp)
            .testTag("emulator_manager_screen")
    ) {
        // 1. Sticky Compact Top Action Bar (jumpable via Start / Menu)
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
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
                    IconButton(
                        onClick = onClose,
                        modifier = Modifier.testTag("emulator_manager_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back to Settings"
                        )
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
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilledTonalButton(
                        onClick = {
                            HapticHelper.performFocusTick(context, hapticsEnabled)
                            onRescanNow()
                        },
                        enabled = !isScanningEmulators,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .focusRequester(topActionBarFocusRequester)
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

                    OutlinedButton(
                        onClick = {
                            HapticHelper.performFocusTick(context, hapticsEnabled)
                            showInspectorDialog = true
                        },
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

                    OutlinedButton(
                        onClick = {
                            HapticHelper.performFocusTick(context, hapticsEnabled)
                            showConfirmResetAll = true
                        },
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

                    OutlinedButton(
                        onClick = {
                            HapticHelper.performFocusTick(context, hapticsEnabled)
                            onExportConfigJson()
                        },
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

                    OutlinedButton(
                        onClick = {
                            HapticHelper.performFocusTick(context, hapticsEnabled)
                            showConfirmImportJson = true
                        },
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

        // 3. Adaptive Split (Landscape) vs Single Vertical List (Portrait)
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            val useSplitLayout = maxWidth >= 680.dp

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
                        itemsIndexed(flatListItems, key = { _, item -> item.key }) { lazyIdx, item ->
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
                                    val isFirstConsole = item.flatRowIndex == 0
                                    val isLastConsole = item.flatRowIndex == orderedConsoleSlugs.lastIndex
                                    val requester = rowFocusRequesters[slug] ?: remember { FocusRequester() }

                                    ConsoleEmulatorManagerRow(
                                        summary = summary,
                                        isSelectedInPane = focusedSummary?.system?.slug == slug,
                                        hapticsEnabled = hapticsEnabled,
                                        focusRequester = requester,
                                        onFocused = {
                                            onFocusedConsoleChanged(slug)
                                            scope.launch {
                                                val viewport = listState.layoutInfo.viewportSize.height
                                                val centerOffset = -(viewport / 3).coerceAtLeast(0)
                                                runCatching {
                                                    listState.animateScrollToItem(lazyIdx, centerOffset)
                                                }
                                            }
                                        },
                                        onWrapUp = if (isFirstConsole && orderedConsoleSlugs.size > 1) {
                                            {
                                                val lastSlug = orderedConsoleSlugs.last()
                                                onFocusedConsoleChanged(lastSlug)
                                                requestFocusOnSlug(lastSlug)
                                            }
                                        } else null,
                                        onWrapDown = if (isLastConsole && orderedConsoleSlugs.size > 1) {
                                            {
                                                val firstSlug = orderedConsoleSlugs.first()
                                                onFocusedConsoleChanged(firstSlug)
                                                requestFocusOnSlug(firstSlug)
                                            }
                                        } else null,
                                        onClick = {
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
                            .weight(0.54f)
                            .fillMaxHeight()
                    )
                    if (focusedSummary != null) {
                        ConsoleEmulatorDetailPane(
                            summary = focusedSummary,
                            inventory = inventory,
                            isDualScreenModeActive = isDualScreenModeActive,
                            hapticsEnabled = hapticsEnabled,
                            onOpenConsolePicker = {
                                pickerTargetGame = null
                                pickerConsoleSlug = focusedSummary.system.slug
                            },
                            onResetConsoleToAuto = { onResetConsoleToAuto(focusedSummary.system.slug) },
                            onSetSecondScreenPolicy = { policy ->
                                onSetSecondScreenPolicy(focusedSummary.system.slug, policy)
                            },
                            onOpenGamePicker = { game ->
                                pickerTargetGame = game
                                pickerConsoleSlug = game.consoleSlug
                            },
                            onResetGameToAuto = onResetGameToAuto,
                            modifier = Modifier
                                .weight(0.46f)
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
                            onChangeEmulator = {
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
            maxContentHeight = adaptiveLayout.maxDialogListHeight,
            onSelectAssignment = { assignment, _ ->
                if (activeGame != null) {
                    onAssignGameEmulator(activeGame, assignment)
                } else {
                    onAssignConsoleEmulator(activePickerSlug, assignment)
                }
                pickerConsoleSlug = null
                pickerTargetGame = null
                restoreFocusTick++
            },
            onDismiss = {
                pickerConsoleSlug = null
                pickerTargetGame = null
                restoreFocusTick++
            }
        )
    }

    if (showInspectorDialog) {
        EmulatorInspectorDialog(
            inventory = inventory,
            isScanning = isScanningEmulators,
            maxContentHeight = adaptiveLayout.maxDialogListHeight,
            onRescanNow = onRescanNow,
            onDismiss = {
                showInspectorDialog = false
                restoreFocusTick++
            }
        )
    }

    if (showConfirmResetAll) {
        SafeConfirmActionDialog(
            title = "Reset All Emulator Overrides?",
            message = "This clears every manual per-console and per-game override so all 18 systems return to Smart Auto-Match.",
            confirmLabel = "Reset All",
            testTagPrefix = "confirm_reset_all",
            onConfirm = onResetAllOverrides,
            onDismiss = {
                showConfirmResetAll = false
                restoreFocusTick++
            }
        )
    }

    if (showConfirmImportJson) {
        SafeConfirmActionDialog(
            title = "Import emulators.json?",
            message = "This applies console rules, per-game overrides, RetroArch core choices, and 2nd-screen settings from emulators.json in your KoreDS Root.",
            confirmLabel = "Import",
            testTagPrefix = "confirm_import_json",
            onConfirm = onImportConfigJson,
            onDismiss = {
                showConfirmImportJson = false
                restoreFocusTick++
            }
        )
    }
}

@Composable
private fun ConsoleEmulatorManagerRow(
    summary: ConsoleEmulatorRowSummary,
    isSelectedInPane: Boolean,
    hapticsEnabled: Boolean,
    focusRequester: FocusRequester,
    onFocused: () -> Unit,
    onWrapUp: (() -> Unit)?,
    onWrapDown: (() -> Unit)?,
    onClick: () -> Unit
) {
    val context = LocalContext.current
    val accent = remember(summary.system.accentColorHex) { Color(summary.system.accentColorHex) }
    var isFocused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (isFocused) 1.015f else 1f,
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
            isFocused -> accent.copy(alpha = 0.16f)
            isSelectedInPane -> MaterialTheme.colorScheme.surfaceContainerHigh
            else -> MaterialTheme.colorScheme.surfaceContainer
        },
        border = BorderStroke(
            width = if (isFocused) 2.dp else 1.dp,
            color = when {
                isFocused -> accent
                isSelectedInPane -> accent.copy(alpha = 0.5f)
                else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
            }
        ),
        shadowElevation = if (isFocused) 8.dp else 0.dp,
        modifier = Modifier
            .fillMaxWidth()
            .scale(scale)
            .heightIn(min = 64.dp)
            .focusRequester(focusRequester)
            .onFocusChanged { state ->
                if (state.isFocused && !isFocused) {
                    HapticHelper.performFocusTick(context, hapticsEnabled)
                    onFocused()
                }
                isFocused = state.isFocused
            }
            .onPreviewKeyEvent { keyEvent ->
                if (keyEvent.type == KeyEventType.KeyDown) {
                    when (keyEvent.nativeKeyEvent.keyCode) {
                        KeyEvent.KEYCODE_DPAD_UP -> if (onWrapUp != null) {
                            onWrapUp()
                            true
                        } else false
                        KeyEvent.KEYCODE_DPAD_DOWN -> if (onWrapDown != null) {
                            onWrapDown()
                            true
                        } else false
                        else -> false
                    }
                } else {
                    false
                }
            }
            .focusable()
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

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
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

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = {
                        HapticHelper.performFocusTick(context, hapticsEnabled)
                        onOpenConsolePicker()
                    },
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
                    enabled = summary.consoleOverride?.hasManualEmulatorOverride == true,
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
                    SecondScreenLaunchPolicy.entries.forEach { policy ->
                        val isChosen = summary.secondScreenPolicy == policy
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (isChosen) accent.copy(alpha = 0.22f) else MaterialTheme.colorScheme.surfaceContainerHigh,
                            border = BorderStroke(
                                width = if (isChosen) 1.5.dp else 1.dp,
                                color = if (isChosen) accent else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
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
                                    fontWeight = if (isChosen) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isChosen) accent else MaterialTheme.colorScheme.onSurface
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
                summary.perGameOverrides.forEach { game ->
                    val gameResolved = remember(game, summary.consoleOverride, inventory) {
                        SmartEmulatorResolver.resolveForGame(game, summary.consoleOverride, inventory)
                    }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        border = BorderStroke(1.dp, HardcoreGold.copy(alpha = 0.35f)),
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
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Text("Edit", style = MaterialTheme.typography.labelSmall)
                            }
                            OutlinedButton(
                                onClick = { onResetGameToAuto(game) },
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
    onChangeEmulator: () -> Unit,
    onResetToAuto: () -> Unit,
    onCycleSecondScreen: () -> Unit
) {
    val accent = remember(summary.system.accentColorHex) { Color(summary.system.accentColorHex) }
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.5f)),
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
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text("Pick", style = MaterialTheme.typography.labelSmall)
            }
            if (summary.consoleOverride?.hasManualEmulatorOverride == true) {
                OutlinedButton(
                    onClick = onResetToAuto,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Auto", style = MaterialTheme.typography.labelSmall)
                }
            } else if (isDualScreenModeActive) {
                OutlinedButton(
                    onClick = onCycleSecondScreen,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("2nd", style = MaterialTheme.typography.labelSmall)
                }
            }
        }
    }
}
