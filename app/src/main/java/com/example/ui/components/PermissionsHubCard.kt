package com.example.ui.components

import android.Manifest
import android.content.Intent
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.UserSettings
import com.example.feature.settings.LocalSettingsNavigator
import com.example.feature.settings.SettingsAccent
import com.example.feature.settings.SettingsActionButton
import com.example.feature.settings.SettingsActionButtonStyle
import com.example.feature.settings.SettingsCard
import com.example.feature.settings.SettingsDivider
import com.example.feature.settings.SettingsFlatSwitchRow
import com.example.feature.settings.SettingsRowContainer
import com.example.feature.settings.SettingsStatusBadge
import com.example.feature.settings.SettingsSubsectionHeader
import com.example.system.SystemPermissionState
import com.example.system.SystemPermissionsManager
import com.example.ui.theme.CloudEmerald
import com.example.ui.theme.HardcoreGold
import com.example.ui.theme.SlateElevated
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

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
    val allReady = effectiveGrantedCount == effectiveTotalCount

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

    SettingsCard(
        title = stringResource(R.string.settings_section_permissions_hub),
        subtitle = stringResource(R.string.permissions_hub_subtitle),
        icon = {
            Icon(
                imageVector = Icons.Default.Security,
                contentDescription = null,
                tint = SettingsAccent
            )
        },
        trailing = {
            SettingsStatusBadge(
                text = "$effectiveGrantedCount / $effectiveTotalCount READY",
                accent = if (allReady) CloudEmerald else SettingsAccent
            )
        },
        modifier = modifier.testTag("permissions_hub_card")
    ) {
        LinearProgressIndicator(
            progress = {
                effectiveGrantedCount.toFloat() / effectiveTotalCount.coerceAtLeast(1).toFloat()
            },
            color = if (allReady) CloudEmerald else SettingsAccent,
            trackColor = SlateElevated,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp)
                .height(5.dp)
                .clip(RoundedCornerShape(999.dp))
        )

        // Featured Default Home Launcher Action Row (flat borderless unison layout)
        val requestDefaultHome = { launchSystemIntent(permissionsManager.createRequestHomeRoleIntent()) }
        val switchLauncher = { launchSystemIntent(permissionsManager.createSwitchHomeLauncherIntent()) }
        SideEffect {
            navigator?.registerAction("perm_default_home", 0, requestDefaultHome)
            navigator?.registerAction("perm_default_home", 1, switchLauncher)
        }
        SettingsRowContainer(rowId = "perm_default_home") { isFocused, subIdx, _ ->
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
                            tint = if (permissionState.isDefaultHome) CloudEmerald else SettingsAccent,
                            modifier = Modifier.size(19.dp)
                        )
                        Text(
                            text = stringResource(R.string.permission_home_title),
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = TextPrimary
                        )
                    }
                    PermissionStatusPill(
                        granted = permissionState.isDefaultHome,
                        grantedLabel = stringResource(R.string.permission_status_active_home),
                        notGrantedLabel = "Not Default"
                    )
                }
                Text(
                    text = stringResource(R.string.permission_home_desc),
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    SettingsActionButton(
                        label = stringResource(R.string.permission_home_set_button),
                        icon = Icons.Default.Home,
                        style = SettingsActionButtonStyle.PRIMARY,
                        isSubFocused = isFocused && subIdx == 0,
                        onClick = {
                            navigator?.focusRowById("perm_default_home")
                            requestDefaultHome()
                        },
                        modifier = Modifier.testTag("permission_set_default_home")
                    )
                    SettingsActionButton(
                        label = stringResource(R.string.permission_home_switch_button),
                        style = SettingsActionButtonStyle.SECONDARY,
                        isSubFocused = isFocused && subIdx == 1,
                        onClick = {
                            navigator?.focusRowById("perm_default_home")
                            switchLauncher()
                        },
                        modifier = Modifier.testTag("permission_switch_launcher")
                    )
                }
            }
        }

        SettingsDivider()
        SettingsSubsectionHeader("System Permissions")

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

        SettingsDivider()
        SettingsSubsectionHeader("Feature Behaviors")

        // Feature Behavior Toggles
        if (showDualScreenPermissions) {
            SettingsFlatSwitchRow(
                rowId = "perm_toggle_persistent_overlay",
                title = stringResource(R.string.toggle_persistent_overlay_title),
                subtitle = stringResource(R.string.toggle_persistent_overlay_desc),
                checked = settings.persistentSecondaryOverlay,
                switchTestTag = "toggle_persistent_overlay",
                onCheckedChange = { enable ->
                    if (enable && !permissionState.canDrawOverlays) {
                        launchSystemIntent(permissionsManager.createOverlayPermissionIntent())
                    }
                    onSetPersistentSecondaryOverlay(enable)
                }
            )
        }
        SettingsFlatSwitchRow(
            rowId = "perm_toggle_auto_dnd",
            title = stringResource(R.string.toggle_auto_dnd_title),
            subtitle = stringResource(R.string.toggle_auto_dnd_desc),
            checked = settings.autoGamingDnd,
            switchTestTag = "toggle_auto_dnd",
            onCheckedChange = { enable ->
                if (enable && !permissionState.hasDndPolicyAccess) {
                    launchSystemIntent(permissionsManager.createDndAccessIntent())
                }
                onSetAutoGamingDnd(enable)
            }
        )
        SettingsFlatSwitchRow(
            rowId = "perm_toggle_companion_ticker",
            title = "Quick Blade Notifications & Media",
            subtitle = "Show Now Playing controls, notifications, and the right-edge light alert for the Quick Settings Blade.",
            checked = settings.showCompanionTicker,
            switchTestTag = "toggle_companion_ticker",
            onCheckedChange = { enable ->
                if (enable && !permissionState.hasNotificationListenerAccess) {
                    launchSystemIntent(permissionsManager.createNotificationListenerIntent())
                }
                onSetShowCompanionTicker(enable)
            }
        )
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
    SettingsRowContainer(rowId = rowId) { isFocused, _, _ ->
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
                tint = if (granted) CloudEmerald else TextSecondary,
                modifier = Modifier.size(19.dp)
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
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
                SettingsActionButton(
                    label = stringResource(R.string.permission_status_allow),
                    style = SettingsActionButtonStyle.SECONDARY,
                    isSubFocused = isFocused,
                    onClick = {
                        navigator?.focusRowById(rowId)
                        onRequest()
                    },
                    modifier = Modifier.testTag("${testTag}_allow")
                )
            }
        }
    }
}

@Composable
private fun PermissionStatusPill(
    granted: Boolean,
    grantedLabel: String,
    notGrantedLabel: String = "REQUIRED"
) {
    SettingsStatusBadge(
        text = if (granted) grantedLabel else notGrantedLabel,
        accent = if (granted) CloudEmerald else HardcoreGold,
        icon = if (granted) Icons.Default.CheckCircle else null
    )
}
