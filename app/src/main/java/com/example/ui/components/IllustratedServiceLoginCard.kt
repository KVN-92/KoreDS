package com.example.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedIconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.feature.shell.GridNavEvent
import com.example.ui.theme.AmoledBlack
import com.example.ui.theme.ObsidianDeck
import com.example.util.HapticHelper
import com.example.util.UiSoundEffect
import com.example.util.UiSoundEngine
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow

@Immutable
data class ServiceLoginModeOption(
    val id: String,
    val label: String,
    val testTag: String
)

@Immutable
data class ServiceLoginFieldSpec(
    val id: String,
    val label: String,
    val placeholder: String,
    val value: String,
    val onValueChange: (String) -> Unit,
    val testTag: String,
    val isSecret: Boolean = false,
    val keyboardType: KeyboardType = KeyboardType.Text
)

private sealed interface LoginCursorRow {
    data class ModeRow(val options: List<ServiceLoginModeOption>) : LoginCursorRow
    data class FieldRow(val field: ServiceLoginFieldSpec) : LoginCursorRow
    data object HelperLinkRow : LoginCursorRow
    data object SubmitRow : LoginCursorRow
    data object CancelEditRow : LoginCursorRow
}

@Immutable
private data class ServiceLoginScaleMetrics(
    val controlHeight: Dp,
    val rowGap: Dp,
    val isUltraCompact: Boolean,
    val showSubtitle: Boolean
)

/**
 * Frameless, zero-scroll, viewport-scaled dark-OLED login stage shared by Cloud (RomM)
 * and Trophies (RetroAchievements).
 *
 * - Renders directly on the AMOLED page background with no outer bounding card box and no vertical scrolling.
 * - Side-by-side left illustration + right form on wide 16:9 (`maxWidth >= 540.dp && aspect >= 1.28`),
 *   compact proportional top banner + form on 31:27 swapped screens.
 * - Automatically hides the illustration whenever the on-screen IME keyboard is open so the active box stays clear.
 * - Controller cursor highlights boxes with D-pad Up/Down; pressing Confirm opens the keyboard;
 *   pressing Keyboard Done (or controller Back) closes the keyboard back to the controller cursor on every box.
 * - Secret fields include controller-reachable (D-pad Right) Paste and Show/Hide Key buttons.
 */
