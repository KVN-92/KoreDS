package com.example.feature.gamecompanion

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
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.VisibilityOff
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
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.remote.RaAchievementItem
import com.example.ui.components.KoreAlertDialog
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
import com.example.util.HapticHelper
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class TrophyFilter(val label: String) {
    ALL("All"),
    PINNED("Pinned"),
    LOCKED("Locked"),
    UNLOCKED("Unlocked")
}

/**
 * Widget 1: Trophies (RetroAchievements Target Tracker)
 * Unlimited pinned targets, live search, configurable sort order, spoiler-blur locked descriptions,
 * custom refresh interval (Manual/30s/60s/120s), mid-game unlock celebration banner, and compact density.
 */
@Composable
fun CompanionTrophiesWidget(
    achievements: List<RaAchievementItem>,
    pinnedIds: Set<Int>,
    isRaConfigured: Boolean,
    isRefreshing: Boolean,
    tweaks: TrophiesTweaks,
    accentColor: Color = KoreCyan,
    onTogglePin: (Int) -> Unit,
    onRefreshNow: () -> Unit,
    onOpenTweaks: () -> Unit,
    onRequestImeFocus: (Boolean) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var activeFilter by remember { mutableStateOf(TrophyFilter.ALL) }
    var searchQuery by remember { mutableStateOf("") }
    var revealedSpoilerIds by remember { mutableStateOf(emptySet<Int>()) }
    var previousUnlockedIds by remember { mutableStateOf<Set<Int>?>(null) }
    var recentlyUnlockedTitle by remember { mutableStateOf<String?>(null) }

    // Detect mid-game achievement unlocks for celebration alert
    LaunchedEffect(achievements) {
        val unlockedNow = achievements.filter { it.unlockedHardcore || it.unlockedSoftcore }.map { it.id }.toSet()
        val prev = previousUnlockedIds
        if (prev != null) {
            val newlyUnlocked = unlockedNow - prev
            if (newlyUnlocked.isNotEmpty() && tweaks.unlockAlertStyle != TrophyUnlockAlertStyle.SILENT) {
                val firstItem = achievements.firstOrNull { it.id in newlyUnlocked }
                recentlyUnlockedTitle = firstItem?.title ?: "Achievement Unlocked!"
                if (tweaks.unlockAlertStyle == TrophyUnlockAlertStyle.GOLD_BANNER_HAPTIC) {
                    HapticHelper.performConfirmClick(context, enabled = true)
                }
            }
        }
        previousUnlockedIds = unlockedNow
    }

    LaunchedEffect(recentlyUnlockedTitle) {
        if (recentlyUnlockedTitle != null) {
            delay(5_000L)
            recentlyUnlockedTitle = null
        }
    }

    LaunchedEffect(tweaks.refreshIntervalSec, isRaConfigured) {
        if (tweaks.refreshIntervalSec > 0 && isRaConfigured) {
            while (true) {
                delay(tweaks.refreshIntervalSec * 1_000L)
                onRefreshNow()
            }
        }
    }

    val unlockedCount = remember(achievements) {
        achievements.count { it.unlockedHardcore || it.unlockedSoftcore }
    }
    val filteredSorted = remember(achievements, pinnedIds, activeFilter, searchQuery, tweaks.sortOrder) {
        val q = searchQuery.trim().lowercase()
        val base = achievements.filter { item ->
            val matchesFilter = when (activeFilter) {
                TrophyFilter.ALL -> true
                TrophyFilter.PINNED -> item.id in pinnedIds
                TrophyFilter.LOCKED -> !item.unlockedSoftcore && !item.unlockedHardcore
                TrophyFilter.UNLOCKED -> item.unlockedSoftcore || item.unlockedHardcore
            }
            val matchesQuery = q.isBlank() ||
                item.title.lowercase().contains(q) ||
                item.description.lowercase().contains(q)
            matchesFilter && matchesQuery
        }

        val comparator: Comparator<RaAchievementItem> = when (tweaks.sortOrder) {
            TrophySortOrder.DEFAULT -> compareByDescending<RaAchievementItem> { it.id in pinnedIds }
                .thenBy { it.unlockedSoftcore || it.unlockedHardcore }
                .thenBy { it.displayOrder }
            TrophySortOrder.POINTS_DESC -> compareByDescending<RaAchievementItem> { it.id in pinnedIds }
                .thenByDescending { it.points }
                .thenBy { it.displayOrder }
            TrophySortOrder.POINTS_ASC -> compareByDescending<RaAchievementItem> { it.id in pinnedIds }
                .thenBy { it.points }
                .thenBy { it.displayOrder }
            TrophySortOrder.UNLOCKED_FIRST -> compareByDescending<RaAchievementItem> { it.id in pinnedIds }
                .thenByDescending { it.unlockedHardcore || it.unlockedSoftcore }
                .thenBy { it.displayOrder }
            TrophySortOrder.LOCKED_FIRST -> compareByDescending<RaAchievementItem> { it.id in pinnedIds }
                .thenBy { it.unlockedHardcore || it.unlockedSoftcore }
                .thenBy { it.displayOrder }
        }
        base.sortedWith(comparator)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .testTag("companion_widget_trophies"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Controls row: Filters + Refresh + Tweaks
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
                    val badgeCount = if (filter == TrophyFilter.PINNED) pinnedIds.size else null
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
                            selectedContainerColor = if (filter == TrophyFilter.PINNED) HardcoreGoldContainer else accentColor.copy(alpha = 0.2f),
                            selectedLabelColor = if (filter == TrophyFilter.PINNED) HardcoreGold else accentColor
                        ),
                        modifier = Modifier.heightIn(min = 48.dp)
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                if (tweaks.refreshIntervalSec > 0) {
                    Text(
                        text = "${tweaks.refreshIntervalSec}s",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = accentColor
                    )
                }
                IconButton(
                    onClick = onRefreshNow,
                    enabled = !isRefreshing,
                    modifier = Modifier.testTag("companion_trophies_refresh_button")
                ) {
                    if (isRefreshing) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = accentColor)
                    } else {
                        Icon(Icons.Default.Refresh, contentDescription = "Refresh RetroAchievements", tint = accentColor)
                    }
                }
                IconButton(
                    onClick = onOpenTweaks,
                    modifier = Modifier.testTag("trophies_tweaks_button")
                ) {
                    Icon(Icons.Default.Tune, contentDescription = "Trophies tweaks", tint = TextSecondary, modifier = Modifier.size(20.dp))
                }
            }
        }

        if (recentlyUnlockedTitle != null) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = HardcoreGoldContainer,
                border = BorderStroke(1.2.dp, HardcoreGold),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("companion_trophy_unlock_banner")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Default.EmojiEvents, contentDescription = null, tint = HardcoreGold, modifier = Modifier.size(20.dp))
                    Text(
                        text = "Unlocked: $recentlyUnlockedTitle",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = HardcoreGold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        if (isRaConfigured && achievements.isNotEmpty() && tweaks.showProgressBar) {
            val pct = unlockedCount.toFloat() / achievements.size.coerceAtLeast(1).toFloat()
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Progress: $unlockedCount / ${achievements.size}",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = TextSecondary
                    )
                    Text(
                        text = "${(pct * 100).toInt()}%",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = HardcoreGold
                    )
                }
                LinearProgressIndicator(
                    progress = { pct },
                    color = HardcoreGold,
                    trackColor = SlateElevated,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                )
            }
        }

        if (isRaConfigured && achievements.isNotEmpty()) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search trophies...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .onFocusChanged { onRequestImeFocus(it.isFocused) }
                    .testTag("companion_trophies_search_input")
            )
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
                verticalArrangement = Arrangement.spacedBy(if (tweaks.compactCards) 4.dp else 8.dp)
            ) {
                items(filteredSorted, key = { it.id }) { item ->
                    val isPinned = item.id in pinnedIds
                    val isUnlocked = item.unlockedHardcore || item.unlockedSoftcore
                    val hideSpoiler = tweaks.spoilerBlurLocked && !isUnlocked && item.id !in revealedSpoilerIds

                    Surface(
                        shape = RoundedCornerShape(if (tweaks.compactCards) 9.dp else 12.dp),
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
                            .clickable(enabled = hideSpoiler) {
                                revealedSpoilerIds = revealedSpoilerIds + item.id
                            }
                            .testTag("companion_trophy_row_${item.id}")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(
                                    horizontal = 10.dp,
                                    vertical = if (tweaks.compactCards) 5.dp else 8.dp
                                ),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            AsyncImage(
                                model = item.badgeUrl,
                                contentDescription = item.title,
                                modifier = Modifier.size(if (tweaks.compactCards) 32.dp else 40.dp)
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
                                    if (tweaks.showPointsBadges) {
                                        Text(
                                            text = "${item.points} pts",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = if (isUnlocked) CloudEmerald else TextMuted
                                        )
                                    }
                                }
                                if (hideSpoiler) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(Icons.Default.VisibilityOff, contentDescription = "Spoiler hidden", tint = TextMuted, modifier = Modifier.size(14.dp))
                                        Text(
                                            text = "Spoiler hidden — tap to reveal",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = TextMuted
                                        )
                                    }
                                } else {
                                    Text(
                                        text = item.description,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondary,
                                        maxLines = if (tweaks.compactCards) 1 else 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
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
 * Widget 2: Multi-Page Notes & Checklists
 * Supports multiple named note tabs per game, adjustable font size & monospace mode,
 * configurable session/clock timestamps, custom Quick Tags, .md export, checklist progress bar,
 * hide-completed toggle, and Reset All Checkboxes with confirm dialog.
 */
@Composable
fun CompanionNotesWidget(
    gameId: String,
    notesText: String,
    notePages: List<CompanionNotePage>,
    checklist: List<CompanionChecklistItem>,
    sessionElapsedMs: Long,
    tweaks: NotesTweaks,
    accentColor: Color = KoreCyan,
    onNotesChanged: (String) -> Unit,
    onAppendSnippet: (String) -> Unit,
    onAddNotePage: (String) -> Unit,
    onDeleteNotePage: (String) -> Unit,
    onUpdateNotePageBody: (String, String) -> Unit,
    onAppendNotePageSnippet: (String, String) -> Unit,
    onAddChecklistItem: (String) -> Unit,
    onToggleChecklistItem: (String) -> Unit,
    onDeleteChecklistItem: (String) -> Unit,
    onResetAllChecklist: () -> Unit,
    onExportNotes: () -> Unit,
    onOpenTweaks: () -> Unit,
    onRequestImeFocus: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedSegment by remember(gameId) { mutableStateOf(0) } // 0 = Notes, 1 = Checklist
    var activePageId by remember(gameId) { mutableStateOf<String?>(null) } // null = Main page
    var localMainNotes by remember(gameId) { mutableStateOf(notesText) }
    var newChecklistDraft by remember(gameId) { mutableStateOf("") }
    var showAddPageDialog by remember(gameId) { mutableStateOf(false) }
    var newPageTitleDraft by remember(gameId) { mutableStateOf("") }
    var showResetChecklistConfirm by remember(gameId) { mutableStateOf(false) }

    LaunchedEffect(notesText) {
        if (notesText != localMainNotes) localMainNotes = notesText
    }
    LaunchedEffect(notePages) {
        if (activePageId != null && notePages.none { it.id == activePageId }) {
            activePageId = null
        }
    }

    val activeCustomPage = remember(activePageId, notePages) {
        notePages.firstOrNull { it.id == activePageId }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .testTag("companion_widget_notes"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Segmented toggle + Export + Tweaks
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            listOf(
                0 to "Notes",
                1 to "Checklist (${checklist.count { it.isChecked }}/${checklist.size})"
            ).forEach { (idx, label) ->
                val selected = selectedSegment == idx
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (selected) accentColor.copy(alpha = 0.18f) else SlateCard,
                    border = BorderStroke(1.dp, if (selected) accentColor else HairlineBorder),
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
                            color = if (selected) accentColor else TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            IconButton(
                onClick = onExportNotes,
                modifier = Modifier.testTag("companion_notes_export_button")
            ) {
                Icon(Icons.Default.Download, contentDescription = "Export notes to Markdown", tint = TextSecondary, modifier = Modifier.size(20.dp))
            }
            IconButton(
                onClick = onOpenTweaks,
                modifier = Modifier.testTag("notes_tweaks_button")
            ) {
                Icon(Icons.Default.Tune, contentDescription = "Notes tweaks", tint = TextSecondary, modifier = Modifier.size(20.dp))
            }
        }

        if (selectedSegment == 0) {
            // Multi-page named tabs bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilterChip(
                    selected = activePageId == null,
                    onClick = { activePageId = null },
                    label = { Text("Main") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = accentColor.copy(alpha = 0.22f),
                        selectedLabelColor = accentColor
                    ),
                    modifier = Modifier.heightIn(min = 48.dp)
                )
                notePages.forEach { page ->
                    val selected = activePageId == page.id
                    FilterChip(
                        selected = selected,
                        onClick = { activePageId = page.id },
                        label = { Text(page.title, maxLines = 1) },
                        trailingIcon = if (selected) {
                            {
                                Icon(
                                    imageVector = Icons.Default.Delete,
                                    contentDescription = "Delete page ${page.title}",
                                    tint = AlertCrimson,
                                    modifier = Modifier
                                        .size(16.dp)
                                        .clickable {
                                            onDeleteNotePage(page.id)
                                            activePageId = null
                                        }
                                )
                            }
                        } else null,
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = accentColor.copy(alpha = 0.22f),
                            selectedLabelColor = accentColor
                        ),
                        modifier = Modifier.heightIn(min = 48.dp)
                    )
                }
                OutlinedButton(
                    onClick = { showAddPageDialog = true },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("companion_notes_add_page_button")
                ) {
                    Icon(Icons.Default.Add, contentDescription = "New note page", modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(3.dp))
                    Text("Page")
                }
            }

            // Timestamp + Custom Quick Tags row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = {
                        val stamp = buildFormattedTimestamp(sessionElapsedMs, tweaks.timestampStyle)
                        if (activeCustomPage == null) {
                            onAppendSnippet(stamp)
                        } else {
                            onAppendNotePageSnippet(activeCustomPage.id, stamp)
                        }
                    },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("companion_notes_timestamp_button")
                ) {
                    Icon(Icons.Default.AccessTime, contentDescription = "Insert timestamp", modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Timestamp")
                }

                tweaks.customQuickTags.forEach { tag ->
                    OutlinedButton(
                        onClick = {
                            if (activeCustomPage == null) onAppendSnippet("$tag ")
                            else onAppendNotePageSnippet(activeCustomPage.id, "$tag ")
                        },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("companion_notes_tag_${tag.trim('[', ']').lowercase()}")
                    ) {
                        Text(tag, color = accentColor)
                    }
                }
            }

            val editorValue = activeCustomPage?.body ?: localMainNotes
            val editorTextStyle = MaterialTheme.typography.bodyMedium.copy(
                fontSize = tweaks.fontSize.spSize.sp,
                fontFamily = if (tweaks.useMonospaceFont) FontFamily.Monospace else FontFamily.Default,
                color = TextPrimary
            )
            OutlinedTextField(
                value = editorValue,
                onValueChange = { updated ->
                    if (activeCustomPage == null) {
                        localMainNotes = updated
                        onNotesChanged(updated)
                    } else {
                        onUpdateNotePageBody(activeCustomPage.id, updated)
                    }
                },
                textStyle = editorTextStyle,
                placeholder = { Text("Jot down passwords, boss patterns, NPC clues, or missables...") },
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .onFocusChanged { onRequestImeFocus(it.isFocused) }
                    .testTag("companion_notes_scratchpad_input")
            )
        } else {
            // Checklist mode
            if (tweaks.showChecklistProgress && checklist.isNotEmpty()) {
                val done = checklist.count { it.isChecked }
                val progress = done.toFloat() / checklist.size.toFloat()
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    LinearProgressIndicator(
                        progress = { progress },
                        color = CloudEmerald,
                        trackColor = SlateElevated,
                        modifier = Modifier
                            .weight(1f)
                            .height(6.dp)
                    )
                    Text(
                        text = "$done/${checklist.size}",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = CloudEmerald
                    )
                    if (done > 0) {
                        TextButton(
                            onClick = { showResetChecklistConfirm = true },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("companion_checklist_reset_all_button")
                        ) {
                            Icon(Icons.Default.RestartAlt, contentDescription = "Reset checklist", tint = TextMuted, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(3.dp))
                            Text("Reset", color = TextSecondary)
                        }
                    }
                }
            }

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
                    colors = ButtonDefaults.buttonColors(containerColor = accentColor, contentColor = ObsidianDeck),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("companion_checklist_add_button")
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Add checklist item", modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Add")
                }
            }

            val visibleChecklist = remember(checklist, tweaks.hideCompletedChecklistItems) {
                if (tweaks.hideCompletedChecklistItems) checklist.filterNot { it.isChecked } else checklist
            }

            if (visibleChecklist.isEmpty()) {
                Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Text(
                        text = if (checklist.isEmpty()) {
                            "No checklist goals yet. Add collectibles, side quests, or boss milestones above."
                        } else {
                            "All goals completed! Toggle 'Hide Completed' in Tweaks to review them."
                        },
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
                    items(visibleChecklist, key = { it.id }) { item ->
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
                                IconButton(onClick = { onDeleteChecklistItem(item.id) }) {
                                    Icon(Icons.Default.Delete, contentDescription = "Delete ${item.text}", tint = TextMuted, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddPageDialog) {
        KoreAlertDialog(
            onDismissRequest = { showAddPageDialog = false },
            title = { Text("New Note Page") },
            text = {
                OutlinedTextField(
                    value = newPageTitleDraft,
                    onValueChange = { newPageTitleDraft = it },
                    placeholder = { Text("e.g. Bosses, Passwords, Shrine Map") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            dismissButton = {
                TextButton(onClick = { showAddPageDialog = false }, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text("Cancel")
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (newPageTitleDraft.isNotBlank()) {
                            onAddNotePage(newPageTitleDraft.trim())
                            newPageTitleDraft = ""
                            showAddPageDialog = false
                        }
                    },
                    enabled = newPageTitleDraft.isNotBlank(),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Create")
                }
            }
        )
    }

    if (showResetChecklistConfirm) {
        KoreAlertDialog(
            onDismissRequest = { showResetChecklistConfirm = false },
            title = { Text("Reset All Checkboxes?") },
            text = { Text("This will uncheck all ${checklist.size} checklist items for this game.") },
            dismissButton = {
                TextButton(onClick = { showResetChecklistConfirm = false }, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text("Cancel")
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showResetChecklistConfirm = false
                        onResetAllChecklist()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AlertCrimson),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Reset All", color = Color.White)
                }
            }
        )
    }
}

private fun buildFormattedTimestamp(sessionElapsedMs: Long, style: NotesTimestampStyle): String {
    val session = "[${CompanionProfileRules.formatSessionClock(sessionElapsedMs)}]"
    val clock = "[${SimpleDateFormat("h:mm a", Locale.US).format(Date())}]"
    return when (style) {
        NotesTimestampStyle.SESSION -> "$session "
        NotesTimestampStyle.CLOCK -> "$clock "
        NotesTimestampStyle.BOTH -> "$session $clock "
    }
}
