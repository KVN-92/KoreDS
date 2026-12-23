package com.example.feature.home

import android.app.ActivityManager
import android.content.Context
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Android
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.BatteryAlert
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.BatteryStd
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.CheckBox
import androidx.compose.material.icons.filled.CheckBoxOutlineBlank
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.CollectionsBookmark
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.FilterDrama
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Thermostat
import androidx.compose.material.icons.filled.Thunderstorm
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.data.local.CollectionEntity
import com.example.data.local.GameEntity
import com.example.feature.androidapps.rememberAndroidAppIcon
import com.example.feature.library.LocalLibraryUiState
import com.example.feature.retroachievements.RetroAchievementsUiState
import com.example.model.ConsoleCatalog
import com.example.system.HardwareTelemetrySnapshot
import com.example.ui.components.KoreConsoleTokens
import com.example.ui.components.formatLastPlayed
import com.example.ui.components.koreConsoleFocusHalo
import com.example.ui.theme.AlertCrimson
import com.example.ui.theme.AndroidGreen
import com.example.ui.theme.CloudEmerald
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.HardcoreGold
import com.example.ui.theme.KoreAmber
import com.example.ui.theme.KoreCyan
import com.example.ui.theme.LocalKoreOsTheme
import com.example.ui.theme.LuminousIndigo
import com.example.ui.theme.ObsidianDeck
import com.example.ui.theme.ScrapeLavender
import com.example.ui.theme.SlateCard
import com.example.ui.theme.SoftcoreSky
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.consoleAccentColor
import kotlinx.coroutines.delay
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

@Immutable
data class HomeBentoCallbacks(
    val onEnterEditMode: () -> Unit,
    val onMoveWidget: (widgetId: String, delta: Int) -> Unit,
    val onCycleWidgetSize: (widgetId: String) -> Unit,
    val onCycleWidgetTarget: (widgetId: String) -> Unit,
    val onRemoveWidget: (widgetId: String) -> Unit,
    val onOpenWidgetOptions: (widgetId: String) -> Unit,
    val onOpenWeatherSheet: () -> Unit,
    val onRefreshWeather: () -> Unit,
    val onOpenCalendarSheet: () -> Unit,
    val onCalendarDayClick: (dateIso: String) -> Unit,
    val onShiftCalendarMonth: (delta: Int) -> Unit,
    val onToggleCalendarReminder: (reminderId: String) -> Unit,
    val onClearCompletedReminders: () -> Unit,
    val onOpenNotesSheet: () -> Unit,
    val onToggleChecklistItem: (itemId: String) -> Unit,
    val onOpenAddAppPicker: () -> Unit,
    val onLaunchGame: (GameEntity) -> Unit,
    val onFocusGameInShelf: (widgetId: String, itemIndex: Int, game: GameEntity) -> Unit,
    val onTriggerSurpriseMe: () -> Unit,
    val onOpenCollections: () -> Unit,
    val onScanLibrary: () -> Unit,
    val onOpenSearch: () -> Unit,
    val onNavigateToLibrary: () -> Unit,
    val onNavigateToTrophies: () -> Unit
)

fun widgetAccentColor(type: HomeWidgetType): Color = when (type) {
    HomeWidgetType.CLOCK_GREETING -> KoreCyan
    HomeWidgetType.WEATHER -> SoftcoreSky
    HomeWidgetType.CALENDAR -> LuminousIndigo
    HomeWidgetType.RECENT_GAMES -> KoreCyan
    HomeWidgetType.FAVORITE_GAMES -> HardcoreGold
    HomeWidgetType.FAVORITE_APPS -> AndroidGreen
    HomeWidgetType.DEVICE_VITALS -> CloudEmerald
    HomeWidgetType.RETRO_ACHIEVEMENTS -> HardcoreGold
    HomeWidgetType.QUICK_ACTIONS -> ScrapeLavender
    HomeWidgetType.PINNED_COLLECTION -> LuminousIndigo
    HomeWidgetType.QUICK_NOTES -> KoreAmber
}

