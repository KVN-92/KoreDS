package com.example.feature.gamecompanion

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.material.icons.filled.AutoAwesome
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
 * Categorized Deep Game Companion Studio inside Settings -> Game Companion.
 * Organized with top Widget Switcher Chips:
 * Studio | Home | Speedrun | Trophies | Notes | Apps | Guides | Vitals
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
    onSelectStudioGame: (String) -> Unit,
    onToggleWidget: (gameId: String, GameCompanionWidget) -> Unit,
    onMoveWidget: (gameId: String, fromIndex: Int, toIndex: Int) -> Unit,
    onCopyLayout: (sourceGameId: String, targetGameId: String, sourceTitle: String) -> Unit,
    onResetGameToHomeOnly: (gameId: String) -> Unit,
    onOpenLivePreview: (GameEntity) -> Unit,
    onUpdateGlobalTweaks: ((CompanionTweaksConfig) -> CompanionTweaksConfig) -> Unit,
    onApplyPlaystylePreset: (CompanionPlaystylePreset) -> Unit,
    onResetTweaksCategory: (CompanionSettingsCategory) -> Unit,
    onUpdateShortcutsConfig: ((SpeedrunShortcutsConfig) -> SpeedrunShortcutsConfig) -> Unit,
    onStartShortcutCapture: (SpeedrunShortcutAction) -> Unit,
    onCancelShortcutCapture: () -> Unit,
    onFeedCapturedToken: (SpeedrunInputToken) -> Unit,
    onCommitCapturedShortcut: () -> Unit,
    onSaveConflictingShortcutAnyway: () -> Unit,
    onDismissShortcutConflict: () -> Unit,
    onClearShortcutBinding: (SpeedrunShortcutAction) -> Unit,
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

    var activeCategory by remember { mutableStateOf(CompanionSettingsCategory.STUDIO) }
    var showGamePickerDialog by remember { mutableStateOf(false) }
    var showCopyFromDialog by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("settings_game_companion_studio"),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        val navigator = com.example.feature.settings.LocalSettingsNavigator.current

        // Top Widget Switcher Chips: Studio | Home | Speedrun | Trophies | Notes | Apps | Guides | Vitals
        com.example.feature.settings.SettingsRowContainer(rowId = "companion_widget_category") { isFocused, subIdx, _ ->
            val cats = CompanionSettingsCategory.entries
            androidx.compose.runtime.SideEffect {
                cats.forEachIndexed { idx, cat ->
                    navigator?.registerAction("companion_widget_category", idx) {
                        activeCategory = cat
                    }
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .testTag("companion_settings_category_chips"),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                cats.forEachIndexed { idx, cat ->
                    val selected = cat == activeCategory
                    val isSubFocused = isFocused && subIdx == idx
                    FilterChip(
                        selected = selected,
                        onClick = { activeCategory = cat },
                        label = {
                            Text(
                                text = cat.shortLabel,
                                fontWeight = if (selected || isSubFocused) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 1
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = KoreCyan.copy(alpha = 0.22f),
                            selectedLabelColor = KoreCyan
                        ),
                        border = if (isSubFocused) BorderStroke(2.dp, KoreCyan) else null,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("companion_settings_chip_${cat.id}")
                    )
                }
            }
        }

        if (inlineFeedback != null) {
            Text(
                text = inlineFeedback.message,
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                color = if (inlineFeedback.isError) Color(0xFFFF4D6D) else CloudEmerald,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
        }

        if (activeCategory == CompanionSettingsCategory.STUDIO) {
            // 1. Activation & Overlay Status (borderless Settings style — full permission management lives in Permissions Hub)
            SettingsCard(
                title = "In-Game Companion Activation",
                icon = { Icon(Icons.Default.DashboardCustomize, contentDescription = null, tint = ScrapeLavender) }
            ) {
                com.example.feature.settings.SettingsRowContainer(rowId = "companion_overlay_setup") { isFocused, subIdx, _ ->
                    androidx.compose.runtime.SideEffect {
                        navigator?.registerAction("companion_overlay_setup", 0) {
                            val next = !settings.persistentSecondaryOverlay
                            if (next && !permissionState.canDrawOverlays) {
                                runCatching {
                                    context.startActivity(
                                        permissionsManager.createOverlayPermissionIntent()
                                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                    )
                                }
                            }
                            onSetPersistentOverlay(next)
                        }
                        navigator?.registerAction("companion_overlay_setup", 1) {
                            if (!permissionState.canDrawOverlays) {
                                runCatching {
                                    context.startActivity(
                                        permissionsManager.createOverlayPermissionIntent()
                                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                    )
                                }
                            }
                        }
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
                                    text = "Shows your full-screen Companion automatically on Screen 2 when launching single-screen emulators. Native dual-screen systems (DS/3DS/Wii U) release Screen 2 automatically.",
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
                                colors = SwitchDefaults.colors(checkedThumbColor = ObsidianDeck, checkedTrackColor = KoreCyan),
                                modifier = Modifier.testTag("companion_studio_overlay_switch")
                            )
                        }

                        if (!permissionState.canDrawOverlays) {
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
                                        imageVector = Icons.Default.Security,
                                        contentDescription = null,
                                        tint = HardcoreGold,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = "Needs Display Over Other Apps (also managed in General → Permissions).",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = HardcoreGold
                                    )
                                }
                                Button(
                                    onClick = {
                                        runCatching {
                                            context.startActivity(
                                                permissionsManager.createOverlayPermissionIntent()
                                                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                            )
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = HardcoreGold, contentColor = ObsidianDeck),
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

            // 2. One-Tap Playstyle Presets
            SettingsCard(
                title = "One-Tap Playstyle Presets",
                icon = { Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = HardcoreGold) }
            ) {
                com.example.feature.settings.SettingsRowContainer(rowId = "companion_playstyle_presets") { isFocused, subIdx, _ ->
                    val presets = CompanionPlaystylePreset.entries
                    androidx.compose.runtime.SideEffect {
                        presets.forEachIndexed { idx, preset ->
                            navigator?.registerAction("companion_playstyle_presets", idx) {
                                onApplyPlaystylePreset(preset)
                            }
                        }
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Instantly configure visual style, timer layout, trophy refresh, notes, and vitals across all widgets:",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                        presets.chunked(2).forEachIndexed { rowIdx, pair ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                pair.forEachIndexed { colIdx, preset ->
                                    val flatIdx = rowIdx * 2 + colIdx
                                    val isSubFocused = isFocused && subIdx == flatIdx
                                    Surface(
                                        onClick = { onApplyPlaystylePreset(preset) },
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (isSubFocused) KoreCyan.copy(alpha = 0.16f) else SlateElevated,
                                        border = BorderStroke(
                                            width = if (isSubFocused) 2.dp else 1.dp,
                                            color = if (isSubFocused) KoreCyan else HairlineBorder
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 72.dp)
                                            .testTag("companion_preset_${preset.id.lowercase()}")
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(10.dp),
                                            verticalArrangement = Arrangement.spacedBy(3.dp)
                                        ) {
                                            Text(
                                                text = preset.label,
                                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                                color = KoreCyan
                                            )
                                            Text(
                                                text = preset.subtitle,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = TextSecondary,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                OutlinedButton(
                    onClick = { onResetTweaksCategory(CompanionSettingsCategory.STUDIO) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("companion_reset_all_tweaks_button")
                ) {
                    Icon(Icons.Default.RestartAlt, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Reset All Companion Tweaks to Defaults", color = TextSecondary)
                }
            }

            // 3. Per-Game Layout Editor & Live Interactive Preview
            SettingsCard(
                title = "Per-Game Tab Layout & Live Preview",
                icon = { Icon(Icons.Default.SportsEsports, contentDescription = null, tint = KoreCyan) }
            ) {
                if (selectedGame == null) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = SlateCard,
                        border = BorderStroke(1.dp, HairlineBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Scan your ROM folders or pin an Android game to customize per-game Companion tabs and launch Live Interactive Preview.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                } else {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = SlateElevated,
                        border = BorderStroke(1.dp, KoreCyan.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("EDITING GAME", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = KoreCyan)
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

                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = { onOpenLivePreview(selectedGame) },
                                    colors = ButtonDefaults.buttonColors(containerColor = KoreCyan, contentColor = ObsidianDeck),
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
                                        Icon(Icons.Default.RestartAlt, contentDescription = "Reset game to Home only", tint = TextSecondary)
                                    }
                                }
                            }
                        }
                    }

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
                                Icon(companionWidgetIcon(widget), contentDescription = widget.label, tint = KoreCyan, modifier = Modifier.size(20.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${idx + 1}. ${widget.label}", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = TextPrimary)
                                    Text(widget.subtitle, style = MaterialTheme.typography.bodySmall, color = TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                IconButton(onClick = { onMoveWidget(selectedGame.id, idx, idx - 1) }, enabled = idx > 0) {
                                    Icon(Icons.Default.ArrowUpward, contentDescription = "Move up", tint = if (idx > 0) TextPrimary else TextMuted.copy(alpha = 0.35f), modifier = Modifier.size(18.dp))
                                }
                                IconButton(onClick = { onMoveWidget(selectedGame.id, idx, idx + 1) }, enabled = idx < activeWidgets.lastIndex) {
                                    Icon(Icons.Default.ArrowDownward, contentDescription = "Move down", tint = if (idx < activeWidgets.lastIndex) TextPrimary else TextMuted.copy(alpha = 0.35f), modifier = Modifier.size(18.dp))
                                }
                                Switch(
                                    checked = true,
                                    onCheckedChange = { onToggleWidget(selectedGame.id, widget) },
                                    colors = SwitchDefaults.colors(checkedThumbColor = ObsidianDeck, checkedTrackColor = KoreCyan),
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
                                Icon(companionWidgetIcon(widget), contentDescription = widget.label, tint = if (atMax) TextMuted else TextSecondary, modifier = Modifier.size(20.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(widget.label, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Medium), color = if (atMax) TextMuted else TextPrimary)
                                    Text(widget.subtitle, style = MaterialTheme.typography.bodySmall, color = TextMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                Switch(
                                    checked = false,
                                    enabled = !atMax,
                                    onCheckedChange = { onToggleWidget(selectedGame.id, widget) },
                                    colors = SwitchDefaults.colors(checkedThumbColor = ObsidianDeck, checkedTrackColor = KoreCyan),
                                    modifier = Modifier.testTag("studio_toggle_${widget.id.lowercase()}")
                                )
                            }
                        }
                    }
                }
            }
        } else {
            // Dedicated Deep Widget Tweaks Category Card
            SettingsCard(
                title = "${activeCategory.label} Settings",
                icon = { Icon(Icons.Default.Tune, contentDescription = activeCategory.label, tint = KoreCyan) }
            ) {
                Text(
                    text = "These defaults apply globally across all games. You can also tap the Tweaks icon inside any live widget to override settings for a single game.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
                CompanionWidgetTweaksPanel(
                    category = activeCategory,
                    tweaks = companionState.globalTweaks,
                    accentColor = KoreCyan,
                    onUpdateTweaks = onUpdateGlobalTweaks,
                    onResetCategory = onResetTweaksCategory
                )
            }

            // Inside Speedrun category: embed the exclusive Split Shortcuts & External Keyboard customizer!
            if (activeCategory == CompanionSettingsCategory.SPEEDRUN) {
                SpeedrunShortcutsSettingsCard(
                    shortcutsConfig = companionState.shortcutsConfig,
                    captureState = companionState.shortcutCapture,
                    onUpdateConfig = onUpdateShortcutsConfig,
                    onStartCapture = onStartShortcutCapture,
                    onCancelCapture = onCancelShortcutCapture,
                    onFeedManualToken = onFeedCapturedToken,
                    onCommitCapture = onCommitCapturedShortcut,
                    onSaveConflictAnyway = onSaveConflictingShortcutAnyway,
                    onDismissConflict = onDismissShortcutConflict,
                    onClearBinding = onClearShortcutBinding
                )
            }
        }
    }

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
            Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
                                Text(game.displayTitle, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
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
