package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import coil.compose.AsyncImage
import com.example.R
import com.example.data.remote.RaPlayedGameProgress
import com.example.data.remote.RaRecentUnlock
import com.example.data.remote.RaUserProfile
import com.example.feature.shell.GridNavEvent
import com.example.ui.adaptive.KoreAdaptiveLayout
import com.example.ui.components.IllustratedServiceLoginCard
import com.example.ui.components.KoreCompactSearchToggleButton
import com.example.ui.components.KoreConsolePill
import com.example.ui.components.KoreConsoleProgressBar
import com.example.ui.components.KoreConsoleTokens
import com.example.ui.components.KoreExpandableSearchField
import com.example.ui.components.ServiceLoginFieldSpec
import com.example.ui.components.koreConsoleFocusHalo
import com.example.ui.theme.AlertCrimson
import com.example.ui.theme.CloudEmerald
import com.example.ui.theme.HardcoreGold
import com.example.ui.theme.HardcoreGoldContainer
import com.example.ui.theme.LocalKoreOsTheme
import com.example.ui.theme.SoftcoreSky
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.util.HapticHelper
import com.example.util.UiSoundEffect
import com.example.util.UiSoundEngine
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.launch
import coil.request.ImageRequest

@Composable
fun RetroAchievementsScreen(
    isConfigured: Boolean,
    raUsername: String = "",
    profile: RaUserProfile?,
    isLoading: Boolean,
    errorMessage: String?,
    modifier: Modifier = Modifier,
    uiSoundsEnabled: Boolean = true,
    isTextEditing: Boolean = false,
    isDualCompanionVisible: Boolean = false,
    highlightedGameId: Int? = null,
    hapticsEnabled: Boolean = true,
    adaptiveLayout: KoreAdaptiveLayout,
    gridNavEvents: SharedFlow<GridNavEvent> = remember { MutableSharedFlow() },
    pageShortcutEvents: SharedFlow<com.example.feature.shell.PageShortcutAction> = remember { MutableSharedFlow() },
    focusSearchRequestTick: Int = 0,
    quickActionBarRequestTick: Int = 0,
    onSetTextEditing: (Boolean) -> Unit = {},
    onLogin: (username: String, webApiKey: String) -> Unit = { _, _ -> },
    onSignOut: () -> Unit = {},
    onPlayedGameFocused: (RaPlayedGameProgress) -> Unit = {},
    onRefresh: () -> Unit
) {
    val context = LocalContext.current

    // Tap X (Context Button) -> Sync profile when signed in
    LaunchedEffect(quickActionBarRequestTick) {
        if (quickActionBarRequestTick > 0 && isConfigured) {
            onRefresh()
        }
    }
    LaunchedEffect(pageShortcutEvents, isConfigured) {
        pageShortcutEvents.collect { shortcut ->
            if (shortcut == com.example.feature.shell.PageShortcutAction.TERTIARY_X && isConfigured) {
                onRefresh()
            }
        }
    }

    if (!isConfigured) {
        var draftUser by rememberSaveable(raUsername) { mutableStateOf(raUsername) }
        var draftApiKey by rememberSaveable { mutableStateOf("") }

        val loginFields = remember(draftUser, draftApiKey) {
            listOf(
                ServiceLoginFieldSpec(
                    id = "ra_username",
                    label = "RetroAchievements Username",
                    placeholder = "Your RA username",
                    value = draftUser,
                    onValueChange = { draftUser = it },
                    testTag = "ra_login_username_input"
                ),
                ServiceLoginFieldSpec(
                    id = "ra_web_api_key",
                    label = "Web API Key",
                    placeholder = "Paste Web API Key from RA Control Panel",
                    value = draftApiKey,
                    onValueChange = { draftApiKey = it },
                    testTag = "ra_login_apikey_input",
                    isSecret = true,
                    keyboardType = KeyboardType.Password
                )
            )
        }

        Column(
            modifier = modifier
                .fillMaxSize()
                .padding(horizontal = adaptiveLayout.screenHorizontalPadding)
        ) {
            IllustratedServiceLoginCard(
                illustrationRes = R.drawable.img_trophy_neon_1797913648386,
                illustrationContentDescription = "RetroAchievements Gold Trophy Neon Illustration",
                badgeLabel = "RETROACHIEVEMENTS TROPHIES",
                title = stringResource(R.string.ra_not_connected_title),
                subtitle = "Sign in with your RetroAchievements username and Web API Key to track Hardcore mastery, recent unlocks, and 2nd-screen checklists.",
                accentColor = HardcoreGold,
                fields = loginFields,
                helperLinkLabel = "Open RetroAchievements Settings Page",
                helperLinkTestTag = "ra_open_web_settings_button",
                onHelperLinkClick = {
                    runCatching {
                        val intent = Intent(
                            Intent.ACTION_VIEW,
                            "https://retroachievements.org/controlpanel.php".toUri()
                        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        context.startActivity(intent)
                    }
                },
                submitLabel = "Sign In & Sync Trophies",
                submitIcon = Icons.Default.EmojiEvents,
                submitTestTag = "ra_connect_button",
                isLoading = isLoading,
                errorMessage = errorMessage,
                isTextEditing = isTextEditing,
                hapticsEnabled = hapticsEnabled,
                uiSoundsEnabled = uiSoundsEnabled,
                gridNavEvents = gridNavEvents,
                onSetTextEditing = onSetTextEditing,
                onSubmit = { onLogin(draftUser, draftApiKey) }
            )
        }
        return
    }

    val osAccent = LocalKoreOsTheme.current.accent
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    val unlocksRowState = rememberLazyListState()

    var searchQuery by rememberSaveable { mutableStateOf("") }
    var isSearchExpanded by remember { mutableStateOf(false) }
    val searchFocusRequester = remember { FocusRequester() }

    var lastHandledSearchTick by remember { mutableIntStateOf(focusSearchRequestTick) }
    LaunchedEffect(focusSearchRequestTick) {
        if (focusSearchRequestTick > lastHandledSearchTick) {
            lastHandledSearchTick = focusSearchRequestTick
            isSearchExpanded = true
            onSetTextEditing(true)
        }
    }

    val normalizedQuery = searchQuery.trim()
    val filteredUnlocks = remember(profile?.recentUnlocks, normalizedQuery) {
        val list = profile?.recentUnlocks.orEmpty()
        if (normalizedQuery.isEmpty()) list else list.filter {
            it.title.contains(normalizedQuery, ignoreCase = true) ||
                it.gameTitle.contains(normalizedQuery, ignoreCase = true)
        }
    }
    val filteredPlayedGames = remember(profile?.playedGames, normalizedQuery) {
        val list = profile?.playedGames.orEmpty()
        if (normalizedQuery.isEmpty()) list else list.filter {
            it.title.contains(normalizedQuery, ignoreCase = true) ||
                it.consoleName.contains(normalizedQuery, ignoreCase = true)
        }
    }

    // Zone 0 = Recent Unlocks LazyRow, Zone 1 = Played Games list/grid
    var focusZone by rememberSaveable { mutableIntStateOf(if (filteredPlayedGames.isNotEmpty()) 1 else 0) }
    var unlockFocusIdx by rememberSaveable { mutableIntStateOf(0) }
    var playedFocusIdx by rememberSaveable { mutableIntStateOf(0) }
    val safeUnlockIdx = unlockFocusIdx.coerceIn(0, (filteredUnlocks.size - 1).coerceAtLeast(0))
    val safePlayedIdx = playedFocusIdx.coerceIn(0, (filteredPlayedGames.size - 1).coerceAtLeast(0))

    LaunchedEffect(highlightedGameId, filteredPlayedGames) {
        val idx = highlightedGameId?.let { id -> filteredPlayedGames.indexOfFirst { it.gameId == id } } ?: -1
        if (idx >= 0) playedFocusIdx = idx
    }

    val showHero = profile != null && !isDualCompanionVisible && normalizedQuery.isEmpty()
    val playedListStartIndex = remember(showHero, filteredUnlocks.isNotEmpty(), errorMessage != null, isLoading && profile == null) {
        var idx = 1 // header
        if (errorMessage != null) idx++
        if (isLoading && profile == null) idx++
        if (showHero) idx++
        if (filteredUnlocks.isNotEmpty()) idx += 2 // section title + LazyRow
        if (filteredPlayedGames.isNotEmpty()) idx += 1 // section title
        idx
    }

    val latestUnlocks by rememberUpdatedState(filteredUnlocks)
    val latestPlayed by rememberUpdatedState(filteredPlayedGames)
    val latestZone by rememberUpdatedState(focusZone)
    val latestUnlockIdx by rememberUpdatedState(safeUnlockIdx)
    val latestPlayedIdx by rememberUpdatedState(safePlayedIdx)
    val latestTwoCol by rememberUpdatedState(adaptiveLayout.useTwoColumnRaGrid)
    val latestPlayedStart by rememberUpdatedState(playedListStartIndex)
    val latestEditing by rememberUpdatedState(isTextEditing)
    val latestHaptics by rememberUpdatedState(hapticsEnabled)
    val latestSounds by rememberUpdatedState(uiSoundsEnabled)

    LaunchedEffect(gridNavEvents) {
        gridNavEvents.collect { event ->
            if (latestEditing) return@collect
            val unlocks = latestUnlocks
            val played = latestPlayed
            val cols = if (latestTwoCol) 2 else 1
            when {
                latestZone == 0 && unlocks.isNotEmpty() -> {
                    when (event) {
                        GridNavEvent.MOVE_LEFT -> {
                            val next = (latestUnlockIdx - 1).coerceAtLeast(0)
                            if (next != latestUnlockIdx) {
                                unlockFocusIdx = next
                                HapticHelper.performFocusTick(context, latestHaptics)
                                UiSoundEngine.play(UiSoundEffect.FOCUS_TICK, latestSounds)
                                scope.launch { runCatching { unlocksRowState.animateScrollToItem(next) } }
                            }
                        }
                        GridNavEvent.MOVE_RIGHT -> {
                            val next = (latestUnlockIdx + 1).coerceAtMost(unlocks.lastIndex)
                            if (next != latestUnlockIdx) {
                                unlockFocusIdx = next
                                HapticHelper.performFocusTick(context, latestHaptics)
                                UiSoundEngine.play(UiSoundEffect.FOCUS_TICK, latestSounds)
                                scope.launch { runCatching { unlocksRowState.animateScrollToItem(next) } }
                            }
                        }
                        GridNavEvent.MOVE_DOWN, GridNavEvent.PAGE_DOWN -> {
                            if (played.isNotEmpty()) {
                                focusZone = 1
                                playedFocusIdx = 0
                                onPlayedGameFocused(played[0])
                                HapticHelper.performFocusTick(context, latestHaptics)
                                UiSoundEngine.play(UiSoundEffect.FOCUS_TICK, latestSounds)
                                scope.launch { runCatching { listState.animateScrollToItem(latestPlayedStart) } }
                            }
                        }
                        else -> Unit
                    }
                }
                played.isNotEmpty() -> {
                    val cur = latestPlayedIdx.coerceIn(0, played.lastIndex)
                    when (event) {
                        GridNavEvent.MOVE_LEFT -> if (cols == 2 && cur % 2 == 1) {
                            val next = cur - 1
                            playedFocusIdx = next
                            onPlayedGameFocused(played[next])
                            HapticHelper.performFocusTick(context, latestHaptics)
                            UiSoundEngine.play(UiSoundEffect.FOCUS_TICK, latestSounds)
                        }
                        GridNavEvent.MOVE_RIGHT -> if (cols == 2 && cur % 2 == 0 && cur + 1 < played.size) {
                            val next = cur + 1
                            playedFocusIdx = next
                            onPlayedGameFocused(played[next])
                            HapticHelper.performFocusTick(context, latestHaptics)
                            UiSoundEngine.play(UiSoundEffect.FOCUS_TICK, latestSounds)
                        }
                        GridNavEvent.MOVE_UP -> {
                            if (cur - cols >= 0) {
                                val next = cur - cols
                                playedFocusIdx = next
                                onPlayedGameFocused(played[next])
                                HapticHelper.performFocusTick(context, latestHaptics)
                                UiSoundEngine.play(UiSoundEffect.FOCUS_TICK, latestSounds)
                                val lazyRowIdx = latestPlayedStart + (next / cols)
                                scope.launch { runCatching { listState.animateScrollToItem(lazyRowIdx) } }
                            } else if (unlocks.isNotEmpty()) {
                                focusZone = 0
                                HapticHelper.performFocusTick(context, latestHaptics)
                                UiSoundEngine.play(UiSoundEffect.FOCUS_TICK, latestSounds)
                                scope.launch { runCatching { listState.animateScrollToItem(0) } }
                            }
                        }
                        GridNavEvent.MOVE_DOWN -> {
                            val next = (cur + cols).coerceAtMost(played.lastIndex)
                            if (next != cur) {
                                playedFocusIdx = next
                                onPlayedGameFocused(played[next])
                                HapticHelper.performFocusTick(context, latestHaptics)
                                UiSoundEngine.play(UiSoundEffect.FOCUS_TICK, latestSounds)
                                val lazyRowIdx = latestPlayedStart + (next / cols)
                                scope.launch { runCatching { listState.animateScrollToItem(lazyRowIdx) } }
                            }
                        }
                        GridNavEvent.PAGE_UP -> {
                            val next = (cur - cols * 3).coerceAtLeast(0)
                            playedFocusIdx = next
                            onPlayedGameFocused(played[next])
                            scope.launch { runCatching { listState.animateScrollToItem(latestPlayedStart + (next / cols)) } }
                        }
                        GridNavEvent.PAGE_DOWN -> {
                            val next = (cur + cols * 3).coerceAtMost(played.lastIndex)
                            playedFocusIdx = next
                            onPlayedGameFocused(played[next])
                            scope.launch { runCatching { listState.animateScrollToItem(latestPlayedStart + (next / cols)) } }
                        }
                        GridNavEvent.CONFIRM -> {
                            onPlayedGameFocused(played[cur])
                        }
                    }
                }
            }
        }
    }

    LazyColumn(
        state = listState,
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = adaptiveLayout.screenHorizontalPadding)
            .testTag("ra_dashboard_list"),
        contentPadding = PaddingValues(top = 10.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            val headerShape = RoundedCornerShape(14.dp)
            Surface(
                shape = headerShape,
                color = Color.Transparent,
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.09f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(headerShape)
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                KoreConsoleTokens.GlassTop.copy(alpha = 0.80f),
                                KoreConsoleTokens.GlassBottom.copy(alpha = 0.88f)
                            )
                        )
                    )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.ra_header),
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        KoreCompactSearchToggleButton(
                            isExpanded = isSearchExpanded,
                            hasActiveQuery = searchQuery.isNotBlank(),
                            onToggle = {
                                val next = !(isSearchExpanded || searchQuery.isNotBlank())
                                isSearchExpanded = next
                                if (!next) {
                                    searchQuery = ""
                                    onSetTextEditing(false)
                                } else {
                                    onSetTextEditing(true)
                                }
                            },
                            testTag = "ra_search_toggle_button",
                            contentDescription = "Search RetroAchievements",
                            accentColor = osAccent
                        )
                        KoreConsolePill(
                            label = "Sync",
                            icon = Icons.Default.Refresh,
                            selected = true,
                            accentColor = osAccent,
                            onClick = onRefresh,
                            height = 32.dp,
                            modifier = Modifier.testTag("ra_refresh_button")
                        )
                        KoreConsolePill(
                            label = "Sign Out",
                            icon = Icons.AutoMirrored.Filled.Logout,
                            accentColor = AlertCrimson,
                            onClick = onSignOut,
                            height = 32.dp,
                            modifier = Modifier.testTag("ra_sign_out_button")
                        )
                    }
                }
            }
            KoreExpandableSearchField(
                isExpanded = isSearchExpanded,
                query = searchQuery,
                placeholder = "Search trophies & games…",
                onQueryChange = { searchQuery = it },
                onClose = {
                    isSearchExpanded = false
                    searchQuery = ""
                },
                focusRequester = searchFocusRequester,
                inputTestTag = "ra_search_input",
                accentColor = osAccent,
                onTextEditingChanged = onSetTextEditing
            )
        }

        if (errorMessage != null) {
            item {
                Surface(
                    color = AlertCrimson.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, AlertCrimson.copy(alpha = 0.6f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = errorMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = AlertCrimson,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }
        }

        if (isLoading && profile == null) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 48.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = osAccent)
                }
            }
        }

        profile?.let { user ->
            if (showHero) {
                item {
                    RaProfileHeroCard(user)
                }
            }

            if (filteredUnlocks.isNotEmpty()) {
                item {
                    Text(
                        text = stringResource(R.string.ra_recent_unlocks),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = TextPrimary
                    )
                }
                item {
                    LazyRow(
                        state = unlocksRowState,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        itemsIndexed(
                            filteredUnlocks,
                            key = { _, it -> "${it.achievementId}_${it.dateUnlocked}" }
                        ) { idx, unlock ->
                            RecentUnlockCard(
                                unlock = unlock,
                                isFocused = focusZone == 0 && idx == safeUnlockIdx
                            )
                        }
                    }
                }
            }

            if (filteredPlayedGames.isNotEmpty()) {
                item {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = stringResource(R.string.ra_recently_played),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = TextPrimary
                    )
                }
                if (adaptiveLayout.useTwoColumnRaGrid) {
                    val pairs = filteredPlayedGames.chunked(2)
                    itemsIndexed(
                        pairs,
                        key = { _, pair -> pair.joinToString("_") { it.gameId.toString() } }
                    ) { pairIdx, pair ->
                        val leftIdx = pairIdx * 2
                        val rightIdx = leftIdx + 1
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            PlayedGameCompletionCard(
                                item = pair[0],
                                compactDualRow = isDualCompanionVisible,
                                isHighlighted = focusZone == 1 && leftIdx == safePlayedIdx,
                                hapticsEnabled = hapticsEnabled,
                                onSelect = {
                                    focusZone = 1
                                    playedFocusIdx = leftIdx
                                    onPlayedGameFocused(pair[0])
                                },
                                modifier = Modifier.weight(1f)
                            )
                            if (pair.size > 1) {
                                PlayedGameCompletionCard(
                                    item = pair[1],
                                    compactDualRow = isDualCompanionVisible,
                                    isHighlighted = focusZone == 1 && rightIdx == safePlayedIdx,
                                    hapticsEnabled = hapticsEnabled,
                                    onSelect = {
                                        focusZone = 1
                                        playedFocusIdx = rightIdx
                                        onPlayedGameFocused(pair[1])
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                            } else {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                } else {
                    itemsIndexed(filteredPlayedGames, key = { _, it -> it.gameId }) { idx, gameProgress ->
                        PlayedGameCompletionCard(
                            item = gameProgress,
                            compactDualRow = isDualCompanionVisible,
                            isHighlighted = focusZone == 1 && idx == safePlayedIdx,
                            hapticsEnabled = hapticsEnabled,
                            onSelect = {
                                focusZone = 1
                                playedFocusIdx = idx
                                onPlayedGameFocused(gameProgress)
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RaProfileHeroCard(profile: RaUserProfile) {
    val shape = RoundedCornerShape(16.dp)
    Surface(
        shape = shape,
        color = Color.Transparent,
        border = BorderStroke(1.dp, HardcoreGold.copy(alpha = 0.45f)),
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    listOf(
                        HardcoreGold.copy(alpha = 0.12f),
                        KoreConsoleTokens.GlassTop.copy(alpha = 0.86f),
                        KoreConsoleTokens.GlassBottom.copy(alpha = 0.94f)
                    )
                )
            )
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                val raCtx = LocalContext.current
                val avatarRequest = remember(profile.avatarUrl) {
                    ImageRequest.Builder(raCtx)
                        .data(profile.avatarUrl)
                        .size(128, 128)
                        .crossfade(120)
                        .build()
                }
                AsyncImage(
                    model = avatarRequest,
                    contentDescription = profile.username,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(62.dp)
                        .clip(CircleShape)
                        .background(KoreConsoleTokens.GlassBottom)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = profile.username,
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        profile.rank?.let { rank ->
                            Surface(
                                color = HardcoreGoldContainer,
                                shape = RoundedCornerShape(6.dp),
                                border = BorderStroke(1.dp, HardcoreGold)
                            ) {
                                Text(
                                    text = "RANK #$rank",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = HardcoreGold,
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }
                    if (profile.motto.isNotBlank()) {
                        Text(
                            text = "\"${profile.motto}\"",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                StatTile(
                    label = stringResource(R.string.ra_hardcore_points),
                    value = "${profile.hardcorePoints}",
                    subValue = "True Ratio ${profile.trueRatioPoints}",
                    accentColor = HardcoreGold,
                    modifier = Modifier.weight(1f)
                )
                StatTile(
                    label = stringResource(R.string.ra_softcore_points),
                    value = "${profile.softcorePoints}",
                    subValue = "${profile.playedGames.size} Tracked Titles",
                    accentColor = SoftcoreSky,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun StatTile(
    label: String,
    value: String,
    subValue: String,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = KoreConsoleTokens.GlassBottom.copy(alpha = 0.78f),
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.38f))
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                text = label.uppercase(),
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = accentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                color = TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subValue,
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun RecentUnlockCard(
    unlock: RaRecentUnlock,
    isFocused: Boolean = false
) {
    val accent = if (unlock.isHardcore) HardcoreGold else SoftcoreSky
    val osAccent = LocalKoreOsTheme.current.accent
    val shape = RoundedCornerShape(14.dp)

    Box(
        modifier = Modifier
            .width(252.dp)
            .koreConsoleFocusHalo(
                focused = isFocused,
                shape = shape,
                accentColor = osAccent,
                borderWidth = 2.dp,
                focusedScale = 1.022f,
                restingBorderColor = accent.copy(alpha = 0.48f),
                enableShimmer = false
            )
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    listOf(
                        KoreConsoleTokens.GlassTop.copy(alpha = 0.84f),
                        KoreConsoleTokens.GlassBottom.copy(alpha = 0.92f)
                    )
                )
            )
            .padding(12.dp)
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val badgeCtx = LocalContext.current
            val badgeRequest = remember(unlock.badgeUrl) {
                ImageRequest.Builder(badgeCtx)
                    .data(unlock.badgeUrl)
                    .size(128, 128)
                    .crossfade(120)
                    .build()
            }
            AsyncImage(
                model = badgeRequest,
                contentDescription = unlock.title,
                modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(8.dp))
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (unlock.isHardcore) "HARDCORE • ${unlock.points}P" else "SOFTCORE • ${unlock.points}P",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = accent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = unlock.title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = TextPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${unlock.gameTitle} (${unlock.consoleName})",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun PlayedGameCompletionCard(
    item: RaPlayedGameProgress,
    compactDualRow: Boolean,
    isHighlighted: Boolean,
    hapticsEnabled: Boolean,
    onSelect: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val osAccent = LocalKoreOsTheme.current.accent
    var isFocused by remember { mutableStateOf(false) }
    val active = isFocused || isHighlighted
    val cardShape = RoundedCornerShape(14.dp)

    val hcFrac = if (item.numPossible > 0) {
        (item.unlockedHardcore.toFloat() / item.numPossible.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }
    val scFrac = if (item.numPossible > 0) {
        (item.unlockedSoftcore.toFloat() / item.numPossible.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }
    val bestPct = (maxOf(hcFrac, scFrac) * 100f).toInt().coerceIn(0, 100)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .koreConsoleFocusHalo(
                focused = active,
                shape = cardShape,
                accentColor = osAccent,
                borderWidth = 2.2.dp,
                focusedScale = 1.018f,
                restingBorderColor = Color.White.copy(alpha = 0.10f)
            )
            .clip(cardShape)
            .background(
                Brush.verticalGradient(
                    listOf(
                        KoreConsoleTokens.GlassTop.copy(alpha = if (active) 0.90f else 0.80f),
                        KoreConsoleTokens.GlassBottom.copy(alpha = 0.92f)
                    )
                )
            )
            .onFocusChanged { state ->
                isFocused = state.isFocused
                if (state.isFocused) {
                    HapticHelper.performFocusTick(context, hapticsEnabled)
                    onSelect()
                }
            }
            .focusable()
            .clickable { onSelect() }
            .padding(12.dp)
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val iconRequest = remember(item.iconUrl) {
                ImageRequest.Builder(context)
                    .data(item.iconUrl)
                    .size(128, 128)
                    .crossfade(120)
                    .build()
            }
            AsyncImage(
                model = iconRequest,
                contentDescription = item.title,
                modifier = Modifier
                    .size(if (compactDualRow) 44.dp else 52.dp)
                    .clip(RoundedCornerShape(10.dp))
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(if (compactDualRow) 2.dp else 5.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = item.title,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = TextPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    if (compactDualRow) {
                        val pillColor = when {
                            item.numPossible > 0 && item.unlockedHardcore >= item.numPossible -> HardcoreGold
                            bestPct > 0 -> CloudEmerald
                            else -> TextSecondary
                        }
                        Surface(
                            color = pillColor.copy(alpha = 0.16f),
                            shape = CircleShape,
                            border = BorderStroke(1.dp, pillColor.copy(alpha = 0.5f))
                        ) {
                            Text(
                                text = "$bestPct%",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = pillColor,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    } else {
                        Text(
                            text = item.consoleName,
                            style = MaterialTheme.typography.labelSmall,
                            color = osAccent,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                if (compactDualRow) {
                    Text(
                        text = item.consoleName,
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                } else {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "HC ${item.unlockedHardcore}/${item.numPossible}",
                            style = MaterialTheme.typography.labelSmall,
                            color = HardcoreGold,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.widthIn(min = 78.dp)
                        )
                        KoreConsoleProgressBar(
                            progress = hcFrac,
                            accentColor = HardcoreGold,
                            height = 6.dp,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "SC ${item.unlockedSoftcore}/${item.numPossible}",
                            style = MaterialTheme.typography.labelSmall,
                            color = SoftcoreSky,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.widthIn(min = 78.dp)
                        )
                        KoreConsoleProgressBar(
                            progress = scFrac,
                            accentColor = SoftcoreSky,
                            height = 6.dp,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}
