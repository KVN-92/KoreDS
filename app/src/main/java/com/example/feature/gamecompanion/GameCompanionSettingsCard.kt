package com.example.feature.gamecompanion

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DashboardCustomize
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.di.InlineCardFeedback
import com.example.data.local.GameEntity
import com.example.data.local.UserSettings
import com.example.feature.settings.LocalSettingsNavigator
import com.example.feature.settings.SettingsAccent
import com.example.feature.settings.SettingsActionButton
import com.example.feature.settings.SettingsActionButtonStyle
import com.example.feature.settings.SettingsCard
import com.example.feature.settings.SettingsDivider
import com.example.feature.settings.SettingsInlineFeedbackBanner
import com.example.feature.settings.SettingsNavOutcome
import com.example.feature.settings.SettingsRowBehavior
import com.example.feature.settings.SettingsRowContainer
import com.example.feature.settings.SettingsRowSpec
import com.example.feature.settings.SettingsStatusBadge
import com.example.feature.settings.SettingsSubsectionHeader
import com.example.feature.settings.SettingsToggleSwitch
import com.example.feature.settings.SettingsTopPillsBar
import com.example.feature.settings.settingsSubActionHighlight
import com.example.feature.shell.GridNavEvent
import com.example.model.ConsoleCatalog
import com.example.system.SystemPermissionState
import com.example.system.SystemPermissionsManager
import com.example.ui.components.KoreAlertDialog
import com.example.ui.theme.AlertCrimson
import com.example.ui.theme.CloudEmerald
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.HardcoreGold
import com.example.ui.theme.SlateCard
import com.example.ui.theme.SlateElevated
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

