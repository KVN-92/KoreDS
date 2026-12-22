package com.example.feature.gamecompanion

import android.app.ActivityManager
import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.BatteryStd
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Thermostat
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.local.GameEntity
import com.example.data.remote.RaAchievementItem
import com.example.data.scanner.InstalledAppInfo
import com.example.model.ConsoleCatalog
import com.example.system.HardwareTelemetryReader
import com.example.system.HardwareTelemetrySnapshot
import com.example.ui.theme.AlertCrimson
import com.example.ui.theme.CloudEmerald
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.HardcoreGold
import com.example.ui.theme.HardcoreGoldContainer
import com.example.ui.theme.KoreCyan
import com.example.ui.theme.ObsidianDeck
import com.example.ui.theme.SlateCard
import com.example.ui.theme.SlateElevated
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.delay
import java.util.Locale

private enum class TrophyFilter(val label: String) {
    ALL("All"),
    PINNED("Pinned"),
    LOCKED("Locked"),
    UNLOCKED("Unlocked")
}

/**
 * Widget 1: Trophies (RetroAchievements Target Tracker)
 * Unlimited pinned targets sorted to top with gold glow, filter chips, Manual Refresh + 60s auto-refresh toggle.
 */
@Composable
fun CompanionTrophiesWidget(
    achievements: List<RaAchievementItem>,
    pinnedIds: Set<Int>,
    isRaConfigured: Boolean,
    isRefreshing: Boolean,
    autoRefresh60sEnabled: Boolean,
    onTogglePin: (Int) -> Unit,
    onRefreshNow: () -> Unit,
    onSetAutoRefresh60s: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    var activeFilter by remember { mutableStateOf(TrophyFilter.ALL) }

    LaunchedEffect(autoRefresh60sEnabled, isRaConfigured) {
        if (autoRefresh60sEnabled && isRaConfigured) {
            while (true) {
                delay(60_000L)
                onRefreshNow()
            }
        }
    }

    val filteredSorted = remember(achievements, pinnedIds, activeFilter) {
        val base = when (activeFilter) {
            TrophyFilter.ALL -> achievements
            TrophyFilter.PINNED -> achievements.filter { it.id in pinnedIds }
            TrophyFilter.LOCKED -> achievements.filter { !it.unlockedSoftcore && !it.unlockedHardcore }
            TrophyFilter.UNLOCKED -> achievements.filter { it.unlockedSoftcore || it.unlockedHardcore }
        }
        base.sortedWith(
            compareByDescending<RaAchievementItem> { it.id in pinnedIds }
                .thenBy { it.unlockedSoftcore || it.unlockedHardcore }
                .thenBy { it.displayOrder }
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .testTag("companion_widget_trophies"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Controls row: Filters + Manual Refresh + 60s Auto toggle
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                TrophyFilter.entries.forEach { filter ->
                    val selected = filter == activeFilter
                    val badgeCount = when (filter) {
                        TrophyFilter.PINNED -> pinnedIds.size
                        else -> null
                    }
                    FilterChip(
                        selected = selected,
                        onClick = { activeFilter = filter },
                        label = {
                            Text(
                                text = if (badgeCount != null && badgeCount > 0) "${filter.label} ($badgeCount)" else filter.label,
                                maxLines = 1
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = if (filter == TrophyFilter.PINNED) HardcoreGoldContainer else KoreCyan.copy(alpha = 0.2f),
                            selectedLabelColor = if (filter == TrophyFilter.PINNED) HardcoreGold else KoreCyan
                        ),
                        modifier = Modifier.heightIn(min = 48.dp)
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "60s",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = if (autoRefresh60sEnabled) KoreCyan else TextMuted
                )
                Switch(
                    checked = autoRefresh60sEnabled,
                    onCheckedChange = onSetAutoRefresh60s,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = ObsidianDeck,
                        checkedTrackColor = KoreCyan
                    ),
                    modifier = Modifier.testTag("companion_trophies_auto_refresh_switch")
                )
                IconButton(
                    onClick = onRefreshNow,
                    enabled = !isRefreshing,
                    modifier = Modifier.testTag("companion_trophies_refresh_button")
                ) {
                    if (isRefreshing) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = KoreCyan
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Refresh RetroAchievements",
                            tint = KoreCyan
                        )
                    }
                }
            }
        }

        if (!isRaConfigured) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    text = "Connect RetroAchievements in the Trophies page to track and pin achievements mid-game.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
            }
        } else if (filteredSorted.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    text = if (activeFilter == TrophyFilter.PINNED) {
                        "No pinned targets yet. Tap the pin icon on any trophy to float it to the top with a gold glow."
                    } else {
                        "No achievements match this filter yet. Tap Refresh to check RetroAchievements."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(filteredSorted, key = { it.id }) { item ->
                    val isPinned = item.id in pinnedIds
                    val isUnlocked = item.unlockedHardcore || item.unlockedSoftcore
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = when {
                            isPinned -> HardcoreGoldContainer.copy(alpha = 0.65f)
                            isUnlocked -> SlateElevated
                            else -> SlateCard
                        },
                        border = BorderStroke(
                            width = if (isPinned) 1.5.dp else 1.dp,
                            color = when {
                                isPinned -> HardcoreGold
                                isUnlocked -> CloudEmerald.copy(alpha = 0.45f)
                                else -> HairlineBorder
                            }
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("companion_trophy_row_${item.id}")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            AsyncImage(
                                model = item.badgeUrl,
                                contentDescription = item.title,
                                modifier = Modifier.size(40.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = item.title,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = if (isPinned) HardcoreGold else TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    Text(
                                        text = "${item.points} pts",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = if (isUnlocked) CloudEmerald else TextMuted
                                    )
                                }
                                Text(
                                    text = item.description,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (isUnlocked) {
                                Icon(
                                    imageVector = Icons.Default.CheckCircle,
                                    contentDescription = "Unlocked",
                                    tint = if (item.unlockedHardcore) HardcoreGold else CloudEmerald,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            IconButton(
                                onClick = { onTogglePin(item.id) },
                                modifier = Modifier.testTag("companion_trophy_pin_${item.id}")
                            ) {
                                Icon(
                                    imageVector = if (isPinned) Icons.Filled.PushPin else Icons.Outlined.PushPin,
                                    contentDescription = if (isPinned) "Unpin ${item.title}" else "Pin ${item.title}",
                                    tint = if (isPinned) HardcoreGold else TextMuted
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Widget 2: Notes & Checklists
 * Segmented toggle inside the tab: Scratchpad Notes (with session timestamp & Quick Tags) and Checklist.
 */
@Composable
fun CompanionNotesWidget(
    gameId: String,
    notesText: String,
    checklist: List<CompanionChecklistItem>,
    sessionElapsedMs: Long,
    onNotesChanged: (String) -> Unit,
    onAppendSnippet: (String) -> Unit,
    onAddChecklistItem: (String) -> Unit,
    onToggleChecklistItem: (String) -> Unit,
    onDeleteChecklistItem: (String) -> Unit,
    onRequestImeFocus: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedSegment by remember(gameId) { mutableStateOf(0) } // 0 = Scratchpad, 1 = Checklist
    var localNotes by remember(gameId) { mutableStateOf(notesText) }
    var newChecklistDraft by remember(gameId) { mutableStateOf("") }

    LaunchedEffect(notesText) {
        if (notesText != localNotes) {
            localNotes = notesText
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .testTag("companion_widget_notes"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Segmented toggle
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf(
                0 to "Scratchpad Notes",
                1 to "Checklist (${checklist.count { it.isChecked }}/${checklist.size})"
            ).forEach { (idx, label) ->
                val selected = selectedSegment == idx
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (selected) KoreCyan.copy(alpha = 0.18f) else SlateCard,
                    border = BorderStroke(1.dp, if (selected) KoreCyan else HairlineBorder),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .clickable {
                            selectedSegment = idx
                            onRequestImeFocus(false)
                        }
                        .testTag(if (idx == 0) "companion_notes_segment_scratchpad" else "companion_notes_segment_checklist")
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp)) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                            ),
                            color = if (selected) KoreCyan else TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        if (selectedSegment == 0) {
            // One-tap Session Timestamp + Quick Tags row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = {
                        val stamp = "[${CompanionProfileRules.formatSessionClock(sessionElapsedMs)}] "
                        onAppendSnippet(stamp)
                    },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("companion_notes_timestamp_button")
                ) {
                    Icon(Icons.Default.AccessTime, contentDescription = "Insert timestamp", modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Timestamp")
                }

                CompanionProfileRules.QUICK_NOTE_TAGS.forEach { tag ->
                    OutlinedButton(
                        onClick = { onAppendSnippet("$tag ") },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("companion_notes_tag_${tag.trim('[', ']').lowercase()}")
                    ) {
                        Text(tag, color = KoreCyan)
                    }
                }
            }

            OutlinedTextField(
                value = localNotes,
                onValueChange = {
                    localNotes = it
                    onNotesChanged(it)
                },
                placeholder = { Text("Jot down passwords, boss patterns, NPC clues, or missables...") },
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .onFocusChanged { onRequestImeFocus(it.isFocused) }
                    .testTag("companion_notes_scratchpad_input")
            )
        } else {
            // Checklist mode
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = newChecklistDraft,
                    onValueChange = { newChecklistDraft = it },
                    placeholder = { Text("Add checklist goal...") },
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .onFocusChanged { onRequestImeFocus(it.isFocused) }
                        .testTag("companion_checklist_input")
                )
                Button(
                    onClick = {
                        if (newChecklistDraft.isNotBlank()) {
                            onAddChecklistItem(newChecklistDraft.trim())
                            newChecklistDraft = ""
                        }
                    },
                    enabled = newChecklistDraft.isNotBlank(),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("companion_checklist_add_button")
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Add checklist item", modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Add")
                }
            }

            if (checklist.isEmpty()) {
                Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Text(
                        text = "No checklist goals for this game yet. Add collectibles, side quests, or boss milestones above.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(checklist, key = { it.id }) { item ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = SlateCard,
                            border = BorderStroke(1.dp, if (item.isChecked) CloudEmerald.copy(alpha = 0.45f) else HairlineBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onToggleChecklistItem(item.id) }
                                    .padding(horizontal = 6.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = item.isChecked,
                                    onCheckedChange = { onToggleChecklistItem(item.id) },
                                    colors = CheckboxDefaults.colors(checkedColor = CloudEmerald)
                                )
                                Text(
                                    text = item.text,
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        textDecoration = if (item.isChecked) TextDecoration.LineThrough else TextDecoration.None
                                    ),
                                    color = if (item.isChecked) TextMuted else TextPrimary,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(
                                    onClick = { onDeleteChecklistItem(item.id) }
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Delete,
                                        contentDescription = "Delete ${item.text}",
                                        tint = TextMuted,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Widget 3: Quick Apps (Second-Screen Launcher)
 * Starts empty per game; user picks from all installed Android apps; tapping launches directly onto Screen 2.
 */
@Composable
fun CompanionQuickAppsWidget(
    pinnedPackages: List<String>,
    installedApps: List<InstalledAppInfo>,
    onAddApp: (String) -> Unit,
    onRemoveApp: (String) -> Unit,
    onLaunchAppOnSecondScreen: (String) -> Unit,
    onRequestImeFocus: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    var showAppPicker by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }

    val appsByPkg = remember(installedApps) { installedApps.associateBy { it.packageName } }
    val pinnedInfos = remember(pinnedPackages, appsByPkg) {
        pinnedPackages.map { pkg ->
            appsByPkg[pkg] ?: InstalledAppInfo(
                packageName = pkg,
                label = pkg.substringAfterLast('.').replaceFirstChar { it.uppercase() }
            )
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .testTag("companion_widget_quick_apps"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = if (showAppPicker) "Pick Installed App for This Game" else "Pinned 2nd-Screen Apps (${pinnedInfos.size})",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = TextPrimary
            )
            Button(
                onClick = {
                    showAppPicker = !showAppPicker
                    if (!showAppPicker) {
                        searchQuery = ""
                        onRequestImeFocus(false)
                    }
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (showAppPicker) SlateElevated else KoreCyan,
                    contentColor = if (showAppPicker) TextPrimary else ObsidianDeck
                ),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("companion_quick_apps_toggle_picker_button")
            ) {
                Icon(
                    imageVector = if (showAppPicker) Icons.Default.Close else Icons.Default.Add,
                    contentDescription = if (showAppPicker) "Done picking apps" else "Add app",
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(if (showAppPicker) "Done" else "Add App")
            }
        }

        if (showAppPicker) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search installed apps (Chrome, Discord, Guide...)") },
                singleLine = true,
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                modifier = Modifier
                    .fillMaxWidth()
                    .onFocusChanged { onRequestImeFocus(it.isFocused) }
                    .testTag("companion_quick_apps_search_input")
            )

            val filteredApps = remember(installedApps, searchQuery) {
                val q = searchQuery.trim().lowercase()
                if (q.isBlank()) installedApps
                else installedApps.filter {
                    it.label.lowercase().contains(q) || it.packageName.lowercase().contains(q)
                }
            }

            LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(filteredApps, key = { it.packageName }) { app ->
                    val isPinned = app.packageName in pinnedPackages
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (isPinned) SlateElevated else SlateCard,
                        border = BorderStroke(1.dp, if (isPinned) KoreCyan else HairlineBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                if (isPinned) onRemoveApp(app.packageName) else onAddApp(app.packageName)
                            }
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
                                    text = app.label,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = app.packageName,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Text(
                                text = if (isPinned) "Pinned ✓" else "+ Pin",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = if (isPinned) CloudEmerald else KoreCyan
                            )
                        }
                    }
                }
            }
        } else if (pinnedInfos.isEmpty()) {
            Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Apps,
                        contentDescription = null,
                        tint = TextMuted,
                        modifier = Modifier.size(34.dp)
                    )
                    Text(
                        text = "No apps pinned to this game yet.",
                        style = MaterialTheme.typography.titleSmall,
                        color = TextPrimary
                    )
                    Text(
                        text = "Tap Add App to pin Chrome, Discord, YouTube, or a guide app to launch right onto Screen 2.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(pinnedInfos, key = { it.packageName }) { app ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = SlateCard,
                        border = BorderStroke(1.dp, HairlineBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onLaunchAppOnSecondScreen(app.packageName) }
                            .testTag("companion_pinned_app_${app.packageName}")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.OpenInNew,
                                contentDescription = "Launch ${app.label} on 2nd screen",
                                tint = KoreCyan,
                                modifier = Modifier.size(22.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = app.label,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "Tap to open on 2nd screen (floating edge pill returns here)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            IconButton(
                                onClick = { onRemoveApp(app.packageName) }
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Delete,
                                    contentDescription = "Unpin ${app.label}",
                                    tint = TextMuted,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Widget 4: Walkthrough Search
 * Pre-scoped to active game & console; Google default + instant engine switcher (GameFAQs, Wiki, YouTube, DDG).
 */
@Composable
fun CompanionWalkthroughWidget(
    game: GameEntity,
    activeEngine: WalkthroughSearchEngine,
    onSelectEngine: (WalkthroughSearchEngine) -> Unit,
    onLaunchUrlOnSecondScreen: (String) -> Unit,
    onRequestImeFocus: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val consoleLabel = remember(game.consoleSlug) {
        ConsoleCatalog.getBySlug(game.consoleSlug)?.shortBadge ?: game.consoleSlug.uppercase()
    }
    val baseGamePrefix = remember(game.displayTitle, consoleLabel, game.isAndroidApp) {
        if (game.isAndroidApp) game.displayTitle else "${game.displayTitle} $consoleLabel"
    }
    var customTopic by remember(game.id) { mutableStateOf("") }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .testTag("companion_widget_walkthrough"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Engine switcher bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            WalkthroughSearchEngine.entries.forEach { engine ->
                val selected = engine == activeEngine
                FilterChip(
                    selected = selected,
                    onClick = { onSelectEngine(engine) },
                    label = { Text(engine.shortLabel, maxLines = 1) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = KoreCyan.copy(alpha = 0.22f),
                        selectedLabelColor = KoreCyan
                    ),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("companion_engine_${engine.id.lowercase()}")
                )
            }
        }

        // Scoped search field
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = customTopic,
                onValueChange = { customTopic = it },
                placeholder = { Text("Search \"$baseGamePrefix\" + topic...") },
                singleLine = true,
                modifier = Modifier
                    .weight(1f)
                    .onFocusChanged { onRequestImeFocus(it.isFocused) }
                    .testTag("companion_walkthrough_input")
            )
            Button(
                onClick = {
                    val query = if (customTopic.isBlank()) {
                        "$baseGamePrefix walkthrough"
                    } else {
                        "$baseGamePrefix ${customTopic.trim()}"
                    }
                    onRequestImeFocus(false)
                    onLaunchUrlOnSecondScreen(activeEngine.buildSearchUrl(query))
                },
                colors = ButtonDefaults.buttonColors(containerColor = KoreCyan, contentColor = ObsidianDeck),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("companion_walkthrough_search_button")
            ) {
                Icon(Icons.Default.Search, contentDescription = "Search walkthrough", modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Go")
            }
        }

        Text(
            text = "ONE-TAP GUIDE SHORTCUTS (${activeEngine.label.uppercase()})",
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = TextSecondary
        )

        // Two-column quick chips grid
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            CompanionProfileRules.WALKTHROUGH_QUICK_CHIPS.chunked(2).forEach { pair ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    pair.forEach { chip ->
                        OutlinedButton(
                            onClick = {
                                val url = activeEngine.buildSearchUrl("$baseGamePrefix $chip")
                                onLaunchUrlOnSecondScreen(url)
                            },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("companion_walkthrough_chip_${chip.lowercase().replace(" ", "_")}")
                        ) {
                            Icon(
                                imageVector = Icons.Default.OpenInNew,
                                contentDescription = null,
                                tint = KoreCyan,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(chip, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }
    }
}

/**
 * Widget 5: System Vitals HUD
 * Session clock, total playtime, battery %, temp, RAM, plus OLED Dim toggle.
 */
@Composable
fun CompanionVitalsWidget(
    game: GameEntity,
    sessionElapsedMs: Long,
    effectiveRomsPath: String,
    isOledDimmed: Boolean,
    onToggleOledDim: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var telemetry by remember { mutableStateOf(HardwareTelemetrySnapshot()) }
    var ramLabel by remember { mutableStateOf("-- / -- GB") }

    LaunchedEffect(effectiveRomsPath) {
        while (true) {
            telemetry = HardwareTelemetryReader.readSnapshot(context, effectiveRomsPath)
            ramLabel = readRamUsageLabel(context)
            delay(2_000L)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .testTag("companion_widget_vitals"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Session + Playtime row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            VitalsMetricCard(
                label = "Session Clock",
                value = CompanionProfileRules.formatSessionClock(sessionElapsedMs),
                accent = KoreCyan,
                icon = Icons.Default.AccessTime,
                modifier = Modifier.weight(1f)
            )
            VitalsMetricCard(
                label = "Total Playtime",
                value = CompanionProfileRules.formatLifetimePlaytime(game.totalPlayTimeMs + sessionElapsedMs),
                accent = HardcoreGold,
                icon = Icons.Default.EmojiEvents,
                modifier = Modifier.weight(1f)
            )
        }

        // Battery + Temp + RAM row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            VitalsMetricCard(
                label = if (telemetry.isCharging) "Battery (Charging)" else "Battery",
                value = "${telemetry.batteryPercent}%",
                accent = if (telemetry.batteryPercent <= 15) AlertCrimson else CloudEmerald,
                icon = if (telemetry.isCharging) Icons.Default.BatteryChargingFull else Icons.Default.BatteryStd,
                modifier = Modifier.weight(1f)
            )
            VitalsMetricCard(
                label = "Battery Temp",
                value = String.format(Locale.US, "%.1f°C", telemetry.batteryTempCelsius),
                accent = if (telemetry.batteryTempCelsius >= 42f) AlertCrimson else KoreCyan,
                icon = Icons.Default.Thermostat,
                modifier = Modifier.weight(1f)
            )
        }

        VitalsMetricCard(
            label = "Memory (RAM Used / Total)",
            value = ramLabel,
            accent = Color(0xFFC084FC),
            icon = Icons.Default.Memory,
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.weight(1f))

        Button(
            onClick = onToggleOledDim,
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = SlateElevated,
                contentColor = TextPrimary
            ),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
                .testTag("companion_vitals_oled_dim_button")
        ) {
            Icon(
                imageVector = Icons.Default.Bedtime,
                contentDescription = "Sleep 2nd Screen OLED Dim",
                tint = KoreCyan,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = if (isOledDimmed) "Wake 2nd Screen" else "Sleep 2nd Screen (OLED Black)",
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun VitalsMetricCard(
    label: String,
    value: String,
    accent: Color,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = SlateCard,
        border = BorderStroke(1.dp, HairlineBorder),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = accent,
                modifier = Modifier.size(20.dp)
            )
            Column {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = value,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = TextPrimary,
                    maxLines = 1
                )
            }
        }
    }
}

private fun readRamUsageLabel(context: Context): String {
    return runCatching {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
            ?: return "-- / -- GB"
        val info = ActivityManager.MemoryInfo()
        am.getMemoryInfo(info)
        val totalGb = info.totalMem / (1024.0 * 1024.0 * 1024.0)
        val usedGb = (info.totalMem - info.availMem).coerceAtLeast(0L) / (1024.0 * 1024.0 * 1024.0)
        String.format(Locale.US, "%.1f / %.1f GB", usedGb, totalGb)
    }.getOrDefault("-- / -- GB")
}
