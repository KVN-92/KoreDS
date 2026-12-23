package com.example.feature.library

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.SportsEsports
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.launcher.EmulatorInventorySnapshot
import com.example.data.launcher.SmartEmulatorResolver
import com.example.data.local.ConsoleOverrideEntity
import com.example.data.local.GameEntity
import com.example.model.ConsoleCatalog
import com.example.system.PlaytimeTracker
import com.example.ui.components.iconForConsole
import com.example.ui.dualscreen.BlurredArtworkBackdrop
import com.example.ui.dualscreen.CompanionGlassCard
import com.example.ui.dualscreen.CompanionMetricTile
import com.example.ui.dualscreen.CompanionSlimPill
import com.example.ui.theme.CloudEmerald
import com.example.ui.theme.HardcoreGold
import com.example.ui.theme.KoreCyan
import com.example.ui.theme.LuminousIndigo
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.consoleAccentColor
import com.example.util.HapticHelper
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import java.util.Locale

/**
 * Zero-Scroll Visual-First Console Spotlight Inspector on the 2nd screen while browsing
 * the Library console grid. Highlights console emblem/artwork, 3 compact metric tiles,
 * and a sleek 1-line emulator & display-policy bar without raw extension clutter.
 */
@Composable
fun LocalConsoleCompanionView(
    highlightedConsole: ConsoleFolderItem?,
    allGames: List<GameEntity>,
    consoleOverrides: Map<String, ConsoleOverrideEntity>,
    emulatorInventory: EmulatorInventorySnapshot,
    hasAllFilesAccess: Boolean,
    hapticsEnabled: Boolean,
    onGenerateSlugFolders: () -> Unit,
    onRequestStoragePermission: () -> Unit,
    @Suppress("UNUSED_PARAMETER")
    companionScrollDelta: SharedFlow<Float> = remember { MutableSharedFlow() }
) {
    val context = LocalContext.current
    val accent = highlightedConsole?.let { consoleAccentColor(it.system.accentColorHex) } ?: KoreCyan

    Box(
        modifier = Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(14.dp))
            .testTag("companion_local_console_view")
    ) {
        BlurredArtworkBackdrop(
            artModel = highlightedConsole?.customCoverUri,
            accentColor = accent
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (!hasAllFilesAccess) {
                CompanionGlassCard(
                    accentColor = KoreCyan,
                    borderAccentAlpha = 0.42f,
                    contentPadding = PaddingValues(10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("companion_setup_card")
                ) {
                    Text(
                        text = stringResource(R.string.local_empty_title),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = KoreCyan,
                        maxLines = 1
                    )
                    Text(
                        text = "Grant All-Files access to create your ROM folders and scan your library.",
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                        color = TextSecondary,
                        maxLines = 2
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        CompanionSlimPill(
                            label = "Grant Storage",
                            icon = Icons.Default.FolderOpen,
                            selected = true,
                            accentColor = KoreCyan,
                            height = 32.dp,
                            onClick = {
                                HapticHelper.performFocusTick(context, hapticsEnabled)
                                onRequestStoragePermission()
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("companion_grant_storage_button")
                        )
                        CompanionSlimPill(
                            label = stringResource(R.string.local_create_folder_structure),
                            icon = Icons.Default.CreateNewFolder,
                            accentColor = TextPrimary,
                            height = 32.dp,
                            onClick = {
                                HapticHelper.performFocusTick(context, hapticsEnabled)
                                onGenerateSlugFolders()
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("companion_generate_slugs_button")
                        )
                    }
                }
            }

            if (highlightedConsole != null) {
                val sys = highlightedConsole.system
                val consoleGames = remember(allGames, sys.slug) {
                    allGames.filter { it.consoleSlug == sys.slug && !it.isHidden }
                }
                val consolePlaytimeMs = remember(consoleGames) {
                    consoleGames.sumOf { it.totalPlayTimeMs }
                }
                val consoleLaunches = remember(consoleGames) {
                    consoleGames.sumOf { it.launchCount }
                }
                val override = consoleOverrides[sys.slug]
                val resolved = remember(sys.slug, override, emulatorInventory) {
                    if (sys.isVirtualAndroid) null
                    else SmartEmulatorResolver.resolveForConsole(sys.slug, override, emulatorInventory)
                }

                // Visual-First Spotlight Hero filling available vertical space cleanly
                CompanionGlassCard(
                    accentColor = accent,
                    borderAccentAlpha = 0.42f,
                    contentPadding = PaddingValues(12.dp),
                    verticalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .testTag("companion_console_spotlight")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (!highlightedConsole.customCoverUri.isNullOrBlank()) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = Color.Transparent,
                                border = BorderStroke(1.25.dp, accent.copy(alpha = 0.55f)),
                                modifier = Modifier.size(76.dp)
                            ) {
                                AsyncImage(
                                    model = highlightedConsole.customCoverUri,
                                    contentDescription = sys.displayName,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        } else {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = accent.copy(alpha = 0.16f),
                                border = BorderStroke(1.25.dp, accent.copy(alpha = 0.55f)),
                                modifier = Modifier.size(76.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = iconForConsole(sys.slug),
                                        contentDescription = null,
                                        tint = accent,
                                        modifier = Modifier.size(40.dp)
                                    )
                                }
                            }
                        }

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text(
                                text = "${sys.manufacturer.uppercase(Locale.US)} • ${sys.generationLabel.uppercase(Locale.US)}",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.7.sp
                                ),
                                color = accent,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = sys.displayName,
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (sys.isDualScreenNative) "Dual-Screen • ${sys.manufacturer}" else sys.manufacturer,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 10.5.sp
                                ),
                                color = TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CompanionMetricTile(
                            label = "Titles",
                            value = "${highlightedConsole.gameCount}",
                            accent = accent,
                            icon = Icons.Default.SportsEsports,
                            modifier = Modifier.weight(1f)
                        )
                        CompanionMetricTile(
                            label = "Playtime",
                            value = PlaytimeTracker.formatPlayTime(consolePlaytimeMs).ifBlank { "0m" },
                            accent = HardcoreGold,
                            icon = Icons.Default.Schedule,
                            modifier = Modifier.weight(1f)
                        )
                        CompanionMetricTile(
                            label = "Launches",
                            value = "${consoleLaunches}x",
                            accent = CloudEmerald,
                            icon = Icons.Default.PlayArrow,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // Sleek 1-line Emulator & Core Bar (no raw .ext clutter)
                CompanionGlassCard(
                    accentColor = LuminousIndigo,
                    borderAccentAlpha = 0.30f,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 9.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    val defaultPreset = ConsoleCatalog.defaultPresetForConsole(sys.slug)
                    val emuLabel = if (sys.isVirtualAndroid) {
                        "Native Android Apps"
                    } else {
                        val emuName = resolved?.displayName ?: defaultPreset?.displayName ?: "System Intent"
                        val coreText = resolved?.retroArchCoreName?.let { " • $it" }.orEmpty()
                        "$emuName$coreText"
                    }
                    val modeLabel = when {
                        sys.isVirtualAndroid -> "Direct"
                        sys.isDualScreenNative -> "Dual-Screen"
                        else -> "Companion"
                    }
                    val modeAccent = if (sys.isDualScreenNative) HardcoreGold else CloudEmerald

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Memory,
                            contentDescription = null,
                            tint = LuminousIndigo,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = emuLabel,
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Surface(
                            shape = CircleShape,
                            color = modeAccent.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, modeAccent.copy(alpha = 0.42f))
                        ) {
                            Text(
                                text = modeLabel,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = modeAccent,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
            } else {
                CompanionGlassCard(
                    accentColor = KoreCyan,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                ) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Highlight a console folder on the main screen to inspect its emblem, stats, and emulator.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                }
            }
        }
    }
}
