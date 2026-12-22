package com.example.feature.gamecompanion

import android.content.Context
import android.hardware.input.InputManager
import android.view.InputDevice
import android.view.KeyEvent
import android.view.MotionEvent
import androidx.compose.runtime.Immutable
import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.abs

enum class SpeedrunShortcutAction(
    val id: String,
    val label: String,
    val description: String,
    val defaultKeyboardKeyCode: Int
) {
    SPLIT(
        id = "split",
        label = "Start / Split",
        description = "Starts the timer or splits / records a lap",
        defaultKeyboardKeyCode = KeyEvent.KEYCODE_SPACE
    ),
    UNDO(
        id = "undo",
        label = "Undo Split",
        description = "Reverses the last recorded or skipped split",
        defaultKeyboardKeyCode = KeyEvent.KEYCODE_DEL
    ),
    SKIP(
        id = "skip",
        label = "Skip Segment",
        description = "Skips the active segment without recording a time",
        defaultKeyboardKeyCode = KeyEvent.KEYCODE_S
    ),
    PAUSE(
        id = "pause",
        label = "Pause / Resume",
        description = "Pauses or resumes the active speedrun stopwatch",
        defaultKeyboardKeyCode = KeyEvent.KEYCODE_P
    ),
    RESET(
        id = "reset",
        label = "Reset Run",
        description = "Resets the stopwatch (asks confirmation mid-run)",
        defaultKeyboardKeyCode = KeyEvent.KEYCODE_R
    )
}

enum class SpeedrunAnalogStick(val id: String, val shortLabel: String) {
    LEFT("LS", "LS"),
    RIGHT("RS", "RS")
}

enum class SpeedrunAnalogDirection(val id: String, val arrow: String, val label: String) {
    UP("UP", "↑", "Up"),
    DOWN("DOWN", "↓", "Down"),
    LEFT("LEFT", "←", "Left"),
    RIGHT("RIGHT", "→", "Right")
}

/**
 * Single bindable hardware input token: either an Android KeyEvent keyCode (controller button
 * or physical keyboard key) OR an analog stick cardinal direction (LS/RS Up/Down/Left/Right).
 */
