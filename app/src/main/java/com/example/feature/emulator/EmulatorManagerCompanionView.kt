package com.example.feature.emulator

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SettingsEthernet
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.launcher.EmulatorInventorySnapshot
import com.example.data.launcher.ResolutionSource
import com.example.data.launcher.SmartEmulatorResolver
import com.example.data.local.ConsoleOverrideEntity
import com.example.data.local.GameEntity
import com.example.model.ConsoleCatalog
import com.example.model.SecondScreenLaunchPolicy
import com.example.ui.theme.CloudEmerald
import com.example.ui.theme.HardcoreGold
import com.example.ui.theme.KoreAmber
import com.example.ui.theme.KoreCyan
import com.example.util.HapticHelper

/**
 * Zero-redundancy bottom-screen Companion view for the AYN Thor while the user navigates
 * the Emulator Manager on the top screen. Renders live Core, RetroArch config, Launch Intent
 * recipe, file-format capability badges, and 2nd-screen policy diagnostics for the focused console.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EmulatorManagerCompanionView(
    focusedConsoleSlug: String,
    allGames: List<GameEntity>,
    consoleOverrides: Map<String, ConsoleOverrideEntity>,
    inventory: EmulatorInventorySnapshot,
    isScanningEmulators: Boolean,
    hapticsEnabled: Boolean,
    onRescanNow: () -> Unit,
    onCycleSecondScreenPolicy: (String) -> Unit,
    onResetFocusedToAuto: (String) -> Unit
) {
    val context = LocalContext.current
    val system = remember(focusedConsoleSlug) {
        ConsoleCatalog.getBySlug(focusedConsoleSlug) ?: ConsoleCatalog.supportedRomSystems.first()
    }
    val override = consoleOverrides[system.slug]
    val resolved = remember(system.slug, override, inventory) {
        SmartEmulatorResolver.resolveForConsole(system.slug, override, inventory)
    }
    val policy = remember(override) {
        SecondScreenLaunchPolicy.fromStorageKey(override?.secondScreenMode)
    }
    val customGameCount = remember(allGames, system.slug) {
        allGames.count { !it.isAndroidApp && it.consoleSlug == system.slug && it.hasManualEmulatorOverride }
    }
    val accent = remember(system.accentColorHex) { Color(system.accentColorHex) }
    val statusColor = when (resolved.resolutionSource) {
        ResolutionSource.PER_CONSOLE_OVERRIDE,
        ResolutionSource.PER_GAME_OVERRIDE -> HardcoreGold
        ResolutionSource.SMART_AUTO_MATCH -> KoreCyan
        ResolutionSource.AUTO_FALLBACK -> KoreAmber
        ResolutionSource.UNASSIGNED -> Color(0xFFFF6B6B)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .testTag("emulator_manager_companion_view"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Focused Console Live Target Card
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.2.dp, accent.copy(alpha = 0.6f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = accent.copy(alpha = 0.22f)
                        ) {
                            Text(
                                text = system.shortBadge,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = accent,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                            )
                        }
                        Text(
                            text = system.displayName,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = statusColor.copy(alpha = 0.18f),
                        border = BorderStroke(1.dp, statusColor.copy(alpha = 0.55f))
                    ) {
                        Text(
                            text = resolved.resolutionSource.badgeLabel,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = statusColor,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }

                Text(
                    text = resolved.displayName,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (resolved.isInstalled) MaterialTheme.colorScheme.onSurface else KoreAmber
                )
                Text(
                    text = resolved.matchReason,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (resolved.isInstalled) CloudEmerald else KoreAmber
                )
            }
        }

        // Launch Intent & Core Specs Card
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = if (resolved.isRetroArch) Icons.Default.Memory else Icons.Default.SettingsEthernet,
                        contentDescription = null,
                        tint = KoreCyan,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "LIVE LAUNCH RECIPE & SPECS",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = KoreCyan
                    )
                }

                SpecLine(label = "Intent Recipe", value = resolved.launchRecipe.name)
                SpecLine(label = "Package", value = resolved.packageName ?: "None installed")
                resolved.activityName?.let { act ->
                    SpecLine(label = "Activity", value = act.substringAfterLast('.'))
                }
                resolved.retroArchCoreName?.let { core ->
                    val detected = inventory.isCoreDetected(core)
                    SpecLine(
                        label = "Libretro Core",
                        value = "$core (${if (detected) "Detected" else "Unverified"})"
                    )
                }
                resolved.retroArchConfigPath?.let { cfg ->
                    SpecLine(label = "retroarch.cfg", value = cfg)
                }
                SpecLine(
                    label = "2nd Screen",
                    value = "${policy.label} (${if (resolved.releasesSecondScreen) "Releases Bottom" else "Keeps Companion"})"
                )
                if (customGameCount > 0) {
                    SpecLine(label = "Per-Game Rules", value = "$customGameCount game(s) overridden")
                }

                Spacer(modifier = Modifier.height(2.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (resolved.preset?.supportsMultiDiscM3u == true) {
                        CapabilityChip(".m3u Multi-Disc", CloudEmerald)
                    }
                    if (resolved.preset?.supportsChd == true) {
                        CapabilityChip(".chd Compressed", KoreCyan)
                    }
                    if (system.isDualScreenNative) {
                        CapabilityChip("Dual-Screen Native", HardcoreGold)
                    }
                    system.extensions.take(4).forEach { ext ->
                        CapabilityChip(".$ext", MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }

        // Quick Touch Companion Actions
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = {
                    HapticHelper.performFocusTick(context, hapticsEnabled)
                    onCycleSecondScreenPolicy(system.slug)
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = accent,
                    contentColor = Color.Black
                ),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("companion_cycle_2nd_screen_button")
            ) {
                Icon(
                    imageVector = Icons.Default.SwapHoriz,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "2nd Screen",
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            OutlinedButton(
                onClick = {
                    HapticHelper.performFocusTick(context, hapticsEnabled)
                    if (override?.hasManualEmulatorOverride == true) {
                        onResetFocusedToAuto(system.slug)
                    } else {
                        onRescanNow()
                    }
                },
                enabled = !isScanningEmulators,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("companion_emulator_secondary_button")
            ) {
                Icon(
                    imageVector = Icons.Default.Refresh,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = if (override?.hasManualEmulatorOverride == true) "Reset Auto" else "Rescan",
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun SpecLine(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            softWrap = false
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false)
        )
    }
}

@Composable
private fun CapabilityChip(label: String, tint: Color) {
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = tint.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, tint.copy(alpha = 0.4f))
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = tint,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
        )
    }
}
