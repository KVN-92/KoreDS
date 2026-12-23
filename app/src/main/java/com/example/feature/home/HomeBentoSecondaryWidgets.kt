package com.example.feature.home

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Android
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.BatteryAlert
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.BatteryStd
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.CheckBox
import androidx.compose.material.icons.filled.CheckBoxOutlineBlank
import androidx.compose.material.icons.filled.CollectionsBookmark
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Thermostat
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.ui.components.BespokeConsoleCoverPlaceholder
import com.example.ui.components.koreConsoleFocusHalo
import com.example.data.local.GameEntity
import com.example.feature.androidapps.rememberAndroidAppIcon
import com.example.feature.retroachievements.RetroAchievementsUiState
import com.example.model.ConsoleCatalog
import com.example.system.HardwareTelemetrySnapshot
import com.example.ui.components.formatLastPlayed
import com.example.ui.theme.AlertCrimson
import com.example.ui.theme.AndroidGreen
import com.example.ui.theme.CloudEmerald
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.HardcoreGold
import com.example.ui.theme.KoreAmber
import com.example.ui.theme.LocalKoreOsTheme
import com.example.ui.theme.LuminousIndigo
import com.example.ui.theme.ObsidianDeck
import com.example.ui.theme.ScrapeLavender
import com.example.ui.theme.SoftcoreSky
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.consoleAccentColor
import java.util.Locale

// ── 4, 5, 10. Game Poster Shelves (Minimal Art Until Controller Focus) ──

@Composable
internal fun GameShelfWidgetBody(
    widgetId: String,
    title: String,
    icon: ImageVector,
    accent: Color,
    games: List<GameEntity>,
    showLastPlayedOnFocus: Boolean,
    focusedIndex: Int?,
    headerTrailing: (@Composable () -> Unit)? = null,
    emptyPrompt: String,
    emptyActionLabel: String,
    onEmptyAction: () -> Unit,
    onFocusItem: (Int, GameEntity) -> Unit,
    onLaunchGame: (GameEntity) -> Unit
) {
    val listState = rememberLazyListState()
    LaunchedEffect(focusedIndex) {
        if (focusedIndex != null && focusedIndex in games.indices) {
            listState.animateScrollToItem((focusedIndex - 1).coerceAtLeast(0))
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (games.isNotEmpty()) {
                    Text(
                        text = "${games.size}",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted
                    )
                }
            }
            if (headerTrailing != null) {
                headerTrailing()
            }
        }

        if (games.isEmpty()) {
            CompactWidgetEmptyPrompt(
                message = emptyPrompt,
                actionLabel = emptyActionLabel,
                accent = accent,
                onAction = onEmptyAction,
                testTag = "home_empty_action_$widgetId"
            )
        } else {
            LazyRow(
                state = listState,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
            ) {
                itemsIndexed(games, key = { _, g -> "${widgetId}_${g.id}" }) { index, game ->
                    val isTileFocused = focusedIndex == index
                    HomeMinimalPosterTile(
                        game = game,
                        accent = accent,
                        isFocused = isTileFocused,
                        showLastPlayed = showLastPlayedOnFocus,
                        onClick = {
                            onFocusItem(index, game)
                            onLaunchGame(game)
                        },
                        modifier = Modifier.testTag("home_poster_${widgetId}_$index")
                    )
                }
            }
        }
    }
}

/**
 * Clean minimal poster tile: displays pure box art while unfocused, and animates a rich
 * glass metadata reveal (title, console pill, and optional last-played timestamp) when focused.
 */