@Immutable
data class SpeedrunInputToken(
    val keyCode: Int? = null,
    val stick: SpeedrunAnalogStick? = null,
    val direction: SpeedrunAnalogDirection? = null
) {
    val isValid: Boolean
        get() = keyCode != null || (stick != null && direction != null)

    val isAnalog: Boolean
        get() = stick != null && direction != null

    val isKeyboardKey: Boolean
        get() = keyCode != null && !KeyEvent.isGamepadButton(keyCode) && keyCode !in DPAD_KEY_CODES

    fun shortLabel(): String = when {
        stick != null && direction != null -> "${stick.shortLabel} ${direction.arrow}"
        keyCode != null -> formatKeyCodeShort(keyCode)
        else -> "?"
    }

    fun fullLabel(): String = when {
        stick != null && direction != null -> "${stick.shortLabel} ${direction.label}"
        keyCode != null -> formatKeyCodeShort(keyCode)
        else -> "Unassigned"
    }

    fun serialize(): String = when {
        stick != null && direction != null -> "ANALOG:${stick.id}:${direction.id}"
        keyCode != null -> "KEY:$keyCode"
        else -> ""
    }

    companion object {
        private val DPAD_KEY_CODES = setOf(
            KeyEvent.KEYCODE_DPAD_UP,
            KeyEvent.KEYCODE_DPAD_DOWN,
            KeyEvent.KEYCODE_DPAD_LEFT,
            KeyEvent.KEYCODE_DPAD_RIGHT,
            KeyEvent.KEYCODE_DPAD_CENTER
        )

        fun key(keyCode: Int): SpeedrunInputToken = SpeedrunInputToken(keyCode = keyCode)

        fun analog(stick: SpeedrunAnalogStick, direction: SpeedrunAnalogDirection): SpeedrunInputToken =
            SpeedrunInputToken(stick = stick, direction = direction)

        fun deserialize(raw: String): SpeedrunInputToken? {
            val clean = raw.trim()
            return when {
                clean.startsWith("KEY:") -> clean.removePrefix("KEY:").toIntOrNull()?.let { key(it) }
                clean.startsWith("ANALOG:") -> {
                    val parts = clean.removePrefix("ANALOG:").split(':')
                    if (parts.size != 2) return null
                    val stick = SpeedrunAnalogStick.entries.firstOrNull { it.id == parts[0] } ?: return null
                    val dir = SpeedrunAnalogDirection.entries.firstOrNull { it.id == parts[1] } ?: return null
                    analog(stick, dir)
                }
                else -> null
            }
        }

        fun formatKeyCodeShort(keyCode: Int): String = when (keyCode) {
            KeyEvent.KEYCODE_BUTTON_A -> "A"
            KeyEvent.KEYCODE_BUTTON_B -> "B"
            KeyEvent.KEYCODE_BUTTON_X -> "X"
            KeyEvent.KEYCODE_BUTTON_Y -> "Y"
            KeyEvent.KEYCODE_BUTTON_L1 -> "L1"
            KeyEvent.KEYCODE_BUTTON_R1 -> "R1"
            KeyEvent.KEYCODE_BUTTON_L2 -> "L2"
            KeyEvent.KEYCODE_BUTTON_R2 -> "R2"
            KeyEvent.KEYCODE_BUTTON_THUMBL -> "L3"
            KeyEvent.KEYCODE_BUTTON_THUMBR -> "R3"
            KeyEvent.KEYCODE_BUTTON_START -> "Start"
            KeyEvent.KEYCODE_BUTTON_SELECT -> "Select"
            KeyEvent.KEYCODE_BUTTON_MODE -> "Mode"
            KeyEvent.KEYCODE_DPAD_UP -> "D-Up"
            KeyEvent.KEYCODE_DPAD_DOWN -> "D-Down"
            KeyEvent.KEYCODE_DPAD_LEFT -> "D-Left"
            KeyEvent.KEYCODE_DPAD_RIGHT -> "D-Right"
            KeyEvent.KEYCODE_SPACE -> "SPACE"
            KeyEvent.KEYCODE_ENTER, KeyEvent.KEYCODE_NUMPAD_ENTER -> "ENTER"
            KeyEvent.KEYCODE_DEL -> "BKSP"
            KeyEvent.KEYCODE_TAB -> "TAB"
            KeyEvent.KEYCODE_ESCAPE -> "ESC"
            else -> {
                val name = KeyEvent.keyCodeToString(keyCode)
                    .removePrefix("KEYCODE_")
                    .replace("BUTTON_", "")
                    .replace('_', ' ')
                name.ifBlank { "Key $keyCode" }
            }
        }
    }
}

/**
 * A binding consisting of 1 input token OR a 2-input chord/combo (e.g. L3 + R3, or L2 + RS ↑).
 */
@Immutable
data class SpeedrunShortcutBinding(
    val tokens: List<SpeedrunInputToken> = emptyList()
) {
    val isAssigned: Boolean get() = tokens.isNotEmpty()
    val isCombo: Boolean get() = tokens.size >= 2

    fun normalized(): SpeedrunShortcutBinding =
        SpeedrunShortcutBinding(tokens.filter { it.isValid }.distinct().take(2))

    fun displayBadge(): String =
        normalized().tokens.joinToString("+") { it.shortLabel() }

    fun displayFull(): String =
        if (!isAssigned) "Unassigned" else normalized().tokens.joinToString(" + ") { it.fullLabel() }

    fun matchesExact(activeTokens: Set<SpeedrunInputToken>): Boolean {
        val norm = normalized().tokens
        if (norm.isEmpty()) return false
        return norm.all { it in activeTokens }
    }

    companion object {
        val UNASSIGNED = SpeedrunShortcutBinding(emptyList())

        fun single(token: SpeedrunInputToken): SpeedrunShortcutBinding =
            SpeedrunShortcutBinding(listOf(token)).normalized()

        fun combo(first: SpeedrunInputToken, second: SpeedrunInputToken): SpeedrunShortcutBinding =
            SpeedrunShortcutBinding(listOf(first, second)).normalized()
    }
}

