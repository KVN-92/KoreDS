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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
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
import androidx.compose.ui.focus.FocusRequester
import com.example.ui.adaptive.KoreAdaptiveLayout
import com.example.ui.components.IllustratedServiceLoginCard
import com.example.ui.components.KoreCompactSearchToggleButton
import com.example.ui.components.KoreExpandableSearchField
import com.example.ui.components.ServiceLoginFieldSpec
import com.example.ui.theme.CloudEmerald
import com.example.ui.theme.HardcoreGold
import com.example.ui.theme.HardcoreGoldContainer
import com.example.ui.theme.SoftcoreSky
import com.example.util.HapticHelper
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow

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

    var searchQuery by rememberSaveable { mutableStateOf("") }
    var isSearchExpanded by remember { mutableStateOf(false) }
    val searchFocusRequester = remember { FocusRequester() }

    LaunchedEffect(focusSearchRequestTick) {
        if (focusSearchRequestTick > 0) {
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

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = adaptiveLayout.screenHorizontalPadding)
            .testTag("ra_dashboard_list"),
        contentPadding = PaddingValues(top = 12.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.ra_header),
                    style = MaterialTheme.typography.headlineMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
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
                        accentColor = HardcoreGold
                    )
                    FilledTonalButton(
                        onClick = onRefresh,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("ra_refresh_button")
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Sync", maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = onSignOut,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("ra_sign_out_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(17.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Sign Out", maxLines = 1)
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
                accentColor = HardcoreGold,
                onTextEditingChanged = onSetTextEditing
            )
        }

        if (errorMessage != null) {
            item {
                Surface(
                    color = MaterialTheme.colorScheme.error.copy(alpha = 0.14f),
                    shape = MaterialTheme.shapes.small,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = errorMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(12.dp)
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
                    CircularProgressIndicator()
                }
            }
        }

        profile?.let { user ->
            if (!isDualCompanionVisible && normalizedQuery.isEmpty()) {
                item {
                    RaProfileHeroCard(user)
                }
            }

            if (filteredUnlocks.isNotEmpty()) {
                item {
                    Text(
                        text = stringResource(R.string.ra_recent_unlocks),
                        style = MaterialTheme.typography.titleLarge
                    )
                }
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(filteredUnlocks, key = { "${it.achievementId}_${it.dateUnlocked}" }) { unlock ->
                            RecentUnlockCard(unlock)
                        }
                    }
                }
            }

            if (filteredPlayedGames.isNotEmpty()) {
                item {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = stringResource(R.string.ra_recently_played),
                        style = MaterialTheme.typography.titleLarge
                    )
                }
                if (adaptiveLayout.useTwoColumnRaGrid) {
                    val pairs = filteredPlayedGames.chunked(2)
                    items(pairs, key = { pair -> pair.joinToString("_") { it.gameId.toString() } }) { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            PlayedGameCompletionCard(
                                item = pair[0],
                                compactDualRow = isDualCompanionVisible,
                                isHighlighted = highlightedGameId == pair[0].gameId,
                                hapticsEnabled = hapticsEnabled,
                                onSelect = { onPlayedGameFocused(pair[0]) },
                                modifier = Modifier.weight(1f)
                            )
                            if (pair.size > 1) {
                                PlayedGameCompletionCard(
                                    item = pair[1],
                                    compactDualRow = isDualCompanionVisible,
                                    isHighlighted = highlightedGameId == pair[1].gameId,
                                    hapticsEnabled = hapticsEnabled,
                                    onSelect = { onPlayedGameFocused(pair[1]) },
                                    modifier = Modifier.weight(1f)
                                )
                            } else {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                } else {
                    items(filteredPlayedGames, key = { it.gameId }) { gameProgress ->
                        PlayedGameCompletionCard(
                            item = gameProgress,
                            compactDualRow = isDualCompanionVisible,
                            isHighlighted = highlightedGameId == gameProgress.gameId,
                            hapticsEnabled = hapticsEnabled,
                            onSelect = { onPlayedGameFocused(gameProgress) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RaProfileHeroCard(profile: RaUserProfile) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, HardcoreGold.copy(alpha = 0.5f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                AsyncImage(
                    model = profile.avatarUrl,
                    contentDescription = profile.username,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surface)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = profile.username,
                            style = MaterialTheme.typography.headlineMedium,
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
                                    style = MaterialTheme.typography.labelSmall,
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
                            color = MaterialTheme.colorScheme.onSurfaceVariant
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
    accentColor: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.4f))
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                text = label.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = accentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subValue,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun RecentUnlockCard(unlock: RaRecentUnlock) {
    val accent = if (unlock.isHardcore) HardcoreGold else SoftcoreSky

    Surface(
        modifier = Modifier.width(250.dp),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.55f))
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AsyncImage(
                model = unlock.badgeUrl,
                contentDescription = unlock.title,
                modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(8.dp))
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (unlock.isHardcore) "HARDCORE • ${unlock.points}P" else "SOFTCORE • ${unlock.points}P",
                    style = MaterialTheme.typography.labelSmall,
                    color = accent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = unlock.title,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${unlock.gameTitle} (${unlock.consoleName})",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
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
    var isFocused by remember { mutableStateOf(false) }
    val active = isFocused || (compactDualRow && isHighlighted)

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

    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(
            width = if (active) 2.dp else 1.dp,
            color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
        ),
        modifier = modifier
            .fillMaxWidth()
            .onFocusChanged { state ->
                isFocused = state.isFocused
                if (state.isFocused) {
                    HapticHelper.performFocusTick(context, hapticsEnabled)
                    onSelect()
                }
            }
            .focusable()
            .clickable { onSelect() }
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AsyncImage(
                model = item.iconUrl,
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
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    if (compactDualRow) {
                        val pillColor = when {
                            item.numPossible > 0 && item.unlockedHardcore >= item.numPossible -> HardcoreGold
                            bestPct > 0 -> CloudEmerald
                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                        }
                        Surface(
                            color = pillColor.copy(alpha = 0.16f),
                            shape = CircleShape,
                            border = BorderStroke(1.dp, pillColor.copy(alpha = 0.5f))
                        ) {
                            Text(
                                text = "$bestPct%",
                                style = MaterialTheme.typography.labelSmall,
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
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                if (compactDualRow) {
                    Text(
                        text = item.consoleName,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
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
                        LinearProgressIndicator(
                            progress = { hcFrac },
                            color = HardcoreGold,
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
                        LinearProgressIndicator(
                            progress = { scFrac },
                            color = SoftcoreSky,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}
