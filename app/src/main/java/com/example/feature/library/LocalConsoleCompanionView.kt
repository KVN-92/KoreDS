package com.example.feature.library

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.ImageSearch
import androidx.compose.material.icons.filled.Refresh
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
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.local.GameEntity
import com.example.model.ConsoleCatalog
import com.example.system.PlaytimeTracker
import com.example.system.VoiceSearchState
import com.example.ui.components.formatLastPlayed
import com.example.ui.components.iconForConsole
import com.example.ui.dualscreen.BottomScrollFade
import com.example.ui.dualscreen.CompanionThumbOutlinePill
import com.example.ui.dualscreen.CompanionThumbPillButton
import com.example.ui.dualscreen.CompanionThumbTonalPill
import com.example.ui.dualscreen.CompanionTouchSearchBar
import com.example.ui.theme.CloudEmerald
import com.example.ui.theme.HardcoreGold
import com.example.ui.theme.consoleAccentColor
import com.example.util.HapticHelper
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import java.util.Locale

/**
 * Zero-Redundancy, Touch-Only Local Console Grid Companion:
 * - Library Playtime Pulse (indexed count, populated systems, playtime hours)
 * - Continue Playing quick-launch horizontal strip
 * - Focused Console technical emulator & extension specs ONLY
 * - Empty-folder Setup & Slug Generator (offloaded from Primary)
 * - Bottom thumb-zone Search + Voice Mic + Scan Library + Scrape Art pills
 */