@Composable
fun HomeMinimalPosterTile(
    game: GameEntity,
    accent: Color,
    isFocused: Boolean,
    showLastPlayed: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tileWidth: Dp = 90.dp,
    aspectRatio: Float = 0.74f
) {
    val context = LocalContext.current
    val consoleInfo = remember(game.consoleSlug) { ConsoleCatalog.getBySlug(game.consoleSlug) }
    val consoleAccent = remember(consoleInfo, accent) {
        consoleInfo?.let { consoleAccentColor(it.accentColorHex) } ?: accent
    }
    val artSource = remember(game.boxartUrl, game.titleScreenUrl) {
        game.boxartUrl?.takeIf { it.isNotBlank() } ?: game.titleScreenUrl?.takeIf { it.isNotBlank() }
    }
    val shape = RoundedCornerShape(10.dp)

    Box(
        modifier = modifier
            .width(tileWidth)
            .aspectRatio(aspectRatio)
            .koreConsoleFocusHalo(
                focused = isFocused,
                shape = shape,
                accentColor = consoleAccent,
                borderWidth = 2.dp,
                focusedScale = 1.036f,
                restingBorderColor = HairlineBorder.copy(alpha = 0.7f),
                enable3dTilt = true
            )
            .clip(shape)
            .background(ObsidianDeck)
            .clickable(onClick = onClick)
    ) {
        if (game.isAndroidApp) {
            val iconBitmap = rememberAndroidAppIcon(game.filePath)
            val appIconSize = if (aspectRatio >= 0.95f) 44.dp else 50.dp
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(AndroidGreen.copy(alpha = 0.22f), ObsidianDeck)
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (iconBitmap != null) {
                    Image(
                        bitmap = iconBitmap,
                        contentDescription = game.displayTitle,
                        modifier = Modifier.size(appIconSize),
                        contentScale = ContentScale.Fit
                    )
                } else {
                    Icon(
                        imageVector = Icons.Default.Android,
                        contentDescription = game.displayTitle,
                        tint = AndroidGreen,
                        modifier = Modifier.size(40.dp)
                    )
                }
            }
        } else if (!artSource.isNullOrBlank()) {
            val posterRequest = remember(artSource) {
                ImageRequest.Builder(context)
                    .data(artSource)
                    .size(280, 380)
                    .crossfade(120)
                    .build()
            }
            AsyncImage(
                model = posterRequest,
                contentDescription = game.displayTitle,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            BespokeConsoleCoverPlaceholder(
                title = game.displayTitle,
                consoleSlug = game.consoleSlug,
                shortBadge = consoleInfo?.shortBadge ?: game.consoleSlug.uppercase(Locale.US),
                accentColor = consoleAccent,
                compact = true
            )
        }

        // Subtle top-left diagonal acrylic gloss overlay over artwork
        val glossPath = remember { Path() }
        Canvas(modifier = Modifier.fillMaxSize()) {
            glossPath.reset()
            glossPath.moveTo(0f, 0f)
            glossPath.lineTo(size.width * 0.52f, 0f)
            glossPath.lineTo(size.width * 0.14f, size.height * 0.62f)
            glossPath.lineTo(0f, size.height * 0.42f)
            glossPath.close()
            drawPath(
                path = glossPath,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = if (isFocused) 0.14f else 0.08f),
                        Color.Transparent
                    ),
                    startY = 0f,
                    endY = size.height * 0.62f
                )
            )
        }

        AnimatedVisibility(
            visible = isFocused,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.BottomStart)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.Transparent, Color.Black.copy(alpha = 0.92f))
                        )
                    )
                    .padding(horizontal = 6.dp, vertical = 5.dp)
                    .testTag("home_poster_focus_overlay")
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = game.displayTitle,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = Color.White,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = consoleInfo?.shortBadge ?: game.consoleSlug.uppercase(Locale.US),
                            style = MaterialTheme.typography.labelSmall,
                            color = consoleAccent,
                            maxLines = 1
                        )
                        if (showLastPlayed && game.lastPlayedAt != null) {
                            Text(
                                text = "· ${formatLastPlayed(game.lastPlayedAt)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary,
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

// ── 6. Favorite Apps (+ Inline Add App Picker) ──

@Composable
internal fun FavoriteAppsWidgetBody(
    widgetId: String,
    pinnedApps: List<GameEntity>,
    focusedIndex: Int?,
    onAddAppClick: () -> Unit,
    onFocusItem: (Int, GameEntity) -> Unit,
    onLaunchGame: (GameEntity) -> Unit
) {
    val listState = rememberLazyListState()
    LaunchedEffect(focusedIndex) {
        if (focusedIndex != null && focusedIndex in pinnedApps.indices) {
            listState.animateScrollToItem((focusedIndex - 1).coerceAtLeast(0))
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Apps,
                    contentDescription = null,
                    tint = AndroidGreen,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "Favorite Apps",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = Color.White
                )
            }
            HomeCompactPill(
                onClick = onAddAppClick,
                color = AndroidGreen.copy(alpha = 0.16f),
                border = BorderStroke(1.dp, AndroidGreen.copy(alpha = 0.55f)),
                modifier = Modifier.testTag("home_favorite_apps_add_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = null,
                        tint = AndroidGreen,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "Add App",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = AndroidGreen
                    )
                }
            }
        }

        if (pinnedApps.isEmpty()) {
            CompactWidgetEmptyPrompt(
                message = "Pin Discord, Spotify, or Android games for instant access.",
                actionLabel = "Pick Apps",
                accent = AndroidGreen,
                onAction = onAddAppClick,
                testTag = "home_empty_action_$widgetId"
            )
        } else {
            LazyRow(
                state = listState,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
            ) {
                itemsIndexed(pinnedApps, key = { _, app -> "${widgetId}_${app.id}" }) { index, app ->
                    HomeMinimalPosterTile(
                        game = app,
                        accent = AndroidGreen,
                        isFocused = focusedIndex == index,
                        showLastPlayed = false,
                        tileWidth = 78.dp,
                        aspectRatio = 1f,
                        onClick = {
                            onFocusItem(index, app)
                            onLaunchGame(app)
                        },
                        modifier = Modifier.testTag("home_app_tile_${widgetId}_$index")
                    )
                }
            }
        }
    }
}

