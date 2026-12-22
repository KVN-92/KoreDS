package com.example.feature.shell

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.plugins.KoreTab
import com.example.core.plugins.KoreTabDescriptor
import com.example.system.DeviceQuickStatus
import com.example.ui.theme.CloudEmerald

@Immutable
data class HomeShelfActionSpec(
    val id: String,
    val label: String,
    val selected: Boolean = false,
    val icon: ImageVector? = null,
    val iconTint: Color? = null,
    val testTag: String? = null,
    val onClick: () -> Unit
)

/**
 * Permanent slim LB / RB top bar supporting up to 7 pages (Home, Library, Android, Cloud,
 * Trophies, Downloads, Settings) with scrollable overflow safety for narrow multi-window frames,
 * 48.dp minimum touch targets, and an active transfer indicator dot on Downloads.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun KoreUnifiedSlimTopBar(
    tabs: List<KoreTabDescriptor>,
    currentTab: KoreTab,
    inputMode: ShellInputMode,
    shelfActions: List<HomeShelfActionSpec>,
    focusedShelfIndex: Int?,
    pageBadgeText: String?,
    showSingleScreenUtilities: Boolean,
    deviceQuickStatus: DeviceQuickStatus,
    onSelectTab: (KoreTab) -> Unit,
    modifier: Modifier = Modifier,
    hasActiveDownloadsOrJobs: Boolean = false
) {
    val tabScrollState = rememberScrollState()

    Surface(
        color = MaterialTheme.colorScheme.background,
        modifier = modifier
            .fillMaxWidth()
            .testTag("kore_unified_slim_top_bar")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                // Left cluster: compact LB / Scrollable Page Tabs / RB
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .testTag("kore_landscape_top_page_bar")
                ) {
                    AnimatedVisibility(
                        visible = inputMode == ShellInputMode.CONTROLLER,
                        enter = fadeIn(tween(140)) + expandHorizontally(tween(140)),
                        exit = fadeOut(tween(120)) + shrinkHorizontally(tween(120))
                    ) {
                        ShoulderCapBadge(
                            label = "LB",
                            modifier = Modifier.padding(end = 2.dp)
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .horizontalScroll(tabScrollState)
                    ) {
                        tabs.forEach { descriptor ->
                            val selected = currentTab == descriptor.tab
                            val fullLabel = stringResource(descriptor.labelRes)
                            val bringIntoViewRequester = remember { BringIntoViewRequester() }
                            LaunchedEffect(selected) {
                                if (selected) {
                                    runCatching { bringIntoViewRequester.bringIntoView() }
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .bringIntoViewRequester(bringIntoViewRequester)
                                    .heightIn(min = 48.dp)
                                    .widthIn(min = 48.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable(role = Role.Tab) { onSelectTab(descriptor.tab) }
                                    .semantics { this.selected = selected }
                                    .padding(horizontal = if (selected) 10.dp else 6.dp)
                                    .testTag(descriptor.testTag),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(
                                    modifier = Modifier.width(IntrinsicSize.Max),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.TopEnd) {
                                            Icon(
                                                imageVector = if (selected) {
                                                    descriptor.selectedIcon
                                                } else {
                                                    descriptor.unselectedIcon
                                                },
                                                contentDescription = fullLabel,
                                                tint = if (selected) {
                                                    Color.White
                                                } else {
                                                    Color.White.copy(alpha = 0.56f)
                                                },
                                                modifier = Modifier.size(18.dp)
                                            )
                                            if (descriptor.tab == KoreTab.DOWNLOADS && hasActiveDownloadsOrJobs) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(6.dp)
                                                        .clip(CircleShape)
                                                        .background(CloudEmerald)
                                                        .testTag("tab_downloads_active_dot")
                                                )
                                            }
                                        }
                                        if (selected) {
                                            Text(
                                                text = descriptor.shortLabel,
                                                style = MaterialTheme.typography.labelMedium.copy(
                                                    fontWeight = FontWeight.SemiBold
                                                ),
                                                color = Color.White,
                                                maxLines = 1,
                                                softWrap = false,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                    if (selected) {
                                        Box(
                                            modifier = Modifier
                                                .padding(top = 3.dp)
                                                .fillMaxWidth()
                                                .height(2.dp)
                                                .clip(RoundedCornerShape(99.dp))
                                                .background(MaterialTheme.colorScheme.primary)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    AnimatedVisibility(
                        visible = inputMode == ShellInputMode.CONTROLLER,
                        enter = fadeIn(tween(140)) + expandHorizontally(tween(140)),
                        exit = fadeOut(tween(120)) + shrinkHorizontally(tween(120))
                    ) {
                        ShoulderCapBadge(
                            label = "RB",
                            modifier = Modifier.padding(start = 2.dp)
                        )
                    }
                }

                // Inline contextual shelf actions (when provided)
                if (shelfActions.isNotEmpty()) {
                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .height(20.dp)
                            .background(Color.White.copy(alpha = 0.14f))
                    )
                    val shelfScrollState = rememberScrollState()
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .horizontalScroll(shelfScrollState)
                            .testTag("library_shelves_strip"),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        shelfActions.forEachIndexed { index, action ->
                            val isControllerFocused = focusedShelfIndex == index
                            val bringIntoViewRequester = remember { BringIntoViewRequester() }
                            LaunchedEffect(isControllerFocused) {
                                if (isControllerFocused) {
                                    runCatching { bringIntoViewRequester.bringIntoView() }
                                }
                            }
                            SlimShelfActionPill(
                                action = action,
                                isControllerFocused = isControllerFocused,
                                modifier = Modifier.bringIntoViewRequester(bringIntoViewRequester)
                            )
                        }
                    }
                } else {
                    Spacer(modifier = Modifier.weight(1f))
                }

                // Trailing utility cluster: optional page badge & Single-Screen BT indicator
                if (pageBadgeText != null) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                        modifier = Modifier.testTag("home_console_page_badge")
                    ) {
                        Text(
                            text = pageBadgeText,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }

                val connectedBt = deviceQuickStatus.connectedBluetoothDevices.firstOrNull()
                if (showSingleScreenUtilities && connectedBt != null) {
                    Surface(
                        color = CloudEmerald.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, CloudEmerald.copy(alpha = 0.5f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Bluetooth,
                                contentDescription = null,
                                tint = CloudEmerald,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = connectedBt.batteryPercent?.let { "$it%" } ?: "BT",
                                style = MaterialTheme.typography.labelSmall,
                                color = CloudEmerald,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(Color.White.copy(alpha = 0.08f))
            )
        }
    }
}

@Composable
private fun SlimShelfActionPill(
    action: HomeShelfActionSpec,
    isControllerFocused: Boolean,
    modifier: Modifier = Modifier
) {
    val primary = MaterialTheme.colorScheme.primary
    val containerColor = when {
        isControllerFocused -> primary.copy(alpha = 0.24f)
        action.selected -> primary.copy(alpha = 0.16f)
        else -> MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.72f)
    }
    val borderColor = when {
        isControllerFocused -> primary
        action.selected -> primary.copy(alpha = 0.65f)
        else -> Color.White.copy(alpha = 0.14f)
    }
    val borderWidth = if (isControllerFocused) 2.dp else 1.dp
    val textColor = when {
        isControllerFocused || action.selected -> Color.White
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    Box(
        modifier = modifier
            .heightIn(min = 48.dp)
            .widthIn(min = 48.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = action.onClick)
            .semantics { this.selected = action.selected }
            .let { base -> if (action.testTag != null) base.testTag(action.testTag) else base },
        contentAlignment = Alignment.Center
    ) {
        Surface(
            color = containerColor,
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(borderWidth, borderColor)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                if (action.icon != null) {
                    Icon(
                        imageVector = action.icon,
                        contentDescription = null,
                        tint = action.iconTint ?: if (action.selected || isControllerFocused) primary else textColor,
                        modifier = Modifier.size(14.dp)
                    )
                }
                Text(
                    text = action.label,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = if (action.selected || isControllerFocused) FontWeight.SemiBold else FontWeight.Medium
                    ),
                    color = textColor,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun ShoulderCapBadge(
    label: String,
    modifier: Modifier = Modifier
) {
    Surface(
        color = Color.Black.copy(alpha = 0.55f),
        shape = RoundedCornerShape(7.dp),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f)),
        modifier = modifier
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = Color.White.copy(alpha = 0.85f),
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
        )
    }
}