@Composable
fun LocalConsoleCompanionView(
    highlightedConsole: ConsoleFolderItem?,
    libraryStats: LocalLibraryStats,
    hasAllFilesAccess: Boolean,
    isScanning: Boolean,
    isScraping: Boolean,
    searchQuery: String,
    isSearchEditing: Boolean,
    voiceSearchState: VoiceSearchState,
    hapticsEnabled: Boolean,
    onSearchQueryChanged: (String) -> Unit,
    onStartSearchEditing: () -> Unit,
    onFinishSearchEditing: () -> Unit,
    onVoiceSearchClick: () -> Unit,
    onScanFolders: () -> Unit,
    onScrapeAllMissing: () -> Unit,
    onGenerateSlugFolders: () -> Unit,
    onRequestStoragePermission: () -> Unit,
    onLaunchRecentGame: (GameEntity) -> Unit,
    onOpenConsole: (String) -> Unit,
    companionScrollDelta: SharedFlow<Float> = remember { MutableSharedFlow() },
    onCancelScrape: () -> Unit = {}
) {
    val context = LocalContext.current
    val scrollState = rememberScrollState()

    LaunchedEffect(companionScrollDelta) {
        companionScrollDelta.collect { delta ->
            scrollState.scrollBy(delta)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .testTag("companion_local_console_view"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(scrollState),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val formattedTotalTime = PlaytimeTracker.formatPlayTime(libraryStats.totalPlayTimeMs).ifBlank { "0m" }
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("companion_library_pulse")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        PulseMetric(label = "INDEXED", value = "${libraryStats.totalGames}", accent = MaterialTheme.colorScheme.primary)
                        PulseMetric(label = "SYSTEMS", value = "${libraryStats.populatedConsoles}", accent = CloudEmerald)
                        PulseMetric(label = "PLAYTIME", value = formattedTotalTime, accent = HardcoreGold)
                    }
                }

                if (!hasAllFilesAccess || libraryStats.totalGames == 0) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("companion_setup_card")
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.local_empty_title),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = if (!hasAllFilesAccess) {
                                    "Grant All-Files Storage Access to create your KoreDS root workspace and scan ES-DE ROM folders."
                                } else {
                                    "Create a unified KoreDS root folder with ES-DE ROMs/, downloaded_media/, console_covers/, and updates/."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (!hasAllFilesAccess) {
                                    CompanionThumbPillButton(
                                        text = "Grant Storage",
                                        icon = Icons.Default.FolderOpen,
                                        hapticsEnabled = hapticsEnabled,
                                        onClick = onRequestStoragePermission,
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("companion_grant_storage_button")
                                    )
                                }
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

                if (libraryStats.recentGames.isNotEmpty()) {
                    Text(
                        text = stringResource(R.string.companion_continue_playing),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(bottom = 2.dp)
                    ) {
                        items(libraryStats.recentGames, key = { it.id }) { game ->
                            val sysAccent = consoleAccentColor(
                                ConsoleCatalog.getBySlug(game.consoleSlug)?.accentColorHex ?: 0xFF00E5FF
                            )
                            Surface(
                                onClick = {
                                    HapticHelper.performFocusTick(context, hapticsEnabled)
                                    onLaunchRecentGame(game)
                                },
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                border = BorderStroke(1.dp, sysAccent.copy(alpha = 0.5f)),
                                modifier = Modifier
                                    .width(136.dp)
                                    .heightIn(min = 52.dp)
                                    .focusProperties { canFocus = false }
                                    .testTag("companion_recent_game_${game.id}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    val art = game.boxartUrl ?: game.titleScreenUrl
                                    if (!art.isNullOrBlank()) {
                                        AsyncImage(
                                            model = art,
                                            contentDescription = game.displayTitle,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .size(38.dp)
                                                .clip(RoundedCornerShape(6.dp))
                                        )
                                    } else {
                                        Box(
                                            modifier = Modifier
                                                .size(38.dp)
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(sysAccent.copy(alpha = 0.16f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = iconForConsole(game.consoleSlug),
                                                contentDescription = null,
                                                tint = sysAccent,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = game.displayTitle,
                                            style = MaterialTheme.typography.labelMedium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = formatLastPlayed(game.lastPlayedAt),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                if (highlightedConsole != null) {
                    val sys = highlightedConsole.system
                    val accent = consoleAccentColor(sys.accentColorHex)
                    val defaultPreset = ConsoleCatalog.defaultPresetForConsole(sys.slug)
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${sys.manufacturer.uppercase(Locale.US)} • ${sys.generationLabel.uppercase(Locale.US)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = accent
                                )
                                Text(
                                    text = "/${sys.esdeFolderName}/",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (sys.isVirtualAndroid) {
                                Text(
                                    text = "Launches native Android packages directly on the primary display.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            } else {
                                Text(
                                    text = "Emulator: ${defaultPreset?.displayName ?: "System Intent"} • ${if (sys.isDualScreenNative) "Releases 2nd screen on launch" else "Single-screen output"}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onBackground,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "Formats: ${sys.extensions.take(6).joinToString(" ") { ".$it" }}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
            }
            BottomScrollFade(modifier = Modifier.align(Alignment.BottomCenter))
        }

        CompanionTouchSearchBar(
            searchQuery = searchQuery,
            isEditing = isSearchEditing,
            voiceSearchState = voiceSearchState,
            hapticsEnabled = hapticsEnabled,
            placeholderText = stringResource(R.string.companion_search_tap_hint),
            onStartEditing = onStartSearchEditing,
            onFinishEditing = onFinishSearchEditing,
            onQueryChange = onSearchQueryChanged,
            onVoiceSearchClick = onVoiceSearchClick
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            CompanionThumbTonalPill(
                text = if (isScanning) "Scanning…" else stringResource(R.string.local_scan_library),
                icon = Icons.Default.Refresh,
                hapticsEnabled = hapticsEnabled,
                enabled = !isScanning,
                onClick = onScanFolders,
                modifier = Modifier
                    .weight(1f)
                    .testTag("companion_scan_button")
            )
            CompanionThumbOutlinePill(
                text = if (isScraping) "Cancel Art" else stringResource(R.string.local_scrape_art),
                icon = if (isScraping) Icons.Default.Close else Icons.Default.ImageSearch,
                hapticsEnabled = hapticsEnabled,
                enabled = true,
                onClick = if (isScraping) onCancelScrape else onScrapeAllMissing,
                modifier = Modifier
                    .weight(1f)
                    .testTag("companion_scrape_button")
            )
            if (highlightedConsole != null) {
                CompanionThumbPillButton(
                    text = "Open",
                    icon = Icons.Default.FolderOpen,
                    hapticsEnabled = hapticsEnabled,
                    onClick = { onOpenConsole(highlightedConsole.system.slug) },
                    modifier = Modifier.testTag("bottom_open_console_button")
                )
            }
        }
    }
}

@Composable
private fun PulseMetric(
    label: String,
    value: String,
    accent: Color
) {
    Column(horizontalAlignment = Alignment.Start) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            color = accent
        )
    }
}
