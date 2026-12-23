package com.example.feature.gamecompanion

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.feature.settings.LocalSettingsNavigator
import com.example.feature.settings.SettingsAccent
import com.example.feature.settings.SettingsActionButton
import com.example.feature.settings.SettingsActionButtonStyle
import com.example.feature.settings.SettingsDivider
import com.example.feature.settings.SettingsOptionPill
import com.example.feature.settings.SettingsRowBehavior
import com.example.feature.settings.SettingsRowContainer
import com.example.feature.settings.SettingsRowSpec
import com.example.feature.settings.SettingsSubsectionHeader
import com.example.feature.settings.SettingsToggleSwitch
import com.example.feature.settings.settingsNavigableTextField
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.SlateElevated
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlin.math.roundToInt

private val SESSION_GOAL_OPTIONS = listOf(0 to "Off", 15 to "15m", 30 to "30m", 45 to "45m", 60 to "60m", 90 to "90m", 120 to "2h")
private val BANNER_DURATION_OPTIONS = listOf(0 to "Off", 1 to "1s", 2 to "2s", 3 to "3s", 5 to "5s")
private val TROPHY_REFRESH_OPTIONS = listOf(0 to "Manual", 30 to "30s", 60 to "60s", 120 to "120s")
private val QUICK_APPS_COLS_OPTIONS = listOf(2 to "2 Cols", 3 to "3 Cols", 4 to "4 Cols")
private val VITALS_POLL_OPTIONS = listOf(1 to "1s (Fast)", 2 to "2s (Balanced)", 5 to "5s (Battery)")

/**
 * Builds deterministic [SettingsRowSpec] entries matching every interactive control rendered by
 * [CompanionWidgetTweaksPanel] for the given [category] so D-pad/stick + Confirm works everywhere.
 */
