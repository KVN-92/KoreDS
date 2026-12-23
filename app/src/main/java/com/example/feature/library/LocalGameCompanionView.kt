package com.example.feature.library

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Android
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.core.util.KoreFormatters
import com.example.data.launcher.EmulatorInventorySnapshot
import com.example.data.launcher.SmartEmulatorResolver
import com.example.data.local.ConsoleOverrideEntity
import com.example.data.local.GameEntity
import com.example.data.remote.RaGameProgressDetail
import com.example.model.ConsoleCatalog
import com.example.system.PlaytimeTracker
import com.example.ui.components.formatLastPlayed
import com.example.ui.components.iconForConsole
import com.example.ui.dualscreen.BlurredArtworkBackdrop
import com.example.ui.dualscreen.BottomScrollFade
import com.example.ui.dualscreen.CompactAchievementRow
import com.example.ui.dualscreen.CompanionCapsuleProgressBar
import com.example.ui.dualscreen.CompanionGlassCard
import com.example.ui.dualscreen.CompanionGlassTokens
import com.example.ui.dualscreen.CompanionMetricTile
import com.example.ui.dualscreen.CompanionSectionLabel
import com.example.ui.theme.AndroidGreen
import com.example.ui.theme.CloudEmerald
import com.example.ui.theme.HardcoreGold
import com.example.ui.theme.LuminousIndigo
import com.example.ui.theme.SoftcoreSky
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.consoleAccentColor
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import java.util.Locale
import androidx.compose.ui.platform.LocalContext
import coil.request.ImageRequest

/**
 * Atmospheric Game & RetroAchievements Inspector for the 2nd screen.
 * Shows a compact framed boxart hero + inline telemetry pills above either the live
 * RetroAchievements checklist or a polished zero-scroll Telemetry & Emulator Showcase card.
 */
