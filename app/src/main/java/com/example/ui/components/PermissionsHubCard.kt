package com.example.ui.components

import android.Manifest
import android.content.Intent
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.Brightness6
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DoNotDisturbOn
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.QueryStats
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.SystemUpdateAlt
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.UserSettings
import com.example.feature.settings.LocalSettingsNavigator
import com.example.feature.settings.SettingsRowContainer
import com.example.feature.settings.settingsSubActionHighlight
import com.example.system.SystemPermissionState
import com.example.system.SystemPermissionsManager
import com.example.ui.theme.CloudEmerald
import com.example.ui.theme.HardcoreGold

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PermissionsHubCard(
    permissionState: SystemPermissionState,
    settings: UserSettings,
    permissionsManager: SystemPermissionsManager,
    onRefreshPermissions: () -> Unit,
    onSetPersistentSecondaryOverlay: (Boolean) -> Unit,
    onSetAutoGamingDnd: (Boolean) -> Unit,
    onSetShowCompanionTicker: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    showDualScreenPermissions: Boolean = true
) {
    val context = LocalContext.current
    val navigator = LocalSettingsNavigator.current
    val effectiveTotalCount = if (showDualScreenPermissions) {
        permissionState.totalCount
    } else {
        (permissionState.totalCount - 1).coerceAtLeast(1)
    }
    val effectiveGrantedCount = if (showDualScreenPermissions) {
        permissionState.grantedCount
    } else {
        (permissionState.grantedCount - if (permissionState.canDrawOverlays) 1 else 0).coerceAtLeast(0)
    }

    val settingsReturnLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        onRefreshPermissions()
    }

    val runtimePermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) {
        onRefreshPermissions()
    }

    fun launchSystemIntent(intent: Intent) {
        val launched = runCatching { settingsReturnLauncher.launch(intent) }.isSuccess
        if (!launched) {
            runCatching {
                context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp)
            .testTag("permissions_hub_card"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 6.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Default.Security,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = stringResource(R.string.settings_section_permissions_hub),
                        style = MaterialTheme.typography.titleLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Surface(
                    color = if (effectiveGrantedCount == effectiveTotalCount) {
                        CloudEmerald.copy(alpha = 0.18f)
                    } else {
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                    },
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(
                        1.dp,
                        if (effectiveGrantedCount == effectiveTotalCount) {
                            CloudEmerald.copy(alpha = 0.6f)
                        } else {
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                        }
                    )
                ) {
                    Text(
                        text = "$effectiveGrantedCount / $effectiveTotalCount READY",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (effectiveGrantedCount == effectiveTotalCount) {
                            CloudEmerald
                        } else {
                            MaterialTheme.colorScheme.primary
                        },
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                    )
                }
            }

            Text(
                text = stringResource(R.string.permissions_hub_subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            LinearProgressIndicator(
                progress = {
                    effectiveGrantedCount.toFloat() / effectiveTotalCount.coerceAtLeast(1).toFloat()
                },
                color = CloudEmerald,
                trackColor = MaterialTheme.colorScheme.surface,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
            )

            // Featured Default Home Launcher Action Row
            val requestDefaultHome = { launchSystemIntent(permissionsManager.createRequestHomeRoleIntent()) }
            val switchLauncher = { launchSystemIntent(permissionsManager.createSwitchHomeLauncherIntent()) }
            SideEffect {
                navigator?.registerAction("perm_default_home", 0, requestDefaultHome)
                navigator?.registerAction("perm_default_home", 1, switchLauncher)
            }
            SettingsRowContainer(rowId = "perm_default_home") { isFocused, subIdx, _ ->
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(
                        1.dp,
                        if (permissionState.isDefaultHome) {
                            CloudEmerald.copy(alpha = 0.55f)
                        } else {
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                        }
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Home,
                                    contentDescription = null,
                                    tint = if (permissionState.isDefaultHome) CloudEmerald else MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = stringResource(R.string.permission_home_title),
                                    style = MaterialTheme.typography.titleMedium
                                )
                            }
                            PermissionStatusPill(
                                granted = permissionState.isDefaultHome,
                                grantedLabel = stringResource(R.string.permission_status_active_home)
                            )
                        }
                        Text(
                            text = stringResource(R.string.permission_home_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Button(
                                onClick = requestDefaultHome,
                                modifier = Modifier
                                    .settingsSubActionHighlight(isFocused && subIdx == 0)
                                    .testTag("permission_set_default_home")
                            ) {
                                Icon(Icons.Default.Home, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(stringResource(R.string.permission_home_set_button))
                            }
                            OutlinedButton(
                                onClick = switchLauncher,
                                modifier = Modifier
                                    .settingsSubActionHighlight(isFocused && subIdx == 1)
                                    .testTag("permission_switch_launcher")
                            ) {
                                Text(stringResource(R.string.permission_home_switch_button))
                            }
                        }
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outline)

            // Individual Manual Permissions List
            PermissionActionRow(
                rowId = "perm_storage",
                icon = Icons.Default.FolderOpen,
                title = stringResource(R.string.permission_storage_title),
                description = stringResource(R.string.permission_storage_desc),
                granted = permissionState.hasAllFilesAccess,
                testTag = "perm_row_storage",
                onRequest = { launchSystemIntent(permissionsManager.createAllFilesIntent()) }
            )
            PermissionActionRow(
                rowId = "perm_install_apk",
                icon = Icons.Default.SystemUpdateAlt,
                title = stringResource(R.string.permission_install_title),
                description = stringResource(R.string.permission_install_desc),
                granted = permissionState.canInstallUnknownApps,
                testTag = "perm_row_install_apk",
                onRequest = { launchSystemIntent(permissionsManager.createInstallUnknownAppsIntent()) }
            )
            PermissionActionRow(
                rowId = "perm_usage_stats",
                icon = Icons.Default.QueryStats,
                title = stringResource(R.string.permission_usage_title),
                description = stringResource(R.string.permission_usage_desc),
                granted = permissionState.hasUsageStatsAccess,
                testTag = "perm_row_usage_stats",
                onRequest = { launchSystemIntent(permissionsManager.createUsageAccessIntent()) }
            )
            PermissionActionRow(
                rowId = "perm_notifications",
                icon = Icons.Default.NotificationsActive,
                title = stringResource(R.string.permission_notifications_title),
                description = stringResource(R.string.permission_notifications_desc),
                granted = permissionState.hasNotificationPermission,
                testTag = "perm_row_notifications",
                onRequest = {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                        !permissionState.hasNotificationPermission
                    ) {
                        runtimePermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    } else {
                        launchSystemIntent(permissionsManager.createNotificationSettingsIntent())
                    }
                }
            )
            PermissionActionRow(
                rowId = "perm_battery",
                icon = Icons.Default.BatteryChargingFull,
                title = stringResource(R.string.permission_battery_title),
                description = stringResource(R.string.permission_battery_desc),
                granted = permissionState.isIgnoringBatteryOptimizations,
                testTag = "perm_row_battery",
                onRequest = { launchSystemIntent(permissionsManager.createBatteryExemptionIntent()) }
            )
            if (showDualScreenPermissions) {
                PermissionActionRow(
                    rowId = "perm_overlay",
                    icon = Icons.Default.Layers,
                    title = stringResource(R.string.permission_overlay_title),
                    description = stringResource(R.string.permission_overlay_desc),
                    granted = permissionState.canDrawOverlays,
                    testTag = "perm_row_overlay",
                    onRequest = { launchSystemIntent(permissionsManager.createOverlayPermissionIntent()) }
                )
            }
            PermissionActionRow(
                rowId = "perm_dnd",
                icon = Icons.Default.DoNotDisturbOn,
                title = stringResource(R.string.permission_dnd_title),
                description = stringResource(R.string.permission_dnd_desc),
                granted = permissionState.hasDndPolicyAccess,
                testTag = "perm_row_dnd",
                onRequest = { launchSystemIntent(permissionsManager.createDndAccessIntent()) }
            )
            PermissionActionRow(
                rowId = "perm_brightness",
                icon = Icons.Default.Brightness6,
                title = stringResource(R.string.permission_brightness_title),
                description = stringResource(R.string.permission_brightness_desc),
                granted = permissionState.canWriteSystemSettings,
                testTag = "perm_row_brightness",
                onRequest = { launchSystemIntent(permissionsManager.createWriteSettingsIntent()) }
            )
            PermissionActionRow(
                rowId = "perm_bluetooth",
                icon = Icons.Default.Bluetooth,
                title = stringResource(R.string.permission_bluetooth_title),
                description = stringResource(R.string.permission_bluetooth_desc),
                granted = permissionState.hasBluetoothConnect,
                testTag = "perm_row_bluetooth",
                onRequest = {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                        !permissionState.hasBluetoothConnect
                    ) {
                        runtimePermissionLauncher.launch(Manifest.permission.BLUETOOTH_CONNECT)
                    } else {
                        launchSystemIntent(permissionsManager.createBluetoothSettingsIntent())
                    }
                }
            )
            PermissionActionRow(
                rowId = "perm_notification_listener",
                icon = Icons.Default.MusicNote,
                title = stringResource(R.string.permission_notif_listener_title),
                description = stringResource(R.string.permission_notif_listener_desc),
                granted = permissionState.hasNotificationListenerAccess,
                testTag = "perm_row_notification_listener",
                onRequest = { launchSystemIntent(permissionsManager.createNotificationListenerIntent()) }
            )
            PermissionActionRow(
                rowId = "perm_microphone",
                icon = Icons.Default.Mic,
                title = stringResource(R.string.permission_mic_title),
                description = stringResource(R.string.permission_mic_desc),
                granted = permissionState.hasRecordAudioPermission,
                testTag = "perm_row_microphone",
                onRequest = { runtimePermissionLauncher.launch(Manifest.permission.RECORD_AUDIO) }
            )
            PermissionActionRow(
                rowId = "perm_weather_location",
                icon = Icons.Default.LocationOn,
                title = "Weather Location",
                description = "Optional approximate GPS for the Home Weather widget.",
                granted = permissionState.hasCoarseLocationPermission,
                testTag = "perm_row_weather_location",
                onRequest = { runtimePermissionLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION) }
            )
            PermissionActionRow(
                rowId = "perm_calendar_read",
                icon = Icons.Default.Event,
                title = "Calendar Events",
                description = "Optional read-only access to show Android calendar events on Home.",
                granted = permissionState.hasReadCalendarPermission,
                testTag = "perm_row_calendar_read",
                onRequest = { runtimePermissionLauncher.launch(Manifest.permission.READ_CALENDAR) }
            )

            HorizontalDivider(color = MaterialTheme.colorScheme.outline)

            // Feature Behavior Toggles
            if (showDualScreenPermissions) {
                PermissionFeatureToggleRow(
                    rowId = "perm_toggle_persistent_overlay",
                    title = stringResource(R.string.toggle_persistent_overlay_title),
                    description = stringResource(R.string.toggle_persistent_overlay_desc),
                    checked = settings.persistentSecondaryOverlay,
                    testTag = "toggle_persistent_overlay",
                    onCheckedChange = { enable ->
                        if (enable && !permissionState.canDrawOverlays) {
                            launchSystemIntent(permissionsManager.createOverlayPermissionIntent())
                        }
                        onSetPersistentSecondaryOverlay(enable)
                    }
                )
            }
            PermissionFeatureToggleRow(
                rowId = "perm_toggle_auto_dnd",
                title = stringResource(R.string.toggle_auto_dnd_title),
                description = stringResource(R.string.toggle_auto_dnd_desc),
                checked = settings.autoGamingDnd,
                testTag = "toggle_auto_dnd",
                onCheckedChange = { enable ->
                    if (enable && !permissionState.hasDndPolicyAccess) {
                        launchSystemIntent(permissionsManager.createDndAccessIntent())
                    }
                    onSetAutoGamingDnd(enable)
                }
            )
            PermissionFeatureToggleRow(
                rowId = "perm_toggle_companion_ticker",
                title = "Quick Blade Notifications & Media",
                description = "Show Now Playing controls, notifications, and the right-edge light alert for the Quick Settings Blade.",
                checked = settings.showCompanionTicker,
                testTag = "toggle_companion_ticker",
                onCheckedChange = { enable ->
                    if (enable && !permissionState.hasNotificationListenerAccess) {
                        launchSystemIntent(permissionsManager.createNotificationListenerIntent())
                    }
                    onSetShowCompanionTicker(enable)
                }
            )
        }
    }
}