@Composable
fun IllustratedServiceLoginCard(
    @DrawableRes illustrationRes: Int,
    illustrationContentDescription: String,
    badgeLabel: String,
    title: String,
    subtitle: String,
    accentColor: Color,
    fields: List<ServiceLoginFieldSpec>,
    submitLabel: String,
    submitIcon: ImageVector,
    submitTestTag: String,
    isLoading: Boolean,
    errorMessage: String?,
    isTextEditing: Boolean,
    hapticsEnabled: Boolean,
    uiSoundsEnabled: Boolean = true,
    modeOptions: List<ServiceLoginModeOption> = emptyList(),
    selectedModeId: String? = null,
    onSelectMode: (String) -> Unit = {},
    helperLinkLabel: String? = null,
    helperLinkTestTag: String? = null,
    onHelperLinkClick: (() -> Unit)? = null,
    cancelEditLabel: String? = null,
    onCancelEdit: (() -> Unit)? = null,
    gridNavEvents: SharedFlow<GridNavEvent> = remember { MutableSharedFlow() },
    onSetTextEditing: (Boolean) -> Unit,
    onSubmit: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val density = LocalDensity.current
    val isImeVisible = WindowInsets.ime.getBottom(density) > 0

    val revealedSecretIds = remember { mutableStateMapOf<String, Boolean>() }
    val fieldRequesters = remember(fields.map { it.id }) {
        fields.associate { it.id to FocusRequester() }
    }

    val cursorRows = remember(
        modeOptions,
        fields,
        helperLinkLabel,
        cancelEditLabel
    ) {
        buildList {
            if (modeOptions.isNotEmpty()) {
                add(LoginCursorRow.ModeRow(modeOptions))
            }
            fields.forEach { add(LoginCursorRow.FieldRow(it)) }
            if (!helperLinkLabel.isNullOrBlank() && onHelperLinkClick != null) {
                add(LoginCursorRow.HelperLinkRow)
            }
            add(LoginCursorRow.SubmitRow)
            if (!cancelEditLabel.isNullOrBlank() && onCancelEdit != null) {
                add(LoginCursorRow.CancelEditRow)
            }
        }
    }

    val defaultInitialRow = if (modeOptions.isNotEmpty() && cursorRows.size > 1) 1 else 0
    var focusedRowIndex by rememberSaveable { mutableIntStateOf(defaultInitialRow) }
    // For secret FieldRows: 0 = text box, 1 = Paste button, 2 = Show/Hide eye button
    var focusedSubCol by rememberSaveable { mutableIntStateOf(0) }
    var pendingFocusFieldId by remember { mutableStateOf<String?>(null) }

    val safeRowIdx = focusedRowIndex.coerceIn(0, (cursorRows.size - 1).coerceAtLeast(0))
    LaunchedEffect(cursorRows.size) {
        if (focusedRowIndex != safeRowIdx) {
            focusedRowIndex = safeRowIdx
            focusedSubCol = 0
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            onSetTextEditing(false)
        }
    }

    // Request focus and open IME keyboard when Confirm activates a text box
    LaunchedEffect(pendingFocusFieldId) {
        val targetId = pendingFocusFieldId ?: return@LaunchedEffect
        pendingFocusFieldId = null
        val requester = fieldRequesters[targetId]
        if (requester != null) {
            onSetTextEditing(true)
            runCatching {
                requester.requestFocus()
                keyboardController?.show()
            }
        }
    }

    // When MainActivity intercepts gamepad Back to exit text editing, clear focus cleanly back to cursor
    LaunchedEffect(isTextEditing) {
        if (!isTextEditing) {
            focusManager.clearFocus()
            keyboardController?.hide()
        }
    }

    val latestRows by rememberUpdatedState(cursorRows)
    val latestRowIdx by rememberUpdatedState(safeRowIdx)
    val latestSubCol by rememberUpdatedState(focusedSubCol)
    val latestSelectedMode by rememberUpdatedState(selectedModeId)
    val latestHaptics by rememberUpdatedState(hapticsEnabled)
    val latestSounds by rememberUpdatedState(uiSoundsEnabled)
    val latestOnSubmit by rememberUpdatedState(onSubmit)
    val latestOnHelper by rememberUpdatedState(onHelperLinkClick)
    val latestOnCancel by rememberUpdatedState(onCancelEdit)

    LaunchedEffect(gridNavEvents) {
        gridNavEvents.collect { event ->
            val rows = latestRows
            if (rows.isEmpty()) return@collect
            val rIdx = latestRowIdx.coerceIn(0, rows.lastIndex)
            val currentRow = rows[rIdx]

            when (event) {
                GridNavEvent.MOVE_UP, GridNavEvent.PAGE_UP -> {
                    if (rIdx > 0) {
                        HapticHelper.performFocusTick(context, latestHaptics)
                        UiSoundEngine.play(UiSoundEffect.FOCUS_TICK, latestSounds)
                        focusedRowIndex = rIdx - 1
                        focusedSubCol = 0
                    } else {
                        HapticHelper.performBoundaryThud(context, latestHaptics)
                        UiSoundEngine.play(UiSoundEffect.BOUNDARY, latestSounds)
                    }
                }
                GridNavEvent.MOVE_DOWN, GridNavEvent.PAGE_DOWN -> {
                    if (rIdx < rows.lastIndex) {
                        HapticHelper.performFocusTick(context, latestHaptics)
                        UiSoundEngine.play(UiSoundEffect.FOCUS_TICK, latestSounds)
                        focusedRowIndex = rIdx + 1
                        focusedSubCol = 0
                    } else {
                        HapticHelper.performBoundaryThud(context, latestHaptics)
                        UiSoundEngine.play(UiSoundEffect.BOUNDARY, latestSounds)
                    }
                }
                GridNavEvent.MOVE_LEFT -> {
                    when (currentRow) {
                        is LoginCursorRow.ModeRow -> {
                            val opts = currentRow.options
                            val curModeIdx = opts.indexOfFirst { it.id == latestSelectedMode }.coerceAtLeast(0)
                            if (curModeIdx > 0) {
                                HapticHelper.performFocusTick(context, latestHaptics)
                                UiSoundEngine.play(UiSoundEffect.FOCUS_TICK, latestSounds)
                                onSelectMode(opts[curModeIdx - 1].id)
                            }
                        }
                        is LoginCursorRow.FieldRow -> {
                            if (currentRow.field.isSecret && latestSubCol > 0) {
                                HapticHelper.performFocusTick(context, latestHaptics)
                                UiSoundEngine.play(UiSoundEffect.FOCUS_TICK, latestSounds)
                                focusedSubCol = latestSubCol - 1
                            }
                        }
                        else -> Unit
                    }
                }
                GridNavEvent.MOVE_RIGHT -> {
                    when (currentRow) {
                        is LoginCursorRow.ModeRow -> {
                            val opts = currentRow.options
                            val curModeIdx = opts.indexOfFirst { it.id == latestSelectedMode }.coerceAtLeast(0)
                            if (curModeIdx < opts.lastIndex) {
                                HapticHelper.performFocusTick(context, latestHaptics)
                                UiSoundEngine.play(UiSoundEffect.FOCUS_TICK, latestSounds)
                                onSelectMode(opts[curModeIdx + 1].id)
                            }
                        }
                        is LoginCursorRow.FieldRow -> {
                            if (currentRow.field.isSecret && latestSubCol < 2) {
                                HapticHelper.performFocusTick(context, latestHaptics)
                                UiSoundEngine.play(UiSoundEffect.FOCUS_TICK, latestSounds)
                                focusedSubCol = latestSubCol + 1
                            }
                        }
                        else -> Unit
                    }
                }
                GridNavEvent.CONFIRM -> {
                    when (currentRow) {
                        is LoginCursorRow.ModeRow -> {
                            val opts = currentRow.options
                            if (opts.isNotEmpty()) {
                                val curModeIdx = opts.indexOfFirst { it.id == latestSelectedMode }.coerceAtLeast(0)
                                val nextOpt = opts[(curModeIdx + 1) % opts.size]
                                onSelectMode(nextOpt.id)
                            }
                        }
                        is LoginCursorRow.FieldRow -> {
                            val f = currentRow.field
                            if (f.isSecret && latestSubCol == 1) {
                                val clip = readClipboardText(context)
                                if (clip.isNotEmpty()) {
                                    f.onValueChange(clip)
                                }
                            } else if (f.isSecret && latestSubCol == 2) {
                                val cur = revealedSecretIds[f.id] ?: false
                                revealedSecretIds[f.id] = !cur
                            } else {
                                pendingFocusFieldId = f.id
                            }
                        }
                        LoginCursorRow.HelperLinkRow -> latestOnHelper?.invoke()
                        LoginCursorRow.SubmitRow -> latestOnSubmit()
                        LoginCursorRow.CancelEditRow -> latestOnCancel?.invoke()
                    }
                }
            }
        }
    }

    val showIllustration = !isImeVisible && !isTextEditing

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .padding(vertical = 4.dp)
            .testTag("illustrated_service_login_card"),
        contentAlignment = Alignment.Center
    ) {
        val stageW = maxWidth
        val stageH = maxHeight
        val isSideBySide16By9 = showIllustration && stageW >= 540.dp && stageW >= (stageH * 1.28f)

        val hintReserve = 18.dp
        val bodyBudget = (stageH - hintReserve - 4.dp).coerceAtLeast(150.dp)
        val stackedArtHeight = if (!isSideBySide16By9 && showIllustration) {
            (bodyBudget * 0.20f).coerceIn(48.dp, 92.dp)
        } else {
            0.dp
        }
        val availableFormHeight = if (isSideBySide16By9) {
            bodyBudget
        } else if (showIllustration) {
            (bodyBudget - stackedArtHeight - 6.dp).coerceAtLeast(130.dp)
        } else {
            bodyBudget
        }

        val scaleMetrics = remember(availableFormHeight, cursorRows.size, !errorMessage.isNullOrBlank()) {
            computeLoginScaleMetrics(
                availableFormHeight = availableFormHeight,
                rowCount = cursorRows.size,
                hasError = !errorMessage.isNullOrBlank()
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 1040.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            if (isSideBySide16By9) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(18.dp)
                ) {
                    ServiceNeonIllustrationPane(
                        illustrationRes = illustrationRes,
                        contentDescription = illustrationContentDescription,
                        badgeLabel = badgeLabel,
                        accentColor = accentColor,
                        compactBadge = false,
                        modifier = Modifier
                            .weight(0.40f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(18.dp))
                            .testTag("service_login_illustration")
                    )

                    Column(
                        modifier = Modifier
                            .weight(0.60f)
                            .fillMaxHeight(),
                        verticalArrangement = Arrangement.spacedBy(
                            space = scaleMetrics.rowGap,
                            alignment = Alignment.CenterVertically
                        )
                    ) {
                        ServiceLoginFormBody(
                            title = title,
                            subtitle = subtitle,
                            accentColor = accentColor,
                            metrics = scaleMetrics,
                            cursorRows = cursorRows,
                            focusedRowIndex = safeRowIdx,
                            focusedSubCol = focusedSubCol,
                            isTextEditing = isTextEditing,
                            selectedModeId = selectedModeId,
                            revealedSecretIds = revealedSecretIds,
                            fieldRequesters = fieldRequesters,
                            helperLinkLabel = helperLinkLabel,
                            helperLinkTestTag = helperLinkTestTag,
                            submitLabel = submitLabel,
                            submitIcon = submitIcon,
                            submitTestTag = submitTestTag,
                            cancelEditLabel = cancelEditLabel,
                            isLoading = isLoading,
                            errorMessage = errorMessage,
                            onSelectMode = { modeId ->
                                focusedRowIndex = 0
                                onSelectMode(modeId)
                            },
                            onFocusRow = { rowIdx, subCol ->
                                focusedRowIndex = rowIdx
                                focusedSubCol = subCol
                            },
                            onSetTextEditing = onSetTextEditing,
                            onPasteIntoField = { field ->
                                val clip = readClipboardText(context)
                                if (clip.isNotEmpty()) {
                                    field.onValueChange(clip)
                                }
                            },
                            onToggleSecretReveal = { fieldId ->
                                revealedSecretIds[fieldId] = !(revealedSecretIds[fieldId] ?: false)
                            },
                            onHelperLinkClick = onHelperLinkClick,
                            onSubmit = onSubmit,
                            onCancelEdit = onCancelEdit
                        )
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    verticalArrangement = Arrangement.spacedBy(
                        space = scaleMetrics.rowGap,
                        alignment = Alignment.CenterVertically
                    )
                ) {
                    if (showIllustration) {
                        ServiceNeonIllustrationPane(
                            illustrationRes = illustrationRes,
                            contentDescription = illustrationContentDescription,
                            badgeLabel = badgeLabel,
                            accentColor = accentColor,
                            compactBadge = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(stackedArtHeight)
                                .clip(RoundedCornerShape(14.dp))
                                .testTag("service_login_illustration")
                        )
                    }

                    ServiceLoginFormBody(
                        title = title,
                        subtitle = subtitle,
                        accentColor = accentColor,
                        metrics = scaleMetrics,
                        cursorRows = cursorRows,
                        focusedRowIndex = safeRowIdx,
                        focusedSubCol = focusedSubCol,
                        isTextEditing = isTextEditing,
                        selectedModeId = selectedModeId,
                        revealedSecretIds = revealedSecretIds,
                        fieldRequesters = fieldRequesters,
                        helperLinkLabel = helperLinkLabel,
                        helperLinkTestTag = helperLinkTestTag,
                        submitLabel = submitLabel,
                        submitIcon = submitIcon,
                        submitTestTag = submitTestTag,
                        cancelEditLabel = cancelEditLabel,
                        isLoading = isLoading,
                        errorMessage = errorMessage,
                        onSelectMode = { modeId ->
                            focusedRowIndex = 0
                            onSelectMode(modeId)
                        },
                        onFocusRow = { rowIdx, subCol ->
                            focusedRowIndex = rowIdx
                            focusedSubCol = subCol
                        },
                        onSetTextEditing = onSetTextEditing,
                        onPasteIntoField = { field ->
                            val clip = readClipboardText(context)
                            if (clip.isNotEmpty()) {
                                field.onValueChange(clip)
                            }
                        },
                        onToggleSecretReveal = { fieldId ->
                            revealedSecretIds[fieldId] = !(revealedSecretIds[fieldId] ?: false)
                        },
                        onHelperLinkClick = onHelperLinkClick,
                        onSubmit = onSubmit,
                        onCancelEdit = onCancelEdit
                    )
                }
            }

            // Small muted caption letting the player know optional pages can be hidden in Settings -> General
            Text(
                text = stringResource(R.string.service_page_hide_hint),
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .padding(horizontal = 12.dp, vertical = 1.dp)
                    .testTag("service_page_hide_hint_text")
            )
        }
    }
}