fun widgetIcon(type: HomeWidgetType): ImageVector = when (type) {
    HomeWidgetType.CLOCK_GREETING -> Icons.Default.Schedule
    HomeWidgetType.WEATHER -> Icons.Default.WbSunny
    HomeWidgetType.CALENDAR -> Icons.Default.CalendarMonth
    HomeWidgetType.RECENT_GAMES -> Icons.Default.History
    HomeWidgetType.FAVORITE_GAMES -> Icons.Default.Star
    HomeWidgetType.FAVORITE_APPS -> Icons.Default.Apps
    HomeWidgetType.DEVICE_VITALS -> Icons.Default.Memory
    HomeWidgetType.RETRO_ACHIEVEMENTS -> Icons.Default.EmojiEvents
    HomeWidgetType.QUICK_ACTIONS -> Icons.Default.Casino
    HomeWidgetType.PINNED_COLLECTION -> Icons.Default.CollectionsBookmark
    HomeWidgetType.QUICK_NOTES -> Icons.Default.EditNote
}

fun weatherConditionIcon(code: Int, isDay: Boolean): ImageVector = when (HomeWeatherService.wmoCategory(code)) {
    WeatherConditionCategory.CLEAR -> if (isDay) Icons.Default.WbSunny else Icons.Default.NightsStay
    WeatherConditionCategory.PARTLY_CLOUDY -> Icons.Default.FilterDrama
    WeatherConditionCategory.CLOUDY -> Icons.Default.Cloud
    WeatherConditionCategory.FOG -> Icons.Default.Cloud
    WeatherConditionCategory.RAIN -> Icons.Default.WaterDrop
    WeatherConditionCategory.SNOW -> Icons.Default.AcUnit
    WeatherConditionCategory.STORM -> Icons.Default.Thunderstorm
}

/**
 * Compact clickable pill backed by a non-interactive [Surface] so Material 3 does not inject
 * hidden 48dp touch-target margins inside condensed Bento widget cards.
 */
@Composable
internal fun HomeCompactPill(
    onClick: () -> Unit,
    color: Color,
    border: BorderStroke,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = RoundedCornerShape(999.dp),
    content: @Composable () -> Unit
) {
    Surface(
        shape = shape,
        color = color,
        border = border,
        modifier = modifier
            .clip(shape)
            .clickable(enabled = enabled, onClick = onClick)
    ) {
        content()
    }
}