fun buildCompanionTweaksRowSpecs(
    category: CompanionSettingsCategory,
    tweaks: CompanionTweaksConfig,
    onUpdateTweaks: ((CompanionTweaksConfig) -> CompanionTweaksConfig) -> Unit,
    onResetCategory: (CompanionSettingsCategory) -> Unit
): List<SettingsRowSpec> = buildList {
    when (category) {
        CompanionSettingsCategory.DECK_HOME -> {
            val deck = tweaks.deck
            add(cycleSpec("tweak_deck_accent", CompanionAccentChoice.entries, { deck.accentChoice }) { v ->
                onUpdateTweaks { it.copy(deck = it.deck.copy(accentChoice = v)) }
            })
            add(cycleSpec("tweak_deck_background", CompanionBackgroundStyle.entries, { deck.backgroundStyle }) { v ->
                onUpdateTweaks { it.copy(deck = it.deck.copy(backgroundStyle = v)) }
            })
            add(cycleSpec("tweak_deck_density", CompanionDensity.entries, { deck.density }) { v ->
                onUpdateTweaks { it.copy(deck = it.deck.copy(density = v)) }
            })
            add(cycleSpec("tweak_deck_boxart", CompanionBoxartStyle.entries, { deck.boxartStyle }) { v ->
                onUpdateTweaks { it.copy(deck = it.deck.copy(boxartStyle = v)) }
            })
            add(cycleSpec("tweak_deck_session_goal", SESSION_GOAL_OPTIONS.map { it.first }, { deck.sessionGoalMinutes }) { v ->
                onUpdateTweaks { it.copy(deck = it.deck.copy(sessionGoalMinutes = v)) }
            })
            add(cycleSpec("tweak_deck_banner_duration", BANNER_DURATION_OPTIONS.map { it.first }, { deck.bannerDurationSec }) { v ->
                onUpdateTweaks { it.copy(deck = it.deck.copy(bannerDurationSec = v)) }
            })
            add(cycleSpec("tweak_deck_swipe_mode", CompanionSwipeMode.entries, { deck.swipeMode }) { v ->
                onUpdateTweaks { it.copy(deck = it.deck.copy(swipeMode = v)) }
            })
            add(cycleSpec("tweak_deck_oled_dim_style", CompanionOledDimStyle.entries, { deck.oledDimStyle }) { v ->
                onUpdateTweaks { it.copy(deck = it.deck.copy(oledDimStyle = v)) }
            })
            add(SettingsRowSpec("tweak_deck_swipe_haptics", SettingsRowBehavior.Toggle({ deck.swipeHapticsEnabled }) { v ->
                onUpdateTweaks { it.copy(deck = it.deck.copy(swipeHapticsEnabled = v)) }
            }))
            add(SettingsRowSpec("tweak_deck_tile_clock", SettingsRowBehavior.Toggle({ deck.showSessionClockTile }) { v ->
                onUpdateTweaks { it.copy(deck = it.deck.copy(showSessionClockTile = v)) }
            }))
            add(SettingsRowSpec("tweak_deck_tile_playtime", SettingsRowBehavior.Toggle({ deck.showPlaytimeTile }) { v ->
                onUpdateTweaks { it.copy(deck = it.deck.copy(showPlaytimeTile = v)) }
            }))
            add(SettingsRowSpec("tweak_deck_tile_trophies", SettingsRowBehavior.Toggle({ deck.showTrophiesTile }) { v ->
                onUpdateTweaks { it.copy(deck = it.deck.copy(showTrophiesTile = v)) }
            }))
            add(SettingsRowSpec("tweak_deck_tile_pb", SettingsRowBehavior.Toggle({ deck.showPersonalBestTile }) { v ->
                onUpdateTweaks { it.copy(deck = it.deck.copy(showPersonalBestTile = v)) }
            }))
            add(SettingsRowSpec("tweak_deck_tile_notes", SettingsRowBehavior.Toggle({ deck.showNotesCountTile }) { v ->
                onUpdateTweaks { it.copy(deck = it.deck.copy(showNotesCountTile = v)) }
            }))
        }

        CompanionSettingsCategory.SPEEDRUN -> {
            val sr = tweaks.speedrun
            add(SettingsRowSpec("tweak_speedrun_simple_mode", SettingsRowBehavior.Toggle({ sr.simpleMode }) { v ->
                onUpdateTweaks { it.copy(speedrun = it.speedrun.copy(simpleMode = v)) }
            }))
            add(SettingsRowSpec("tweak_speedrun_centiseconds", SettingsRowBehavior.Toggle({ sr.showCentiseconds }) { v ->
                onUpdateTweaks { it.copy(speedrun = it.speedrun.copy(showCentiseconds = v)) }
            }))
            add(SettingsRowSpec("tweak_speedrun_haptics", SettingsRowBehavior.Toggle({ sr.splitHaptics }) { v ->
                onUpdateTweaks { it.copy(speedrun = it.speedrun.copy(splitHaptics = v)) }
            }))
            add(cycleSpec("tweak_speedrun_font_size", SpeedrunTimerFontSize.entries, { sr.timerFontSize }) { v ->
                onUpdateTweaks { it.copy(speedrun = it.speedrun.copy(timerFontSize = v)) }
            })
            add(cycleSpec("tweak_speedrun_comparison", SpeedrunComparisonTarget.entries, { sr.comparisonTarget }) { v ->
                onUpdateTweaks { it.copy(speedrun = it.speedrun.copy(comparisonTarget = v)) }
            })
            add(cycleSpec("tweak_speedrun_delta_palette", SpeedrunDeltaPalette.entries, { sr.deltaPalette }) { v ->
                onUpdateTweaks { it.copy(speedrun = it.speedrun.copy(deltaPalette = v)) }
            })
            add(SettingsRowSpec("tweak_speedrun_sob_footer", SettingsRowBehavior.Toggle({ sr.showSumOfBestFooter }) { v ->
                onUpdateTweaks { it.copy(speedrun = it.speedrun.copy(showSumOfBestFooter = v)) }
            }))
            add(SettingsRowSpec("tweak_speedrun_attempts", SettingsRowBehavior.Toggle({ sr.showAttemptsAndCategory }) { v ->
                onUpdateTweaks { it.copy(speedrun = it.speedrun.copy(showAttemptsAndCategory = v)) }
            }))
        }

        CompanionSettingsCategory.TROPHIES -> {
            val tr = tweaks.trophies
            add(cycleSpec("tweak_trophies_refresh", TROPHY_REFRESH_OPTIONS.map { it.first }, { tr.refreshIntervalSec }) { v ->
                onUpdateTweaks { it.copy(trophies = it.trophies.copy(refreshIntervalSec = v)) }
            })
            add(cycleSpec("tweak_trophies_sort", TrophySortOrder.entries, { tr.sortOrder }) { v ->
                onUpdateTweaks { it.copy(trophies = it.trophies.copy(sortOrder = v)) }
            })
            add(cycleSpec("tweak_trophies_alert", TrophyUnlockAlertStyle.entries, { tr.unlockAlertStyle }) { v ->
                onUpdateTweaks { it.copy(trophies = it.trophies.copy(unlockAlertStyle = v)) }
            })
            add(SettingsRowSpec("tweak_trophies_spoiler_blur", SettingsRowBehavior.Toggle({ tr.spoilerBlurLocked }) { v ->
                onUpdateTweaks { it.copy(trophies = it.trophies.copy(spoilerBlurLocked = v)) }
            }))
            add(SettingsRowSpec("tweak_trophies_compact", SettingsRowBehavior.Toggle({ tr.compactCards }) { v ->
                onUpdateTweaks { it.copy(trophies = it.trophies.copy(compactCards = v)) }
            }))
            add(SettingsRowSpec("tweak_trophies_points", SettingsRowBehavior.Toggle({ tr.showPointsBadges }) { v ->
                onUpdateTweaks { it.copy(trophies = it.trophies.copy(showPointsBadges = v)) }
            }))
            add(SettingsRowSpec("tweak_trophies_progress", SettingsRowBehavior.Toggle({ tr.showProgressBar }) { v ->
                onUpdateTweaks { it.copy(trophies = it.trophies.copy(showProgressBar = v)) }
            }))
        }

        CompanionSettingsCategory.NOTES -> {
            val notes = tweaks.notes
            add(cycleSpec("tweak_notes_font_size", NotesFontSize.entries, { notes.fontSize }) { v ->
                onUpdateTweaks { it.copy(notes = it.notes.copy(fontSize = v)) }
            })
            add(SettingsRowSpec("tweak_notes_monospace", SettingsRowBehavior.Toggle({ notes.useMonospaceFont }) { v ->
                onUpdateTweaks { it.copy(notes = it.notes.copy(useMonospaceFont = v)) }
            }))
            add(cycleSpec("tweak_notes_timestamp", NotesTimestampStyle.entries, { notes.timestampStyle }) { v ->
                onUpdateTweaks { it.copy(notes = it.notes.copy(timestampStyle = v)) }
            })
            add(SettingsRowSpec("tweak_notes_checklist_progress", SettingsRowBehavior.Toggle({ notes.showChecklistProgress }) { v ->
                onUpdateTweaks { it.copy(notes = it.notes.copy(showChecklistProgress = v)) }
            }))
            add(SettingsRowSpec("tweak_notes_hide_completed", SettingsRowBehavior.Toggle({ notes.hideCompletedChecklistItems }) { v ->
                onUpdateTweaks { it.copy(notes = it.notes.copy(hideCompletedChecklistItems = v)) }
            }))
            if (notes.customQuickTags.isNotEmpty()) {
                add(SettingsRowSpec("tweak_notes_tags_chips", SettingsRowBehavior.ActionGroup(subActionCount = notes.customQuickTags.size)))
            }
            add(SettingsRowSpec("tweak_notes_tags_add", SettingsRowBehavior.ActionGroup(subActionCount = 2)))
        }

        CompanionSettingsCategory.QUICK_APPS -> {
            val qa = tweaks.quickApps
            add(cycleSpec("tweak_quickapps_cols", QUICK_APPS_COLS_OPTIONS.map { it.first }, { qa.gridColumns }) { v ->
                onUpdateTweaks { it.copy(quickApps = it.quickApps.copy(gridColumns = v)) }
            })
            add(cycleSpec("tweak_quickapps_tile_style", QuickAppsTileStyle.entries, { qa.tileStyle }) { v ->
                onUpdateTweaks { it.copy(quickApps = it.quickApps.copy(tileStyle = v)) }
            })
            add(SettingsRowSpec("tweak_quickapps_recent_strip", SettingsRowBehavior.Toggle({ qa.showRecentStrip }) { v ->
                onUpdateTweaks { it.copy(quickApps = it.quickApps.copy(showRecentStrip = v)) }
            }))
            add(cycleSpec("tweak_quickapps_pill_side", ReturnPillSide.entries, { qa.returnPillSide }) { v ->
                onUpdateTweaks { it.copy(quickApps = it.quickApps.copy(returnPillSide = v)) }
            })
            add(cycleSpec("tweak_quickapps_pill_size", ReturnPillSize.entries, { qa.returnPillSize }) { v ->
                onUpdateTweaks { it.copy(quickApps = it.quickApps.copy(returnPillSize = v)) }
            })
            add(
                SettingsRowSpec(
                    "tweak_quickapps_pill_opacity",
                    SettingsRowBehavior.Stepper(
                        onStepLeft = {
                            if (qa.returnPillOpacity > 0.31f) {
                                val next = (((qa.returnPillOpacity - 0.05f) * 20f).roundToInt() / 20f).coerceIn(0.30f, 1.0f)
                                onUpdateTweaks { it.copy(quickApps = it.quickApps.copy(returnPillOpacity = next)) }
                                true
                            } else false
                        },
                        onStepRight = {
                            if (qa.returnPillOpacity < 0.99f) {
                                val next = (((qa.returnPillOpacity + 0.05f) * 20f).roundToInt() / 20f).coerceIn(0.30f, 1.0f)
                                onUpdateTweaks { it.copy(quickApps = it.quickApps.copy(returnPillOpacity = next)) }
                                true
                            } else false
                        }
                    )
                )
            )
            add(SettingsRowSpec("tweak_quickapps_pill_autofade", SettingsRowBehavior.Toggle({ qa.returnPillAutoFade }) { v ->
                onUpdateTweaks { it.copy(quickApps = it.quickApps.copy(returnPillAutoFade = v)) }
            }))
        }

        CompanionSettingsCategory.GUIDES -> {
            val g = tweaks.guides
            add(cycleSpec("tweak_guides_engine", WalkthroughSearchEngine.entries.map { it.id }, { g.defaultEngineId }) { v ->
                onUpdateTweaks { it.copy(guides = it.guides.copy(defaultEngineId = v)) }
            })
            add(SettingsRowSpec("tweak_guides_append_console", SettingsRowBehavior.Toggle({ g.autoAppendConsoleName }) { v ->
                onUpdateTweaks { it.copy(guides = it.guides.copy(autoAppendConsoleName = v)) }
            }))
            add(SettingsRowSpec("tweak_guides_save_history", SettingsRowBehavior.Toggle({ g.saveSearchHistory }) { v ->
                onUpdateTweaks { it.copy(guides = it.guides.copy(saveSearchHistory = v)) }
            }))
            add(SettingsRowSpec("tweak_guides_second_screen", SettingsRowBehavior.Toggle({ g.openOnSecondScreen }) { v ->
                onUpdateTweaks { it.copy(guides = it.guides.copy(openOnSecondScreen = v)) }
            }))
            if (g.customQuickChips.isNotEmpty()) {
                add(SettingsRowSpec("tweak_guides_chips", SettingsRowBehavior.ActionGroup(subActionCount = g.customQuickChips.size)))
            }
            add(SettingsRowSpec("tweak_guides_chips_add", SettingsRowBehavior.ActionGroup(subActionCount = 2)))
        }

        CompanionSettingsCategory.VITALS -> {
            val v = tweaks.vitals
            add(SettingsRowSpec("tweak_vitals_fahrenheit", SettingsRowBehavior.Toggle({ v.useFahrenheit }) { next ->
                onUpdateTweaks { it.copy(vitals = it.vitals.copy(useFahrenheit = next)) }
            }))
            add(cycleSpec("tweak_vitals_poll", VITALS_POLL_OPTIONS.map { it.first }, { v.pollIntervalSec }) { next ->
                onUpdateTweaks { it.copy(vitals = it.vitals.copy(pollIntervalSec = next)) }
            })
            add(SettingsRowSpec("tweak_vitals_sparklines", SettingsRowBehavior.Toggle({ v.showSparklines }) { next ->
                onUpdateTweaks { it.copy(vitals = it.vitals.copy(showSparklines = next)) }
            }))
            add(
                SettingsRowSpec(
                    "tweak_vitals_thermal_warn",
                    SettingsRowBehavior.Stepper(
                        onStepLeft = {
                            if (v.thermalWarningCelsius > 35) {
                                onUpdateTweaks { it.copy(vitals = it.vitals.copy(thermalWarningCelsius = (it.vitals.thermalWarningCelsius - 1).coerceIn(35, 50))) }
                                true
                            } else false
                        },
                        onStepRight = {
                            if (v.thermalWarningCelsius < 50) {
                                onUpdateTweaks { it.copy(vitals = it.vitals.copy(thermalWarningCelsius = (it.vitals.thermalWarningCelsius + 1).coerceIn(35, 50))) }
                                true
                            } else false
                        }
                    )
                )
            )
            add(
                SettingsRowSpec(
                    "tweak_vitals_battery_warn",
                    SettingsRowBehavior.Stepper(
                        onStepLeft = {
                            if (v.lowBatteryWarningPercent > 10) {
                                onUpdateTweaks { it.copy(vitals = it.vitals.copy(lowBatteryWarningPercent = (it.vitals.lowBatteryWarningPercent - 1).coerceIn(10, 35))) }
                                true
                            } else false
                        },
                        onStepRight = {
                            if (v.lowBatteryWarningPercent < 35) {
                                onUpdateTweaks { it.copy(vitals = it.vitals.copy(lowBatteryWarningPercent = (it.vitals.lowBatteryWarningPercent + 1).coerceIn(10, 35))) }
                                true
                            } else false
                        }
                    )
                )
            )
            add(SettingsRowSpec("tweak_vitals_tile_session", SettingsRowBehavior.Toggle({ v.showSessionTile }) { next ->
                onUpdateTweaks { it.copy(vitals = it.vitals.copy(showSessionTile = next)) }
            }))
            add(SettingsRowSpec("tweak_vitals_tile_playtime", SettingsRowBehavior.Toggle({ v.showPlaytimeTile }) { next ->
                onUpdateTweaks { it.copy(vitals = it.vitals.copy(showPlaytimeTile = next)) }
            }))
            add(SettingsRowSpec("tweak_vitals_tile_battery", SettingsRowBehavior.Toggle({ v.showBatteryTile }) { next ->
                onUpdateTweaks { it.copy(vitals = it.vitals.copy(showBatteryTile = next)) }
            }))
            add(SettingsRowSpec("tweak_vitals_tile_thermal", SettingsRowBehavior.Toggle({ v.showThermalTile }) { next ->
                onUpdateTweaks { it.copy(vitals = it.vitals.copy(showThermalTile = next)) }
            }))
            add(SettingsRowSpec("tweak_vitals_tile_ram", SettingsRowBehavior.Toggle({ v.showRamTile }) { next ->
                onUpdateTweaks { it.copy(vitals = it.vitals.copy(showRamTile = next)) }
            }))
            add(SettingsRowSpec("tweak_vitals_tile_storage", SettingsRowBehavior.Toggle({ v.showStorageTile }) { next ->
                onUpdateTweaks { it.copy(vitals = it.vitals.copy(showStorageTile = next)) }
            }))
        }

        CompanionSettingsCategory.STUDIO -> Unit
    }

    if (category != CompanionSettingsCategory.STUDIO) {
        add(SettingsRowSpec("tweak_reset_${category.id}", SettingsRowBehavior.ActionGroup(subActionCount = 1)))
    }
}