private fun computeLoginScaleMetrics(
    availableFormHeight: Dp,
    rowCount: Int,
    hasError: Boolean
): ServiceLoginScaleMetrics {
    val effectiveRows = (rowCount + if (hasError) 1 else 0).coerceAtLeast(1)
    val showSubtitle = availableFormHeight >= 235.dp
    val headerReserve = when {
        availableFormHeight < 235.dp -> 24.dp
        availableFormHeight < 320.dp -> 38.dp
        else -> 48.dp
    }
    val rawRemaining = (availableFormHeight - headerReserve).coerceAtLeast(110.dp)
    val rowGap = (rawRemaining * 0.024f).coerceIn(3.dp, 8.dp)
    val totalGaps = rowGap * effectiveRows
    val perRow = ((rawRemaining - totalGaps) / effectiveRows.toFloat()).coerceIn(30.dp, 48.dp)
    return ServiceLoginScaleMetrics(
        controlHeight = perRow,
        rowGap = rowGap,
        isUltraCompact = perRow < 42.dp,
        showSubtitle = showSubtitle
    )
}

@Composable
private fun ServiceNeonIllustrationPane(
    @DrawableRes illustrationRes: Int,
    contentDescription: String,
    badgeLabel: String,
    accentColor: Color,
    compactBadge: Boolean,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier.background(ObsidianDeck)) {
        Image(
            painter = painterResource(id = illustrationRes),
            contentDescription = contentDescription,
            contentScale = ContentScale.Crop,
            modifier = Modifier.matchParentSize()
        )
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            AmoledBlack.copy(alpha = 0.08f),
                            AmoledBlack.copy(alpha = 0.68f)
                        )
                    )
                )
        )
        Surface(
            color = AmoledBlack.copy(alpha = 0.78f),
            shape = RoundedCornerShape(8.dp),
            border = BorderStroke(1.dp, accentColor.copy(alpha = 0.68f)),
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(if (compactBadge) 8.dp else 12.dp)
        ) {
            Text(
                text = badgeLabel,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = if (compactBadge) 9.sp else 11.sp
                ),
                color = accentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(
                    horizontal = if (compactBadge) 6.dp else 8.dp,
                    vertical = if (compactBadge) 2.dp else 4.dp
                )
            )
        }
    }
}

