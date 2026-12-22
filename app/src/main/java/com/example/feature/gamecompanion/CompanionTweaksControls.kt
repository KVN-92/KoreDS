package com.example.feature.gamecompanion

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.theme.AlertCrimson
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.KoreCyan
import com.example.ui.theme.ObsidianDeck
import com.example.ui.theme.SlateCard
import com.example.ui.theme.SlateElevated
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlin.math.roundToInt

/**
 * Shared deep per-widget tweak controls reused identically in BOTH:
 * 1) Settings -> Game Companion (categorized widget tabs)
 * 2) In-Companion slide-up Tweaks Sheet (on every active widget)
 */
@Composable
fun CompanionWidgetTweaksPanel(
    category: CompanionSettingsCategory,
    tweaks: CompanionTweaksConfig,
    accentColor: Color = KoreCyan,
    onUpdateTweaks: ((CompanionTweaksConfig) -> CompanionTweaksConfig) -> Unit,
    onResetCategory: (CompanionSettingsCategory) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("companion_tweaks_panel_${category.id}"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        when (category) {
            CompanionSettingsCategory.DECK_HOME -> DeckHomeTweaksControls(
                deck = tweaks.deck,
                accentColor = accentColor,
                onChange = { next -> onUpdateTweaks { it.copy(deck = next) } }
            )
            CompanionSettingsCategory.SPEEDRUN -> SpeedrunTweaksControls(
                speedrun = tweaks.speedrun,
                accentColor = accentColor,
                onChange = { next -> onUpdateTweaks { it.copy(speedrun = next) } }
            )
            CompanionSettingsCategory.TROPHIES -> TrophiesTweaksControls(
                trophies = tweaks.trophies,
                accentColor = accentColor,
                onChange = { next -> onUpdateTweaks { it.copy(trophies = next) } }
            )
            CompanionSettingsCategory.NOTES -> NotesTweaksControls(
                notes = tweaks.notes,
                accentColor = accentColor,
                onChange = { next -> onUpdateTweaks { it.copy(notes = next) } }
            )
            CompanionSettingsCategory.QUICK_APPS -> QuickAppsTweaksControls(
                quickApps = tweaks.quickApps,
                accentColor = accentColor,
                onChange = { next -> onUpdateTweaks { it.copy(quickApps = next) } }
            )
            CompanionSettingsCategory.GUIDES -> GuidesTweaksControls(
                guides = tweaks.guides,
                accentColor = accentColor,
                onChange = { next -> onUpdateTweaks { it.copy(guides = next) } }
            )
            CompanionSettingsCategory.VITALS -> VitalsTweaksControls(
                vitals = tweaks.vitals,
                accentColor = accentColor,
                onChange = { next -> onUpdateTweaks { it.copy(vitals = next) } }
            )
            CompanionSettingsCategory.STUDIO -> Unit
        }

        if (category != CompanionSettingsCategory.STUDIO) {
            OutlinedButton(
                onClick = { onResetCategory(category) },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("companion_reset_widget_tweaks_${category.id}")
            ) {
                Icon(Icons.Default.RestartAlt, contentDescription = "Reset ${category.label}", tint = AlertCrimson, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Reset ${category.label} to Defaults", color = AlertCrimson)
            }
        }
    }
}

@Composable
private fun DeckHomeTweaksControls(
    deck: DeckHomeTweaks,
    accentColor: Color,
    onChange: (DeckHomeTweaks) -> Unit
) {
    TweakChoiceRow(
        title = "Accent Color",
        options = CompanionAccentChoice.entries.map { it to it.label },
        selected = deck.accentChoice,
        accentColor = accentColor,
        onSelect = { onChange(deck.copy(accentChoice = it)) }
    )
    TweakChoiceRow(
        title = "Background Style",
        options = CompanionBackgroundStyle.entries.map { it to it.label },
        selected = deck.backgroundStyle,
        accentColor = accentColor,
        onSelect = { onChange(deck.copy(backgroundStyle = it)) }
    )
    TweakChoiceRow(
        title = "Card Density",
        options = CompanionDensity.entries.map { it to it.label },
        selected = deck.density,
        accentColor = accentColor,
        onSelect = { onChange(deck.copy(density = it)) }
    )
    TweakChoiceRow(
        title = "Home Boxart Style",
        options = CompanionBoxartStyle.entries.map { it to it.label },
        selected = deck.boxartStyle,
        accentColor = accentColor,
        onSelect = { onChange(deck.copy(boxartStyle = it)) }
    )
    TweakChoiceRow(
        title = "Session Goal Timer",
        options = listOf(0 to "Off", 15 to "15m", 30 to "30m", 45 to "45m", 60 to "60m", 90 to "90m", 120 to "2h"),
        selected = deck.sessionGoalMinutes,
        accentColor = accentColor,
        onSelect = { onChange(deck.copy(sessionGoalMinutes = it)) }
    )
    TweakChoiceRow(
        title = "Page Banner Duration",
        options = listOf(0 to "Off", 1 to "1s", 2 to "2s", 3 to "3s", 5 to "5s"),
        selected = deck.bannerDurationSec,
        accentColor = accentColor,
        onSelect = { onChange(deck.copy(bannerDurationSec = it)) }
    )
    TweakChoiceRow(
        title = "Swipe Gesture Mode",
        options = CompanionSwipeMode.entries.map { it to it.label },
        selected = deck.swipeMode,
        accentColor = accentColor,
        onSelect = { onChange(deck.copy(swipeMode = it)) }
    )
    TweakChoiceRow(
        title = "OLED Dim Sleep Style",
        options = CompanionOledDimStyle.entries.map { it to it.label },
        selected = deck.oledDimStyle,
        accentColor = accentColor,
        onSelect = { onChange(deck.copy(oledDimStyle = it)) }
    )
    TweakSwitchRow(
        title = "Swipe Haptics",
        subtitle = "Light tactile tick when switching Companion pages",
        checked = deck.swipeHapticsEnabled,
        accentColor = accentColor,
        onCheckedChange = { onChange(deck.copy(swipeHapticsEnabled = it)) }
    )
    TweakSectionHeader("Visible Home Stat Tiles")
    TweakSwitchRow("Session Clock Tile", "Live ticking timer for the current session", deck.showSessionClockTile, accentColor) {
        onChange(deck.copy(showSessionClockTile = it))
    }
    TweakSwitchRow("Lifetime Playtime Tile", "Cumulative time played for this game", deck.showPlaytimeTile, accentColor) {
        onChange(deck.copy(showPlaytimeTile = it))
    }
    TweakSwitchRow("Trophies Tile", "RetroAchievements unlocked count", deck.showTrophiesTile, accentColor) {
        onChange(deck.copy(showTrophiesTile = it))
    }
    TweakSwitchRow("Speedrun PB Tile", "Personal Best run time summary", deck.showPersonalBestTile, accentColor) {
        onChange(deck.copy(showPersonalBestTile = it))
    }
    TweakSwitchRow("Notes & Tasks Tile", "Quick count of note lines & checklist goals", deck.showNotesCountTile, accentColor) {
        onChange(deck.copy(showNotesCountTile = it))
    }
}

@Composable
private fun SpeedrunTweaksControls(
    speedrun: SpeedrunTweaks,
    accentColor: Color,
    onChange: (SpeedrunTweaks) -> Unit
) {
    TweakSwitchRow(
        title = "Simple Splitter Mode",
        subtitle = "Casual stopwatch with unlimited laps & giant lower-half touchscreen split pad",
        checked = speedrun.simpleMode,
        accentColor = accentColor,
        testTag = "tweaks_speedrun_simple_mode_switch",
        onCheckedChange = { onChange(speedrun.copy(simpleMode = it)) }
    )
    TweakSwitchRow(
        title = "Show Centiseconds (.00)",
        subtitle = "Display hundredths of a second on timer & deltas",
        checked = speedrun.showCentiseconds,
        accentColor = accentColor,
        onCheckedChange = { onChange(speedrun.copy(showCentiseconds = it)) }
    )
    TweakSwitchRow(
        title = "Split & Lap Haptic Feedback",
        subtitle = "Crisp tactile confirmation on every split or lap",
        checked = speedrun.splitHaptics,
        accentColor = accentColor,
        onCheckedChange = { onChange(speedrun.copy(splitHaptics = it)) }
    )
    TweakChoiceRow(
        title = "Pro Timer Font Size",
        options = SpeedrunTimerFontSize.entries.map { it to it.label },
        selected = speedrun.timerFontSize,
        accentColor = accentColor,
        onSelect = { onChange(speedrun.copy(timerFontSize = it)) }
    )
    TweakChoiceRow(
        title = "Live Comparison Target",
        options = SpeedrunComparisonTarget.entries.map { it to it.label },
        selected = speedrun.comparisonTarget,
        accentColor = accentColor,
        onSelect = { onChange(speedrun.copy(comparisonTarget = it)) }
    )
    TweakChoiceRow(
        title = "Delta Color Palette",
        options = SpeedrunDeltaPalette.entries.map { it to it.label },
        selected = speedrun.deltaPalette,
        accentColor = accentColor,
        onSelect = { onChange(speedrun.copy(deltaPalette = it)) }
    )
    TweakSwitchRow(
        title = "Show Sum of Best & Possible Time Save",
        subtitle = "Display live SoB and active segment time-save footer",
        checked = speedrun.showSumOfBestFooter,
        accentColor = accentColor,
        onCheckedChange = { onChange(speedrun.copy(showSumOfBestFooter = it)) }
    )
    TweakSwitchRow(
        title = "Show Category & Attempt Counter",
        subtitle = "Display game category and attempt # in timer header",
        checked = speedrun.showAttemptsAndCategory,
        accentColor = accentColor,
        onCheckedChange = { onChange(speedrun.copy(showAttemptsAndCategory = it)) }
    )
}

@Composable
private fun TrophiesTweaksControls(
    trophies: TrophiesTweaks,
    accentColor: Color,
    onChange: (TrophiesTweaks) -> Unit
) {
    TweakChoiceRow(
        title = "Auto-Refresh Interval",
        options = listOf(0 to "Manual", 30 to "30s", 60 to "60s", 120 to "120s"),
        selected = trophies.refreshIntervalSec,
        accentColor = accentColor,
        onSelect = { onChange(trophies.copy(refreshIntervalSec = it)) }
    )
    TweakChoiceRow(
        title = "Trophy Sort Order",
        options = TrophySortOrder.entries.map { it to it.label },
        selected = trophies.sortOrder,
        accentColor = accentColor,
        onSelect = { onChange(trophies.copy(sortOrder = it)) }
    )
    TweakChoiceRow(
        title = "Mid-Game Unlock Alert",
        options = TrophyUnlockAlertStyle.entries.map { it to it.label },
        selected = trophies.unlockAlertStyle,
        accentColor = accentColor,
        onSelect = { onChange(trophies.copy(unlockAlertStyle = it)) }
    )
    TweakSwitchRow(
        title = "Spoiler-Blur Locked Descriptions",
        subtitle = "Hide locked trophy criteria until tapped to reveal",
        checked = trophies.spoilerBlurLocked,
        accentColor = accentColor,
        onCheckedChange = { onChange(trophies.copy(spoilerBlurLocked = it)) }
    )
    TweakSwitchRow(
        title = "Compact Trophy Rows",
        subtitle = "Fit more achievements on screen at once",
        checked = trophies.compactCards,
        accentColor = accentColor,
        onCheckedChange = { onChange(trophies.copy(compactCards = it)) }
    )
    TweakSwitchRow(
        title = "Show Point Value Badges",
        subtitle = "Display RA points beside each trophy title",
        checked = trophies.showPointsBadges,
        accentColor = accentColor,
        onCheckedChange = { onChange(trophies.copy(showPointsBadges = it)) }
    )
    TweakSwitchRow(
        title = "Show Completion Progress Bar",
        subtitle = "Display overall mastery progress above the list",
        checked = trophies.showProgressBar,
        accentColor = accentColor,
        onCheckedChange = { onChange(trophies.copy(showProgressBar = it)) }
    )
}

@Composable
private fun NotesTweaksControls(
    notes: NotesTweaks,
    accentColor: Color,
    onChange: (NotesTweaks) -> Unit
) {
    TweakChoiceRow(
        title = "Editor Font Size",
        options = NotesFontSize.entries.map { it to it.label },
        selected = notes.fontSize,
        accentColor = accentColor,
        onSelect = { onChange(notes.copy(fontSize = it)) }
    )
    TweakSwitchRow(
        title = "Monospace Font",
        subtitle = "Great for password grids, maps, and stat tables",
        checked = notes.useMonospaceFont,
        accentColor = accentColor,
        onCheckedChange = { onChange(notes.copy(useMonospaceFont = it)) }
    )
    TweakChoiceRow(
        title = "Timestamp Button Format",
        options = NotesTimestampStyle.entries.map { it to it.label },
        selected = notes.timestampStyle,
        accentColor = accentColor,
        onSelect = { onChange(notes.copy(timestampStyle = it)) }
    )
    TweakSwitchRow(
        title = "Checklist Progress Bar",
        subtitle = "Show completion progress above checklist items",
        checked = notes.showChecklistProgress,
        accentColor = accentColor,
        onCheckedChange = { onChange(notes.copy(showChecklistProgress = it)) }
    )
    TweakSwitchRow(
        title = "Hide Completed Checklist Items",
        subtitle = "Focus only on remaining goals",
        checked = notes.hideCompletedChecklistItems,
        accentColor = accentColor,
        onCheckedChange = { onChange(notes.copy(hideCompletedChecklistItems = it)) }
    )
    EditableTagListEditor(
        title = "Custom Quick Note Tags",
        placeholder = "e.g. [Puzzle]",
        items = notes.customQuickTags,
        accentColor = accentColor,
        onItemsChanged = { onChange(notes.copy(customQuickTags = it.ifEmpty { CompanionProfileRules.QUICK_NOTE_TAGS })) }
    )
}

@Composable
private fun QuickAppsTweaksControls(
    quickApps: QuickAppsTweaks,
    accentColor: Color,
    onChange: (QuickAppsTweaks) -> Unit
) {
    TweakChoiceRow(
        title = "App Grid Columns",
        options = listOf(2 to "2 Cols", 3 to "3 Cols", 4 to "4 Cols"),
        selected = quickApps.gridColumns,
        accentColor = accentColor,
        onSelect = { onChange(quickApps.copy(gridColumns = it)) }
    )
    TweakChoiceRow(
        title = "App Tile Style",
        options = QuickAppsTileStyle.entries.map { it to it.label },
        selected = quickApps.tileStyle,
        accentColor = accentColor,
        onSelect = { onChange(quickApps.copy(tileStyle = it)) }
    )
    TweakSwitchRow(
        title = "Recent Launches Strip",
        subtitle = "Show your most recently opened 2nd-screen apps at top",
        checked = quickApps.showRecentStrip,
        accentColor = accentColor,
        onCheckedChange = { onChange(quickApps.copy(showRecentStrip = it)) }
    )
    TweakSectionHeader("Floating Return Pill")
    TweakChoiceRow(
        title = "Edge Position",
        options = ReturnPillSide.entries.map { it to it.label },
        selected = quickApps.returnPillSide,
        accentColor = accentColor,
        onSelect = { onChange(quickApps.copy(returnPillSide = it)) }
    )
    TweakChoiceRow(
        title = "Pill Size",
        options = ReturnPillSize.entries.map { it to it.label },
        selected = quickApps.returnPillSize,
        accentColor = accentColor,
        onSelect = { onChange(quickApps.copy(returnPillSize = it)) }
    )
    TweakSliderRow(
        title = "Pill Opacity",
        valueLabel = "${(quickApps.returnPillOpacity * 100f).roundToInt()}%",
        value = quickApps.returnPillOpacity,
        valueRange = 0.30f..1.0f,
        accentColor = accentColor,
        onValueChange = { onChange(quickApps.copy(returnPillOpacity = it.coerceIn(0.30f, 1.0f))) }
    )
    TweakSwitchRow(
        title = "Auto-Fade Pill When Idle",
        subtitle = "Gently dims the floating edge pill when untouched",
        checked = quickApps.returnPillAutoFade,
        accentColor = accentColor,
        onCheckedChange = { onChange(quickApps.copy(returnPillAutoFade = it)) }
    )
}

@Composable
private fun GuidesTweaksControls(
    guides: GuidesTweaks,
    accentColor: Color,
    onChange: (GuidesTweaks) -> Unit
) {
    TweakChoiceRow(
        title = "Default Search Engine",
        options = WalkthroughSearchEngine.entries.map { it.id to it.shortLabel },
        selected = guides.defaultEngineId,
        accentColor = accentColor,
        onSelect = { onChange(guides.copy(defaultEngineId = it)) }
    )
    TweakSwitchRow(
        title = "Auto-Append Console Name",
        subtitle = "Automatically add platform tag (e.g. SNES, GBA) to guide searches",
        checked = guides.autoAppendConsoleName,
        accentColor = accentColor,
        onCheckedChange = { onChange(guides.copy(autoAppendConsoleName = it)) }
    )
    TweakSwitchRow(
        title = "Save Recent Search History",
        subtitle = "Keep quick-tap chips of recent walkthrough queries",
        checked = guides.saveSearchHistory,
        accentColor = accentColor,
        onCheckedChange = { onChange(guides.copy(saveSearchHistory = it)) }
    )
    TweakSwitchRow(
        title = "Launch Guides on 2nd Screen",
        subtitle = "Open browser on secondary display with floating Return pill",
        checked = guides.openOnSecondScreen,
        accentColor = accentColor,
        onCheckedChange = { onChange(guides.copy(openOnSecondScreen = it)) }
    )
    EditableTagListEditor(
        title = "Custom One-Tap Guide Chips",
        placeholder = "e.g. Shrine Locations",
        items = guides.customQuickChips,
        accentColor = accentColor,
        onItemsChanged = { onChange(guides.copy(customQuickChips = it.ifEmpty { CompanionProfileRules.WALKTHROUGH_QUICK_CHIPS })) }
    )
}

@Composable
private fun VitalsTweaksControls(
    vitals: VitalsTweaks,
    accentColor: Color,
    onChange: (VitalsTweaks) -> Unit
) {
    TweakSwitchRow(
        title = "Use Fahrenheit (°F)",
        subtitle = "Display device battery temperature in °F instead of °C",
        checked = vitals.useFahrenheit,
        accentColor = accentColor,
        onCheckedChange = { onChange(vitals.copy(useFahrenheit = it)) }
    )
    TweakChoiceRow(
        title = "Telemetry Poll Interval",
        options = listOf(1 to "1s (Fast)", 2 to "2s (Balanced)", 5 to "5s (Battery)"),
        selected = vitals.pollIntervalSec,
        accentColor = accentColor,
        onSelect = { onChange(vitals.copy(pollIntervalSec = it)) }
    )
    TweakSwitchRow(
        title = "Live Rolling Sparkline Charts",
        subtitle = "Plot recent temperature & RAM usage trends in real time",
        checked = vitals.showSparklines,
        accentColor = accentColor,
        onCheckedChange = { onChange(vitals.copy(showSparklines = it)) }
    )
    TweakSliderRow(
        title = "Thermal Warning Threshold",
        valueLabel = if (vitals.useFahrenheit) {
            "${(vitals.thermalWarningCelsius * 9f / 5f + 32f).roundToInt()}°F"
        } else {
            "${vitals.thermalWarningCelsius}°C"
        },
        value = vitals.thermalWarningCelsius.toFloat(),
        valueRange = 35f..50f,
        accentColor = accentColor,
        onValueChange = { onChange(vitals.copy(thermalWarningCelsius = it.roundToInt().coerceIn(35, 50))) }
    )
    TweakSliderRow(
        title = "Low Battery Warning Threshold",
        valueLabel = "${vitals.lowBatteryWarningPercent}%",
        value = vitals.lowBatteryWarningPercent.toFloat(),
        valueRange = 10f..35f,
        accentColor = accentColor,
        onValueChange = { onChange(vitals.copy(lowBatteryWarningPercent = it.roundToInt().coerceIn(10, 35))) }
    )
    TweakSectionHeader("Visible Vitals Tiles")
    TweakSwitchRow("Session Clock", "Current gameplay session duration", vitals.showSessionTile, accentColor) {
        onChange(vitals.copy(showSessionTile = it))
    }
    TweakSwitchRow("Total Playtime", "Lifetime recorded hours for this game", vitals.showPlaytimeTile, accentColor) {
        onChange(vitals.copy(showPlaytimeTile = it))
    }
    TweakSwitchRow("Battery Level", "Current charge percentage & charging state", vitals.showBatteryTile, accentColor) {
        onChange(vitals.copy(showBatteryTile = it))
    }
    TweakSwitchRow("Battery Temperature", "Thermal reading with warning alert", vitals.showThermalTile, accentColor) {
        onChange(vitals.copy(showThermalTile = it))
    }
    TweakSwitchRow("Memory (RAM)", "Live device RAM used vs total", vitals.showRamTile, accentColor) {
        onChange(vitals.copy(showRamTile = it))
    }
    TweakSwitchRow("Storage Free", "Available storage on your ROMs drive", vitals.showStorageTile, accentColor) {
        onChange(vitals.copy(showStorageTile = it))
    }
}

// ── Clean Reusable Tweak Atoms ──

@Composable
internal fun TweakSectionHeader(text: String) {
    Text(
        text = text.uppercase(),
        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
        color = TextMuted,
        modifier = Modifier.padding(top = 4.dp)
    )
}

@Composable
internal fun <T> TweakChoiceRow(
    title: String,
    options: List<Pair<T, String>>,
    selected: T,
    accentColor: Color,
    onSelect: (T) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
            color = TextPrimary
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            options.forEach { (value, label) ->
                val isSelected = value == selected
                FilterChip(
                    selected = isSelected,
                    onClick = { onSelect(value) },
                    label = { Text(label, maxLines = 1) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = accentColor.copy(alpha = 0.22f),
                        selectedLabelColor = accentColor
                    ),
                    modifier = Modifier.heightIn(min = 48.dp)
                )
            }
        }
    }
}