/**
 * Categorized Deep Game Companion Studio inside Settings -> Game Companion.
 * Top sub-tab pills (Studio | Home | Speedrun | Trophies | Notes | Apps | Guides | Vitals) are
 * navigated with L1/R1 (LB/RB) shoulder bumpers instead of D-pad Up, while every control inside
 * each sub-tab is fully navigable with D-pad/stick + Confirm.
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
    modifier: Modifier = Modifier,
    activeCategory: CompanionSettingsCategory? = null,
    onSelectCategory: ((CompanionSettingsCategory) -> Unit)? = null,
    onSetTextEditing: (Boolean) -> Unit = {}
) {
    val context = LocalContext.current
    val navigator = LocalSettingsNavigator.current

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

    var localCategory by remember { mutableStateOf(CompanionSettingsCategory.STUDIO) }
    val resolvedCategory = activeCategory ?: localCategory
    val selectCategory: (CompanionSettingsCategory) -> Unit = { cat ->
        if (onSelectCategory != null) {
            onSelectCategory(cat)
        } else {
            localCategory = cat
        }
    }

    var showGamePickerDialog by remember { mutableStateOf(false) }
    var showCopyFromDialog by remember { mutableStateOf(false) }

    val activeWidgets = selectedProfile.enabledWidgets
    val inactiveWidgets = remember(activeWidgets) {
        GameCompanionWidget.entries.filter { it !in activeWidgets }
    }
    val atMaxWidgets = activeWidgets.size >= MAX_CUSTOM_COMPANION_TABS

    val toggleOverlayWithPermissionCheck: (Boolean) -> Unit = { enable ->
        if (enable && !permissionState.canDrawOverlays) {
            runCatching {
                context.startActivity(
                    permissionsManager.createOverlayPermissionIntent()
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                )
            }
        }
        onSetPersistentOverlay(enable)
    }

    // Register every interactive row in the active Game Companion sub-tab with the controller navigator
    val companionRows = buildList {
        if (resolvedCategory == CompanionSettingsCategory.STUDIO) {
            add(
                SettingsRowSpec(
                    "companion_overlay_setup",
                    SettingsRowBehavior.Toggle(
                        currentValue = { settings.persistentSecondaryOverlay },
                        onSetValue = toggleOverlayWithPermissionCheck
                    )
                )
            )
            if (!permissionState.canDrawOverlays) {
                add(SettingsRowSpec("companion_grant_overlay", SettingsRowBehavior.ActionGroup(subActionCount = 1)))
            }
            add(
                SettingsRowSpec(
                    "companion_playstyle_presets",
                    SettingsRowBehavior.ActionGroup(subActionCount = CompanionPlaystylePreset.entries.size)
                )
            )
            add(SettingsRowSpec("companion_reset_all_tweaks", SettingsRowBehavior.ActionGroup(subActionCount = 1)))
            if (selectedGame != null) {
                add(SettingsRowSpec("companion_studio_switch_game", SettingsRowBehavior.ActionGroup(subActionCount = 1)))
                val previewSubCount = 1 +
                    (if (sortedGames.size > 1) 1 else 0) +
                    (if (activeWidgets.isNotEmpty()) 1 else 0)
                add(SettingsRowSpec("companion_studio_preview_actions", SettingsRowBehavior.ActionGroup(subActionCount = previewSubCount)))
                activeWidgets.forEachIndexed { idx, widget ->
                    val subCount = 1 + (if (idx > 0) 1 else 0) + (if (idx < activeWidgets.lastIndex) 1 else 0)
                    add(SettingsRowSpec("companion_widget_active_${widget.id}", SettingsRowBehavior.ActionGroup(subActionCount = subCount)))
                }
                inactiveWidgets.forEach { widget ->
                    add(
                        SettingsRowSpec(
                            "companion_widget_inactive_${widget.id}",
                            SettingsRowBehavior.Toggle(
                                currentValue = { false },
                                onSetValue = { enable ->
                                    if (enable && !atMaxWidgets) {
                                        onToggleWidget(selectedGame.id, widget)
                                    }
                                }
                            )
                        )
                    )
                }
            }
        } else {
            addAll(
                buildCompanionTweaksRowSpecs(
                    category = resolvedCategory,
                    tweaks = companionState.globalTweaks,
                    onUpdateTweaks = onUpdateGlobalTweaks,
                    onResetCategory = onResetTweaksCategory
                )
            )
            if (resolvedCategory == CompanionSettingsCategory.SPEEDRUN) {
                addAll(
                    buildSpeedrunShortcutsRowSpecs(
                        shortcutsConfig = companionState.shortcutsConfig,
                        captureState = companionState.shortcutCapture,
                        onUpdateConfig = onUpdateShortcutsConfig
                    )
                )
            }
        }
    }

    SideEffect {
        navigator?.updateRows(companionRows)
    }

    LaunchedEffect(resolvedCategory) {
        navigator?.resetForCategoryChange()
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("settings_game_companion_studio"),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Top Sub-Tab Pill Bar — navigated with L1/R1 (LB/RB), never steals D-pad Up focus
        SettingsTopPillsBar(
            items = CompanionSettingsCategory.entries,
            selectedItem = resolvedCategory,
            labelFor = { it.shortLabel },
            testTagFor = { "companion_settings_chip_${it.name}" },
            onSelect = selectCategory,
            showShoulderBadges = true,
            modifier = Modifier.testTag("companion_settings_category_chips")
        )

        if (inlineFeedback != null) {
            SettingsInlineFeedbackBanner(
                message = inlineFeedback.message,
                accent = if (inlineFeedback.isError) AlertCrimson else CloudEmerald
            )
        }

        if (resolvedCategory == CompanionSettingsCategory.STUDIO) {
            // 1. Activation & Overlay Status
            SettingsCard(
                title = "In-Game Companion Activation",
                icon = { Icon(Icons.Default.DashboardCustomize, contentDescription = null, tint = SettingsAccent) },
                trailing = {
                    SettingsStatusBadge(
                        text = if (permissionState.canDrawOverlays) "OVERLAY READY" else "NEEDS OVERLAY",
                        accent = if (permissionState.canDrawOverlays) CloudEmerald else HardcoreGold
                    )
                }
            ) {
                SettingsRowContainer(rowId = "companion_overlay_setup") { _, _, _ ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(role = Role.Switch) {
                                navigator?.focusRowById("companion_overlay_setup")
                                toggleOverlayWithPermissionCheck(!settings.persistentSecondaryOverlay)
                            },
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "Auto-Enable Persistent 2nd-Screen Companion",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = TextPrimary
                            )
                            Text(
                                text = "Shows your full-screen Companion automatically on Screen 2 when launching single-screen emulators. Native dual-screen systems (DS/3DS/Wii U) release Screen 2 automatically.",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                        SettingsToggleSwitch(
                            checked = settings.persistentSecondaryOverlay,
                            onCheckedChange = { enable ->
                                navigator?.focusRowById("companion_overlay_setup")
                                toggleOverlayWithPermissionCheck(enable)
                            },
                            modifier = Modifier.testTag("companion_studio_overlay_switch")
                        )
                    }
                }

                if (!permissionState.canDrawOverlays) {
                    SettingsRowContainer(rowId = "companion_grant_overlay") { isFocused, _, _ ->
                        val openOverlayGrant = {
                            runCatching {
                                context.startActivity(
                                    permissionsManager.createOverlayPermissionIntent()
                                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                )
                            }
                        }
                        SideEffect {
                            navigator?.registerAction("companion_grant_overlay", 0) { openOverlayGrant() }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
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
                                color = HardcoreGold,
                                modifier = Modifier.weight(1f)
                            )
                            SettingsActionButton(
                                label = "Grant Permission",
                                style = SettingsActionButtonStyle.PRIMARY,
                                accentColor = HardcoreGold,
                                isSubFocused = isFocused,
                                onClick = {
                                    navigator?.focusRowById("companion_grant_overlay")
                                    openOverlayGrant()
                                },
                                modifier = Modifier.testTag("companion_studio_grant_overlay_button")
                            )
                        }
                    }
                }
            }

            // 2. One-Tap Playstyle Presets
            SettingsCard(
                title = "One-Tap Playstyle Presets",
                subtitle = "Instantly configure visual style, timer layout, trophy refresh, notes, and vitals across all widgets.",
                icon = { Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = SettingsAccent) }
            ) {
                SettingsRowContainer(rowId = "companion_playstyle_presets") { isFocused, subIdx, _ ->
                    val presets = CompanionPlaystylePreset.entries
                    SideEffect {
                        presets.forEachIndexed { idx, preset ->
                            navigator?.registerAction("companion_playstyle_presets", idx) {
                                onApplyPlaystylePreset(preset)
                            }
                        }
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        presets.chunked(2).forEachIndexed { rowIdx, pair ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                pair.forEachIndexed { colIdx, preset ->
                                    val flatIdx = rowIdx * 2 + colIdx
                                    val isSubFocused = isFocused && subIdx == flatIdx
                                    Surface(
                                        onClick = {
                                            navigator?.focusRowById("companion_playstyle_presets")
                                            onApplyPlaystylePreset(preset)
                                        },
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (isSubFocused) SettingsAccent.copy(alpha = 0.18f) else SlateElevated.copy(alpha = 0.72f),
                                        border = BorderStroke(
                                            width = if (isSubFocused) 2.dp else 1.dp,
                                            color = if (isSubFocused) SettingsAccent else HairlineBorder
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 68.dp)
                                            .testTag("companion_preset_${preset.id.lowercase()}")
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(10.dp),
                                            verticalArrangement = Arrangement.spacedBy(3.dp)
                                        ) {
                                            Text(
                                                text = preset.label,
                                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                                color = if (isSubFocused) TextPrimary else SettingsAccent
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

                SettingsRowContainer(rowId = "companion_reset_all_tweaks") { isFocused, _, _ ->
                    SideEffect {
                        navigator?.registerAction("companion_reset_all_tweaks", 0) {
                            onResetTweaksCategory(CompanionSettingsCategory.STUDIO)
                        }
                    }
                    SettingsActionButton(
                        label = "Reset All Companion Tweaks to Defaults",
                        icon = Icons.Default.RestartAlt,
                        style = SettingsActionButtonStyle.SECONDARY,
                        isSubFocused = isFocused,
                        onClick = {
                            navigator?.focusRowById("companion_reset_all_tweaks")
                            onResetTweaksCategory(CompanionSettingsCategory.STUDIO)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("companion_reset_all_tweaks_button")
                    )
                }
            }

            // 3. Per-Game Layout Editor & Live Interactive Preview
            SettingsCard(
                title = "Per-Game Tab Layout & Live Preview",
                icon = { Icon(Icons.Default.SportsEsports, contentDescription = null, tint = SettingsAccent) }
            ) {
                if (selectedGame == null) {
                    Text(
                        text = "Scan your ROM folders or pin an Android game to customize per-game Companion tabs and launch Live Interactive Preview.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                } else {
                    SettingsRowContainer(rowId = "companion_studio_switch_game") { isFocused, _, _ ->
                        SideEffect {
                            navigator?.registerAction("companion_studio_switch_game", 0) {
                                showGamePickerDialog = true
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = "EDITING GAME",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = SettingsAccent
                                )
                                Text(
                                    text = selectedGame.displayTitle,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                val consoleLabel = ConsoleCatalog.getBySlug(selectedGame.consoleSlug)?.shortBadge
                                    ?: selectedGame.consoleSlug.uppercase()
                                Text(
                                    text = "$consoleLabel • Home + ${activeWidgets.size} / $MAX_CUSTOM_COMPANION_TABS custom tabs",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                            }
                            SettingsActionButton(
                                label = "Switch Game",
                                style = SettingsActionButtonStyle.SECONDARY,
                                isSubFocused = isFocused,
                                onClick = {
                                    navigator?.focusRowById("companion_studio_switch_game")
                                    showGamePickerDialog = true
                                },
                                modifier = Modifier.testTag("companion_studio_pick_game_button")
                            )
                        }
                    }

                    SettingsRowContainer(rowId = "companion_studio_preview_actions") { isFocused, subIdx, _ ->
                        val hasCopy = sortedGames.size > 1
                        val hasReset = activeWidgets.isNotEmpty()
                        val copySubIdx = if (hasCopy) 1 else -1
                        val resetSubIdx = when {
                            hasCopy && hasReset -> 2
                            !hasCopy && hasReset -> 1
                            else -> -1
                        }
                        SideEffect {
                            navigator?.registerAction("companion_studio_preview_actions", 0) {
                                onOpenLivePreview(selectedGame)
                            }
                            if (copySubIdx >= 0) {
                                navigator?.registerAction("companion_studio_preview_actions", copySubIdx) {
                                    showCopyFromDialog = true
                                }
                            }
                            if (resetSubIdx >= 0) {
                                navigator?.registerAction("companion_studio_preview_actions", resetSubIdx) {
                                    onResetGameToHomeOnly(selectedGame.id)
                                }
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            SettingsActionButton(
                                label = "Live Preview",
                                icon = Icons.Default.PlayArrow,
                                style = SettingsActionButtonStyle.PRIMARY,
                                isSubFocused = isFocused && subIdx == 0,
                                onClick = {
                                    navigator?.focusRowById("companion_studio_preview_actions")
                                    onOpenLivePreview(selectedGame)
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("companion_studio_live_preview_button")
                            )
                            SettingsActionButton(
                                label = "Copy Layout",
                                icon = Icons.Default.ContentCopy,
                                style = SettingsActionButtonStyle.SECONDARY,
                                enabled = hasCopy,
                                isSubFocused = isFocused && copySubIdx >= 0 && subIdx == copySubIdx,
                                onClick = {
                                    navigator?.focusRowById("companion_studio_preview_actions")
                                    showCopyFromDialog = true
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("companion_studio_copy_layout_button")
                            )
                            if (hasReset) {
                                IconButton(
                                    onClick = {
                                        navigator?.focusRowById("companion_studio_preview_actions")
                                        onResetGameToHomeOnly(selectedGame.id)
                                    },
                                    modifier = Modifier
                                        .settingsSubActionHighlight(isFocused && subIdx == resetSubIdx)
                                        .testTag("companion_studio_reset_home_button")
                                ) {
                                    Icon(Icons.Default.RestartAlt, contentDescription = "Reset game to Home only", tint = TextSecondary)
                                }
                            }
                        }
                    }

                    if (activeWidgets.isNotEmpty()) {
                        SettingsDivider()
                        SettingsSubsectionHeader("Active Tabs (${activeWidgets.size} / $MAX_CUSTOM_COMPANION_TABS)")
                    }

                    activeWidgets.forEachIndexed { idx, widget ->
                        val rowId = "companion_widget_active_${widget.id}"
                        val canUp = idx > 0
                        val canDown = idx < activeWidgets.lastIndex
                        val upSubIdx = if (canUp) 0 else -1
                        val downSubIdx = if (canDown) (if (canUp) 1 else 0) else -1
                        val toggleSubIdx = (if (canUp) 1 else 0) + (if (canDown) 1 else 0)

                        SettingsRowContainer(rowId = rowId) { isFocused, subIdx, _ ->
                            SideEffect {
                                if (upSubIdx >= 0) {
                                    navigator?.registerAction(rowId, upSubIdx) {
                                        onMoveWidget(selectedGame.id, idx, idx - 1)
                                    }
                                }
                                if (downSubIdx >= 0) {
                                    navigator?.registerAction(rowId, downSubIdx) {
                                        onMoveWidget(selectedGame.id, idx, idx + 1)
                                    }
                                }
                                navigator?.registerAction(rowId, toggleSubIdx) {
                                    onToggleWidget(selectedGame.id, widget)
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    companionWidgetIcon(widget),
                                    contentDescription = widget.label,
                                    tint = SettingsAccent,
                                    modifier = Modifier.size(19.dp)
                                )
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        "${idx + 1}. ${widget.label}",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = TextPrimary
                                    )
                                    Text(
                                        widget.subtitle,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        navigator?.focusRowById(rowId)
                                        onMoveWidget(selectedGame.id, idx, idx - 1)
                                    },
                                    enabled = canUp,
                                    modifier = Modifier.settingsSubActionHighlight(isFocused && upSubIdx >= 0 && subIdx == upSubIdx)
                                ) {
                                    Icon(
                                        Icons.Default.ArrowUpward,
                                        contentDescription = "Move up",
                                        tint = if (canUp) TextPrimary else TextMuted.copy(alpha = 0.35f),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        navigator?.focusRowById(rowId)
                                        onMoveWidget(selectedGame.id, idx, idx + 1)
                                    },
                                    enabled = canDown,
                                    modifier = Modifier.settingsSubActionHighlight(isFocused && downSubIdx >= 0 && subIdx == downSubIdx)
                                ) {
                                    Icon(
                                        Icons.Default.ArrowDownward,
                                        contentDescription = "Move down",
                                        tint = if (canDown) TextPrimary else TextMuted.copy(alpha = 0.35f),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                SettingsToggleSwitch(
                                    checked = true,
                                    onCheckedChange = {
                                        navigator?.focusRowById(rowId)
                                        onToggleWidget(selectedGame.id, widget)
                                    },
                                    modifier = Modifier
                                        .settingsSubActionHighlight(isFocused && subIdx == toggleSubIdx, RoundedCornerShape(16.dp))
                                        .testTag("studio_toggle_${widget.id.lowercase()}")
                                )
                            }
                        }
                    }

                    if (inactiveWidgets.isNotEmpty()) {
                        SettingsDivider()
                        SettingsSubsectionHeader("Available Tabs")
                    }

                    inactiveWidgets.forEach { widget ->
                        val rowId = "companion_widget_inactive_${widget.id}"
                        SettingsRowContainer(rowId = rowId) { _, _, _ ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable(enabled = !atMaxWidgets, role = Role.Switch) {
                                        navigator?.focusRowById(rowId)
                                        onToggleWidget(selectedGame.id, widget)
                                    },
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    companionWidgetIcon(widget),
                                    contentDescription = widget.label,
                                    tint = if (atMaxWidgets) TextMuted else TextSecondary,
                                    modifier = Modifier.size(19.dp)
                                )
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        widget.label,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = if (atMaxWidgets) TextMuted else TextPrimary
                                    )
                                    Text(
                                        widget.subtitle,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                SettingsToggleSwitch(
                                    checked = false,
                                    enabled = !atMaxWidgets,
                                    onCheckedChange = {
                                        navigator?.focusRowById(rowId)
                                        onToggleWidget(selectedGame.id, widget)
                                    },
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
                title = "${resolvedCategory.label} Settings",
                subtitle = "These defaults apply globally across all games. You can also override per game inside any live widget.",
                icon = { Icon(Icons.Default.Tune, contentDescription = resolvedCategory.label, tint = SettingsAccent) }
            ) {
                CompanionWidgetTweaksPanel(
                    category = resolvedCategory,
                    tweaks = companionState.globalTweaks,
                    accentColor = SettingsAccent,
                    onUpdateTweaks = onUpdateGlobalTweaks,
                    onResetCategory = onResetTweaksCategory,
                    onSetTextEditing = onSetTextEditing
                )
            }

            // Inside Speedrun category: embed the exclusive Split Shortcuts & External Keyboard customizer!
            if (resolvedCategory == CompanionSettingsCategory.SPEEDRUN) {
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
            onSetTextEditing = onSetTextEditing,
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
            onSetTextEditing = onSetTextEditing,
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
    onSetTextEditing: (Boolean) -> Unit,
    onSelectGame: (GameEntity) -> Unit,
    onDismiss: () -> Unit
) {
    val navigator = LocalSettingsNavigator.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val searchFocusRequester = remember { FocusRequester() }
    val listState = rememberLazyListState()

    var query by remember { mutableStateOf("") }
    val filtered = remember(games, query) {
        val q = query.trim().lowercase()
        if (q.isBlank()) games
        else games.filter { it.displayTitle.lowercase().contains(q) || it.consoleSlug.lowercase().contains(q) }
    }

    // Focus index: -1 = Search field, 0..filtered.lastIndex = games, filtered.size = Close button
    var focusedIdx by remember(filtered.size) {
        mutableIntStateOf(if (filtered.isNotEmpty()) 0 else -1)
    }
    val currentFiltered by rememberUpdatedState(filtered)
    val currentOnSelect by rememberUpdatedState(onSelectGame)
    val currentOnDismiss by rememberUpdatedState(onDismiss)

    LaunchedEffect(focusedIdx, filtered.size) {
        if (focusedIdx in filtered.indices) {
            runCatching { listState.animateScrollToItem(focusedIdx) }
        }
    }

    DisposableEffect(navigator) {
        val prev = navigator?.modalEventInterceptor
        navigator?.modalEventInterceptor = { event ->
            val items = currentFiltered
            val closeIdx = items.size
            when (event) {
                GridNavEvent.MOVE_UP, GridNavEvent.PAGE_UP -> {
                    val step = if (event == GridNavEvent.PAGE_UP) 4 else 1
                    val next = (focusedIdx - step).coerceAtLeast(-1)
                    if (next != focusedIdx) {
                        focusedIdx = next
                        SettingsNavOutcome.MOVED_FOCUS
                    } else SettingsNavOutcome.BOUNDARY
                }
                GridNavEvent.MOVE_DOWN, GridNavEvent.PAGE_DOWN -> {
                    val step = if (event == GridNavEvent.PAGE_DOWN) 4 else 1
                    val next = (focusedIdx + step).coerceAtMost(closeIdx)
                    if (next != focusedIdx) {
                        focusedIdx = next
                        SettingsNavOutcome.MOVED_FOCUS
                    } else SettingsNavOutcome.BOUNDARY
                }
                GridNavEvent.CONFIRM -> {
                    when {
                        focusedIdx == -1 -> {
                            onSetTextEditing(true)
                            runCatching { searchFocusRequester.requestFocus() }
                            keyboardController?.show()
                            SettingsNavOutcome.ACTIVATED
                        }
                        focusedIdx in items.indices -> {
                            currentOnSelect(items[focusedIdx])
                            SettingsNavOutcome.ACTIVATED
                        }
                        else -> {
                            currentOnDismiss()
                            SettingsNavOutcome.ACTIVATED
                        }
                    }
                }
                GridNavEvent.MOVE_LEFT, GridNavEvent.MOVE_RIGHT -> SettingsNavOutcome.BOUNDARY
            }
        }
        onDispose {
            onSetTextEditing(false)
            navigator?.modalEventInterceptor = prev
        }
    }

    KoreAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, fontWeight = FontWeight.Bold) },
        text = {
            Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Filter games...") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = SettingsAccent) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(searchFocusRequester)
                        .onFocusChanged { onSetTextEditing(it.isFocused) }
                        .settingsSubActionHighlight(focusedIdx == -1)
                )
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 260.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    itemsIndexed(filtered, key = { _, it -> it.id }) { idx, game ->
                        val prof = profilesByGameId[game.id]
                        val isRowFocused = idx == focusedIdx
                        val tabSummary = if (prof == null || prof.enabledWidgets.isEmpty()) {
                            "Home only"
                        } else {
                            "Home + ${prof.enabledWidgets.joinToString(", ") { it.shortLabel }}"
                        }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (isRowFocused) SettingsAccent.copy(alpha = 0.16f) else SlateCard,
                            border = BorderStroke(
                                width = if (isRowFocused) 2.dp else 1.dp,
                                color = if (isRowFocused) SettingsAccent else HairlineBorder
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    focusedIdx = idx
                                    onSelectGame(game)
                                }
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                                Text(
                                    game.displayTitle,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${game.consoleSlug.uppercase()} • $tabSummary",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (prof != null && prof.enabledWidgets.isNotEmpty()) SettingsAccent else TextMuted,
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
            SettingsActionButton(
                label = "Close",
                style = SettingsActionButtonStyle.SECONDARY,
                isSubFocused = focusedIdx == filtered.size,
                onClick = onDismiss
            )
        }
    )
}
