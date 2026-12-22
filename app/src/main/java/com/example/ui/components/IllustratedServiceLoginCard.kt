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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedIconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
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

/**
 * Controller-first illustrated dark-OLED login card shared by Cloud (RomM) and Trophies (RetroAchievements).
 *
 * - Side-by-side left illustration + right form on wide 16:9 (`maxWidth >= 660.dp`), compact top art on narrower/31:27.
 * - Automatically hides the illustration whenever the on-screen IME keyboard is open so the text box stays completely clear.
 * - Controller cursor highlights boxes with D-pad Up/Down; pressing the active Confirm button opens the keyboard;
 *   pressing Keyboard Done (or controller Back) closes the keyboard back to the controller cursor on every box.
 * - Secret fields include controller-reachable (D-pad Right) Paste and Show/Hide Key buttons (`>= 48.dp` touch targets).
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
    val clipboardManager = LocalClipboardManager.current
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
                                val clip = clipboardManager.getText()?.text?.trim().orEmpty()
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
            .verticalScroll(rememberScrollState())
            .padding(vertical = 6.dp)
            .testTag("illustrated_service_login_card"),
        contentAlignment = Alignment.TopCenter
    ) {
        val isWide16By9 = maxWidth >= 660.dp

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 980.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                border = BorderStroke(1.dp, accentColor.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                if (isWide16By9 && showIllustration) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ServiceNeonIllustrationPane(
                            illustrationRes = illustrationRes,
                            contentDescription = illustrationContentDescription,
                            badgeLabel = badgeLabel,
                            accentColor = accentColor,
                            modifier = Modifier
                                .weight(0.41f)
                                .heightIn(min = 310.dp)
                                .testTag("service_login_illustration")
                        )

                        Column(
                            modifier = Modifier
                                .weight(0.59f)
                                .padding(horizontal = 20.dp, vertical = 18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            ServiceLoginFormBody(
                                title = title,
                                subtitle = subtitle,
                                accentColor = accentColor,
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
                                    val clip = clipboardManager.getText()?.text?.trim().orEmpty()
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
                    Column(modifier = Modifier.fillMaxWidth()) {
                        if (showIllustration) {
                            ServiceNeonIllustrationPane(
                                illustrationRes = illustrationRes,
                                contentDescription = illustrationContentDescription,
                                badgeLabel = badgeLabel,
                                accentColor = accentColor,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(124.dp)
                                    .testTag("service_login_illustration")
                            )
                        }
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            ServiceLoginFormBody(
                                title = title,
                                subtitle = subtitle,
                                accentColor = accentColor,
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
                                    val clip = clipboardManager.getText()?.text?.trim().orEmpty()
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
                }
            }

            // Small muted caption letting the player know optional pages can be hidden in Settings -> General
            Text(
                text = stringResource(R.string.service_page_hide_hint),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .padding(horizontal = 16.dp, vertical = 2.dp)
                    .testTag("service_page_hide_hint_text")
            )
        }
    }
}

@Composable
private fun ServiceNeonIllustrationPane(
    @DrawableRes illustrationRes: Int,
    contentDescription: String,
    badgeLabel: String,
    accentColor: Color,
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
                            AmoledBlack.copy(alpha = 0.12f),
                            AmoledBlack.copy(alpha = 0.72f)
                        )
                    )
                )
        )
        Surface(
            color = AmoledBlack.copy(alpha = 0.78f),
            shape = RoundedCornerShape(8.dp),
            border = BorderStroke(1.dp, accentColor.copy(alpha = 0.7f)),
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(12.dp)
        ) {
            Text(
                text = badgeLabel,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = accentColor,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
            )
        }
    }
}

@Composable
private fun ServiceLoginFormBody(
    title: String,
    subtitle: String,
    accentColor: Color,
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

    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
            color = Color.White
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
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
                modifier = Modifier.padding(10.dp)
            )
        }
    }

    cursorRows.forEachIndexed { rowIdx, row ->
        val isRowHighlighted = !isTextEditing && focusedRowIndex == rowIdx

        when (row) {
            is LoginCursorRow.ModeRow -> {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (isRowHighlighted) accentColor.copy(alpha = 0.12f) else Color.Transparent,
                    border = if (isRowHighlighted) BorderStroke(2.dp, accentColor) else null,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = if (isRowHighlighted) 8.dp else 0.dp, vertical = 2.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        row.options.forEach { opt ->
                            FilterChip(
                                selected = selectedModeId == opt.id,
                                onClick = { onSelectMode(opt.id) },
                                label = { Text(opt.label, maxLines = 1) },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag(opt.testTag)
                            )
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
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (isBoxHighlighted) accentColor.copy(alpha = 0.10f) else Color.Transparent,
                        border = if (isBoxHighlighted) {
                            BorderStroke(2.dp, accentColor)
                        } else {
                            BorderStroke(1.dp, Color.Transparent)
                        },
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                onFocusRow(rowIdx, 0)
                                onSetTextEditing(true)
                                runCatching {
                                    requester.requestFocus()
                                    keyboardController?.show()
                                }
                            }
                    ) {
                        OutlinedTextField(
                            value = field.value,
                            onValueChange = field.onValueChange,
                            label = { Text(field.label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            placeholder = {
                                Text(
                                    text = field.placeholder,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            singleLine = true,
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
                                onDone = {
                                    focusManager.clearFocus()
                                    keyboardController?.hide()
                                    onSetTextEditing(false)
                                }
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(if (isBoxHighlighted) 3.dp else 0.dp)
                                .focusRequester(requester)
                                .onFocusChanged { focusState ->
                                    if (focusState.isFocused) {
                                        onFocusRow(rowIdx, 0)
                                        onSetTextEditing(true)
                                    }
                                }
                                .testTag(field.testTag)
                        )
                    }

                    if (field.isSecret) {
                        val isPasteHighlighted = isRowHighlighted && focusedSubCol == 1
                        val isEyeHighlighted = isRowHighlighted && focusedSubCol == 2

                        OutlinedIconButton(
                            onClick = {
                                onFocusRow(rowIdx, 1)
                                onPasteIntoField(field)
                            },
                            border = BorderStroke(
                                width = if (isPasteHighlighted) 2.dp else 1.dp,
                                color = if (isPasteHighlighted) accentColor else MaterialTheme.colorScheme.outline
                            ),
                            modifier = Modifier.testTag("${field.testTag}_paste_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.ContentPaste,
                                contentDescription = "Paste ${field.label}",
                                tint = if (isPasteHighlighted) accentColor else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }

                        OutlinedIconButton(
                            onClick = {
                                onFocusRow(rowIdx, 2)
                                onToggleSecretReveal(field.id)
                            },
                            border = BorderStroke(
                                width = if (isEyeHighlighted) 2.dp else 1.dp,
                                color = if (isEyeHighlighted) accentColor else MaterialTheme.colorScheme.outline
                            ),
                            modifier = Modifier.testTag("${field.testTag}_toggle_visibility_button")
                        ) {
                            Icon(
                                imageVector = if (isSecretRevealed) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                contentDescription = if (isSecretRevealed) "Hide ${field.label}" else "Show ${field.label}",
                                tint = if (isEyeHighlighted) accentColor else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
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
                        border = BorderStroke(
                            width = if (isRowHighlighted) 2.dp else 1.dp,
                            color = if (isRowHighlighted) accentColor else MaterialTheme.colorScheme.outline
                        ),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .let { base ->
                                if (helperLinkTestTag != null) base.testTag(helperLinkTestTag) else base
                            }
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                            contentDescription = null,
                            tint = accentColor,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = helperLinkLabel,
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
                    colors = ButtonDefaults.buttonColors(
                        containerColor = accentColor,
                        contentColor = AmoledBlack
                    ),
                    border = if (isRowHighlighted) {
                        BorderStroke(2.5.dp, Color.White)
                    } else {
                        null
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag(submitTestTag)
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(
                            color = AmoledBlack,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Connecting…", fontWeight = FontWeight.Bold)
                    } else {
                        Icon(
                            imageVector = submitIcon,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = submitLabel,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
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
                        border = BorderStroke(
                            width = if (isRowHighlighted) 2.dp else 1.dp,
                            color = if (isRowHighlighted) accentColor else MaterialTheme.colorScheme.outline
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("${submitTestTag}_cancel_edit")
                    ) {
                        Text(cancelEditLabel)
                    }
                }
            }
        }
    }
}
