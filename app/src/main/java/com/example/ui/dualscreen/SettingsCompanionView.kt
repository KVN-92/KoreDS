package com.example.ui.dualscreen

import android.view.KeyEvent
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.local.FaceButtonLayout
import com.example.data.local.UserSettings
import com.example.feature.settings.SettingsGuideCatalog
import com.example.feature.shell.SettingsCategory
import com.example.system.ControllerTesterState
import com.example.system.SystemPermissionState
import com.example.ui.theme.CloudEmerald
import com.example.ui.theme.HardcoreGold
import com.example.ui.theme.ScrapeLavender
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.util.HapticHelper

/**
 * Zero-Scroll Obsidian Settings Companion View & Compact Schematic Controller Tester.
 */
@Composable
fun SettingsCompanionView(
    activeCategory: SettingsCategory,
    focusedSettingRowId: String?,
    settings: UserSettings,
    permissionState: SystemPermissionState,
    controllerTesterState: ControllerTesterState,
    hapticsEnabled: Boolean,
    onTogglePadTestCapture: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    if (controllerTesterState.isCapturing) {
        ActiveControllerTesterCompanion(
            buttonLayout = settings.buttonLayout,
            controllerTesterState = controllerTesterState,
            hapticsEnabled = hapticsEnabled,
            onStopCapture = {
                HapticHelper.performFocusTick(context, hapticsEnabled)
                onTogglePadTestCapture(false)
            },
            modifier = modifier
        )
        return
    }

    val guide = remember(
        activeCategory,
        focusedSettingRowId,
        settings,
        permissionState,
        controllerTesterState.isCapturing
    ) {
        SettingsGuideCatalog.resolve(
            activeCategory = activeCategory,
            focusedRowId = focusedSettingRowId,
            settings = settings,
            permissionState = permissionState,
            isControllerTesting = controllerTesterState.isCapturing
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(14.dp))
            .testTag("companion_settings_telemetry")
    ) {
        BlurredArtworkBackdrop(artModel = null, accentColor = ScrapeLavender)

        AnimatedContent(
            targetState = guide,
            transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(140)) },
            label = "settings_companion_guide",
            modifier = Modifier
                .fillMaxSize()
                .padding(4.dp)
        ) { entry ->
            CompanionGlassCard(
                accentColor = ScrapeLavender,
                borderAccentAlpha = 0.34f,
                contentPadding = PaddingValues(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("companion_settings_guide")
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(7.dp),
                            color = ScrapeLavender.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, ScrapeLavender.copy(alpha = 0.38f)),
                            modifier = Modifier.size(22.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Info,
                                    contentDescription = null,
                                    tint = ScrapeLavender,
                                    modifier = Modifier.size(13.dp)
                                )
                            }
                        }
                        Text(
                            text = entry.categoryLabel.uppercase(),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.8.sp
                            ),
                            color = ScrapeLavender,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    if (!entry.currentValue.isNullOrBlank()) {
                        Surface(
                            color = ScrapeLavender.copy(alpha = 0.16f),
                            shape = CircleShape,
                            border = BorderStroke(1.dp, ScrapeLavender.copy(alpha = 0.45f))
                        ) {
                            Text(
                                text = entry.currentValue,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                }

                Text(
                    text = entry.title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = Color.White,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                HorizontalDivider(color = Color.White.copy(alpha = 0.08f))

                Text(
                    text = entry.description,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontSize = 12.sp,
                        lineHeight = 18.sp
                    ),
                    color = TextPrimary.copy(alpha = 0.88f),
                    maxLines = 5,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )

                if (!entry.tip.isNullOrBlank()) {
                    Surface(
                        color = HardcoreGold.copy(alpha = 0.09f),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, HardcoreGold.copy(alpha = 0.28f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                            horizontalArrangement = Arrangement.spacedBy(7.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(
                                imageVector = Icons.Default.Lightbulb,
                                contentDescription = null,
                                tint = HardcoreGold,
                                modifier = Modifier
                                    .padding(top = 1.dp)
                                    .size(14.dp)
                            )
                            Text(
                                text = entry.tip,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 10.5.sp,
                                    lineHeight = 15.sp
                                ),
                                color = TextPrimary.copy(alpha = 0.85f),
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ActiveControllerTesterCompanion(
    buttonLayout: FaceButtonLayout,
    controllerTesterState: ControllerTesterState,
    hapticsEnabled: Boolean,
    onStopCapture: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(14.dp))
            .testTag("companion_settings_telemetry")
    ) {
        BlurredArtworkBackdrop(artModel = null, accentColor = ScrapeLavender)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(4.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            CompanionGlassCard(
                accentColor = ScrapeLavender,
                borderAccentAlpha = 0.55f,
                contentPadding = PaddingValues(10.dp),
                verticalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .testTag("companion_controller_tester_card")
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "CONTROLLER TESTER",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.7.sp
                        ),
                        color = ScrapeLavender
                    )
                    Surface(
                        shape = CircleShape,
                        color = CloudEmerald.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, CloudEmerald.copy(alpha = 0.40f))
                    ) {
                        Text(
                            text = controllerTesterState.lastButtonLabel ?: "Press any button",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = CloudEmerald,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                }

                // Triggers row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    PadKeyChip("L2", KeyEvent.KEYCODE_BUTTON_L2 in controllerTesterState.pressedKeyCodes, Modifier.weight(1f))
                    PadKeyChip("L1", KeyEvent.KEYCODE_BUTTON_L1 in controllerTesterState.pressedKeyCodes, Modifier.weight(1f))
                    PadKeyChip("R1", KeyEvent.KEYCODE_BUTTON_R1 in controllerTesterState.pressedKeyCodes, Modifier.weight(1f))
                    PadKeyChip("R2", KeyEvent.KEYCODE_BUTTON_R2 in controllerTesterState.pressedKeyCodes, Modifier.weight(1f))
                }

                // D-pad / Center / Face buttons schematic row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        PadKeyDot("↑", KeyEvent.KEYCODE_DPAD_UP in controllerTesterState.pressedKeyCodes)
                        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                            PadKeyDot("←", KeyEvent.KEYCODE_DPAD_LEFT in controllerTesterState.pressedKeyCodes)
                            PadKeyDot("→", KeyEvent.KEYCODE_DPAD_RIGHT in controllerTesterState.pressedKeyCodes)
                        }
                        PadKeyDot("↓", KeyEvent.KEYCODE_DPAD_DOWN in controllerTesterState.pressedKeyCodes)
                    }

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            PadKeyChip("SEL", KeyEvent.KEYCODE_BUTTON_SELECT in controllerTesterState.pressedKeyCodes)
                            PadKeyChip("STRT", KeyEvent.KEYCODE_BUTTON_START in controllerTesterState.pressedKeyCodes)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            PadKeyChip("L3", KeyEvent.KEYCODE_BUTTON_THUMBL in controllerTesterState.pressedKeyCodes)
                            PadKeyChip("R3", KeyEvent.KEYCODE_BUTTON_THUMBR in controllerTesterState.pressedKeyCodes)
                        }
                    }

                    val topLabel = if (buttonLayout == FaceButtonLayout.NINTENDO) "X" else "Y"
                    val leftLabel = if (buttonLayout == FaceButtonLayout.NINTENDO) "Y" else "X"
                    val rightLabel = if (buttonLayout == FaceButtonLayout.NINTENDO) "A" else "B"
                    val bottomLabel = if (buttonLayout == FaceButtonLayout.NINTENDO) "B" else "A"

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        PadKeyDot(topLabel, KeyEvent.KEYCODE_BUTTON_Y in controllerTesterState.pressedKeyCodes)
                        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                            PadKeyDot(leftLabel, KeyEvent.KEYCODE_BUTTON_X in controllerTesterState.pressedKeyCodes)
                            PadKeyDot(rightLabel, KeyEvent.KEYCODE_BUTTON_B in controllerTesterState.pressedKeyCodes)
                        }
                        PadKeyDot(bottomLabel, KeyEvent.KEYCODE_BUTTON_A in controllerTesterState.pressedKeyCodes)
                    }
                }

                // Dual stick gauges row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    PadStickGauge("L-STICK", controllerTesterState.leftStickX, controllerTesterState.leftStickY)
                    PadStickGauge("R-STICK", controllerTesterState.rightStickX, controllerTesterState.rightStickY)
                }

                Text(
                    text = stringResource(R.string.companion_pad_test_active),
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = TextMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            CompanionSlimPill(
                label = stringResource(R.string.companion_pad_test_stop),
                icon = Icons.Default.Stop,
                containerColor = HardcoreGold,
                contentColor = Color.Black,
                accentColor = HardcoreGold,
                height = 38.dp,
                onClick = onStopCapture,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("companion_pad_test_toggle")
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
        shape = RoundedCornerShape(7.dp),
        color = if (pressed) ScrapeLavender else CompanionGlassTokens.SegmentedTrack.copy(alpha = 0.85f),
        border = BorderStroke(
            1.dp,
            if (pressed) ScrapeLavender else Color.White.copy(alpha = 0.14f)
        ),
        modifier = modifier.heightIn(min = 24.dp)
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 10.sp,
                    fontWeight = if (pressed) FontWeight.ExtraBold else FontWeight.SemiBold
                ),
                color = if (pressed) Color.Black else TextPrimary,
                maxLines = 1,
                softWrap = false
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
    val accent = ScrapeLavender
    val ringColor = Color.White.copy(alpha = 0.22f)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Canvas(modifier = Modifier.size(26.dp)) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val radius = (size.minDimension / 2f) - 2.dp.toPx()
            drawCircle(
                color = if (active) accent else ringColor,
                radius = radius,
                center = center,
                style = Stroke(width = 1.4.dp.toPx())
            )
            val dot = Offset(
                x = center.x + axisX.coerceIn(-1f, 1f) * (radius * 0.65f),
                y = center.y + axisY.coerceIn(-1f, 1f) * (radius * 0.65f)
            )
            drawCircle(
                color = if (active) accent else Color.White.copy(alpha = 0.55f),
                radius = 3.5.dp.toPx(),
                center = dot
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 10.sp,
                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
            ),
            color = if (active) accent else TextSecondary,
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
        color = if (pressed) ScrapeLavender else CompanionGlassTokens.SegmentedTrack.copy(alpha = 0.85f),
        border = BorderStroke(
            1.dp,
            if (pressed) ScrapeLavender else Color.White.copy(alpha = 0.14f)
        ),
        modifier = Modifier.size(24.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 10.sp,
                    fontWeight = if (pressed) FontWeight.ExtraBold else FontWeight.SemiBold
                ),
                color = if (pressed) Color.Black else TextPrimary
            )
        }
    }
}
