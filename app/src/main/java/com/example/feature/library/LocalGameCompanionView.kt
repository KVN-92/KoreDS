package com.example.feature.library

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.gestures.scrollBy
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Star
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.util.KoreFormatters
import com.example.data.local.GameEntity
import com.example.data.remote.RaGameProgressDetail
import com.example.model.ConsoleCatalog
import com.example.system.PlaytimeTracker
import com.example.ui.components.formatLastPlayed
import com.example.ui.dualscreen.BlurredArtworkBackdrop
import com.example.ui.dualscreen.BottomScrollFade
import com.example.ui.dualscreen.CompactAchievementRow
import com.example.ui.theme.HardcoreGold
import com.example.ui.theme.SoftcoreSky
import com.example.ui.theme.consoleAccentColor
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import java.util.Locale

/**
 * Pure, full-height Game & RetroAchievements Trophy Inspector on the 2nd screen.
 * Removes all duplicate action pills, search bars, and launch/scrape/emulator buttons
 * so the trophy checklist and playtime telemetry fill the entire display cleanly.
 */
@Composable
fun LocalGameCompanionView(
    game: GameEntity,
    raDetail: RaGameProgressDetail?,
    isLoadingRa: Boolean,
    isRaConfigured: Boolean,
    companionScrollDelta: SharedFlow<Float> = remember { MutableSharedFlow() }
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
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val formatExt = game.fileName.substringAfterLast('.', "").uppercase(Locale.US)
                    val metaLabel = buildString {
                        append(system?.displayName ?: game.consoleSlug.uppercase(Locale.US))
                        if (formatExt.isNotBlank() && !game.isAndroidApp) {
                            append(" • .")
                            append(formatExt)
                        }
                        if (game.fileSizeBytes > 0L) {
                            append(" • ")
                            append(KoreFormatters.formatBytes(game.fileSizeBytes))
                        }
                    }
                    Text(
                        text = metaLabel,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = accent,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (game.isFavorite) {
                        Icon(
                            imageVector = Icons.Default.Star,
                            contentDescription = "Favorited",
                            tint = HardcoreGold,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                Text(
                    text = game.displayTitle,
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = Color.White,
                    maxLines = 2,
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

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.78f),
                shape = MaterialTheme.shapes.medium,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.75f))
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    when {
                        game.isAndroidApp -> {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(14.dp),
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
                                    .padding(14.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "Sign in to RetroAchievements on the Trophies tab to inspect locked and unlocked achievements here.",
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
                                    CircularProgressIndicator(
                                        color = HardcoreGold,
                                        modifier = Modifier.size(18.dp),
                                        strokeWidth = 2.dp
                                    )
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
                                    .padding(14.dp),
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
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Text(
                                            text = "RETROACHIEVEMENTS",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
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
                                    state = raListState,
                                    modifier = Modifier.fillMaxSize(),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    items(raDetail.achievements, key = { it.id }) { ach ->
                                        CompactAchievementRow(ach)
                                    }
                                    item { Spacer(modifier = Modifier.height(12.dp)) }
                                }
                            }
                            BottomScrollFade(modifier = Modifier.align(Alignment.BottomCenter))
                        }
                    }
                }
            }
        }
    }
}
