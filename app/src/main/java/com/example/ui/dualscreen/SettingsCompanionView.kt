package com.example.ui.dualscreen

import android.view.KeyEvent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.Stroke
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.BatteryStd
import androidx.compose.material.icons.filled.DeviceThermostat
import androidx.compose.material.icons.filled.Gamepad
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.FaceButtonLayout
import com.example.system.AppRefreshRate
import com.example.system.ControllerTesterState
import com.example.system.HardwareTelemetrySnapshot
import com.example.feature.library.LocalLibraryStats
import com.example.ui.components.formatBytes
import com.example.ui.theme.CloudEmerald
import com.example.ui.theme.HardcoreGold
import com.example.ui.theme.SoftcoreSky
import com.example.util.HapticHelper
import java.util.Locale

/**
 * Zero-redundancy Settings Companion View.
 * Displays live Hardware Telemetry (battery, thermal °C, active vs. target Hz, display mode),
 * `/ROMs` Storage Volume Meter, and a live interactive Controller Tester that only captures
 * physical gamepad events once the user taps "Start Pad Test" in the bottom thumb zone.
 */
@Composable
fun SettingsCompanionView(
    telemetry: HardwareTelemetrySnapshot,
    libraryStats: LocalLibraryStats,
    targetRefreshRate: AppRefreshRate,
    hardwareSecondaryConnected: Boolean,
    swapScreensActive: Boolean,
    buttonLayout: FaceButtonLayout,
    controllerTesterState: ControllerTesterState,
    hapticsEnabled: Boolean,
    onTogglePadTestCapture: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    Column(
        modifier = modifier
            .fillMaxSize()
            .testTag("companion_settings_telemetry"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Live Hardware Telemetry Grid
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    TelemetryTile(
                        icon = if (telemetry.isCharging) Icons.Default.BatteryChargingFull else Icons.Default.BatteryStd,
                        label = if (telemetry.isCharging) "CHARGING" else "BATTERY",
                        value = "${telemetry.batteryPercent}%",
                        accent = if (telemetry.batteryPercent <= 15) MaterialTheme.colorScheme.error else CloudEmerald,
                        modifier = Modifier.weight(1f)
                    )
                    TelemetryTile(
                        icon = Icons.Default.DeviceThermostat,
                        label = "THERMAL",
                        value = String.format(Locale.US, "%.1f°C", telemetry.batteryTempCelsius),
                        accent = if (telemetry.batteryTempCelsius >= 41f) HardcoreGold else SoftcoreSky,
                        modifier = Modifier.weight(1f)
                    )
                    TelemetryTile(
                        icon = Icons.Default.Speed,
                        label = "PANEL HZ",
                        value = "${telemetry.activeRefreshHz} / ${targetRefreshRate.hz}",
                        accent = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1.15f)
                    )
                }

                // Active Hardware Link Badge
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 7.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "AYN Thor Dual-Display Link",
                            style = MaterialTheme.typography.labelMedium
                        )
                        Text(
                            text = when {
                                hardwareSecondaryConnected && swapScreensActive -> "HARDWARE • SWAPPED"
                                hardwareSecondaryConnected -> "HARDWARE • CONNECTED"
                                swapScreensActive -> "SPLIT • SWAPPED"
                                else -> "SPLIT DUAL-SCREEN"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = if (hardwareSecondaryConnected) CloudEmerald else MaterialTheme.colorScheme.primary
                        )
                    }
                }

                // /ROMs Storage Volume Meter
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("companion_storage_meter")
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Storage,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = stringResource(R.string.companion_storage_meter_title),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Text(
                                text = "${formatBytes(telemetry.storageFreeBytes)} free",
                                style = MaterialTheme.typography.labelSmall,
                                color = CloudEmerald
                            )
                        }
                        LinearProgressIndicator(
                            progress = { telemetry.storageUsedFraction },
                            color = if (telemetry.storageUsedFraction > 0.88f) {
                                HardcoreGold
                            } else {
                                MaterialTheme.colorScheme.primary
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Text(
                            text = "${formatBytes(telemetry.storageUsedBytes)} used of ${formatBytes(telemetry.storageTotalBytes)} • ${libraryStats.totalGames} ROMs (${formatBytes(libraryStats.totalRomBytes)})",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // Interactive Controller Tester Diagram
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(
                        1.dp,
                        if (controllerTesterState.isCapturing) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.outline
                        }
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("companion_controller_tester_card")
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "CONTROLLER TESTER",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (controllerTesterState.isCapturing) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                            Text(
                                text = if (controllerTesterState.isCapturing) {
                                    "CAPTURING • ${controllerTesterState.lastButtonLabel ?: "Press any button"}"
                                } else {
                                    controllerTesterState.lastButtonLabel ?: "Idle"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = if (controllerTesterState.isCapturing) CloudEmerald else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        // Top Shoulders (L2 / L1 / R1 / R2)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            PadKeyChip(
                                label = "L2",
                                pressed = KeyEvent.KEYCODE_BUTTON_L2 in controllerTesterState.pressedKeyCodes,
                                modifier = Modifier.weight(1f)
                            )
                            PadKeyChip(
                                label = "L1",
                                pressed = KeyEvent.KEYCODE_BUTTON_L1 in controllerTesterState.pressedKeyCodes,
                                modifier = Modifier.weight(1f)
                            )
                            PadKeyChip(
                                label = "R1",
                                pressed = KeyEvent.KEYCODE_BUTTON_R1 in controllerTesterState.pressedKeyCodes,
                                modifier = Modifier.weight(1f)
                            )
                            PadKeyChip(
                                label = "R2",
                                pressed = KeyEvent.KEYCODE_BUTTON_R2 in controllerTesterState.pressedKeyCodes,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        // Mid Deck: D-Pad Left | Center System Keys | Face Diamond Right
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // D-Pad Cluster
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                PadKeyDot(
                                    label = "↑",
                                    pressed = KeyEvent.KEYCODE_DPAD_UP in controllerTesterState.pressedKeyCodes
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                    PadKeyDot(
                                        label = "←",
                                        pressed = KeyEvent.KEYCODE_DPAD_LEFT in controllerTesterState.pressedKeyCodes
                                    )
                                    PadKeyDot(
                                        label = "→",
                                        pressed = KeyEvent.KEYCODE_DPAD_RIGHT in controllerTesterState.pressedKeyCodes
                                    )
                                }
                                PadKeyDot(
                                    label = "↓",
                                    pressed = KeyEvent.KEYCODE_DPAD_DOWN in controllerTesterState.pressedKeyCodes
                                )
                            }

                            // Center System Keys (SEL / START / L3 / R3)
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    PadKeyChip(
                                        label = "SEL",
                                        pressed = KeyEvent.KEYCODE_BUTTON_SELECT in controllerTesterState.pressedKeyCodes
                                    )
                                    PadKeyChip(
                                        label = "STRT",
                                        pressed = KeyEvent.KEYCODE_BUTTON_START in controllerTesterState.pressedKeyCodes
                                    )
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    PadKeyChip(
                                        label = "L3",
                                        pressed = KeyEvent.KEYCODE_BUTTON_THUMBL in controllerTesterState.pressedKeyCodes
                                    )
                                    PadKeyChip(
                                        label = "R3",
                                        pressed = KeyEvent.KEYCODE_BUTTON_THUMBR in controllerTesterState.pressedKeyCodes
                                    )
                                }
                            }

                            // Face Button Diamond (adapts cleanly to Nintendo vs Xbox layout)
                            val topLabel = if (buttonLayout == FaceButtonLayout.NINTENDO) "X" else "Y"
                            val leftLabel = if (buttonLayout == FaceButtonLayout.NINTENDO) "Y" else "X"
                            val rightLabel = if (buttonLayout == FaceButtonLayout.NINTENDO) "A" else "B"
                            val bottomLabel = if (buttonLayout == FaceButtonLayout.NINTENDO) "B" else "A"

                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                PadKeyDot(
                                    label = topLabel,
                                    pressed = KeyEvent.KEYCODE_BUTTON_Y in controllerTesterState.pressedKeyCodes
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                    PadKeyDot(
                                        label = leftLabel,
                                        pressed = KeyEvent.KEYCODE_BUTTON_X in controllerTesterState.pressedKeyCodes
                                    )
                                    PadKeyDot(
                                        label = rightLabel,
                                        pressed = KeyEvent.KEYCODE_BUTTON_B in controllerTesterState.pressedKeyCodes
                                    )
                                }
                                PadKeyDot(
                                    label = bottomLabel,
                                    pressed = KeyEvent.KEYCODE_BUTTON_A in controllerTesterState.pressedKeyCodes
                                )
                            }
                        }

                        // Live Analog Stick Telemetry (drives from both Virtual Thor and hardware sticks)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            PadStickGauge(
                                label = "L-STICK",
                                axisX = controllerTesterState.leftStickX,
                                axisY = controllerTesterState.leftStickY
                            )
                            PadStickGauge(
                                label = "R-STICK",
                                axisX = controllerTesterState.rightStickX,
                                axisY = controllerTesterState.rightStickY
                            )
                        }

                        Text(
                            text = if (controllerTesterState.isCapturing) {
                                stringResource(R.string.companion_pad_test_active)
                            } else {
                                stringResource(R.string.companion_pad_test_idle)
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
            }
            BottomScrollFade(modifier = Modifier.align(Alignment.BottomCenter))
        }

        // Bottom Thumb-Zone Explicit Start / Stop Pad Test Pill
        CompanionThumbPillButton(
            text = if (controllerTesterState.isCapturing) {
                stringResource(R.string.companion_pad_test_stop)
            } else {
                stringResource(R.string.companion_pad_test_start)
            },
            icon = if (controllerTesterState.isCapturing) Icons.Default.Stop else Icons.Default.Gamepad,
            hapticsEnabled = hapticsEnabled,
            onClick = {
                HapticHelper.performFocusTick(context, hapticsEnabled)
                onTogglePadTestCapture(!controllerTesterState.isCapturing)
            },
            containerColor = if (controllerTesterState.isCapturing) {
                HardcoreGold
            } else {
                MaterialTheme.colorScheme.primary
            },
            contentColor = Color.Black,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("companion_pad_test_toggle")
        )
    }
}

