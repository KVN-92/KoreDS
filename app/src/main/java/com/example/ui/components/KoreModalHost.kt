package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

internal data class HostedModalEntry(
    val id: Any,
    val onDismiss: () -> Unit,
    val content: @Composable () -> Unit
)

/**
 * Stack-based inline modal host rendered inside the active window/screen bezel so dialogs and
 * action sheets never spawn a separate OS Dialog window (preserving controller mappings and Immersion Mode).
 */
@Stable
class TopScreenModalHostState {
    internal val entries = mutableStateListOf<HostedModalEntry>()

    val hasActiveModals: Boolean
        get() = entries.isNotEmpty()

    fun dismissTopModal(): Boolean {
        val top = entries.lastOrNull() ?: return false
        top.onDismiss()
        return true
    }

    internal fun registerIfAbsent(entry: HostedModalEntry) {
        if (entries.none { it.id === entry.id }) {
            entries.add(entry)
        }
    }

    internal fun remove(id: Any) {
        entries.removeAll { it.id === id }
    }
}

val LocalTopScreenModalHost = compositionLocalOf<TopScreenModalHostState?> { null }

/**
 * Renders any registered inline modals cleanly inside the active window/screen bezel overlay
 * without spawning a separate OS Dialog window.
 */
@Composable
fun TopScreenModalOverlayHost(
    state: TopScreenModalHostState,
    modifier: Modifier = Modifier
) {
    val topEntry = state.entries.lastOrNull() ?: return
    val scrimInteractionSource = remember { MutableInteractionSource() }
    Box(
        modifier = modifier
            .fillMaxSize()
            .testTag("top_screen_constrained_modal_overlay"),
        contentAlignment = Alignment.Center
    ) {
        // Backdrop scrim behind the modal card
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.78f))
                .clickable(
                    interactionSource = scrimInteractionSource,
                    indication = null,
                    onClick = topEntry.onDismiss
                )
        )
        Box(
            modifier = Modifier
                .widthIn(max = 560.dp)
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            topEntry.content()
        }
    }
}

/**
 * Drop-in replacement for Compose [Dialog] that hosts modals inline inside [LocalTopScreenModalHost]
 * when provided, falling back to a standard Material 3 [Dialog] otherwise.
 */
@Composable
fun KoreDialog(
    onDismissRequest: () -> Unit,
    properties: DialogProperties = DialogProperties(),
    content: @Composable () -> Unit
) {
    val host = LocalTopScreenModalHost.current
    if (host == null) {
        Dialog(
            onDismissRequest = onDismissRequest,
            properties = properties,
            content = content
        )
    } else {
        val id = remember { Any() }
        val latestDismissState = rememberUpdatedState(onDismissRequest)
        val latestContentState = rememberUpdatedState(content)
        val entry = remember(id) {
            HostedModalEntry(
                id = id,
                onDismiss = { latestDismissState.value.invoke() },
                content = { latestContentState.value.invoke() }
            )
        }
        SideEffect {
            host.registerIfAbsent(entry)
        }
        DisposableEffect(host, id) {
            onDispose { host.remove(id) }
        }
    }
}

/**
 * Drop-in replacement for Material 3 [AlertDialog] that renders inline inside [LocalTopScreenModalHost]
 * when provided, falling back to standard M3 [AlertDialog] otherwise.
 */
@Composable
fun KoreAlertDialog(
    onDismissRequest: () -> Unit,
    confirmButton: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    dismissButton: (@Composable () -> Unit)? = null,
    title: (@Composable () -> Unit)? = null,
    text: (@Composable () -> Unit)? = null,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerHigh
) {
    val host = LocalTopScreenModalHost.current
    if (host == null) {
        AlertDialog(
            onDismissRequest = onDismissRequest,
            confirmButton = confirmButton,
            modifier = modifier,
            dismissButton = dismissButton,
            title = title,
            text = text,
            containerColor = containerColor
        )
    } else {
        KoreDialog(onDismissRequest = onDismissRequest) {
            Surface(
                color = containerColor,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.8f)),
                modifier = modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp)
                ) {
                    if (title != null) {
                        title()
                        Spacer(modifier = Modifier.height(8.dp))
                    }
                    if (text != null) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f, fill = false)
                                .verticalScroll(rememberScrollState())
                        ) {
                            text()
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        dismissButton?.invoke()
                        confirmButton()
                    }
                }
            }
        }
    }
}