/**
 * Persisted Speedrun Shortcuts configuration stored in KorePreferences.
 * Controller bindings default unassigned; external keyboard splitting auto-enables on USB/BT connect.
 */
@Immutable
data class SpeedrunShortcutsConfig(
    val hotkeysEnabled: Boolean = true,
    val keyboardSplittingEnabled: Boolean = true,
    val splitCooldownMs: Int = 400,
    val bindings: Map<SpeedrunShortcutAction, SpeedrunShortcutBinding> = emptyMap()
) {
    fun bindingFor(action: SpeedrunShortcutAction): SpeedrunShortcutBinding =
        bindings[action]?.normalized() ?: SpeedrunShortcutBinding.UNASSIGNED

    fun withBinding(action: SpeedrunShortcutAction, binding: SpeedrunShortcutBinding): SpeedrunShortcutsConfig {
        val norm = binding.normalized()
        val updated = bindings.toMutableMap()
        if (norm.isAssigned) updated[action] = norm else updated.remove(action)
        return copy(bindings = updated)
    }

    /**
     * Returns the badge label to display on the live Split button (e.g. "RS ↑", "L3+R3", or "SPACE").
     */
    fun activeSplitBadge(isExternalKeyboardConnected: Boolean): String? {
        if (!hotkeysEnabled) return null
        val custom = bindingFor(SpeedrunShortcutAction.SPLIT)
        if (custom.isAssigned) return custom.displayBadge()
        if (keyboardSplittingEnabled && isExternalKeyboardConnected) {
            return SpeedrunInputToken.formatKeyCodeShort(SpeedrunShortcutAction.SPLIT.defaultKeyboardKeyCode)
        }
        return null
    }

    fun toJson(): String {
        val root = JSONObject()
        root.put("hotkeysEnabled", hotkeysEnabled)
        root.put("keyboardSplittingEnabled", keyboardSplittingEnabled)
        root.put("splitCooldownMs", splitCooldownMs.coerceIn(0, 1000))
        val mapObj = JSONObject()
        for ((action, binding) in bindings) {
            val arr = JSONArray()
            binding.normalized().tokens.forEach { arr.put(it.serialize()) }
            if (arr.length() > 0) mapObj.put(action.id, arr)
        }
        root.put("bindings", mapObj)
        return root.toString()
    }

    companion object {
        val DEFAULT = SpeedrunShortcutsConfig()

        fun fromJson(raw: String?): SpeedrunShortcutsConfig {
            if (raw.isNullOrBlank()) return DEFAULT
            return runCatching {
                val root = JSONObject(raw)
                val mapObj = root.optJSONObject("bindings")
                val parsed = mutableMapOf<SpeedrunShortcutAction, SpeedrunShortcutBinding>()
                if (mapObj != null) {
                    for (action in SpeedrunShortcutAction.entries) {
                        val arr = mapObj.optJSONArray(action.id) ?: continue
                        val tokens = buildList {
                            for (i in 0 until arr.length()) {
                                SpeedrunInputToken.deserialize(arr.optString(i, ""))?.let(::add)
                            }
                        }
                        if (tokens.isNotEmpty()) {
                            parsed[action] = SpeedrunShortcutBinding(tokens).normalized()
                        }
                    }
                }
                SpeedrunShortcutsConfig(
                    hotkeysEnabled = root.optBoolean("hotkeysEnabled", true),
                    keyboardSplittingEnabled = root.optBoolean("keyboardSplittingEnabled", true),
                    splitCooldownMs = root.optInt("splitCooldownMs", 400).coerceIn(0, 1000),
                    bindings = parsed
                )
            }.getOrDefault(DEFAULT)
        }
    }
}

@Immutable
data class ShortcutConflictReport(
    val binding: SpeedrunShortcutBinding,
    val conflicts: List<String>
) {
    val hasConflicts: Boolean get() = conflicts.isNotEmpty()
}

