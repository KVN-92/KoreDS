package com.example.ui.dualscreen

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.ImageSearch
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.local.GameEntity
import com.example.data.remote.DownloadStatus
import com.example.data.remote.RaAchievementItem
import com.example.data.remote.RaGameProgressDetail
import com.example.data.remote.RommDownloadTask
import com.example.data.remote.ScrapeProgress
import com.example.model.ConsoleCatalog
import com.example.ui.ConsoleFolderItem
import com.example.ui.components.formatBytes
import com.example.ui.components.formatLastPlayed
import com.example.ui.components.iconForConsole
import com.example.ui.theme.CloudEmerald
import com.example.ui.theme.HardcoreGold
import com.example.ui.theme.SoftcoreSky
import com.example.ui.theme.consoleAccentColor
import java.util.Locale

/**
 * Companion UI designed specifically for the AYN Thor 3.92" (1080x1240, 60Hz) lower touchscreen
 * as well as the single-screen Dual-Screen Split Preview simulator.
 */
@Composable
fun BottomCompanionDeck(
    highlightedGame: GameEntity?,
    highlightedConsole: ConsoleFolderItem?,
    raDetail: RaGameProgressDetail?,
    isLoadingRa: Boolean,
    isRaConfigured: Boolean,
    downloads: List<RommDownloadTask>,
    scrapeProgress: ScrapeProgress,
    onLaunchGame: (GameEntity) -> Unit,
    onScrapeGame: (GameEntity) -> Unit,
    onPickEmulator: (GameEntity) -> Unit,
    onOpenConsole: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("bottom_companion_deck"),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp)
        ) {
            // Lower Deck Status Header + Live Background Tasks
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.bottom_screen_header),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )

                val activeDownloads = downloads.count {
                    it.status == DownloadStatus.DOWNLOADING || it.status == DownloadStatus.QUEUED
                }
                if (scrapeProgress.isScraping) {
                    Text(
                        text = "SCRAPING ${scrapeProgress.completed}/${scrapeProgress.total}",
                        style = MaterialTheme.typography.labelSmall,
                        color = SoftcoreSky
                    )
                } else if (activeDownloads > 0) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.CloudDownload,
                            contentDescription = null,
                            tint = CloudEmerald,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "$activeDownloads ACTIVE DL",
                            style = MaterialTheme.typography.labelSmall,
                            color = CloudEmerald
                        )
                    }
                }
            }

            if (scrapeProgress.isScraping && scrapeProgress.total > 0) {
                Spacer(modifier = Modifier.height(6.dp))
                LinearProgressIndicator(
                    progress = { scrapeProgress.completed.toFloat() / scrapeProgress.total.toFloat() },
                    modifier = Modifier.fillMaxWidth()
                )
            }

            val currentDownload = downloads.firstOrNull { it.status == DownloadStatus.DOWNLOADING }
            if (currentDownload != null) {
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "RomM: ${currentDownload.title}",
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = "${(currentDownload.progressFraction * 100).toInt()}%",
                        style = MaterialTheme.typography.labelSmall,
                        color = CloudEmerald
                    )
                }
                Spacer(modifier = Modifier.height(3.dp))
                LinearProgressIndicator(
                    progress = { currentDownload.progressFraction },
                    color = CloudEmerald,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            when {
                highlightedGame != null -> {
                    HighlightedGameCompanionContent(
                        game = highlightedGame,
                        raDetail = raDetail,
                        isLoadingRa = isLoadingRa,
                        isRaConfigured = isRaConfigured,
                        onLaunchGame = { onLaunchGame(highlightedGame) },
                        onScrapeGame = { onScrapeGame(highlightedGame) },
                        onPickEmulator = { onPickEmulator(highlightedGame) }
                    )
                }
                highlightedConsole != null -> {
                    HighlightedConsoleCompanionContent(
                        folder = highlightedConsole,
                        onOpenConsole = { onOpenConsole(highlightedConsole.system.slug) }
                    )
                }
                else -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = stringResource(R.string.bottom_screen_idle_title),
                                style = MaterialTheme.typography.titleMedium
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = stringResource(R.string.bottom_screen_idle_body),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HighlightedGameCompanionContent(
    game: GameEntity,
    raDetail: RaGameProgressDetail?,
    isLoadingRa: Boolean,
    isRaConfigured: Boolean,
    onLaunchGame: () -> Unit,
    onScrapeGame: () -> Unit,
    onPickEmulator: () -> Unit
) {
    val system = ConsoleCatalog.getBySlug(game.consoleSlug)
    val accent = consoleAccentColor(system?.accentColorHex ?: 0xFF00E5FF)
    val artModel = game.boxartUrl ?: game.titleScreenUrl

    Column(modifier = Modifier.fillMaxSize()) {
        // Top Metadata & Touch Action Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                modifier = Modifier.size(84.dp),
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                border = BorderStroke(1.dp, accent.copy(alpha = 0.6f))
            ) {
                if (!artModel.isNullOrBlank()) {
                    AsyncImage(
                        model = artModel,
                        contentDescription = game.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = iconForConsole(game.consoleSlug),
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(34.dp)
                        )
                    }
                }
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${system?.displayName ?: game.consoleSlug.uppercase(Locale.US)} • ${formatBytes(game.fileSizeBytes)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = accent
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = game.title,
                    style = MaterialTheme.typography.titleLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "Played ${game.launchCount}x • Last: ${formatLastPlayed(game.lastPlayedAt)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Touch Controls (48.dp touch-compliant buttons)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = onLaunchGame,
                modifier = Modifier
                    .weight(1.3f)
                    .height(48.dp)
                    .testTag("bottom_launch_game_button"),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                )
            ) {
                Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(stringResource(R.string.game_launch_now), maxLines = 1)
            }

            if (!game.isAndroidApp) {
                FilledTonalButton(
                    onClick = onScrapeGame,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("bottom_scrape_game_button"),
                    contentPadding = PaddingValues(horizontal = 10.dp)
                ) {
                    Icon(Icons.Default.ImageSearch, contentDescription = null, modifier = Modifier.size(17.dp))
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(stringResource(R.string.game_rescrape_art), maxLines = 1)
                }

                OutlinedButton(
                    onClick = onPickEmulator,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("bottom_emulator_button"),
                    contentPadding = PaddingValues(horizontal = 10.dp)
                ) {
                    Icon(Icons.Default.Tune, contentDescription = null, modifier = Modifier.size(17.dp))
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(stringResource(R.string.game_change_emulator), maxLines = 1)
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Live Highlighted-Game RetroAchievements Preview
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            color = MaterialTheme.colorScheme.surfaceVariant,
            shape = MaterialTheme.shapes.medium,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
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
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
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
                                "No matching RetroAchievements set found for \"${game.title}\"."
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
                            .padding(10.dp)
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
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "RETROACHIEVEMENTS",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = HardcoreGold
                                )
                            }
                            Text(
                                text = "HC ${raDetail.unlockedHardcore}/${raDetail.totalAchievements} • SC ${raDetail.unlockedSoftcore}/${raDetail.totalAchievements}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                        }

                        Spacer(modifier = Modifier.height(6.dp))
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
                        Spacer(modifier = Modifier.height(8.dp))

                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            items(raDetail.achievements.take(25), key = { it.id }) { ach ->
                                CompactAchievementRow(ach)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CompactAchievementRow(ach: RaAchievementItem) {
    val badgeColor = when {
        ach.unlockedHardcore -> HardcoreGold
        ach.unlockedSoftcore -> SoftcoreSky
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(MaterialTheme.colorScheme.surface)
            .padding(8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        AsyncImage(
            model = ach.badgeUrl,
            contentDescription = ach.title,
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(6.dp))
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = ach.title,
                style = MaterialTheme.typography.titleSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = ach.description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Surface(
            color = badgeColor.copy(alpha = 0.16f),
            shape = RoundedCornerShape(6.dp),
            border = BorderStroke(1.dp, badgeColor.copy(alpha = 0.5f))
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                if (!ach.unlockedSoftcore && !ach.unlockedHardcore) {
                    Icon(
                        imageVector = Icons.Default.Lock,
                        contentDescription = null,
                        tint = badgeColor,
                        modifier = Modifier.size(11.dp)
                    )
                }
                Text(
                    text = "${ach.points}p",
                    style = MaterialTheme.typography.labelSmall,
                    color = badgeColor
                )
            }
        }
    }
}

@Composable
private fun HighlightedConsoleCompanionContent(
    folder: ConsoleFolderItem,
    onOpenConsole: () -> Unit
) {
    val accent = consoleAccentColor(folder.system.accentColorHex)
    val defaultPreset = ConsoleCatalog.defaultPresetForConsole(folder.system.slug)

    Row(
        modifier = Modifier.fillMaxSize(),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            modifier = Modifier
                .width(110.dp)
                .fillMaxHeight(),
            shape = MaterialTheme.shapes.medium,
            color = accent.copy(alpha = 0.16f),
            border = BorderStroke(1.5.dp, accent.copy(alpha = 0.65f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(12.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    imageVector = iconForConsole(folder.system.slug),
                    contentDescription = folder.system.displayName,
                    tint = accent,
                    modifier = Modifier.size(38.dp)
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = folder.system.shortBadge,
                    style = MaterialTheme.typography.titleMedium,
                    color = accent
                )
            }
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = "${folder.system.manufacturer.uppercase(Locale.US)} • ${folder.system.generationLabel.uppercase(Locale.US)}",
                style = MaterialTheme.typography.labelSmall,
                color = accent
            )
            Text(
                text = folder.system.displayName,
                style = MaterialTheme.typography.headlineMedium
            )
            Text(
                text = if (folder.system.isVirtualAndroid) {
                    "${folder.gameCount} curated native Android titles"
                } else {
                    "${folder.gameCount} indexed ROMs • Folder slug: /${folder.system.slug}/ • Extensions: ${folder.system.extensions.take(5).joinToString(", ") { ".$it" }}"
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (!folder.system.isVirtualAndroid) {
                Text(
                    text = "Default Emulator: ${defaultPreset?.displayName ?: "System Intent"} • ${if (folder.system.isDualScreenNative) "Releases 2nd screen on launch" else "Single-screen output"}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Button(
                onClick = onOpenConsole,
                modifier = Modifier
                    .height(48.dp)
                    .testTag("bottom_open_console_button")
            ) {
                Text("Open ${folder.system.shortBadge} Library (${folder.gameCount})")
            }
        }
    }
}
