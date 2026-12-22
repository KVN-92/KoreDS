package com.example.feature.gamecompanion

import android.app.ActivityManager
import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.BatteryStd
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.filled.Thermostat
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.GameEntity
import com.example.data.scanner.InstalledAppInfo
import com.example.model.ConsoleCatalog
import com.example.system.HardwareTelemetryReader
import com.example.system.HardwareTelemetrySnapshot
import com.example.ui.components.KoreAlertDialog
import com.example.ui.theme.AlertCrimson
import com.example.ui.theme.CloudEmerald
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.HardcoreGold
import com.example.ui.theme.KoreCyan
import com.example.ui.theme.ObsidianDeck
import com.example.ui.theme.SlateCard
import com.example.ui.theme.SlateElevated
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.delay
import java.util.Locale

/**
 * Widget 3: Quick Apps (2nd-Screen Launcher)
 * Supports 2/3/4 column grids, Icon+Label / Icon Only / Compact List tile styles,
 * pinned app reordering, recent launches strip, and corner Tweaks button.
 */
@Composable
fun CompanionQuickAppsWidget(
    pinnedPackages: List<String>,
    recentPackages: List<String>,
    installedApps: List<InstalledAppInfo>,
    tweaks: QuickAppsTweaks,
    accentColor: Color = KoreCyan,
    onAddApp: (String) -> Unit,
    onRemoveApp: (String) -> Unit,
    onMoveApp: (Int, Int) -> Unit,
    onLaunchAppOnSecondScreen: (String) -> Unit,
    onOpenTweaks: () -> Unit,
    onRequestImeFocus: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    var showAppPicker by remember { mutableStateOf(false) }
    var isReordering by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }

    val appsByPkg = remember(installedApps) { installedApps.associateBy { it.packageName } }
    val resolveApp: (String) -> InstalledAppInfo = remember(appsByPkg) {
        { pkg ->
            appsByPkg[pkg] ?: InstalledAppInfo(
                packageName = pkg,
                label = pkg.substringAfterLast('.').replaceFirstChar { it.uppercase() }
            )
        }
    }
    val pinnedInfos = remember(pinnedPackages, resolveApp) { pinnedPackages.map(resolveApp) }
    val recentInfos = remember(recentPackages, resolveApp) { recentPackages.map(resolveApp) }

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
                text = if (showAppPicker) "Pick Installed App" else "Quick Apps (${pinnedInfos.size})",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = TextPrimary,
                modifier = Modifier.weight(1f)
            )
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                if (!showAppPicker && pinnedInfos.size > 1) {
                    IconButton(onClick = { isReordering = !isReordering }) {
                        Icon(
                            imageVector = Icons.Default.SwapVert,
                            contentDescription = "Reorder pinned apps",
                            tint = if (isReordering) accentColor else TextSecondary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Button(
                    onClick = {
                        showAppPicker = !showAppPicker
                        isReordering = false
                        if (!showAppPicker) {
                            searchQuery = ""
                            onRequestImeFocus(false)
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (showAppPicker) SlateElevated else accentColor,
                        contentColor = if (showAppPicker) TextPrimary else ObsidianDeck
                    ),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("companion_quick_apps_toggle_picker_button")
                ) {
                    Icon(
                        imageVector = if (showAppPicker) Icons.Default.Close else Icons.Default.Add,
                        contentDescription = if (showAppPicker) "Done" else "Add app",
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(if (showAppPicker) "Done" else "Add")
                }
                IconButton(
                    onClick = onOpenTweaks,
                    modifier = Modifier.testTag("quick_apps_tweaks_button")
                ) {
                    Icon(Icons.Default.Tune, contentDescription = "Quick Apps tweaks", tint = TextSecondary, modifier = Modifier.size(20.dp))
                }
            }
        }

        if (!showAppPicker && tweaks.showRecentStrip && recentInfos.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("RECENT", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = TextMuted)
                recentInfos.forEach { app ->
                    Surface(
                        onClick = { onLaunchAppOnSecondScreen(app.packageName) },
                        shape = RoundedCornerShape(999.dp),
                        color = SlateElevated,
                        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.4f)),
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp)) {
                            Text(app.label, style = MaterialTheme.typography.labelMedium, color = TextPrimary, maxLines = 1)
                        }
                    }
                }
            }
        }

        if (showAppPicker) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search installed apps...") },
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
                        border = BorderStroke(1.dp, if (isPinned) accentColor else HairlineBorder),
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
                                Text(app.label, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold), color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(app.packageName, style = MaterialTheme.typography.labelSmall, color = TextMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            Text(
                                text = if (isPinned) "Pinned ✓" else "+ Pin",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = if (isPinned) CloudEmerald else accentColor
                            )
                        }
                    }
                }
            }
        } else if (pinnedInfos.isEmpty()) {
            Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Default.Apps, contentDescription = null, tint = TextMuted, modifier = Modifier.size(34.dp))
                    Text("No apps pinned to this game yet.", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                    Text("Tap Add to pin Chrome, Discord, YouTube, or a guide app onto Screen 2.", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                }
            }
        } else if (isReordering || tweaks.tileStyle == QuickAppsTileStyle.COMPACT_LIST) {
            LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                itemsIndexed(pinnedInfos, key = { _, a -> a.packageName }) { idx, app ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = SlateCard,
                        border = BorderStroke(1.dp, HairlineBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(enabled = !isReordering) { onLaunchAppOnSecondScreen(app.packageName) }
                            .testTag("companion_pinned_app_${app.packageName}")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Default.OpenInNew, contentDescription = null, tint = accentColor, modifier = Modifier.size(20.dp))
                            Text(
                                text = app.label,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            if (isReordering) {
                                IconButton(onClick = { onMoveApp(idx, idx - 1) }, enabled = idx > 0) {
                                    Icon(Icons.Default.ArrowUpward, contentDescription = "Move up", tint = if (idx > 0) TextPrimary else TextMuted)
                                }
                                IconButton(onClick = { onMoveApp(idx, idx + 1) }, enabled = idx < pinnedInfos.lastIndex) {
                                    Icon(Icons.Default.ArrowDownward, contentDescription = "Move down", tint = if (idx < pinnedInfos.lastIndex) TextPrimary else TextMuted)
                                }
                            }
                            IconButton(onClick = { onRemoveApp(app.packageName) }) {
                                Icon(Icons.Default.Delete, contentDescription = "Unpin ${app.label}", tint = TextMuted, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        } else {
            val cols = tweaks.gridColumns.coerceIn(2, 4)
            LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(pinnedInfos.chunked(cols)) { rowApps ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        rowApps.forEach { app ->
                            Surface(
                                onClick = { onLaunchAppOnSecondScreen(app.packageName) },
                                shape = RoundedCornerShape(12.dp),
                                color = SlateCard,
                                border = BorderStroke(1.dp, HairlineBorder),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 72.dp)
                                    .testTag("companion_pinned_app_${app.packageName}")
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(10.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.OpenInNew,
                                        contentDescription = "Launch ${app.label}",
                                        tint = accentColor,
                                        modifier = Modifier.size(24.dp)
                                    )
                                    if (tweaks.tileStyle == QuickAppsTileStyle.ICON_AND_LABEL) {
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(
                                            text = app.label,
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                            color = TextPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                        repeat(cols - rowApps.size) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}

/**
 * Widget 4: Walkthrough Search & Pinned Guide Bookmarks
 * Supports auto-appending console name, per-game pinned guide URLs, custom quick chips,
 * recent search history with Clear, and corner Tweaks button.
 */
@Composable
fun CompanionWalkthroughWidget(
    game: GameEntity,
    activeEngine: WalkthroughSearchEngine,
    bookmarks: List<CompanionGuideBookmark>,
    recentQueries: List<String>,
    tweaks: GuidesTweaks,
    accentColor: Color = KoreCyan,
    onSelectEngine: (WalkthroughSearchEngine) -> Unit,
    onLaunchUrlOnSecondScreen: (String) -> Unit,
    onRecordSearch: (String) -> Unit,
    onClearSearchHistory: () -> Unit,
    onAddBookmark: (title: String, url: String) -> Unit,
    onDeleteBookmark: (String) -> Unit,
    onOpenTweaks: () -> Unit,
    onRequestImeFocus: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val consoleLabel = remember(game.consoleSlug) {
        ConsoleCatalog.getBySlug(game.consoleSlug)?.shortBadge ?: game.consoleSlug.uppercase()
    }
    val baseGamePrefix = remember(game.displayTitle, consoleLabel, game.isAndroidApp, tweaks.autoAppendConsoleName) {
        if (game.isAndroidApp || !tweaks.autoAppendConsoleName) game.displayTitle
        else "${game.displayTitle} $consoleLabel"
    }
    var customTopic by remember(game.id) { mutableStateOf("") }
    var showAddBookmarkDialog by remember(game.id) { mutableStateOf(false) }
    var bmTitle by remember(game.id) { mutableStateOf("") }
    var bmUrl by remember(game.id) { mutableStateOf("") }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .testTag("companion_widget_walkthrough"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Engine switcher bar + Bookmark + Tweaks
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
                WalkthroughSearchEngine.entries.forEach { engine ->
                    val selected = engine == activeEngine
                    FilterChip(
                        selected = selected,
                        onClick = { onSelectEngine(engine) },
                        label = { Text(engine.shortLabel, maxLines = 1) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = accentColor.copy(alpha = 0.22f),
                            selectedLabelColor = accentColor
                        ),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("companion_engine_${engine.id.lowercase()}")
                    )
                }
            }
            IconButton(
                onClick = { showAddBookmarkDialog = true },
                modifier = Modifier.testTag("companion_guides_add_bookmark_button")
            ) {
                Icon(Icons.Default.Bookmark, contentDescription = "Pin guide bookmark", tint = HardcoreGold, modifier = Modifier.size(20.dp))
            }
            IconButton(
                onClick = onOpenTweaks,
                modifier = Modifier.testTag("guides_tweaks_button")
            ) {
                Icon(Icons.Default.Tune, contentDescription = "Guides tweaks", tint = TextSecondary, modifier = Modifier.size(20.dp))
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
                    val query = if (customTopic.isBlank()) "$baseGamePrefix walkthrough" else "$baseGamePrefix ${customTopic.trim()}"
                    onRequestImeFocus(false)
                    if (tweaks.saveSearchHistory) onRecordSearch(query)
                    onLaunchUrlOnSecondScreen(activeEngine.buildSearchUrl(query))
                },
                colors = ButtonDefaults.buttonColors(containerColor = accentColor, contentColor = ObsidianDeck),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("companion_walkthrough_search_button")
            ) {
                Icon(Icons.Default.Search, contentDescription = "Search walkthrough", modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Go")
            }
        }

        // Pinned per-game guide bookmarks
        if (bookmarks.isNotEmpty()) {
            Text(
                text = "PINNED GUIDE BOOKMARKS",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = HardcoreGold
            )
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                bookmarks.forEach { bm ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = SlateCard,
                        border = BorderStroke(1.dp, HardcoreGold.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onLaunchUrlOnSecondScreen(bm.url) }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.Bookmark, contentDescription = null, tint = HardcoreGold, modifier = Modifier.size(18.dp))
                                Column {
                                    Text(bm.title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(bm.url, style = MaterialTheme.typography.labelSmall, color = TextMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                            IconButton(onClick = { onDeleteBookmark(bm.id) }) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete bookmark", tint = TextMuted, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }

        // One-tap custom guide chips
        Text(
            text = "ONE-TAP GUIDE SHORTCUTS (${activeEngine.label.uppercase()})",
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = TextSecondary
        )
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            tweaks.customQuickChips.chunked(2).forEach { pair ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    pair.forEach { chip ->
                        OutlinedButton(
                            onClick = {
                                val q = "$baseGamePrefix $chip"
                                if (tweaks.saveSearchHistory) onRecordSearch(q)
                                onLaunchUrlOnSecondScreen(activeEngine.buildSearchUrl(q))
                            },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("companion_walkthrough_chip_${chip.lowercase().replace(" ", "_")}")
                        ) {
                            Icon(Icons.Default.OpenInNew, contentDescription = null, tint = accentColor, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(chip, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                    if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
                }
            }
        }

        // Recent Search History
        if (tweaks.saveSearchHistory && recentQueries.isNotEmpty()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("RECENT SEARCHES", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = TextMuted)
                TextButton(onClick = onClearSearchHistory, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text("Clear", color = TextSecondary)
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                recentQueries.forEach { q ->
                    Surface(
                        onClick = { onLaunchUrlOnSecondScreen(activeEngine.buildSearchUrl(q)) },
                        shape = RoundedCornerShape(999.dp),
                        color = SlateElevated,
                        border = BorderStroke(1.dp, HairlineBorder),
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp)) {
                            Text(q, style = MaterialTheme.typography.labelSmall, color = TextPrimary, maxLines = 1)
                        }
                    }
                }
            }
        }
    }

    if (showAddBookmarkDialog) {
        KoreAlertDialog(
            onDismissRequest = { showAddBookmarkDialog = false },
            title = { Text("Pin Guide Bookmark") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = bmTitle,
                        onValueChange = { bmTitle = it },
                        label = { Text("Label (e.g. Interactive Map)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = bmUrl,
                        onValueChange = { bmUrl = it },
                        label = { Text("URL (https://...)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddBookmarkDialog = false }, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text("Cancel")
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (bmTitle.isNotBlank() && bmUrl.isNotBlank()) {
                            onAddBookmark(bmTitle, bmUrl)
                            bmTitle = ""
                            bmUrl = ""
                            showAddBookmarkDialog = false
                        }
                    },
                    enabled = bmTitle.isNotBlank() && bmUrl.isNotBlank(),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Save")
                }
            }
        )
    }
}

/**
 * Widget 5: System Vitals HUD
 * Supports °C/°F toggle, configurable poll rate (1s/2s/5s), live rolling Canvas sparkline charts,
 * thermal & low-battery warning thresholds, 6 individual tile toggles, OLED Dim toggle, and Tweaks.
 */
@Composable
fun CompanionVitalsWidget(
    game: GameEntity,
    sessionElapsedMs: Long,
    effectiveRomsPath: String,
    isOledDimmed: Boolean,
    tweaks: VitalsTweaks,
    accentColor: Color = KoreCyan,
    onToggleOledDim: () -> Unit,
    onOpenTweaks: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var telemetry by remember { mutableStateOf(HardwareTelemetrySnapshot()) }
    var ramLabel by remember { mutableStateOf("-- / -- GB") }
    var tempHistory by remember { mutableStateOf(emptyList<Float>()) }
    var ramHistory by remember { mutableStateOf(emptyList<Float>()) }

    LaunchedEffect(effectiveRomsPath, tweaks.pollIntervalSec) {
        val intervalMs = (tweaks.pollIntervalSec.coerceIn(1, 10)) * 1_000L
        while (true) {
            val snap = HardwareTelemetryReader.readSnapshot(context, effectiveRomsPath)
            val (label, ramRatio) = readRamUsageLabelAndRatio(context)
            telemetry = snap
            ramLabel = label
            tempHistory = (tempHistory + snap.batteryTempCelsius).takeLast(24)
            ramHistory = (ramHistory + (ramRatio * 100f)).takeLast(24)
            delay(intervalMs)
        }
    }

    val isThermalWarning = telemetry.batteryTempCelsius >= tweaks.thermalWarningCelsius
    val isLowBattery = telemetry.batteryPercent in 1..tweaks.lowBatteryWarningPercent
    val tempDisplay = if (tweaks.useFahrenheit) {
        String.format(Locale.US, "%.1f°F", telemetry.batteryTempCelsius * 9f / 5f + 32f)
    } else {
        String.format(Locale.US, "%.1f°C", telemetry.batteryTempCelsius)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .testTag("companion_widget_vitals"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "System Vitals • ${tweaks.pollIntervalSec}s Poll",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = accentColor
            )
            IconButton(
                onClick = onOpenTweaks,
                modifier = Modifier.testTag("vitals_tweaks_button")
            ) {
                Icon(Icons.Default.Tune, contentDescription = "Vitals tweaks", tint = TextSecondary, modifier = Modifier.size(20.dp))
            }
        }

        if (tweaks.showSessionTile || tweaks.showPlaytimeTile) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (tweaks.showSessionTile) {
                    VitalsMetricCard(
                        label = "Session Clock",
                        value = CompanionProfileRules.formatSessionClock(sessionElapsedMs),
                        accent = accentColor,
                        icon = Icons.Default.AccessTime,
                        modifier = Modifier.weight(1f)
                    )
                }
                if (tweaks.showPlaytimeTile) {
                    VitalsMetricCard(
                        label = "Total Playtime",
                        value = CompanionProfileRules.formatLifetimePlaytime(game.totalPlayTimeMs + sessionElapsedMs),
                        accent = HardcoreGold,
                        icon = Icons.Default.EmojiEvents,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        if (tweaks.showBatteryTile || tweaks.showThermalTile) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (tweaks.showBatteryTile) {
                    VitalsMetricCard(
                        label = if (telemetry.isCharging) "Battery (Charging)" else if (isLowBattery) "Battery (Low!)" else "Battery",
                        value = "${telemetry.batteryPercent}%",
                        accent = if (isLowBattery) AlertCrimson else CloudEmerald,
                        icon = if (telemetry.isCharging) Icons.Default.BatteryChargingFull else Icons.Default.BatteryStd,
                        modifier = Modifier.weight(1f)
                    )
                }
                if (tweaks.showThermalTile) {
                    VitalsMetricCard(
                        label = if (isThermalWarning) "Temp (Warm!)" else "Battery Temp",
                        value = tempDisplay,
                        accent = if (isThermalWarning) AlertCrimson else accentColor,
                        icon = Icons.Default.Thermostat,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        if (tweaks.showRamTile || tweaks.showStorageTile) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (tweaks.showRamTile) {
                    VitalsMetricCard(
                        label = "Memory (RAM)",
                        value = ramLabel,
                        accent = Color(0xFFC084FC),
                        icon = Icons.Default.Memory,
                        modifier = Modifier.weight(1f)
                    )
                }
                if (tweaks.showStorageTile) {
                    val freeGb = telemetry.storageFreeBytes / (1024.0 * 1024.0 * 1024.0)
                    VitalsMetricCard(
                        label = "Storage Free",
                        value = if (telemetry.storageTotalBytes > 0L) String.format(Locale.US, "%.1f GB", freeGb) else "-- GB",
                        accent = CloudEmerald,
                        icon = Icons.Default.Storage,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        if (tweaks.showSparklines && (tempHistory.size >= 2 || ramHistory.size >= 2)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                VitalsSparklineCard(
                    title = "Thermal Trend",
                    samples = tempHistory,
                    lineColor = if (isThermalWarning) AlertCrimson else accentColor,
                    minVal = 20f,
                    maxVal = 55f,
                    modifier = Modifier.weight(1f)
                )
                VitalsSparklineCard(
                    title = "RAM Load %",
                    samples = ramHistory,
                    lineColor = Color(0xFFC084FC),
                    minVal = 0f,
                    maxVal = 100f,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        Button(
            onClick = onToggleOledDim,
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(containerColor = SlateElevated, contentColor = TextPrimary),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
                .testTag("companion_vitals_oled_dim_button")
        ) {
            Icon(Icons.Default.Bedtime, contentDescription = "Sleep 2nd Screen OLED Dim", tint = accentColor, modifier = Modifier.size(20.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = if (isOledDimmed) "Wake 2nd Screen" else "Sleep 2nd Screen (OLED Dim)",
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun VitalsSparklineCard(
    title: String,
    samples: List<Float>,
    lineColor: Color,
    minVal: Float,
    maxVal: Float,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = SlateCard,
        border = BorderStroke(1.dp, HairlineBorder),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(title, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = TextSecondary)
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
            ) {
                if (samples.size < 2) return@Canvas
                val span = (maxVal - minVal).coerceAtLeast(1f)
                val stepX = size.width / (samples.size - 1).coerceAtLeast(1)
                val path = Path()
                samples.forEachIndexed { idx, v ->
                    val x = idx * stepX
                    val norm = ((v - minVal) / span).coerceIn(0f, 1f)
                    val y = size.height - (norm * size.height)
                    if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
                }
                drawPath(path = path, color = lineColor, style = Stroke(width = 3f, cap = StrokeCap.Round))
                val lastNorm = ((samples.last() - minVal) / span).coerceIn(0f, 1f)
                drawCircle(
                    color = lineColor,
                    radius = 5f,
                    center = Offset(size.width, size.height - (lastNorm * size.height))
                )
            }
        }
    }
}

@Composable
private fun VitalsMetricCard(
    label: String,
    value: String,
    accent: Color,
    icon: ImageVector,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = SlateCard,
        border = BorderStroke(1.dp, HairlineBorder),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(imageVector = icon, contentDescription = label, tint = accent, modifier = Modifier.size(18.dp))
            Column {
                Text(label, style = MaterialTheme.typography.labelSmall, color = TextMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(value, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = accent, maxLines = 1)
            }
        }
    }
}

private fun readRamUsageLabelAndRatio(context: Context): Pair<String, Float> {
    val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        ?: return ("-- / -- GB" to 0f)
    val info = ActivityManager.MemoryInfo()
    am.getMemoryInfo(info)
    if (info.totalMem <= 0L) return ("-- / -- GB" to 0f)
    val usedBytes = (info.totalMem - info.availMem).coerceAtLeast(0L)
    val gb = 1024.0 * 1024.0 * 1024.0
    val label = String.format(Locale.US, "%.1f / %.1f GB", usedBytes / gb, info.totalMem / gb)
    val ratio = (usedBytes.toFloat() / info.totalMem.toFloat()).coerceIn(0f, 1f)
    return label to ratio
}
