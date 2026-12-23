package com.example.feature.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsPropertyKey
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.feature.shell.GridNavEvent

val SettingsRowFocusedKey = SemanticsPropertyKey<Boolean>("SettingsRowFocused")

sealed class SettingsRowBehavior {
    data class Toggle(
        val currentValue: () -> Boolean,
        val onSetValue: (Boolean) -> Unit
    ) : SettingsRowBehavior()

    /**
     * Toggle row whose state/setter is registered dynamically by a child composable via
     * [SettingsControllerNavigatorState.registerToggle]. Supports Left=Off, Right=On, Confirm=Flip.
     */
    data object RegisteredToggle : SettingsRowBehavior()

    data class Cycle(
        val optionCount: Int,
        val currentIndex: () -> Int,
        val onSelectIndex: (Int) -> Unit
    ) : SettingsRowBehavior()

    data class Stepper(
        val onStepLeft: () -> Boolean,
        val onStepRight: () -> Boolean
    ) : SettingsRowBehavior()

    data class ActionGroup(
        val subActionCount: Int = 1
    ) : SettingsRowBehavior()

    data object TextField : SettingsRowBehavior()
}

data class SettingsRowSpec(
    val id: String,
    val behavior: SettingsRowBehavior
)

enum class SettingsNavOutcome {
    MOVED_FOCUS,
    ADJUSTED_VALUE,
    ACTIVATED,
    BOUNDARY
}

/**
 * Deterministic controller focus & interaction state for the Settings screen.
 * Handles Up/Down row stepping, Left/Right option cycling / switch toggling / sub-button selection,
 * and Confirm activation (including focusing OutlinedTextFields for IME entry).
 */
@Stable
class SettingsControllerNavigatorState {
    var focusedRowIndex by mutableIntStateOf(0)
        private set

    var focusedSubIndex by mutableIntStateOf(0)
        private set

    var isContentFocused by mutableStateOf(false)
    var onRowInteracted: (() -> Unit)? = null

    /**
     * Optional interceptor registered by an active modal dialog inside Settings (e.g. Game Picker
     * or Full Backup Restore confirmation) so D-pad/Confirm drives the dialog instead of rows behind it.
     */
    var modalEventInterceptor: ((GridNavEvent) -> SettingsNavOutcome?)? = null

    private var activeRows: List<SettingsRowSpec> = emptyList()
    private var activeRowIds by mutableStateOf<List<String>>(emptyList())
    private val registeredActions = HashMap<String, () -> Unit>()
    private val registeredToggles = HashMap<String, Pair<() -> Boolean, (Boolean) -> Unit>>()

    val rowCount: Int
        get() = activeRowIds.size

    val focusedRowId: String?
        get() = activeRowIds.getOrNull(
            focusedRowIndex.coerceIn(0, (activeRowIds.size - 1).coerceAtLeast(0))
        )?.takeIf { activeRowIds.isNotEmpty() }

    val isOnBottomRow: Boolean
        get() = isContentFocused && activeRowIds.isNotEmpty() && focusedRowIndex >= activeRowIds.lastIndex

    fun updateRows(rows: List<SettingsRowSpec>) {
        val previousId = focusedRowId
        activeRows = rows
        val newIds = rows.map { it.id }
        if (newIds != activeRowIds) {
            activeRowIds = newIds
        }
        if (rows.isEmpty()) {
            focusedRowIndex = 0
            focusedSubIndex = 0
            return
        }
        val preservedIdx = previousId?.let { id -> rows.indexOfFirst { it.id == id } } ?: -1
        if (preservedIdx >= 0) {
            focusedRowIndex = preservedIdx
        } else {
            focusedRowIndex = focusedRowIndex.coerceIn(0, rows.lastIndex)
            focusedSubIndex = 0
        }
        clampSubIndexForActiveRow()
    }

    fun resetForCategoryChange() {
        focusedRowIndex = 0
        focusedSubIndex = 0
    }

    fun focusRowById(rowId: String) {
        val idx = activeRows.indexOfFirst { it.id == rowId }
        if (idx >= 0 && idx != focusedRowIndex) {
            focusedRowIndex = idx
            focusedSubIndex = 0
        }
        onRowInteracted?.invoke()
    }

    fun registerAction(rowId: String, subIndex: Int = 0, action: () -> Unit) {
        registeredActions["$rowId::$subIndex"] = action
    }

    fun registerToggle(rowId: String, currentValue: () -> Boolean, onSetValue: (Boolean) -> Unit) {
        registeredToggles[rowId] = currentValue to onSetValue
    }

