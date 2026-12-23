package com.example.feature.emulator

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import android.view.KeyEvent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Warning
import androidx.compose.foundation.background
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import com.example.data.launcher.DetectedRetroArchCore
import com.example.data.launcher.EmulatorAssignment
import com.example.data.launcher.EmulatorInventoryScanner
import com.example.data.launcher.EmulatorInventorySnapshot
import com.example.data.launcher.SmartEmulatorResolver
import com.example.data.local.ConsoleOverrideEntity
import com.example.data.local.GameEntity
import com.example.data.scanner.InstalledAppInfo
import com.example.feature.settings.SettingsActionButton
import com.example.feature.settings.SettingsActionButtonStyle
import com.example.feature.shell.GridNavEvent
import com.example.model.ConsoleCatalog
import com.example.model.EmulatorPreset
import com.example.model.SecondScreenLaunchPolicy
import com.example.ui.components.KoreConsoleIconPill
import com.example.ui.components.KoreConsolePill
import com.example.ui.components.KoreConsoleTokens
import com.example.ui.components.KoreDialog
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

private enum class UnifiedPickerTab(val label: String, val tagSuffix: String) {
    AUTO("Auto", "auto"),
    STANDALONE("Standalone", "standalone"),
    RA_CORES("RA Cores", "ra_cores"),
    OTHER_APPS("Other Apps", "other_apps")
}

private data class PickerCursorTarget(
    val key: String,
    val lazyIndex: Int,
    val colCount: Int,
    val onActivateCol: (Int) -> Unit
)

/**
 * Controller-first tabbed Unified Emulator & RetroArch Core Picker.
 * Shared across Emulator Manager (per-console override), Game Companion Deck, Game Grid X/Y
 * quick shortcut, and Missing-Emulator launch prompts.
 *
 * Supports explicit `gridNavEvents` D-pad + Confirm cursor navigation, `letterJumpEvents` (`L2 / R2`)
 * tab switching, multi-variant RetroArch build selector pill (64-bit / Play / 32-bit), detected
 * downloaded cores first + expandable all-cores catalog, `.so`/`.info` file browsing before manual
 * text entry, and emulator-like app filtering with an All Apps toggle.
 */