@Composable
private fun PermissionActionRow(
    rowId: String,
    icon: ImageVector,
    title: String,
    description: String,
    granted: Boolean,
    testTag: String,
    onRequest: () -> Unit
) {
    val navigator = LocalSettingsNavigator.current
    SideEffect {
        navigator?.registerAction(rowId, 0, onRequest)
    }
    SettingsRowContainer(rowId = rowId) { _, _, _ ->
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .testTag(testTag),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (granted) CloudEmerald else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (granted) {
                PermissionStatusPill(
                    granted = true,
                    grantedLabel = stringResource(R.string.permission_status_granted)
                )
            } else {
                FilledTonalButton(
                    onClick = onRequest,
                    modifier = Modifier.testTag("${testTag}_allow")
                ) {
                    Text(stringResource(R.string.permission_status_allow))
                }
            }
        }
    }
}

@Composable
private fun PermissionStatusPill(
    granted: Boolean,
    grantedLabel: String
) {
    val accent = if (granted) CloudEmerald else HardcoreGold
    Surface(
        color = accent.copy(alpha = 0.16f),
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.55f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (granted) {
                Icon(
                    imageVector = Icons.Default.CheckCircle,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(13.dp)
                )
            }
            Text(
                text = if (granted) grantedLabel else "REQUIRED",
                style = MaterialTheme.typography.labelSmall,
                color = accent
            )
        }
    }
}

@Composable
private fun PermissionFeatureToggleRow(
    rowId: String,
    title: String,
    description: String,
    checked: Boolean,
    testTag: String,
    onCheckedChange: (Boolean) -> Unit
) {
    val navigator = LocalSettingsNavigator.current
    SideEffect {
        navigator?.registerAction(rowId, 0) { onCheckedChange(!checked) }
    }
    SettingsRowContainer(rowId = rowId) { _, _, _ ->
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                Text(text = title, style = MaterialTheme.typography.titleSmall)
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                modifier = Modifier.testTag(testTag)
            )
        }
    }
}