// ── 7. Device Vitals (Amber/Crimson Alerts for Battery & Temp) ──

@Composable
internal fun DeviceVitalsWidgetBody(
    telemetry: HardwareTelemetrySnapshot,
    size: HomeWidgetSize
) {
    val batteryColor = when {
        telemetry.batteryPercent in 1..12 && !telemetry.isCharging -> AlertCrimson
        telemetry.batteryPercent in 13..20 && !telemetry.isCharging -> KoreAmber
        telemetry.isCharging -> CloudEmerald
        else -> CloudEmerald
    }
    val tempVal = telemetry.effectiveTempCelsius
    val tempColor = when {
        tempVal == null -> TextMuted
        telemetry.isSocTemp && tempVal >= 80f -> AlertCrimson
        telemetry.isSocTemp && tempVal >= 68f -> KoreAmber
        !telemetry.isSocTemp && tempVal >= 42f -> AlertCrimson
        !telemetry.isSocTemp && tempVal >= 38f -> KoreAmber
        else -> SoftcoreSky
    }
    val tempLabel = if (telemetry.isSocTemp) "SoC Temp" else "Temp"
    val tempValue = tempVal?.let { String.format(Locale.US, "%.1f°C", it) } ?: "—"
    val cpuText = telemetry.cpuMaxGhz?.let { String.format(Locale.US, "%.2f GHz", it) } ?: "—"
    val gpuText = telemetry.gpuMhz?.let { "$it MHz" } ?: "—"
    val pwrText = telemetry.powerWatts?.let { watts ->
        if (watts > 0.05f) String.format(Locale.US, "+%.1f W", watts)
        else String.format(Locale.US, "%.1f W", watts)
    } ?: "—"

    val storageFreeGb = telemetry.storageFreeBytes / (1024f * 1024f * 1024f)
    val storageTotalGb = telemetry.storageTotalBytes / (1024f * 1024f * 1024f)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("home_widget_vitals"),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Memory,
                contentDescription = null,
                tint = CloudEmerald,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = "Device Vitals",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = Color.White
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            VitalsStatPill(
                icon = when {
                    telemetry.isCharging -> Icons.Default.BatteryChargingFull
                    telemetry.batteryPercent in 1..20 -> Icons.Default.BatteryAlert
                    else -> Icons.Default.BatteryStd
                },
                label = "Battery",
                value = "${telemetry.batteryPercent}%",
                accent = batteryColor,
                modifier = Modifier
                    .weight(1f)
                    .testTag("home_vitals_battery")
            )
            VitalsStatPill(
                icon = Icons.Default.Thermostat,
                label = tempLabel,
                value = tempValue,
                accent = tempColor,
                modifier = Modifier
                    .weight(1f)
                    .testTag("home_vitals_temp")
            )
        }

        if (size != HomeWidgetSize.SMALL) {
            // Compact 3-chip live telemetry strip: CPU GHz · GPU MHz · Power W
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("home_vitals_telemetry_row"),
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                VitalsMiniMetricChip(label = "CPU", value = cpuText, accent = LocalKoreOsTheme.current.accent, modifier = Modifier.weight(1f))
                VitalsMiniMetricChip(label = "GPU", value = gpuText, accent = SoftcoreSky, modifier = Modifier.weight(1f))
                VitalsMiniMetricChip(label = "PWR", value = pwrText, accent = HardcoreGold, modifier = Modifier.weight(1f))
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                VitalsProgressBarRow(
                    icon = Icons.Default.Memory,
                    label = "RAM",
                    detail = if (telemetry.ramTotalGb > 0f) {
                        String.format(Locale.US, "%.1f / %.1f GB", telemetry.ramUsedGb, telemetry.ramTotalGb)
                    } else {
                        "—"
                    },
                    fraction = telemetry.ramUsedFraction,
                    accent = LuminousIndigo
                )
                VitalsProgressBarRow(
                    icon = Icons.Default.Storage,
                    label = "Storage",
                    detail = if (storageTotalGb > 0f) {
                        String.format(Locale.US, "%.0f GB free", storageFreeGb)
                    } else {
                        "Checking…"
                    },
                    fraction = telemetry.storageUsedFraction,
                    accent = LocalKoreOsTheme.current.accent
                )
            }
        }
    }
}

