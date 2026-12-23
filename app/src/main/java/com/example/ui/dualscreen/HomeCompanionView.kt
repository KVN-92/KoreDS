package com.example.ui.dualscreen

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.DashboardCustomize
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.GameEntity
import com.example.feature.home.HomeBentoCallbacks
import com.example.feature.home.HomeBentoRowPacker
import com.example.feature.home.HomeBentoWidgetRenderer
import com.example.feature.home.HomeHubActions
import com.example.feature.home.HomeHubPreset
import com.example.feature.home.HomeHubSheet
import com.example.feature.home.HomeHubUiState
import com.example.feature.library.LocalLibraryStats
import com.example.feature.library.LocalLibraryUiState
import com.example.feature.retroachievements.RetroAchievementsUiState
import com.example.system.HardwareTelemetrySnapshot
import com.example.ui.theme.AndroidGreen
import com.example.ui.theme.CloudEmerald
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.HardcoreGold
import com.example.ui.theme.KoreCyan
import com.example.ui.theme.LuminousIndigo
import com.example.ui.theme.ObsidianDeck
import com.example.ui.theme.ScrapeLavender
import com.example.ui.theme.SlateCard
import com.example.ui.theme.SoftcoreSky
import com.example.ui.theme.TextSecondary
import com.example.util.HapticHelper

/**
 * Dual-Screen Companion Home Bento Dashboard.
 *
 * Displays all widgets assigned to Companion Screen or Auto in a responsive 2-column Bento grid,
 * paired with a top `Pin Hub` lock button so users can keep their Companion dashboard pinned
 * while browsing game posters on the Main Screen.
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

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .testTag("companion_home_view"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Compact Companion Hub Control Strip with Pin Hub Lock
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "COMPANION HUB",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = KoreCyan
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(
                    onClick = {
                        HapticHelper.performFocusTick(context, hapticsEnabled)
                        hubActions.onToggleCompanionHubPinned()
                    },
                    shape = RoundedCornerShape(999.dp),
                    color = if (hubState.isCompanionHubPinned) KoreCyan.copy(alpha = 0.22f) else SlateCard,
                    border = BorderStroke(
                        1.dp,
                        if (hubState.isCompanionHubPinned) KoreCyan else HairlineBorder
                    ),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .focusProperties { canFocus = false }
                        .testTag("companion_home_pin_hub_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = if (hubState.isCompanionHubPinned) Icons.Default.Lock else Icons.Default.LockOpen,
                            contentDescription = if (hubState.isCompanionHubPinned) "Unpin Companion Hub" else "Pin Companion Hub",
                            tint = if (hubState.isCompanionHubPinned) KoreCyan else TextSecondary,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = if (hubState.isCompanionHubPinned) "Hub Pinned" else "Pin Hub",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = if (hubState.isCompanionHubPinned) KoreCyan else Color.White
                        )
                    }
                }

                Surface(
                    onClick = { hubActions.onToggleEditMode() },
                    shape = RoundedCornerShape(999.dp),
                    color = if (hubState.isEditMode) LuminousIndigo.copy(alpha = 0.22f) else SlateCard,
                    border = BorderStroke(
                        1.dp,
                        if (hubState.isEditMode) LuminousIndigo else HairlineBorder
                    ),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .focusProperties { canFocus = false }
                        .testTag("companion_home_edit_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.DashboardCustomize,
                            contentDescription = "Edit widgets",
                            tint = if (hubState.isEditMode) LuminousIndigo else TextSecondary,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = if (hubState.isEditMode) "Done" else "Edit",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = if (hubState.isEditMode) LuminousIndigo else Color.White
                        )
                    }
                }
            }
        }

        if (companionRows.isEmpty()) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = SlateCard,
                border = BorderStroke(1.dp, HairlineBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "No Companion widgets assigned",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = Color.White
                    )
                    Text(
                        text = "Switch any Home widget's screen badge to 2nd or Auto, or apply Dual-Screen Command.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Surface(
                            onClick = { hubActions.onApplyPreset(HomeHubPreset.DUAL_SCREEN_COMMAND) },
                            shape = RoundedCornerShape(10.dp),
                            color = KoreCyan.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, KoreCyan.copy(alpha = 0.5f)),
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = KoreCyan, modifier = Modifier.size(16.dp))
                                Text("Dual-Screen Preset", style = MaterialTheme.typography.labelMedium, color = KoreCyan)
                            }
                        }
                        Surface(
                            onClick = { hubActions.onOpenSheet(HomeHubSheet.AddWidget) },
                            shape = RoundedCornerShape(10.dp),
                            color = ObsidianDeck,
                            border = BorderStroke(1.dp, HairlineBorder),
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                                Text("Add Widget", style = MaterialTheme.typography.labelMedium, color = Color.White)
                            }
                        }
                    }
                }
            }
        } else {
            // 2-Column Companion Bento Widget Grid
            companionRows.forEach { row ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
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
                            modifier = Modifier.weight(slot.weight)
                        )
                    }
                }
            }
        }

        // Compact Controller Shortcuts Reference
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = ObsidianDeck.copy(alpha = 0.78f),
            border = BorderStroke(1.dp, HairlineBorder.copy(alpha = 0.65f)),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("companion_home_controls_guide")
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.SportsEsports,
                        contentDescription = null,
                        tint = KoreCyan,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "CONTROLLER SHORTCUTS",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = Color.White
                    )
                }
                HorizontalDivider(color = HairlineBorder.copy(alpha = 0.45f))
                ShortcutReferenceRow("Tap Y", "Search across library & apps", KoreCyan)
                ShortcutReferenceRow("Hold Y", "Favorite game / Pin Android app", HardcoreGold)
                ShortcutReferenceRow("Tap X", "Collections / Page tools", LuminousIndigo)
                ShortcutReferenceRow("Hold X", "Swap top & bottom displays", ScrapeLavender)
                ShortcutReferenceRow("START", "Quick Settings / Game Actions", SoftcoreSky)
                ShortcutReferenceRow("SELECT", "Game Randomizer (Surprise Me)", CloudEmerald)
                ShortcutReferenceRow("Hold Card", "Enter Edit Home mode", AndroidGreen)
            }
        }

        Spacer(modifier = Modifier.height(4.dp))
    }
}

@Composable
private fun ShortcutReferenceRow(
    keyBadge: String,
    action: String,
    accent: Color
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(6.dp),
            color = accent.copy(alpha = 0.16f),
            border = BorderStroke(1.dp, accent.copy(alpha = 0.45f))
        ) {
            Box(
                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = keyBadge,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = accent,
                    maxLines = 1
                )
            }
        }
        Text(
            text = action,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
    }
}
