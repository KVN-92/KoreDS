package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.LocalKoreOsTheme
import com.example.ui.theme.ObsidianDeck
import com.example.ui.theme.TextSecondary

/**
 * Compact header Search toggle icon matching the Home Hub header.
 * Keeps headers uncluttered until tapped or triggered with the controller Y button.
 */
@Composable
fun KoreCompactSearchToggleButton(
    isExpanded: Boolean,
    hasActiveQuery: Boolean,
    onToggle: () -> Unit,
    testTag: String,
    contentDescription: String = "Search",
    accentColor: Color = LocalKoreOsTheme.current.accent,
    modifier: Modifier = Modifier
) {
    val active = isExpanded || hasActiveQuery
    KoreConsoleIconPill(
        icon = if (active) Icons.Default.Close else Icons.Default.Search,
        contentDescription = if (active) "Close search" else contentDescription,
        onClick = onToggle,
        size = 34.dp,
        iconSize = 17.dp,
        tint = TextSecondary,
        accentColor = accentColor,
        selected = active,
        modifier = modifier.testTag(testTag)
    )
}

/**
 * Shared expandable inline search field revealed by [KoreCompactSearchToggleButton] or
 * controller Y-button press (`focusSearchRequestTick`).
 */
@Composable
fun KoreExpandableSearchField(
    isExpanded: Boolean,
    query: String,
    placeholder: String,
    onQueryChange: (String) -> Unit,
    onClose: () -> Unit,
    focusRequester: FocusRequester,
    inputTestTag: String,
    modifier: Modifier = Modifier,
    accentColor: Color = LocalKoreOsTheme.current.accent,
    onTextEditingChanged: (Boolean) -> Unit = {},
    showVoiceButton: Boolean = false,
    isVoiceListening: Boolean = false,
    onVoiceSearchClick: (() -> Unit)? = null,
    voiceButtonTestTag: String = "voice_search_button"
) {
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current

    LaunchedEffect(isExpanded) {
        if (isExpanded) {
            runCatching { focusRequester.requestFocus() }
            keyboardController?.show()
        }
    }

    AnimatedVisibility(visible = isExpanded || query.isNotBlank()) {
        OutlinedTextField(
            value = query,
            onValueChange = onQueryChange,
            placeholder = {
                Text(
                    text = placeholder,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(
                onSearch = {
                    focusManager.clearFocus()
                    keyboardController?.hide()
                    onTextEditingChanged(false)
                }
            ),
            leadingIcon = {
                Icon(
                    imageVector = Icons.Default.Search,
                    contentDescription = null,
                    tint = accentColor
                )
            },
            trailingIcon = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (showVoiceButton && onVoiceSearchClick != null) {
                        IconButton(
                            onClick = onVoiceSearchClick,
                            modifier = Modifier.testTag(voiceButtonTestTag)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Mic,
                                contentDescription = "Voice search",
                                tint = if (isVoiceListening) accentColor else TextSecondary
                            )
                        }
                    }
                    IconButton(
                        onClick = {
                            if (query.isNotEmpty()) {
                                onQueryChange("")
                            } else {
                                focusManager.clearFocus()
                                keyboardController?.hide()
                                onTextEditingChanged(false)
                                onClose()
                            }
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = if (query.isNotEmpty()) "Clear search" else "Close search",
                            tint = TextSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            },
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = accentColor,
                unfocusedBorderColor = HairlineBorder,
                focusedContainerColor = ObsidianDeck.copy(alpha = 0.92f),
                unfocusedContainerColor = ObsidianDeck.copy(alpha = 0.80f),
                cursorColor = accentColor
            ),
            modifier = modifier
                .fillMaxWidth()
                .padding(bottom = 6.dp)
                .focusRequester(focusRequester)
                .onFocusChanged { onTextEditingChanged(it.isFocused) }
                .testTag(inputTestTag)
        )
    }
}
