package com.example.feature.gamecompanion

import androidx.compose.runtime.Immutable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

@Immutable
data class PendingShortcutConflict(
    val action: SpeedrunShortcutAction,
    val report: ShortcutConflictReport
)

@Immutable
data class ShortcutCaptureUiState(
    val activeAction: SpeedrunShortcutAction? = null,
    val draftTokens: List<SpeedrunInputToken> = emptyList(),
    val pendingConflict: PendingShortcutConflict? = null,
    val isExternalKeyboardConnected: Boolean = false
)

/**
 * Coordinates live press-to-bind shortcut capture (buttons, LS/RS analog directions,
 * 2-input combos, and physical keyboard keys), collision checking, and runtime
 * speedrun hotkey dispatching with anti-bounce cooldown.
 */
class SpeedrunShortcutController {
    private val matcher = SpeedrunShortcutMatcher()

    private val _captureState = MutableStateFlow(ShortcutCaptureUiState())
    val captureState: StateFlow<ShortcutCaptureUiState> = _captureState.asStateFlow()

    fun setExternalKeyboardConnected(connected: Boolean) {
        if (_captureState.value.isExternalKeyboardConnected != connected) {
            _captureState.value = _captureState.value.copy(isExternalKeyboardConnected = connected)
        }
    }

    fun startCapture(action: SpeedrunShortcutAction) {
        matcher.clear()
        _captureState.value = _captureState.value.copy(
            activeAction = action,
            draftTokens = emptyList(),
            pendingConflict = null
        )
    }

    fun cancelCapture() {
        _captureState.value = _captureState.value.copy(
            activeAction = null,
            draftTokens = emptyList(),
            pendingConflict = null
        )
    }

    fun dismissConflict() {
        _captureState.value = _captureState.value.copy(pendingConflict = null)
    }

    /**
     * Adds an input token while capturing a shortcut binding.
     * Supports 1-token bindings AND 2-token combos (e.g., press L3 then R3, or hold L2 + push RS Up).
     */
    fun feedCapturedToken(token: SpeedrunInputToken): Boolean {
        val state = _captureState.value
        if (state.activeAction == null || !token.isValid) return false
        if (token in state.draftTokens) return true
        val nextTokens = (state.draftTokens + token).distinct().take(2)
        _captureState.value = state.copy(draftTokens = nextTokens)
        return true
    }

    /**
     * Evaluates the captured draft tokens against collisions.
     * Returns the updated [SpeedrunShortcutsConfig] immediately if collision-free,
     * or returns null and populates [ShortcutCaptureUiState.pendingConflict] if warnings exist.
     */
    fun commitCapturedBinding(
        currentConfig: SpeedrunShortcutsConfig
    ): SpeedrunShortcutsConfig? {
        val state = _captureState.value
        val action = state.activeAction ?: return null
        val binding = SpeedrunShortcutBinding(state.draftTokens).normalized()
        if (!binding.isAssigned) {
            cancelCapture()
            return null
        }
        val report = SpeedrunShortcutConflictChecker.inspect(action, binding, currentConfig)
        return if (report.hasConflicts) {
            _captureState.value = state.copy(
                activeAction = null,
                draftTokens = emptyList(),
                pendingConflict = PendingShortcutConflict(action = action, report = report)
            )
            null
        } else {
            cancelCapture()
            currentConfig.withBinding(action, binding)
        }
    }

    /**
     * Saves a conflicting binding when the user explicitly confirms "Save Anyway".
     */
    fun confirmSaveConflictAnyway(
        currentConfig: SpeedrunShortcutsConfig
    ): SpeedrunShortcutsConfig? {
        val conflict = _captureState.value.pendingConflict ?: return null
        _captureState.value = _captureState.value.copy(pendingConflict = null)
        return currentConfig.withBinding(conflict.action, conflict.report.binding)
    }

    fun clearMatcherState() {
        matcher.clear()
    }

    fun matchKeyEvent(
        keyCode: Int,
        action: Int,
        repeatCount: Int,
        config: SpeedrunShortcutsConfig,
        nowMs: Long = System.currentTimeMillis()
    ): SpeedrunShortcutAction? = matcher.onKeyEvent(
        keyCode = keyCode,
        action = action,
        repeatCount = repeatCount,
        config = config,
        isExternalKeyboardConnected = _captureState.value.isExternalKeyboardConnected,
        nowMs = nowMs
    )

    fun matchAnalogAxes(
        leftX: Float,
        leftY: Float,
        rightX: Float,
        rightY: Float,
        config: SpeedrunShortcutsConfig,
        nowMs: Long = System.currentTimeMillis()
    ): SpeedrunShortcutAction? = matcher.onAnalogAxes(
        leftX = leftX,
        leftY = leftY,
        rightX = rightX,
        rightY = rightY,
        config = config,
        isExternalKeyboardConnected = _captureState.value.isExternalKeyboardConnected,
        nowMs = nowMs
    )
}
