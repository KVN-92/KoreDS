package com.example.ui.dualscreen

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.Brightness6
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.service.CompanionMediaState
import com.example.service.CompanionNotificationItem
import com.example.system.DeviceQuickStatus
import com.example.system.SystemPermissionState
import com.example.system.VoiceSearchState
import com.example.ui.theme.CloudEmerald
import com.example.ui.theme.SoftcoreSky
import com.example.util.HapticHelper

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CompanionQuickStrip(
    permissionState: SystemPermissionState,
    deviceQuickStatus: DeviceQuickStatus,
    mediaState: CompanionMediaState,
    recentNotifications: List<CompanionNotificationItem>,
    showMediaAndTicker: Boolean,
    voiceSearchState: VoiceSearchState,
    modifier: Modifier = Modifier,
    hapticsEnabled: Boolean = true,
    showVoiceButton: Boolean = false,
    onOpenAllApps: () -> Unit,
    onVoiceSearchClick: () -> Unit,
    onBrightnessChanged: (Int) -> Unit,
    onRequestBrightnessPermission: () -> Unit,
    onBluetoothAction: () -> Unit,
    onMediaPrev: () -> Unit,
    onMediaPlayPause: () -> Unit,
    onMediaNext: () -> Unit,
    onDismissNotification: (String) -> Unit
) {
    val context = LocalContext.current

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        // Live Now Playing Media Controls (when Notification Access is granted & media is active)
        AnimatedVisibility(
            visible = showMediaAndTicker && permissionState.hasNotificationListenerAccess && mediaState.isActive
        ) {
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("companion_media_bar")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 10.dp, end = 4.dp, top = 2.dp, bottom = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.MusicNote,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = mediaState.title,
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (mediaState.artist.isNotBlank()) {
                            Text(
                                text = mediaState.artist,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    IconButton(
                        onClick = {
                            HapticHelper.performFocusTick(context, hapticsEnabled)
                            onMediaPrev()
                        },
                        modifier = Modifier.focusProperties { canFocus = false }
                    ) {
                        Icon(
                            imageVector = Icons.Default.SkipPrevious,
                            contentDescription = stringResource(R.string.companion_media_previous_cd),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(
                        onClick = {
                            HapticHelper.performFocusTick(context, hapticsEnabled)
                            onMediaPlayPause()
                        },
                        modifier = Modifier.focusProperties { canFocus = false }
                    ) {
                        Icon(
                            imageVector = if (mediaState.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                            contentDescription = stringResource(R.string.companion_media_play_pause_cd),
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    IconButton(
                        onClick = {
                            HapticHelper.performFocusTick(context, hapticsEnabled)
                            onMediaNext()
                        },
                        modifier = Modifier.focusProperties { canFocus = false }
                    ) {
                        Icon(
                            imageVector = Icons.Default.SkipNext,
                            contentDescription = stringResource(R.string.companion_media_next_cd),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }

        // Subtle Incoming Notification Ticker (newest non-ongoing alert)
        val latestNotif = recentNotifications.firstOrNull()
        AnimatedVisibility(
            visible = showMediaAndTicker && permissionState.hasNotificationListenerAccess && latestNotif != null
        ) {
            if (latestNotif != null) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, SoftcoreSky.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("companion_notification_ticker")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 10.dp, end = 4.dp, top = 2.dp, bottom = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Notifications,
                            contentDescription = null,
                            tint = SoftcoreSky,
                            modifier = Modifier.size(15.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${latestNotif.appLabel} • ${latestNotif.title}",
                                style = MaterialTheme.typography.labelSmall,
                                color = SoftcoreSky,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (latestNotif.text.isNotBlank()) {
                                Text(
                                    text = latestNotif.text,
                                    style = MaterialTheme.typography.bodySmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        IconButton(
                            onClick = {
                                HapticHelper.performFocusTick(context, hapticsEnabled)
                                onDismissNotification(latestNotif.key)
                            },
                            modifier = Modifier.focusProperties { canFocus = false }
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = stringResource(R.string.companion_ticker_dismiss_cd),
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }

        // Dedicated All Apps + optional Voice + Bluetooth Utility Bar (strictly touch-only)
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            FilledTonalButton(
                onClick = {
                    HapticHelper.performFocusTick(context, hapticsEnabled)
                    onOpenAllApps()
                },
                shape = CircleShape,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .focusProperties { canFocus = false }
                    .testTag("companion_all_apps_button")
            ) {
                Icon(Icons.Default.Apps, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.all_apps_button),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (showVoiceButton) {
                val isListening = voiceSearchState is VoiceSearchState.Listening
                OutlinedButton(
                    onClick = {
                        HapticHelper.performFocusTick(context, hapticsEnabled)
                        onVoiceSearchClick()
                    },
                    shape = CircleShape,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    border = BorderStroke(
                        1.dp,
                        if (isListening) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                    ),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .focusProperties { canFocus = false }
                        .testTag("companion_voice_search_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Mic,
                        contentDescription = stringResource(R.string.voice_search_cd),
                        tint = if (isListening) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = if (isListening) "Listening…" else "Voice",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            val btFirst = deviceQuickStatus.connectedBluetoothDevices.firstOrNull()
            val btLabel = when {
                !permissionState.hasBluetoothConnect -> stringResource(R.string.companion_bt_unlock)
                btFirst != null -> buildString {
                    append(btFirst.name.take(12))
                    if (btFirst.batteryPercent != null) {
                        append(" ${btFirst.batteryPercent}%")
                    }
                }
                else -> stringResource(R.string.companion_bt_none)
            }
            OutlinedButton(
                onClick = {
                    HapticHelper.performFocusTick(context, hapticsEnabled)
                    onBluetoothAction()
                },
                shape = CircleShape,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                border = BorderStroke(
                    1.dp,
                    if (btFirst != null) CloudEmerald.copy(alpha = 0.55f) else MaterialTheme.colorScheme.outline
                ),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .focusProperties { canFocus = false }
                    .testTag("companion_bluetooth_button")
            ) {
                Icon(
                    imageVector = Icons.Default.Bluetooth,
                    contentDescription = null,
                    tint = if (btFirst != null) CloudEmerald else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = btLabel,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        // Quick Brightness Slider Row
        Surface(
            color = MaterialTheme.colorScheme.surfaceVariant,
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Brightness6,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp)
                )
                if (permissionState.canWriteSystemSettings) {
                    val pct = ((deviceQuickStatus.brightnessLevel / 255f) * 100f).toInt().coerceIn(4, 100)
                    Slider(
                        value = deviceQuickStatus.brightnessLevel.toFloat().coerceIn(10f, 255f),
                        onValueChange = { onBrightnessChanged(it.toInt()) },
                        valueRange = 10f..255f,
                        colors = SliderDefaults.colors(
                            thumbColor = MaterialTheme.colorScheme.primary,
                            activeTrackColor = MaterialTheme.colorScheme.primary
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .focusProperties { canFocus = false }
                            .testTag("companion_brightness_slider")
                    )
                    Text(
                        text = "$pct%",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    Text(
                        text = "Screen Brightness",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedButton(
                        onClick = {
                            HapticHelper.performFocusTick(context, hapticsEnabled)
                            onRequestBrightnessPermission()
                        },
                        shape = CircleShape,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .focusProperties { canFocus = false }
                            .testTag("companion_brightness_unlock_button")
                    ) {
                        Text(
                            text = stringResource(R.string.companion_brightness_unlock),
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}
