package com.example.ui.dualscreen

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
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
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.remote.RaGameProgressDetail
import com.example.data.remote.RaPlayedGameProgress
import com.example.ui.theme.AlertCrimson
import com.example.ui.theme.HardcoreGold
import com.example.ui.theme.SoftcoreSky
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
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
 * Atmospheric RetroAchievements Companion View with blurred game icon backdrop,
 * capsule mastery progress meter, slim 32.dp segmented filter bar, and frosted trophy cards.
 */
@Composable
fun RaCompanionView(
    isConfigured: Boolean,
    initialUsername: String = "",
    isAuthenticating: Boolean = false,
    authErrorMessage: String? = null,
    highlightedGame: RaPlayedGameProgress?,
    gameDetail: RaGameProgressDetail?,
    isLoadingDetail: Boolean,
    hapticsEnabled: Boolean,
    onLogin: (username: String, apiKey: String) -> Unit = { _, _ -> },
    onStartTouchEditing: () -> Unit = {},
    onFinishTouchEditing: () -> Unit = {},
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

        var focusedFields by remember { mutableStateOf(emptySet<String>()) }
        LaunchedEffect(focusedFields.isNotEmpty()) {
            if (focusedFields.isNotEmpty()) onStartTouchEditing() else onFinishTouchEditing()
        }
        androidx.compose.runtime.DisposableEffect(Unit) {
            onDispose { onFinishTouchEditing() }
        }
        val updateFieldFocus: (String, Boolean) -> Unit = { id, isFocused ->
            focusedFields = if (isFocused) focusedFields + id else focusedFields - id
        }

        val dismissTouchIme: () -> Unit = {
            focusedFields = emptySet()
            keyboardController?.hide()
            focusManager.clearFocus(force = true)
            onFinishTouchEditing()
        }

        Box(
            modifier = modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(14.dp))
                .testTag("companion_ra_touch_login")
        ) {
            BlurredArtworkBackdrop(artModel = null, accentColor = HardcoreGold)
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(6.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CompanionGlassCard(
                    accentColor = HardcoreGold,
                    borderAccentAlpha = 0.36f,
                    contentPadding = PaddingValues(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.EmojiEvents,
                            contentDescription = null,
                            tint = HardcoreGold,
                            modifier = Modifier.size(20.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Quick Touch RA Sign-In",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = TextPrimary
                            )
                            Text(
                                text = "Enter username and Web API Key here or use controller on main screen.",
                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                                color = TextSecondary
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
                            .onFocusChanged { updateFieldFocus("user", it.isFocused) }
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
                                    Icon(Icons.Default.ContentPaste, contentDescription = "Paste Web API Key", modifier = Modifier.size(18.dp))
                                }
                                IconButton(
                                    onClick = { showKey = !showKey },
                                    modifier = Modifier.focusProperties { canFocus = false }
                                ) {
                                    Icon(
                                        if (showKey) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                        contentDescription = if (showKey) "Hide Web API Key" else "Show Web API Key",
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .onFocusChanged { updateFieldFocus("key", it.isFocused) }
                            .testTag("companion_ra_key_input")
                    )

                    if (!authErrorMessage.isNullOrBlank()) {
                        Text(
                            text = authErrorMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = AlertCrimson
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
                        contentColor = Color(0xFF1A1200),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("companion_ra_connect_button")
                    )
                }
            }
        }
        return
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(14.dp))
            .testTag("companion_ra_view")
    ) {
        BlurredArtworkBackdrop(
            artModel = highlightedGame?.iconUrl ?: gameDetail?.iconUrl,
            accentColor = HardcoreGold
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(8.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            if (highlightedGame != null) {
                val total = highlightedGame.numPossible.coerceAtLeast(0)
                val unlockedMax = maxOf(highlightedGame.unlockedHardcore, highlightedGame.unlockedSoftcore)
                val masteryFraction = if (total > 0) unlockedMax.toFloat() / total.toFloat() else 0f
                val meterColor = if (highlightedGame.unlockedHardcore > 0) HardcoreGold else SoftcoreSky

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = highlightedGame.title,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Surface(
                                shape = CircleShape,
                                color = HardcoreGold.copy(alpha = 0.16f),
                                border = BorderStroke(1.dp, HardcoreGold.copy(alpha = 0.42f))
                            ) {
                                Text(
                                    text = "HC ${highlightedGame.unlockedHardcore}/$total",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 9.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    color = HardcoreGold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                            Surface(
                                shape = CircleShape,
                                color = SoftcoreSky.copy(alpha = 0.14f),
                                border = BorderStroke(1.dp, SoftcoreSky.copy(alpha = 0.36f))
                            ) {
                                Text(
                                    text = "SC ${highlightedGame.unlockedSoftcore}/$total",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 9.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    color = SoftcoreSky,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                    CompanionCapsuleProgressBar(
                        progress = masteryFraction,
                        accentColor = meterColor,
                        height = 6.dp
                    )
                }
            }

            // Slim 32.dp segmented filter bar
            val allLabel = stringResource(R.string.companion_ra_filter_all)
            val unlockedLabel = stringResource(R.string.companion_ra_filter_unlocked)
            val lockedLabel = stringResource(R.string.companion_ra_filter_locked)
            val hardcoreLabel = stringResource(R.string.companion_ra_filter_hardcore)

            CompanionSegmentedBar(
                items = RaTrophyFilter.entries,
                selectedItem = filter,
                labelFor = {
                    when (it) {
                        RaTrophyFilter.ALL -> allLabel
                        RaTrophyFilter.UNLOCKED -> unlockedLabel
                        RaTrophyFilter.LOCKED -> lockedLabel
                        RaTrophyFilter.HARDCORE -> hardcoreLabel
                    }
                },
                testTagFor = {
                    when (it) {
                        RaTrophyFilter.ALL -> "ra_filter_all"
                        RaTrophyFilter.UNLOCKED -> "ra_filter_unlocked"
                        RaTrophyFilter.LOCKED -> "ra_filter_locked"
                        RaTrophyFilter.HARDCORE -> "ra_filter_hardcore"
                    }
                },
                onSelect = { entry ->
                    HapticHelper.performFocusTick(context, hapticsEnabled)
                    filter = entry
                },
                accentColor = HardcoreGold,
                height = 32.dp
            )

            // Full-height frosted trophy list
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
                                modifier = Modifier.size(22.dp),
                                strokeWidth = 2.dp
                            )
                        }
                    }

                    gameDetail == null -> {
                        CompanionGlassCard(
                            accentColor = HardcoreGold,
                            modifier = Modifier.fillMaxSize()
                        ) {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Text(
                                    text = "Highlight a played game on the main screen to inspect its trophy checklist.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                            }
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
                                    color = TextSecondary
                                )
                            }
                        } else {
                            LazyColumn(
                                state = listState,
                                modifier = Modifier.fillMaxSize(),
                                verticalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                items(filteredAchievements, key = { it.id }) { ach ->
                                    CompactAchievementRow(ach = ach)
                                }
                                item { Spacer(modifier = Modifier.height(10.dp)) }
                            }
                        }
                    }
                }
                BottomScrollFade(modifier = Modifier.align(Alignment.BottomCenter))
            }
        }
    }
}
