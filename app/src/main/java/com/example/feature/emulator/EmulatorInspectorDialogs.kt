package com.example.feature.emulator

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import com.example.data.launcher.EmulatorInventorySnapshot
import com.example.data.launcher.ObtainiumEmulationPackCatalog
import com.example.data.launcher.ObtainiumPackSnapshot
import com.example.feature.settings.SettingsActionButton
import com.example.feature.settings.SettingsActionButtonStyle
import com.example.feature.shell.GridNavEvent
import com.example.ui.components.KoreConsoleIconPill
import com.example.ui.components.KoreConsoleTokens
import com.example.ui.components.KoreDialog
import com.example.ui.theme.CloudEmerald
import com.example.ui.theme.HardcoreGold
import com.example.ui.theme.KoreAmber
import com.example.ui.theme.LocalKoreOsTheme
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.util.HapticHelper
import androidx.compose.foundation.background
import androidx.compose.ui.graphics.Brush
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
    packSnapshot: ObtainiumPackSnapshot = ObtainiumPackSnapshot.empty(),
    maxContentHeight: Dp = 440.dp,
    hapticsEnabled: Boolean = true,
    gridNavEvents: SharedFlow<GridNavEvent> = remember { MutableSharedFlow() },
    onRevokeConfirmedCore: (String) -> Unit = {},
    onClearConfirmedCores: () -> Unit = {},
    onExternalInstallAction: () -> Unit = {},
    onRescanNow: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val osAccent = LocalKoreOsTheme.current.accent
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
        val modalShape = RoundedCornerShape(20.dp)
        Surface(
            shape = modalShape,
            color = Color.Transparent,
            border = BorderStroke(1.2.dp, osAccent.copy(alpha = 0.55f)),
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .widthIn(max = 680.dp)
                .clip(modalShape)
                .background(
                    Brush.verticalGradient(
                        listOf(KoreConsoleTokens.ModalTop, KoreConsoleTokens.ModalBottom)
                    )
                )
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
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        )
                        Text(
                            text = "${inventory.installedStandalone.size} standalone • ${inventory.installedRetroArch.size} RetroArch build(s) • ${inventory.detectedCores.size} core(s) detected",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                    KoreConsoleIconPill(
                        icon = Icons.Default.Close,
                        contentDescription = "Close inspector",
                        onClick = onDismiss,
                        accentColor = osAccent,
                        modifier = Modifier.testTag("inspector_close_button")
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))
                HorizontalDivider(color = Color.White.copy(alpha = 0.08f))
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
                            color = osAccent
                        )
                    }
                    if (inventory.installedRetroArch.isEmpty()) {
                        item(key = "no_ra_builds") {
                            InspectorEmptyCard("No RetroArch builds detected (checked 64-bit, Play Store, and 32-bit packages).")
                        }
                    } else {
                        items(inventory.installedRetroArch, key = { it.variant.packageName }) { ra ->
                            val cardShape = RoundedCornerShape(12.dp)
                            Surface(
                                shape = cardShape,
                                color = KoreConsoleTokens.GlassTop.copy(alpha = 0.80f),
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
                                            color = TextPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "Config: ${if (ra.configFilePath != null) "Detected" else "Not readable (Scoped Storage)"}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextSecondary
                                    )
                                    Text(
                                        text = "Cores: ${if (ra.coreDirectoryPath != null) "Detected" else "Managed via RetroArch"}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextSecondary
                                    )
                                }
                            }
                        }
                    }

                    // Section 2: Detected RetroArch Cores
                    item(key = "sec_ra_cores") {
                        val hasConfirmedCores = inventory.detectedCores.any { it.isUserConfirmed }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "DETECTED DOWNLOADED RETROARCH CORES (${inventory.detectedCores.size})",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = CloudEmerald,
                                modifier = Modifier.weight(1f)
                            )
                            if (hasConfirmedCores) {
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = HardcoreGold.copy(alpha = 0.16f),
                                    border = BorderStroke(1.dp, HardcoreGold.copy(alpha = 0.45f)),
                                    modifier = Modifier
                                        .clickable(onClick = onClearConfirmedCores)
                                        .testTag("inspector_clear_confirmed_cores")
                                ) {
                                    Text(
                                        text = "Clear Confirmed",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = HardcoreGold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                        }
                    }
                    if (inventory.detectedCores.isEmpty()) {
                        item(key = "no_ra_cores") {
                            InspectorEmptyCard("No downloaded RetroArch core metadata found yet. Download cores inside RetroArch or confirm an installed core from the picker.")
                        }
                    } else {
                        items(inventory.detectedCores, key = { "insp_core_${it.coreFileName}" }) { core ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = KoreConsoleTokens.GlassTop.copy(alpha = 0.72f),
                                border = BorderStroke(
                                    width = 1.dp,
                                    color = if (core.isUserConfirmed) {
                                        HardcoreGold.copy(alpha = 0.45f)
                                    } else {
                                        Color.White.copy(alpha = 0.08f)
                                    }
                                ),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                text = core.displayName,
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.Medium,
                                                color = TextPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f, fill = false)
                                            )
                                            if (core.isUserConfirmed) {
                                                MiniRecBadge("CONFIRMED BY YOU", HardcoreGold)
                                            }
                                        }
                                        Text(
                                            text = "${core.coreFileName} • ${core.source}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = TextSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        if (core.consoleSlugs.isNotEmpty()) {
                                            Text(
                                                text = core.consoleSlugs.take(3).joinToString("/") { it.uppercase() },
                                                style = MaterialTheme.typography.labelSmall,
                                                color = osAccent,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                        if (core.isUserConfirmed) {
                                            Surface(
                                                shape = RoundedCornerShape(999.dp),
                                                color = HardcoreGold.copy(alpha = 0.14f),
                                                border = BorderStroke(1.dp, HardcoreGold.copy(alpha = 0.45f)),
                                                modifier = Modifier
                                                    .clickable { onRevokeConfirmedCore(core.coreFileName) }
                                                    .testTag("inspector_revoke_core_${core.coreFileName}")
                                            ) {
                                                Text(
                                                    text = "Revoke",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = HardcoreGold,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                                )
                                            }
                                        }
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
                            color = osAccent,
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
                                color = KoreConsoleTokens.GlassTop.copy(alpha = 0.72f),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f)),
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
                                            color = TextPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${sa.installedPackageName} • Recipe: ${sa.preset.launchRecipe.name}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = TextSecondary,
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

                    // Section 4: Obtainium Emulation Pack status & attribution
                    item(key = "sec_obtainium_pack") {
                        Text(
                            text = "SIDELOAD EMULATOR PACK",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = osAccent,
                            modifier = Modifier.padding(top = 6.dp)
                        )
                    }
                    item(key = "obtainium_pack_status_card") {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = KoreConsoleTokens.GlassTop.copy(alpha = 0.72f),
                            border = BorderStroke(1.dp, osAccent.copy(alpha = 0.28f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("inspector_obtainium_pack_card")
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "${packSnapshot.sourceLabel} • ${packSnapshot.emulatorApps.size} curated emulators",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = TextPrimary
                                )
                                Text(
                                    text = if (inventory.isObtainiumInstalled) {
                                        "Obtainium installed ✓ (1-tap import ready)"
                                    } else {
                                        "Obtainium not installed (opens official releases)"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (inventory.isObtainiumInstalled) CloudEmerald else TextSecondary
                                )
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
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    val rescanHighlighted = focusedFooterButton == 0
                    val closeHighlighted = focusedFooterButton == 1

                    SettingsActionButton(
                        label = if (isScanning) "Scanning…" else "Rescan Now",
                        icon = Icons.Default.Refresh,
                        style = SettingsActionButtonStyle.SECONDARY,
                        enabled = !isScanning,
                        isSubFocused = rescanHighlighted,
                        accentColor = osAccent,
                        onClick = onRescanNow,
                        modifier = Modifier
                            .weight(1f)
                            .height(42.dp)
                            .testTag("inspector_rescan_button")
                    )
                    SettingsActionButton(
                        label = "Close",
                        style = SettingsActionButtonStyle.PRIMARY,
                        isSubFocused = closeHighlighted,
                        accentColor = osAccent,
                        onClick = onDismiss,
                        modifier = Modifier
                            .weight(1f)
                            .height(42.dp)
                            .testTag("inspector_done_button")
                    )
                }
            }
        }
    }
}

