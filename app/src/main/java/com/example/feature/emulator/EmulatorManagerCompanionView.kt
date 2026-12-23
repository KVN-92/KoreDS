package com.example.feature.emulator

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.launcher.EmulatorInventorySnapshot
import com.example.data.launcher.EmulatorRecommendationEngine
import com.example.data.launcher.ObtainiumEmulationPackCatalog
import com.example.data.launcher.ObtainiumPackSnapshot
import com.example.data.launcher.RecommendedEmulatorOption
import com.example.data.launcher.SmartEmulatorResolver
import com.example.data.local.ConsoleOverrideEntity
import com.example.data.local.GameEntity
import com.example.model.ConsoleCatalog
import com.example.model.SecondScreenLaunchPolicy
import com.example.ui.dualscreen.BlurredArtworkBackdrop
import com.example.ui.dualscreen.CompanionGlassCard
import com.example.ui.dualscreen.CompanionGlassTokens
import com.example.ui.dualscreen.CompanionSectionLabel
import com.example.ui.theme.AlertCrimson
import com.example.ui.theme.CloudEmerald
import com.example.ui.theme.HardcoreGold
import com.example.ui.theme.KoreCyan
import com.example.ui.theme.LuminousIndigo
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.consoleAccentColor

/**
 * Zero-Scroll 2-Column Technical Diagnostic Sheet displayed on the 2nd screen while
 * navigating Emulator Manager on the primary display.
 */
