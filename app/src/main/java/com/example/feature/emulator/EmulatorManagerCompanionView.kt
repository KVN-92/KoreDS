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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.SettingsEthernet
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.launcher.EmulatorInventorySnapshot
import com.example.data.launcher.SmartEmulatorResolver
import com.example.data.local.ConsoleOverrideEntity
import com.example.data.local.GameEntity
import com.example.model.ConsoleCatalog
import com.example.model.SecondScreenLaunchPolicy
import com.example.ui.theme.CloudEmerald
import com.example.ui.theme.HardcoreGold
import com.example.ui.theme.KoreCyan
import com.example.ui.theme.LuminousIndigo

/**
 * Pure Launch Recipe & Core Diagnostics Companion View while the user navigates
 * Emulator Manager on the top screen. Removes duplicate console/emulator headers
 * and duplicate action buttons, focusing solely on technical launch telemetry
 * and detected compatible emulators.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EmulatorManagerCompanionView(
    focusedConsoleSlug: String,
    allGames: List<GameEntity>,
    consoleOverrides: Map<String, ConsoleOverrideEntity>,
    inventory: EmulatorInventorySnapshot
) {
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
    val detectedCompatiblePresets = remember(system.slug, inventory) {
        ConsoleCatalog.presetsForConsole(system.slug).filter { preset ->
            inventory.isPackageInstalled(preset.packageName)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .testTag("emulator_manager_companion_view"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Pure Launch Intent & Core Specs Card
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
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
                        text = "LAUNCH RECIPE & CORE DIAGNOSTICS",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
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
                    system.extensions.take(6).forEach { ext ->
                        CapabilityChip(".$ext", MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }

        // Detected Compatible Emulators Card
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "DETECTED COMPATIBLE EMULATORS (${detectedCompatiblePresets.size})",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = LuminousIndigo
                )
                if (detectedCompatiblePresets.isEmpty()) {
                    Text(
                        text = "No known ${system.shortBadge} emulators detected on this device yet.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    detectedCompatiblePresets.forEach { preset ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = CloudEmerald,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = preset.displayName,
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = preset.packageName,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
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
