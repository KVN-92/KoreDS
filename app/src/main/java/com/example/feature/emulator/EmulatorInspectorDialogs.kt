package com.example.feature.emulator

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import com.example.data.launcher.EmulatorInventorySnapshot
import com.example.feature.shell.GridNavEvent
import com.example.ui.components.KoreDialog
import com.example.ui.theme.CloudEmerald
import com.example.ui.theme.KoreAmber
import com.example.ui.theme.KoreCyan
import com.example.util.HapticHelper
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow

/**
 * Diagnostic Inspector modal showing every detected RetroArch build (64-bit / Play / 32-bit),
 * discovered `retroarch.cfg` and core paths, all downloaded RetroArch cores (with discovery signal),
 * and every installed standalone emulator matched against the KoreDS catalog.
 *
 * Fully navigable with controller D-pad (Up/Down scrolls list; Left/Right switches Rescan/Close;
 * Confirm activates the highlighted footer button).
 */
@Composable
fun EmulatorInspectorDialog(
    inventory: EmulatorInventorySnapshot,
    isScanning: Boolean,
    maxContentHeight: Dp = 440.dp,
    hapticsEnabled: Boolean = true,
    gridNavEvents: SharedFlow<GridNavEvent> = remember { MutableSharedFlow() },
    onRescanNow: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val listState = rememberLazyListState()
    // 0 = Rescan Now, 1 = Close (default safe highlight)
    var focusedFooterButton by remember { mutableIntStateOf(1) }

    val latestScanning by rememberUpdatedState(isScanning)
    val latestRescan by rememberUpdatedState(onRescanNow)
    val latestDismiss by rememberUpdatedState(onDismiss)
    val latestHaptics by rememberUpdatedState(hapticsEnabled)

    LaunchedEffect(gridNavEvents) {
        gridNavEvents.collect { event ->
            when (event) {
                GridNavEvent.MOVE_UP -> {
                    listState.scrollBy(-140f)
                }
                GridNavEvent.MOVE_DOWN -> {
                    listState.scrollBy(140f)
                }
                GridNavEvent.PAGE_UP -> {
                    listState.scrollBy(-320f)
                }
                GridNavEvent.PAGE_DOWN -> {
                    listState.scrollBy(320f)
                }
                GridNavEvent.MOVE_LEFT -> {
                    if (focusedFooterButton > 0) {
                        HapticHelper.performFocusTick(context, latestHaptics)
                        focusedFooterButton = 0
                    }
                }
                GridNavEvent.MOVE_RIGHT -> {
                    if (focusedFooterButton < 1) {
                        HapticHelper.performFocusTick(context, latestHaptics)
                        focusedFooterButton = 1
                    }
                }
                GridNavEvent.CONFIRM -> {
                    if (focusedFooterButton == 0) {
                        if (!latestScanning) latestRescan()
                    } else {
                        latestDismiss()
                    }
                }
            }
        }
    }

    KoreDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            border = BorderStroke(1.5.dp, KoreCyan.copy(alpha = 0.6f)),
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .widthIn(max = 680.dp)
                .testTag("emulator_inspector_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Installed Emulators & RetroArch Inspector",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${inventory.installedStandalone.size} standalone • ${inventory.installedRetroArch.size} RetroArch build(s) • ${inventory.detectedCores.size} core(s) detected",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("inspector_close_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close inspector"
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                Spacer(modifier = Modifier.height(8.dp))

                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 180.dp, max = maxContentHeight),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(bottom = 8.dp)
                ) {
                    // Section 1: Installed RetroArch Variants
                    item(key = "sec_ra_builds") {
                        Text(
                            text = "RETROARCH INSTALLATIONS (${inventory.installedRetroArch.size})",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = KoreCyan
                        )
                    }
                    if (inventory.installedRetroArch.isEmpty()) {
                        item(key = "no_ra_builds") {
                            InspectorEmptyCard("No RetroArch builds detected (checked 64-bit, Play Store, and 32-bit packages).")
                        }
                    } else {
                        items(inventory.installedRetroArch, key = { it.variant.packageName }) { ra ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                border = BorderStroke(1.dp, CloudEmerald.copy(alpha = 0.4f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Memory,
                                            contentDescription = null,
                                            tint = CloudEmerald,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = "${ra.variant.displayName} (${ra.variant.packageName})",
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "Config: ${ra.configFilePath ?: "Not readable (Scoped Storage)"}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = "Cores Dir: ${ra.coreDirectoryPath ?: "Private /data/data (use playlists/config/manual)"}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }

                    // Section 2: Detected RetroArch Cores
                    item(key = "sec_ra_cores") {
                        Text(
                            text = "DETECTED DOWNLOADED RETROARCH CORES (${inventory.detectedCores.size})",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = CloudEmerald,
                            modifier = Modifier.padding(top = 6.dp)
                        )
                    }
                    if (inventory.detectedCores.isEmpty()) {
                        item(key = "no_ra_cores") {
                            InspectorEmptyCard("No downloaded RetroArch core metadata found yet in retroarch.cfg, cores/, playlists/, config/, or info/.")
                        }
                    } else {
                        items(inventory.detectedCores, key = { "insp_core_${it.coreFileName}" }) { core ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = core.displayName,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Medium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${core.coreFileName} • ${core.source}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    if (core.consoleSlugs.isNotEmpty()) {
                                        Text(
                                            text = core.consoleSlugs.take(3).joinToString("/") { it.uppercase() },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = KoreCyan,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Section 3: Installed Standalone Emulators
                    item(key = "sec_standalone") {
                        Text(
                            text = "INSTALLED STANDALONE EMULATORS (${inventory.installedStandalone.size})",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = KoreCyan,
                            modifier = Modifier.padding(top = 6.dp)
                        )
                    }
                    if (inventory.installedStandalone.isEmpty()) {
                        item(key = "no_standalone_installed") {
                            InspectorEmptyCard("No cataloged standalone emulators detected on this device.")
                        }
                    } else {
                        items(inventory.installedStandalone, key = { "insp_sa_${it.preset.id}" }) { sa ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.SportsEsports,
                                        contentDescription = null,
                                        tint = CloudEmerald,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = sa.preset.displayName,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${sa.installedPackageName} • Recipe: ${sa.preset.launchRecipe.name}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Text(
                                        text = sa.preset.consoleSlugs.joinToString("/") { it.uppercase() },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = CloudEmerald,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    val rescanHighlighted = focusedFooterButton == 0
                    val closeHighlighted = focusedFooterButton == 1

                    OutlinedButton(
                        onClick = onRescanNow,
                        enabled = !isScanning,
                        border = BorderStroke(
                            width = if (rescanHighlighted) 2.dp else 1.dp,
                            color = if (rescanHighlighted) KoreCyan else MaterialTheme.colorScheme.outline
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("inspector_rescan_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (isScanning) "Scanning…" else "Rescan Now")
                    }
                    Button(
                        onClick = onDismiss,
                        border = if (closeHighlighted) BorderStroke(2.5.dp, Color.White) else null,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("inspector_done_button")
                    ) {
                        Text("Close", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun InspectorEmptyCard(message: String) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(10.dp)
        )
    }
}

/**
 * Destructive action guard dialog that places initial controller cursor safely on **Cancel**
 * so rapid D-pad / Confirm taps never accidentally reset overrides or overwrite config rules.
 */
@Composable
fun SafeConfirmActionDialog(
    title: String,
    message: String,
    confirmLabel: String,
    testTagPrefix: String,
    hapticsEnabled: Boolean = true,
    gridNavEvents: SharedFlow<GridNavEvent> = remember { MutableSharedFlow() },
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    // 0 = Cancel (safe initial focus), 1 = Confirm destructive action
    var selectedActionIndex by remember { mutableIntStateOf(0) }

    val latestConfirm by rememberUpdatedState(onConfirm)
    val latestDismiss by rememberUpdatedState(onDismiss)
    val latestHaptics by rememberUpdatedState(hapticsEnabled)

    LaunchedEffect(gridNavEvents) {
        gridNavEvents.collect { event ->
            when (event) {
                GridNavEvent.MOVE_LEFT -> {
                    if (selectedActionIndex != 0) {
                        HapticHelper.performFocusTick(context, latestHaptics)
                        selectedActionIndex = 0
                    }
                }
                GridNavEvent.MOVE_RIGHT -> {
                    if (selectedActionIndex != 1) {
                        HapticHelper.performFocusTick(context, latestHaptics)
                        selectedActionIndex = 1
                    }
                }
                GridNavEvent.CONFIRM -> {
                    if (selectedActionIndex == 1) {
                        latestConfirm()
                        latestDismiss()
                    } else {
                        latestDismiss()
                    }
                }
                else -> Unit
            }
        }
    }

    KoreDialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            border = BorderStroke(1.5.dp, KoreAmber.copy(alpha = 0.65f)),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("${testTagPrefix}_dialog")
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Warning,
                        contentDescription = null,
                        tint = KoreAmber,
                        modifier = Modifier.size(22.dp)
                    )
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(16.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    val cancelFocused = selectedActionIndex == 0
                    val confirmFocused = selectedActionIndex == 1

                    OutlinedButton(
                        onClick = onDismiss,
                        border = BorderStroke(
                            width = if (cancelFocused) 2.5.dp else 1.dp,
                            color = if (cancelFocused) Color.White else MaterialTheme.colorScheme.outline
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("${testTagPrefix}_cancel_button")
                    ) {
                        Text("Cancel", fontWeight = FontWeight.Bold)
                    }
                    Button(
                        onClick = {
                            onConfirm()
                            onDismiss()
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = KoreAmber,
                            contentColor = Color.Black
                        ),
                        border = if (confirmFocused) BorderStroke(2.5.dp, Color.White) else null,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("${testTagPrefix}_confirm_button")
                    ) {
                        Text(confirmLabel, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