/**
 * Inspects a candidate Speedrun shortcut binding for collisions against:
 * 1) Other bound Speedrun actions
 * 2) KoreDS launcher shortcuts
 * 3) Common in-game emulator controls
 * Always advisory — lets users choose "Save Anyway" or "Pick Different".
 */
object SpeedrunShortcutConflictChecker {

    fun inspect(
        targetAction: SpeedrunShortcutAction,
        candidate: SpeedrunShortcutBinding,
        currentConfig: SpeedrunShortcutsConfig
    ): ShortcutConflictReport {
        val norm = candidate.normalized()
        if (!norm.isAssigned) return ShortcutConflictReport(norm, emptyList())
        val conflicts = mutableListOf<String>()

        // 1. Collisions with other Speedrun actions
        for (other in SpeedrunShortcutAction.entries) {
            if (other == targetAction) continue
            val existing = currentConfig.bindingFor(other)
            if (existing.isAssigned && existing.tokens.toSet() == norm.tokens.toSet()) {
                conflicts += "Already assigned to Speedrun '${other.label}'"
            }
        }

        // 2. Single-token collisions with KoreDS launcher shortcuts & common gameplay buttons
        if (!norm.isCombo) {
            val token = norm.tokens.first()
            if (token.keyCode != null) {
                koredsShortcutDescription(token.keyCode)?.let { desc ->
                    conflicts += "KoreDS shortcut: $desc"
                }
                commonGameplayDescription(token.keyCode)?.let { desc ->
                    conflicts += "Common in-game control: $desc"
                }
            } else if (token.stick == SpeedrunAnalogStick.LEFT) {
                conflicts += "Common in-game & KoreDS navigation: Left Analog Stick movement"
            }
        } else {
            // 2-input combo check: warn gently if both inputs are primary face/d-pad buttons used together
            val allCoreGameplay = norm.tokens.all { tok ->
                tok.keyCode in setOf(
                    KeyEvent.KEYCODE_BUTTON_A,
                    KeyEvent.KEYCODE_BUTTON_B,
                    KeyEvent.KEYCODE_BUTTON_X,
                    KeyEvent.KEYCODE_BUTTON_Y,
                    KeyEvent.KEYCODE_DPAD_UP,
                    KeyEvent.KEYCODE_DPAD_DOWN,
                    KeyEvent.KEYCODE_DPAD_LEFT,
                    KeyEvent.KEYCODE_DPAD_RIGHT
                )
            }
            if (allCoreGameplay) {
                conflicts += "Both buttons are heavily used during gameplay (consider L3, R3, or Right Stick)"
            }
        }

        return ShortcutConflictReport(norm, conflicts.distinct())
    }

    private fun koredsShortcutDescription(keyCode: Int): String? = when (keyCode) {
        KeyEvent.KEYCODE_BUTTON_A -> "Confirm / Launch Game (A)"
        KeyEvent.KEYCODE_BUTTON_B -> "Back / Cancel (B)"
        KeyEvent.KEYCODE_BUTTON_Y -> "Tap Search / Hold Favorite (Y)"
        KeyEvent.KEYCODE_BUTTON_X -> "Tap Primary Action / Hold Swap Screens (X)"
        KeyEvent.KEYCODE_BUTTON_START -> "Tap Quick Settings / Hold Game Actions (Start)"
        KeyEvent.KEYCODE_BUTTON_SELECT -> "Surprise Me Randomizer (Select)"
        KeyEvent.KEYCODE_BUTTON_L1, KeyEvent.KEYCODE_BUTTON_R1 -> "Cycle Top Navigation Tabs (L1 / R1)"
        KeyEvent.KEYCODE_BUTTON_L2, KeyEvent.KEYCODE_BUTTON_R2 -> "A-Z Jump / Filter / Page Flip (L2 / R2)"
        KeyEvent.KEYCODE_DPAD_UP,
        KeyEvent.KEYCODE_DPAD_DOWN,
        KeyEvent.KEYCODE_DPAD_LEFT,
        KeyEvent.KEYCODE_DPAD_RIGHT -> "D-Pad Menu & Grid Navigation"
        else -> null
    }