private fun <T> cycleSpec(
    rowId: String,
    values: List<T>,
    current: () -> T,
    onSelect: (T) -> Unit
): SettingsRowSpec = SettingsRowSpec(
    id = rowId,
    behavior = SettingsRowBehavior.Cycle(
        optionCount = values.size,
        currentIndex = { values.indexOf(current()).coerceAtLeast(0) },
        onSelectIndex = { idx -> values.getOrNull(idx)?.let(onSelect) }
    )
)

/**
 * Shared deep per-widget tweak controls reused identically in BOTH:
 * 1) Settings -> Game Companion (categorized widget tabs)
 * 2) In-Companion slide-up Tweaks Sheet (on every active widget)
 */
@Composable
fun CompanionWidgetTweaksPanel(
    category: CompanionSettingsCategory,
    tweaks: CompanionTweaksConfig,
    accentColor: Color = SettingsAccent,
    onUpdateTweaks: ((CompanionTweaksConfig) -> CompanionTweaksConfig) -> Unit,
    onResetCategory: (CompanionSettingsCategory) -> Unit,
    onSetTextEditing: (Boolean) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val navigator = LocalSettingsNavigator.current

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("companion_tweaks_panel_${category.id}"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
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
                onSetTextEditing = onSetTextEditing,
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
                onSetTextEditing = onSetTextEditing,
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
            SettingsDivider()
            val resetRowId = "tweak_reset_${category.id}"
            OptionalSettingsRow(rowId = resetRowId) { isFocused, _ ->
                SideEffect {
                    navigator?.registerAction(resetRowId, 0) { onResetCategory(category) }
                }
                SettingsActionButton(
                    label = "Reset ${category.label} to Defaults",
                    icon = Icons.Default.RestartAlt,
                    style = SettingsActionButtonStyle.DANGER,
                    isSubFocused = isFocused,
                    onClick = {
                        navigator?.focusRowById(resetRowId)
                        onResetCategory(category)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("companion_reset_widget_tweaks_${category.id}")
                )
            }
        }
    }
}

