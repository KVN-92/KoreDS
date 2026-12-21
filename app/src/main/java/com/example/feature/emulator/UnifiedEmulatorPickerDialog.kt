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
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import com.example.ui.components.KoreDialog
import com.example.data.launcher.DetectedRetroArchCore
import com.example.data.launcher.EmulatorAssignment
import com.example.data.launcher.EmulatorInventoryScanner
import com.example.data.launcher.EmulatorInventorySnapshot
import com.example.data.launcher.SmartEmulatorResolver
import com.example.data.local.ConsoleOverrideEntity
import com.example.data.local.GameEntity
import com.example.model.ConsoleCatalog
import com.example.model.EmulatorPreset
import com.example.model.SecondScreenLaunchPolicy
import com.example.ui.theme.CloudEmerald
import com.example.ui.theme.HardcoreGold
import com.example.ui.theme.KoreCyan
import com.example.ui.theme.KoreAmber
import com.example.util.HapticHelper

private enum class UnifiedPickerTab(val label: String, val tagSuffix: String) {
    AUTO("Auto", "auto"),
    STANDALONE("Standalone", "standalone"),
    RA_CORES("RA Cores", "ra_cores"),
    OTHER_APPS("Other Apps", "other_apps")
}

/**
 * Controller-first tabbed Unified Emulator & RetroArch Core Picker.
 * Shared across Emulator Manager (per-console override), Game Companion Deck, Game Grid X/Y
 * quick shortcut, and Missing-Emulator launch prompts.
 *
 * Supports L2/R2 tab switching, multi-variant RetroArch build selector pill (64-bit / Play / 32-bit),
 * detected downloaded cores first + expandable all-cores catalog, `.so`/`.info` file browsing before
 * manual text entry, and emulator-like app filtering with an All Apps toggle.
 */
