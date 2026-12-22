package com.example.feature.gamecompanion

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Undo
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import com.example.ui.theme.AlertCrimson
import com.example.ui.theme.CloudEmerald
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.HardcoreGold
import com.example.ui.theme.HardcoreGoldContainer
import com.example.ui.theme.KoreCyan
import com.example.ui.theme.ObsidianDeck
import com.example.ui.theme.SlateCard
import com.example.ui.theme.SlateElevated
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.util.HapticHelper

/**
 * Dual-Mode Speedrun Timer & Splits widget for the In-Game Companion:
 * - Pro LiveSplit Mode: live ticking header delta pill, per-segment deltas, Gold Best Segments,
 *   Sum of Best / Possible Time Save footer, Skip Segment, Undo Split, Pause/Resume, Reset confirm,
 *   auto-save faster PB & overwrite-confirm slower PB, plus full Split Editor & .lss/.json/.csv I/O.
 * - Simple Casual Mode: ultra-clean giant timer, scrollable lap times with fastest lap highlight,
 *   compact Pause & Reset, Save Laps as Splits promotion, and huge lower-half touchscreen Split pad.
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
            .padding(horizontal = 12.dp, vertical = 6.dp)
            .testTag("companion_widget_speedrun"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Top mode & quick-action bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    onClick = {
                        isEditingSplits = false
                        onToggleSimpleMode(!tweaks.simpleMode)
                    },
                    shape = RoundedCornerShape(999.dp),
                    color = if (tweaks.simpleMode) accentColor.copy(alpha = 0.22f) else SlateElevated,
                    border = BorderStroke(1.dp, if (tweaks.simpleMode) accentColor else HairlineBorder),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("speedrun_mode_toggle_chip")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Timer,
                            contentDescription = "Switch Simple or Pro splitter mode",
                            tint = if (tweaks.simpleMode) accentColor else TextSecondary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = if (tweaks.simpleMode) "Simple Mode" else "Pro LiveSplit",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = if (tweaks.simpleMode) accentColor else TextPrimary
                        )
                    }
                }

                Surface(
                    onClick = { onToggleHotkeysEnabled(!shortcutsConfig.hotkeysEnabled) },
                    shape = RoundedCornerShape(999.dp),
                    color = if (shortcutsConfig.hotkeysEnabled) SlateElevated else SlateCard,
                    border = BorderStroke(
                        1.dp,
                        if (shortcutsConfig.hotkeysEnabled && isExternalKeyboardConnected) CloudEmerald
                        else if (shortcutsConfig.hotkeysEnabled) accentColor.copy(alpha = 0.5f)
                        else HairlineBorder
                    ),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("speedrun_hotkeys_toggle_chip")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Keyboard,
                            contentDescription = "Toggle Speedrun hotkeys",
                            tint = if (shortcutsConfig.hotkeysEnabled) {
                                if (isExternalKeyboardConnected) CloudEmerald else accentColor
                            } else TextMuted,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = when {
                                !shortcutsConfig.hotkeysEnabled -> "Keys Off"
                                isExternalKeyboardConnected -> "KB Live"
                                else -> "Keys On"
                            },
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = if (shortcutsConfig.hotkeysEnabled) TextPrimary else TextMuted
                        )
                    }
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                if (!tweaks.simpleMode) {
                    TextButton(
                        onClick = {
                            isEditingSplits = !isEditingSplits
                            if (!isEditingSplits) onRequestImeFocus(false)
                        },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("speedrun_edit_splits_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = "Edit splits",
                            tint = if (isEditingSplits) accentColor else TextSecondary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (isEditingSplits) "Done" else "Splits",
                            color = if (isEditingSplits) accentColor else TextSecondary
                        )
                    }
                }
                IconButton(
                    onClick = onOpenTweaks,
                    modifier = Modifier.testTag("speedrun_tweaks_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Tune,
                        contentDescription = "Speedrun widget tweaks",
                        tint = TextSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        if (tweaks.simpleMode) {
            SimpleCasualSplitterBody(
                status = status,
                elapsedMs = elapsedMs,
                laps = if (isActiveForThisGame) liveState.simpleLaps else emptyList(),
                showCentiseconds = tweaks.showCentiseconds,
                splitHapticsEnabled = tweaks.splitHaptics,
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
    splitHapticsEnabled: Boolean,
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

    Column(
        modifier = modifier
            .fillMaxSize()
            .testTag("speedrun_simple_mode_root"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Upper half: Giant timer + compact Pause/Reset + compact scrollable laps
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = SlateCard,
                border = BorderStroke(1.2.dp, if (isRunning) accentColor.copy(alpha = 0.7f) else HairlineBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = CompanionProfileRules.formatSpeedrunTime(elapsedMs.coerceAtLeast(0L), showCentiseconds),
                        style = MaterialTheme.typography.displaySmall.copy(
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Black,
                            fontSize = 40.sp
                        ),
                        color = when (status) {
                            SpeedrunRunStatus.RUNNING -> accentColor
                            SpeedrunRunStatus.PAUSED -> Color(0xFFFFB020)
                            else -> TextPrimary
                        },
                        maxLines = 1,
                        modifier = Modifier.testTag("speedrun_stopwatch_text")
                    )

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            onClick = { if (isRunning) onPause() else onStartOrResume() },
                            enabled = status == SpeedrunRunStatus.RUNNING || status == SpeedrunRunStatus.PAUSED,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("speedrun_pause_button")
                        ) {
                            Icon(
                                imageVector = if (isRunning) Icons.Default.Pause else Icons.Default.PlayArrow,
                                contentDescription = if (isRunning) "Pause" else "Resume",
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(if (isRunning) "Pause" else "Resume")
                        }

                        OutlinedButton(
                            onClick = onReset,
                            enabled = status != SpeedrunRunStatus.IDLE,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("speedrun_reset_button")
                        ) {
                            Icon(Icons.Default.RestartAlt, contentDescription = "Reset", modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Reset")
                        }

                        if (status == SpeedrunRunStatus.PAUSED && laps.isNotEmpty()) {
                            Button(
                                onClick = onSaveLapsAsSplits,
                                colors = ButtonDefaults.buttonColors(containerColor = HardcoreGold, contentColor = ObsidianDeck),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("speedrun_save_laps_as_splits_button")
                            ) {
                                Text("Save Laps as Splits", fontWeight = FontWeight.Bold, maxLines = 1)
                            }
                        }
                    }
                }
            }

            // Compact scrollable laps list
            if (laps.isEmpty()) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Tap the big pad below to start & record unlimited laps",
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
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    items(items = laps.asReversed(), key = { it.lapNumber }) { lap ->
                        val isFastest = laps.size >= 2 && lap.lapNumber == fastestLapNumber
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (isFastest) HardcoreGoldContainer.copy(alpha = 0.55f) else SlateCard,
                            border = BorderStroke(1.dp, if (isFastest) HardcoreGold else HairlineBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("speedrun_simple_lap_${lap.lapNumber}")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = "Lap ${lap.lapNumber}",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = TextPrimary
                                    )
                                    if (isFastest) {
                                        Text(
                                            text = "★ Fastest",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                            color = HardcoreGold
                                        )
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                    Text(
                                        text = "+${CompanionProfileRules.formatSpeedrunTime(lap.lapDurationMs, showCentiseconds)}",
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            fontFamily = FontFamily.Monospace,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = if (isFastest) HardcoreGold else accentColor
                                    )
                                    Text(
                                        text = CompanionProfileRules.formatSpeedrunTime(lap.cumulativeMs, showCentiseconds),
                                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                                        color = TextSecondary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Whole lower half: Huge no-look touchscreen Split / Lap button!
        Surface(
            onClick = { if (isRunning) onRecordLap() else onStartOrResume() },
            shape = RoundedCornerShape(20.dp),
            color = if (isRunning) accentColor else CloudEmerald,
            border = BorderStroke(2.dp, Color.White.copy(alpha = 0.22f)),
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .heightIn(min = 120.dp)
                .testTag("speedrun_simple_big_split_pad")
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = if (isRunning) Icons.Default.Flag else Icons.Default.PlayArrow,
                        contentDescription = if (isRunning) "Split lap" else "Start timer",
                        tint = ObsidianDeck,
                        modifier = Modifier.size(34.dp)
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
                            shape = RoundedCornerShape(8.dp),
                            color = ObsidianDeck.copy(alpha = 0.18f)
                        ) {
                            Text(
                                text = "Shortcut: $splitBadge",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = ObsidianDeck,
                                modifier = Modifier
                                    .padding(horizontal = 8.dp, vertical = 3.dp)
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
        } else {
            null
        }
    }
    val runData = remember(profile, gameTitle, splits) {
        profile.toSpeedrunRunData(gameTitle).copy(segments = splits)
    }
    val possibleTimeSaveMs = remember(splits, currentSplitIndex, status) {
        if (status == SpeedrunRunStatus.RUNNING || status == SpeedrunRunStatus.PAUSED) {
            SpeedrunEngine.computePossibleTimeSaveMs(splits, currentSplitIndex)
        } else {
            null
        }
    }

    Column(
        modifier = modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Header: Big stopwatch + Live Ticking Delta Pill + Game/Category/PB/Attempts
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = SlateCard,
            border = BorderStroke(
                1.dp,
                when (status) {
                    SpeedrunRunStatus.RUNNING -> accentColor.copy(alpha = 0.65f)
                    SpeedrunRunStatus.FINISHED -> HardcoreGold.copy(alpha = 0.7f)
                    else -> HairlineBorder
                }
            ),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (tweaks.showAttemptsAndCategory) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "$gameTitle • ${profile.speedrunCategoryName.ifBlank { "Any%" }}",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = "Att #${profile.speedrunAttempts}",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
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
                            fontSize = tweaks.timerFontSize.spSize.sp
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
                            shape = RoundedCornerShape(999.dp),
                            color = pillColor.copy(alpha = 0.18f),
                            border = BorderStroke(1.dp, pillColor),
                            modifier = Modifier.testTag("speedrun_live_delta_pill")
                        ) {
                            Text(
                                text = CompanionProfileRules.formatSplitDelta(liveDelta.deltaMs, tweaks.showCentiseconds),
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.ExtraBold
                                ),
                                color = pillColor,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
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
                        text = "PB: ${profile.speedrunPbMs?.let { CompanionProfileRules.formatSpeedrunTime(it, tweaks.showCentiseconds) } ?: "--:--"}",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = HardcoreGold
                    )
                    if (tweaks.showSumOfBestFooter) {
                        val sob = runData.sumOfBestMs?.let {
                            CompanionProfileRules.formatSpeedrunTime(it, tweaks.showCentiseconds)
                        }
                        val pts = possibleTimeSaveMs?.let {
                            CompanionProfileRules.formatSpeedrunTime(it, tweaks.showCentiseconds)
                        }
                        val footer = buildList {
                            if (sob != null) add("SoB $sob")
                            if (pts != null) add("Save $pts")
                        }.joinToString(" • ")
                        if (footer.isNotBlank()) {
                            Text(
                                text = footer,
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                                color = TextSecondary,
                                modifier = Modifier.testTag("speedrun_sob_footer")
                            )
                        }
                    }
                }
            }
        }

        // Auto-saved New PB celebration banner (faster than PB or first completion)
        val autoSaved = if (isActiveForThisGame) liveState.lastAutoSavedPb else null
        if (autoSaved != null) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = HardcoreGoldContainer,
                border = BorderStroke(1.dp, HardcoreGold),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("speedrun_autosaved_pb_banner")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.EmojiEvents, contentDescription = "New PB Saved", tint = HardcoreGold, modifier = Modifier.size(20.dp))
                        Column {
                            Text(
                                text = if (autoSaved.previousPbMs == null) "First PB Saved!" else "New Personal Best Saved!",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = HardcoreGold
                            )
                            val detail = autoSaved.improvedByMs?.let {
                                "Beat PB by ${CompanionProfileRules.formatSpeedrunTime(it, tweaks.showCentiseconds)}"
                            } ?: CompanionProfileRules.formatSpeedrunTime(autoSaved.finalTimeMs, tweaks.showCentiseconds)
                            Text(detail, style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                        }
                    }
                    TextButton(onClick = onDismissAutoSavedPb, modifier = Modifier.heightIn(min = 48.dp)) {
                        Text("Nice!", color = HardcoreGold, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Ask before overwriting PB when run finished SLOWER than existing PB
        val pendingPb = if (isActiveForThisGame) liveState.pendingPbSave else null
        if (pendingPb != null) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = SlateElevated,
                border = BorderStroke(1.dp, HardcoreGold),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("speedrun_save_pb_prompt")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Run Slower Than PB",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = HardcoreGold
                        )
                        Text(
                            text = "Gold segments saved. Overwrite PB with ${CompanionProfileRules.formatSpeedrunTime(pendingPb.finalTimeMs, tweaks.showCentiseconds)}?",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        TextButton(
                            onClick = onDeclineSavePb,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("speedrun_keep_old_pb_button")
                        ) {
                            Text("Keep PB", color = TextSecondary)
                        }
                        Button(
                            onClick = onConfirmSavePb,
                            colors = ButtonDefaults.buttonColors(containerColor = HardcoreGold, contentColor = ObsidianDeck),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("speedrun_save_pb_button")
                        ) {
                            Text("Overwrite", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // Split rows table
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .testTag("speedrun_splits_list"),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            itemsIndexed(items = splits, key = { _, split -> split.id }) { index, split ->
                val recorded = recordedById[split.id]
                val isCurrentSplit = (status == SpeedrunRunStatus.RUNNING || status == SpeedrunRunStatus.PAUSED) &&
                    index == currentSplitIndex
                val isGold = recorded?.isGoldSegment == true
                val isSkipped = recorded?.isSkipped == true

                val rowBorderColor = when {
                    isGold -> HardcoreGold
                    isCurrentSplit -> accentColor
                    else -> HairlineBorder
                }
                val rowBg = when {
                    isGold -> HardcoreGoldContainer.copy(alpha = 0.55f)
                    isCurrentSplit -> SlateElevated
                    else -> SlateCard
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = rowBg,
                    border = BorderStroke(if (isCurrentSplit || isGold) 1.2.dp else 1.dp, rowBorderColor),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("speedrun_split_row_$index")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = split.name,
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontWeight = if (isCurrentSplit) FontWeight.Bold else FontWeight.Medium
                                    ),
                                    color = if (isCurrentSplit) Color.White else TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (isGold) {
                                    Text(
                                        text = "★ GOLD",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                        color = HardcoreGold
                                    )
                                } else if (isSkipped) {
                                    Text(
                                        text = "SKIPPED",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = TextMuted
                                    )
                                }
                            }
                            if (split.bestSegmentMs != null) {
                                Text(
                                    text = "Best ${CompanionProfileRules.formatSpeedrunTime(split.bestSegmentMs, tweaks.showCentiseconds)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextMuted
                                )
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            val rowDelta = if (isCurrentSplit) liveDelta?.deltaMs else recorded?.deltaVsPbMs
                            if (rowDelta != null) {
                                val deltaColor = when {
                                    isGold || (isCurrentSplit && liveDelta?.isGoldPace == true) -> HardcoreGold
                                    rowDelta <= 0L -> aheadColor
                                    else -> behindColor
                                }
                                Text(
                                    text = CompanionProfileRules.formatSplitDelta(rowDelta, tweaks.showCentiseconds),
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontFamily = FontFamily.Monospace,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = deltaColor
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
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = if (recorded != null) FontWeight.Bold else FontWeight.Normal
                                ),
                                color = if (recorded != null && !isSkipped) TextPrimary else TextMuted
                            )
                        }
                    }
                }
            }
        }

        // 4-button utility bar: Undo, Skip, Pause/Resume, Reset
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            OutlinedButton(
                onClick = onUndoSplit,
                enabled = isActiveForThisGame && liveState.recordedSplits.isNotEmpty(),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("speedrun_undo_button")
            ) {
                Icon(Icons.Default.Undo, contentDescription = "Undo split", modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(3.dp))
                Text("Undo", maxLines = 1, style = MaterialTheme.typography.labelMedium)
            }

            OutlinedButton(
                onClick = onSkipSegment,
                enabled = isActiveForThisGame &&
                    (status == SpeedrunRunStatus.RUNNING || status == SpeedrunRunStatus.PAUSED) &&
                    currentSplitIndex < splits.lastIndex,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("speedrun_skip_button")
            ) {
                Icon(Icons.Default.SkipNext, contentDescription = "Skip segment", modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(3.dp))
                Text("Skip", maxLines = 1, style = MaterialTheme.typography.labelMedium)
            }

            OutlinedButton(
                onClick = { if (status == SpeedrunRunStatus.RUNNING) onPauseRun() else onStartRun() },
                enabled = status == SpeedrunRunStatus.RUNNING || status == SpeedrunRunStatus.PAUSED,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("speedrun_pause_button")
            ) {
                Icon(
                    imageVector = if (status == SpeedrunRunStatus.RUNNING) Icons.Default.Pause else Icons.Default.PlayArrow,
                    contentDescription = if (status == SpeedrunRunStatus.RUNNING) "Pause" else "Resume",
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(3.dp))
                Text(if (status == SpeedrunRunStatus.RUNNING) "Pause" else "Resume", maxLines = 1, style = MaterialTheme.typography.labelMedium)
            }

            OutlinedButton(
                onClick = onRequestReset,
                enabled = status != SpeedrunRunStatus.IDLE,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("speedrun_reset_button")
            ) {
                Icon(Icons.Default.RestartAlt, contentDescription = "Reset run", modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(3.dp))
                Text("Reset", maxLines = 1, style = MaterialTheme.typography.labelMedium)
            }
        }

        // Giant bottom Split / Start Run button with optional shortcut badge
        val isRunning = status == SpeedrunRunStatus.RUNNING
        val nextSplitLabel = splits.getOrNull(currentSplitIndex)?.name
        Button(
            onClick = {
                if (isRunning) {
                    val rec = onSplit()
                    if (rec != null && tweaks.splitHaptics) {
                        HapticHelper.performConfirmClick(context, enabled = true)
                    }
                } else {
                    if (tweaks.splitHaptics) HapticHelper.performConfirmClick(context, enabled = true)
                    onStartRun()
                }
            },
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = if (isRunning) accentColor else CloudEmerald,
                contentColor = ObsidianDeck
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(62.dp)
                .testTag("speedrun_primary_split_button")
        ) {
            Icon(
                imageVector = if (isRunning) Icons.Default.Flag else Icons.Default.PlayArrow,
                contentDescription = if (isRunning) "Split" else "Start Run",
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = when {
                    isRunning && nextSplitLabel != null -> "SPLIT • $nextSplitLabel"
                    isRunning -> "SPLIT"
                    status == SpeedrunRunStatus.PAUSED -> "RESUME RUN"
                    status == SpeedrunRunStatus.FINISHED -> "START NEW RUN"
                    else -> "START RUN"
                },
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false)
            )
            if (splitBadge != null) {
                Spacer(modifier = Modifier.width(8.dp))
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = ObsidianDeck.copy(alpha = 0.22f)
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