    private fun commonGameplayDescription(keyCode: Int): String? = when (keyCode) {
        KeyEvent.KEYCODE_BUTTON_A,
        KeyEvent.KEYCODE_BUTTON_B,
        KeyEvent.KEYCODE_BUTTON_X,
        KeyEvent.KEYCODE_BUTTON_Y -> "Primary face button in almost all games"
        KeyEvent.KEYCODE_BUTTON_L1,
        KeyEvent.KEYCODE_BUTTON_R1,
        KeyEvent.KEYCODE_BUTTON_L2,
        KeyEvent.KEYCODE_BUTTON_R2 -> "Shoulder/Trigger action button in most emulators"
        KeyEvent.KEYCODE_BUTTON_START,
        KeyEvent.KEYCODE_BUTTON_SELECT -> "Pause / Select menu in retro emulators"
        KeyEvent.KEYCODE_DPAD_UP,
        KeyEvent.KEYCODE_DPAD_DOWN,
        KeyEvent.KEYCODE_DPAD_LEFT,
        KeyEvent.KEYCODE_DPAD_RIGHT -> "Movement / directional control in games"
        else -> null
    }
}

/**
 * Stateful runtime matcher with configurable 0-1000ms anti-bounce cooldown, supporting
 * controller buttons, plugged-in keyboards (with default Space/Backspace/S/P/R),
 * LS/RS analog stick directions, and 2-input chords.
 */
class SpeedrunShortcutMatcher {
    private val activeKeyTokens = mutableSetOf<SpeedrunInputToken>()
    private val activeAnalogTokens = mutableSetOf<SpeedrunInputToken>()
    private var lastSplitTriggeredMs: Long = 0L

    fun clear() {
        activeKeyTokens.clear()
        activeAnalogTokens.clear()
    }

    fun onKeyEvent(
        keyCode: Int,
        action: Int,
        repeatCount: Int,
        config: SpeedrunShortcutsConfig,
        isExternalKeyboardConnected: Boolean,
        nowMs: Long
    ): SpeedrunShortcutAction? {
        if (!config.hotkeysEnabled) return null
        val token = SpeedrunInputToken.key(keyCode)
        if (action == KeyEvent.ACTION_UP) {
            activeKeyTokens.remove(token)
            return null
        }
        if (action != KeyEvent.ACTION_DOWN || repeatCount > 0) return null
        activeKeyTokens.add(token)
        return resolveTriggeredAction(
            newlyAdded = token,
            config = config,
            isExternalKeyboardConnected = isExternalKeyboardConnected,
            nowMs = nowMs
        )
    }

    fun onAnalogAxes(
        leftX: Float,
        leftY: Float,
        rightX: Float,
        rightY: Float,
        config: SpeedrunShortcutsConfig,
        isExternalKeyboardConnected: Boolean,
        nowMs: Long,
        threshold: Float = 0.65f
    ): SpeedrunShortcutAction? {
        if (!config.hotkeysEnabled) return null
        val current = mutableSetOf<SpeedrunInputToken>()
        extractAxisTokens(SpeedrunAnalogStick.LEFT, leftX, leftY, threshold, current)
        extractAxisTokens(SpeedrunAnalogStick.RIGHT, rightX, rightY, threshold, current)

        val newlyEntered = current - activeAnalogTokens
        activeAnalogTokens.clear()
        activeAnalogTokens.addAll(current)

        for (token in newlyEntered) {
            val matched = resolveTriggeredAction(
                newlyAdded = token,
                config = config,
                isExternalKeyboardConnected = isExternalKeyboardConnected,
                nowMs = nowMs
            )
            if (matched != null) return matched
        }
        return null
    }

