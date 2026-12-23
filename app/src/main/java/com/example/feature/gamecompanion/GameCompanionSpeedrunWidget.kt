package com.example.feature.gamecompanion

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.KoreAlertDialog
import com.example.ui.dualscreen.CompanionGlassCard
import com.example.ui.dualscreen.CompanionGlassTokens
import com.example.ui.dualscreen.CompanionIconPillButton
import com.example.ui.dualscreen.CompanionSegmentedBar
import com.example.ui.dualscreen.CompanionSlimPill
import com.example.ui.theme.AlertCrimson
import com.example.ui.theme.CloudEmerald
import com.example.ui.theme.HardcoreGold
import com.example.ui.theme.HardcoreGoldContainer
import com.example.ui.theme.KoreCyan
import com.example.ui.theme.ObsidianDeck
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.util.HapticHelper

/**
 * Modern Pro Telemetry Dual-Mode Speedrun Timer & Splits widget:
 * - Slim 32.dp mode bar (`Pro | Simple`, hotkeys, Splits editor, Tweaks)
 * - Frosted Obsidian stopwatch header with tabular numerals & glowing delta pill
 * - Compact single-line split rows with 3.dp color-coded left accent bars
 * - Slim 36.dp utility strip & tactile gradient primary Split button
 */
@Composable
fun CompanionSpeedrunWidget(
    gameId: String,
    gameTitle: String,
    profile: GameCompanionProfile,
    liveState: SpeedrunLiveState,
    tweaks: SpeedrunTweaks,
    shortcutsConfig: SpeedrunShortcutsConfig,
    isExternalKeyboardConnected: Boolean,
    pendingImportPreview: SpeedrunImportPreview?,
    accentColor: Color = KoreCyan,
    onToggleSimpleMode: (Boolean) -> Unit,
    onToggleHotkeysEnabled: (Boolean) -> Unit,
    onStartRun: () -> Unit,
    onPauseRun: () -> Unit,
    onSplit: () -> SpeedrunRecordedSplit?,
    onSkipSegment: () -> Unit,
    onUndoSplit: () -> Unit,
    onRequestReset: () -> Unit,
    onConfirmReset: () -> Unit,
    onDismissReset: () -> Unit,
    onConfirmSavePb: () -> Unit,
    onDeclineSavePb: () -> Unit,
    onDismissAutoSavedPb: () -> Unit,
    onPromoteSimpleLaps: () -> Unit,
    onUpdateMetadata: (String, String, Long) -> Unit,
    onAddSplit: (String) -> Unit,
    onUpdateSplitDetails: (String, String, Long?, Long?) -> Unit,
    onDeleteSplit: (String) -> Unit,
    onMoveSplit: (Int, Int) -> Unit,
    onRequestImportFile: () -> Unit,
    onApplyImportPreview: () -> Unit,
    onDismissImportPreview: () -> Unit,
    onRequestExportFormat: (SpeedrunExportFormat) -> Unit,
    onDispatchKeyEvent: (keyCode: Int, action: Int, repeatCount: Int) -> Boolean,
    onOpenTweaks: () -> Unit,
    onRequestImeFocus: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val effectiveSplits = remember(profile.speedrunSplits) {
        profile.speedrunSplits.ifEmpty { CompanionProfileRules.defaultStarterSpeedrunSplits() }
    }
    val isActiveForThisGame = liveState.gameId == gameId
    val status = if (isActiveForThisGame) liveState.status else SpeedrunRunStatus.IDLE
    val elapsedMs = if (isActiveForThisGame) liveState.elapsedMs else profile.speedrunOffsetMs.takeIf { !tweaks.simpleMode } ?: 0L
    val currentSplitIndex = if (isActiveForThisGame) liveState.currentSplitIndex else 0
    val recordedById = remember(isActiveForThisGame, liveState.recordedSplits) {
        if (isActiveForThisGame) liveState.recordedSplits.associateBy { it.splitId } else emptyMap()
    }
    val splitBadge = remember(shortcutsConfig, isExternalKeyboardConnected) {
        shortcutsConfig.activeSplitBadge(isExternalKeyboardConnected)
    }

    var isEditingSplits by remember(gameId) { mutableStateOf(false) }

    val aheadColor = if (tweaks.deltaPalette == SpeedrunDeltaPalette.HIGH_CONTRAST) KoreCyan else CloudEmerald
    val behindColor = if (tweaks.deltaPalette == SpeedrunDeltaPalette.HIGH_CONTRAST) Color(0xFFFF9F1C) else AlertCrimson

    Column(
        modifier = modifier
            .fillMaxSize()
            .onPreviewKeyEvent { ev ->
                val native = ev.nativeKeyEvent
                onDispatchKeyEvent(native.keyCode, native.action, native.repeatCount)
            }
            .padding(horizontal = 10.dp, vertical = 6.dp)
            .testTag("companion_widget_speedrun"),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        // Slim 32.dp Top Mode & Action Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(32.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            CompanionSegmentedBar(
                items = listOf(false, true),
                selectedItem = tweaks.simpleMode,
                labelFor = { if (it) "Simple" else "Pro" },
                onSelect = { simple ->
                    if (simple != tweaks.simpleMode) {
                        isEditingSplits = false
                        onToggleSimpleMode(simple)
                    }
                },
                accentColor = accentColor,
                height = 32.dp,
                modifier = Modifier
                    .width(126.dp)
                    .testTag("speedrun_mode_toggle_chip")
            )

            CompanionSlimPill(
                label = when {
                    !shortcutsConfig.hotkeysEnabled -> "Off"
                    isExternalKeyboardConnected -> "KB"
                    else -> "Keys"
                },
                icon = Icons.Default.Keyboard,
                selected = shortcutsConfig.hotkeysEnabled,
                accentColor = if (shortcutsConfig.hotkeysEnabled && isExternalKeyboardConnected) CloudEmerald else accentColor,
                height = 30.dp,
                onClick = { onToggleHotkeysEnabled(!shortcutsConfig.hotkeysEnabled) },
                modifier = Modifier.testTag("speedrun_hotkeys_toggle_chip")
            )

            Spacer(modifier = Modifier.weight(1f))

            if (!tweaks.simpleMode) {
                CompanionSlimPill(
                    label = if (isEditingSplits) "Done" else "Splits",
                    icon = Icons.Default.Edit,
                    selected = isEditingSplits,
                    accentColor = accentColor,
                    height = 30.dp,
                    onClick = {
                        isEditingSplits = !isEditingSplits
                        if (!isEditingSplits) onRequestImeFocus(false)
                    },
                    modifier = Modifier.testTag("speedrun_edit_splits_button")
                )
            }

            CompanionIconPillButton(
                icon = Icons.Default.Tune,
                contentDescription = "Speedrun widget tweaks",
                tint = TextSecondary,
                accentColor = accentColor,
                size = 30.dp,
                iconSize = 16.dp,
                onClick = onOpenTweaks,
                modifier = Modifier.testTag("speedrun_tweaks_button")
            )
        }

        if (tweaks.simpleMode) {
            SimpleCasualSplitterBody(
                status = status,
                elapsedMs = elapsedMs,
                laps = if (isActiveForThisGame) liveState.simpleLaps else emptyList(),
                showCentiseconds = tweaks.showCentiseconds,
                accentColor = accentColor,
                splitBadge = splitBadge,
                onStartOrResume = {
                    if (tweaks.splitHaptics) HapticHelper.performConfirmClick(context, enabled = true)
                    onStartRun()
                },
                onRecordLap = {
                    if (tweaks.splitHaptics) HapticHelper.performConfirmClick(context, enabled = true)
                    onSplit()
                },
                onPause = onPauseRun,
                onReset = onRequestReset,
                onSaveLapsAsSplits = onPromoteSimpleLaps,
                modifier = Modifier.weight(1f)
            )
        } else if (isEditingSplits) {
            SpeedrunSplitEditorPanel(
                gameId = gameId,
                fallbackGameName = gameTitle,
                profile = profile,
                splits = effectiveSplits,
                showCentiseconds = tweaks.showCentiseconds,
                accentColor = accentColor,
                onUpdateMetadata = onUpdateMetadata,
                onAddSplit = onAddSplit,
                onUpdateSplitDetails = onUpdateSplitDetails,
                onDeleteSplit = onDeleteSplit,
                onMoveSplit = onMoveSplit,
                onRequestImportFile = onRequestImportFile,
                onRequestExportFormat = onRequestExportFormat,
                onRequestImeFocus = onRequestImeFocus,
                modifier = Modifier.weight(1f)
            )
        } else {
            ProLiveSplitBody(
                gameTitle = profile.speedrunGameName.ifBlank { gameTitle },
                profile = profile,
                splits = effectiveSplits,
                liveState = liveState,
                isActiveForThisGame = isActiveForThisGame,
                status = status,
                elapsedMs = elapsedMs,
                currentSplitIndex = currentSplitIndex,
                recordedById = recordedById,
                tweaks = tweaks,
                accentColor = accentColor,
                aheadColor = aheadColor,
                behindColor = behindColor,
                splitBadge = splitBadge,
                onStartRun = onStartRun,
                onPauseRun = onPauseRun,
                onSplit = onSplit,
                onSkipSegment = onSkipSegment,
                onUndoSplit = onUndoSplit,
                onRequestReset = onRequestReset,
                onConfirmSavePb = onConfirmSavePb,
                onDeclineSavePb = onDeclineSavePb,
                onDismissAutoSavedPb = onDismissAutoSavedPb,
                modifier = Modifier.weight(1f)
            )
        }
    }

    if (isActiveForThisGame && liveState.showResetConfirmDialog) {
        KoreAlertDialog(
            onDismissRequest = onDismissReset,
            title = { Text("Reset Timer?") },
            text = { Text("A run is currently in progress. Resetting will discard your current timer and splits.") },
            dismissButton = {
                TextButton(onClick = onDismissReset, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text("Cancel")
                }
            },
            confirmButton = {
                Button(
                    onClick = onConfirmReset,
                    colors = ButtonDefaults.buttonColors(containerColor = AlertCrimson),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("speedrun_confirm_reset_button")
                ) {
                    Text("Reset Run", color = Color.White)
                }
            }
        )
    }

    if (pendingImportPreview != null) {
        SpeedrunImportPreviewDialog(
            preview = pendingImportPreview,
            showCentiseconds = tweaks.showCentiseconds,
            onApply = onApplyImportPreview,
            onDismiss = onDismissImportPreview
        )
    }
}

