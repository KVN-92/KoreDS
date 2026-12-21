package com.example.feature.library

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.ImageSearch
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.util.KoreFormatters
import com.example.data.local.GameEntity
import com.example.data.remote.RaGameProgressDetail
import com.example.model.ConsoleCatalog
import com.example.system.PlaytimeTracker
import com.example.system.VoiceSearchState
import com.example.ui.components.formatLastPlayed
import com.example.ui.dualscreen.BlurredArtworkBackdrop
import com.example.ui.dualscreen.CompactAchievementRow
import com.example.ui.dualscreen.CompanionThumbOutlinePill
import com.example.ui.dualscreen.CompanionThumbPillButton
import com.example.ui.dualscreen.CompanionThumbTonalPill
import com.example.ui.dualscreen.CompanionTouchSearchBar
import com.example.ui.theme.HardcoreGold
import com.example.ui.theme.SoftcoreSky
import com.example.ui.theme.consoleAccentColor
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import java.util.Locale

/**
 * Zero-Redundancy, Touch-Only Highlighted Local Game Companion:
 * - Full-bleed softly blurred boxart backdrop (never repeats the crisp cover card!)
 * - Game title, playtime & file telemetry, live RetroAchievements checklist
 * - Offloaded folder tools (Sort, Custom Cover, Default Emulator, Search + Voice Mic)
 * - Bottom thumb-zone Play Now / Re-Scrape / Emulator pill buttons
 */
