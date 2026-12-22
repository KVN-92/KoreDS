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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Undo
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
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
 * Live Speedrun Timer & Splits widget for the In-Game Companion.
 * - Manual Start only (never auto-starts on launch)
 * - Auto-seeds 3 editable starter splits (Start, Midgame, Final Boss)
 * - Displays Split time, +/- delta vs PB, and Gold best segment highlights
 * - Giant bottom Split button + compact Undo / Pause / Reset (with confirm dialog during run)
 * - Prompts Save New PB / Keep Old PB when finishing faster than PB or first completion
 */
@Composable
fun CompanionSpeedrunWidget(
    gameId: String,
    profile: GameCompanionProfile,
    liveState: SpeedrunLiveState,
    showCentiseconds: Boolean,
    splitHapticsEnabled: Boolean,
    onStartRun: () -> Unit,
    onPauseRun: () -> Unit,
    onSplit: () -> SpeedrunRecordedSplit?,
    onUndoSplit: () -> Unit,
    onRequestReset: () -> Unit,
    onConfirmReset: () -> Unit,
    onDismissReset: () -> Unit,
    onConfirmSavePb: () -> Unit,
    onDeclineSavePb: () -> Unit,
    onAddSplit: (String) -> Unit,
    onRenameSplit: (String, String) -> Unit,
    onDeleteSplit: (String) -> Unit,
    onMoveSplit: (Int, Int) -> Unit,
    onRequestImeFocus: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val effectiveSplits = remember(profile.speedrunSplits) {
        profile.speedrunSplits.ifEmpty { CompanionProfileRules.defaultStarterSpeedrunSplits() }
    }
    val isActiveForThisGame = liveState.gameId == gameId
    val status = if (isActiveForThisGame) liveState.status else SpeedrunRunStatus.IDLE
    val elapsedMs = if (isActiveForThisGame) liveState.elapsedMs else 0L
    val currentSplitIndex = if (isActiveForThisGame) liveState.currentSplitIndex else 0
    val recordedById = remember(isActiveForThisGame, liveState.recordedSplits) {
        if (isActiveForThisGame) liveState.recordedSplits.associateBy { it.splitId } else emptyMap()
    }

    var isEditingSplits by remember(gameId) { mutableStateOf(false) }
    var newSplitName by remember(gameId) { mutableStateOf("") }
    var renamingSplitId by remember(gameId) { mutableStateOf<String?>(null) }
    var renamingDraft by remember(gameId) { mutableStateOf("") }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .testTag("companion_widget_speedrun"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Header: Big stopwatch + PB/Attempts + Edit Splits toggle
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = SlateCard,
            border = BorderStroke(
                1.dp,
                when (status) {
                    SpeedrunRunStatus.RUNNING -> KoreCyan.copy(alpha = 0.55f)
                    SpeedrunRunStatus.FINISHED -> HardcoreGold.copy(alpha = 0.65f)
                    else -> HairlineBorder
                }
            ),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = CompanionProfileRules.formatSpeedrunTime(elapsedMs, showCentiseconds),
                        style = MaterialTheme.typography.headlineLarge.copy(
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 30.sp
                        ),
                        color = when (status) {
                            SpeedrunRunStatus.RUNNING -> KoreCyan
                            SpeedrunRunStatus.PAUSED -> Color(0xFFFFB020)
                            SpeedrunRunStatus.FINISHED -> HardcoreGold
                            SpeedrunRunStatus.IDLE -> TextPrimary
                        },
                        maxLines = 1,
                        modifier = Modifier.testTag("speedrun_stopwatch_text")
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "PB: ${profile.speedrunPbMs?.let { CompanionProfileRules.formatSpeedrunTime(it, showCentiseconds) } ?: "--:--"}",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = HardcoreGold
                        )
                        Text(
                            text = "Attempts: ${profile.speedrunAttempts}",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                    }
                }

                TextButton(
                    onClick = {
                        isEditingSplits = !isEditingSplits
                        if (!isEditingSplits) {
                            renamingSplitId = null
                            onRequestImeFocus(false)
                        }
                    },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("speedrun_edit_splits_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = "Edit splits",
                        tint = if (isEditingSplits) KoreCyan else TextSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = if (isEditingSplits) "Done" else "Splits",
                        color = if (isEditingSplits) KoreCyan else TextSecondary
                    )
                }
            }
        }

        // Inline Save New PB prompt banner when run finishes faster than PB
        val pendingPb = if (isActiveForThisGame) liveState.pendingPbSave else null
        if (pendingPb != null) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = HardcoreGoldContainer,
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
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Default.EmojiEvents,
                            contentDescription = "New Personal Best",
                            tint = HardcoreGold,
                            modifier = Modifier.size(22.dp)
                        )
                        Column {
                            Text(
                                text = if (pendingPb.previousPbMs == null) "First Completed Run!" else "New Personal Best!",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = HardcoreGold
                            )
                            val subtitle = if (pendingPb.improvedByMs != null) {
                                "Beat PB by ${CompanionProfileRules.formatSpeedrunTime(pendingPb.improvedByMs, showCentiseconds)}"
                            } else {
                                "Save ${CompanionProfileRules.formatSpeedrunTime(pendingPb.finalTimeMs, showCentiseconds)} as your PB?"
                            }
                            Text(
                                text = subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = TextPrimary
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        TextButton(
                            onClick = onDeclineSavePb,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("speedrun_keep_old_pb_button")
                        ) {
                            Text("Keep Old", color = TextSecondary)
                        }
                        Button(
                            onClick = onConfirmSavePb,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = HardcoreGold,
                                contentColor = ObsidianDeck
                            ),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("speedrun_save_pb_button")
                        ) {
                            Text("Save PB", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // Add Split input bar when editing splits
        if (isEditingSplits) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = newSplitName,
                    onValueChange = { newSplitName = it },
                    placeholder = { Text("New split name (e.g. Water Temple)") },
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .onFocusChanged { onRequestImeFocus(it.isFocused) }
                        .testTag("speedrun_new_split_input")
                )
                Button(
                    onClick = {
                        if (newSplitName.isNotBlank()) {
                            onAddSplit(newSplitName.trim())
                            newSplitName = ""
                        }
                    },
                    enabled = newSplitName.isNotBlank(),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("speedrun_add_split_button")
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Add split", modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Add")
                }
            }
        }

        // Split rows table
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .testTag("speedrun_splits_list"),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            itemsIndexed(
                items = effectiveSplits,
                key = { _, split -> split.id }
            ) { index, split ->
                val recorded = recordedById[split.id]
                val isCurrentSplit = status == SpeedrunRunStatus.RUNNING && index == currentSplitIndex
                val isGold = recorded?.isGoldSegment == true

                val rowBorderColor = when {
                    isGold -> HardcoreGold
                    isCurrentSplit -> KoreCyan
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
                    if (isEditingSplits && renamingSplitId == split.id) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            OutlinedTextField(
                                value = renamingDraft,
                                onValueChange = { renamingDraft = it },
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .onFocusChanged { onRequestImeFocus(it.isFocused) }
                            )
                            TextButton(
                                onClick = {
                                    if (renamingDraft.isNotBlank()) {
                                        onRenameSplit(split.id, renamingDraft.trim())
                                    }
                                    renamingSplitId = null
                                    onRequestImeFocus(false)
                                },
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Text("Save", color = KoreCyan)
                            }
                        }
                    } else {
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
                                    }
                                }
                                if (split.bestSegmentMs != null && !isEditingSplits) {
                                    Text(
                                        text = "Best seg ${CompanionProfileRules.formatSpeedrunTime(split.bestSegmentMs, showCentiseconds)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextMuted
                                    )
                                }
                            }

                            if (isEditingSplits) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(
                                        onClick = {
                                            renamingSplitId = split.id
                                            renamingDraft = split.name
                                        }
                                    ) {
                                        Icon(
                                            Icons.Default.Edit,
                                            contentDescription = "Rename ${split.name}",
                                            tint = TextSecondary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    IconButton(
                                        onClick = { onMoveSplit(index, index - 1) },
                                        enabled = index > 0
                                    ) {
                                        Icon(
                                            Icons.Default.ArrowUpward,
                                            contentDescription = "Move split up",
                                            tint = if (index > 0) TextPrimary else TextMuted.copy(alpha = 0.35f),
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    IconButton(
                                        onClick = { onMoveSplit(index, index + 1) },
                                        enabled = index < effectiveSplits.lastIndex
                                    ) {
                                        Icon(
                                            Icons.Default.ArrowDownward,
                                            contentDescription = "Move split down",
                                            tint = if (index < effectiveSplits.lastIndex) TextPrimary else TextMuted.copy(alpha = 0.35f),
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    IconButton(
                                        onClick = { onDeleteSplit(split.id) },
                                        enabled = effectiveSplits.size > 1
                                    ) {
                                        Icon(
                                            Icons.Default.Delete,
                                            contentDescription = "Delete ${split.name}",
                                            tint = if (effectiveSplits.size > 1) AlertCrimson else TextMuted.copy(alpha = 0.35f),
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            } else {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    // Delta vs PB
                                    val delta = recorded?.deltaVsPbMs
                                    if (delta != null) {
                                        val deltaColor = when {
                                            isGold -> HardcoreGold
                                            delta <= 0L -> CloudEmerald
                                            else -> AlertCrimson
                                        }
                                        Text(
                                            text = CompanionProfileRules.formatSplitDelta(delta, showCentiseconds),
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                fontFamily = FontFamily.Monospace,
                                                fontWeight = FontWeight.Bold
                                            ),
                                            color = deltaColor
                                        )
                                    }

                                    // Split Time (recorded or PB target)
                                    val displayTime = recorded?.cumulativeMs ?: split.pbSplitTimeMs
                                    Text(
                                        text = displayTime?.let {
                                            CompanionProfileRules.formatSpeedrunTime(it, showCentiseconds)
                                        } ?: "--:--",
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            fontFamily = FontFamily.Monospace,
                                            fontWeight = if (recorded != null) FontWeight.Bold else FontWeight.Normal
                                        ),
                                        color = if (recorded != null) TextPrimary else TextMuted
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Compact secondary controls: Undo, Pause/Resume, Reset
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = onUndoSplit,
                enabled = isActiveForThisGame && liveState.recordedSplits.isNotEmpty(),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("speedrun_undo_button")
            ) {
                Icon(Icons.Default.Undo, contentDescription = "Undo split", modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Undo", maxLines = 1)
            }

            OutlinedButton(
                onClick = {
                    if (status == SpeedrunRunStatus.RUNNING) onPauseRun() else onStartRun()
                },
                enabled = status == SpeedrunRunStatus.RUNNING || status == SpeedrunRunStatus.PAUSED,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("speedrun_pause_button")
            ) {
                Icon(
                    imageVector = if (status == SpeedrunRunStatus.RUNNING) Icons.Default.Pause else Icons.Default.PlayArrow,
                    contentDescription = if (status == SpeedrunRunStatus.RUNNING) "Pause run" else "Resume run",
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(if (status == SpeedrunRunStatus.RUNNING) "Pause" else "Resume", maxLines = 1)
            }

            OutlinedButton(
                onClick = onRequestReset,
                enabled = status != SpeedrunRunStatus.IDLE,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("speedrun_reset_button")
            ) {
                Icon(Icons.Default.RestartAlt, contentDescription = "Reset run", modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Reset", maxLines = 1)
            }
        }

        // Giant bottom Split / Start Run button
        val isRunning = status == SpeedrunRunStatus.RUNNING
        val nextSplitLabel = effectiveSplits.getOrNull(currentSplitIndex)?.name
        Button(
            onClick = {
                if (isRunning) {
                    val rec = onSplit()
                    if (rec != null && splitHapticsEnabled) {
                        HapticHelper.performConfirmClick(context, enabled = true)
                    }
                } else {
                    if (splitHapticsEnabled) HapticHelper.performConfirmClick(context, enabled = true)
                    onStartRun()
                }
            },
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = if (isRunning) KoreCyan else CloudEmerald,
                contentColor = ObsidianDeck
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
                .testTag("speedrun_primary_split_button")
        ) {
            Icon(
                imageVector = if (isRunning) Icons.Default.Flag else Icons.Default.PlayArrow,
                contentDescription = if (isRunning) "Split" else "Start Run",
                modifier = Modifier.size(24.dp)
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
                overflow = TextOverflow.Ellipsis
            )
        }
    }

    if (isActiveForThisGame && liveState.showResetConfirmDialog) {
        KoreAlertDialog(
            onDismissRequest = onDismissReset,
            title = { Text("Reset Speedrun?") },
            text = { Text("A run is currently in progress. Resetting will discard your current timer and splits.") },
            dismissButton = {
                TextButton(
                    onClick = onDismissReset,
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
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
}
