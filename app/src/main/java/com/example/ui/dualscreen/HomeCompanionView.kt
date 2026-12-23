package com.example.ui.dualscreen

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DashboardCustomize
import androidx.compose.material.icons.filled.HelpOutline
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.GameEntity
import com.example.feature.home.HomeBentoCallbacks
import com.example.feature.home.HomeBentoRowPacker
import com.example.feature.home.HomeBentoWidgetRenderer
import com.example.feature.home.HomeHubActions
import com.example.feature.home.HomeHubPreset
import com.example.feature.home.HomeHubSheet
import com.example.feature.home.HomeHubUiState
import com.example.feature.home.HomeWidgetType
import com.example.feature.library.LocalLibraryStats
import com.example.feature.library.LocalLibraryUiState
import com.example.feature.retroachievements.RetroAchievementsUiState
import com.example.system.HardwareTelemetrySnapshot
import com.example.ui.theme.AndroidGreen
import com.example.ui.theme.CloudEmerald
import com.example.ui.theme.HardcoreGold
import com.example.ui.theme.KoreCyan
import com.example.ui.theme.LocalKoreOsTheme
import com.example.ui.theme.LuminousIndigo
import com.example.ui.theme.ScrapeLavender
import com.example.ui.theme.SoftcoreSky
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.util.HapticHelper

/**
 * Dual-Screen Companion Home Bento Dashboard.
 *
 * Keeps the Bento grid tight with zero duplicate header chrome, moves Pin Hub / Edit / ? Controls
 * into a slim bottom action strip, and tucks Controller Shortcuts behind a frosted glass popup.
 */