@Composable
private fun OptionalSettingsRow(
    rowId: String?,
    onSetTextEditing: ((Boolean) -> Unit)? = null,
    content: @Composable (isFocused: Boolean, focusedSubIndex: Int) -> Unit
) {
    val navigator = LocalSettingsNavigator.current
    if (rowId != null && navigator != null) {
        SettingsRowContainer(
            rowId = rowId,
            onSetTextEditing = onSetTextEditing
        ) { isFocused, subIdx, _ ->
            content(isFocused, subIdx)
        }
    } else {
        content(false, -1)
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
        rowId = "tweak_deck_accent",
        onSelect = { onChange(deck.copy(accentChoice = it)) }
    )
    TweakChoiceRow(
        title = "Background Style",
        options = CompanionBackgroundStyle.entries.map { it to it.label },
        selected = deck.backgroundStyle,
        accentColor = accentColor,
        rowId = "tweak_deck_background",
        onSelect = { onChange(deck.copy(backgroundStyle = it)) }
    )
    TweakChoiceRow(
        title = "Card Density",
        options = CompanionDensity.entries.map { it to it.label },
        selected = deck.density,
        accentColor = accentColor,
        rowId = "tweak_deck_density",
        onSelect = { onChange(deck.copy(density = it)) }
    )
    TweakChoiceRow(
        title = "Home Boxart Style",
        options = CompanionBoxartStyle.entries.map { it to it.label },
        selected = deck.boxartStyle,
        accentColor = accentColor,
        rowId = "tweak_deck_boxart",
        onSelect = { onChange(deck.copy(boxartStyle = it)) }
    )
    TweakChoiceRow(
        title = "Session Goal Timer",
        options = SESSION_GOAL_OPTIONS,
        selected = deck.sessionGoalMinutes,
        accentColor = accentColor,
        rowId = "tweak_deck_session_goal",
        onSelect = { onChange(deck.copy(sessionGoalMinutes = it)) }
    )
    TweakChoiceRow(
        title = "Page Banner Duration",
        options = BANNER_DURATION_OPTIONS,
        selected = deck.bannerDurationSec,
        accentColor = accentColor,
        rowId = "tweak_deck_banner_duration",
        onSelect = { onChange(deck.copy(bannerDurationSec = it)) }
    )
    TweakChoiceRow(
        title = "Swipe Gesture Mode",
        options = CompanionSwipeMode.entries.map { it to it.label },
        selected = deck.swipeMode,
        accentColor = accentColor,
        rowId = "tweak_deck_swipe_mode",
        onSelect = { onChange(deck.copy(swipeMode = it)) }
    )
    TweakChoiceRow(
        title = "OLED Dim Sleep Style",
        options = CompanionOledDimStyle.entries.map { it to it.label },
        selected = deck.oledDimStyle,
        accentColor = accentColor,
        rowId = "tweak_deck_oled_dim_style",
        onSelect = { onChange(deck.copy(oledDimStyle = it)) }
    )
    TweakSwitchRow(
        title = "Swipe Haptics",
        subtitle = "Light tactile tick when switching Companion pages",
        checked = deck.swipeHapticsEnabled,
        accentColor = accentColor,
        rowId = "tweak_deck_swipe_haptics",
        onCheckedChange = { onChange(deck.copy(swipeHapticsEnabled = it)) }
    )
    SettingsDivider()
    TweakSectionHeader("Visible Home Stat Tiles")
    TweakSwitchRow("Session Clock Tile", "Live ticking timer for the current session", deck.showSessionClockTile, accentColor, rowId = "tweak_deck_tile_clock") {
        onChange(deck.copy(showSessionClockTile = it))
    }
    TweakSwitchRow("Lifetime Playtime Tile", "Cumulative time played for this game", deck.showPlaytimeTile, accentColor, rowId = "tweak_deck_tile_playtime") {
        onChange(deck.copy(showPlaytimeTile = it))
    }
    TweakSwitchRow("Trophies Tile", "RetroAchievements unlocked count", deck.showTrophiesTile, accentColor, rowId = "tweak_deck_tile_trophies") {
        onChange(deck.copy(showTrophiesTile = it))
    }
    TweakSwitchRow("Speedrun PB Tile", "Personal Best run time summary", deck.showPersonalBestTile, accentColor, rowId = "tweak_deck_tile_pb") {
        onChange(deck.copy(showPersonalBestTile = it))
    }
    TweakSwitchRow("Notes & Tasks Tile", "Quick count of note lines & checklist goals", deck.showNotesCountTile, accentColor, rowId = "tweak_deck_tile_notes") {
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
        rowId = "tweak_speedrun_simple_mode",
        onCheckedChange = { onChange(speedrun.copy(simpleMode = it)) }
    )
    TweakSwitchRow(
        title = "Show Centiseconds (.00)",
        subtitle = "Display hundredths of a second on timer & deltas",
        checked = speedrun.showCentiseconds,
        accentColor = accentColor,
        rowId = "tweak_speedrun_centiseconds",
        onCheckedChange = { onChange(speedrun.copy(showCentiseconds = it)) }
    )
    TweakSwitchRow(
        title = "Split & Lap Haptic Feedback",
        subtitle = "Crisp tactile confirmation on every split or lap",
        checked = speedrun.splitHaptics,
        accentColor = accentColor,
        rowId = "tweak_speedrun_haptics",
        onCheckedChange = { onChange(speedrun.copy(splitHaptics = it)) }
    )
    TweakChoiceRow(
        title = "Pro Timer Font Size",
        options = SpeedrunTimerFontSize.entries.map { it to it.label },
        selected = speedrun.timerFontSize,
        accentColor = accentColor,
        rowId = "tweak_speedrun_font_size",
        onSelect = { onChange(speedrun.copy(timerFontSize = it)) }
    )
    TweakChoiceRow(
        title = "Live Comparison Target",
        options = SpeedrunComparisonTarget.entries.map { it to it.label },
        selected = speedrun.comparisonTarget,
        accentColor = accentColor,
        rowId = "tweak_speedrun_comparison",
        onSelect = { onChange(speedrun.copy(comparisonTarget = it)) }
    )
    TweakChoiceRow(
        title = "Delta Color Palette",
        options = SpeedrunDeltaPalette.entries.map { it to it.label },
        selected = speedrun.deltaPalette,
        accentColor = accentColor,
        rowId = "tweak_speedrun_delta_palette",
        onSelect = { onChange(speedrun.copy(deltaPalette = it)) }
    )
    TweakSwitchRow(
        title = "Show Sum of Best & Possible Time Save",
        subtitle = "Display live SoB and active segment time-save footer",
        checked = speedrun.showSumOfBestFooter,
        accentColor = accentColor,
        rowId = "tweak_speedrun_sob_footer",
        onCheckedChange = { onChange(speedrun.copy(showSumOfBestFooter = it)) }
    )
    TweakSwitchRow(
        title = "Show Category & Attempt Counter",
        subtitle = "Display game category and attempt # in timer header",
        checked = speedrun.showAttemptsAndCategory,
        accentColor = accentColor,
        rowId = "tweak_speedrun_attempts",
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
        options = TROPHY_REFRESH_OPTIONS,
        selected = trophies.refreshIntervalSec,
        accentColor = accentColor,
        rowId = "tweak_trophies_refresh",
        onSelect = { onChange(trophies.copy(refreshIntervalSec = it)) }
    )
    TweakChoiceRow(
        title = "Trophy Sort Order",
        options = TrophySortOrder.entries.map { it to it.label },
        selected = trophies.sortOrder,
        accentColor = accentColor,
        rowId = "tweak_trophies_sort",
        onSelect = { onChange(trophies.copy(sortOrder = it)) }
    )
    TweakChoiceRow(
        title = "Mid-Game Unlock Alert",
        options = TrophyUnlockAlertStyle.entries.map { it to it.label },
        selected = trophies.unlockAlertStyle,
        accentColor = accentColor,
        rowId = "tweak_trophies_alert",
        onSelect = { onChange(trophies.copy(unlockAlertStyle = it)) }
    )
    TweakSwitchRow(
        title = "Spoiler-Blur Locked Descriptions",
        subtitle = "Hide locked trophy criteria until tapped to reveal",
        checked = trophies.spoilerBlurLocked,
        accentColor = accentColor,
        rowId = "tweak_trophies_spoiler_blur",
        onCheckedChange = { onChange(trophies.copy(spoilerBlurLocked = it)) }
    )
    TweakSwitchRow(
        title = "Compact Trophy Rows",
        subtitle = "Fit more achievements on screen at once",
        checked = trophies.compactCards,
        accentColor = accentColor,
        rowId = "tweak_trophies_compact",
        onCheckedChange = { onChange(trophies.copy(compactCards = it)) }
    )
    TweakSwitchRow(
        title = "Show Point Value Badges",
        subtitle = "Display RA points beside each trophy title",
        checked = trophies.showPointsBadges,
        accentColor = accentColor,
        rowId = "tweak_trophies_points",
        onCheckedChange = { onChange(trophies.copy(showPointsBadges = it)) }
    )
    TweakSwitchRow(
        title = "Show Completion Progress Bar",
        subtitle = "Display overall mastery progress above the list",
        checked = trophies.showProgressBar,
        accentColor = accentColor,
        rowId = "tweak_trophies_progress",
        onCheckedChange = { onChange(trophies.copy(showProgressBar = it)) }
    )
}