    fun dispatch(event: GridNavEvent): SettingsNavOutcome {
        modalEventInterceptor?.invoke(event)?.let { return it }
        val rows = activeRows
        if (rows.isEmpty()) return SettingsNavOutcome.BOUNDARY
        val safeRowIdx = focusedRowIndex.coerceIn(0, rows.lastIndex)
        focusedRowIndex = safeRowIdx
        val row = rows[safeRowIdx]

        return when (event) {
            GridNavEvent.MOVE_UP -> {
                if (safeRowIdx > 0) {
                    focusedRowIndex = safeRowIdx - 1
                    focusedSubIndex = 0
                    SettingsNavOutcome.MOVED_FOCUS
                } else {
                    SettingsNavOutcome.BOUNDARY
                }
            }

            GridNavEvent.MOVE_DOWN -> {
                if (safeRowIdx < rows.lastIndex) {
                    focusedRowIndex = safeRowIdx + 1
                    focusedSubIndex = 0
                    SettingsNavOutcome.MOVED_FOCUS
                } else {
                    SettingsNavOutcome.BOUNDARY
                }
            }

            GridNavEvent.PAGE_UP -> {
                val target = (safeRowIdx - 4).coerceAtLeast(0)
                if (target != safeRowIdx) {
                    focusedRowIndex = target
                    focusedSubIndex = 0
                    SettingsNavOutcome.MOVED_FOCUS
                } else {
                    SettingsNavOutcome.BOUNDARY
                }
            }

            GridNavEvent.PAGE_DOWN -> {
                val target = (safeRowIdx + 4).coerceAtMost(rows.lastIndex)
                if (target != safeRowIdx) {
                    focusedRowIndex = target
                    focusedSubIndex = 0
                    SettingsNavOutcome.MOVED_FOCUS
                } else {
                    SettingsNavOutcome.BOUNDARY
                }
            }

            GridNavEvent.MOVE_LEFT -> handleHorizontal(row, delta = -1)
            GridNavEvent.MOVE_RIGHT -> handleHorizontal(row, delta = 1)
            GridNavEvent.CONFIRM -> handleConfirm(row)
        }
    }

    private fun handleHorizontal(row: SettingsRowSpec, delta: Int): SettingsNavOutcome {
        return when (val behavior = row.behavior) {
            is SettingsRowBehavior.Toggle -> {
                val desired = delta > 0
                if (behavior.currentValue() != desired) {
                    behavior.onSetValue(desired)
                    SettingsNavOutcome.ADJUSTED_VALUE
                } else {
                    SettingsNavOutcome.BOUNDARY
                }
            }

            SettingsRowBehavior.RegisteredToggle -> {
                val pair = registeredToggles[row.id] ?: return SettingsNavOutcome.BOUNDARY
                val desired = delta > 0
                if (pair.first() != desired) {
                    pair.second(desired)
                    SettingsNavOutcome.ADJUSTED_VALUE
                } else {
                    SettingsNavOutcome.BOUNDARY
                }
            }

            is SettingsRowBehavior.Cycle -> {
                if (behavior.optionCount <= 1) return SettingsNavOutcome.BOUNDARY
                val cur = behavior.currentIndex().coerceIn(0, behavior.optionCount - 1)
                val next = (cur + delta).coerceIn(0, behavior.optionCount - 1)
                if (next != cur) {
                    behavior.onSelectIndex(next)
                    SettingsNavOutcome.ADJUSTED_VALUE
                } else {
                    SettingsNavOutcome.BOUNDARY
                }
            }

            is SettingsRowBehavior.Stepper -> {
                val changed = if (delta < 0) behavior.onStepLeft() else behavior.onStepRight()
                if (changed) SettingsNavOutcome.ADJUSTED_VALUE else SettingsNavOutcome.BOUNDARY
            }

            is SettingsRowBehavior.ActionGroup -> {
                val count = behavior.subActionCount.coerceAtLeast(1)
                if (count <= 1) return SettingsNavOutcome.BOUNDARY
                val next = (focusedSubIndex + delta).coerceIn(0, count - 1)
                if (next != focusedSubIndex) {
                    focusedSubIndex = next
                    SettingsNavOutcome.MOVED_FOCUS
                } else {
                    SettingsNavOutcome.BOUNDARY
                }
            }

            SettingsRowBehavior.TextField -> SettingsNavOutcome.BOUNDARY
        }
    }