@Composable
private fun TelemetryTile(
    icon: ImageVector,
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.4f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(13.dp)
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = accent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun PadKeyChip(
    label: String,
    pressed: Boolean,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = if (pressed) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.surface
        },
        border = BorderStroke(
            1.dp,
            if (pressed) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
        ),
        modifier = modifier.heightIn(min = 28.dp)
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = if (pressed) {
                    MaterialTheme.colorScheme.onPrimary
                } else {
                    MaterialTheme.colorScheme.onBackground
                }
            )
        }
    }
}

@Composable
private fun PadStickGauge(
    label: String,
    axisX: Float,
    axisY: Float
) {
    val active = kotlin.math.hypot(axisX.toDouble(), axisY.toDouble()) > 0.12
    val primary = MaterialTheme.colorScheme.primary
    val outline = MaterialTheme.colorScheme.outline
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Canvas(modifier = Modifier.size(28.dp)) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val radius = (size.minDimension / 2f) - 2.dp.toPx()
            drawCircle(
                color = if (active) primary else outline,
                radius = radius,
                center = center,
                style = Stroke(width = 1.4.dp.toPx())
            )
            val dot = Offset(
                x = center.x + axisX.coerceIn(-1f, 1f) * (radius * 0.65f),
                y = center.y + axisY.coerceIn(-1f, 1f) * (radius * 0.65f)
            )
            drawCircle(
                color = if (active) primary else Color.White.copy(alpha = 0.5f),
                radius = 4.dp.toPx(),
                center = dot
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (active) primary else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            softWrap = false
        )
    }
}


@Composable
private fun PadKeyDot(
    label: String,
    pressed: Boolean
) {
    Surface(
        shape = CircleShape,
        color = if (pressed) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.surface
        },
        border = BorderStroke(
            1.dp,
            if (pressed) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
        ),
        modifier = Modifier.size(28.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = if (pressed) {
                    MaterialTheme.colorScheme.onPrimary
                } else {
                    MaterialTheme.colorScheme.onBackground
                }
            )
        }
    }
}
