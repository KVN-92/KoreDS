package com.example.feature.gamecompanion

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.feature.settings.LocalSettingsNavigator
import com.example.feature.settings.SettingsAccent
import com.example.feature.settings.SettingsActionButton
import com.example.feature.settings.SettingsActionButtonStyle
import com.example.feature.settings.SettingsCard
import com.example.feature.settings.SettingsDivider
import com.example.feature.settings.SettingsOptionPill
import com.example.feature.settings.SettingsRowBehavior
import com.example.feature.settings.SettingsRowContainer
import com.example.feature.settings.SettingsRowSpec
import com.example.feature.settings.SettingsStatusBadge
import com.example.feature.settings.SettingsSubsectionHeader
import com.example.ui.theme.CloudEmerald
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.HardcoreGold
import com.example.ui.theme.HardcoreGoldContainer
import com.example.ui.theme.SlateCard
import com.example.ui.theme.SlateElevated
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlin.math.roundToInt

/**
 * Builds deterministic [SettingsRowSpec] entries matching every control inside
 * [SpeedrunShortcutsSettingsCard] so D-pad/stick + Confirm works across switches, cooldown,
 * live capture, collision recovery, and all 5 action bindings.
 */
fun buildSpeedrunShortcutsRowSpecs(
    shortcutsConfig: SpeedrunShortcutsConfig,
    captureState: ShortcutCaptureUiState,
    onUpdateConfig: ((SpeedrunShortcutsConfig) -> SpeedrunShortcutsConfig) -> Unit
): List<SettingsRowSpec> = buildList {
    add(
        SettingsRowSpec(
            "speedrun_hotkeys_master",
            SettingsRowBehavior.Toggle({ shortcutsConfig.hotkeysEnabled }) { enabled ->
                onUpdateConfig { it.copy(hotkeysEnabled = enabled) }
            }
        )
    )
    add(
        SettingsRowSpec(
            "speedrun_keyboard_splitting",
            SettingsRowBehavior.Toggle({ shortcutsConfig.keyboardSplittingEnabled }) { enabled ->
                onUpdateConfig { it.copy(keyboardSplittingEnabled = enabled) }
            }
        )
    )
    add(
        SettingsRowSpec(
            "speedrun_cooldown",
            SettingsRowBehavior.Stepper(
                onStepLeft = {
                    if (shortcutsConfig.splitCooldownMs > 0) {
                        val next = (shortcutsConfig.splitCooldownMs - 50).coerceIn(0, 1000)
                        onUpdateConfig { it.copy(splitCooldownMs = next) }
                        true
                    } else false
                },
                onStepRight = {
                    if (shortcutsConfig.splitCooldownMs < 1000) {
                        val next = (shortcutsConfig.splitCooldownMs + 50).coerceIn(0, 1000)
                        onUpdateConfig { it.copy(splitCooldownMs = next) }
                        true
                    } else false
                }
            )
        )
    )
    if (captureState.activeAction != null) {
        add(SettingsRowSpec("speedrun_capture_analog", SettingsRowBehavior.ActionGroup(subActionCount = 8)))
        add(SettingsRowSpec("speedrun_capture_actions", SettingsRowBehavior.ActionGroup(subActionCount = 2)))
    }
    if (captureState.pendingConflict != null) {
        add(SettingsRowSpec("speedrun_conflict_actions", SettingsRowBehavior.ActionGroup(subActionCount = 2)))
    }
    SpeedrunShortcutAction.entries.forEach { action ->
        val binding = shortcutsConfig.bindingFor(action)
        add(
            SettingsRowSpec(
                "speedrun_binding_${action.id}",
                SettingsRowBehavior.ActionGroup(subActionCount = if (binding.isAssigned) 2 else 1)
            )
        )
    }
}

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
    val navigator = LocalSettingsNavigator.current

    Column(modifier = modifier.fillMaxWidth().testTag("settings_speedrun_shortcuts_card")) {
        SettingsCard(
            title = "Split Shortcuts & External Keyboard",
            icon = {
                Icon(
                    imageVector = Icons.Default.Gamepad,
                    contentDescription = "Split Shortcuts & External Keyboard",
                    tint = SettingsAccent
                )
            },
            trailing = {
                SettingsStatusBadge(
                    text = if (captureState.isExternalKeyboardConnected) "KEYBOARD READY" else "AUTO-DETECT",
                    accent = if (captureState.isExternalKeyboardConnected) CloudEmerald else SettingsAccent,
                    icon = Icons.Default.Keyboard
                )
            }
        ) {
            Text(
                text = "Plug in any USB/Bluetooth keyboard to split with Space (Undo: Backspace, Skip: S, Pause: P, Reset: R), or rebind below. Controller shortcuts stay unassigned by default and never steal input from Screen 1 emulators.",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
                modifier = Modifier.padding(horizontal = 8.dp)
            )

            TweakSwitchRow(
                title = "Enable Speedrun Hotkeys",
                subtitle = "Keep speedrun keyboard & controller shortcuts active until toggled off",
                checked = shortcutsConfig.hotkeysEnabled,
                accentColor = SettingsAccent,
                testTag = "settings_speedrun_hotkeys_master_switch",
                rowId = "speedrun_hotkeys_master",
                onCheckedChange = { enabled -> onUpdateConfig { it.copy(hotkeysEnabled = enabled) } }
            )

            TweakSwitchRow(
                title = "External Keyboard Splitting",
                subtitle = "Auto-activate Space / keyboard shortcuts whenever a USB or Bluetooth keyboard is connected",
                checked = shortcutsConfig.keyboardSplittingEnabled,
                accentColor = SettingsAccent,
                testTag = "settings_speedrun_keyboard_switch",
                rowId = "speedrun_keyboard_splitting",
                onCheckedChange = { enabled -> onUpdateConfig { it.copy(keyboardSplittingEnabled = enabled) } }
            )

            TweakSliderRow(
                title = "Anti-Bounce Split Cooldown",
                valueLabel = "${shortcutsConfig.splitCooldownMs} ms",
                value = shortcutsConfig.splitCooldownMs.toFloat(),
                valueRange = 0f..1000f,
                accentColor = SettingsAccent,
                testTag = "settings_speedrun_cooldown_slider",
                rowId = "speedrun_cooldown",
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
                    color = SettingsAccent.copy(alpha = 0.12f),
                    border = BorderStroke(1.5.dp, SettingsAccent),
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
                            color = SettingsAccent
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
                            border = BorderStroke(1.dp, SettingsAccent.copy(alpha = 0.5f)),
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

                        Text(
                            text = "OR SELECT AN ANALOG STICK DIRECTION (CAN COMBINE WITH A BUTTON):",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = TextMuted
                        )
                        val analogTokens = listOf(SpeedrunAnalogStick.RIGHT, SpeedrunAnalogStick.LEFT).flatMap { stick ->
                            SpeedrunAnalogDirection.entries.map { dir -> stick to dir }
                        }
                        SettingsRowContainer(rowId = "speedrun_capture_analog") { isFocused, subIdx, _ ->
                            SideEffect {
                                analogTokens.forEachIndexed { idx, (stick, dir) ->
                                    navigator?.registerAction("speedrun_capture_analog", idx) {
                                        onFeedManualToken(SpeedrunInputToken.analog(stick, dir))
                                    }
                                }
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                analogTokens.forEachIndexed { idx, (stick, dir) ->
                                    val tok = SpeedrunInputToken.analog(stick, dir)
                                    SettingsOptionPill(
                                        label = tok.shortLabel(),
                                        selected = tok in captureState.draftTokens,
                                        isSubFocused = isFocused && subIdx == idx,
                                        onClick = {
                                            navigator?.focusRowById("speedrun_capture_analog")
                                            onFeedManualToken(tok)
                                        },
                                        modifier = Modifier.testTag("capture_analog_${stick.id.lowercase()}_${dir.id.lowercase()}")
                                    )
                                }
                            }
                        }

                        SettingsRowContainer(rowId = "speedrun_capture_actions") { isFocused, subIdx, _ ->
                            SideEffect {
                                navigator?.registerAction("speedrun_capture_actions", 0) { onCancelCapture() }
                                navigator?.registerAction("speedrun_capture_actions", 1) {
                                    if (captureState.draftTokens.isNotEmpty()) onCommitCapture()
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)
                            ) {
                                SettingsActionButton(
                                    label = "Cancel",
                                    style = SettingsActionButtonStyle.SECONDARY,
                                    isSubFocused = isFocused && subIdx == 0,
                                    onClick = {
                                        navigator?.focusRowById("speedrun_capture_actions")
                                        onCancelCapture()
                                    }
                                )
                                SettingsActionButton(
                                    label = "Save Binding",
                                    style = SettingsActionButtonStyle.PRIMARY,
                                    enabled = captureState.draftTokens.isNotEmpty(),
                                    isSubFocused = isFocused && subIdx == 1,
                                    onClick = {
                                        navigator?.focusRowById("speedrun_capture_actions")
                                        onCommitCapture()
                                    },
                                    modifier = Modifier.testTag("speedrun_shortcut_commit_button")
                                )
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
                        SettingsRowContainer(rowId = "speedrun_conflict_actions") { isFocused, subIdx, _ ->
                            val pickDifferent = {
                                val act = pendingConflict.action
                                onDismissConflict()
                                onStartCapture(act)
                            }
                            SideEffect {
                                navigator?.registerAction("speedrun_conflict_actions", 0, pickDifferent)
                                navigator?.registerAction("speedrun_conflict_actions", 1) { onSaveConflictAnyway() }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)
                            ) {
                                SettingsActionButton(
                                    label = "Pick Different",
                                    style = SettingsActionButtonStyle.SECONDARY,
                                    isSubFocused = isFocused && subIdx == 0,
                                    onClick = {
                                        navigator?.focusRowById("speedrun_conflict_actions")
                                        pickDifferent()
                                    },
                                    modifier = Modifier.testTag("speedrun_conflict_pick_different_button")
                                )
                                SettingsActionButton(
                                    label = "Save Anyway",
                                    style = SettingsActionButtonStyle.PRIMARY,
                                    accentColor = HardcoreGold,
                                    isSubFocused = isFocused && subIdx == 1,
                                    onClick = {
                                        navigator?.focusRowById("speedrun_conflict_actions")
                                        onSaveConflictAnyway()
                                    },
                                    modifier = Modifier.testTag("speedrun_conflict_save_anyway_button")
                                )
                            }
                        }
                    }
                }
            }

            SettingsDivider()
            SettingsSubsectionHeader("Action Bindings")

            // Action binding rows (Start/Split primary + optional Undo, Skip, Pause, Reset)
            SpeedrunShortcutAction.entries.forEach { action ->
                val binding = shortcutsConfig.bindingFor(action)
                val isPrimary = action == SpeedrunShortcutAction.SPLIT
                val defaultKbName = SpeedrunInputToken.formatKeyCodeShort(action.defaultKeyboardKeyCode)
                val rowId = "speedrun_binding_${action.id}"

                SettingsRowContainer(
                    rowId = rowId,
                    modifier = Modifier.testTag("speedrun_shortcut_row_${action.id}")
                ) { isFocused, subIdx, _ ->
                    SideEffect {
                        navigator?.registerAction(rowId, 0) { onStartCapture(action) }
                        if (binding.isAssigned) {
                            navigator?.registerAction(rowId, 1) { onClearBinding(action) }
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = if (isPrimary) "${action.label} (Primary)" else "${action.label} (Optional)",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = if (isPrimary) SettingsAccent else TextPrimary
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
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontFamily = if (binding.isAssigned) FontFamily.Monospace else FontFamily.Default
                                ),
                                color = if (binding.isAssigned) HardcoreGold else TextSecondary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            SettingsActionButton(
                                label = if (binding.isAssigned) "Rebind" else "Bind",
                                style = if (isPrimary) SettingsActionButtonStyle.PRIMARY else SettingsActionButtonStyle.SECONDARY,
                                isSubFocused = isFocused && subIdx == 0,
                                onClick = {
                                    navigator?.focusRowById(rowId)
                                    onStartCapture(action)
                                },
                                modifier = Modifier.testTag("speedrun_shortcut_rebind_${action.id}")
                            )
                            if (binding.isAssigned) {
                                SettingsActionButton(
                                    label = "Clear",
                                    icon = Icons.Default.Clear,
                                    style = SettingsActionButtonStyle.DANGER,
                                    isSubFocused = isFocused && subIdx == 1,
                                    onClick = {
                                        navigator?.focusRowById(rowId)
                                        onClearBinding(action)
                                    },
                                    modifier = Modifier.testTag("speedrun_shortcut_clear_${action.id}")
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
