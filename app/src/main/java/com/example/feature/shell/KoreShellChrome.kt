package com.example.feature.shell

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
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
    sidePaneActive: Boolean,
    compactHeight: Boolean,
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
                .padding(
                    horizontal = 16.dp,
                    vertical = if (compactHeight) 6.dp else 10.dp
                ),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(if (compactHeight) 8.dp else 10.dp)
                        .background(MaterialTheme.colorScheme.primary, CircleShape)
                )
                if (compactHeight) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.app_name),
                            style = MaterialTheme.typography.titleLarge
                        )
                        Text(
                            text = stringResource(R.string.app_subtitle),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                } else {
                    Column {
                        Text(
                            text = stringResource(R.string.app_name),
                            style = MaterialTheme.typography.headlineMedium
                        )
                        Text(
                            text = stringResource(R.string.app_subtitle),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                // Bluetooth indicator moves strictly to Companion when Dual/Side-Pane is active (auto-restored in Single Mode)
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
                                color = CloudEmerald
                            )
                        }
                    }
                }

                val badgeText = when {
                    overlayActive -> stringResource(R.string.dual_screen_overlay_active)
                    useHardwareDualScreen && swapActive -> stringResource(R.string.dual_screen_swapped_hardware)
                    useSplitDualScreen && swapActive -> stringResource(R.string.dual_screen_swapped_split)
                    useHardwareDualScreen -> stringResource(R.string.dual_screen_hardware_active)
                    useSplitDualScreen -> stringResource(R.string.dual_screen_sim_active)
                    sidePaneActive -> stringResource(R.string.dual_screen_side_pane_active)
                    else -> stringResource(R.string.dual_screen_single_mode)
                }
                val badgeColor = when {
                    overlayActive || useHardwareDualScreen -> CloudEmerald
                    useSplitDualScreen || sidePaneActive -> MaterialTheme.colorScheme.primary
                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                }

                Surface(
                    color = badgeColor.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, badgeColor.copy(alpha = 0.5f))
                ) {
                    Text(
                        text = badgeText,
                        style = MaterialTheme.typography.labelSmall,
                        color = badgeColor,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                    )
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

@Composable
fun KoreNavigationRail(
    tabs: List<KoreTabDescriptor>,
    currentTab: KoreTab,
    compactHeight: Boolean,
    onSelectTab: (KoreTab) -> Unit
) {
    NavigationRail(
        containerColor = MaterialTheme.colorScheme.surface,
        modifier = Modifier
            .fillMaxHeight()
            .testTag("kore_navigation_rail")
    ) {
        Spacer(modifier = Modifier.height(if (compactHeight) 4.dp else 10.dp))

        tabs.forEach { descriptor ->
            val selected = currentTab == descriptor.tab
            NavigationRailItem(
                selected = selected,
                onClick = { onSelectTab(descriptor.tab) },
                icon = {
                    Icon(
                        imageVector = if (selected) descriptor.selectedIcon else descriptor.unselectedIcon,
                        contentDescription = stringResource(descriptor.labelRes)
                    )
                },
                label = if (!compactHeight) {
                    { Text(descriptor.railLabel, maxLines = 1) }
                } else null,
                colors = NavigationRailItemDefaults.colors(
                    selectedIconColor = MaterialTheme.colorScheme.onPrimary,
                    selectedTextColor = MaterialTheme.colorScheme.primary,
                    indicatorColor = MaterialTheme.colorScheme.primary
                ),
                modifier = Modifier.testTag(descriptor.testTag)
            )
        }
    }
}

@Composable
fun KoreBottomNavigationBar(
    tabs: List<KoreTabDescriptor>,
    currentTab: KoreTab,
    onSelectTab: (KoreTab) -> Unit
) {
    NavigationBar(
        containerColor = MaterialTheme.colorScheme.surface,
        tonalElevation = 0.dp,
        modifier = Modifier.testTag("kore_bottom_navigation_bar")
    ) {
        tabs.forEach { descriptor ->
            val selected = currentTab == descriptor.tab
            NavigationBarItem(
                selected = selected,
                onClick = { onSelectTab(descriptor.tab) },
                icon = {
                    Icon(
                        imageVector = if (selected) descriptor.selectedIcon else descriptor.unselectedIcon,
                        contentDescription = stringResource(descriptor.labelRes)
                    )
                },
                label = { Text(stringResource(descriptor.labelRes), maxLines = 1) },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = MaterialTheme.colorScheme.onPrimary,
                    selectedTextColor = MaterialTheme.colorScheme.primary,
                    indicatorColor = MaterialTheme.colorScheme.primary
                ),
                modifier = Modifier.testTag(descriptor.testTag)
            )
        }
    }
}