@Composable
private fun ServiceLoginFormBody(
    title: String,
    subtitle: String,
    accentColor: Color,
    metrics: ServiceLoginScaleMetrics,
    cursorRows: List<LoginCursorRow>,
    focusedRowIndex: Int,
    focusedSubCol: Int,
    isTextEditing: Boolean,
    selectedModeId: String?,
    revealedSecretIds: Map<String, Boolean>,
    fieldRequesters: Map<String, FocusRequester>,
    helperLinkLabel: String?,
    helperLinkTestTag: String?,
    submitLabel: String,
    submitIcon: ImageVector,
    submitTestTag: String,
    cancelEditLabel: String?,
    isLoading: Boolean,
    errorMessage: String?,
    onSelectMode: (String) -> Unit,
    onFocusRow: (Int, Int) -> Unit,
    onSetTextEditing: (Boolean) -> Unit,
    onPasteIntoField: (ServiceLoginFieldSpec) -> Unit,
    onToggleSecretReveal: (String) -> Unit,
    onHelperLinkClick: (() -> Unit)?,
    onSubmit: () -> Unit,
    onCancelEdit: (() -> Unit)?
) {
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val effectiveMinInteractiveSize = if (metrics.controlHeight < 48.dp) {
        metrics.controlHeight
    } else {
        48.dp
    }

    CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides effectiveMinInteractiveSize) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = title,
            style = if (metrics.isUltraCompact) {
                MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
            } else {
                MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
            },
            color = Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (metrics.showSubtitle) {
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontSize = if (metrics.isUltraCompact) 11.sp else 12.sp,
                    lineHeight = if (metrics.isUltraCompact) 14.sp else 16.sp
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = if (metrics.isUltraCompact) 1 else 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }

    if (!errorMessage.isNullOrBlank()) {
        Surface(
            color = MaterialTheme.colorScheme.error.copy(alpha = 0.14f),
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.error),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("service_login_error_banner")
        ) {
            Text(
                text = errorMessage,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
            )
        }
    }

    cursorRows.forEachIndexed { rowIdx, row ->
        val isRowHighlighted = !isTextEditing && focusedRowIndex == rowIdx

        when (row) {
            is LoginCursorRow.ModeRow -> {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    row.options.forEach { opt ->
                        val isSelected = selectedModeId == opt.id
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .height(metrics.controlHeight)
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    when {
                                        isSelected -> accentColor.copy(alpha = 0.20f)
                                        isRowHighlighted -> accentColor.copy(alpha = 0.10f)
                                        else -> KoreConsoleTokens.GlassTop.copy(alpha = 0.72f)
                                    }
                                )
                                .clickable(role = Role.RadioButton) { onSelectMode(opt.id) }
                                .semantics { selected = isSelected }
                                .testTag(opt.testTag),
                            contentAlignment = Alignment.Center
                        ) {
                            Surface(
                                color = Color.Transparent,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(
                                    width = if (isRowHighlighted && isSelected) 2.dp else if (isSelected || isRowHighlighted) 1.5.dp else 1.dp,
                                    color = when {
                                        isRowHighlighted -> accentColor
                                        isSelected -> accentColor.copy(alpha = 0.72f)
                                        else -> Color.White.copy(alpha = 0.12f)
                                    }
                                ),
                                modifier = Modifier.matchParentSize()
                            ) {}
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                                modifier = Modifier.padding(horizontal = 10.dp)
                            ) {
                                if (isSelected) {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = null,
                                        tint = accentColor,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                                Text(
                                    text = opt.label,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                    ),
                                    color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            is LoginCursorRow.FieldRow -> {
                val field = row.field
                val isSecretRevealed = revealedSecretIds[field.id] == true
                val requester = fieldRequesters[field.id] ?: remember { FocusRequester() }
                val isBoxHighlighted = isRowHighlighted && (!field.isSecret || focusedSubCol == 0)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FramelessControllerInputBox(
                        field = field,
                        accentColor = accentColor,
                        controlHeight = metrics.controlHeight,
                        isUltraCompact = metrics.isUltraCompact,
                        isHighlighted = isBoxHighlighted,
                        isSecretRevealed = isSecretRevealed,
                        focusRequester = requester,
                        onFocusBox = {
                            onFocusRow(rowIdx, 0)
                            onSetTextEditing(true)
                        },
                        onKeyboardDone = {
                            focusManager.clearFocus()
                            keyboardController?.hide()
                            onSetTextEditing(false)
                        },
                        modifier = Modifier.weight(1f)
                    )

                    if (field.isSecret) {
                        val isPasteHighlighted = isRowHighlighted && focusedSubCol == 1
                        val isEyeHighlighted = isRowHighlighted && focusedSubCol == 2

                        if (metrics.controlHeight >= 46.dp) {
                            OutlinedIconButton(
                                onClick = {
                                    onFocusRow(rowIdx, 1)
                                    onPasteIntoField(field)
                                },
                                border = BorderStroke(
                                    width = if (isPasteHighlighted) 2.dp else 1.dp,
                                    color = if (isPasteHighlighted) accentColor else Color.White.copy(alpha = 0.14f)
                                ),
                                modifier = Modifier.testTag("${field.testTag}_paste_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.ContentPaste,
                                    contentDescription = "Paste ${field.label}",
                                    tint = if (isPasteHighlighted) accentColor else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(17.dp)
                                )
                            }

                            OutlinedIconButton(
                                onClick = {
                                    onFocusRow(rowIdx, 2)
                                    onToggleSecretReveal(field.id)
                                },
                                border = BorderStroke(
                                    width = if (isEyeHighlighted) 2.dp else 1.dp,
                                    color = if (isEyeHighlighted) accentColor else Color.White.copy(alpha = 0.14f)
                                ),
                                modifier = Modifier.testTag("${field.testTag}_toggle_visibility_button")
                            ) {
                                Icon(
                                    imageVector = if (isSecretRevealed) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                    contentDescription = if (isSecretRevealed) "Hide ${field.label}" else "Show ${field.label}",
                                    tint = if (isEyeHighlighted) accentColor else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(17.dp)
                                )
                            }
                        } else {
                            CompactSecretActionIcon(
                                icon = Icons.Default.ContentPaste,
                                contentDescription = "Paste ${field.label}",
                                isHighlighted = isPasteHighlighted,
                                accentColor = accentColor,
                                visualSize = metrics.controlHeight,
                                testTag = "${field.testTag}_paste_button",
                                onClick = {
                                    onFocusRow(rowIdx, 1)
                                    onPasteIntoField(field)
                                }
                            )
                            CompactSecretActionIcon(
                                icon = if (isSecretRevealed) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                contentDescription = if (isSecretRevealed) "Hide ${field.label}" else "Show ${field.label}",
                                isHighlighted = isEyeHighlighted,
                                accentColor = accentColor,
                                visualSize = metrics.controlHeight,
                                testTag = "${field.testTag}_toggle_visibility_button",
                                onClick = {
                                    onFocusRow(rowIdx, 2)
                                    onToggleSecretReveal(field.id)
                                }
                            )
                        }
                    }
                }
            }

            LoginCursorRow.HelperLinkRow -> {
                if (!helperLinkLabel.isNullOrBlank() && onHelperLinkClick != null) {
                    OutlinedButton(
                        onClick = {
                            onFocusRow(rowIdx, 0)
                            onHelperLinkClick()
                        },
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(
                            width = if (isRowHighlighted) 2.dp else 1.dp,
                            color = if (isRowHighlighted) accentColor else Color.White.copy(alpha = 0.14f)
                        ),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .height(metrics.controlHeight)
                            .let { base ->
                                if (helperLinkTestTag != null) base.testTag(helperLinkTestTag) else base
                            }
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                            contentDescription = null,
                            tint = accentColor,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = helperLinkLabel,
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            LoginCursorRow.SubmitRow -> {
                Button(
                    onClick = {
                        onFocusRow(rowIdx, 0)
                        focusManager.clearFocus()
                        keyboardController?.hide()
                        onSetTextEditing(false)
                        onSubmit()
                    },
                    enabled = !isLoading,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = accentColor,
                        contentColor = AmoledBlack
                    ),
                    border = if (isRowHighlighted) {
                        BorderStroke(2.5.dp, Color.White)
                    } else {
                        null
                    },
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .height(metrics.controlHeight)
                        .testTag(submitTestTag)
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(
                            color = AmoledBlack,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Connecting…", fontWeight = FontWeight.Bold, maxLines = 1)
                    } else {
                        Icon(
                            imageVector = submitIcon,
                            contentDescription = null,
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = submitLabel,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            LoginCursorRow.CancelEditRow -> {
                if (!cancelEditLabel.isNullOrBlank() && onCancelEdit != null) {
                    OutlinedButton(
                        onClick = {
                            onFocusRow(rowIdx, 0)
                            onCancelEdit()
                        },
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(
                            width = if (isRowHighlighted) 2.dp else 1.dp,
                            color = if (isRowHighlighted) accentColor else Color.White.copy(alpha = 0.14f)
                        ),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .height(metrics.controlHeight)
                            .testTag("${submitTestTag}_cancel_edit")
                    ) {
                        Text(cancelEditLabel, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }
    }
}

@Composable
private fun FramelessControllerInputBox(
    field: ServiceLoginFieldSpec,
    accentColor: Color,
    controlHeight: Dp,
    isUltraCompact: Boolean,
    isHighlighted: Boolean,
    isSecretRevealed: Boolean,
    focusRequester: FocusRequester,
    onFocusBox: () -> Unit,
    onKeyboardDone: () -> Unit,
    modifier: Modifier = Modifier
) {
    val keyboardController = LocalSoftwareKeyboardController.current
    var hasNativeFocus by remember { mutableStateOf(false) }
    val active = isHighlighted || hasNativeFocus

    BasicTextField(
        value = field.value,
        onValueChange = field.onValueChange,
        singleLine = true,
        textStyle = MaterialTheme.typography.bodyMedium.copy(
            color = Color.White,
            fontSize = if (isUltraCompact) 12.sp else 13.sp
        ),
        cursorBrush = SolidColor(accentColor),
        visualTransformation = if (field.isSecret && !isSecretRevealed) {
            PasswordVisualTransformation()
        } else {
            VisualTransformation.None
        },
        keyboardOptions = KeyboardOptions(
            keyboardType = field.keyboardType,
            imeAction = ImeAction.Done
        ),
        keyboardActions = KeyboardActions(
            onDone = { onKeyboardDone() }
        ),
        modifier = modifier
            .minimumInteractiveComponentSize()
            .height(controlHeight)
            .focusRequester(focusRequester)
            .onFocusChanged { focusState ->
                hasNativeFocus = focusState.isFocused
                if (focusState.isFocused) {
                    onFocusBox()
                }
            }
            .clickable {
                onFocusBox()
                runCatching {
                    focusRequester.requestFocus()
                    keyboardController?.show()
                }
            }
            .testTag(field.testTag),
        decorationBox = { innerTextField ->
            Surface(
                shape = RoundedCornerShape(11.dp),
                color = if (active) {
                    accentColor.copy(alpha = 0.12f)
                } else {
                    KoreConsoleTokens.GlassTop.copy(alpha = 0.78f)
                },
                border = BorderStroke(
                    width = if (active) 2.dp else 1.dp,
                    color = if (active) accentColor else Color.White.copy(alpha = 0.12f)
                ),
                modifier = Modifier.fillMaxSize()
            ) {
                if (isUltraCompact) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = field.label,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 10.sp
                            ),
                            color = if (active) accentColor else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                        Box(
                            modifier = Modifier.weight(1f),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            if (field.value.isEmpty()) {
                                Text(
                                    text = field.placeholder,
                                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            innerTextField()
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 12.dp, vertical = 4.dp),
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = field.label,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = if (active) accentColor else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Box(contentAlignment = Alignment.CenterStart) {
                            if (field.value.isEmpty()) {
                                Text(
                                    text = field.placeholder,
                                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            innerTextField()
                        }
                    }
                }
            }
        }
    )
}

@Composable
private fun CompactSecretActionIcon(
    icon: ImageVector,
    contentDescription: String,
    isHighlighted: Boolean,
    accentColor: Color,
    visualSize: Dp,
    testTag: String,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .size(visualSize)
            .clip(RoundedCornerShape(10.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = if (isHighlighted) accentColor.copy(alpha = 0.16f) else KoreConsoleTokens.GlassTop.copy(alpha = 0.72f),
            border = BorderStroke(
                width = if (isHighlighted) 2.dp else 1.dp,
                color = if (isHighlighted) accentColor else Color.White.copy(alpha = 0.12f)
            ),
            modifier = Modifier.matchParentSize()
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = contentDescription,
                    tint = if (isHighlighted) accentColor else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(15.dp)
                )
            }
        }
    }
}

internal fun readClipboardText(context: android.content.Context): String = runCatching {
    val cm = context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as? android.content.ClipboardManager
    cm?.primaryClip
        ?.takeIf { it.itemCount > 0 }
        ?.getItemAt(0)
        ?.coerceToText(context)
        ?.toString()
        ?.trim()
        .orEmpty()
}.getOrDefault("")