@Composable
private fun InspectorEmptyCard(message: String) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = KoreConsoleTokens.GlassTop.copy(alpha = 0.65f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary,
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
    val osAccent = LocalKoreOsTheme.current.accent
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
        val modalShape = RoundedCornerShape(18.dp)
        Surface(
            shape = modalShape,
            color = Color.Transparent,
            border = BorderStroke(1.5.dp, KoreAmber.copy(alpha = 0.65f)),
            modifier = Modifier
                .fillMaxWidth()
                .clip(modalShape)
                .background(
                    Brush.verticalGradient(
                        listOf(KoreConsoleTokens.ModalTop, KoreConsoleTokens.ModalBottom)
                    )
                )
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
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
                Spacer(modifier = Modifier.height(16.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    val cancelFocused = selectedActionIndex == 0
                    val confirmFocused = selectedActionIndex == 1

                    SettingsActionButton(
                        label = "Cancel",
                        style = SettingsActionButtonStyle.SECONDARY,
                        isSubFocused = cancelFocused,
                        accentColor = osAccent,
                        onClick = onDismiss,
                        modifier = Modifier
                            .weight(1f)
                            .height(42.dp)
                            .testTag("${testTagPrefix}_cancel_button")
                    )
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
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(42.dp)
                            .testTag("${testTagPrefix}_confirm_button")
                    ) {
                        Text(confirmLabel, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
