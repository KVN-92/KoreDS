package com.example.ui.dualscreen

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.remote.RaGameProgressDetail
import com.example.data.remote.RaPlayedGameProgress
import com.example.data.remote.RaUserProfile
import com.example.ui.theme.CloudEmerald
import com.example.ui.theme.HardcoreGold
import com.example.ui.theme.SoftcoreSky
import com.example.util.HapticHelper
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow

private enum class RaTrophyFilter {
    ALL,
    UNLOCKED,
    LOCKED,
    HARDCORE
}

/**
 * Zero-redundancy RetroAchievements Companion View.
 * - When unauthenticated: provides a Dual-Screen Quick Touch Login Helper for effortless thumb typing.
 * - When connected: sole home of the Profile Hero, custom OLED Mastery Ring, Hardcore vs. Softcore ratio,
 *   full Gold/Sky progress bars for the highlighted RA game, quick touch filter chips,
 *   and scrollable Trophy Checklist.
 */
@Composable
fun RaCompanionView(
    isConfigured: Boolean,
    initialUsername: String = "",
    isAuthenticating: Boolean = false,
    authErrorMessage: String? = null,
    profile: RaUserProfile?,
    highlightedGame: RaPlayedGameProgress?,
    gameDetail: RaGameProgressDetail?,
    isLoadingDetail: Boolean,
    hapticsEnabled: Boolean,
    onLogin: (username: String, apiKey: String) -> Unit = { _, _ -> },
    onStartTouchEditing: () -> Unit = {},
    onFinishTouchEditing: () -> Unit = {},
    onRefreshProfile: () -> Unit,
    modifier: Modifier = Modifier,
    companionScrollDelta: SharedFlow<Float> = remember { MutableSharedFlow() }
) {
    val context = LocalContext.current
    var filter by remember { mutableStateOf(RaTrophyFilter.ALL) }
    val listState = rememberLazyListState()

    LaunchedEffect(companionScrollDelta) {
        companionScrollDelta.collect { delta ->
            listState.scrollBy(delta)
        }
    }

    if (!isConfigured) {
        val clipboardManager = LocalClipboardManager.current
        val keyboardController = LocalSoftwareKeyboardController.current
        val focusManager = LocalFocusManager.current
        var username by rememberSaveable(initialUsername) { mutableStateOf(initialUsername) }
        var apiKey by rememberSaveable { mutableStateOf("") }
        var showKey by remember { mutableStateOf(false) }

        val dismissTouchIme: () -> Unit = {
            keyboardController?.hide()
            focusManager.clearFocus(force = true)
            onFinishTouchEditing()
        }

        Column(
            modifier = modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(8.dp)
                .testTag("companion_ra_touch_login"),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.EmojiEvents,
                    contentDescription = null,
                    tint = HardcoreGold,
                    modifier = Modifier.size(22.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Quick Touch RetroAchievements Sign-In",
                        style = MaterialTheme.typography.titleSmall
                    )
                    Text(
                        text = "Enter your username and Web API Key here or use controller cursor on the main screen.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            OutlinedTextField(
                value = username,
                onValueChange = { username = it },
                label = { Text("RA Username") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { dismissTouchIme() }),
                modifier = Modifier
                    .fillMaxWidth()
                    .onFocusChanged { if (it.isFocused) onStartTouchEditing() }
                    .testTag("companion_ra_user_input")
            )

            OutlinedTextField(
                value = apiKey,
                onValueChange = { apiKey = it },
                label = { Text("RA Web API Key") },
                singleLine = true,
                visualTransformation = if (showKey) VisualTransformation.None else PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { dismissTouchIme() }),
                trailingIcon = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = {
                                clipboardManager.getText()?.text?.trim()?.takeIf { it.isNotEmpty() }?.let {
                                    apiKey = it
                                }
                            },
                            modifier = Modifier.focusProperties { canFocus = false }
                        ) {
                            Icon(
                                imageVector = Icons.Default.ContentPaste,
                                contentDescription = "Paste Web API Key",
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        IconButton(
                            onClick = { showKey = !showKey },
                            modifier = Modifier.focusProperties { canFocus = false }
                        ) {
                            Icon(
                                imageVector = if (showKey) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                contentDescription = if (showKey) "Hide Web API Key" else "Show Web API Key",
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .onFocusChanged { if (it.isFocused) onStartTouchEditing() }
                    .testTag("companion_ra_key_input")
            )

            if (!authErrorMessage.isNullOrBlank()) {
                Text(
                    text = authErrorMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }

            CompanionThumbPillButton(
                text = if (isAuthenticating) "Signing In…" else "Sign In & Sync",
                icon = Icons.Default.EmojiEvents,
                hapticsEnabled = hapticsEnabled,
                onClick = {
                    if (!isAuthenticating) {
                        dismissTouchIme()
                        onLogin(username, apiKey)
                    }
                },
                containerColor = HardcoreGold,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("companion_ra_connect_button")
            )
        }
        return
    }

    if (profile == null) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .testTag("companion_ra_unconfigured"),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.padding(16.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.EmojiEvents,
                    contentDescription = null,
                    tint = HardcoreGold,
                    modifier = Modifier.size(36.dp)
                )
                Text(
                    text = stringResource(R.string.companion_tab_ra),
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    text = "Tap Sync to load your RetroAchievements profile and trophy checklist.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(4.dp))
                CompanionThumbPillButton(
                    text = "Sync Profile",
                    icon = Icons.Default.Refresh,
                    hapticsEnabled = hapticsEnabled,
                    onClick = onRefreshProfile,
                    containerColor = HardcoreGold,
                    modifier = Modifier.testTag("companion_ra_primary_action")
                )
            }
        }
        return
    }

    val totalPointsPool = (profile.hardcorePoints + profile.softcorePoints).coerceAtLeast(1)
    val hardcoreRatio = (profile.hardcorePoints.toFloat() / totalPointsPool.toFloat()).coerceIn(0f, 1f)
    val masteredCount = profile.playedGames.count {
        it.numPossible > 0 && it.unlockedHardcore >= it.numPossible
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .testTag("companion_ra_view"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Profile Hero + Custom OLED Mastery Ring (sole home in Dual Mode)
        Surface(
            color = MaterialTheme.colorScheme.surfaceVariant,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, HardcoreGold.copy(alpha = 0.5f)),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("companion_ra_mastery_ring")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Hardcore vs. Softcore Mastery Ring
                Box(
                    modifier = Modifier.size(62.dp),
                    contentAlignment = Alignment.Center
                ) {
                    val trackColor = MaterialTheme.colorScheme.outline
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val stroke = Stroke(width = 7.dp.toPx(), cap = StrokeCap.Round)
                        val inset = 4.dp.toPx()
                        val arcSize = Size(size.width - inset * 2, size.height - inset * 2)
                        val topLeft = Offset(inset, inset)
                        drawArc(
                            color = trackColor,
                            startAngle = -90f,
                            sweepAngle = 360f,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = stroke
                        )
                        drawArc(
                            color = SoftcoreSky,
                            startAngle = -90f,
                            sweepAngle = 360f,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            alpha = 0.45f,
                            style = stroke
                        )
                        drawArc(
                            color = HardcoreGold,
                            startAngle = -90f,
                            sweepAngle = 360f * hardcoreRatio,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = stroke
                        )
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "${(hardcoreRatio * 100).toInt()}%",
                            style = MaterialTheme.typography.labelLarge,
                            color = HardcoreGold
                        )
                        Text(
                            text = "HC",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = profile.username,
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = "Rank #${profile.rank ?: "—"}",
                            style = MaterialTheme.typography.labelSmall,
                            color = CloudEmerald
                        )
                    }
                    Text(
                        text = "${profile.hardcorePoints} HC • ${profile.softcorePoints} SC • ${profile.trueRatioPoints} True",
                        style = MaterialTheme.typography.labelSmall,
                        color = HardcoreGold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "$masteredCount Mastered • ${profile.playedGames.size} Games Tracked",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // Highlighted Game Hardcore vs Softcore Breakdown (removed from Primary rows!)
        if (highlightedGame != null) {
            val total = highlightedGame.numPossible.coerceAtLeast(1)
            val hcFrac = (highlightedGame.unlockedHardcore.toFloat() / total.toFloat()).coerceIn(0f, 1f)
            val scFrac = (highlightedGame.unlockedSoftcore.toFloat() / total.toFloat()).coerceIn(0f, 1f)

            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Text(
                        text = highlightedGame.title,
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Hardcore ${highlightedGame.unlockedHardcore}/${highlightedGame.numPossible}",
                            style = MaterialTheme.typography.labelSmall,
                            color = HardcoreGold
                        )
                        Text(
                            text = "Softcore ${highlightedGame.unlockedSoftcore}/${highlightedGame.numPossible}",
                            style = MaterialTheme.typography.labelSmall,
                            color = SoftcoreSky
                        )
                    }
                    LinearProgressIndicator(
                        progress = { hcFrac },
                        color = HardcoreGold,
                        trackColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f),
                        modifier = Modifier.fillMaxWidth()
                    )
                    LinearProgressIndicator(
                        progress = { scFrac },
                        color = SoftcoreSky,
                        trackColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        // Quick Touch Filter Chips for Trophy List
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            val filters = listOf(
                Triple(RaTrophyFilter.ALL, R.string.companion_ra_filter_all, "ra_filter_all"),
                Triple(RaTrophyFilter.UNLOCKED, R.string.companion_ra_filter_unlocked, "ra_filter_unlocked"),
                Triple(RaTrophyFilter.LOCKED, R.string.companion_ra_filter_locked, "ra_filter_locked"),
                Triple(RaTrophyFilter.HARDCORE, R.string.companion_ra_filter_hardcore, "ra_filter_hardcore")
            )
            items(filters) { (entry, labelRes, tag) ->
                val selected = filter == entry
                Surface(
                    onClick = {
                        HapticHelper.performFocusTick(context, hapticsEnabled)
                        filter = entry
                    },
                    shape = CircleShape,
                    color = if (selected) {
                        HardcoreGold.copy(alpha = 0.2f)
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant
                    },
                    border = BorderStroke(
                        1.dp,
                        if (selected) HardcoreGold else MaterialTheme.colorScheme.outline
                    ),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .focusProperties { canFocus = false }
                        .testTag(tag)
                ) {
                    Box(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = stringResource(labelRes),
                            style = MaterialTheme.typography.labelMedium,
                            color = if (selected) HardcoreGold else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Scrollable Highlighted Trophy Checklist
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            when {
                isLoadingDetail -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(
                            color = HardcoreGold,
                            modifier = Modifier.size(24.dp),
                            strokeWidth = 2.dp
                        )
                    }
                }
                gameDetail == null -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(
                            text = "Tap or highlight a played game on the primary screen to inspect its full trophy checklist.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                else -> {
                    val filteredAchievements = remember(gameDetail.achievements, filter) {
                        when (filter) {
                            RaTrophyFilter.ALL -> gameDetail.achievements
                            RaTrophyFilter.UNLOCKED -> gameDetail.achievements.filter {
                                it.unlockedHardcore || it.unlockedSoftcore
                            }
                            RaTrophyFilter.LOCKED -> gameDetail.achievements.filter {
                                !it.unlockedHardcore && !it.unlockedSoftcore
                            }
                            RaTrophyFilter.HARDCORE -> gameDetail.achievements.filter {
                                it.unlockedHardcore
                            }
                        }
                    }

                    if (filteredAchievements.isEmpty()) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text(
                                text = "No trophies match this filter.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        LazyColumn(
                            state = listState,
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            items(filteredAchievements, key = { it.id }) { ach ->
                                CompactAchievementRow(ach = ach)
                            }
                            item { Spacer(modifier = Modifier.height(14.dp)) }
                        }
                    }
                }
            }
            BottomScrollFade(modifier = Modifier.align(Alignment.BottomCenter))
        }
    }
}