/**
 * Unified Obsidian Bento card container with frosted glass vertical gradient, subtle accent
 * corner glow, luminous focus halo, long-press to enter Edit Mode, and snappy Edit Mode controls.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HomeBentoCard(
    widget: HomeWidgetItem,
    accentColor: Color,
    isFocused: Boolean,
    isEditMode: Boolean,
    useTransparentCards: Boolean,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    canRemove: Boolean,
    hasOptions: Boolean,
    onClick: (() -> Unit)?,
    callbacks: HomeBentoCallbacks,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val osAccent = LocalKoreOsTheme.current.accent
    val shape = RoundedCornerShape(14.dp)
    val bgBrush = if (useTransparentCards) {
        Brush.verticalGradient(
            colors = listOf(
                KoreConsoleTokens.GlassTop.copy(alpha = 0.72f),
                KoreConsoleTokens.GlassBottom.copy(alpha = 0.82f)
            )
        )
    } else {
        Brush.verticalGradient(
            colors = listOf(
                SlateCard.copy(alpha = 0.96f),
                SlateCard.copy(alpha = 0.96f)
            )
        )
    }

    val cardModifier = modifier
        .koreConsoleFocusHalo(
            focused = isFocused,
            shape = shape,
            accentColor = osAccent,
            borderWidth = 2.dp,
            focusedScale = 1.018f,
            restingBorderColor = if (isEditMode) {
                osAccent.copy(alpha = 0.70f)
            } else {
                Color.White.copy(alpha = if (useTransparentCards) 0.12f else 0.16f)
            },
            restingBorderWidth = if (isEditMode) 1.5.dp else 1.dp,
            enableShimmer = true
        )
        .clip(shape)
        .background(bgBrush, shape)
        .background(
            Brush.radialGradient(
                colors = listOf(
                    accentColor.copy(alpha = if (isFocused) 0.22f else 0.10f),
                    Color.Transparent
                ),
                radius = 420f
            )
        )
        .let { m ->
            if (!isEditMode && onClick != null) {
                m.combinedClickable(
                    onClick = onClick,
                    onLongClick = callbacks.onEnterEditMode
                )
            } else if (!isEditMode) {
                m.combinedClickable(
                    onClick = {},
                    onLongClick = callbacks.onEnterEditMode
                )
            } else {
                m
            }
        }
        .testTag("home_widget_card_${widget.id}")

    Box(modifier = cardModifier) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (isEditMode) {
                BentoEditControlStrip(
                    widget = widget,
                    accentColor = accentColor,
                    canMoveUp = canMoveUp,
                    canMoveDown = canMoveDown,
                    canRemove = canRemove,
                    hasOptions = hasOptions,
                    callbacks = callbacks
                )
                HorizontalDivider(color = accentColor.copy(alpha = 0.25f))
            }
            content()
        }
    }
}

@Composable
private fun BentoEditControlStrip(
    widget: HomeWidgetItem,
    accentColor: Color,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    canRemove: Boolean,
    hasOptions: Boolean,
    callbacks: HomeBentoCallbacks
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = widgetIcon(widget.type),
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = widget.type.title,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (canRemove) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .clickable { callbacks.onRemoveWidget(widget.id) }
                        .testTag("home_edit_remove_${widget.id}"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Remove ${widget.type.title}",
                        tint = AlertCrimson,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            // Up / Down snappy reorder
            HomeCompactPill(
                onClick = { callbacks.onMoveWidget(widget.id, -1) },
                enabled = canMoveUp,
                shape = RoundedCornerShape(7.dp),
                color = ObsidianDeck.copy(alpha = 0.85f),
                border = BorderStroke(1.dp, HairlineBorder),
                modifier = Modifier.testTag("home_edit_up_${widget.id}")
            ) {
                Box(
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.KeyboardArrowUp,
                        contentDescription = "Move up",
                        tint = if (canMoveUp) Color.White else TextMuted,
                        modifier = Modifier.size(15.dp)
                    )
                }
            }
            HomeCompactPill(
                onClick = { callbacks.onMoveWidget(widget.id, +1) },
                enabled = canMoveDown,
                shape = RoundedCornerShape(7.dp),
                color = ObsidianDeck.copy(alpha = 0.85f),
                border = BorderStroke(1.dp, HairlineBorder),
                modifier = Modifier.testTag("home_edit_down_${widget.id}")
            ) {
                Box(
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.KeyboardArrowDown,
                        contentDescription = "Move down",
                        tint = if (canMoveDown) Color.White else TextMuted,
                        modifier = Modifier.size(15.dp)
                    )
                }
            }

            // Instant Size pill (S / M / W)
            HomeCompactPill(
                onClick = { callbacks.onCycleWidgetSize(widget.id) },
                shape = RoundedCornerShape(7.dp),
                color = accentColor.copy(alpha = 0.16f),
                border = BorderStroke(1.dp, accentColor.copy(alpha = 0.55f)),
                modifier = Modifier.testTag("home_edit_size_${widget.id}")
            ) {
                Text(
                    text = widget.size.shortLabel,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = accentColor,
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp)
                )
            }

            // Instant Screen Target pill (Main / 2nd / Auto)
            HomeCompactPill(
                onClick = { callbacks.onCycleWidgetTarget(widget.id) },
                shape = RoundedCornerShape(7.dp),
                color = LuminousIndigo.copy(alpha = 0.16f),
                border = BorderStroke(1.dp, LuminousIndigo.copy(alpha = 0.55f)),
                modifier = Modifier.testTag("home_edit_target_${widget.id}")
            ) {
                Text(
                    text = widget.target.shortLabel,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = LuminousIndigo,
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp)
                )
            }

            if (hasOptions) {
                HomeCompactPill(
                    onClick = { callbacks.onOpenWidgetOptions(widget.id) },
                    shape = RoundedCornerShape(7.dp),
                    color = ObsidianDeck.copy(alpha = 0.85f),
                    border = BorderStroke(1.dp, HairlineBorder),
                    modifier = Modifier.testTag("home_edit_options_${widget.id}")
                ) {
                    Box(
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = "Widget options",
                            tint = Color.White,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
            }
        }
    }
}

/**
 * Dispatches any [HomeWidgetItem] to its dedicated Bento renderer.
 */