@Composable
private fun SimpleCasualSplitterBody(
    status: SpeedrunRunStatus,
    elapsedMs: Long,
    laps: List<SimpleTimerLap>,
    showCentiseconds: Boolean,
    accentColor: Color,
    splitBadge: String?,
    onStartOrResume: () -> Unit,
    onRecordLap: () -> Unit,
    onPause: () -> Unit,
    onReset: () -> Unit,
    onSaveLapsAsSplits: () -> Unit,
    modifier: Modifier = Modifier
) {
    val fastestLapNumber = remember(laps) { SpeedrunEngine.fastestSimpleLapNumber(laps) }
    val isRunning = status == SpeedrunRunStatus.RUNNING
    val padBrush = if (isRunning) {
        Brush.horizontalGradient(listOf(accentColor.copy(alpha = 0.85f), accentColor))
    } else {
        Brush.horizontalGradient(listOf(CloudEmerald.copy(alpha = 0.85f), CloudEmerald))
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .testTag("speedrun_simple_mode_root"),
        verticalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        // Upper half: Frosted timer + slim controls + compact laps
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            CompanionGlassCard(
                accentColor = if (isRunning) accentColor else Color.White.copy(alpha = 0.25f),
                borderAccentAlpha = if (isRunning) 0.55f else 0.14f,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = CompanionProfileRules.formatSpeedrunTime(elapsedMs.coerceAtLeast(0L), showCentiseconds),
                    style = MaterialTheme.typography.displaySmall.copy(
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Black,
                        fontSize = 38.sp,
                        fontFeatureSettings = "tnum"
                    ),
                    color = when (status) {
                        SpeedrunRunStatus.RUNNING -> accentColor
                        SpeedrunRunStatus.PAUSED -> Color(0xFFFFB020)
                        else -> TextPrimary
                    },
                    maxLines = 1,
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .testTag("speedrun_stopwatch_text")
                )

                Row(
                    modifier = Modifier.align(Alignment.CenterHorizontally),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CompanionSlimPill(
                        label = if (isRunning) "Pause" else "Resume",
                        icon = if (isRunning) Icons.Default.Pause else Icons.Default.PlayArrow,
                        enabled = status == SpeedrunRunStatus.RUNNING || status == SpeedrunRunStatus.PAUSED,
                        accentColor = accentColor,
                        height = 32.dp,
                        onClick = { if (isRunning) onPause() else onStartOrResume() },
                        modifier = Modifier.testTag("speedrun_pause_button")
                    )
                    CompanionSlimPill(
                        label = "Reset",
                        icon = Icons.Default.RestartAlt,
                        enabled = status != SpeedrunRunStatus.IDLE,
                        accentColor = AlertCrimson,
                        height = 32.dp,
                        onClick = onReset,
                        modifier = Modifier.testTag("speedrun_reset_button")
                    )
                    if (status == SpeedrunRunStatus.PAUSED && laps.isNotEmpty()) {
                        CompanionSlimPill(
                            label = "Save Laps as Splits",
                            containerColor = HardcoreGold,
                            contentColor = ObsidianDeck,
                            accentColor = HardcoreGold,
                            height = 32.dp,
                            onClick = onSaveLapsAsSplits,
                            modifier = Modifier.testTag("speedrun_save_laps_as_splits_button")
                        )
                    }
                }
            }

            if (laps.isEmpty()) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Tap the pad below to start & record laps",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextMuted
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .testTag("speedrun_simple_laps_list"),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    items(items = laps.asReversed(), key = { it.lapNumber }) { lap ->
                        val isFastest = laps.size >= 2 && lap.lapNumber == fastestLapNumber
                        val barColor = if (isFastest) HardcoreGold else accentColor.copy(alpha = 0.65f)
                        Surface(
                            shape = RoundedCornerShape(9.dp),
                            color = if (isFastest) HardcoreGoldContainer.copy(alpha = 0.50f) else CompanionGlassTokens.PanelTop.copy(alpha = 0.78f),
                            border = BorderStroke(1.dp, if (isFastest) HardcoreGold.copy(alpha = 0.7f) else Color.White.copy(alpha = 0.08f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("speedrun_simple_lap_${lap.lapNumber}")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(32.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .width(3.dp)
                                        .fillMaxHeight()
                                        .background(barColor)
                                )
                                Row(
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(horizontal = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = "Lap ${lap.lapNumber}",
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                            color = TextPrimary
                                        )
                                        if (isFastest) {
                                            Text(
                                                text = "★ BEST",
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.ExtraBold
                                                ),
                                                color = HardcoreGold
                                            )
                                        }
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        Text(
                                            text = "+${CompanionProfileRules.formatSpeedrunTime(lap.lapDurationMs, showCentiseconds)}",
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                fontFamily = FontFamily.Monospace,
                                                fontWeight = FontWeight.Bold,
                                                fontFeatureSettings = "tnum"
                                            ),
                                            color = if (isFastest) HardcoreGold else accentColor
                                        )
                                        Text(
                                            text = CompanionProfileRules.formatSpeedrunTime(lap.cumulativeMs, showCentiseconds),
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                fontFamily = FontFamily.Monospace,
                                                fontFeatureSettings = "tnum"
                                            ),
                                            color = TextSecondary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Tactile Gradient Lower-Half Split Pad (big thumb-friendly target!)
        val padShape = RoundedCornerShape(18.dp)
        Surface(
            shape = padShape,
            color = Color.Transparent,
            border = BorderStroke(1.5.dp, Color.White.copy(alpha = 0.28f)),
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .heightIn(min = 110.dp)
                .clip(padShape)
                .background(padBrush, padShape)
                .clickable { if (isRunning) onRecordLap() else onStartOrResume() }
                .testTag("speedrun_simple_big_split_pad")
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(14.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = if (isRunning) Icons.Default.Flag else Icons.Default.PlayArrow,
                        contentDescription = if (isRunning) "Split lap" else "Start timer",
                        tint = ObsidianDeck,
                        modifier = Modifier.size(32.dp)
                    )
                    Text(
                        text = when {
                            isRunning -> "TAP TO SPLIT • LAP ${laps.size + 1}"
                            status == SpeedrunRunStatus.PAUSED -> "RESUME & SPLIT"
                            else -> "START TIMER"
                        },
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Black),
                        color = ObsidianDeck
                    )
                    if (splitBadge != null) {
                        Surface(
                            shape = CircleShape,
                            color = ObsidianDeck.copy(alpha = 0.20f)
                        ) {
                            Text(
                                text = "Shortcut: $splitBadge",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = ObsidianDeck,
                                modifier = Modifier
                                    .padding(horizontal = 9.dp, vertical = 2.dp)
                                    .testTag("speedrun_split_shortcut_badge")
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ProLiveSplitBody(
    gameTitle: String,
    profile: GameCompanionProfile,
    splits: List<SpeedrunSplit>,
    liveState: SpeedrunLiveState,
    isActiveForThisGame: Boolean,
    status: SpeedrunRunStatus,
    elapsedMs: Long,
    currentSplitIndex: Int,
    recordedById: Map<String, SpeedrunRecordedSplit>,
    tweaks: SpeedrunTweaks,
    accentColor: Color,
    aheadColor: Color,
    behindColor: Color,
    splitBadge: String?,
    onStartRun: () -> Unit,
    onPauseRun: () -> Unit,
    onSplit: () -> SpeedrunRecordedSplit?,
    onSkipSegment: () -> Unit,
    onUndoSplit: () -> Unit,
    onRequestReset: () -> Unit,
    onConfirmSavePb: () -> Unit,
    onDeclineSavePb: () -> Unit,
    onDismissAutoSavedPb: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val compareBestSegs = tweaks.comparisonTarget == SpeedrunComparisonTarget.BEST_SEGMENTS
    val liveDelta = remember(splits, liveState, isActiveForThisGame, compareBestSegs) {
        if (isActiveForThisGame) {
            SpeedrunEngine.computeLiveDelta(splits, liveState, compareAgainstBestSegments = compareBestSegs)
        } else null
    }
    val runData = remember(profile, gameTitle, splits) {
        profile.toSpeedrunRunData(gameTitle).copy(segments = splits)
    }
    val possibleTimeSaveMs = remember(splits, currentSplitIndex, status) {
        if (status == SpeedrunRunStatus.RUNNING || status == SpeedrunRunStatus.PAUSED) {
            SpeedrunEngine.computePossibleTimeSaveMs(splits, currentSplitIndex)
        } else null
    }

    Column(
        modifier = modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        // Frosted Dark-Glass Stopwatch Header
        CompanionGlassCard(
            accentColor = when (status) {
                SpeedrunRunStatus.RUNNING -> accentColor
                SpeedrunRunStatus.FINISHED -> HardcoreGold
                else -> Color.White.copy(alpha = 0.25f)
            },
            borderAccentAlpha = when (status) {
                SpeedrunRunStatus.RUNNING -> 0.50f
                SpeedrunRunStatus.FINISHED -> 0.58f
                else -> 0.14f
            },
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 7.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            if (tweaks.showAttemptsAndCategory) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "$gameTitle • ${profile.speedrunCategoryName.ifBlank { "Any%" }}",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = "Att #${profile.speedrunAttempts}",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 11.5.sp,
                            fontFamily = FontFamily.Monospace,
                            fontFeatureSettings = "tnum"
                        ),
                        color = TextMuted
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = SpeedrunEngine.formatSignedStopwatch(elapsedMs, tweaks.showCentiseconds),
                    style = MaterialTheme.typography.headlineLarge.copy(
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = tweaks.timerFontSize.spSize.sp,
                        fontFeatureSettings = "tnum"
                    ),
                    color = when {
                        elapsedMs < 0L -> Color(0xFFFFB020)
                        status == SpeedrunRunStatus.RUNNING -> accentColor
                        status == SpeedrunRunStatus.PAUSED -> Color(0xFFFFB020)
                        status == SpeedrunRunStatus.FINISHED -> HardcoreGold
                        else -> TextPrimary
                    },
                    maxLines = 1,
                    modifier = Modifier.testTag("speedrun_stopwatch_text")
                )

                if (liveDelta != null) {
                    val pillColor = when {
                        liveDelta.isGoldPace -> HardcoreGold
                        liveDelta.isAhead -> aheadColor
                        else -> behindColor
                    }
                    Surface(
                        shape = CircleShape,
                        color = pillColor.copy(alpha = 0.20f),
                        border = BorderStroke(1.2.dp, pillColor),
                        modifier = Modifier.testTag("speedrun_live_delta_pill")
                    ) {
                        Text(
                            text = CompanionProfileRules.formatSplitDelta(liveDelta.deltaMs, tweaks.showCentiseconds),
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.ExtraBold,
                                fontFeatureSettings = "tnum"
                            ),
                            color = pillColor,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "PB ${profile.speedrunPbMs?.let { CompanionProfileRules.formatSpeedrunTime(it, tweaks.showCentiseconds) } ?: "--:--"}",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                        fontFeatureSettings = "tnum"
                    ),
                    color = HardcoreGold
                )
                if (tweaks.showSumOfBestFooter) {
                    val sob = runData.sumOfBestMs?.let { CompanionProfileRules.formatSpeedrunTime(it, tweaks.showCentiseconds) }
                    val pts = possibleTimeSaveMs?.let { CompanionProfileRules.formatSpeedrunTime(it, tweaks.showCentiseconds) }
                    val footer = buildList {
                        if (sob != null) add("SoB $sob")
                        if (pts != null) add("Save $pts")
                    }.joinToString(" • ")
                    if (footer.isNotBlank()) {
                        Text(
                            text = footer,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 11.5.sp,
                                fontFamily = FontFamily.Monospace,
                                fontFeatureSettings = "tnum"
                            ),
                            color = TextSecondary,
                            modifier = Modifier.testTag("speedrun_sob_footer")
                        )
                    }
                }
            }
        }

        // Auto-saved New PB celebration banner
        val autoSaved = if (isActiveForThisGame) liveState.lastAutoSavedPb else null
        if (autoSaved != null) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = HardcoreGoldContainer.copy(alpha = 0.85f),
                border = BorderStroke(1.dp, HardcoreGold),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("speedrun_autosaved_pb_banner")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.EmojiEvents, contentDescription = "New PB Saved", tint = HardcoreGold, modifier = Modifier.size(17.dp))
                        val detail = autoSaved.improvedByMs?.let {
                            "New PB! −${CompanionProfileRules.formatSpeedrunTime(it, tweaks.showCentiseconds)}"
                        } ?: "First PB: ${CompanionProfileRules.formatSpeedrunTime(autoSaved.finalTimeMs, tweaks.showCentiseconds)}"
                        Text(detail, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = HardcoreGold, maxLines = 1)
                    }
                    CompanionSlimPill(
                        label = "Nice!",
                        accentColor = HardcoreGold,
                        height = 26.dp,
                        onClick = onDismissAutoSavedPb
                    )
                }
            }
        }

        // Ask before overwriting PB when slower
        val pendingPb = if (isActiveForThisGame) liveState.pendingPbSave else null
        if (pendingPb != null) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = CompanionGlassTokens.PanelTop.copy(alpha = 0.92f),
                border = BorderStroke(1.dp, HardcoreGold),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("speedrun_save_pb_prompt")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Slower than PB (${CompanionProfileRules.formatSpeedrunTime(pendingPb.finalTimeMs, tweaks.showCentiseconds)})",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = HardcoreGold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        CompanionSlimPill(
                            label = "Keep PB",
                            accentColor = TextSecondary,
                            height = 26.dp,
                            onClick = onDeclineSavePb,
                            modifier = Modifier.testTag("speedrun_keep_old_pb_button")
                        )
                        CompanionSlimPill(
                            label = "Overwrite",
                            containerColor = HardcoreGold,
                            contentColor = ObsidianDeck,
                            accentColor = HardcoreGold,
                            height = 26.dp,
                            onClick = onConfirmSavePb,
                            modifier = Modifier.testTag("speedrun_save_pb_button")
                        )
                    }
                }
            }
        }

        // Compact single-line split rows with 3.dp color-coded left accent bars
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .testTag("speedrun_splits_list"),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            itemsIndexed(items = splits, key = { _, split -> split.id }) { index, split ->
                val recorded = recordedById[split.id]
                val isCurrentSplit = (status == SpeedrunRunStatus.RUNNING || status == SpeedrunRunStatus.PAUSED) &&
                    index == currentSplitIndex
                val isGold = recorded?.isGoldSegment == true
                val isSkipped = recorded?.isSkipped == true
                val rowDelta = if (isCurrentSplit) liveDelta?.deltaMs else recorded?.deltaVsPbMs

                val leftBarColor = when {
                    isGold -> HardcoreGold
                    isCurrentSplit -> accentColor
                    isSkipped -> TextMuted.copy(alpha = 0.45f)
                    rowDelta != null && rowDelta <= 0L -> aheadColor
                    rowDelta != null -> behindColor
                    else -> Color.White.copy(alpha = 0.14f)
                }
                val rowBg = when {
                    isGold -> HardcoreGoldContainer.copy(alpha = 0.52f)
                    isCurrentSplit -> CompanionGlassTokens.PanelTop.copy(alpha = 0.94f)
                    else -> CompanionGlassTokens.PanelBottom.copy(alpha = 0.78f)
                }
                val borderColor = when {
                    isGold -> HardcoreGold.copy(alpha = 0.75f)
                    isCurrentSplit -> accentColor.copy(alpha = 0.75f)
                    else -> Color.White.copy(alpha = 0.07f)
                }

                Surface(
                    shape = RoundedCornerShape(9.dp),
                    color = rowBg,
                    border = BorderStroke(1.dp, borderColor),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("speedrun_split_row_$index")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(34.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .width(3.dp)
                                .fillMaxHeight()
                                .background(leftBarColor)
                        )
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .padding(horizontal = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = split.name,
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontSize = 12.sp,
                                    fontWeight = if (isCurrentSplit) FontWeight.Bold else FontWeight.Medium
                                ),
                                color = if (isCurrentSplit) Color.White else TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            if (isGold) {
                                Text(
                                    text = "★ GOLD",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp, fontWeight = FontWeight.ExtraBold),
                                    color = HardcoreGold
                                )
                            } else if (isSkipped) {
                                Text(
                                    text = "SKIP",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp, fontWeight = FontWeight.Bold),
                                    color = TextMuted
                                )
                            }
                            if (rowDelta != null) {
                                val deltaColor = when {
                                    isGold || (isCurrentSplit && liveDelta?.isGoldPace == true) -> HardcoreGold
                                    rowDelta <= 0L -> aheadColor
                                    else -> behindColor
                                }
                                Text(
                                    text = CompanionProfileRules.formatSplitDelta(rowDelta, tweaks.showCentiseconds),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 11.sp,
                                        fontFamily = FontFamily.Monospace,
                                        fontWeight = FontWeight.Bold,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    color = deltaColor,
                                    maxLines = 1
                                )
                            }
                            val displayTime = when {
                                isSkipped -> null
                                recorded?.cumulativeMs != null -> recorded.cumulativeMs
                                else -> split.pbSplitTimeMs
                            }
                            Text(
                                text = when {
                                    isSkipped -> "—"
                                    displayTime != null -> CompanionProfileRules.formatSpeedrunTime(displayTime, tweaks.showCentiseconds)
                                    else -> "--:--"
                                },
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 11.5.sp,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = if (recorded != null) FontWeight.Bold else FontWeight.Normal,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = if (recorded != null && !isSkipped) TextPrimary else TextMuted,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }

        // Slim 36.dp 4-Button Utility Strip
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            CompanionSlimPill(
                label = "Undo",
                icon = Icons.AutoMirrored.Filled.Undo,
                enabled = isActiveForThisGame && liveState.recordedSplits.isNotEmpty(),
                accentColor = accentColor,
                height = 36.dp,
                onClick = onUndoSplit,
                modifier = Modifier
                    .weight(1f)
                    .testTag("speedrun_undo_button")
            )
            CompanionSlimPill(
                label = "Skip",
                icon = Icons.Default.SkipNext,
                enabled = isActiveForThisGame &&
                    (status == SpeedrunRunStatus.RUNNING || status == SpeedrunRunStatus.PAUSED) &&
                    currentSplitIndex < splits.lastIndex,
                accentColor = accentColor,
                height = 36.dp,
                onClick = onSkipSegment,
                modifier = Modifier
                    .weight(1f)
                    .testTag("speedrun_skip_button")
            )
            CompanionSlimPill(
                label = if (status == SpeedrunRunStatus.RUNNING) "Pause" else "Resume",
                icon = if (status == SpeedrunRunStatus.RUNNING) Icons.Default.Pause else Icons.Default.PlayArrow,
                enabled = status == SpeedrunRunStatus.RUNNING || status == SpeedrunRunStatus.PAUSED,
                accentColor = HardcoreGold,
                height = 36.dp,
                onClick = { if (status == SpeedrunRunStatus.RUNNING) onPauseRun() else onStartRun() },
                modifier = Modifier
                    .weight(1f)
                    .testTag("speedrun_pause_button")
            )
            CompanionSlimPill(
                label = "Reset",
                icon = Icons.Default.RestartAlt,
                enabled = status != SpeedrunRunStatus.IDLE,
                accentColor = AlertCrimson,
                height = 36.dp,
                onClick = onRequestReset,
                modifier = Modifier
                    .weight(1f)
                    .testTag("speedrun_reset_button")
            )
        }

        // Tactile Gradient 54.dp Primary Split Button
        val isRunning = status == SpeedrunRunStatus.RUNNING
        val nextSplitLabel = splits.getOrNull(currentSplitIndex)?.name
        val splitShape = RoundedCornerShape(14.dp)
        val splitBrush = if (isRunning) {
            Brush.horizontalGradient(listOf(accentColor.copy(alpha = 0.86f), accentColor))
        } else {
            Brush.horizontalGradient(listOf(CloudEmerald.copy(alpha = 0.86f), CloudEmerald))
        }
        Surface(
            shape = splitShape,
            color = Color.Transparent,
            border = BorderStroke(1.2.dp, Color.White.copy(alpha = 0.28f)),
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .clip(splitShape)
                .background(splitBrush, splitShape)
                .clickable {
                    if (isRunning) {
                        val rec = onSplit()
                        if (rec != null && tweaks.splitHaptics) {
                            HapticHelper.performConfirmClick(context, enabled = true)
                        }
                    } else {
                        if (tweaks.splitHaptics) HapticHelper.performConfirmClick(context, enabled = true)
                        onStartRun()
                    }
                }
                .testTag("speedrun_primary_split_button")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = if (isRunning) Icons.Default.Flag else Icons.Default.PlayArrow,
                    contentDescription = if (isRunning) "Split" else "Start Run",
                    tint = ObsidianDeck,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(7.dp))
                Text(
                    text = when {
                        isRunning && nextSplitLabel != null -> "SPLIT • $nextSplitLabel"
                        isRunning -> "SPLIT"
                        status == SpeedrunRunStatus.PAUSED -> "RESUME RUN"
                        status == SpeedrunRunStatus.FINISHED -> "START NEW RUN"
                        else -> "START RUN"
                    },
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                    color = ObsidianDeck,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (splitBadge != null) {
                    Spacer(modifier = Modifier.width(8.dp))
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = ObsidianDeck.copy(alpha = 0.20f)
                    ) {
                        Text(
                            text = splitBadge,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.ExtraBold
                            ),
                            color = ObsidianDeck,
                            modifier = Modifier
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                                .testTag("speedrun_split_shortcut_badge")
                        )
                    }
                }
            }
        }
    }
}