@Composable
fun LocalGameCompanionView(
    game: GameEntity,
    raDetail: RaGameProgressDetail?,
    isLoadingRa: Boolean,
    isRaConfigured: Boolean,
    companionScrollDelta: SharedFlow<Float> = remember { MutableSharedFlow() },
    consoleOverride: ConsoleOverrideEntity? = null,
    emulatorInventory: EmulatorInventorySnapshot? = null
) {
    val system = ConsoleCatalog.getBySlug(game.consoleSlug)
    val accent = if (game.isAndroidApp) AndroidGreen else consoleAccentColor(system?.accentColorHex ?: 0xFF00E5FF)
    val artModel = game.boxartUrl ?: game.titleScreenUrl
    val raListState = rememberLazyListState()
    val formattedPlaytime = PlaytimeTracker.formatPlayTime(game.totalPlayTimeMs).ifBlank { "0m" }
    val lastPlayed = formatLastPlayed(game.lastPlayedAt)

    LaunchedEffect(companionScrollDelta) {
        companionScrollDelta.collect { delta ->
            raListState.scrollBy(delta)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(14.dp))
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
            // Compact Game Hero Row with framed thumbnail + metadata micro-pills
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = CompanionGlassTokens.PanelTop.copy(alpha = 0.85f),
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .width(52.dp)
                        .height(70.dp)
                ) {
                    if (!artModel.isNullOrBlank()) {
                        val thumbCtx = LocalContext.current
                        val thumbRequest = remember(artModel) {
                            ImageRequest.Builder(thumbCtx)
                                .data(artModel)
                                .size(360, 480)
                                .crossfade(120)
                                .build()
                        }
                        AsyncImage(
                            model = thumbRequest,
                            contentDescription = game.displayTitle,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                            Icon(
                                imageVector = if (game.isAndroidApp) Icons.Default.Android else iconForConsole(game.consoleSlug),
                                contentDescription = null,
                                tint = accent,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val formatExt = game.fileName.substringAfterLast('.', "").uppercase(Locale.US)
                        val metaLabel = buildString {
                            append(system?.shortBadge ?: game.consoleSlug.uppercase(Locale.US))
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
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.5.sp
                            ),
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
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }

                    Text(
                        text = game.displayTitle,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            lineHeight = 20.sp
                        ),
                        color = Color.White,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        GameMicroPill(text = formattedPlaytime, accent = CloudEmerald)
                        GameMicroPill(text = "${game.launchCount}x", accent = accent)
                        GameMicroPill(text = lastPlayed, accent = TextSecondary)
                    }
                }
            }

            // Adaptive bottom panel: RA Trophy Checklist or Zero-Scroll Showcase
            when {
                isRaConfigured && isLoadingRa -> {
                    CompanionGlassCard(
                        accentColor = HardcoreGold,
                        contentPadding = PaddingValues(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                    ) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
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
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextPrimary
                                )
                            }
                        }
                    }
                }

                isRaConfigured && !game.isAndroidApp && raDetail != null -> {
                    val frac = if (raDetail.totalAchievements > 0) {
                        maxOf(raDetail.unlockedHardcore, raDetail.unlockedSoftcore).toFloat() /
                            raDetail.totalAchievements.toFloat()
                    } else {
                        0f
                    }
                    val barColor = if (raDetail.unlockedHardcore > 0) HardcoreGold else SoftcoreSky

                    CompanionGlassCard(
                        accentColor = HardcoreGold,
                        borderAccentAlpha = 0.34f,
                        contentPadding = PaddingValues(9.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                    ) {
                        CompanionSectionLabel(
                            text = "RetroAchievements",
                            accent = HardcoreGold,
                            icon = Icons.Default.EmojiEvents,
                            trailing = {
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    GameMicroPill(
                                        text = "HC ${raDetail.unlockedHardcore}/${raDetail.totalAchievements}",
                                        accent = HardcoreGold
                                    )
                                    GameMicroPill(
                                        text = "SC ${raDetail.unlockedSoftcore}/${raDetail.totalAchievements}",
                                        accent = SoftcoreSky
                                    )
                                }
                            }
                        )
                        CompanionCapsuleProgressBar(
                            progress = frac,
                            accentColor = barColor,
                            height = 6.dp
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                        ) {
                            LazyColumn(
                                state = raListState,
                                modifier = Modifier.fillMaxSize(),
                                verticalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                items(raDetail.achievements, key = { it.id }) { ach ->
                                    CompactAchievementRow(ach)
                                }
                                item { Spacer(modifier = Modifier.height(10.dp)) }
                            }
                            BottomScrollFade(modifier = Modifier.align(Alignment.BottomCenter))
                        }
                    }
                }

                else -> {
                    // Zero-scroll Telemetry & Emulator/Core Showcase when no RA set is active
                    val resolved = remember(game.consoleSlug, consoleOverride, emulatorInventory) {
                        if (!game.isAndroidApp && emulatorInventory != null) {
                            SmartEmulatorResolver.resolveForConsole(game.consoleSlug, consoleOverride, emulatorInventory)
                        } else {
                            null
                        }
                    }
                    val defaultPreset = remember(game.consoleSlug) {
                        ConsoleCatalog.defaultPresetForConsole(game.consoleSlug)
                    }
                    CompanionGlassCard(
                        accentColor = accent,
                        borderAccentAlpha = 0.30f,
                        contentPadding = PaddingValues(11.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                    ) {
                        CompanionSectionLabel(
                            text = if (game.isAndroidApp) "Android Package" else "Session & Launch Overview",
                            accent = accent,
                            icon = if (game.isAndroidApp) Icons.Default.Android else Icons.Default.SportsEsports
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            CompanionMetricTile(
                                label = "Playtime",
                                value = formattedPlaytime,
                                accent = CloudEmerald,
                                icon = Icons.Default.Schedule,
                                modifier = Modifier.weight(1f)
                            )
                            CompanionMetricTile(
                                label = "Launches",
                                value = "${game.launchCount}x",
                                accent = accent,
                                icon = Icons.Default.PlayArrow,
                                modifier = Modifier.weight(1f)
                            )
                            CompanionMetricTile(
                                label = "Last Played",
                                value = lastPlayed,
                                accent = HardcoreGold,
                                modifier = Modifier.weight(1.15f)
                            )
                        }

                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = CompanionGlassTokens.SegmentedTrack.copy(alpha = 0.72f),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = if (game.isAndroidApp) Icons.Default.Android else Icons.Default.Memory,
                                    contentDescription = null,
                                    tint = if (game.isAndroidApp) AndroidGreen else LuminousIndigo,
                                    modifier = Modifier.size(16.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (game.isAndroidApp) {
                                            game.filePath
                                        } else {
                                            val emuName = resolved?.displayName ?: defaultPreset?.displayName ?: "System Intent"
                                            val coreText = resolved?.retroArchCoreName?.let { " • $it" }.orEmpty()
                                            "$emuName$coreText"
                                        },
                                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = when {
                                            game.isAndroidApp -> "Launches directly on primary display"
                                            resolved?.releasesSecondScreen == true || system?.isDualScreenNative == true ->
                                                "Dual-screen native • Releases 2nd display"
                                            else -> "Single-screen output • Companion stays active"
                                        },
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.5.sp),
                                        color = TextSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        if (!game.isAndroidApp) {
                            val statusText = when {
                                !isRaConfigured -> "Sign in to RetroAchievements on Trophies to track live checklists."
                                system?.raConsoleId == null -> "${system?.displayName ?: "This console"} has no RetroAchievements catalog."
                                else -> "No matching RetroAchievements set linked for this title."
                            }
                            Text(
                                text = statusText,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 12.sp),
                                color = TextSecondary,
                                maxLines = 2,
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
private fun GameMicroPill(
    text: String,
    accent: Color
) {
    Surface(
        shape = CircleShape,
        color = accent.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f))
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                fontFeatureSettings = "tnum"
            ),
            color = accent,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
        )
    }
}