@Composable
fun HomeBentoWidgetRenderer(
    widget: HomeWidgetItem,
    hubState: HomeHubUiState,
    libraryState: LocalLibraryUiState,
    raState: RetroAchievementsUiState,
    telemetry: HardwareTelemetrySnapshot,
    showHiddenGames: Boolean,
    isFocused: Boolean,
    focusedShelfItemIndex: Int?,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    canRemove: Boolean,
    callbacks: HomeBentoCallbacks,
    modifier: Modifier = Modifier
) {
    val visibleGames = remember(libraryState.allGames, showHiddenGames) {
        if (showHiddenGames) libraryState.allGames else libraryState.allGames.filterNot { it.isHidden }
    }
    val accent = widgetAccentColor(widget.type)
    val hasOptions = widget.type in setOf(
        HomeWidgetType.CLOCK_GREETING,
        HomeWidgetType.WEATHER,
        HomeWidgetType.CALENDAR,
        HomeWidgetType.QUICK_NOTES,
        HomeWidgetType.PINNED_COLLECTION
    )

    val cardClick: (() -> Unit)? = when (widget.type) {
        HomeWidgetType.CLOCK_GREETING -> { { callbacks.onOpenWidgetOptions(widget.id) } }
        HomeWidgetType.WEATHER -> callbacks.onOpenWeatherSheet
        HomeWidgetType.CALENDAR -> callbacks.onOpenCalendarSheet
        HomeWidgetType.RETRO_ACHIEVEMENTS -> callbacks.onNavigateToTrophies
        HomeWidgetType.QUICK_NOTES -> callbacks.onOpenNotesSheet
        HomeWidgetType.DEVICE_VITALS -> null
        HomeWidgetType.QUICK_ACTIONS -> null
        HomeWidgetType.RECENT_GAMES,
        HomeWidgetType.FAVORITE_GAMES,
        HomeWidgetType.FAVORITE_APPS,
        HomeWidgetType.PINNED_COLLECTION -> null
    }

    HomeBentoCard(
        widget = widget,
        accentColor = accent,
        isFocused = isFocused,
        isEditMode = hubState.isEditMode,
        useTransparentCards = hubState.config.useTransparentCards,
        canMoveUp = canMoveUp,
        canMoveDown = canMoveDown,
        canRemove = canRemove,
        hasOptions = hasOptions,
        onClick = cardClick,
        callbacks = callbacks,
        modifier = modifier
    ) {
        when (widget.type) {
            HomeWidgetType.CLOCK_GREETING -> ClockGreetingWidgetBody(
                prefs = hubState.config.clockPrefs,
                size = widget.size
            )

            HomeWidgetType.WEATHER -> WeatherWidgetBody(
                prefs = hubState.config.weatherPrefs,
                isLoading = hubState.isLoadingWeather,
                size = widget.size,
                onRefresh = callbacks.onRefreshWeather,
                onOpenSheet = callbacks.onOpenWeatherSheet
            )

            HomeWidgetType.CALENDAR -> CalendarWidgetBody(
                hubState = hubState,
                size = widget.size,
                callbacks = callbacks
            )

            HomeWidgetType.RECENT_GAMES -> {
                val recent = libraryState.libraryStats.recentGames
                val osAccent = LocalKoreOsTheme.current.accent
                GameShelfWidgetBody(
                    widgetId = widget.id,
                    title = "Recently Played",
                    icon = Icons.Default.History,
                    accent = osAccent,
                    games = recent,
                    showLastPlayedOnFocus = true,
                    focusedIndex = if (isFocused) focusedShelfItemIndex else null,
                    headerTrailing = {
                        val latest = recent.firstOrNull()
                        if (latest != null) {
                            HomeCompactPill(
                                onClick = { callbacks.onLaunchGame(latest) },
                                color = osAccent.copy(alpha = 0.18f),
                                border = BorderStroke(1.dp, osAccent.copy(alpha = 0.65f)),
                                modifier = Modifier.testTag("home_resume_last_game_button")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.PlayArrow,
                                        contentDescription = null,
                                        tint = osAccent,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = "Resume",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = osAccent,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    },
                    emptyPrompt = "No games launched yet. Pick one to jump in!",
                    emptyActionLabel = "Browse Library",
                    onEmptyAction = callbacks.onNavigateToLibrary,
                    onFocusItem = { idx, game -> callbacks.onFocusGameInShelf(widget.id, idx, game) },
                    onLaunchGame = callbacks.onLaunchGame
                )
            }

            HomeWidgetType.FAVORITE_GAMES -> {
                val favorites = remember(visibleGames) {
                    visibleGames.filter { it.isFavorite }
                        .sortedBy { it.displayTitle.lowercase(Locale.US) }
                }
                GameShelfWidgetBody(
                    widgetId = widget.id,
                    title = "Favorite Games",
                    icon = Icons.Default.Star,
                    accent = HardcoreGold,
                    games = favorites,
                    showLastPlayedOnFocus = false,
                    focusedIndex = if (isFocused) focusedShelfItemIndex else null,
                    emptyPrompt = "Star your go-to retro or Android titles to keep them here.",
                    emptyActionLabel = "Browse Library",
                    onEmptyAction = callbacks.onNavigateToLibrary,
                    onFocusItem = { idx, game -> callbacks.onFocusGameInShelf(widget.id, idx, game) },
                    onLaunchGame = callbacks.onLaunchGame
                )
            }

            HomeWidgetType.FAVORITE_APPS -> {
                val pinnedApps = remember(visibleGames) {
                    visibleGames.filter { it.isAndroidApp }
                        .sortedBy { it.displayTitle.lowercase(Locale.US) }
                }
                FavoriteAppsWidgetBody(
                    widgetId = widget.id,
                    pinnedApps = pinnedApps,
                    focusedIndex = if (isFocused) focusedShelfItemIndex else null,
                    onAddAppClick = callbacks.onOpenAddAppPicker,
                    onFocusItem = { idx, game -> callbacks.onFocusGameInShelf(widget.id, idx, game) },
                    onLaunchGame = callbacks.onLaunchGame
                )
            }

            HomeWidgetType.DEVICE_VITALS -> DeviceVitalsWidgetBody(
                telemetry = telemetry,
                size = widget.size
            )

            HomeWidgetType.RETRO_ACHIEVEMENTS -> RetroAchievementsWidgetBody(
                raState = raState,
                onOpenTrophies = callbacks.onNavigateToTrophies
            )

            HomeWidgetType.QUICK_ACTIONS -> QuickActionsWidgetBody(
                hasGames = libraryState.libraryStats.totalGames > 0,
                isScanning = libraryState.isScanning,
                callbacks = callbacks
            )

            HomeWidgetType.PINNED_COLLECTION -> {
                val collection: CollectionEntity? = remember(libraryState.collections, widget.collectionId) {
                    libraryState.collections.firstOrNull { it.id == widget.collectionId }
                        ?: libraryState.collections.firstOrNull()
                }
                val members = remember(collection, libraryState.collectionGameRefs, visibleGames) {
                    if (collection == null) emptyList()
                    else {
                        val byId = visibleGames.associateBy { it.id }
                        libraryState.collectionGameRefs
                            .filter { it.collectionId == collection.id }
                            .mapNotNull { byId[it.gameId] }
                            .sortedBy { it.displayTitle.lowercase(Locale.US) }
                    }
                }
                val collAccent = collection?.let { consoleAccentColor(it.accentColorHex) } ?: LuminousIndigo
                GameShelfWidgetBody(
                    widgetId = widget.id,
                    title = collection?.name ?: "Pinned Collection",
                    icon = Icons.Default.CollectionsBookmark,
                    accent = collAccent,
                    games = members,
                    showLastPlayedOnFocus = false,
                    focusedIndex = if (isFocused) focusedShelfItemIndex else null,
                    headerTrailing = {
                        HomeCompactPill(
                            onClick = { callbacks.onOpenWidgetOptions(widget.id) },
                            color = collAccent.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, collAccent.copy(alpha = 0.45f))
                        ) {
                            Text(
                                text = "Switch",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = collAccent,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    },
                    emptyPrompt = if (collection == null) {
                        "Create a custom collection to pin your favorite series here."
                    } else {
                        "${collection.name} has no games yet."
                    },
                    emptyActionLabel = "Manage Collections",
                    onEmptyAction = callbacks.onOpenCollections,
                    onFocusItem = { idx, game -> callbacks.onFocusGameInShelf(widget.id, idx, game) },
                    onLaunchGame = callbacks.onLaunchGame
                )
            }

            HomeWidgetType.QUICK_NOTES -> QuickNotesWidgetBody(
                prefs = hubState.config.notesPrefs,
                onToggleItem = callbacks.onToggleChecklistItem,
                onOpenEditor = callbacks.onOpenNotesSheet
            )
        }
    }
}

// ── 1. Clock & Greeting ──

@Composable
private fun ClockGreetingWidgetBody(
    prefs: HomeClockPrefs,
    size: HomeWidgetSize
) {
    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            nowMs = System.currentTimeMillis()
            delay(15_000L)
        }
    }
    val date = remember(nowMs) { Date(nowMs) }
    val timeText = remember(nowMs, prefs.use24HourClock) {
        val pattern = if (prefs.use24HourClock) "HH:mm" else "h:mm a"
        SimpleDateFormat(pattern, Locale.getDefault()).format(date)
    }
    val dateText = remember(nowMs) {
        SimpleDateFormat("EEEE, MMM d", Locale.getDefault()).format(date)
    }
    val greeting = remember(nowMs, prefs.greetingName) {
        val hour = Calendar.getInstance().apply { timeInMillis = nowMs }.get(Calendar.HOUR_OF_DAY)
        val base = when (hour) {
            in 5..11 -> "Good morning"
            in 12..16 -> "Good afternoon"
            in 17..21 -> "Good evening"
            else -> "Late night session"
        }
        val name = prefs.greetingName.trim()
        if (name.isNotBlank()) "$base, $name" else base
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("home_widget_clock"),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = greeting,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
            color = LocalKoreOsTheme.current.accent,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = timeText,
            style = if (size == HomeWidgetSize.SMALL) {
                MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold)
            } else {
                MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold)
            },
            color = Color.White,
            maxLines = 1
        )
        Text(
            text = dateText,
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

// ── 2. Weather ──

@Composable
private fun WeatherWidgetBody(
    prefs: HomeWeatherPrefs,
    isLoading: Boolean,
    size: HomeWidgetSize,
    onRefresh: () -> Unit,
    onOpenSheet: () -> Unit
) {
    val snapshot = prefs.cachedForecast
    val unitSuffix = if (prefs.effectiveUseFahrenheit()) "°F" else "°C"

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("home_widget_weather"),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = if (snapshot != null) {
                        weatherConditionIcon(snapshot.weatherCode, snapshot.isDay)
                    } else {
                        Icons.Default.WbSunny
                    },
                    contentDescription = null,
                    tint = SoftcoreSky,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = prefs.cityName.ifBlank { "Weather" },
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (prefs.isLocationConfigured) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onRefresh)
                        .testTag("home_weather_refresh_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = "Refresh weather",
                        tint = if (isLoading) LocalKoreOsTheme.current.accent else TextSecondary,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }

        if (snapshot != null) {
            Row(
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "${snapshot.currentTemp.roundToInt()}$unitSuffix",
                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold),
                    color = Color.White,
                    maxLines = 1
                )
                Column(modifier = Modifier.padding(bottom = 2.dp)) {
                    Text(
                        text = HomeWeatherService.wmoDescription(snapshot.weatherCode),
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = SoftcoreSky,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "H:${snapshot.todayHigh.roundToInt()}°  L:${snapshot.todayLow.roundToInt()}°",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary,
                        maxLines = 1
                    )
                }
            }
            if (size != HomeWidgetSize.SMALL) {
                Text(
                    text = "Feels ${snapshot.feelsLikeTemp.roundToInt()}° · Tap for hourly & 4-day outlook",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        } else {
            Text(
                text = if (isLoading) "Loading forecast…" else "Tap to pick your city or use GPS for live weather.",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
                maxLines = 2
            )
            HomeCompactPill(
                onClick = onOpenSheet,
                shape = RoundedCornerShape(8.dp),
                color = SoftcoreSky.copy(alpha = 0.16f),
                border = BorderStroke(1.dp, SoftcoreSky.copy(alpha = 0.45f)),
                modifier = Modifier.testTag("home_weather_setup_button")
            ) {
                Text(
                    text = "Set Location",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = SoftcoreSky,
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                )
            }
        }
    }
}