@Composable
private fun VitalsMiniMetricChip(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = com.example.ui.theme.KoreHardwareShapes.Tag,
        color = accent.copy(alpha = 0.11f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.30f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = com.example.ui.theme.JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold
                ),
                color = TextMuted,
                maxLines = 1
            )
            Text(
                text = value,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = com.example.ui.theme.JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold,
                    fontFeatureSettings = "tnum"
                ),
                color = accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun VitalsStatPill(
    icon: ImageVector,
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = com.example.ui.theme.KoreHardwareShapes.Button,
        color = accent.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = accent,
                modifier = Modifier.size(16.dp)
            )
            Column {
                Text(
                    text = value,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = accent,
                    maxLines = 1
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun VitalsProgressBarRow(
    icon: ImageVector,
    label: String,
    detail: String,
    fraction: Float,
    accent: Color
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = TextSecondary
                )
            }
            Text(
                text = detail,
                style = MaterialTheme.typography.labelSmall,
                color = Color.White
            )
        }
        com.example.ui.components.KoreConsoleProgressBar(
            progress = fraction.coerceIn(0f, 1f),
            accentColor = accent,
            height = 6.dp
        )
    }
}

// ── 8. RetroAchievements ──

@Composable
internal fun RetroAchievementsWidgetBody(
    raState: RetroAchievementsUiState,
    onOpenTrophies: () -> Unit
) {
    val profile = raState.profile
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("home_widget_ra"),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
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
                    text = "RetroAchievements",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = Color.White,
                    maxLines = 1
                )
            }
            if (profile?.rank != null) {
                Text(
                    text = "#${profile.rank}",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = HardcoreGold
                )
            }
        }

        if (profile != null) {
            Row(
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "${profile.hardcorePoints}",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                    color = HardcoreGold
                )
                Text(
                    text = "HC pts · ${profile.username}",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary,
                    modifier = Modifier.padding(bottom = 2.dp),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            val latestGame = profile.playedGames.firstOrNull()
            if (latestGame != null && latestGame.numPossible > 0) {
                val unlocked = maxOf(latestGame.unlockedHardcore, latestGame.unlockedSoftcore)
                val fraction = (unlocked.toFloat() / latestGame.numPossible.toFloat()).coerceIn(0f, 1f)
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = latestGame.title,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = "$unlocked/${latestGame.numPossible}",
                            style = MaterialTheme.typography.labelSmall,
                            color = HardcoreGold
                        )
                    }
                    com.example.ui.components.KoreConsoleProgressBar(
                        progress = fraction,
                        accentColor = HardcoreGold,
                        height = 6.dp
                    )
                }
            } else {
                val recentUnlock = profile.recentUnlocks.firstOrNull()
                if (recentUnlock != null) {
                    Text(
                        text = "Latest: ${recentUnlock.title} (${recentUnlock.gameTitle})",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        } else {
            CompactWidgetEmptyPrompt(
                message = "Track your retro trophy mastery and recent unlocks.",
                actionLabel = "Open Trophies",
                accent = HardcoreGold,
                onAction = onOpenTrophies,
                testTag = "home_ra_open_button"
            )
        }
    }
}

// ── 9. Quick Actions & Randomizer ──