@Composable
private fun NotesTweaksControls(
    notes: NotesTweaks,
    accentColor: Color,
    onSetTextEditing: (Boolean) -> Unit,
    onChange: (NotesTweaks) -> Unit
) {
    TweakChoiceRow(
        title = "Editor Font Size",
        options = NotesFontSize.entries.map { it to it.label },
        selected = notes.fontSize,
        accentColor = accentColor,
        rowId = "tweak_notes_font_size",
        onSelect = { onChange(notes.copy(fontSize = it)) }
    )
    TweakSwitchRow(
        title = "Monospace Font",
        subtitle = "Great for password grids, maps, and stat tables",
        checked = notes.useMonospaceFont,
        accentColor = accentColor,
        rowId = "tweak_notes_monospace",
        onCheckedChange = { onChange(notes.copy(useMonospaceFont = it)) }
    )
    TweakChoiceRow(
        title = "Timestamp Button Format",
        options = NotesTimestampStyle.entries.map { it to it.label },
        selected = notes.timestampStyle,
        accentColor = accentColor,
        rowId = "tweak_notes_timestamp",
        onSelect = { onChange(notes.copy(timestampStyle = it)) }
    )
    TweakSwitchRow(
        title = "Checklist Progress Bar",
        subtitle = "Show completion progress above checklist items",
        checked = notes.showChecklistProgress,
        accentColor = accentColor,
        rowId = "tweak_notes_checklist_progress",
        onCheckedChange = { onChange(notes.copy(showChecklistProgress = it)) }
    )
    TweakSwitchRow(
        title = "Hide Completed Checklist Items",
        subtitle = "Focus only on remaining goals",
        checked = notes.hideCompletedChecklistItems,
        accentColor = accentColor,
        rowId = "tweak_notes_hide_completed",
        onCheckedChange = { onChange(notes.copy(hideCompletedChecklistItems = it)) }
    )
    SettingsDivider()
    EditableTagListEditor(
        title = "Custom Quick Note Tags",
        placeholder = "e.g. [Puzzle]",
        items = notes.customQuickTags,
        accentColor = accentColor,
        chipsRowId = "tweak_notes_tags_chips",
        addRowId = "tweak_notes_tags_add",
        onSetTextEditing = onSetTextEditing,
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
        options = QUICK_APPS_COLS_OPTIONS,
        selected = quickApps.gridColumns,
        accentColor = accentColor,
        rowId = "tweak_quickapps_cols",
        onSelect = { onChange(quickApps.copy(gridColumns = it)) }
    )
    TweakChoiceRow(
        title = "App Tile Style",
        options = QuickAppsTileStyle.entries.map { it to it.label },
        selected = quickApps.tileStyle,
        accentColor = accentColor,
        rowId = "tweak_quickapps_tile_style",
        onSelect = { onChange(quickApps.copy(tileStyle = it)) }
    )
    TweakSwitchRow(
        title = "Recent Launches Strip",
        subtitle = "Show your most recently opened 2nd-screen apps at top",
        checked = quickApps.showRecentStrip,
        accentColor = accentColor,
        rowId = "tweak_quickapps_recent_strip",
        onCheckedChange = { onChange(quickApps.copy(showRecentStrip = it)) }
    )
    SettingsDivider()
    TweakSectionHeader("Floating Return Pill")
    TweakChoiceRow(
        title = "Edge Position",
        options = ReturnPillSide.entries.map { it to it.label },
        selected = quickApps.returnPillSide,
        accentColor = accentColor,
        rowId = "tweak_quickapps_pill_side",
        onSelect = { onChange(quickApps.copy(returnPillSide = it)) }
    )
    TweakChoiceRow(
        title = "Pill Size",
        options = ReturnPillSize.entries.map { it to it.label },
        selected = quickApps.returnPillSize,
        accentColor = accentColor,
        rowId = "tweak_quickapps_pill_size",
        onSelect = { onChange(quickApps.copy(returnPillSize = it)) }
    )
    TweakSliderRow(
        title = "Pill Opacity",
        valueLabel = "${(quickApps.returnPillOpacity * 100f).roundToInt()}%",
        value = quickApps.returnPillOpacity,
        valueRange = 0.30f..1.0f,
        accentColor = accentColor,
        rowId = "tweak_quickapps_pill_opacity",
        onValueChange = { onChange(quickApps.copy(returnPillOpacity = it.coerceIn(0.30f, 1.0f))) }
    )
    TweakSwitchRow(
        title = "Auto-Fade Pill When Idle",
        subtitle = "Gently dims the floating edge pill when untouched",
        checked = quickApps.returnPillAutoFade,
        accentColor = accentColor,
        rowId = "tweak_quickapps_pill_autofade",
        onCheckedChange = { onChange(quickApps.copy(returnPillAutoFade = it)) }
    )
}

