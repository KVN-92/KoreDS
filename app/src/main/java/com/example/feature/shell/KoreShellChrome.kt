package com.example.feature.shell

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.plugins.KoreTab
import com.example.core.plugins.KoreTabDescriptor
import com.example.system.DeviceQuickStatus
import com.example.ui.theme.CloudEmerald

@Composable
fun KoreTopDeckHeader(
    useHardwareDualScreen: Boolean,
    useSplitDualScreen: Boolean,
    swapActive: Boolean,
    overlayActive: Boolean,
    showHeaderAllAppsFallback: Boolean,
    deviceQuickStatus: DeviceQuickStatus,
    onOpenAllApps: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.background,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f, fill = false)
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .background(MaterialTheme.colorScheme.primary, CircleShape)
                )
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.titleLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                // Bluetooth pill & All Apps button appear in Single-Screen mode (Companion hosts them in Dual-Screen mode)
                val connectedBt = deviceQuickStatus.connectedBluetoothDevices.firstOrNull()
                if (showHeaderAllAppsFallback && connectedBt != null) {
                    Surface(
                        color = CloudEmerald.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, CloudEmerald.copy(alpha = 0.5f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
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
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                // Hide mode badge completely in Single-Screen mode; show strictly for active Dual-Screen postures
                val badgeText = when {
                    overlayActive -> stringResource(R.string.dual_screen_overlay_active)
                    useHardwareDualScreen && swapActive -> stringResource(R.string.dual_screen_swapped_hardware)
                    useSplitDualScreen && swapActive -> stringResource(R.string.dual_screen_swapped_split)
                    useHardwareDualScreen -> stringResource(R.string.dual_screen_hardware_active)
                    useSplitDualScreen -> stringResource(R.string.dual_screen_sim_active)
                    else -> null
                }
                if (badgeText != null) {
                    val badgeColor = when {
                        overlayActive || useHardwareDualScreen -> CloudEmerald
                        else -> MaterialTheme.colorScheme.primary
                    }
                    Surface(
                        color = badgeColor.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, badgeColor.copy(alpha = 0.5f)),
                        modifier = Modifier.testTag("header_display_mode_badge")
                    ) {
                        Text(
                            text = badgeText,
                            style = MaterialTheme.typography.labelSmall,
                            color = badgeColor,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                        )
                    }
                }

                if (showHeaderAllAppsFallback) {
                    IconButton(
                        onClick = onOpenAllApps,
                        modifier = Modifier.testTag("header_all_apps_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Apps,
                            contentDescription = stringResource(R.string.all_apps_button),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

/**
 * Compact, horizontally centered, wrap-content floating frosted page dock for landscape mode.
 *
 * - Floats over the top band with zero grid jump and slides cleanly out of view when hidden
 *   (leaving zero residual dots or handles).
 * - Active page: filled icon + crisp short title + electric cyan underline indicator.
 * - Inactive pages: icon-only in crisp black-and-white monochrome styling.
 * - LB / RB shoulder caps appear only in Controller Mode and hide cleanly in Touch Mode.
 */
@Composable
fun KoreLandscapeFloatingPageBar(
    tabs: List<KoreTabDescriptor>,
    currentTab: KoreTab,
    visible: Boolean,
    inputMode: ShellInputMode,
    onSelectTab: (KoreTab) -> Unit,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = visible,
        enter = slideInVertically(
            animationSpec = tween(durationMillis = 190),
            initialOffsetY = { fullHeight -> -fullHeight }
        ) + fadeIn(animationSpec = tween(durationMillis = 160)),
        exit = slideOutVertically(
            animationSpec = tween(durationMillis = 210),
            targetOffsetY = { fullHeight -> -fullHeight }
        ) + fadeOut(animationSpec = tween(durationMillis = 170)),
        modifier = modifier.fillMaxWidth()
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.Black.copy(alpha = 0.52f),
                            Color.Transparent
                        )
                    )
                )
                .padding(top = 4.dp, bottom = 8.dp, start = 12.dp, end = 12.dp),
            contentAlignment = Alignment.TopCenter
        ) {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.90f),
                shape = RoundedCornerShape(26.dp),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
                shadowElevation = 10.dp,
                modifier = Modifier.testTag("kore_landscape_top_page_bar")
            ) {
                Row(
                    modifier = Modifier
                        .padding(horizontal = 8.dp, vertical = 2.dp)
                        .animateContentSize(animationSpec = tween(durationMillis = 180)),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    AnimatedVisibility(
                        visible = inputMode == ShellInputMode.CONTROLLER,
                        enter = fadeIn(tween(150)) + expandHorizontally(tween(150)),
                        exit = fadeOut(tween(130)) + shrinkHorizontally(tween(130))
                    ) {
                        ShoulderCapBadge(
                            label = "LB",
                            modifier = Modifier.padding(end = 4.dp)
                        )
                    }

                    tabs.forEach { descriptor ->
                        val selected = currentTab == descriptor.tab
                        val fullLabel = stringResource(descriptor.labelRes)
                        Box(
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .widthIn(min = 48.dp)
                                .clip(RoundedCornerShape(20.dp))
                                .clickable(role = Role.Tab) { onSelectTab(descriptor.tab) }
                                .semantics { this.selected = selected }
                                .padding(horizontal = if (selected) 12.dp else 8.dp)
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
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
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
                                            Color.White.copy(alpha = 0.58f)
                                        },
                                        modifier = Modifier.size(19.dp)
                                    )
                                    if (selected) {
                                        Text(
                                            text = descriptor.shortLabel,
                                            style = MaterialTheme.typography.labelLarge.copy(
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
                                            .padding(top = 4.dp)
                                            .fillMaxWidth()
                                            .height(2.5.dp)
                                            .clip(RoundedCornerShape(99.dp))
                                            .background(MaterialTheme.colorScheme.primary)
                                    )
                                }
                            }
                        }
                    }

                    AnimatedVisibility(
                        visible = inputMode == ShellInputMode.CONTROLLER,
                        enter = fadeIn(tween(150)) + expandHorizontally(tween(150)),
                        exit = fadeOut(tween(130)) + shrinkHorizontally(tween(130))
                    ) {
                        ShoulderCapBadge(
                            label = "RB",
                            modifier = Modifier.padding(start = 4.dp)
                        )
                    }
                }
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
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f)),
        modifier = modifier
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = Color.White.copy(alpha = 0.85f),
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
        )
    }
}
