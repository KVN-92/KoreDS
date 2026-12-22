package com.example.feature.gamecompanion

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FileUpload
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.components.KoreAlertDialog
import com.example.ui.theme.AlertCrimson
import com.example.ui.theme.CloudEmerald
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.HardcoreGold
import com.example.ui.theme.KoreCyan
import com.example.ui.theme.ObsidianDeck
import com.example.ui.theme.SlateCard
import com.example.ui.theme.SlateElevated
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

/**
 * Full LiveSplit-compatible Split Editor panel:
 * - Game Name, Category Name, and signed Start Offset (e.g. -00:05.00)
 * - Import (.lss / .json / .csv) & Export format chooser via Android SAF
 * - Add, rename, reorder (Up/Down), delete segments, and manually edit PB & Best Segment times
 */
@Composable
fun SpeedrunSplitEditorPanel(
    gameId: String,
    fallbackGameName: String,
    profile: GameCompanionProfile,
    splits: List<SpeedrunSplit>,
    showCentiseconds: Boolean,
    accentColor: Color,
    onUpdateMetadata: (gameName: String, categoryName: String, offsetMs: Long) -> Unit,
    onAddSplit: (String) -> Unit,
    onUpdateSplitDetails: (splitId: String, name: String, pbMs: Long?, bestSegMs: Long?) -> Unit,
    onDeleteSplit: (String) -> Unit,
    onMoveSplit: (Int, Int) -> Unit,
    onRequestImportFile: () -> Unit,
    onRequestExportFormat: (SpeedrunExportFormat) -> Unit,
    onRequestImeFocus: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    var gameNameDraft by remember(gameId, profile.speedrunGameName) {
        mutableStateOf(profile.speedrunGameName.ifBlank { fallbackGameName })
    }
    var categoryDraft by remember(gameId, profile.speedrunCategoryName) {
        mutableStateOf(profile.speedrunCategoryName.ifBlank { "Any%" })
    }
    var offsetDraft by remember(gameId, profile.speedrunOffsetMs) {
        mutableStateOf(
            if (profile.speedrunOffsetMs == 0L) "00:00.00"
            else SpeedrunEngine.formatEditableTime(profile.speedrunOffsetMs, allowNegative = true)
        )
    }
    var metadataError by remember(gameId) { mutableStateOf<String?>(null) }
    var newSplitName by remember(gameId) { mutableStateOf("") }
    var editingSplitId by remember(gameId) { mutableStateOf<String?>(null) }
    var editNameDraft by remember(gameId) { mutableStateOf("") }
    var editPbDraft by remember(gameId) { mutableStateOf("") }
    var editBestSegDraft by remember(gameId) { mutableStateOf("") }
    var splitTimeError by remember(gameId) { mutableStateOf<String?>(null) }
    var showExportDialog by remember(gameId) { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("speedrun_split_editor_panel"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Metadata + Import / Export card
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = SlateCard,
            border = BorderStroke(1.dp, HairlineBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Run Metadata & Files",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = accentColor
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedButton(
                            onClick = onRequestImportFile,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("speedrun_import_button")
                        ) {
                            Icon(Icons.Default.FileUpload, contentDescription = "Import split file", modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Import")
                        }
                        OutlinedButton(
                            onClick = { showExportDialog = true },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("speedrun_export_button")
                        ) {
                            Icon(Icons.Default.Download, contentDescription = "Export split file", modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Export")
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = gameNameDraft,
                        onValueChange = { gameNameDraft = it },
                        label = { Text("Game Name") },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1.3f)
                            .onFocusChanged { onRequestImeFocus(it.isFocused) }
                            .testTag("speedrun_meta_game_input")
                    )
                    OutlinedTextField(
                        value = categoryDraft,
                        onValueChange = { categoryDraft = it },
                        label = { Text("Category") },
                        singleLine = true,
                        modifier = Modifier
                            .weight(0.9f)
                            .onFocusChanged { onRequestImeFocus(it.isFocused) }
                            .testTag("speedrun_meta_category_input")
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = offsetDraft,
                        onValueChange = {
                            offsetDraft = it
                            metadataError = null
                        },
                        label = { Text("Start Offset (e.g. -00:05.00)") },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .onFocusChanged { onRequestImeFocus(it.isFocused) }
                            .testTag("speedrun_meta_offset_input")
                    )
                    Button(
                        onClick = {
                            val parsedOffset = if (offsetDraft.isBlank()) {
                                0L
                            } else {
                                SpeedrunEngine.parseFlexibleTimeMs(offsetDraft, allowNegative = true)
                            }
                            if (parsedOffset == null) {
                                metadataError = "Invalid offset (use mm:ss.cc or -00:05.00)"
                            } else {
                                metadataError = null
                                onUpdateMetadata(gameNameDraft, categoryDraft, parsedOffset)
                                onRequestImeFocus(false)
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = accentColor, contentColor = ObsidianDeck),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("speedrun_meta_save_button")
                    ) {
                        Text("Save Info", fontWeight = FontWeight.Bold)
                    }
                }

                if (metadataError != null) {
                    Text(
                        text = metadataError.orEmpty(),
                        style = MaterialTheme.typography.labelSmall,
                        color = AlertCrimson
                    )
                }
            }
        }

        // Add new segment bar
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

        // Editable segment rows (name, PB time, Best Segment time, reorder, delete)
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .testTag("speedrun_editor_segments_list"),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            itemsIndexed(items = splits, key = { _, s -> s.id }) { index, split ->
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (editingSplitId == split.id) SlateElevated else SlateCard,
                    border = BorderStroke(1.dp, if (editingSplitId == split.id) accentColor else HairlineBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("speedrun_editor_row_$index")
                ) {
                    if (editingSplitId == split.id) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = editNameDraft,
                                onValueChange = { editNameDraft = it },
                                label = { Text("Segment Name") },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .onFocusChanged { onRequestImeFocus(it.isFocused) }
                                    .testTag("speedrun_edit_name_input")
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedTextField(
                                    value = editPbDraft,
                                    onValueChange = {
                                        editPbDraft = it
                                        splitTimeError = null
                                    },
                                    label = { Text("PB Split Time") },
                                    placeholder = { Text("01:25.50") },
                                    singleLine = true,
                                    modifier = Modifier
                                        .weight(1f)
                                        .onFocusChanged { onRequestImeFocus(it.isFocused) }
                                        .testTag("speedrun_edit_pb_input")
                                )
                                OutlinedTextField(
                                    value = editBestSegDraft,
                                    onValueChange = {
                                        editBestSegDraft = it
                                        splitTimeError = null
                                    },
                                    label = { Text("Best Segment") },
                                    placeholder = { Text("00:32.10") },
                                    singleLine = true,
                                    modifier = Modifier
                                        .weight(1f)
                                        .onFocusChanged { onRequestImeFocus(it.isFocused) }
                                        .testTag("speedrun_edit_bestseg_input")
                                )
                            }
                            if (splitTimeError != null) {
                                Text(
                                    text = splitTimeError.orEmpty(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = AlertCrimson
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End
                            ) {
                                TextButton(
                                    onClick = {
                                        editingSplitId = null
                                        splitTimeError = null
                                        onRequestImeFocus(false)
                                    },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Text("Cancel", color = TextSecondary)
                                }
                                Spacer(modifier = Modifier.width(6.dp))
                                Button(
                                    onClick = {
                                        val pbParsed = if (editPbDraft.isBlank()) {
                                            null
                                        } else {
                                            SpeedrunEngine.parseFlexibleTimeMs(editPbDraft)
                                        }
                                        val bestParsed = if (editBestSegDraft.isBlank()) {
                                            null
                                        } else {
                                            SpeedrunEngine.parseFlexibleTimeMs(editBestSegDraft)
                                        }
                                        if ((editPbDraft.isNotBlank() && pbParsed == null) ||
                                            (editBestSegDraft.isNotBlank() && bestParsed == null)
                                        ) {
                                            splitTimeError = "Use mm:ss.cc or hh:mm:ss.cc (leave blank to clear)"
                                        } else if (editNameDraft.isNotBlank()) {
                                            onUpdateSplitDetails(split.id, editNameDraft.trim(), pbParsed, bestParsed)
                                            editingSplitId = null
                                            splitTimeError = null
                                            onRequestImeFocus(false)
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = accentColor, contentColor = ObsidianDeck),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("speedrun_edit_save_button")
                                ) {
                                    Text("Save Split", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    } else {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = split.name,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                val pbLabel = split.pbSplitTimeMs?.let {
                                    CompanionProfileRules.formatSpeedrunTime(it, showCentiseconds)
                                } ?: "--:--"
                                val bestLabel = split.bestSegmentMs?.let {
                                    CompanionProfileRules.formatSpeedrunTime(it, showCentiseconds)
                                } ?: "--:--"
                                Text(
                                    text = "PB $pbLabel  •  Best $bestLabel",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                                    color = TextMuted
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = {
                                        editingSplitId = split.id
                                        editNameDraft = split.name
                                        editPbDraft = SpeedrunEngine.formatEditableTime(split.pbSplitTimeMs)
                                        editBestSegDraft = SpeedrunEngine.formatEditableTime(split.bestSegmentMs)
                                        splitTimeError = null
                                    },
                                    modifier = Modifier.testTag("speedrun_edit_row_btn_$index")
                                ) {
                                    Icon(
                                        Icons.Default.Edit,
                                        contentDescription = "Edit ${split.name}",
                                        tint = accentColor,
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
                                    enabled = index < splits.lastIndex
                                ) {
                                    Icon(
                                        Icons.Default.ArrowDownward,
                                        contentDescription = "Move split down",
                                        tint = if (index < splits.lastIndex) TextPrimary else TextMuted.copy(alpha = 0.35f),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                IconButton(
                                    onClick = { onDeleteSplit(split.id) },
                                    enabled = splits.size > 1
                                ) {
                                    Icon(
                                        Icons.Default.Delete,
                                        contentDescription = "Delete ${split.name}",
                                        tint = if (splits.size > 1) AlertCrimson else TextMuted.copy(alpha = 0.35f),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showExportDialog) {
        SpeedrunExportFormatDialog(
            onSelectFormat = { format ->
                showExportDialog = false
                onRequestExportFormat(format)
            },
            onDismiss = { showExportDialog = false }
        )
    }
}

@Composable
fun SpeedrunExportFormatDialog(
    onSelectFormat: (SpeedrunExportFormat) -> Unit,
    onDismiss: () -> Unit
) {
    KoreAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Export Speedrun Splits") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Choose a file format to save via your device's file picker:",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
                SpeedrunExportFormat.entries.forEach { format ->
                    Surface(
                        onClick = { onSelectFormat(format) },
                        shape = RoundedCornerShape(10.dp),
                        color = SlateElevated,
                        border = BorderStroke(1.dp, HairlineBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                            .testTag("speedrun_export_format_${format.extension}")
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = format.label,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = KoreCyan
                            )
                            Text(
                                text = format.description,
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                Text("Close")
            }
        }
    )
}

@Composable
fun SpeedrunImportPreviewDialog(
    preview: SpeedrunImportPreview,
    showCentiseconds: Boolean,
    onApply: () -> Unit,
    onDismiss: () -> Unit
) {
    val run = preview.runData
    val pbFormatted = run.personalBestTotalMs?.let {
        CompanionProfileRules.formatSpeedrunTime(it, showCentiseconds)
    } ?: "--:--"

    KoreAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Import Preview • ${preview.format.label}") },
        text = {
            Column(
                modifier = Modifier.testTag("speedrun_import_preview_dialog"),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = SlateElevated,
                    border = BorderStroke(1.dp, HairlineBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text(
                            text = run.gameName.ifBlank { "Untitled Game" },
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = TextPrimary
                        )
                        Text(
                            text = "Category: ${run.categoryName}  •  Attempts: ${run.attemptCount}",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                        Text(
                            text = "Splits: ${run.segments.size}  •  PB: $pbFormatted  •  Offset: ${
                                SpeedrunEngine.formatSignedStopwatch(run.offsetMs, showCentiseconds)
                            }",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                            color = HardcoreGold
                        )
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    run.segments.take(6).forEachIndexed { i, seg ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "${i + 1}. ${seg.name}",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = seg.pbSplitTimeMs?.let {
                                    CompanionProfileRules.formatSpeedrunTime(it, showCentiseconds)
                                } ?: "--:--",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                                color = TextSecondary
                            )
                        }
                    }
                    if (run.segments.size > 6) {
                        Text(
                            text = "+ ${run.segments.size - 6} more segments...",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextMuted
                        )
                    }
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("speedrun_import_cancel_button")
            ) {
                Text("Cancel")
            }
        },
        confirmButton = {
            Button(
                onClick = onApply,
                colors = ButtonDefaults.buttonColors(containerColor = CloudEmerald, contentColor = ObsidianDeck),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("speedrun_import_apply_button")
            ) {
                Text("Apply Import", fontWeight = FontWeight.Bold)
            }
        }
    )
}