@Composable
private fun GuidesTweaksControls(
    guides: GuidesTweaks,
    accentColor: Color,
    onSetTextEditing: (Boolean) -> Unit,
    onChange: (GuidesTweaks) -> Unit
) {
    TweakChoiceRow(
        title = "Default Search Engine",
        options = WalkthroughSearchEngine.entries.map { it.id to it.shortLabel },
        selected = guides.defaultEngineId,
        accentColor = accentColor,
        rowId = "tweak_guides_engine",
        onSelect = { onChange(guides.copy(defaultEngineId = it)) }
    )
    TweakSwitchRow(
        title = "Auto-Append Console Name",
        subtitle = "Automatically add platform tag (e.g. SNES, GBA) to guide searches",
        checked = guides.autoAppendConsoleName,
        accentColor = accentColor,
        rowId = "tweak_guides_append_console",
        onCheckedChange = { onChange(guides.copy(autoAppendConsoleName = it)) }
    )
    TweakSwitchRow(
        title = "Save Recent Search History",
        subtitle = "Keep quick-tap chips of recent walkthrough queries",
        checked = guides.saveSearchHistory,
        accentColor = accentColor,
        rowId = "tweak_guides_save_history",
        onCheckedChange = { onChange(guides.copy(saveSearchHistory = it)) }
    )
    TweakSwitchRow(
        title = "Launch Guides on 2nd Screen",
        subtitle = "Open browser on secondary display with floating Return pill",
        checked = guides.openOnSecondScreen,
        accentColor = accentColor,
        rowId = "tweak_guides_second_screen",
        onCheckedChange = { onChange(guides.copy(openOnSecondScreen = it)) }
    )
    SettingsDivider()
    EditableTagListEditor(
        title = "Custom One-Tap Guide Chips",
        placeholder = "e.g. Shrine Locations",
        items = guides.customQuickChips,
        accentColor = accentColor,
        chipsRowId = "tweak_guides_chips",
        addRowId = "tweak_guides_chips_add",
        onSetTextEditing = onSetTextEditing,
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
        rowId = "tweak_vitals_fahrenheit",
        onCheckedChange = { onChange(vitals.copy(useFahrenheit = it)) }
    )
    TweakChoiceRow(
        title = "Telemetry Poll Interval",
        options = VITALS_POLL_OPTIONS,
        selected = vitals.pollIntervalSec,
        accentColor = accentColor,
        rowId = "tweak_vitals_poll",
        onSelect = { onChange(vitals.copy(pollIntervalSec = it)) }
    )
    TweakSwitchRow(
        title = "Live Rolling Sparkline Charts",
        subtitle = "Plot recent temperature & RAM usage trends in real time",
        checked = vitals.showSparklines,
        accentColor = accentColor,
        rowId = "tweak_vitals_sparklines",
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
        rowId = "tweak_vitals_thermal_warn",
        onValueChange = { onChange(vitals.copy(thermalWarningCelsius = it.roundToInt().coerceIn(35, 50))) }
    )
    TweakSliderRow(
        title = "Low Battery Warning Threshold",
        valueLabel = "${vitals.lowBatteryWarningPercent}%",
        value = vitals.lowBatteryWarningPercent.toFloat(),
        valueRange = 10f..35f,
        accentColor = accentColor,
        rowId = "tweak_vitals_battery_warn",
        onValueChange = { onChange(vitals.copy(lowBatteryWarningPercent = it.roundToInt().coerceIn(10, 35))) }
    )
    SettingsDivider()
    TweakSectionHeader("Visible Vitals Tiles")
    TweakSwitchRow("Session Clock", "Current gameplay session duration", vitals.showSessionTile, accentColor, rowId = "tweak_vitals_tile_session") {
        onChange(vitals.copy(showSessionTile = it))
    }
    TweakSwitchRow("Total Playtime", "Lifetime recorded hours for this game", vitals.showPlaytimeTile, accentColor, rowId = "tweak_vitals_tile_playtime") {
        onChange(vitals.copy(showPlaytimeTile = it))
    }
    TweakSwitchRow("Battery Level", "Current charge percentage & charging state", vitals.showBatteryTile, accentColor, rowId = "tweak_vitals_tile_battery") {
        onChange(vitals.copy(showBatteryTile = it))
    }
    TweakSwitchRow("Battery Temperature", "Thermal reading with warning alert", vitals.showThermalTile, accentColor, rowId = "tweak_vitals_tile_thermal") {
        onChange(vitals.copy(showThermalTile = it))
    }
    TweakSwitchRow("Memory (RAM)", "Live device RAM used vs total", vitals.showRamTile, accentColor, rowId = "tweak_vitals_tile_ram") {
        onChange(vitals.copy(showRamTile = it))
    }
    TweakSwitchRow("Storage Free", "Available storage on your ROMs drive", vitals.showStorageTile, accentColor, rowId = "tweak_vitals_tile_storage") {
        onChange(vitals.copy(showStorageTile = it))
    }
}

