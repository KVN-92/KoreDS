package com.example.feature.library

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.launcher.EmulatorInventorySnapshot
import com.example.data.launcher.SmartEmulatorResolver
import com.example.data.local.ConsoleOverrideEntity
import com.example.data.local.GameEntity
import com.example.model.ConsoleCatalog
import com.example.system.PlaytimeTracker
import com.example.ui.components.iconForConsole
import com.example.ui.dualscreen.BottomScrollFade
import com.example.ui.dualscreen.CompanionThumbPillButton
import com.example.ui.dualscreen.CompanionThumbTonalPill
import com.example.ui.theme.CloudEmerald
import com.example.ui.theme.HardcoreGold
import com.example.ui.theme.KoreCyan
import com.example.ui.theme.LuminousIndigo
import com.example.ui.theme.consoleAccentColor
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import java.util.Locale

/**
 * Zero-Redundancy Console Spotlight Inspector on the 2nd screen while browsing
 * the Library console grid. Shows focused console emblem/cover, manufacturer/era,
 * title count, total console playtime, assigned emulator/core, and supported formats.
 */
@OptIn(ExperimentalLayoutApi::class)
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
    companionScrollDelta: SharedFlow<Float> = remember { MutableSharedFlow() }
) {
    val scrollState = rememberScrollState()

    LaunchedEffect(companionScrollDelta) {
        companionScrollDelta.collect { delta ->
            scrollState.scrollBy(delta)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .testTag("companion_local_console_view")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (!hasAllFilesAccess) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, KoreCyan.copy(alpha = 0.5f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("companion_setup_card")
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.local_empty_title),
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = KoreCyan
                        )
                        Text(
                            text = "Grant All-Files Storage Access to create your KoreDS root workspace and scan ES-DE ROM folders.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CompanionThumbPillButton(
                                text = "Grant Storage",
                                icon = Icons.Default.FolderOpen,
                                hapticsEnabled = hapticsEnabled,
                                onClick = onRequestStoragePermission,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("companion_grant_storage_button")
                            )
                            CompanionThumbTonalPill(
                                text = stringResource(R.string.local_create_folder_structure),
                                icon = Icons.Default.CreateNewFolder,
                                hapticsEnabled = hapticsEnabled,
                                onClick = onGenerateSlugFolders,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("companion_generate_slugs_button")
                            )
                        }
                    }
                }
            }

            if (highlightedConsole != null) {
                val sys = highlightedConsole.system
                val accent = consoleAccentColor(sys.accentColorHex)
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

                // Console Spotlight Hero Card
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.5f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("companion_console_spotlight")
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(
                                        accent.copy(alpha = 0.22f),
                                        Color.Transparent
                                    )
                                )
                            )
                            .padding(14.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                if (!highlightedConsole.customCoverUri.isNullOrBlank()) {
                                    AsyncImage(
                                        model = highlightedConsole.customCoverUri,
                                        contentDescription = sys.displayName,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(58.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                    )
                                } else {
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = accent.copy(alpha = 0.18f),
                                        border = BorderStroke(1.dp, accent.copy(alpha = 0.55f)),
                                        modifier = Modifier.size(58.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = iconForConsole(sys.slug),
                                                contentDescription = null,
                                                tint = accent,
                                                modifier = Modifier.size(30.dp)
                                            )
                                        }
                                    }
                                }

                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = "${sys.manufacturer.uppercase(Locale.US)} • ${sys.generationLabel.uppercase(Locale.US)}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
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
                                        text = "/ROMs/${sys.esdeFolderName}/",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                ConsoleMetricTile(
                                    label = "TITLES",
                                    value = "${highlightedConsole.gameCount}",
                                    accent = accent,
                                    modifier = Modifier.weight(1f)
                                )
                                ConsoleMetricTile(
                                    label = "PLAYTIME",
                                    value = PlaytimeTracker.formatPlayTime(consolePlaytimeMs).ifBlank { "0m" },
                                    accent = HardcoreGold,
                                    modifier = Modifier.weight(1f)
                                )
                                ConsoleMetricTile(
                                    label = "LAUNCHES",
                                    value = "${consoleLaunches}x",
                                    accent = CloudEmerald,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }

                // Assigned Emulator / Core & Supported Extensions Card
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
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
                                imageVector = Icons.Default.Memory,
                                contentDescription = null,
                                tint = LuminousIndigo,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "EMULATOR & CORE",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = LuminousIndigo
                            )
                        }

                        if (sys.isVirtualAndroid) {
                            Text(
                                text = "Launches native Android packages directly on the primary display.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            val defaultPreset = ConsoleCatalog.defaultPresetForConsole(sys.slug)
                            val emuName = resolved?.displayName ?: defaultPreset?.displayName ?: "System Intent"
                            val coreLabel = resolved?.retroArchCoreName?.let { " • Core: $it" }.orEmpty()
                            Text(
                                text = "$emuName$coreLabel",
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = Color.White,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (sys.isDualScreenNative) {
                                    "Dual-screen native system • Releases 2nd display on launch"
                                } else {
                                    "Single-screen output • Companion stays active during play"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            if (sys.extensions.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(2.dp))
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    sys.extensions.take(8).forEach { ext ->
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = accent.copy(alpha = 0.14f),
                                            border = BorderStroke(1.dp, accent.copy(alpha = 0.35f))
                                        ) {
                                            Text(
                                                text = ".$ext",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onBackground,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Highlight a console folder on the main screen to inspect its titles, playtime, and emulator core.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
        }
        BottomScrollFade(modifier = Modifier.align(Alignment.BottomCenter))
    }
}

@Composable
private fun ConsoleMetricTile(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