@Composable
fun HomeCompanionView(
    libraryStats: LocalLibraryStats,
    isScanning: Boolean,
    hapticsEnabled: Boolean,
    hubState: HomeHubUiState = HomeHubUiState(),
    hubActions: HomeHubActions = HomeHubActions(),
    libraryState: LocalLibraryUiState = LocalLibraryUiState(
        libraryStats = libraryStats,
        isScanning = isScanning
    ),
    raState: RetroAchievementsUiState = RetroAchievementsUiState(),
    telemetry: HardwareTelemetrySnapshot = HardwareTelemetrySnapshot(),
    showHiddenGames: Boolean = false,
    onLaunchGame: (GameEntity) -> Unit = {},
    onSurpriseMe: () -> Unit,
    onOpenCollections: () -> Unit,
    onScanLibrary: () -> Unit,
    onOpenSearch: () -> Unit = {},
    onNavigateToLibrary: () -> Unit = {},
    onNavigateToTrophies: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val osAccent = LocalKoreOsTheme.current.accent
    var showControlsGuide by remember { mutableStateOf(false) }

    val partition = remember(hubState.config.widgets) {
        HomeBentoRowPacker.partitionForDisplays(
            widgets = hubState.config.widgets,
            isDualScreenActive = true
        )
    }
    val companionRows = remember(partition.companionWidgets) {
        HomeBentoRowPacker.packRows(partition.companionWidgets, columnCount = 2)
    }
    val allWidgetOrder = hubState.config.widgets

    val widgetCallbacks = remember(
        hubActions,
        onLaunchGame,
        onSurpriseMe,
        onOpenCollections,
        onScanLibrary,
        onOpenSearch,
        onNavigateToLibrary,
        onNavigateToTrophies
    ) {
        HomeBentoCallbacks(
            onEnterEditMode = { hubActions.onSetEditMode(true) },
            onMoveWidget = hubActions.onMoveWidget,
            onCycleWidgetSize = hubActions.onCycleWidgetSize,
            onCycleWidgetTarget = hubActions.onCycleWidgetTarget,
            onRemoveWidget = hubActions.onRemoveWidget,
            onOpenWidgetOptions = { id -> hubActions.onOpenSheet(HomeHubSheet.WidgetOptions(id)) },
            onOpenWeatherSheet = { hubActions.onOpenSheet(HomeHubSheet.Weather) },
            onRefreshWeather = hubActions.onRefreshWeather,
            onOpenCalendarSheet = { hubActions.onOpenSheet(HomeHubSheet.Calendar) },
            onCalendarDayClick = hubActions.onCalendarDayClick,
            onShiftCalendarMonth = hubActions.onShiftCalendarMonth,
            onToggleCalendarReminder = hubActions.onToggleReminder,
            onClearCompletedReminders = hubActions.onClearCompletedReminders,
            onOpenNotesSheet = { hubActions.onOpenSheet(HomeHubSheet.Notes) },
            onToggleChecklistItem = hubActions.onToggleChecklistItem,
            onOpenAddAppPicker = { hubActions.onOpenSheet(HomeHubSheet.AddApp) },
            onLaunchGame = onLaunchGame,
            onFocusGameInShelf = { _, _, _ -> },
            onTriggerSurpriseMe = {
                HapticHelper.performFocusTick(context, hapticsEnabled)
                onSurpriseMe()
            },
            onOpenCollections = {
                HapticHelper.performFocusTick(context, hapticsEnabled)
                onOpenCollections()
            },
            onScanLibrary = {
                HapticHelper.performFocusTick(context, hapticsEnabled)
                onScanLibrary()
            },
            onOpenSearch = onOpenSearch,
            onNavigateToLibrary = onNavigateToLibrary,
            onNavigateToTrophies = onNavigateToTrophies
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .testTag("companion_home_view")
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            // Condensed 2-column Bento widget area (fits on 1 screen for typical setups; scrolls if packed)
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (companionRows.isEmpty()) {
                    CompanionGlassCard(
                        accentColor = osAccent,
                        contentPadding = PaddingValues(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "No Companion widgets assigned",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = TextPrimary
                        )
                        Text(
                            text = "Switch any Home widget's screen badge to 2nd or Auto, or apply Dual-Screen Command.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            CompanionSlimPill(
                                label = "Dual-Screen Preset",
                                icon = Icons.Default.AutoAwesome,
                                selected = true,
                                accentColor = osAccent,
                                height = 32.dp,
                                onClick = {
                                    HapticHelper.performFocusTick(context, hapticsEnabled)
                                    hubActions.onApplyPreset(HomeHubPreset.DUAL_SCREEN_COMMAND)
                                }
                            )
                            CompanionSlimPill(
                                label = "Add Widget",
                                icon = Icons.Default.Add,
                                accentColor = TextPrimary,
                                height = 32.dp,
                                onClick = {
                                    HapticHelper.performFocusTick(context, hapticsEnabled)
                                    hubActions.onOpenSheet(HomeHubSheet.AddWidget)
                                }
                            )
                        }
                    }
                } else {
                    companionRows.forEach { row ->
                        val canMatchHeight = row.slots.size > 1 && row.slots.none { slot ->
                            slot.widget.type in setOf(
                                HomeWidgetType.RECENT_GAMES,
                                HomeWidgetType.FAVORITE_GAMES,
                                HomeWidgetType.FAVORITE_APPS,
                                HomeWidgetType.PINNED_COLLECTION
                            )
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .let { if (canMatchHeight) it.height(IntrinsicSize.Max) else it },
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            row.slots.forEach { slot ->
                                val w = slot.widget
                                val globalIdx = allWidgetOrder.indexOfFirst { it.id == w.id }
                                HomeBentoWidgetRenderer(
                                    widget = w,
                                    hubState = hubState,
                                    libraryState = libraryState,
                                    raState = raState,
                                    telemetry = telemetry,
                                    showHiddenGames = showHiddenGames,
                                    isFocused = false,
                                    focusedShelfItemIndex = null,
                                    canMoveUp = globalIdx > 0,
                                    canMoveDown = globalIdx in 0 until allWidgetOrder.lastIndex,
                                    canRemove = allWidgetOrder.size > 1,
                                    callbacks = widgetCallbacks,
                                    modifier = Modifier
                                        .weight(slot.weight)
                                        .let { if (canMatchHeight) it.fillMaxHeight() else it }
                                )
                            }
                        }
                    }
                }
            }

            // Slim bottom action strip: Pin Hub + Edit + ? Controls popup button
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(32.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    CompanionSlimPill(
                        label = if (hubState.isCompanionHubPinned) "Hub Pinned" else "Pin Hub",
                        icon = if (hubState.isCompanionHubPinned) Icons.Default.Lock else Icons.Default.LockOpen,
                        selected = hubState.isCompanionHubPinned,
                        accentColor = osAccent,
                        height = 30.dp,
                        onClick = {
                            HapticHelper.performFocusTick(context, hapticsEnabled)
                            hubActions.onToggleCompanionHubPinned()
                        },
                        modifier = Modifier.testTag("companion_home_pin_hub_button")
                    )
                    CompanionSlimPill(
                        label = if (hubState.isEditMode) "Done" else "Edit",
                        icon = Icons.Default.DashboardCustomize,
                        selected = hubState.isEditMode,
                        accentColor = LuminousIndigo,
                        height = 30.dp,
                        onClick = {
                            HapticHelper.performFocusTick(context, hapticsEnabled)
                            hubActions.onToggleEditMode()
                        },
                        modifier = Modifier.testTag("companion_home_edit_button")
                    )
                }

                CompanionIconPillButton(
                    icon = Icons.Default.HelpOutline,
                    contentDescription = "Controller shortcuts",
                    selected = showControlsGuide,
                    accentColor = osAccent,
                    size = 30.dp,
                    iconSize = 16.dp,
                    onClick = {
                        HapticHelper.performFocusTick(context, hapticsEnabled)
                        showControlsGuide = !showControlsGuide
                    },
                    modifier = Modifier.testTag("companion_home_controls_button")
                )
            }
        }

        // Frosted floating Controller Shortcuts popup sheet
        AnimatedVisibility(
            visible = showControlsGuide,
            enter = fadeIn(tween(160)),
            exit = fadeOut(tween(140)),
            modifier = Modifier.fillMaxSize()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(CompanionGlassTokens.DeepScrim.copy(alpha = 0.68f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) { showControlsGuide = false },
                contentAlignment = Alignment.Center
            ) {
                AnimatedVisibility(
                    visible = showControlsGuide,
                    enter = scaleIn(tween(180), initialScale = 0.94f) + fadeIn(tween(160)),
                    exit = scaleOut(tween(140), targetScale = 0.96f) + fadeOut(tween(120))
                ) {
                    CompanionGlassCard(
                        accentColor = osAccent,
                        frosted = false,
                        cornerRadius = 18.dp,
                        borderAccentAlpha = 0.40f,
                        contentPadding = PaddingValues(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) {}
                            .testTag("companion_home_controls_guide")
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            CompanionSectionLabel(
                                text = "Controller Shortcuts",
                                accent = osAccent,
                                icon = Icons.Default.SportsEsports,
                                modifier = Modifier.weight(1f)
                            )
                            CompanionIconPillButton(
                                icon = Icons.Default.Close,
                                contentDescription = "Close shortcuts",
                                size = 26.dp,
                                iconSize = 14.dp,
                                onClick = { showControlsGuide = false }
                            )
                        }
                        HorizontalDivider(color = Color.White.copy(alpha = 0.08f))
                        val shortcuts = listOf(
                            Triple("Tap Y", "Search library & apps", osAccent),
                            Triple("Hold Y", "Favorite / Pin app", HardcoreGold),
                            Triple("Tap X", "Collections / tools", LuminousIndigo),
                            Triple("Hold X", "Swap displays", ScrapeLavender),
                            Triple("START", "Quick Settings / menu", SoftcoreSky),
                            Triple("SELECT", "Surprise Me pick", CloudEmerald),
                            Triple("Hold", "Edit Home mode", AndroidGreen)
                        )
                        shortcuts.chunked(2).forEach { pair ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                pair.forEach { (badge, action, accent) ->
                                    ShortcutReferenceChip(
                                        keyBadge = badge,
                                        action = action,
                                        accent = accent,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                if (pair.size == 1) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ShortcutReferenceChip(
    keyBadge: String,
    action: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(6.dp),
            color = accent.copy(alpha = 0.16f),
            border = BorderStroke(1.dp, accent.copy(alpha = 0.45f))
        ) {
            Box(
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = keyBadge,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = accent,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
        Text(
            text = action,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
            color = TextPrimary.copy(alpha = 0.90f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
    }
}