@Composable
fun UnifiedEmulatorPickerDialog(
    consoleSlug: String,
    consoleOverride: ConsoleOverrideEntity?,
    inventory: EmulatorInventorySnapshot,
    targetGame: GameEntity? = null,
    isMissingAlert: Boolean = false,
    hapticsEnabled: Boolean = true,
    maxContentHeight: Dp = 440.dp,
    onSelectAssignment: (assignment: EmulatorAssignment, launchImmediately: Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val system = remember(consoleSlug) { ConsoleCatalog.getBySlug(consoleSlug) }
    val accent = remember(system) { system?.let { Color(it.accentColorHex) } ?: KoreCyan }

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

    val allKnownRaPresets = remember {
        ConsoleCatalog.allRetroArchCorePresets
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

    val cycleTab: (Int) -> Unit = { delta ->
        val entries = UnifiedPickerTab.entries
        val next = entries[(entries.indexOf(selectedTab) + delta).mod(entries.size)]
        selectedTab = next
        HapticHelper.performFocusTick(context, hapticsEnabled)
    }

    KoreDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            border = BorderStroke(1.5.dp, accent.copy(alpha = 0.65f)),
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .widthIn(max = 680.dp)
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
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("unified_picker_close_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close emulator picker"
                        )
                    }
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
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // 4 Tabbed Sections (L2/R2 + touch)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    UnifiedPickerTab.entries.forEach { tab ->
                        val isSelected = selectedTab == tab
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (isSelected) accent.copy(alpha = 0.22f) else MaterialTheme.colorScheme.surfaceContainer,
                            border = BorderStroke(
                                width = if (isSelected) 1.5.dp else 1.dp,
                                color = if (isSelected) accent else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .clickable {
                                    selectedTab = tab
                                    HapticHelper.performFocusTick(context, hapticsEnabled)
                                }
                                .testTag("picker_tab_${tab.tagSuffix}")
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 8.dp)
                            ) {
                                Text(
                                    text = tab.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isSelected) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "L2 / R2 Switch Section • Confirm Select • Back Cancel",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(8.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                Spacer(modifier = Modifier.height(8.dp))

                // Tab Content Body
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 180.dp, max = maxContentHeight),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(bottom = 8.dp)
                ) {
                    when (selectedTab) {
                        UnifiedPickerTab.AUTO -> {
                            item(key = "smart_auto_card") {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainer,
                                    border = BorderStroke(1.dp, KoreCyan.copy(alpha = 0.45f)),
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
                                                tint = KoreCyan,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Text(
                                                text = "Smart Auto-Match Recommendation",
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = KoreCyan
                                            )
                                        }
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Text(
                                            text = smartAutoMatch.displayName,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold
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
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Spacer(modifier = Modifier.height(12.dp))
                                        Button(
                                            onClick = {
                                                HapticHelper.performFocusTick(context, hapticsEnabled)
                                                onSelectAssignment(EmulatorAssignment.Auto, isMissingAlert)
                                            },
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = KoreCyan,
                                                contentColor = Color.Black
                                            ),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(min = 48.dp)
                                                .testTag("picker_use_auto_button")
                                        ) {
                                            Icon(
                                                imageVector = if (isMissingAlert) Icons.Default.PlayArrow else Icons.Default.AutoAwesome,
                                                contentDescription = null,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = if (targetGame != null) {
                                                    if (isMissingAlert) "Use Smart Auto & Launch" else "Reset Game to Console / Auto Default"
                                                } else {
                                                    "Use Smart Auto-Match (Unlock Override)"
                                                },
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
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
                                        color = MaterialTheme.colorScheme.surfaceContainer,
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
                            // RetroArch Variant Selector Header
                            item(key = "ra_variant_header") {
                                RetroArchVariantSelectorHeader(
                                    inventory = inventory,
                                    selectedPackage = selectedRetroArchPkg,
                                    accent = accent,
                                    hapticsEnabled = hapticsEnabled,
                                    onSelectPackage = { selectedRetroArchPkg = it }
                                )
                            }

                            // Detected Downloaded Cores first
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
                                        color = MaterialTheme.colorScheme.surfaceContainer,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = if (inventory.hasAnyRetroArch) {
                                                "No downloaded ${system?.shortBadge ?: consoleSlug.uppercase()} cores were readable in RetroArch config/playlists yet. Pick a recommended core below or browse a .so/.info file."
                                            } else {
                                                "RetroArch is not currently installed. You can still pre-select a core or install RetroArch 64-bit."
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(10.dp)
                                        )
                                    }
                                }
                            }

                            // Recommended known RA cores for this console (excluding already shown detected ones)
                            val detectedFileSet = detectedCoresForConsole.map { it.coreFileName.lowercase() }.toSet()
                            val remainingConsolePresets = knownConsoleRaPresets.filter {
                                it.retroArchCoreName?.lowercase() !in detectedFileSet
                            }
                            if (remainingConsolePresets.isNotEmpty()) {
                                item(key = "recommended_ra_label") {
                                    Text(
                                        text = "RECOMMENDED ${system?.shortBadge ?: consoleSlug.uppercase()} CORES",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = KoreCyan,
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
                                        badgeColor = KoreCyan,
                                        isActiveSelection = isSelected,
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
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        OutlinedButton(
                                            onClick = {
                                                showAllKnownCores = !showAllKnownCores
                                                HapticHelper.performFocusTick(context, hapticsEnabled)
                                            },
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 48.dp)
                                                .testTag("picker_toggle_all_cores_button")
                                        ) {
                                            Icon(
                                                imageVector = if (showAllKnownCores) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                                contentDescription = null,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                text = if (showAllKnownCores) "Hide All Cores" else "All Known Cores",
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }

                                        OutlinedButton(
                                            onClick = {
                                                HapticHelper.performFocusTick(context, hapticsEnabled)
                                                runCatching {
                                                    browseCoreFileLauncher.launch(arrayOf("*/*"))
                                                }
                                            },
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 48.dp)
                                                .testTag("picker_browse_core_file_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.FolderOpen,
                                                contentDescription = null,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                text = "Browse .so/.info",
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }

                                    TextButton(
                                        onClick = { showManualCoreInput = !showManualCoreInput },
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("picker_manual_core_toggle")
                                    ) {
                                        Text(
                                            text = if (showManualCoreInput) "Hide Custom Core Filename" else "Enter Custom Core Filename Manually…"
                                        )
                                    }

                                    if (showManualCoreInput) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            OutlinedTextField(
                                                value = manualCoreDraft,
                                                onValueChange = { manualCoreDraft = it },
                                                label = { Text("e.g. mgba_libretro_android.so") },
                                                singleLine = true,
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .testTag("picker_manual_core_input")
                                            )
                                            Button(
                                                onClick = {
                                                    val clean = manualCoreDraft.trim()
                                                    if (clean.isNotBlank()) {
                                                        val normalized = EmulatorInventoryScanner
                                                            .normalizeToAndroidCoreFilename(clean)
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
                                                },
                                                modifier = Modifier
                                                    .heightIn(min = 48.dp)
                                                    .testTag("picker_manual_core_apply")
                                            ) {
                                                Text("Apply")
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

                                val shownIds = knownConsoleRaPresets.map { it.id }.toSet()
                                val extraKnown = allKnownRaPresets.filter { it.id !in shownIds }
                                if (extraKnown.isNotEmpty()) {
                                    item(key = "all_catalog_cores_label") {
                                        Text(
                                            text = "ALL CATALOG RETROARCH CORES",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    items(extraKnown, key = { "all_${it.id}" }) { preset ->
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
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        FilterChip(
                                            selected = !showAllAndroidApps,
                                            onClick = {
                                                showAllAndroidApps = false
                                                HapticHelper.performFocusTick(context, hapticsEnabled)
                                            },
                                            label = { Text("Emulator-Like (${inventory.emulatorLikeApps.size})") },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = accent.copy(alpha = 0.22f),
                                                selectedLabelColor = accent
                                            ),
                                            modifier = Modifier
                                                .heightIn(min = 48.dp)
                                                .testTag("picker_filter_emulator_like")
                                        )
                                        FilterChip(
                                            selected = showAllAndroidApps,
                                            onClick = {
                                                showAllAndroidApps = true
                                                HapticHelper.performFocusTick(context, hapticsEnabled)
                                            },
                                            label = { Text("All Android Apps (${inventory.allInstalledApps.size})") },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = accent.copy(alpha = 0.22f),
                                                selectedLabelColor = accent
                                            ),
                                            modifier = Modifier
                                                .heightIn(min = 48.dp)
                                                .testTag("picker_filter_all_apps")
                                        )
                                    }
                                    OutlinedTextField(
                                        value = otherAppsSearch,
                                        onValueChange = { otherAppsSearch = it },
                                        placeholder = { Text("Filter installed apps…") },
                                        singleLine = true,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("picker_other_apps_search")
                                    )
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
                                items(filteredOtherApps, key = { it.packageName }) { app ->
                                    val isSelected = currentResolved.packageName == app.packageName &&
                                        !currentResolved.isRetroArch
                                    PickerChoiceRow(
                                        title = app.label,
                                        subtitle = app.packageName,
                                        badgeText = "APP",
                                        badgeColor = accent,
                                        isActiveSelection = isSelected,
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
    accent: Color,
    hapticsEnabled: Boolean,
    onSelectPackage: (String) -> Unit
) {
    val context = LocalContext.current
    val installed = inventory.installedRetroArch
    val activeInstall = inventory.retroArchInstallFor(selectedPackage)

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth()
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
                        fontWeight = FontWeight.Bold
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
                    installed.forEach { ra ->
                        val isChosen = ra.variant.packageName == selectedPackage
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (isChosen) accent.copy(alpha = 0.24f) else MaterialTheme.colorScheme.surfaceContainerHigh,
                            border = BorderStroke(
                                width = if (isChosen) 1.5.dp else 1.dp,
                                color = if (isChosen) accent else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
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
                                    color = if (isChosen) accent else MaterialTheme.colorScheme.onSurface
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
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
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
    accent: Color,
    hapticsEnabled: Boolean,
    testTag: String,
    onClick: () -> Unit
) {
    val context = LocalContext.current
    var isFocused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (isFocused) 1.015f else 1f,
        animationSpec = tween(120),
        label = "picker_choice_scale"
    )

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = when {
            isFocused -> accent.copy(alpha = 0.16f)
            isActiveSelection -> MaterialTheme.colorScheme.surfaceContainerHighest
            else -> MaterialTheme.colorScheme.surfaceContainer
        },
        border = BorderStroke(
            width = if (isFocused) 2.dp else 1.dp,
            color = when {
                isFocused -> accent
                isActiveSelection -> accent.copy(alpha = 0.55f)
                else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
            }
        ),
        modifier = Modifier
            .fillMaxWidth()
            .scale(scale)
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
                tint = if (isActiveSelection || isFocused) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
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