// ── 3. Mini Calendar & Reminders ──

@Composable
private fun CalendarWidgetBody(
    hubState: HomeHubUiState,
    size: HomeWidgetSize,
    callbacks: HomeBentoCallbacks
) {
    val calPrefs = hubState.config.calendarPrefs
    val monthTitle = remember(hubState.displayedYear, hubState.displayedMonth) {
        HomeCalendarService.monthTitle(hubState.displayedYear, hubState.displayedMonth)
    }
    val headers = remember(calPrefs.startWeekOnMonday) {
        HomeCalendarService.weekdayHeaders(calPrefs.startWeekOnMonday)
    }
    val dayCells = remember(hubState.displayedYear, hubState.displayedMonth, calPrefs.startWeekOnMonday) {
        HomeCalendarService.buildMonthGridDays(
            year = hubState.displayedYear,
            month1Based = hubState.displayedMonth,
            startWeekOnMonday = calPrefs.startWeekOnMonday
        )
    }
    val reminderDates = remember(calPrefs.reminders, hubState.deviceCalendarEvents) {
        calPrefs.reminders.filterNot { it.isCompleted }.map { it.dateIso }.toSet() +
            hubState.deviceCalendarEvents.map { it.dateIso }.toSet()
    }
    val hasCompleted = remember(calPrefs.reminders) { calPrefs.reminders.any { it.isCompleted } }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("home_widget_calendar"),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        // Header row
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
                    imageVector = Icons.Default.CalendarMonth,
                    contentDescription = null,
                    tint = LuminousIndigo,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = monthTitle,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = Color.White,
                    maxLines = 1
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .clickable { callbacks.onShiftCalendarMonth(-1) }
                        .testTag("home_calendar_prev_month"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                        contentDescription = "Previous month",
                        tint = TextSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .clickable { callbacks.onShiftCalendarMonth(+1) }
                        .testTag("home_calendar_next_month"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = "Next month",
                        tint = TextSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        // Weekday headers
        Row(modifier = Modifier.fillMaxWidth()) {
            headers.forEach { label ->
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = TextMuted,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f),
                    maxLines = 1
                )
            }
        }

        // Mini month grid (tapping any day prefills reminder date!)
        Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
            dayCells.chunked(7).forEach { week ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    week.forEach { cell ->
                        val isSelected = cell.dateIso == hubState.selectedCalendarDateIso
                        val hasEvent = cell.dateIso in reminderDates
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(6.dp))
                                .background(
                                    when {
                                        cell.isToday -> LuminousIndigo.copy(alpha = 0.30f)
                                        isSelected -> LocalKoreOsTheme.current.accent.copy(alpha = 0.20f)
                                        else -> Color.Transparent
                                    }
                                )
                                .clickable { callbacks.onCalendarDayClick(cell.dateIso) }
                                .padding(vertical = 2.dp)
                                .testTag("home_calendar_day_${cell.dateIso}"),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = cell.dayOfMonth.toString(),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = if (cell.isToday || isSelected) FontWeight.Bold else FontWeight.Normal
                                    ),
                                    color = when {
                                        cell.isToday -> Color.White
                                        !cell.inCurrentMonth -> TextMuted.copy(alpha = 0.45f)
                                        else -> TextSecondary
                                    },
                                    maxLines = 1
                                )
                                Box(
                                    modifier = Modifier
                                        .size(3.dp)
                                        .clip(CircleShape)
                                        .background(if (hasEvent) LocalKoreOsTheme.current.accent else Color.Transparent)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Upcoming reminders + Android events
        HorizontalDivider(color = HairlineBorder.copy(alpha = 0.6f))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "REMINDERS & SCHEDULE",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = LuminousIndigo
            )
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                if (hasCompleted) {
                    HomeCompactPill(
                        onClick = callbacks.onClearCompletedReminders,
                        color = AlertCrimson.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, AlertCrimson.copy(alpha = 0.45f)),
                        modifier = Modifier.testTag("home_calendar_clear_completed")
                    ) {
                        Text(
                            text = "Clear Completed",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = AlertCrimson,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
                HomeCompactPill(
                    onClick = callbacks.onOpenCalendarSheet,
                    color = LuminousIndigo.copy(alpha = 0.18f),
                    border = BorderStroke(1.dp, LuminousIndigo.copy(alpha = 0.5f)),
                    modifier = Modifier.testTag("home_calendar_add_button")
                ) {
                    Text(
                        text = "+ Add",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = LuminousIndigo,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }
        }

        val maxReminders = if (size == HomeWidgetSize.WIDE) 4 else 2
        val shownReminders = calPrefs.reminders.take(maxReminders)
        val shownDeviceEvents = hubState.deviceCalendarEvents.take(if (shownReminders.isEmpty()) 3 else 2)

        if (shownReminders.isEmpty() && shownDeviceEvents.isEmpty()) {
            Text(
                text = "Tap any day above to add a KoreDS reminder or sync Android Calendar.",
                style = MaterialTheme.typography.bodySmall,
                color = TextMuted
            )
        } else {
            shownReminders.forEach { reminder ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(6.dp))
                        .clickable { callbacks.onToggleCalendarReminder(reminder.id) }
                        .padding(vertical = 2.dp)
                        .testTag("home_calendar_reminder_${reminder.id}"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = if (reminder.isCompleted) {
                            Icons.Default.CheckBox
                        } else {
                            Icons.Default.CheckBoxOutlineBlank
                        },
                        contentDescription = if (reminder.isCompleted) "Completed" else "Incomplete",
                        tint = if (reminder.isCompleted) CloudEmerald else LuminousIndigo,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = reminder.title,
                        style = MaterialTheme.typography.bodySmall.copy(
                            textDecoration = if (reminder.isCompleted) TextDecoration.LineThrough else TextDecoration.None
                        ),
                        color = if (reminder.isCompleted) TextMuted else Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = buildString {
                            append(HomeCalendarService.formatShortDateLabel(reminder.dateIso))
                            if (reminder.timeLabel.isNotBlank()) {
                                append(" · ")
                                append(reminder.timeLabel)
                            }
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted,
                        maxLines = 1
                    )
                }
            }
            shownDeviceEvents.forEach { ev ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(SoftcoreSky)
                    )
                    Text(
                        text = ev.title,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = "${HomeCalendarService.formatShortDateLabel(ev.dateIso)} · ${ev.timeLabel}",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

// Secondary Bento widget bodies live in HomeBentoSecondaryWidgets.kt
