package com.example.feature.gamecompanion

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.feature.settings.SettingsToggleSwitch
import com.example.ui.dualscreen.CompanionGlassTokens
import com.example.ui.dualscreen.CompanionIconPillButton
import com.example.ui.dualscreen.CompanionSlimPill
import com.example.ui.theme.HardcoreGold
import com.example.ui.theme.KoreCyan
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

/**
 * Floating Obsidian Console Glass sheet to customize and reorder up to 4 custom tabs
 * per game while keeping Home locked at Slot 0.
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
    val sheetShape = RoundedCornerShape(20.dp)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(CompanionGlassTokens.DeepScrim.copy(alpha = 0.62f))
            .clickable(
                indication = null,
                interactionSource = remember { MutableInteractionSource() },
                onClick = onDismiss
            )
            .padding(8.dp)
            .testTag("companion_reorder_sheet"),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = sheetShape,
            color = Color.Transparent,
            border = BorderStroke(
                width = 1.dp,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.16f),
                        KoreCyan.copy(alpha = 0.34f),
                        Color.White.copy(alpha = 0.06f)
                    )
                )
            ),
            shadowElevation = 18.dp,
            modifier = Modifier
                .fillMaxSize()
                .clip(sheetShape)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            CompanionGlassTokens.SheetTop,
                            CompanionGlassTokens.SheetBottom
                        )
                    ),
                    sheetShape
                )
                .clickable(
                    indication = null,
                    interactionSource = remember { MutableInteractionSource() },
                    onClick = {}
                )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Customize Tabs",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = TextPrimary
                        )
                        Text(
                            text = "$gameTitle • ${enabledWidgets.size}/$MAX_CUSTOM_COMPANION_TABS custom",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                            color = KoreCyan,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    if (enabledWidgets.isNotEmpty()) {
                        CompanionSlimPill(
                            label = "Home Only",
                            icon = Icons.Default.RestartAlt,
                            accentColor = TextSecondary,
                            contentColor = TextSecondary,
                            height = 28.dp,
                            onClick = onResetHomeOnly,
                            modifier = Modifier.testTag("companion_reset_home_only_button")
                        )
                    }

                    CompanionIconPillButton(
                        icon = Icons.Default.Close,
                        contentDescription = "Close tab editor",
                        tint = TextPrimary,
                        size = 30.dp,
                        iconSize = 16.dp,
                        onClick = onDismiss,
                        modifier = Modifier.testTag("companion_reorder_close_button")
                    )
                }

                HorizontalDivider(color = Color.White.copy(alpha = 0.08f))

                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    // Fixed Slot 0: Home tab
                    item(key = "fixed_home_slot") {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = CompanionGlassTokens.PanelTop.copy(alpha = 0.72f),
                            border = BorderStroke(1.dp, KoreCyan.copy(alpha = 0.30f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Default.Home, contentDescription = "Home tab", tint = KoreCyan, modifier = Modifier.size(17.dp))
                                Text(
                                    text = "Home (Always First)",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = TextPrimary,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = "FIXED",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 9.5.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        letterSpacing = 0.5.sp
                                    ),
                                    color = KoreCyan
                                )
                            }
                        }
                    }

                    if (enabledWidgets.isNotEmpty()) {
                        item(key = "active_header") {
                            Text(
                                text = "ACTIVE (${enabledWidgets.size}/$MAX_CUSTOM_COMPANION_TABS) • DRAG OR USE ARROWS",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.6.sp
                                ),
                                color = TextSecondary,
                                modifier = Modifier.padding(top = 2.dp, start = 2.dp)
                            )
                        }

                        itemsIndexed(
                            items = enabledWidgets,
                            key = { _, widget -> "active_${widget.id}" }
                        ) { index, widget ->
                            var dragDeltaY by remember(widget.id, index) { mutableFloatStateOf(0f) }

                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = CompanionGlassTokens.PanelTop.copy(alpha = 0.88f),
                                border = BorderStroke(1.dp, KoreCyan.copy(alpha = 0.28f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .graphicsLayer { translationY = dragDeltaY.coerceIn(-48f, 48f) }
                                    .testTag("companion_active_tab_row_${widget.id.lowercase()}")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 2.dp, end = 8.dp, top = 2.dp, bottom = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .pointerInput(index, enabledWidgets.size) {
                                                detectDragGestures(
                                                    onDragEnd = { dragDeltaY = 0f },
                                                    onDragCancel = { dragDeltaY = 0f },
                                                    onDrag = { change, dragAmount ->
                                                        change.consume()
                                                        dragDeltaY += dragAmount.y
                                                        val thresholdPx = 48f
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
                                        Icon(Icons.Default.DragHandle, contentDescription = "Drag to reorder ${widget.label}", tint = TextSecondary, modifier = Modifier.size(18.dp))
                                    }

                                    Icon(companionWidgetIcon(widget), contentDescription = widget.label, tint = KoreCyan, modifier = Modifier.size(17.dp))

                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .padding(horizontal = 4.dp)
                                    ) {
                                        Text(
                                            text = "${index + 1}. ${widget.label}",
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                            color = TextPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = widget.subtitle,
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                            color = TextSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }

                                    CompanionIconPillButton(
                                        icon = Icons.Default.ArrowUpward,
                                        contentDescription = "Move ${widget.label} up",
                                        enabled = index > 0,
                                        tint = TextPrimary,
                                        size = 26.dp,
                                        iconSize = 14.dp,
                                        onClick = { onMoveWidget(index, index - 1) },
                                        modifier = Modifier.testTag("companion_move_up_${widget.id.lowercase()}")
                                    )

                                    CompanionIconPillButton(
                                        icon = Icons.Default.ArrowDownward,
                                        contentDescription = "Move ${widget.label} down",
                                        enabled = index < enabledWidgets.lastIndex,
                                        tint = TextPrimary,
                                        size = 26.dp,
                                        iconSize = 14.dp,
                                        onClick = { onMoveWidget(index, index + 1) },
                                        modifier = Modifier.testTag("companion_move_down_${widget.id.lowercase()}")
                                    )

                                    SettingsToggleSwitch(
                                        checked = true,
                                        onCheckedChange = { onToggleWidget(widget) },
                                        accentColor = KoreCyan,
                                        modifier = Modifier.testTag("companion_toggle_${widget.id.lowercase()}")
                                    )
                                }
                            }
                        }
                    }

                    item(key = "available_header") {
                        Text(
                            text = if (atMaxCapacity) {
                                "AVAILABLE (MAX 4 REACHED — TOGGLE ONE OFF)"
                            } else {
                                "AVAILABLE — ADD UP TO ${MAX_CUSTOM_COMPANION_TABS - enabledWidgets.size} MORE"
                            },
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.6.sp
                            ),
                            color = if (atMaxCapacity) HardcoreGold else TextSecondary,
                            modifier = Modifier.padding(top = 4.dp, start = 2.dp)
                        )
                    }

                    itemsIndexed(
                        items = disabledWidgets,
                        key = { _, widget -> "available_${widget.id}" }
                    ) { _, widget ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = CompanionGlassTokens.PanelBottom.copy(alpha = 0.78f),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("companion_available_tab_row_${widget.id.lowercase()}")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = companionWidgetIcon(widget),
                                    contentDescription = widget.label,
                                    tint = if (atMaxCapacity) TextMuted else TextSecondary,
                                    modifier = Modifier.size(17.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = widget.label,
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                        color = if (atMaxCapacity) TextMuted else TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = widget.subtitle,
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                        color = TextMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                SettingsToggleSwitch(
                                    checked = false,
                                    enabled = !atMaxCapacity,
                                    onCheckedChange = { onToggleWidget(widget) },
                                    accentColor = KoreCyan,
                                    modifier = Modifier.testTag("companion_toggle_${widget.id.lowercase()}")
                                )
                            }
                        }
                    }

                    item(key = "bottom_spacer") {
                        Spacer(modifier = Modifier.height(4.dp))
                    }
                }
            }
        }
    }
}