@Composable
fun LocalGameCompanionView(
    game: GameEntity,
    selectedConsoleSlug: String?,
    raDetail: RaGameProgressDetail?,
    isLoadingRa: Boolean,
    isRaConfigured: Boolean,
    sortOrder: GameSortOrder,
    searchQuery: String,
    isSearchEditing: Boolean,
    voiceSearchState: VoiceSearchState,
    isNarrowContainer: Boolean,
    isOverlayOnly: Boolean,
    hapticsEnabled: Boolean,
    onSearchQueryChanged: (String) -> Unit,
    onStartSearchEditing: () -> Unit,
    onFinishSearchEditing: () -> Unit,
    onVoiceSearchClick: () -> Unit,
    onCycleSortOrder: () -> Unit,
    onRequestCustomConsoleCover: (String) -> Unit,
    onOpenConsoleEmulatorDialog: (String) -> Unit,
    onOpenAndroidPickerDialog: () -> Unit,
    onLaunchGame: () -> Unit,
    onScrapeGame: () -> Unit,
    onPickEmulator: () -> Unit,
    companionScrollDelta: SharedFlow<Float> = remember { MutableSharedFlow() },
    onToggleFavorite: () -> Unit = {},
    onEditGame: () -> Unit = {}
) {
    val system = ConsoleCatalog.getBySlug(game.consoleSlug)
    val accent = consoleAccentColor(system?.accentColorHex ?: 0xFF00E5FF)
    val artModel = game.boxartUrl ?: game.titleScreenUrl
    val raListState = rememberLazyListState()

    LaunchedEffect(companionScrollDelta) {
        companionScrollDelta.collect { delta ->
            raListState.scrollBy(delta)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(12.dp))
            .testTag("companion_local_game_view")
    ) {
        BlurredArtworkBackdrop(
            artModel = artModel,
            accentColor = accent
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "${system?.displayName ?: game.consoleSlug.uppercase(Locale.US)} • ${KoreFormatters.formatBytes(game.fileSizeBytes)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = accent
                )
                Text(
                    text = game.displayTitle,
                    style = MaterialTheme.typography.titleLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val formattedTime = PlaytimeTracker.formatPlayTime(game.totalPlayTimeMs)
                val statLine = buildString {
                    if (formattedTime.isNotBlank()) {
                        append(formattedTime)
                        append(" • ")
                    }
                    append("Played ${game.launchCount}x • Last: ${formatLastPlayed(game.lastPlayedAt)}")
                }
                Text(
                    text = statLine,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (!isOverlayOnly) {
                val sortLabel = when (sortOrder) {
                    GameSortOrder.TITLE -> "Sort: A–Z"
                    GameSortOrder.RECENTLY_PLAYED -> "Sort: Recent"
                    GameSortOrder.MOST_PLAYED -> "Sort: Top"
                }
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    item {
                        CompanionThumbOutlinePill(
                            text = if (game.isFavorite) "Favorited" else "Favorite",
                            icon = if (game.isFavorite) Icons.Default.Star else Icons.Default.StarBorder,
                            hapticsEnabled = hapticsEnabled,
                            onClick = onToggleFavorite,
                            modifier = Modifier.testTag("companion_favorite_button")
                        )
                    }
                    item {
                        CompanionThumbOutlinePill(
                            text = "Edit",
                            icon = Icons.Default.Edit,
                            hapticsEnabled = hapticsEnabled,
                            onClick = onEditGame,
                            modifier = Modifier.testTag("companion_edit_game_button")
                        )
                    }
                    item {
                        CompanionThumbOutlinePill(
                            text = sortLabel,
                            icon = Icons.AutoMirrored.Filled.Sort,
                            hapticsEnabled = hapticsEnabled,
                            onClick = onCycleSortOrder,
                            modifier = Modifier.testTag("companion_sort_button")
                        )
                    }
                    if (selectedConsoleSlug != null) {
                        item {
                            CompanionThumbOutlinePill(
                                text = "Cover",
                                icon = Icons.Default.AddPhotoAlternate,
                                hapticsEnabled = hapticsEnabled,
                                onClick = { onRequestCustomConsoleCover(selectedConsoleSlug) },
                                modifier = Modifier.testTag("companion_custom_cover_button")
                            )
                        }
                        if (selectedConsoleSlug == "android") {
                            item {
                                CompanionThumbOutlinePill(
                                    text = "Curate Apps",
                                    icon = Icons.Default.Apps,
                                    hapticsEnabled = hapticsEnabled,
                                    onClick = onOpenAndroidPickerDialog,
                                    modifier = Modifier.testTag("companion_curate_android_button")
                                )
                            }
                        } else {
                            item {
                                CompanionThumbOutlinePill(
                                    text = "System Emu",
                                    icon = Icons.Default.Tune,
                                    hapticsEnabled = hapticsEnabled,
                                    onClick = { onOpenConsoleEmulatorDialog(selectedConsoleSlug) },
                                    modifier = Modifier.testTag("companion_console_emulator_button")
                                )
                            }
                        }
                    }
                }
            }

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.78f),
                shape = MaterialTheme.shapes.medium,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.8f))
            ) {
                when {
                    game.isAndroidApp -> {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Native Android package (${game.filePath}) • Launches directly on primary display.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    !isRaConfigured -> {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Connect your RetroAchievements account in Settings to preview locked & unlocked achievements here.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    isLoadingRa -> {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                Text(
                                    text = "Fetching RetroAchievements checklist…",
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                    }
                    raDetail == null -> {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (system?.raConsoleId == null) {
                                    "${system?.displayName ?: "This console"} does not currently have a RetroAchievements catalog."
                                } else {
                                    "No matching RetroAchievements set found for \"${game.displayTitle}\"."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    else -> {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(8.dp)
                        ) {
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
                                        imageVector = Icons.Default.EmojiEvents,
                                        contentDescription = null,
                                        tint = HardcoreGold,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Text(
                                        text = "RETROACHIEVEMENTS",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = HardcoreGold
                                    )
                                }
                                Text(
                                    text = "HC ${raDetail.unlockedHardcore}/${raDetail.totalAchievements} • SC ${raDetail.unlockedSoftcore}/${raDetail.totalAchievements}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                            }

                            Spacer(modifier = Modifier.height(5.dp))
                            val frac = if (raDetail.totalAchievements > 0) {
                                maxOf(raDetail.unlockedHardcore, raDetail.unlockedSoftcore).toFloat() /
                                    raDetail.totalAchievements.toFloat()
                            } else {
                                0f
                            }
                            LinearProgressIndicator(
                                progress = { frac },
                                color = if (raDetail.unlockedHardcore > 0) HardcoreGold else SoftcoreSky,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(modifier = Modifier.height(6.dp))

                            LazyColumn(
                                state = raListState,
                                modifier = Modifier.fillMaxSize(),
                                verticalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                items(raDetail.achievements.take(25), key = { it.id }) { ach ->
                                    CompactAchievementRow(ach)
                                }
                            }
                        }
                    }
                }
            }

            if (!isOverlayOnly) {
                CompanionTouchSearchBar(
                    searchQuery = searchQuery,
                    isEditing = isSearchEditing,
                    voiceSearchState = voiceSearchState,
                    hapticsEnabled = hapticsEnabled,
                    placeholderText = "Filter ${system?.shortBadge ?: "folder"} games…",
                    onStartEditing = onStartSearchEditing,
                    onFinishEditing = onFinishSearchEditing,
                    onQueryChange = onSearchQueryChanged,
                    onVoiceSearchClick = onVoiceSearchClick
                )
            }

            if (isNarrowContainer && !game.isAndroidApp) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    CompanionThumbPillButton(
                        text = stringResource(R.string.game_launch_now),
                        icon = Icons.Default.PlayArrow,
                        hapticsEnabled = hapticsEnabled,
                        onClick = onLaunchGame,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("bottom_launch_game_button")
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CompanionThumbTonalPill(
                            text = stringResource(R.string.game_rescrape_art),
                            icon = Icons.Default.ImageSearch,
                            hapticsEnabled = hapticsEnabled,
                            onClick = onScrapeGame,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("bottom_scrape_game_button")
                        )
                        CompanionThumbOutlinePill(
                            text = stringResource(R.string.game_change_emulator),
                            icon = Icons.Default.Tune,
                            hapticsEnabled = hapticsEnabled,
                            onClick = onPickEmulator,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("bottom_emulator_button")
                        )
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CompanionThumbPillButton(
                        text = stringResource(R.string.game_launch_now),
                        icon = Icons.Default.PlayArrow,
                        hapticsEnabled = hapticsEnabled,
                        onClick = onLaunchGame,
                        modifier = Modifier
                            .weight(1.3f)
                            .testTag("bottom_launch_game_button")
                    )
                    if (!game.isAndroidApp) {
                        CompanionThumbTonalPill(
                            text = stringResource(R.string.game_rescrape_art),
                            icon = Icons.Default.ImageSearch,
                            hapticsEnabled = hapticsEnabled,
                            onClick = onScrapeGame,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("bottom_scrape_game_button")
                        )
                        CompanionThumbOutlinePill(
                            text = stringResource(R.string.game_change_emulator),
                            icon = Icons.Default.Tune,
                            hapticsEnabled = hapticsEnabled,
                            onClick = onPickEmulator,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("bottom_emulator_button")
                        )
                    }
                }
            }
        }
    }
}