@Composable
internal fun QuickActionsWidgetBody(
    hasGames: Boolean,
    isScanning: Boolean,
    callbacks: HomeBentoCallbacks
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("home_widget_quick_actions"),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Casino,
                contentDescription = null,
                tint = ScrapeLavender,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = "Quick Actions",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = Color.White
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            QuickActionMiniTile(
                label = "Surprise Me",
                icon = Icons.Default.Casino,
                accent = com.example.ui.theme.LocalKoreOsTheme.current.accent,
                enabled = hasGames,
                onClick = callbacks.onTriggerSurpriseMe,
                modifier = Modifier
                    .weight(1f)
                    .testTag("home_qa_randomizer")
            )
            QuickActionMiniTile(
                label = "Collections",
                icon = Icons.Default.CollectionsBookmark,
                accent = HardcoreGold,
                enabled = true,
                onClick = callbacks.onOpenCollections,
                modifier = Modifier
                    .weight(1f)
                    .testTag("home_qa_collections")
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            QuickActionMiniTile(
                label = if (isScanning) "Scanning…" else "Scan ROMs",
                icon = Icons.Default.FolderOpen,
                accent = CloudEmerald,
                enabled = !isScanning,
                onClick = callbacks.onScanLibrary,
                modifier = Modifier
                    .weight(1f)
                    .testTag("home_qa_scan")
            )
            QuickActionMiniTile(
                label = "Search",
                icon = Icons.Default.Search,
                accent = ScrapeLavender,
                enabled = true,
                onClick = callbacks.onOpenSearch,
                modifier = Modifier
                    .weight(1f)
                    .testTag("home_qa_search")
            )
        }
    }
}

@Composable
private fun QuickActionMiniTile(
    label: String,
    icon: ImageVector,
    accent: Color,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(10.dp)
    Surface(
        shape = shape,
        color = accent.copy(alpha = if (enabled) 0.14f else 0.05f),
        border = BorderStroke(1.dp, accent.copy(alpha = if (enabled) 0.45f else 0.18f)),
        modifier = modifier
            .heightIn(min = 34.dp)
            .clip(shape)
            .clickable(enabled = enabled, onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (enabled) accent else TextMuted,
                modifier = Modifier.size(15.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = if (enabled) Color.White else TextMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

// ── 11. Quick Notes & Daily Checklist ──

@Composable
internal fun QuickNotesWidgetBody(
    prefs: HomeNotesPrefs,
    onToggleItem: (String) -> Unit,
    onOpenEditor: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("home_widget_notes"),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.EditNote,
                    contentDescription = null,
                    tint = KoreAmber,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "Notes & Checklist",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = Color.White,
                    maxLines = 1
                )
            }
            if (prefs.autoResetDailyChecklist) {
                Text(
                    text = "Daily reset",
                    style = MaterialTheme.typography.labelSmall,
                    color = KoreAmber
                )
            }
        }

        if (prefs.noteText.isNotBlank()) {
            Text(
                text = prefs.noteText,
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }

        if (prefs.checklist.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                prefs.checklist.take(4).forEach { item ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 30.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .clickable { onToggleItem(item.id) }
                            .padding(horizontal = 4.dp, vertical = 3.dp)
                            .testTag("home_notes_check_${item.id}"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = if (item.isDone) {
                                Icons.Default.CheckBox
                            } else {
                                Icons.Default.CheckBoxOutlineBlank
                            },
                            contentDescription = if (item.isDone) "Checked" else "Unchecked",
                            tint = if (item.isDone) CloudEmerald else KoreAmber,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = item.text,
                            style = MaterialTheme.typography.bodySmall.copy(
                                textDecoration = if (item.isDone) TextDecoration.LineThrough else TextDecoration.None
                            ),
                            color = if (item.isDone) TextMuted else Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        } else if (prefs.noteText.isBlank()) {
            CompactWidgetEmptyPrompt(
                message = "Jot down quick scratchpad notes or tickable daily tasks.",
                actionLabel = "Open Editor",
                accent = KoreAmber,
                onAction = onOpenEditor,
                testTag = "home_notes_open_button"
            )
        }
    }
}

@Composable
internal fun CompactWidgetEmptyPrompt(
    message: String,
    actionLabel: String,
    accent: Color,
    onAction: () -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(ObsidianDeck.copy(alpha = 0.72f))
            .border(BorderStroke(1.dp, HairlineBorder.copy(alpha = 0.65f)), RoundedCornerShape(10.dp))
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .weight(1f)
                .padding(end = 8.dp)
        )
        HomeCompactPill(
            onClick = onAction,
            shape = RoundedCornerShape(8.dp),
            color = accent.copy(alpha = 0.18f),
            border = BorderStroke(1.dp, accent.copy(alpha = 0.55f)),
            modifier = Modifier.testTag(testTag)
        ) {
            Text(
                text = actionLabel,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = accent,
                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
            )
        }
    }
}
