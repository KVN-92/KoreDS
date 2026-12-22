package com.example.feature.gamecompanion

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Gamepad
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.feature.settings.SettingsCard
import com.example.ui.theme.AlertCrimson
import com.example.ui.theme.CloudEmerald
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.HardcoreGold
import com.example.ui.theme.HardcoreGoldContainer
import com.example.ui.theme.KoreCyan
import com.example.ui.theme.ObsidianDeck
import com.example.ui.theme.SlateCard
import com.example.ui.theme.SlateElevated
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlin.math.roundToInt

/**
 * Speedrun Split Shortcuts & Plugged-In Keyboard customizer living exclusively inside
 * Settings -> Game Companion -> Speedrun.
 * Supports:
 * - Primary Start/Split + optional Undo, Skip, Pause, Reset bindings
 * - Controller buttons, LS/RS analog stick directions (Up/Down/Left/Right), 2-input chords (e.g. L3+R3), and physical keyboard keys
 * - Live collision warning naming conflicting KoreDS shortcuts or in-game controls with Save Anyway option
 * - Plugged-in external USB/BT keyboard auto-enable (defaults to Space/Backspace/S/P/R) + manual toggle
 * - Configurable 0ms-1000ms anti-bounce cooldown slider
 */
@Composable
fun SpeedrunShortcutsSettingsCard(
    shortcutsConfig: SpeedrunShortcutsConfig,
    captureState: ShortcutCaptureUiState,
    onUpdateConfig: ((SpeedrunShortcutsConfig) -> SpeedrunShortcutsConfig) -> Unit,
    onStartCapture: (SpeedrunShortcutAction) -> Unit,
    onCancelCapture: () -> Unit,
    onFeedManualToken: (SpeedrunInputToken) -> Unit,
    onCommitCapture: () -> Unit,
    onSaveConflictAnyway: () -> Unit,
    onDismissConflict: () -> Unit,
    onClearBinding: (SpeedrunShortcutAction) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth().testTag("settings_speedrun_shortcuts_card")) {
        SettingsCard(
            title = "Split Shortcuts & External Keyboard",
            icon = {
                Icon(
                    imageVector = Icons.Default.Gamepad,
                    contentDescription = "Split Shortcuts & External Keyboard",
                    tint = KoreCyan
                )
            }
        ) {
        // Keyboard status banner
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = if (captureState.isExternalKeyboardConnected) CloudEmerald.copy(alpha = 0.14f) else SlateElevated,
            border = BorderStroke(
                1.dp,
                if (captureState.isExternalKeyboardConnected) CloudEmerald else HairlineBorder
            ),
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
                    imageVector = Icons.Default.Keyboard,
                    contentDescription = "External keyboard status",
                    tint = if (captureState.isExternalKeyboardConnected) CloudEmerald else TextSecondary,
                    modifier = Modifier.size(20.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (captureState.isExternalKeyboardConnected) {
                            "Physical Keyboard Connected — Ready to Split"
                        } else {
                            "External Keyboard Auto-Detect Ready"
                        },
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = if (captureState.isExternalKeyboardConnected) CloudEmerald else TextPrimary
                    )
                    Text(
                        text = "Plug in any USB/Bluetooth keyboard to split with Space (Undo: Backspace, Skip: S, Pause: P, Reset: R), or rebind below. Controller shortcuts stay unassigned by default and never steal input from Screen 1 emulators.",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )
                }
            }
        }

        TweakSwitchRow(
            title = "Enable Speedrun Hotkeys",
            subtitle = "Keep speedrun keyboard & controller shortcuts active until toggled off",
            checked = shortcutsConfig.hotkeysEnabled,
            accentColor = KoreCyan,
            testTag = "settings_speedrun_hotkeys_master_switch",
            onCheckedChange = { enabled -> onUpdateConfig { it.copy(hotkeysEnabled = enabled) } }
        )

        TweakSwitchRow(
            title = "External Keyboard Splitting",
            subtitle = "Auto-activate Space / keyboard shortcuts whenever a USB or Bluetooth keyboard is connected",
            checked = shortcutsConfig.keyboardSplittingEnabled,
            accentColor = CloudEmerald,
            testTag = "settings_speedrun_keyboard_switch",
            onCheckedChange = { enabled -> onUpdateConfig { it.copy(keyboardSplittingEnabled = enabled) } }
        )

        TweakSliderRow(
            title = "Anti-Bounce Split Cooldown",
            valueLabel = "${shortcutsConfig.splitCooldownMs} ms",
            value = shortcutsConfig.splitCooldownMs.toFloat(),
            valueRange = 0f..1000f,
            accentColor = KoreCyan,
            testTag = "settings_speedrun_cooldown_slider",
            onValueChange = { raw ->
                val snapped = ((raw / 50f).roundToInt() * 50).coerceIn(0, 1000)
                onUpdateConfig { it.copy(splitCooldownMs = snapped) }
            }
        )

        // Active live press-to-capture box
        val capturingAction = captureState.activeAction
        if (capturingAction != null) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = KoreCyan.copy(alpha = 0.14f),
                border = BorderStroke(1.5.dp, KoreCyan),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("speedrun_shortcut_capture_panel")
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Listening for '${capturingAction.label}'...",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = KoreCyan
                    )
                    Text(
                        text = "Press any controller button, push Left/Right Analog Stick (Up/Down/Left/Right), press a keyboard key, or press 2 inputs to create a combo (e.g. L3 + R3).",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )

                    val draftDisplay = if (captureState.draftTokens.isEmpty()) {
                        "Waiting for input..."
                    } else {
                        SpeedrunShortcutBinding(captureState.draftTokens).displayFull()
                    }
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = SlateCard,
                        border = BorderStroke(1.dp, KoreCyan.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = draftDisplay,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.ExtraBold
                            ),
                            color = if (captureState.draftTokens.isEmpty()) TextMuted else HardcoreGold,
                            modifier = Modifier
                                .padding(horizontal = 12.dp, vertical = 10.dp)
                                .testTag("speedrun_shortcut_capture_draft_text")
                        )
                    }

                    // Quick touch-selectable analog stick direction buttons (also supports physical stick movement)
                    Text(
                        text = "OR TAP AN ANALOG STICK DIRECTION (CAN COMBINE WITH A BUTTON):",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = TextMuted
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(SpeedrunAnalogStick.RIGHT, SpeedrunAnalogStick.LEFT).forEach { stick ->
                            SpeedrunAnalogDirection.entries.forEach { dir ->
                                val tok = SpeedrunInputToken.analog(stick, dir)
                                OutlinedButton(
                                    onClick = { onFeedManualToken(tok) },
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("capture_analog_${stick.id.lowercase()}_${dir.id.lowercase()}")
                                ) {
                                    Text(tok.shortLabel(), fontFamily = FontFamily.Monospace, color = TextPrimary)
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(onClick = onCancelCapture, modifier = Modifier.heightIn(min = 48.dp)) {
                            Text("Cancel", color = TextSecondary)
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = onCommitCapture,
                            enabled = captureState.draftTokens.isNotEmpty(),
                            colors = ButtonDefaults.buttonColors(containerColor = KoreCyan, contentColor = ObsidianDeck),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("speedrun_shortcut_commit_button")
                        ) {
                            Text("Save Binding", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // Collision Warning Card (advisory with Save Anyway / Pick Different)
        val pendingConflict = captureState.pendingConflict
        if (pendingConflict != null) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = HardcoreGoldContainer,
                border = BorderStroke(1.5.dp, HardcoreGold),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("speedrun_shortcut_conflict_warning")
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Default.Warning, contentDescription = "Shortcut collision warning", tint = HardcoreGold, modifier = Modifier.size(20.dp))
                        Text(
                            text = "Possible Collision for '${pendingConflict.action.label}' (${pendingConflict.report.binding.displayBadge()})",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = HardcoreGold
                        )
                    }
                    pendingConflict.report.conflicts.forEach { reason ->
                        Text(
                            text = "• $reason",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextPrimary
                        )
                    }
                    Text(
                        text = "Avoid collisions with buttons you rely on during gameplay, or save anyway if you're sure.",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        OutlinedButton(
                            onClick = {
                                val act = pendingConflict.action
                                onDismissConflict()
                                onStartCapture(act)
                            },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("speedrun_conflict_pick_different_button")
                        ) {
                            Text("Pick Different")
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = onSaveConflictAnyway,
                            colors = ButtonDefaults.buttonColors(containerColor = HardcoreGold, contentColor = ObsidianDeck),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("speedrun_conflict_save_anyway_button")
                        ) {
                            Text("Save Anyway", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // Action binding rows (Start/Split primary + optional Undo, Skip, Pause, Reset)
        SpeedrunShortcutAction.entries.forEach { action ->
            val binding = shortcutsConfig.bindingFor(action)
            val isPrimary = action == SpeedrunShortcutAction.SPLIT
            val defaultKbName = SpeedrunInputToken.formatKeyCodeShort(action.defaultKeyboardKeyCode)
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = if (isPrimary) SlateElevated else SlateCard,
                border = BorderStroke(1.dp, if (isPrimary) KoreCyan.copy(alpha = 0.5f) else HairlineBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("speedrun_shortcut_row_${action.id}")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                        Text(
                            text = if (isPrimary) "${action.label} (Primary)" else "${action.label} (Optional)",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = if (isPrimary) KoreCyan else TextPrimary
                        )
                        val boundSummary = if (binding.isAssigned) {
                            "Bound: ${binding.displayFull()}"
                        } else if (shortcutsConfig.keyboardSplittingEnabled) {
                            "Controller: Unassigned  •  Keyboard: $defaultKbName"
                        } else {
                            "Unassigned"
                        }
                        Text(
                            text = boundSummary,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = if (binding.isAssigned) FontFamily.Monospace else FontFamily.Default
                            ),
                            color = if (binding.isAssigned) HardcoreGold else TextSecondary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        if (binding.isAssigned) {
                            OutlinedButton(
                                onClick = { onClearBinding(action) },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("speedrun_shortcut_clear_${action.id}")
                            ) {
                                Icon(Icons.Default.Clear, contentDescription = "Clear ${action.label}", tint = AlertCrimson, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(3.dp))
                                Text("Clear", color = AlertCrimson)
                            }
                        }
                        Button(
                            onClick = { onStartCapture(action) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isPrimary) KoreCyan else SlateElevated,
                                contentColor = if (isPrimary) ObsidianDeck else TextPrimary
                            ),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("speedrun_shortcut_rebind_${action.id}")
                        ) {
                            Text(if (binding.isAssigned) "Rebind" else "Bind", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
        }
    }
}