    private fun handleConfirm(row: SettingsRowSpec): SettingsNavOutcome {
        return when (val behavior = row.behavior) {
            is SettingsRowBehavior.Toggle -> {
                behavior.onSetValue(!behavior.currentValue())
                SettingsNavOutcome.ACTIVATED
            }

            SettingsRowBehavior.RegisteredToggle -> {
                val pair = registeredToggles[row.id] ?: return SettingsNavOutcome.BOUNDARY
                pair.second(!pair.first())
                SettingsNavOutcome.ACTIVATED
            }

            is SettingsRowBehavior.Cycle -> {
                if (behavior.optionCount <= 1) return SettingsNavOutcome.BOUNDARY
                val cur = behavior.currentIndex().coerceIn(0, behavior.optionCount - 1)
                val next = (cur + 1) % behavior.optionCount
                behavior.onSelectIndex(next)
                SettingsNavOutcome.ACTIVATED
            }

            is SettingsRowBehavior.Stepper -> {
                val stepped = behavior.onStepRight()
                if (stepped) SettingsNavOutcome.ACTIVATED else SettingsNavOutcome.BOUNDARY
            }

            is SettingsRowBehavior.ActionGroup -> {
                val safeSub = focusedSubIndex.coerceIn(0, (behavior.subActionCount - 1).coerceAtLeast(0))
                val action = registeredActions["${row.id}::$safeSub"] ?: registeredActions["${row.id}::0"]
                if (action != null) {
                    action.invoke()
                    SettingsNavOutcome.ACTIVATED
                } else {
                    SettingsNavOutcome.BOUNDARY
                }
            }

            SettingsRowBehavior.TextField -> {
                val action = registeredActions["${row.id}::0"]
                if (action != null) {
                    action.invoke()
                    SettingsNavOutcome.ACTIVATED
                } else {
                    SettingsNavOutcome.BOUNDARY
                }
            }
        }
    }

    private fun clampSubIndexForActiveRow() {
        val row = activeRows.getOrNull(focusedRowIndex) ?: return
        val maxSub = when (val b = row.behavior) {
            is SettingsRowBehavior.ActionGroup -> (b.subActionCount - 1).coerceAtLeast(0)
            else -> 0
        }
        focusedSubIndex = focusedSubIndex.coerceIn(0, maxSub)
    }
}

val LocalSettingsNavigator = compositionLocalOf<SettingsControllerNavigatorState?> { null }

/**
 * Wraps an interactive Settings row with a glowing console focus ring, auto-scroll bring-into-view,
 * and optional action registration for D-pad / analog stick controller navigation.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun SettingsRowContainer(
    rowId: String,
    modifier: Modifier = Modifier,
    onSetTextEditing: ((Boolean) -> Unit)? = null,
    content: @Composable (isFocused: Boolean, focusedSubIndex: Int, focusRequester: FocusRequester) -> Unit
) {
    val navigator = LocalSettingsNavigator.current
    val isFocused = navigator?.isContentFocused == true && navigator.focusedRowId == rowId
    val subIndex = if (isFocused) navigator.focusedSubIndex else -1
    val bringIntoViewRequester = remember { BringIntoViewRequester() }
    val textFocusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current

    if (onSetTextEditing != null && navigator != null) {
        SideEffect {
            navigator.registerAction(rowId, 0) {
                onSetTextEditing(true)
                runCatching { textFocusRequester.requestFocus() }
                keyboardController?.show()
            }
        }
    }

    LaunchedEffect(isFocused) {
        if (isFocused) {
            runCatching { bringIntoViewRequester.bringIntoView() }
        }
    }

    val shape = RoundedCornerShape(12.dp)
    val accent = SettingsAccent

    Box(
        modifier = modifier
            .fillMaxWidth()
            .bringIntoViewRequester(bringIntoViewRequester)
            .clip(shape)
            .background(if (isFocused) accent.copy(alpha = 0.11f) else Color.Transparent)
            .let { base ->
                if (isFocused) {
                    base.border(BorderStroke(2.dp, accent), shape)
                } else {
                    base
                }
            }
            .padding(horizontal = 8.dp, vertical = 6.dp)
            .semantics { this[SettingsRowFocusedKey] = isFocused }
            .testTag("settings_row_$rowId")
    ) {
        content(isFocused, subIndex, textFocusRequester)
    }
}

/**
 * Attaches focus-tracking and FocusRequester to a Settings OutlinedTextField so pressing Confirm
 * opens the IME for editing and pressing Back returns cleanly to controller row navigation.
 */
fun Modifier.settingsNavigableTextField(
    rowId: String,
    navigator: SettingsControllerNavigatorState?,
    focusRequester: FocusRequester,
    onSetTextEditing: (Boolean) -> Unit
): Modifier = this
    .focusRequester(focusRequester)
    .onFocusChanged { state ->
        if (state.isFocused) {
            navigator?.focusRowById(rowId)
            onSetTextEditing(true)
        } else if (navigator?.focusedRowId == rowId) {
            onSetTextEditing(false)
        }
    }

/**
 * Highlights an individual sub-button inside a multi-button Settings row when selected via Left/Right.
 */
@Composable
fun Modifier.settingsSubActionHighlight(
    isSubSelected: Boolean,
    shape: RoundedCornerShape = RoundedCornerShape(10.dp)
): Modifier {
    if (!isSubSelected) return this
    return this.border(
        BorderStroke(2.dp, SettingsAccent),
        shape
    )
}
