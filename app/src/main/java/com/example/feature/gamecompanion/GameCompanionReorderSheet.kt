package com.example.feature.gamecompanion

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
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
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DragHandle
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.KoreCyan
import com.example.ui.theme.ObsidianDeck
import com.example.ui.theme.SlateCard
import com.example.ui.theme.SlateElevated
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

/**
 * Inline Game Companion Tab Customize & Reorder sheet.
 * Keeps Home locked at Slot 0 and lets the user toggle and reorder up to 4 custom tabs
 * per game using drag handles, Up/Down arrows, and toggle switches.
 */
@Composable
fun GameCompanionReorderSheet(
    gameTitle: String,
    enabledWidgets: List<GameCompanionWidget>,
    onToggleWidget: (GameCompanionWidget) -> Unit,
    onMoveWidget: (fromIndex: Int, toIndex: Int) -> Unit,
    onResetHomeOnly: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val disabledWidgets = remember(enabledWidgets) {
        GameCompanionWidget.entries.filter { it !in enabledWidgets }
    }
    val atMaxCapacity = enabledWidgets.size >= MAX_CUSTOM_COMPANION_TABS

    Surface(
        modifier = modifier
            .fillMaxSize()
            .testTag("companion_reorder_sheet"),
        color = ObsidianDeck.copy(alpha = 0.98f)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Customize Tabs",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = TextPrimary
                    )
                    Text(
                        text = "$gameTitle • ${enabledWidgets.size} / $MAX_CUSTOM_COMPANION_TABS custom tabs",
                        style = MaterialTheme.typography.bodySmall,
                        color = KoreCyan,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (enabledWidgets.isNotEmpty()) {
                    TextButton(
                        onClick = onResetHomeOnly,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("companion_reset_home_only_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.RestartAlt,
                            contentDescription = "Reset to Home only",
                            modifier = Modifier.size(18.dp),
                            tint = TextSecondary
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Home Only", color = TextSecondary)
                    }
                }

                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("companion_reorder_close_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Close tab editor",
                        tint = TextPrimary
                    )
                }
            }

            HorizontalDivider(color = HairlineBorder)

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Fixed Slot 0: Home tab (always locked first)
                item(key = "fixed_home_slot") {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = SlateCard,
                        border = BorderStroke(1.dp, KoreCyan.copy(alpha = 0.32f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Home,
                                contentDescription = "Home tab",
                                tint = KoreCyan,
                                modifier = Modifier.size(20.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Home (Always First)",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = TextPrimary
                                )
                                Text(
                                    text = "Summary, session clock, PB, Sleep & Return controls",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextMuted
                                )
                            }
                            Text(
                                text = "FIXED",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = KoreCyan
                            )
                        }
                    }
                }

                if (enabledWidgets.isNotEmpty()) {
                    item(key = "active_header") {
                        Text(
                            text = "ACTIVE CUSTOM TABS (${enabledWidgets.size} / $MAX_CUSTOM_COMPANION_TABS) — DRAG OR USE ARROWS",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = TextSecondary,
                            modifier = Modifier.padding(top = 4.dp, start = 2.dp)
                        )
                    }

                    itemsIndexed(
                        items = enabledWidgets,
                        key = { _, widget -> "active_${widget.id}" }
                    ) { index, widget ->
                        var dragDeltaY by remember(widget.id, index) { mutableFloatStateOf(0f) }

                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = SlateElevated,
                            border = BorderStroke(1.dp, KoreCyan.copy(alpha = 0.25f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .graphicsLayer { translationY = dragDeltaY.coerceIn(-48f, 48f) }
                                .testTag("companion_active_tab_row_${widget.id.lowercase()}")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 6.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                // Drag handle (48dp touch zone)
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .pointerInput(index, enabledWidgets.size) {
                                            detectDragGestures(
                                                onDragEnd = { dragDeltaY = 0f },
                                                onDragCancel = { dragDeltaY = 0f },
                                                onDrag = { change, dragAmount ->
                                                    change.consume()
                                                    dragDeltaY += dragAmount.y
                                                    val thresholdPx = 56f
                                                    if (dragDeltaY > thresholdPx && index < enabledWidgets.lastIndex) {
                                                        dragDeltaY = 0f
                                                        onMoveWidget(index, index + 1)
                                                    } else if (dragDeltaY < -thresholdPx && index > 0) {
                                                        dragDeltaY = 0f
                                                        onMoveWidget(index, index - 1)
                                                    }
                                                }
                                            )
                                        }
                                        .testTag("companion_drag_handle_${widget.id.lowercase()}"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.DragHandle,
                                        contentDescription = "Drag to reorder ${widget.label}",
                                        tint = TextSecondary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }

                                Icon(
                                    imageVector = companionWidgetIcon(widget),
                                    contentDescription = widget.label,
                                    tint = KoreCyan,
                                    modifier = Modifier.size(20.dp)
                                )

                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(horizontal = 6.dp)
                                ) {
                                    Text(
                                        text = "${index + 1}. ${widget.label}",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = widget.subtitle,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                IconButton(
                                    onClick = { onMoveWidget(index, index - 1) },
                                    enabled = index > 0,
                                    modifier = Modifier.testTag("companion_move_up_${widget.id.lowercase()}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.ArrowUpward,
                                        contentDescription = "Move ${widget.label} up",
                                        tint = if (index > 0) TextPrimary else TextMuted.copy(alpha = 0.35f),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }

                                IconButton(
                                    onClick = { onMoveWidget(index, index + 1) },
                                    enabled = index < enabledWidgets.lastIndex,
                                    modifier = Modifier.testTag("companion_move_down_${widget.id.lowercase()}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.ArrowDownward,
                                        contentDescription = "Move ${widget.label} down",
                                        tint = if (index < enabledWidgets.lastIndex) TextPrimary else TextMuted.copy(alpha = 0.35f),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }

                                Switch(
                                    checked = true,
                                    onCheckedChange = { onToggleWidget(widget) },
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = ObsidianDeck,
                                        checkedTrackColor = KoreCyan
                                    ),
                                    modifier = Modifier.testTag("companion_toggle_${widget.id.lowercase()}")
                                )
                            }
                        }
                    }
                }

                item(key = "available_header") {
                    Text(
                        text = if (atMaxCapacity) {
                            "AVAILABLE WIDGETS (MAX 4 REACHED — TURN ONE OFF TO SWAP)"
                        } else {
                            "AVAILABLE WIDGETS — TURN ON UP TO ${MAX_CUSTOM_COMPANION_TABS - enabledWidgets.size} MORE"
                        },
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = if (atMaxCapacity) Color(0xFFFFB020) else TextSecondary,
                        modifier = Modifier.padding(top = 6.dp, start = 2.dp)
                    )
                }

                itemsIndexed(
                    items = disabledWidgets,
                    key = { _, widget -> "available_${widget.id}" }
                ) { _, widget ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = SlateCard,
                        border = BorderStroke(1.dp, HairlineBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("companion_available_tab_row_${widget.id.lowercase()}")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = companionWidgetIcon(widget),
                                contentDescription = widget.label,
                                tint = if (atMaxCapacity) TextMuted else TextSecondary,
                                modifier = Modifier.size(20.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = widget.label,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = if (atMaxCapacity) TextMuted else TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = widget.subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextMuted,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Switch(
                                checked = false,
                                enabled = !atMaxCapacity,
                                onCheckedChange = { onToggleWidget(widget) },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = ObsidianDeck,
                                    checkedTrackColor = KoreCyan
                                ),
                                modifier = Modifier.testTag("companion_toggle_${widget.id.lowercase()}")
                            )
                        }
                    }
                }

                item(key = "bottom_spacer") {
                    Spacer(modifier = Modifier.height(8.dp))
                }
            }
        }
    }
}