// ── Clean Reusable Tweak Atoms ──

@Composable
internal fun TweakSectionHeader(text: String) {
    SettingsSubsectionHeader(text = text)
}

@Composable
internal fun <T> TweakChoiceRow(
    title: String,
    options: List<Pair<T, String>>,
    selected: T,
    accentColor: Color,
    rowId: String? = null,
    onSelect: (T) -> Unit
) {
    val navigator = LocalSettingsNavigator.current
    OptionalSettingsRow(rowId = rowId) { isFocused, _ ->
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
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
                    SettingsOptionPill(
                        label = label,
                        selected = isSelected,
                        isSubFocused = isFocused && isSelected,
                        accentColor = accentColor,
                        onClick = {
                            if (rowId != null) navigator?.focusRowById(rowId)
                            onSelect(value)
                        }
                    )
                }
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
    rowId: String? = null,
    onCheckedChange: (Boolean) -> Unit
) {
    val navigator = LocalSettingsNavigator.current
    OptionalSettingsRow(rowId = rowId) { _, _ ->
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(role = Role.Switch) {
                    if (rowId != null) navigator?.focusRowById(rowId)
                    onCheckedChange(!checked)
                },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            SettingsToggleSwitch(
                checked = checked,
                onCheckedChange = { next ->
                    if (rowId != null) navigator?.focusRowById(rowId)
                    onCheckedChange(next)
                },
                accentColor = accentColor,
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
    rowId: String? = null,
    onValueChange: (Float) -> Unit
) {
    val navigator = LocalSettingsNavigator.current
    OptionalSettingsRow(rowId = rowId) { _, _ ->
        Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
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
                onValueChange = { next ->
                    if (rowId != null) navigator?.focusRowById(rowId)
                    onValueChange(next)
                },
                valueRange = valueRange,
                colors = SliderDefaults.colors(
                    thumbColor = accentColor,
                    activeTrackColor = accentColor,
                    inactiveTrackColor = HairlineBorder
                ),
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
    chipsRowId: String,
    addRowId: String,
    onSetTextEditing: (Boolean) -> Unit,
    onItemsChanged: (List<String>) -> Unit
) {
    val navigator = LocalSettingsNavigator.current
    val keyboardController = LocalSoftwareKeyboardController.current
    var draft by remember { mutableStateOf("") }

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
            color = TextPrimary,
            modifier = Modifier.padding(horizontal = 8.dp)
        )
        if (items.isNotEmpty()) {
            OptionalSettingsRow(rowId = chipsRowId) { isFocused, subIdx ->
                SideEffect {
                    items.forEachIndexed { idx, item ->
                        navigator?.registerAction(chipsRowId, idx) {
                            if (items.size > 1) onItemsChanged(items - item)
                        }
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items.forEachIndexed { idx, item ->
                        val isSubFocused = isFocused && subIdx == idx
                        Surface(
                            onClick = {
                                navigator?.focusRowById(chipsRowId)
                                if (items.size > 1) onItemsChanged(items - item)
                            },
                            shape = RoundedCornerShape(10.dp),
                            color = if (isSubFocused) accentColor.copy(alpha = 0.18f) else SlateElevated.copy(alpha = 0.72f),
                            border = BorderStroke(
                                width = if (isSubFocused) 2.dp else 1.dp,
                                color = if (isSubFocused) accentColor else HairlineBorder
                            ),
                            modifier = Modifier.heightIn(min = 36.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(item, style = MaterialTheme.typography.labelMedium, color = TextPrimary)
                                Icon(Icons.Default.Close, contentDescription = "Remove $item", tint = TextMuted, modifier = Modifier.size(14.dp))
                            }
                        }
                    }
                }
            }
        }

        val addItemAction = {
            val clean = draft.trim()
            if (clean.isNotBlank() && clean !in items) {
                onItemsChanged(items + clean)
                draft = ""
            }
        }

        if (navigator != null) {
            SettingsRowContainer(rowId = addRowId) { isFocused, subIdx, focusRequester ->
                SideEffect {
                    navigator.registerAction(addRowId, 0) {
                        onSetTextEditing(true)
                        runCatching { focusRequester.requestFocus() }
                        keyboardController?.show()
                    }
                    navigator.registerAction(addRowId, 1) {
                        addItemAction()
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = draft,
                        onValueChange = { draft = it },
                        placeholder = { Text(placeholder) },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .settingsNavigableTextField(addRowId, navigator, focusRequester, onSetTextEditing)
                    )
                    SettingsActionButton(
                        label = "Add",
                        icon = Icons.Default.Add,
                        style = SettingsActionButtonStyle.PRIMARY,
                        enabled = draft.isNotBlank(),
                        isSubFocused = isFocused && subIdx == 1,
                        accentColor = accentColor,
                        onClick = {
                            navigator.focusRowById(addRowId)
                            addItemAction()
                        }
                    )
                }
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = draft,
                    onValueChange = { draft = it },
                    placeholder = { Text(placeholder) },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                SettingsActionButton(
                    label = "Add",
                    icon = Icons.Default.Add,
                    style = SettingsActionButtonStyle.PRIMARY,
                    enabled = draft.isNotBlank(),
                    accentColor = accentColor,
                    onClick = addItemAction
                )
            }
        }
    }
}