@Composable
fun UnifiedEmulatorPickerDialog(
    consoleSlug: String,
    consoleOverride: ConsoleOverrideEntity?,
    inventory: EmulatorInventorySnapshot,
    targetGame: GameEntity? = null,
    isMissingAlert: Boolean = false,
    hapticsEnabled: Boolean = true,
    uiSoundsEnabled: Boolean = true,
    maxContentHeight: Dp = 440.dp,
    gridNavEvents: SharedFlow<GridNavEvent> = remember { MutableSharedFlow() },
    letterJumpEvents: SharedFlow<Int> = remember { MutableSharedFlow() },
    onSetTextEditing: (Boolean) -> Unit = {},
    onSelectAssignment: (assignment: EmulatorAssignment, launchImmediately: Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val listState = rememberLazyListState()

    val osAccentFallback = LocalKoreOsTheme.current.accent
    val system = remember(consoleSlug) { ConsoleCatalog.getBySlug(consoleSlug) }
    val accent = remember(system, osAccentFallback) { system?.let { Color(it.accentColorHex) } ?: osAccentFallback }

    val smartAutoMatch = remember(consoleSlug, targetGame, consoleOverride, inventory) {
        val inspection = targetGame?.let { SmartEmulatorResolver.inspectRomFile(it.fileName, it.filePath) }
        val policy = SecondScreenLaunchPolicy.fromStorageKey(consoleOverride?.secondScreenMode)
        SmartEmulatorResolver.resolveSmartAuto(
            consoleSlug = consoleSlug,
            inspection = inspection,
            policy = policy,
            inventory = inventory
        )
    }

    val currentResolved = remember(consoleSlug, targetGame, consoleOverride, inventory) {
        if (targetGame != null) {
            SmartEmulatorResolver.resolveForGame(targetGame, consoleOverride, inventory)
        } else {
            SmartEmulatorResolver.resolveForConsole(consoleSlug, consoleOverride, inventory)
        }
    }

    var selectedTab by remember(consoleSlug, targetGame?.id, isMissingAlert) {
        mutableStateOf(
            when {
                isMissingAlert && inventory.installedStandaloneForConsole(consoleSlug).isNotEmpty() ->
                    UnifiedPickerTab.STANDALONE
                isMissingAlert && inventory.hasAnyRetroArch ->
                    UnifiedPickerTab.RA_CORES
                else -> UnifiedPickerTab.AUTO
            }
        )
    }

    var selectedRetroArchPkg by remember(consoleSlug, targetGame?.id, inventory) {
        mutableStateOf(
            targetGame?.emulatorOverrideRetroArchPackage
                ?: consoleOverride?.preferredRetroArchPackage
                ?: inventory.preferredRetroArch?.variant?.packageName
                ?: "com.retroarch.aarch64"
        )
    }

    var showAllKnownCores by remember { mutableStateOf(false) }
    var showManualCoreInput by remember { mutableStateOf(false) }
    var manualCoreDraft by remember {
        mutableStateOf(
            targetGame?.emulatorOverrideCoreName
                ?: consoleOverride?.preferredRetroArchCore
                ?: ""
        )
    }
    var showAllAndroidApps by remember { mutableStateOf(false) }
    var otherAppsSearch by remember { mutableStateOf("") }

    var isManualCoreFocused by remember { mutableStateOf(false) }
    var isOtherAppsSearchFocused by remember { mutableStateOf(false) }
    val isAnyTextEditing = isManualCoreFocused || isOtherAppsSearchFocused

    val manualCoreFocusRequester = remember { FocusRequester() }
    val otherAppsSearchFocusRequester = remember { FocusRequester() }

    LaunchedEffect(isAnyTextEditing) {
        onSetTextEditing(isAnyTextEditing)
    }
    DisposableEffect(Unit) {
        onDispose { onSetTextEditing(false) }
    }

    val closeImeToControllerCursor: () -> Unit = {
        isManualCoreFocused = false
        isOtherAppsSearchFocused = false
        onSetTextEditing(false)
        keyboardController?.hide()
        focusManager.clearFocus(force = true)
    }

    val browseCoreFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            val fileName = resolveDocumentDisplayName(context, uri)
            if (!fileName.isNullOrBlank()) {
                val normalized = EmulatorInventoryScanner.normalizeToAndroidCoreFilename(fileName)
                val matchedPreset = ConsoleCatalog.findPresetByCoreFile(normalized)
                onSelectAssignment(
                    EmulatorAssignment(
                        presetId = matchedPreset?.id,
                        retroArchCoreName = normalized,
                        retroArchPackage = selectedRetroArchPkg
                    ),
                    isMissingAlert
                )
            }
        }
    }

    val standalonePresets = remember(consoleSlug, inventory) {
        val all = ConsoleCatalog.standalonePresetsForConsole(consoleSlug)
        val installedIds = inventory.installedStandalone.map { it.preset.id }.toSet()
        all.sortedWith(
            compareByDescending<EmulatorPreset> { it.id in installedIds }
                .thenByDescending { it.priorityFor(consoleSlug) }
        )
    }

    val detectedCoresForConsole = remember(consoleSlug, inventory) {
        inventory.detectedCoresForConsole(consoleSlug)
    }

    val otherDetectedCores = remember(consoleSlug, inventory) {
        val consoleCoreSet = detectedCoresForConsole.map { it.coreFileName.lowercase() }.toSet()
        inventory.detectedCores.filter { it.coreFileName.lowercase() !in consoleCoreSet }
    }

    val knownConsoleRaPresets = remember(consoleSlug) {
        ConsoleCatalog.retroArchPresetsForConsole(consoleSlug)
    }

    val remainingConsolePresets = remember(knownConsoleRaPresets, detectedCoresForConsole) {
        val detectedFileSet = detectedCoresForConsole.map { it.coreFileName.lowercase() }.toSet()
        knownConsoleRaPresets.filter {
            val coreName = it.retroArchCoreName
            coreName != null && coreName.lowercase() !in detectedFileSet
        }
    }

    val allKnownRaPresets = remember {
        ConsoleCatalog.allRetroArchCorePresets
    }

    val extraKnownRaPresets = remember(allKnownRaPresets, knownConsoleRaPresets) {
        val shownIds = knownConsoleRaPresets.map { it.id }.toSet()
        allKnownRaPresets.filter { it.id !in shownIds && it.retroArchCoreName != null }
    }

    val filteredOtherApps = remember(inventory, showAllAndroidApps, otherAppsSearch) {
        val base = if (showAllAndroidApps) {
            inventory.allInstalledApps
        } else {
            inventory.emulatorLikeApps.ifEmpty { inventory.allInstalledApps }
        }
        val query = otherAppsSearch.trim()
        if (query.isBlank()) base
        else base.filter {
            it.label.contains(query, ignoreCase = true) ||
                it.packageName.contains(query, ignoreCase = true)
        }
    }

    val applyManualCoreDraft: () -> Unit = {
        val clean = manualCoreDraft.trim()
        if (clean.isNotBlank()) {
            val normalized = EmulatorInventoryScanner.normalizeToAndroidCoreFilename(clean)
            val matched = ConsoleCatalog.findPresetByCoreFile(normalized)
            onSelectAssignment(
                EmulatorAssignment(
                    presetId = matched?.id,
                    retroArchCoreName = normalized,
                    retroArchPackage = selectedRetroArchPkg
                ),
                isMissingAlert
            )
        }
    }

    // Build deterministic cursor rows mapped to their LazyColumn item index
    val cursorTargets: List<PickerCursorTarget> = when (selectedTab) {
        UnifiedPickerTab.AUTO -> listOf(
            PickerCursorTarget(
                key = "use_auto",
                lazyIndex = 0,
                colCount = 1,
                onActivateCol = {
                    onSelectAssignment(EmulatorAssignment.Auto, isMissingAlert)
                }
            )
        )

        UnifiedPickerTab.STANDALONE -> standalonePresets.mapIndexed { idx, preset ->
            val installedMatch = inventory.installedStandalone.firstOrNull { it.preset.id == preset.id }
            PickerCursorTarget(
                key = "standalone_${preset.id}",
                lazyIndex = idx,
                colCount = 1,
                onActivateCol = {
                    onSelectAssignment(
                        EmulatorAssignment(
                            presetId = preset.id,
                            customPackage = installedMatch?.installedPackageName ?: preset.packageName
                        ),
                        isMissingAlert
                    )
                }
            )
        }

        UnifiedPickerTab.RA_CORES -> buildList {
            var lazyIdx = 0
            // 0: ra_variant_header
            if (inventory.installedRetroArch.size > 1) {
                val variants = inventory.installedRetroArch
                add(
                    PickerCursorTarget(
                        key = "ra_variants",
                        lazyIndex = lazyIdx,
                        colCount = variants.size,
                        onActivateCol = { col ->
                            variants.getOrNull(col)?.let { selectedRetroArchPkg = it.variant.packageName }
                        }
                    )
                )
            }
            lazyIdx++

            if (detectedCoresForConsole.isNotEmpty()) {
                lazyIdx++ // detected_cores_label
                detectedCoresForConsole.forEach { core ->
                    val itemIdx = lazyIdx++
                    add(
                        PickerCursorTarget(
                            key = "det_${core.coreFileName}",
                            lazyIndex = itemIdx,
                            colCount = 1,
                            onActivateCol = {
                                onSelectAssignment(
                                    EmulatorAssignment(
                                        presetId = core.presetId,
                                        retroArchCoreName = core.coreFileName,
                                        retroArchPackage = selectedRetroArchPkg
                                    ),
                                    isMissingAlert
                                )
                            }
                        )
                    )
                }
            } else {
                lazyIdx++ // no_detected_ra_note
            }

            if (remainingConsolePresets.isNotEmpty()) {
                lazyIdx++ // recommended_ra_label
                remainingConsolePresets.forEach { preset ->
                    val coreFile = preset.retroArchCoreName ?: return@forEach
                    val itemIdx = lazyIdx++
                    add(
                        PickerCursorTarget(
                            key = "rec_${preset.id}",
                            lazyIndex = itemIdx,
                            colCount = 1,
                            onActivateCol = {
                                onSelectAssignment(
                                    EmulatorAssignment(
                                        presetId = preset.id,
                                        retroArchCoreName = coreFile,
                                        retroArchPackage = selectedRetroArchPkg
                                    ),
                                    isMissingAlert
                                )
                            }
                        )
                    )
                }
            }

            val controlsLazyIdx = lazyIdx++
            add(
                PickerCursorTarget(
                    key = "ra_controls_top",
                    lazyIndex = controlsLazyIdx,
                    colCount = 2,
                    onActivateCol = { col ->
                        if (col == 0) {
                            showAllKnownCores = !showAllKnownCores
                        } else {
                            runCatching { browseCoreFileLauncher.launch(arrayOf("*/*")) }
                        }
                    }
                )
            )
            add(
                PickerCursorTarget(
                    key = "ra_manual_toggle",
                    lazyIndex = controlsLazyIdx,
                    colCount = 1,
                    onActivateCol = {
                        showManualCoreInput = !showManualCoreInput
                    }
                )
            )
            if (showManualCoreInput) {
                add(
                    PickerCursorTarget(
                        key = "ra_manual_box",
                        lazyIndex = controlsLazyIdx,
                        colCount = 2,
                        onActivateCol = { col ->
                            if (col == 0) {
                                runCatching { manualCoreFocusRequester.requestFocus() }
                                keyboardController?.show()
                            } else {
                                applyManualCoreDraft()
                            }
                        }
                    )
                )
            }

            if (showAllKnownCores) {
                if (otherDetectedCores.isNotEmpty()) {
                    lazyIdx++ // other_detected_label
                    otherDetectedCores.forEach { core ->
                        val itemIdx = lazyIdx++
                        add(
                            PickerCursorTarget(
                                key = "other_det_${core.coreFileName}",
                                lazyIndex = itemIdx,
                                colCount = 1,
                                onActivateCol = {
                                    onSelectAssignment(
                                        EmulatorAssignment(
                                            presetId = core.presetId,
                                            retroArchCoreName = core.coreFileName,
                                            retroArchPackage = selectedRetroArchPkg
                                        ),
                                        isMissingAlert
                                    )
                                }
                            )
                        )
                    }
                }
                if (extraKnownRaPresets.isNotEmpty()) {
                    lazyIdx++ // all_catalog_cores_label
                    extraKnownRaPresets.forEach { preset ->
                        val coreFile = preset.retroArchCoreName ?: return@forEach
                        val itemIdx = lazyIdx++
                        add(
                            PickerCursorTarget(
                                key = "all_cat_${preset.id}",
                                lazyIndex = itemIdx,
                                colCount = 1,
                                onActivateCol = {
                                    onSelectAssignment(
                                        EmulatorAssignment(
                                            presetId = preset.id,
                                            retroArchCoreName = coreFile,
                                            retroArchPackage = selectedRetroArchPkg
                                        ),
                                        isMissingAlert
                                    )
                                }
                            )
                        )
                    }
                }
            }
        }

        UnifiedPickerTab.OTHER_APPS -> buildList {
            add(
                PickerCursorTarget(
                    key = "other_apps_filters",
                    lazyIndex = 0,
                    colCount = 2,
                    onActivateCol = { col ->
                        showAllAndroidApps = (col == 1)
                    }
                )
            )
            add(
                PickerCursorTarget(
                    key = "other_apps_search",
                    lazyIndex = 0,
                    colCount = 1,
                    onActivateCol = {
                        runCatching { otherAppsSearchFocusRequester.requestFocus() }
                        keyboardController?.show()
                    }
                )
            )
            filteredOtherApps.forEachIndexed { idx, app ->
                add(
                    PickerCursorTarget(
                        key = "other_app_${app.packageName}",
                        lazyIndex = idx + 1,
                        colCount = 1,
                        onActivateCol = {
                            val matchedPreset = ConsoleCatalog.findPresetByPackage(app.packageName)
                            onSelectAssignment(
                                EmulatorAssignment(
                                    presetId = matchedPreset?.id,
                                    customPackage = app.packageName
                                ),
                                isMissingAlert
                            )
                        }
                    )
                )
            }
        }
    }

    // cursorRow == -1 highlights the 4-Tab Bar; 0..cursorTargets.lastIndex highlights active tab rows.
    var cursorRow by remember(selectedTab) {
        mutableIntStateOf(if (cursorTargets.isEmpty()) -1 else 0)
    }
    var cursorCol by remember(selectedTab) { mutableIntStateOf(0) }

    LaunchedEffect(cursorTargets.size) {
        if (cursorTargets.isEmpty()) {
            cursorRow = -1
            cursorCol = 0
        } else if (cursorRow > cursorTargets.lastIndex) {
            cursorRow = cursorTargets.lastIndex
            cursorCol = cursorCol.coerceIn(0, cursorTargets[cursorRow].colCount - 1)
        }
    }

    val cycleTab: (Int) -> Unit = { delta ->
        closeImeToControllerCursor()
        val entries = UnifiedPickerTab.entries
        val next = entries[(entries.indexOf(selectedTab) + delta).mod(entries.size)]
        selectedTab = next
        HapticHelper.performFocusTick(context, hapticsEnabled)
        UiSoundEngine.play(UiSoundEffect.FOCUS_TICK, uiSoundsEnabled)
    }

    val currentTargetsState = rememberUpdatedState(cursorTargets)
    val currentSelectedTabState = rememberUpdatedState(selectedTab)
    val currentEditingState = rememberUpdatedState(isAnyTextEditing)
    val currentCycleTabState = rememberUpdatedState(cycleTab)

    LaunchedEffect(letterJumpEvents) {
        letterJumpEvents.collect { delta ->
            if (delta != 0) {
                currentCycleTabState.value(if (delta > 0) 1 else -1)
                runCatching { listState.scrollToItem(0) }
            }
        }
    }

    LaunchedEffect(gridNavEvents) {
        gridNavEvents.collect { event ->
            if (currentEditingState.value) return@collect
            val targets = currentTargetsState.value
            when (event) {
                GridNavEvent.MOVE_UP -> {
                    if (cursorRow > 0) {
                        cursorRow -= 1
                        val target = targets.getOrNull(cursorRow)
                        cursorCol = cursorCol.coerceIn(0, ((target?.colCount ?: 1) - 1).coerceAtLeast(0))
                        target?.let { runCatching { listState.animateScrollToItem(it.lazyIndex) } }
                        HapticHelper.performFocusTick(context, hapticsEnabled)
                        UiSoundEngine.play(UiSoundEffect.FOCUS_TICK, uiSoundsEnabled)
                    } else {
                        // Top pills are navigated via LB / RB bumpers rather than D-pad Up
                        HapticHelper.performBoundaryThud(context, hapticsEnabled)
                        UiSoundEngine.play(UiSoundEffect.BOUNDARY, uiSoundsEnabled)
                    }
                }

                GridNavEvent.MOVE_DOWN -> {
                    if (cursorRow == -1 && targets.isNotEmpty()) {
                        cursorRow = 0
                        cursorCol = 0
                        runCatching { listState.animateScrollToItem(targets[0].lazyIndex) }
                        HapticHelper.performFocusTick(context, hapticsEnabled)
                        UiSoundEngine.play(UiSoundEffect.FOCUS_TICK, uiSoundsEnabled)
                    } else if (cursorRow in 0 until targets.lastIndex) {
                        cursorRow += 1
                        val target = targets[cursorRow]
                        cursorCol = cursorCol.coerceIn(0, (target.colCount - 1).coerceAtLeast(0))
                        runCatching { listState.animateScrollToItem(target.lazyIndex) }
                        HapticHelper.performFocusTick(context, hapticsEnabled)
                        UiSoundEngine.play(UiSoundEffect.FOCUS_TICK, uiSoundsEnabled)
                    }
                }

                GridNavEvent.MOVE_LEFT -> {
                    if (cursorRow == -1) {
                        val tabs = UnifiedPickerTab.entries
                        val curIdx = tabs.indexOf(currentSelectedTabState.value)
                        if (curIdx > 0) {
                            selectedTab = tabs[curIdx - 1]
                            cursorRow = -1
                            cursorCol = curIdx - 1
                            HapticHelper.performFocusTick(context, hapticsEnabled)
                            UiSoundEngine.play(UiSoundEffect.FOCUS_TICK, uiSoundsEnabled)
                        }
                    } else {
                        val target = targets.getOrNull(cursorRow)
                        if (target != null && cursorCol > 0) {
                            cursorCol -= 1
                            HapticHelper.performFocusTick(context, hapticsEnabled)
                            UiSoundEngine.play(UiSoundEffect.FOCUS_TICK, uiSoundsEnabled)
                        }
                    }
                }

                GridNavEvent.MOVE_RIGHT -> {
                    if (cursorRow == -1) {
                        val tabs = UnifiedPickerTab.entries
                        val curIdx = tabs.indexOf(currentSelectedTabState.value)
                        if (curIdx < tabs.lastIndex) {
                            selectedTab = tabs[curIdx + 1]
                            cursorRow = -1
                            cursorCol = curIdx + 1
                            HapticHelper.performFocusTick(context, hapticsEnabled)
                            UiSoundEngine.play(UiSoundEffect.FOCUS_TICK, uiSoundsEnabled)
                        }
                    } else {
                        val target = targets.getOrNull(cursorRow)
                        if (target != null && cursorCol < target.colCount - 1) {
                            cursorCol += 1
                            HapticHelper.performFocusTick(context, hapticsEnabled)
                            UiSoundEngine.play(UiSoundEffect.FOCUS_TICK, uiSoundsEnabled)
                        }
                    }
                }

                GridNavEvent.PAGE_UP -> {
                    if (targets.isNotEmpty()) {
                        cursorRow = 0
                        cursorCol = 0
                        runCatching { listState.animateScrollToItem(targets.first().lazyIndex) }
                        HapticHelper.performFocusTick(context, hapticsEnabled)
                    }
                }

                GridNavEvent.PAGE_DOWN -> {
                    if (targets.isNotEmpty()) {
                        cursorRow = targets.lastIndex
                        cursorCol = 0
                        runCatching { listState.animateScrollToItem(targets.last().lazyIndex) }
                        HapticHelper.performFocusTick(context, hapticsEnabled)
                    }
                }

                GridNavEvent.CONFIRM -> {
                    if (cursorRow == -1) {
                        if (targets.isNotEmpty()) {
                            cursorRow = 0
                            cursorCol = 0
                            HapticHelper.performFocusTick(context, hapticsEnabled)
                            UiSoundEngine.play(UiSoundEffect.CONFIRM, uiSoundsEnabled)
                        }
                    } else {
                        val target = targets.getOrNull(cursorRow)
                        if (target != null) {
                            HapticHelper.performFocusTick(context, hapticsEnabled)
                            UiSoundEngine.play(UiSoundEffect.CONFIRM, uiSoundsEnabled)
                            target.onActivateCol(cursorCol.coerceIn(0, (target.colCount - 1).coerceAtLeast(0)))
                        }
                    }
                }
            }
        }
    }

    val osAccent = LocalKoreOsTheme.current.accent
    val activeTargetKey = cursorTargets.getOrNull(cursorRow)?.key

    KoreDialog(
        onDismissRequest = {
            closeImeToControllerCursor()
            onDismiss()
        },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        val modalShape = RoundedCornerShape(20.dp)
        Surface(
            shape = modalShape,
            color = Color.Transparent,
            border = BorderStroke(1.2.dp, accent.copy(alpha = 0.62f)),
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .widthIn(max = 680.dp)
                .clip(modalShape)
                .background(
                    Brush.verticalGradient(
                        listOf(KoreConsoleTokens.ModalTop, KoreConsoleTokens.ModalBottom)
                    )
                )
                .onPreviewKeyEvent { keyEvent ->
                    if (keyEvent.type == KeyEventType.KeyDown && keyEvent.nativeKeyEvent.repeatCount == 0) {
                        when (keyEvent.nativeKeyEvent.keyCode) {
                            KeyEvent.KEYCODE_BUTTON_L2 -> {
                                cycleTab(-1)
                                true
                            }
                            KeyEvent.KEYCODE_BUTTON_R2 -> {
                                cycleTab(1)
                                true
                            }
                            else -> false
                        }
                    } else {
                        false
                    }
                }
                .testTag("unified_emulator_picker_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = accent.copy(alpha = 0.2f),
                                border = BorderStroke(1.dp, accent.copy(alpha = 0.6f))
                            ) {
                                Text(
                                    text = system?.shortBadge ?: consoleSlug.uppercase(),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = accent,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                )
                            }
                            Text(
                                text = if (targetGame != null) {
                                    if (isMissingAlert) "Select Emulator to Launch" else "Game Emulator Override"
                                } else {
                                    "${system?.displayName ?: consoleSlug.uppercase()} Emulator"
                                },
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = if (targetGame != null) {
                                "${targetGame.title} • Active: ${currentResolved.displayName}"
                            } else {
                                "Active: ${currentResolved.displayName} (${currentResolved.resolutionSource.badgeLabel})"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    KoreConsoleIconPill(
                        icon = Icons.Default.Close,
                        contentDescription = "Close emulator picker",
                        accentColor = osAccent,
                        onClick = {
                            closeImeToControllerCursor()
                            onDismiss()
                        },
                        modifier = Modifier.testTag("unified_picker_close_button")
                    )
                }

                if (isMissingAlert && targetGame != null) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = KoreAmber.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, KoreAmber.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Warning,
                                contentDescription = null,
                                tint = KoreAmber,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Assigned emulator or RetroArch build isn't installed. Choose a replacement below to save & launch immediately.",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextPrimary
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // 4 Tabbed Sections (LB/RB + L2/R2 + touch — never steals D-pad Up)
                com.example.feature.settings.SettingsTopPillsBar(
                    items = UnifiedPickerTab.entries,
                    selectedItem = selectedTab,
                    labelFor = { it.label },
                    testTagFor = { "picker_tab_${it.tagSuffix}" },
                    onSelect = { tab ->
                        closeImeToControllerCursor()
                        selectedTab = tab
                        HapticHelper.performFocusTick(context, hapticsEnabled)
                    },
                    showShoulderBadges = true,
                    accentColor = osAccent
                )

                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "LB / RB Switch Section • D-Pad Navigate • Confirm Select • Back Cancel",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary
                )

                Spacer(modifier = Modifier.height(8.dp))
                HorizontalDivider(color = Color.White.copy(alpha = 0.08f))
                Spacer(modifier = Modifier.height(8.dp))

                // Tab Content Body
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 180.dp, max = maxContentHeight),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(bottom = 8.dp)
                ) {
                    when (selectedTab) {
                        UnifiedPickerTab.AUTO -> {
                            item(key = "smart_auto_card") {
                                val isAutoButtonHighlighted = activeTargetKey == "use_auto"
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = KoreConsoleTokens.GlassTop.copy(alpha = 0.80f),
                                    border = BorderStroke(
                                        width = if (isAutoButtonHighlighted) 2.dp else 1.dp,
                                        color = if (isAutoButtonHighlighted) osAccent else osAccent.copy(alpha = 0.42f)
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(14.dp)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.AutoAwesome,
                                                contentDescription = null,
                                                tint = osAccent,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Text(
                                                text = "Smart Auto-Match Recommendation",
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = osAccent
                                            )
                                        }
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Text(
                                            text = smartAutoMatch.displayName,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = TextPrimary
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = smartAutoMatch.matchReason,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = if (smartAutoMatch.isInstalled) CloudEmerald else KoreAmber
                                        )
                                        smartAutoMatch.retroArchCoreName?.let { coreFile ->
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Text(
                                                text = "Core: $coreFile",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = TextSecondary
                                            )
                                        }
                                        Spacer(modifier = Modifier.height(12.dp))
                                        SettingsActionButton(
                                            label = if (targetGame != null) {
                                                if (isMissingAlert) "Use Smart Auto & Launch" else "Reset Game to Console / Auto Default"
                                            } else {
                                                "Use Smart Auto-Match (Unlock Override)"
                                            },
                                            icon = if (isMissingAlert) Icons.Default.PlayArrow else Icons.Default.AutoAwesome,
                                            style = SettingsActionButtonStyle.PRIMARY,
                                            isSubFocused = isAutoButtonHighlighted,
                                            accentColor = osAccent,
                                            onClick = {
                                                HapticHelper.performFocusTick(context, hapticsEnabled)
                                                onSelectAssignment(EmulatorAssignment.Auto, isMissingAlert)
                                            },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(44.dp)
                                                .testTag("picker_use_auto_button")
                                        )
                                    }
                                }
                            }

                            if (targetGame != null && consoleOverride?.hasManualEmulatorOverride == true) {
                                val consoleTarget = SmartEmulatorResolver.resolveForConsole(
                                    consoleSlug = consoleSlug,
                                    consoleOverride = consoleOverride,
                                    inventory = inventory
                                )
                                item(key = "inherited_console_info") {
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = KoreConsoleTokens.GlassTop.copy(alpha = 0.72f),
                                        border = BorderStroke(1.dp, HardcoreGold.copy(alpha = 0.4f)),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(modifier = Modifier.padding(12.dp)) {
                                            Text(
                                                text = "Console Default Override Active",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = HardcoreGold,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Spacer(modifier = Modifier.height(2.dp))
                                            Text(
                                                text = "${consoleTarget.displayName} • Resetting this game will inherit your console rule.",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        UnifiedPickerTab.STANDALONE -> {
                            if (standalonePresets.isEmpty()) {
                                item(key = "no_standalone") {
                                    Text(
                                        text = "No curated standalone Android emulators cataloged for ${system?.displayName ?: consoleSlug}. Use RA Cores or Other Apps.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(8.dp)
                                    )
                                }
                            } else {
                                items(standalonePresets, key = { it.id }) { preset ->
                                    val installedMatch = inventory.installedStandalone.firstOrNull {
                                        it.preset.id == preset.id
                                    }
                                    val isSelected = currentResolved.preset?.id == preset.id &&
                                        !currentResolved.isRetroArch
                                    PickerChoiceRow(
                                        title = preset.displayName,
                                        subtitle = buildString {
                                            append(installedMatch?.installedPackageName ?: preset.packageName)
                                            if (preset.supportsMultiDiscM3u) append(" • .m3u")
                                            if (preset.supportsChd) append(" • .chd")
                                        },
                                        badgeText = if (installedMatch != null) "INSTALLED" else "NOT INSTALLED",
                                        badgeColor = if (installedMatch != null) CloudEmerald else MaterialTheme.colorScheme.onSurfaceVariant,
                                        isActiveSelection = isSelected,
                                        isControllerHighlighted = activeTargetKey == "standalone_${preset.id}",
                                        accent = accent,
                                        hapticsEnabled = hapticsEnabled,
                                        testTag = "picker_standalone_${preset.id}",
                                        onClick = {
                                            onSelectAssignment(
                                                EmulatorAssignment(
                                                    presetId = preset.id,
                                                    customPackage = installedMatch?.installedPackageName ?: preset.packageName
                                                ),
                                                isMissingAlert
                                            )
                                        }
                                    )
                                }
                            }
                        }

                        UnifiedPickerTab.RA_CORES -> {
                            item(key = "ra_variant_header") {
                                RetroArchVariantSelectorHeader(
                                    inventory = inventory,
                                    selectedPackage = selectedRetroArchPkg,
                                    highlightedVariantIndex = if (activeTargetKey == "ra_variants") cursorCol else null,
                                    accent = accent,
                                    hapticsEnabled = hapticsEnabled,
                                    onSelectPackage = { selectedRetroArchPkg = it }
                                )
                            }

                            if (detectedCoresForConsole.isNotEmpty()) {
                                item(key = "detected_cores_label") {
                                    Text(
                                        text = "DETECTED DOWNLOADED CORES (${detectedCoresForConsole.size})",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = CloudEmerald,
                                        modifier = Modifier.padding(top = 4.dp)
                                    )
                                }
                                items(detectedCoresForConsole, key = { "det_${it.coreFileName}" }) { core ->
                                    val isSelected = currentResolved.retroArchCoreName.equals(
                                        core.coreFileName,
                                        ignoreCase = true
                                    )
                                    PickerChoiceRow(
                                        title = core.displayName,
                                        subtitle = "${core.coreFileName} • Found in ${core.source}",
                                        badgeText = "DOWNLOADED",
                                        badgeColor = CloudEmerald,
                                        isActiveSelection = isSelected,
                                        isControllerHighlighted = activeTargetKey == "det_${core.coreFileName}",
                                        accent = accent,
                                        hapticsEnabled = hapticsEnabled,
                                        testTag = "picker_ra_detected_${core.coreFileName}",
                                        onClick = {
                                            onSelectAssignment(
                                                EmulatorAssignment(
                                                    presetId = core.presetId,
                                                    retroArchCoreName = core.coreFileName,
                                                    retroArchPackage = selectedRetroArchPkg
                                                ),
                                                isMissingAlert
                                            )
                                        }
                                    )
                                }
                            } else {
                                item(key = "no_detected_ra_note") {
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = KoreConsoleTokens.GlassTop.copy(alpha = 0.72f),
                                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f)),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = if (inventory.hasAnyRetroArch) {
                                                "No downloaded ${system?.shortBadge ?: consoleSlug.uppercase()} cores were readable in RetroArch config/playlists yet. Pick a recommended core below or browse a .so/.info file."
                                            } else {
                                                "RetroArch is not currently installed. You can still pre-select a core or install RetroArch 64-bit."
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = TextSecondary,
                                            modifier = Modifier.padding(10.dp)
                                        )
                                    }
                                }
                            }

                            if (remainingConsolePresets.isNotEmpty()) {
                                item(key = "recommended_ra_label") {
                                    Text(
                                        text = "RECOMMENDED ${system?.shortBadge ?: consoleSlug.uppercase()} CORES",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = osAccent,
                                        modifier = Modifier.padding(top = 6.dp)
                                    )
                                }
                                items(remainingConsolePresets, key = { "rec_${it.id}" }) { preset ->
                                    val coreFile = preset.retroArchCoreName ?: return@items
                                    val isSelected = currentResolved.retroArchCoreName.equals(
                                        coreFile,
                                        ignoreCase = true
                                    )
                                    PickerChoiceRow(
                                        title = preset.displayName,
                                        subtitle = buildString {
                                            append(coreFile)
                                            if (preset.supportsMultiDiscM3u) append(" • .m3u")
                                            if (preset.supportsChd) append(" • .chd")
                                        },
                                        badgeText = "CORE",
                                        badgeColor = osAccent,
                                        isActiveSelection = isSelected,
                                        isControllerHighlighted = activeTargetKey == "rec_${preset.id}",
                                        accent = accent,
                                        hapticsEnabled = hapticsEnabled,
                                        testTag = "picker_ra_preset_${preset.id}",
                                        onClick = {
                                            onSelectAssignment(
                                                EmulatorAssignment(
                                                    presetId = preset.id,
                                                    retroArchCoreName = coreFile,
                                                    retroArchPackage = selectedRetroArchPkg
                                                ),
                                                isMissingAlert
                                            )
                                        }
                                    )
                                }
                            }

                            // Expandable "Show All Known Cores" + Browse .so/.info File + Manual Fallback
                            item(key = "expand_all_cores_controls") {
                                val isToggleAllHighlighted = activeTargetKey == "ra_controls_top" && cursorCol == 0
                                val isBrowseHighlighted = activeTargetKey == "ra_controls_top" && cursorCol == 1
                                val isManualToggleHighlighted = activeTargetKey == "ra_manual_toggle"
                                val isManualInputHighlighted = activeTargetKey == "ra_manual_box" && cursorCol == 0
                                val isManualApplyHighlighted = activeTargetKey == "ra_manual_box" && cursorCol == 1

                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        SettingsActionButton(
                                            label = if (showAllKnownCores) "Hide All Cores" else "All Known Cores",
                                            icon = if (showAllKnownCores) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                            style = SettingsActionButtonStyle.SECONDARY,
                                            isSubFocused = isToggleAllHighlighted,
                                            accentColor = osAccent,
                                            onClick = {
                                                showAllKnownCores = !showAllKnownCores
                                                HapticHelper.performFocusTick(context, hapticsEnabled)
                                            },
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(42.dp)
                                                .testTag("picker_toggle_all_cores_button")
                                        )
                                        SettingsActionButton(
                                            label = "Browse .so/.info",
                                            icon = Icons.Default.FolderOpen,
                                            style = SettingsActionButtonStyle.SECONDARY,
                                            isSubFocused = isBrowseHighlighted,
                                            accentColor = osAccent,
                                            onClick = {
                                                HapticHelper.performFocusTick(context, hapticsEnabled)
                                                runCatching {
                                                    browseCoreFileLauncher.launch(arrayOf("*/*"))
                                                }
                                            },
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(42.dp)
                                                .testTag("picker_browse_core_file_button")
                                        )
                                    }

                                    KoreConsolePill(
                                        label = if (showManualCoreInput) "Hide Custom Core Filename" else "Enter Custom Core Filename Manually…",
                                        selected = isManualToggleHighlighted,
                                        accentColor = osAccent,
                                        onClick = { showManualCoreInput = !showManualCoreInput },
                                        height = 34.dp,
                                        modifier = Modifier.testTag("picker_manual_core_toggle")
                                    )

                                    if (showManualCoreInput) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Surface(
                                                shape = RoundedCornerShape(10.dp),
                                                color = Color.Transparent,
                                                border = if (isManualInputHighlighted && !isManualCoreFocused) {
                                                    BorderStroke(2.dp, accent)
                                                } else null,
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                OutlinedTextField(
                                                    value = manualCoreDraft,
                                                    onValueChange = { manualCoreDraft = it },
                                                    label = { Text("e.g. mgba_libretro_android.so") },
                                                    singleLine = true,
                                                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                                                    keyboardActions = KeyboardActions(
                                                        onDone = { closeImeToControllerCursor() }
                                                    ),
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .focusRequester(manualCoreFocusRequester)
                                                        .onFocusChanged { isManualCoreFocused = it.isFocused }
                                                        .testTag("picker_manual_core_input")
                                                )
                                            }
                                            Button(
                                                onClick = applyManualCoreDraft,
                                                shape = RoundedCornerShape(10.dp),
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = osAccent,
                                                    contentColor = Color.Black
                                                ),
                                                border = if (isManualApplyHighlighted) {
                                                    BorderStroke(2.dp, Color.White)
                                                } else null,
                                                modifier = Modifier
                                                    .heightIn(min = 44.dp)
                                                    .testTag("picker_manual_core_apply")
                                            ) {
                                                Text("Apply", fontWeight = FontWeight.Bold)
                                            }
                                        }
                                    }
                                }
                            }

                            if (showAllKnownCores) {
                                if (otherDetectedCores.isNotEmpty()) {
                                    item(key = "other_detected_label") {
                                        Text(
                                            text = "OTHER DETECTED DOWNLOADED CORES",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = CloudEmerald,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    items(otherDetectedCores, key = { "other_det_${it.coreFileName}" }) { core ->
                                        PickerChoiceRow(
                                            title = core.displayName,
                                            subtitle = "${core.coreFileName} • ${core.source}",
                                            badgeText = "DOWNLOADED",
                                            badgeColor = CloudEmerald,
                                            isActiveSelection = currentResolved.retroArchCoreName.equals(
                                                core.coreFileName,
                                                ignoreCase = true
                                            ),
                                            isControllerHighlighted = activeTargetKey == "other_det_${core.coreFileName}",
                                            accent = accent,
                                            hapticsEnabled = hapticsEnabled,
                                            testTag = "picker_other_det_${core.coreFileName}",
                                            onClick = {
                                                onSelectAssignment(
                                                    EmulatorAssignment(
                                                        presetId = core.presetId,
                                                        retroArchCoreName = core.coreFileName,
                                                        retroArchPackage = selectedRetroArchPkg
                                                    ),
                                                    isMissingAlert
                                                )
                                            }
                                        )
                                    }
                                }

                                if (extraKnownRaPresets.isNotEmpty()) {
                                    item(key = "all_catalog_cores_label") {
                                        Text(
                                            text = "ALL CATALOG RETROARCH CORES",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    items(extraKnownRaPresets, key = { "all_${it.id}" }) { preset ->
                                        val coreFile = preset.retroArchCoreName ?: return@items
                                        PickerChoiceRow(
                                            title = preset.displayName,
                                            subtitle = coreFile,
                                            badgeText = if (inventory.isCoreDetected(coreFile)) "DOWNLOADED" else "KNOWN",
                                            badgeColor = if (inventory.isCoreDetected(coreFile)) CloudEmerald else MaterialTheme.colorScheme.onSurfaceVariant,
                                            isActiveSelection = currentResolved.retroArchCoreName.equals(
                                                coreFile,
                                                ignoreCase = true
                                            ),
                                            isControllerHighlighted = activeTargetKey == "all_cat_${preset.id}",
                                            accent = accent,
                                            hapticsEnabled = hapticsEnabled,
                                            testTag = "picker_catalog_ra_${preset.id}",
                                            onClick = {
                                                onSelectAssignment(
                                                    EmulatorAssignment(
                                                        presetId = preset.id,
                                                        retroArchCoreName = coreFile,
                                                        retroArchPackage = selectedRetroArchPkg
                                                    ),
                                                    isMissingAlert
                                                )
                                            }
                                        )
                                    }
                                }
                            }
                        }

                        UnifiedPickerTab.OTHER_APPS -> {
                            item(key = "other_apps_controls") {
                                val isEmuFilterHighlighted = activeTargetKey == "other_apps_filters" && cursorCol == 0
                                val isAllFilterHighlighted = activeTargetKey == "other_apps_filters" && cursorCol == 1
                                val isSearchHighlighted = activeTargetKey == "other_apps_search"

                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(50),
                                            color = Color.Transparent,
                                            border = if (isEmuFilterHighlighted) {
                                                BorderStroke(2.dp, Color.White)
                                            } else {
                                                null
                                            }
                                        ) {
                                            KoreConsolePill(
                                                label = "Emulator-Like (${inventory.emulatorLikeApps.size})",
                                                selected = !showAllAndroidApps,
                                                accentColor = accent,
                                                height = 40.dp,
                                                onClick = {
                                                    showAllAndroidApps = false
                                                    HapticHelper.performFocusTick(context, hapticsEnabled)
                                                },
                                                modifier = Modifier
                                                    .padding(if (isEmuFilterHighlighted) 2.dp else 0.dp)
                                                    .heightIn(min = 48.dp)
                                                    .testTag("picker_filter_emulator_like")
                                            )
                                        }
                                        Surface(
                                            shape = RoundedCornerShape(50),
                                            color = Color.Transparent,
                                            border = if (isAllFilterHighlighted) {
                                                BorderStroke(2.dp, Color.White)
                                            } else {
                                                null
                                            }
                                        ) {
                                            KoreConsolePill(
                                                label = "All Android Apps (${inventory.allInstalledApps.size})",
                                                selected = showAllAndroidApps,
                                                accentColor = accent,
                                                height = 40.dp,
                                                onClick = {
                                                    showAllAndroidApps = true
                                                    HapticHelper.performFocusTick(context, hapticsEnabled)
                                                },
                                                modifier = Modifier
                                                    .padding(if (isAllFilterHighlighted) 2.dp else 0.dp)
                                                    .heightIn(min = 48.dp)
                                                    .testTag("picker_filter_all_apps")
                                            )
                                        }
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = Color.Transparent,
                                        border = if (isSearchHighlighted && !isOtherAppsSearchFocused) {
                                            BorderStroke(2.dp, accent)
                                        } else null,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        OutlinedTextField(
                                            value = otherAppsSearch,
                                            onValueChange = { otherAppsSearch = it },
                                            placeholder = { Text("Filter installed apps…") },
                                            singleLine = true,
                                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                                            keyboardActions = KeyboardActions(
                                                onDone = { closeImeToControllerCursor() }
                                            ),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .focusRequester(otherAppsSearchFocusRequester)
                                                .onFocusChanged { isOtherAppsSearchFocused = it.isFocused }
                                                .testTag("picker_other_apps_search")
                                        )
                                    }
                                }
                            }

                            if (filteredOtherApps.isEmpty()) {
                                item(key = "no_other_apps") {
                                    Text(
                                        text = "No matching installed apps found. Try toggling 'All Android Apps' or clearing the filter.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(8.dp)
                                    )
                                }
                            } else {
                                items(filteredOtherApps, key = { it.packageName }) { app: InstalledAppInfo ->
                                    val isSelected = currentResolved.packageName == app.packageName &&
                                        !currentResolved.isRetroArch
                                    PickerChoiceRow(
                                        title = app.label,
                                        subtitle = app.packageName,
                                        badgeText = "APP",
                                        badgeColor = accent,
                                        isActiveSelection = isSelected,
                                        isControllerHighlighted = activeTargetKey == "other_app_${app.packageName}",
                                        accent = accent,
                                        hapticsEnabled = hapticsEnabled,
                                        testTag = "picker_app_${app.packageName}",
                                        onClick = {
                                            val matchedPreset = ConsoleCatalog.findPresetByPackage(app.packageName)
                                            onSelectAssignment(
                                                EmulatorAssignment(
                                                    presetId = matchedPreset?.id,
                                                    customPackage = app.packageName
                                                ),
                                                isMissingAlert
                                            )
                                        }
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

@Composable
private fun RetroArchVariantSelectorHeader(
    inventory: EmulatorInventorySnapshot,
    selectedPackage: String,
    highlightedVariantIndex: Int?,
    accent: Color,
    hapticsEnabled: Boolean,
    onSelectPackage: (String) -> Unit
) {
    val context = LocalContext.current
    val installed = inventory.installedRetroArch
    val activeInstall = inventory.retroArchInstallFor(selectedPackage)

    val headerShape = RoundedCornerShape(12.dp)
    Surface(
        shape = headerShape,
        color = Color.Transparent,
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.10f)),
        modifier = Modifier
            .fillMaxWidth()
            .clip(headerShape)
            .background(
                Brush.verticalGradient(
                    listOf(
                        KoreConsoleTokens.GlassTop.copy(alpha = 0.78f),
                        KoreConsoleTokens.GlassBottom.copy(alpha = 0.72f)
                    )
                )
            )
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Memory,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "RetroArch Build",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                }
                Text(
                    text = if (installed.isEmpty()) "Not Installed" else "${installed.size} installed",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (installed.isNotEmpty()) CloudEmerald else KoreAmber
                )
            }

            if (installed.size > 1) {
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    installed.forEachIndexed { idx, ra ->
                        val isChosen = ra.variant.packageName == selectedPackage
                        val isHighlighted = highlightedVariantIndex == idx
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (isChosen) {
                                accent.copy(alpha = 0.22f)
                            } else {
                                KoreConsoleTokens.GlassBottom.copy(alpha = 0.72f)
                            },
                            border = BorderStroke(
                                width = when {
                                    isHighlighted -> 2.dp
                                    isChosen -> 1.5.dp
                                    else -> 1.dp
                                },
                                color = when {
                                    isHighlighted -> Color.White
                                    isChosen -> accent
                                    else -> Color.White.copy(alpha = 0.10f)
                                }
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .clickable {
                                    onSelectPackage(ra.variant.packageName)
                                    HapticHelper.performFocusTick(context, hapticsEnabled)
                                }
                                .testTag("ra_variant_pill_${ra.variant.packageName}")
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = ra.variant.shortLabel,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (isChosen) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isChosen) accent else TextPrimary
                                )
                            }
                        }
                    }
                }
            } else if (activeInstall != null) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "${activeInstall.variant.displayName} (${activeInstall.variant.packageName})",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            activeInstall?.configFilePath?.let { cfg ->
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "cfg: $cfg",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun PickerChoiceRow(
    title: String,
    subtitle: String,
    badgeText: String,
    badgeColor: Color,
    isActiveSelection: Boolean,
    isControllerHighlighted: Boolean = false,
    accent: Color,
    hapticsEnabled: Boolean,
    testTag: String,
    onClick: () -> Unit
) {
    val context = LocalContext.current
    var isFocused by remember { mutableStateOf(false) }
    val highlighted = isControllerHighlighted || isFocused
    val scale by animateFloatAsState(
        targetValue = if (highlighted) 1.015f else 1f,
        animationSpec = tween(120),
        label = "picker_choice_scale"
    )

    val rowShape = RoundedCornerShape(12.dp)
    Surface(
        shape = rowShape,
        color = Color.Transparent,
        border = BorderStroke(
            width = if (highlighted) 2.dp else 1.dp,
            color = when {
                highlighted -> accent
                isActiveSelection -> accent.copy(alpha = 0.58f)
                else -> Color.White.copy(alpha = 0.10f)
            }
        ),
        modifier = Modifier
            .fillMaxWidth()
            .scale(scale)
            .clip(rowShape)
            .background(
                when {
                    highlighted -> Brush.verticalGradient(
                        listOf(
                            accent.copy(alpha = 0.22f),
                            KoreConsoleTokens.GlassBottom.copy(alpha = 0.90f)
                        )
                    )
                    isActiveSelection -> Brush.verticalGradient(
                        listOf(
                            accent.copy(alpha = 0.12f),
                            KoreConsoleTokens.GlassBottom.copy(alpha = 0.88f)
                        )
                    )
                    else -> Brush.verticalGradient(
                        listOf(
                            KoreConsoleTokens.GlassTop.copy(alpha = 0.78f),
                            KoreConsoleTokens.GlassBottom.copy(alpha = 0.86f)
                        )
                    )
                }
            )
            .heightIn(min = 56.dp)
            .onFocusChanged { state ->
                if (state.isFocused && !isFocused) {
                    HapticHelper.performFocusTick(context, hapticsEnabled)
                }
                isFocused = state.isFocused
            }
            .focusable()
            .clickable {
                HapticHelper.performFocusTick(context, hapticsEnabled)
                onClick()
            }
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = if (isActiveSelection) Icons.Default.CheckCircle else Icons.Default.SportsEsports,
                contentDescription = null,
                tint = if (isActiveSelection || highlighted) accent else TextSecondary,
                modifier = Modifier.size(20.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = badgeColor.copy(alpha = 0.16f),
                border = BorderStroke(1.dp, badgeColor.copy(alpha = 0.45f))
            ) {
                Text(
                    text = badgeText,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = badgeColor,
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                )
            }
        }
    }
}

private fun resolveDocumentDisplayName(context: Context, uri: Uri): String? {
    runCatching {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
            ?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) return cursor.getString(idx)
                }
            }
    }
    return uri.lastPathSegment?.substringAfterLast('/')?.substringAfterLast(':')
}