@Composable
internal fun TweakSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    accentColor: Color,
    testTag: String? = null,
    onCheckedChange: (Boolean) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = SlateCard,
        border = BorderStroke(1.dp, HairlineBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = ObsidianDeck,
                    checkedTrackColor = accentColor
                ),
                modifier = if (testTag != null) Modifier.testTag(testTag) else Modifier
            )
        }
    }
}

@Composable
internal fun TweakSliderRow(
    title: String,
    valueLabel: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    accentColor: Color,
    testTag: String? = null,
    onValueChange: (Float) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = SlateCard,
        border = BorderStroke(1.dp, HairlineBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = TextPrimary
                )
                Text(
                    text = valueLabel,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = accentColor
                )
            }
            Slider(
                value = value,
                onValueChange = onValueChange,
                valueRange = valueRange,
                colors = SliderDefaults.colors(thumbColor = accentColor, activeTrackColor = accentColor),
                modifier = if (testTag != null) Modifier.testTag(testTag) else Modifier
            )
        }
    }
}

@Composable
private fun EditableTagListEditor(
    title: String,
    placeholder: String,
    items: List<String>,
    accentColor: Color,
    onItemsChanged: (List<String>) -> Unit
) {
    var draft by remember { mutableStateOf("") }
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
            color = TextPrimary
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            items.forEach { item ->
                Surface(
                    onClick = { if (items.size > 1) onItemsChanged(items - item) },
                    shape = RoundedCornerShape(999.dp),
                    color = SlateElevated,
                    border = BorderStroke(1.dp, accentColor.copy(alpha = 0.45f)),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(item, style = MaterialTheme.typography.labelMedium, color = TextPrimary)
                        Icon(Icons.Default.Close, contentDescription = "Remove $item", tint = TextMuted, modifier = Modifier.size(14.dp))
                    }
                }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = draft,
                onValueChange = { draft = it },
                placeholder = { Text(placeholder) },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            Button(
                onClick = {
                    val clean = draft.trim()
                    if (clean.isNotBlank() && clean !in items) {
                        onItemsChanged(items + clean)
                        draft = ""
                    }
                },
                enabled = draft.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = accentColor, contentColor = ObsidianDeck),
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add chip", modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Add")
            }
        }
    }
}
