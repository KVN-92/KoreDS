package com.example.feature.gamecompanion

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DashboardCustomize
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.di.InlineCardFeedback
import com.example.data.local.GameEntity
import com.example.data.local.UserSettings
import com.example.feature.settings.SettingsCard
import com.example.model.ConsoleCatalog
import com.example.system.SystemPermissionState
import com.example.system.SystemPermissionsManager
import com.example.ui.components.KoreAlertDialog
import com.example.ui.theme.CloudEmerald
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.HardcoreGold
import com.example.ui.theme.KoreCyan
import com.example.ui.theme.ObsidianDeck
import com.example.ui.theme.ScrapeLavender
import com.example.ui.theme.SlateCard
import com.example.ui.theme.SlateElevated
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

/**
 * Dedicated Game Companion Studio inside Settings -> Game Companion.
 * Full-width layout featuring:
 * - Persistent Companion Overlay & one-tap Android Overlay Permission setup
 * - Global Companion defaults (60s RA Auto-Refresh, Walkthrough Search Engine, Speedrun Centiseconds & Haptics)
 * - Per-Game Layout Editor (pick any game, toggle/reorder up to 4 custom tabs, Copy Layout from Another Game, Live Interactive Preview)
 */
@Composable
fun GameCompanionSettingsCard(
    settings: UserSettings,
    permissionState: SystemPermissionState,
    permissionsManager: SystemPermissionsManager,
    allGames: List<GameEntity>,
    companionState: GameCompanionUiState,
    inlineFeedback: InlineCardFeedback?,
    onSetPersistentOverlay: (Boolean) -> Unit,
    onSetRaAutoRefresh: (Boolean) -> Unit,
    onSetWalkthroughEngine: (String) -> Unit,
    onSetSpeedrunCentiseconds: (Boolean) -> Unit,
    onSetSpeedrunHaptics: (Boolean) -> Unit,
    onSelectStudioGame: (String) -> Unit,
    onToggleWidget: (gameId: String, GameCompanionWidget) -> Unit,
    onMoveWidget: (gameId: String, fromIndex: Int, toIndex: Int) -> Unit,
    onCopyLayout: (sourceGameId: String, targetGameId: String, sourceTitle: String) -> Unit,
    onResetGameToHomeOnly: (gameId: String) -> Unit,
    onOpenLivePreview: (GameEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val sortedGames = remember(allGames) {
        allGames.filter { !it.isHidden }
            .sortedWith(compareByDescending<GameEntity> { it.lastPlayedAt ?: 0L }.thenBy { it.displayTitle.lowercase() })
    }
    val selectedGame = remember(companionState.studioSelectedGameId, sortedGames) {
        sortedGames.firstOrNull { it.id == companionState.studioSelectedGameId } ?: sortedGames.firstOrNull()
    }
    val selectedProfile = remember(selectedGame?.id, companionState.profilesByGameId) {
        companionState.profileFor(selectedGame?.id)
    }

    var showGamePickerDialog by remember { mutableStateOf(false) }
    var showCopyFromDialog by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("settings_game_companion_studio"),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // Section 1: Persistent Overlay & One-Tap Permission Setup
        SettingsCard(
            title = "In-Game Companion Activation",
            icon = {
                Icon(
                    imageVector = Icons.Default.DashboardCustomize,
                    contentDescription = "In-Game Companion Activation",
                    tint = ScrapeLavender
                )
            }
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = SlateCard,
                border = BorderStroke(
                    1.dp,
                    if (permissionState.canDrawOverlays) CloudEmerald.copy(alpha = 0.4f) else HardcoreGold.copy(alpha = 0.55f)
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Auto-Enable Persistent 2nd-Screen Companion",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = TextPrimary
                            )
                            Text(
                                text = "Automatically shows your per-game full-screen Companion when launching single-screen emulators or games. Native dual-screen systems (DS/3DS/Wii U) still release Screen 2 automatically.",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Switch(
                            checked = settings.persistentSecondaryOverlay,
                            onCheckedChange = { enable ->
                                if (enable && !permissionState.canDrawOverlays) {
                                    runCatching {
                                        context.startActivity(
                                            permissionsManager.createOverlayPermissionIntent()
                                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                        )
                                    }
                                }
                                onSetPersistentOverlay(enable)
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = ObsidianDeck,
                                checkedTrackColor = KoreCyan
                            ),
                            modifier = Modifier.testTag("companion_studio_overlay_switch")
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = if (permissionState.canDrawOverlays) Icons.Default.CheckCircle else Icons.Default.Security,
                                contentDescription = null,
                                tint = if (permissionState.canDrawOverlays) CloudEmerald else HardcoreGold,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = if (permissionState.canDrawOverlays) {
                                    "Display Over Other Apps permission granted ✓"
                                } else {
                                    "One-tap setup needed: grant Display Over Other Apps so Screen 2 stays alive mid-game."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = if (permissionState.canDrawOverlays) CloudEmerald else HardcoreGold
                            )
                        }

                        if (!permissionState.canDrawOverlays) {
                            Button(
                                onClick = {
                                    runCatching {
                                        context.startActivity(
                                            permissionsManager.createOverlayPermissionIntent()
                                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                        )
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = HardcoreGold,
                                    contentColor = ObsidianDeck
                                ),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("companion_studio_grant_overlay_button")
                            ) {
                                Text("Grant Permission", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }

        // Section 2: Per-Game Studio (Editor, Copy Layout, Live Interactive Preview)
        SettingsCard(
            title = "Per-Game Companion Studio",
            icon = {
                Icon(
                    imageVector = Icons.Default.SportsEsports,
                    contentDescription = "Per-Game Companion Studio",
                    tint = KoreCyan
                )
            }
        ) {
            if (inlineFeedback != null) {
                Text(
                    text = inlineFeedback.message,
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                    color = if (inlineFeedback.isError) Color(0xFFFF4D6D) else CloudEmerald,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
            }

            if (selectedGame == null) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = SlateCard,
                    border = BorderStroke(1.dp, HairlineBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Scan your ROM folders or pin an Android game to start customizing per-game Companion layouts and running Live Interactive Preview.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            } else {
                // Selected game header + Switch Game + Copy Layout + Live Preview buttons
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = SlateElevated,
                    border = BorderStroke(1.dp, KoreCyan.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "EDITING GAME",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = KoreCyan
                                )
                                Text(
                                    text = selectedGame.displayTitle,
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                val consoleLabel = ConsoleCatalog.getBySlug(selectedGame.consoleSlug)?.shortBadge
                                    ?: selectedGame.consoleSlug.uppercase()
                                Text(
                                    text = "$consoleLabel • Home + ${selectedProfile.enabledWidgets.size} / $MAX_CUSTOM_COMPANION_TABS custom tabs",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                            }

                            OutlinedButton(
                                onClick = { showGamePickerDialog = true },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("companion_studio_pick_game_button")
                            ) {
                                Text("Switch Game")
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = { onOpenLivePreview(selectedGame) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = KoreCyan,
                                    contentColor = ObsidianDeck
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("companion_studio_live_preview_button")
                            ) {
                                Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Live Preview", fontWeight = FontWeight.Bold, maxLines = 1)
                            }

                            OutlinedButton(
                                onClick = { showCopyFromDialog = true },
                                enabled = sortedGames.size > 1,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("companion_studio_copy_layout_button")
                            ) {
                                Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Copy Layout", maxLines = 1)
                            }

                            if (selectedProfile.enabledWidgets.isNotEmpty()) {
                                IconButton(
                                    onClick = { onResetGameToHomeOnly(selectedGame.id) },
                                    modifier = Modifier.testTag("companion_studio_reset_home_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.RestartAlt,
                                        contentDescription = "Reset game to Home only",
                                        tint = TextSecondary
                                    )
                                }
                            }
                        }
                    }
                }

                // Inline per-game tab switches & Up/Down reorder rows
                Text(
                    text = "CUSTOM PAGES FOR THIS GAME (${selectedProfile.enabledWidgets.size} / $MAX_CUSTOM_COMPANION_TABS) — 2-FINGER SWIPE TO SWITCH",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = TextSecondary,
                    modifier = Modifier.padding(top = 4.dp, start = 4.dp)
                )

                val activeWidgets = selectedProfile.enabledWidgets
                val atMax = activeWidgets.size >= MAX_CUSTOM_COMPANION_TABS

                activeWidgets.forEachIndexed { idx, widget ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = SlateElevated,
                        border = BorderStroke(1.dp, KoreCyan.copy(alpha = 0.28f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = companionWidgetIcon(widget),
                                contentDescription = widget.label,
                                tint = KoreCyan,
                                modifier = Modifier.size(20.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${idx + 1}. ${widget.label}",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = TextPrimary
                                )
                                Text(
                                    text = widget.subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            IconButton(
                                onClick = { onMoveWidget(selectedGame.id, idx, idx - 1) },
                                enabled = idx > 0
                            ) {
                                Icon(
                                    Icons.Default.ArrowUpward,
                                    contentDescription = "Move ${widget.label} up",
                                    tint = if (idx > 0) TextPrimary else TextMuted.copy(alpha = 0.35f),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            IconButton(
                                onClick = { onMoveWidget(selectedGame.id, idx, idx + 1) },
                                enabled = idx < activeWidgets.lastIndex
                            ) {
                                Icon(
                                    Icons.Default.ArrowDownward,
                                    contentDescription = "Move ${widget.label} down",
                                    tint = if (idx < activeWidgets.lastIndex) TextPrimary else TextMuted.copy(alpha = 0.35f),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Switch(
                                checked = true,
                                onCheckedChange = { onToggleWidget(selectedGame.id, widget) },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = ObsidianDeck,
                                    checkedTrackColor = KoreCyan
                                ),
                                modifier = Modifier.testTag("studio_toggle_${widget.id.lowercase()}")
                            )
                        }
                    }
                }

                GameCompanionWidget.entries.filter { it !in activeWidgets }.forEach { widget ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = SlateCard,
                        border = BorderStroke(1.dp, HairlineBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = companionWidgetIcon(widget),
                                contentDescription = widget.label,
                                tint = if (atMax) TextMuted else TextSecondary,
                                modifier = Modifier.size(20.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = widget.label,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Medium),
                                    color = if (atMax) TextMuted else TextPrimary
                                )
                                Text(
                                    text = widget.subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Switch(
                                checked = false,
                                enabled = !atMax,
                                onCheckedChange = { onToggleWidget(selectedGame.id, widget) },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = ObsidianDeck,
                                    checkedTrackColor = KoreCyan
                                ),
                                modifier = Modifier.testTag("studio_toggle_${widget.id.lowercase()}")
                            )
                        }
                    }
                }
            }
        }

        // Section 3: Global Companion Defaults
        SettingsCard(
            title = "Companion Widget Defaults",
            icon = {
                Icon(
                    imageVector = Icons.Default.Tune,
                    contentDescription = "Companion Widget Defaults",
                    tint = ScrapeLavender
                )
            }
        ) {
            CompanionGlobalSwitchRow(
                title = "RetroAchievements 60s Auto-Refresh",
                subtitle = "Automatically poll RetroAchievements every 60 seconds while the Trophies page is active.",
                checked = settings.companionRaAutoRefresh,
                onCheckedChange = onSetRaAutoRefresh,
                testTag = "companion_default_ra_autorefresh_switch"
            )

            // Default Walkthrough Search Engine chips
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = SlateCard,
                border = BorderStroke(1.dp, HairlineBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Default Walkthrough Search Engine",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = TextPrimary
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val activeEngine = WalkthroughSearchEngine.fromId(settings.walkthroughSearchEngine)
                        WalkthroughSearchEngine.entries.forEach { engine ->
                            FilterChip(
                                selected = engine == activeEngine,
                                onClick = { onSetWalkthroughEngine(engine.id) },
                                label = { Text(engine.label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = KoreCyan.copy(alpha = 0.20f),
                                    selectedLabelColor = KoreCyan
                                ),
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                        }
                    }
                }
            }

            CompanionGlobalSwitchRow(
                title = "Speedrun Centisecond Precision (00:00.00)",
                subtitle = "Show hundredths of a second on the stopwatch and split deltas.",
                checked = settings.speedrunShowCentiseconds,
                onCheckedChange = onSetSpeedrunCentiseconds,
                testTag = "companion_default_speedrun_centis_switch"
            )

            CompanionGlobalSwitchRow(
                title = "Speedrun Split Haptic Pulse",
                subtitle = "Play a crisp vibration tick when tapping the Split button or starting a run.",
                checked = settings.speedrunSplitHaptics,
                onCheckedChange = onSetSpeedrunHaptics,
                testTag = "companion_default_speedrun_haptics_switch"
            )
        }
    }

    // Switch Game picker dialog
    if (showGamePickerDialog) {
        GamePickerDialog(
            title = "Select Game to Customize",
            games = sortedGames,
            profilesByGameId = companionState.profilesByGameId,
            onSelectGame = { game ->
                onSelectStudioGame(game.id)
                showGamePickerDialog = false
            },
            onDismiss = { showGamePickerDialog = false }
        )
    }

    // Copy Layout from Another Game dialog
    if (showCopyFromDialog && selectedGame != null) {
        val candidates = remember(sortedGames, selectedGame.id, companionState.profilesByGameId) {
            sortedGames.filter { it.id != selectedGame.id }
                .sortedByDescending { companionState.profileFor(it.id).enabledWidgets.size }
        }
        GamePickerDialog(
            title = "Copy Layout Into ${selectedGame.displayTitle}",
            games = candidates,
            profilesByGameId = companionState.profilesByGameId,
            onSelectGame = { source ->
                onCopyLayout(source.id, selectedGame.id, source.displayTitle)
                showCopyFromDialog = false
            },
            onDismiss = { showCopyFromDialog = false }
        )
    }
}

@Composable
private fun CompanionGlobalSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = SlateCard,
        border = BorderStroke(1.dp, HairlineBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = TextPrimary
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = ObsidianDeck,
                    checkedTrackColor = KoreCyan
                ),
                modifier = Modifier.testTag(testTag)
            )
        }
    }
}

@Composable
private fun GamePickerDialog(
    title: String,
    games: List<GameEntity>,
    profilesByGameId: Map<String, GameCompanionProfile>,
    onSelectGame: (GameEntity) -> Unit,
    onDismiss: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    val filtered = remember(games, query) {
        val q = query.trim().lowercase()
        if (q.isBlank()) games
        else games.filter { it.displayTitle.lowercase().contains(q) || it.consoleSlug.lowercase().contains(q) }
    }

    KoreAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Filter games...") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 260.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(filtered, key = { it.id }) { game ->
                        val prof = profilesByGameId[game.id]
                        val tabSummary = if (prof == null || prof.enabledWidgets.isEmpty()) {
                            "Home only"
                        } else {
                            "Home + ${prof.enabledWidgets.joinToString(", ") { it.shortLabel }}"
                        }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = SlateCard,
                            border = BorderStroke(1.dp, HairlineBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelectGame(game) }
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                                Text(
                                    text = game.displayTitle,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${game.consoleSlug.uppercase()} • $tabSummary",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (prof != null && prof.enabledWidgets.isNotEmpty()) KoreCyan else TextMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                Text("Close")
            }
        }
    )
}