@Composable
fun EmulatorManagerCompanionView(
    focusedConsoleSlug: String,
    allGames: List<GameEntity>,
    consoleOverrides: Map<String, ConsoleOverrideEntity>,
    inventory: EmulatorInventorySnapshot,
    packSnapshot: ObtainiumPackSnapshot = ObtainiumPackSnapshot.empty(),
    isDualScreenActive: Boolean = false
) {
    val system = remember(focusedConsoleSlug) {
        ConsoleCatalog.getBySlug(focusedConsoleSlug) ?: ConsoleCatalog.supportedRomSystems.first()
    }
    val accent = remember(system.accentColorHex) {
        consoleAccentColor(system.accentColorHex)
    }
    val override = consoleOverrides[system.slug]
    val resolved = remember(system.slug, override, inventory, isDualScreenActive) {
        SmartEmulatorResolver.resolveForConsole(
            consoleSlug = system.slug,
            consoleOverride = override,
            inventory = inventory,
            isDualScreenActive = isDualScreenActive
        )
    }
    val policy = remember(override) {
        SecondScreenLaunchPolicy.fromStorageKey(override?.secondScreenMode)
    }
    val customGameCount = remember(allGames, system.slug) {
        allGames.count { !it.isAndroidApp && it.consoleSlug == system.slug && it.hasManualEmulatorOverride }
    }
    val installedStandalones = remember(system.slug, inventory) {
        inventory.installedStandaloneForConsole(system.slug)
    }
    val detectedCores = remember(system.slug, inventory) {
        inventory.detectedCoresForConsole(system.slug)
    }
    val detectedCompatibleEntries = remember(installedStandalones, detectedCores) {
        installedStandalones.map { match ->
            Triple(match.preset.displayName, match.installedPackageName, false)
        } + detectedCores.map { core ->
            Triple(core.displayName, if (core.isUserConfirmed) "Confirmed by you" else core.coreFileName, core.isUserConfirmed)
        }
    }
    val recommendationPlan = remember(system.slug, inventory, packSnapshot, isDualScreenActive) {
        EmulatorRecommendationEngine.buildRecommendations(
            consoleSlug = system.slug,
            inventory = inventory,
            packSnapshot = packSnapshot,
            isDualScreenActive = isDualScreenActive
        )
    }
    val isResolvedInstalled = resolved.isInstalled

    Box(
        modifier = Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(14.dp))
            .testTag("emulator_manager_companion_view")
    ) {
        BlurredArtworkBackdrop(
            artModel = null,
            accentColor = accent
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(4.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // 2-Column Technical Launch Recipe & Core Spec Sheet
            CompanionGlassCard(
                accentColor = accent,
                borderAccentAlpha = 0.36f,
                contentPadding = PaddingValues(10.dp),
                verticalArrangement = Arrangement.spacedBy(7.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = accent.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, accent.copy(alpha = 0.50f))
                    ) {
                        Text(
                            text = system.shortBadge,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 11.5.sp
                            ),
                            color = accent,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                        )
                    }
                    Text(
                        text = resolved.displayName,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Surface(
                        shape = CircleShape,
                        color = (if (isResolvedInstalled) CloudEmerald else AlertCrimson).copy(alpha = 0.15f),
                        border = BorderStroke(
                            1.dp,
                            (if (isResolvedInstalled) CloudEmerald else AlertCrimson).copy(alpha = 0.45f)
                        )
                    ) {
                        Text(
                            text = if (isResolvedInstalled) "Installed" else "Missing",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = if (isResolvedInstalled) CloudEmerald else AlertCrimson,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                }

                // 2-column compact technical specs grid
                val coreOrActivityLabel = if (resolved.retroArchCoreName != null) {
                    "Libretro Core"
                } else {
                    "Activity"
                }
                val coreOrActivityVal = resolved.retroArchCoreName?.let { core ->
                    val detected = inventory.isCoreDetected(core)
                    "$core (${if (detected) "OK" else "?"})"
                } ?: resolved.activityName?.substringAfterLast('.') ?: "Default"

                val formatsLine = if (system.extensions.isEmpty()) {
                    "—"
                } else {
                    val shown = system.extensions.take(4).joinToString(" ") { ".$it" }
                    val extra = (system.extensions.size - 4).coerceAtLeast(0)
                    if (extra > 0) "$shown +$extra" else shown
                }

                val specPairs = listOf(
                    ("Intent Recipe" to resolved.launchRecipe.name) to
                        ("Package" to (resolved.packageName ?: "None")),
                    (coreOrActivityLabel to coreOrActivityVal) to
                        ("2nd Screen" to "${policy.label} • ${if (resolved.releasesSecondScreen) "Release" else "Keep"}"),
                    ("Per-Game Rules" to if (customGameCount > 0) "$customGameCount custom" else "Default") to
                        ("Formats" to formatsLine)
                )

                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    specPairs.forEach { (left, right) ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            DiagnosticSpecTile(label = left.first, value = left.second, modifier = Modifier.weight(1f))
                            DiagnosticSpecTile(label = right.first, value = right.second, modifier = Modifier.weight(1f))
                        }
                    }
                }

                // Capability pills row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = if (resolved.isRetroArch) Icons.Default.Memory else Icons.Default.SettingsEthernet,
                        contentDescription = null,
                        tint = KoreCyan,
                        modifier = Modifier.size(13.dp)
                    )
                    if (resolved.preset?.supportsMultiDiscM3u == true) {
                        CapabilityChip(".m3u", CloudEmerald)
                    }
                    if (resolved.preset?.supportsChd == true) {
                        CapabilityChip(".chd", KoreCyan)
                    }
                    if (system.isDualScreenNative) {
                        CapabilityChip("Dual-Screen Native", HardcoreGold)
                    }
                    if (resolved.retroArchConfigPath != null) {
                        CapabilityChip("RA Config", LuminousIndigo)
                    }
                }
            }

            // Detected Compatible Emulators Card
            CompanionGlassCard(
                accentColor = LuminousIndigo,
                borderAccentAlpha = 0.30f,
                contentPadding = PaddingValues(10.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                CompanionSectionLabel(
                    text = if (detectedCompatibleEntries.isNotEmpty()) {
                        "Detected Compatible (${detectedCompatibleEntries.size})"
                    } else {
                        "Recommended to Install"
                    },
                    accent = if (detectedCompatibleEntries.isNotEmpty()) LuminousIndigo else HardcoreGold,
                    icon = Icons.Default.CheckCircle
                )
                if (detectedCompatibleEntries.isEmpty()) {
                    val topRecs = recommendationPlan.orderedTopOptions.take(2)
                    if (topRecs.isEmpty()) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            Text(
                                text = "No ${system.shortBadge} emulator or RetroArch core detected yet.",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                    } else {
                        topRecs.forEach { rec ->
                            val (title, detail, tint) = when (rec) {
                                is RecommendedEmulatorOption.StandaloneObtainium -> Triple(
                                    rec.entry.name,
                                    if (rec.isDualScreenRecommended) "Dual-Screen • Obtainium Pack" else "Obtainium Pack",
                                    if (rec.isDualScreenRecommended) HardcoreGold else accent
                                )
                                is RecommendedEmulatorOption.RetroArchCoreOption -> Triple(
                                    rec.preset.displayName,
                                    if (rec.isRetroArchInstalled) "Core Downloader" else "Requires RetroArch",
                                    KoreCyan
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(7.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Memory,
                                    contentDescription = null,
                                    tint = tint,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = title,
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = detail,
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                                    color = tint,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Spacer(modifier = Modifier.weight(1f))
                        Text(
                            text = "Powered by ${ObtainiumEmulationPackCatalog.OBTAINIUM_REPO_OWNER}/${ObtainiumEmulationPackCatalog.OBTAINIUM_REPO_NAME} (${packSnapshot.versionTag})",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                            color = TextMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                } else {
                    val shown = detectedCompatibleEntries.take(4)
                    shown.forEach { (title, sub, isConfirmed) ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = if (isConfirmed) HardcoreGold else CloudEmerald,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = title,
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                color = TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = sub,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 11.sp
                                ),
                                color = if (isConfirmed) HardcoreGold else TextMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    if (detectedCompatibleEntries.size > shown.size) {
                        Text(
                            text = "+${detectedCompatibleEntries.size - shown.size} more installed",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.5.sp),
                            color = TextMuted
                        )
                    }
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun DiagnosticSpecTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = CompanionGlassTokens.SegmentedTrack.copy(alpha = 0.72f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.07f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
            verticalArrangement = Arrangement.spacedBy(1.dp)
        ) {
            Text(
                text = label.uppercase(),
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.5.sp
                ),
                color = TextMuted,
                maxLines = 1
            )
            Text(
                text = value,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold
                ),
                color = TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun CapabilityChip(label: String, tint: Color) {
    Surface(
        shape = CircleShape,
        color = tint.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, tint.copy(alpha = 0.40f))
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold
            ),
            color = tint,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
        )
    }
}