    private fun resolveTriggeredAction(
        newlyAdded: SpeedrunInputToken,
        config: SpeedrunShortcutsConfig,
        isExternalKeyboardConnected: Boolean,
        nowMs: Long
    ): SpeedrunShortcutAction? {
        val allActive = activeKeyTokens + activeAnalogTokens

        // Prefer 2-input combos first so L3+R3 matches before a single-button binding
        val orderedActions = SpeedrunShortcutAction.entries.sortedByDescending {
            config.bindingFor(it).tokens.size
        }
        for (action in orderedActions) {
            val binding = config.bindingFor(action)
            if (binding.isAssigned && newlyAdded in binding.tokens && binding.matchesExact(allActive)) {
                return applyCooldown(action, config, nowMs)
            }
        }

        // Plugged-in external keyboard default shortcuts when enabled & no custom override collides
        if (config.keyboardSplittingEnabled && newlyAdded.isKeyboardKey && isExternalKeyboardConnected) {
            val defaultAction = SpeedrunShortcutAction.entries.firstOrNull { action ->
                val custom = config.bindingFor(action)
                !custom.isAssigned && newlyAdded.keyCode == action.defaultKeyboardKeyCode
            }
            if (defaultAction != null) {
                return applyCooldown(defaultAction, config, nowMs)
            }
        }
        return null
    }

    private fun applyCooldown(
        action: SpeedrunShortcutAction,
        config: SpeedrunShortcutsConfig,
        nowMs: Long
    ): SpeedrunShortcutAction? {
        if (action == SpeedrunShortcutAction.SPLIT) {
            val cooldown = config.splitCooldownMs.coerceIn(0, 1000).toLong()
            if (cooldown > 0L && (nowMs - lastSplitTriggeredMs) < cooldown) {
                return null
            }
            lastSplitTriggeredMs = nowMs
        }
        return action
    }

    companion object {
        fun extractAnalogDirectionFromMotion(event: MotionEvent, threshold: Float = 0.65f): List<SpeedrunInputToken> {
            val out = mutableListOf<SpeedrunInputToken>()
            extractAxisTokens(
                SpeedrunAnalogStick.LEFT,
                event.getAxisValue(MotionEvent.AXIS_X),
                event.getAxisValue(MotionEvent.AXIS_Y),
                threshold,
                out
            )
            extractAxisTokens(
                SpeedrunAnalogStick.RIGHT,
                event.getAxisValue(MotionEvent.AXIS_Z),
                event.getAxisValue(MotionEvent.AXIS_RZ),
                threshold,
                out
            )
            return out
        }

        private fun extractAxisTokens(
            stick: SpeedrunAnalogStick,
            x: Float,
            y: Float,
            threshold: Float,
            sink: MutableCollection<SpeedrunInputToken>
        ) {
            val absX = abs(x)
            val absY = abs(y)
            if (absX < threshold && absY < threshold) return
            if (absX >= absY) {
                sink.add(
                    SpeedrunInputToken.analog(
                        stick,
                        if (x > 0f) SpeedrunAnalogDirection.RIGHT else SpeedrunAnalogDirection.LEFT
                    )
                )
            } else {
                sink.add(
                    SpeedrunInputToken.analog(
                        stick,
                        if (y > 0f) SpeedrunAnalogDirection.DOWN else SpeedrunAnalogDirection.UP
                    )
                )
            }
        }
    }
}

/**
 * Utility to detect whether an external physical USB or Bluetooth alphabetic keyboard is connected.
 */
object PhysicalKeyboardDetector {
    fun isPhysicalKeyboardConnected(context: Context): Boolean {
        val im = context.getSystemService(Context.INPUT_SERVICE) as? InputManager ?: return false
        return im.inputDeviceIds.any { id ->
            val device = im.getInputDevice(id) ?: return@any false
            isAlphabeticPhysicalKeyboard(device)
        }
    }

    fun isAlphabeticPhysicalKeyboard(device: InputDevice): Boolean {
        if (device.isVirtual) return false
        val hasKeyboardSource = (device.sources and InputDevice.SOURCE_KEYBOARD) == InputDevice.SOURCE_KEYBOARD
        return hasKeyboardSource && device.keyboardType == InputDevice.KEYBOARD_TYPE_ALPHABETIC
    }
}
