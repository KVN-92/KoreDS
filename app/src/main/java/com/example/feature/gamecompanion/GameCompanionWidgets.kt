package com.example.feature.gamecompanion

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.filled.Close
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
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.remote.RaAchievementItem
import com.example.ui.components.KoreAlertDialog
import com.example.ui.dualscreen.CompanionCapsuleProgressBar
import com.example.ui.dualscreen.CompanionGlassTokens
import com.example.ui.dualscreen.CompanionIconPillButton
import com.example.ui.dualscreen.CompanionSegmentedBar
import com.example.ui.dualscreen.CompanionSlimPill
import com.example.ui.theme.AlertCrimson
import com.example.ui.theme.CloudEmerald
import com.example.ui.theme.HardcoreGold
import com.example.ui.theme.HardcoreGoldContainer
import com.example.ui.theme.KoreCyan
import com.example.ui.theme.ObsidianDeck
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.util.HapticHelper
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import coil.request.ImageRequest

private enum class TrophyFilter(val label: String) {
    ALL("All"),
    PINNED("Pinned"),
    LOCKED("Locked"),
    UNLOCKED("Unlocked")
}

/**
 * Widget 1: Trophies (RetroAchievements Target Tracker)
 * Slim 32.dp segmented filter bar with collapsible Search icon, integrated capsule mastery bar,
 * and tight frosted achievement cards with left gold/emerald accent bars.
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
    var isSearchExpanded by remember { mutableStateOf(false) }
    var revealedSpoilerIds by remember { mutableStateOf(emptySet<Int>()) }
    var previousUnlockedIds by remember { mutableStateOf<Set<Int>?>(null) }
    var recentlyUnlockedTitle by remember { mutableStateOf<String?>(null) }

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
            .padding(horizontal = 10.dp, vertical = 6.dp)
            .testTag("companion_widget_trophies"),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        // Single Slim 32.dp Filter & Action Row (Search collapses behind icon button!)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(32.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            CompanionSegmentedBar(
                items = TrophyFilter.entries,
                selectedItem = activeFilter,
                labelFor = { it.label },
                countFor = { if (it == TrophyFilter.PINNED) pinnedIds.size else null },
                selectedAccentFor = { if (it == TrophyFilter.PINNED) HardcoreGold else accentColor },
                onSelect = { activeFilter = it },
                accentColor = accentColor,
                height = 32.dp,
                scrollable = true,
                modifier = Modifier.weight(1f)
            )

            if (isRaConfigured && achievements.isNotEmpty()) {
                CompanionIconPillButton(
                    icon = if (isSearchExpanded) Icons.Default.Close else Icons.Default.Search,
                    contentDescription = if (isSearchExpanded) "Close trophy search" else "Search trophies",
                    selected = isSearchExpanded || searchQuery.isNotEmpty(),
                    accentColor = accentColor,
                    size = 30.dp,
                    iconSize = 15.dp,
                    onClick = {
                        if (isSearchExpanded) {
                            searchQuery = ""
                            onRequestImeFocus(false)
                        }
                        isSearchExpanded = !isSearchExpanded
                    },
                    modifier = Modifier.testTag("companion_trophies_search_toggle")
                )
            }

            if (isRefreshing) {
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .testTag("companion_trophies_refresh_button"),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = accentColor)
                }
            } else {
                CompanionIconPillButton(
                    icon = Icons.Default.Refresh,
                    contentDescription = "Refresh RetroAchievements",
                    tint = accentColor,
                    accentColor = accentColor,
                    size = 30.dp,
                    iconSize = 16.dp,
                    onClick = onRefreshNow,
                    modifier = Modifier.testTag("companion_trophies_refresh_button")
                )
            }

            CompanionIconPillButton(
                icon = Icons.Default.Tune,
                contentDescription = "Trophies tweaks",
                tint = TextSecondary,
                accentColor = accentColor,
                size = 30.dp,
                iconSize = 16.dp,
                onClick = onOpenTweaks,
                modifier = Modifier.testTag("trophies_tweaks_button")
            )
        }

        // Collapsible Search Input
        AnimatedVisibility(visible = isRaConfigured && achievements.isNotEmpty() && (isSearchExpanded || searchQuery.isNotEmpty())) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search trophies…", style = MaterialTheme.typography.bodySmall) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(16.dp)) },
                singleLine = true,
                textStyle = MaterialTheme.typography.bodySmall.copy(color = TextPrimary),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .onFocusChanged { onRequestImeFocus(it.isFocused) }
                    .testTag("companion_trophies_search_input")
            )
        }

        // Integrated Slim Capsule Mastery Bar
        if (isRaConfigured && achievements.isNotEmpty() && tweaks.showProgressBar) {
            val pct = unlockedCount.toFloat() / achievements.size.coerceAtLeast(1).toFloat()
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "$unlockedCount/${achievements.size}",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        fontFeatureSettings = "tnum"
                    ),
                    color = TextSecondary
                )
                CompanionCapsuleProgressBar(
                    progress = pct,
                    accentColor = HardcoreGold,
                    height = 5.dp,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "${(pct * 100).toInt()}%",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        fontFeatureSettings = "tnum"
                    ),
                    color = HardcoreGold
                )
            }
        }

        if (recentlyUnlockedTitle != null) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = HardcoreGoldContainer.copy(alpha = 0.90f),
                border = BorderStroke(1.2.dp, HardcoreGold),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("companion_trophy_unlock_banner")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    Icon(Icons.Default.EmojiEvents, contentDescription = null, tint = HardcoreGold, modifier = Modifier.size(17.dp))
                    Text(
                        text = "Unlocked: $recentlyUnlockedTitle",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = HardcoreGold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        if (!isRaConfigured) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    text = "Connect RetroAchievements in Trophies to track and pin achievements mid-game.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }
        } else if (filteredSorted.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    text = if (activeFilter == TrophyFilter.PINNED) {
                        "No pinned targets yet. Tap the pin icon on any trophy to spotlight it."
                    } else {
                        "No achievements match this filter. Tap Refresh to sync."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(if (tweaks.compactCards) 4.dp else 5.dp)
            ) {
                items(filteredSorted, key = { it.id }) { item ->
                    val isPinned = item.id in pinnedIds
                    val isUnlocked = item.unlockedHardcore || item.unlockedSoftcore
                    val hideSpoiler = tweaks.spoilerBlurLocked && !isUnlocked && item.id !in revealedSpoilerIds
                    val leftBarColor = when {
                        isPinned -> HardcoreGold
                        isUnlocked -> CloudEmerald
                        else -> Color.White.copy(alpha = 0.10f)
                    }
                    val cardBorder = when {
                        isPinned -> HardcoreGold.copy(alpha = 0.72f)
                        isUnlocked -> CloudEmerald.copy(alpha = 0.36f)
                        else -> Color.White.copy(alpha = 0.08f)
                    }

                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = when {
                            isPinned -> HardcoreGoldContainer.copy(alpha = 0.56f)
                            isUnlocked -> CompanionGlassTokens.PanelTop.copy(alpha = 0.88f)
                            else -> CompanionGlassTokens.PanelBottom.copy(alpha = 0.78f)
                        },
                        border = BorderStroke(if (isPinned) 1.25.dp else 1.dp, cardBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(enabled = hideSpoiler) {
                                revealedSpoilerIds = revealedSpoilerIds + item.id
                            }
                            .testTag("companion_trophy_row_${item.id}")
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(3.dp)
                                    .height(if (tweaks.compactCards) 42.dp else 48.dp)
                                    .background(leftBarColor)
                            )
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(
                                        horizontal = 8.dp,
                                        vertical = if (tweaks.compactCards) 4.dp else 5.dp
                                    ),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(7.dp),
                                    color = CompanionGlassTokens.CanvasBottom,
                                    border = BorderStroke(1.dp, cardBorder.copy(alpha = 0.7f)),
                                    modifier = Modifier.size(if (tweaks.compactCards) 30.dp else 34.dp)
                                ) {
                                    val badgeRequest = remember(item.badgeUrl) {
                                        ImageRequest.Builder(context)
                                            .data(item.badgeUrl)
                                            .size(128, 128)
                                            .crossfade(120)
                                            .build()
                                    }
                                    AsyncImage(
                                        model = badgeRequest,
                                        contentDescription = item.title,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Text(
                                            text = item.title,
                                            style = MaterialTheme.typography.labelLarge.copy(
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold
                                            ),
                                            color = if (isPinned) HardcoreGold else TextPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f, fill = false)
                                        )
                                        if (tweaks.showPointsBadges) {
                                            Text(
                                                text = "${item.points}p",
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    fontFeatureSettings = "tnum"
                                                ),
                                                color = if (isUnlocked) CloudEmerald else TextMuted
                                            )
                                        }
                                    }
                                    if (hideSpoiler) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(Icons.Default.VisibilityOff, contentDescription = "Spoiler hidden", tint = TextMuted, modifier = Modifier.size(12.dp))
                                            Text(
                                                text = "Spoiler hidden — tap to reveal",
                                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.5.sp),
                                                color = TextMuted
                                            )
                                        }
                                    } else {
                                        Text(
                                            text = item.description,
                                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                                            color = TextSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                if (isUnlocked) {
                                    Icon(
                                        imageVector = Icons.Default.CheckCircle,
                                        contentDescription = "Unlocked",
                                        tint = if (item.unlockedHardcore) HardcoreGold else CloudEmerald,
                                        modifier = Modifier.size(17.dp)
                                    )
                                }
                                CompanionIconPillButton(
                                    icon = if (isPinned) Icons.Filled.PushPin else Icons.Outlined.PushPin,
                                    contentDescription = if (isPinned) "Unpin ${item.title}" else "Pin ${item.title}",
                                    tint = if (isPinned) HardcoreGold else TextMuted,
                                    accentColor = HardcoreGold,
                                    selected = isPinned,
                                    size = 28.dp,
                                    iconSize = 14.dp,
                                    onClick = { onTogglePin(item.id) },
                                    modifier = Modifier.testTag("companion_trophy_pin_${item.id}")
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
 * Single slim 32.dp top bar (mode toggle + inline page pills + Export + Tweaks),
 * maximized frosted editor area, and a slim 30.dp bottom quick-insert toolbar.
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
            .padding(horizontal = 10.dp, vertical = 6.dp)
            .testTag("companion_widget_notes"),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        // Single Slim 32.dp Top Bar: Mode Segmented + Inline Note Pages + Export + Tweaks
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(32.dp),
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CompanionSlimPill(
                label = "Notes",
                selected = selectedSegment == 0,
                accentColor = accentColor,
                height = 30.dp,
                role = Role.Tab,
                onClick = {
                    selectedSegment = 0
                    onRequestImeFocus(false)
                },
                modifier = Modifier.testTag("companion_notes_segment_scratchpad")
            )
            CompanionSlimPill(
                label = "Tasks ${checklist.count { it.isChecked }}/${checklist.size}",
                selected = selectedSegment == 1,
                accentColor = accentColor,
                height = 30.dp,
                role = Role.Tab,
                onClick = {
                    selectedSegment = 1
                    onRequestImeFocus(false)
                },
                modifier = Modifier.testTag("companion_notes_segment_checklist")
            )

            if (selectedSegment == 0) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CompanionSlimPill(
                        label = "Main",
                        selected = activePageId == null,
                        accentColor = accentColor,
                        height = 28.dp,
                        onClick = { activePageId = null }
                    )
                    notePages.forEach { page ->
                        val isActive = activePageId == page.id
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            CompanionSlimPill(
                                label = page.title,
                                selected = isActive,
                                accentColor = accentColor,
                                height = 28.dp,
                                onClick = { activePageId = page.id }
                            )
                            if (isActive) {
                                CompanionIconPillButton(
                                    icon = Icons.Default.Delete,
                                    contentDescription = "Delete page ${page.title}",
                                    tint = AlertCrimson,
                                    accentColor = AlertCrimson,
                                    size = 24.dp,
                                    iconSize = 13.dp,
                                    onClick = {
                                        onDeleteNotePage(page.id)
                                        activePageId = null
                                    }
                                )
                            }
                        }
                    }
                    CompanionIconPillButton(
                        icon = Icons.Default.Add,
                        contentDescription = "New note page",
                        tint = accentColor,
                        accentColor = accentColor,
                        size = 26.dp,
                        iconSize = 14.dp,
                        onClick = { showAddPageDialog = true },
                        modifier = Modifier.testTag("companion_notes_add_page_button")
                    )
                }
            } else {
                Spacer(modifier = Modifier.weight(1f))
            }

            CompanionIconPillButton(
                icon = Icons.Default.Download,
                contentDescription = "Export notes to Markdown",
                tint = TextSecondary,
                accentColor = accentColor,
                size = 30.dp,
                iconSize = 15.dp,
                onClick = onExportNotes,
                modifier = Modifier.testTag("companion_notes_export_button")
            )
            CompanionIconPillButton(
                icon = Icons.Default.Tune,
                contentDescription = "Notes tweaks",
                tint = TextSecondary,
                accentColor = accentColor,
                size = 30.dp,
                iconSize = 15.dp,
                onClick = onOpenTweaks,
                modifier = Modifier.testTag("notes_tweaks_button")
            )
        }

        if (selectedSegment == 0) {
            // Maximized Frosted Editor Surface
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
                placeholder = { Text("Jot down passwords, boss patterns, NPC clues, or missables…") },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .background(CompanionGlassTokens.PanelBottom.copy(alpha = 0.65f), RoundedCornerShape(12.dp))
                    .onFocusChanged { onRequestImeFocus(it.isFocused) }
                    .testTag("companion_notes_scratchpad_input")
            )

            // Slim 30.dp Bottom Quick-Insert Toolbar (Timestamp + Quick Tags)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(30.dp)
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CompanionSlimPill(
                    label = "Timestamp",
                    icon = Icons.Default.AccessTime,
                    accentColor = TextPrimary,
                    contentColor = TextPrimary,
                    height = 28.dp,
                    onClick = {
                        val stamp = buildFormattedTimestamp(sessionElapsedMs, tweaks.timestampStyle)
                        if (activeCustomPage == null) onAppendSnippet(stamp)
                        else onAppendNotePageSnippet(activeCustomPage.id, stamp)
                    },
                    modifier = Modifier.testTag("companion_notes_timestamp_button")
                )
                tweaks.customQuickTags.forEach { tag ->
                    CompanionSlimPill(
                        label = tag,
                        accentColor = accentColor,
                        contentColor = accentColor,
                        height = 28.dp,
                        onClick = {
                            if (activeCustomPage == null) onAppendSnippet("$tag ")
                            else onAppendNotePageSnippet(activeCustomPage.id, "$tag ")
                        },
                        modifier = Modifier.testTag("companion_notes_tag_${tag.trim('[', ']').lowercase()}")
                    )
                }
            }
        } else {
            // Checklist Mode
            if (tweaks.showChecklistProgress && checklist.isNotEmpty()) {
                val done = checklist.count { it.isChecked }
                val progress = done.toFloat() / checklist.size.toFloat()
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    CompanionCapsuleProgressBar(
                        progress = progress,
                        accentColor = CloudEmerald,
                        height = 6.dp,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = "$done/${checklist.size}",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            fontFeatureSettings = "tnum"
                        ),
                        color = CloudEmerald
                    )
                    if (done > 0) {
                        CompanionSlimPill(
                            label = "Reset",
                            icon = Icons.Default.RestartAlt,
                            accentColor = TextSecondary,
                            contentColor = TextSecondary,
                            height = 24.dp,
                            onClick = { showResetChecklistConfirm = true },
                            modifier = Modifier.testTag("companion_checklist_reset_all_button")
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                OutlinedTextField(
                    value = newChecklistDraft,
                    onValueChange = { newChecklistDraft = it },
                    placeholder = { Text("Add checklist goal…", style = MaterialTheme.typography.bodySmall) },
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    textStyle = MaterialTheme.typography.bodySmall.copy(color = TextPrimary),
                    modifier = Modifier
                        .weight(1f)
                        .onFocusChanged { onRequestImeFocus(it.isFocused) }
                        .testTag("companion_checklist_input")
                )
                CompanionSlimPill(
                    label = "Add",
                    icon = Icons.Default.Add,
                    enabled = newChecklistDraft.isNotBlank(),
                    containerColor = if (newChecklistDraft.isNotBlank()) accentColor else CompanionGlassTokens.PanelTop,
                    contentColor = if (newChecklistDraft.isNotBlank()) ObsidianDeck else TextMuted,
                    accentColor = accentColor,
                    height = 40.dp,
                    onClick = {
                        if (newChecklistDraft.isNotBlank()) {
                            onAddChecklistItem(newChecklistDraft.trim())
                            newChecklistDraft = ""
                        }
                    },
                    modifier = Modifier.testTag("companion_checklist_add_button")
                )
            }

            val visibleChecklist = remember(checklist, tweaks.hideCompletedChecklistItems) {
                if (tweaks.hideCompletedChecklistItems) checklist.filterNot { it.isChecked } else checklist
            }

            if (visibleChecklist.isEmpty()) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (checklist.isEmpty()) {
                            "No checklist goals yet. Add collectibles, quests, or boss milestones above."
                        } else {
                            "All goals completed! Toggle 'Hide Completed' in Tweaks to review."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    items(visibleChecklist, key = { it.id }) { item ->
                        Surface(
                            shape = RoundedCornerShape(9.dp),
                            color = if (item.isChecked) CompanionGlassTokens.PanelBottom.copy(alpha = 0.72f) else CompanionGlassTokens.PanelTop.copy(alpha = 0.84f),
                            border = BorderStroke(
                                1.dp,
                                if (item.isChecked) CloudEmerald.copy(alpha = 0.36f) else Color.White.copy(alpha = 0.08f)
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onToggleChecklistItem(item.id) }
                                    .padding(horizontal = 4.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = item.isChecked,
                                    onCheckedChange = { onToggleChecklistItem(item.id) },
                                    colors = CheckboxDefaults.colors(checkedColor = CloudEmerald)
                                )
                                Text(
                                    text = item.text,
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontSize = 12.sp,
                                        textDecoration = if (item.isChecked) TextDecoration.LineThrough else TextDecoration.None
                                    ),
                                    color = if (item.isChecked) TextMuted else TextPrimary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                CompanionIconPillButton(
                                    icon = Icons.Default.Delete,
                                    contentDescription = "Delete ${item.text}",
                                    tint = TextMuted,
                                    accentColor = AlertCrimson,
                                    size = 28.dp,
                                    iconSize = 14.dp,
                                    onClick = { onDeleteChecklistItem(item.id) }
                                )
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
