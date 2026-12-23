package com.example.feature.gamecompanion

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Android
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.BatteryStd
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.filled.Thermostat
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.GameEntity
import com.example.data.scanner.InstalledAppInfo
import com.example.feature.androidapps.rememberAndroidAppIcon
import com.example.model.ConsoleCatalog
import com.example.system.HardwareTelemetryReader
import com.example.system.HardwareTelemetrySnapshot
import com.example.ui.components.KoreAlertDialog
import com.example.ui.dualscreen.CompanionGlassCard
import com.example.ui.dualscreen.CompanionGlassTokens
import com.example.ui.dualscreen.CompanionIconPillButton
import com.example.ui.dualscreen.CompanionMetricTile
import com.example.ui.dualscreen.CompanionSectionLabel
import com.example.ui.dualscreen.CompanionSegmentedBar
import com.example.ui.dualscreen.CompanionSlimPill
import com.example.ui.theme.AlertCrimson
import com.example.ui.theme.CloudEmerald
import com.example.ui.theme.HardcoreGold
import com.example.ui.theme.KoreCyan
import com.example.ui.theme.ObsidianDeck
import com.example.ui.theme.ScrapeLavender
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.delay
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
private fun QuickAppIconBadge(
    packageName: String,
    label: String,
    accentColor: Color,
    size: Dp,
    cornerRadius: Dp = 10.dp
) {
    val iconBitmap = rememberAndroidAppIcon(packageName)
    if (iconBitmap != null) {
        Surface(
            shape = RoundedCornerShape(cornerRadius),
            color = CompanionGlassTokens.PanelTop.copy(alpha = 0.7f),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
            modifier = Modifier.size(size)
        ) {
            Image(
                bitmap = iconBitmap,
                contentDescription = label,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(if (size >= 30.dp) 3.dp else 2.dp)
                    .clip(RoundedCornerShape((cornerRadius - 2.dp).coerceAtLeast(4.dp)))
            )
        }
    } else {
        Surface(
            shape = RoundedCornerShape(cornerRadius),
            color = accentColor.copy(alpha = 0.16f),
            border = BorderStroke(1.dp, accentColor.copy(alpha = 0.42f)),
            modifier = Modifier.size(size)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Default.Android,
                    contentDescription = label,
                    tint = accentColor,
                    modifier = Modifier.size(size * 0.56f)
                )
            }
        }
    }
}

/**
 * Widget 3: Quick Apps (2nd-Screen Launcher)
 * Renders REAL Android app icons in sleek frosted Obsidian tiles, compact Recent icon strip,
 * and slim 32.dp header bar.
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
            .padding(horizontal = 10.dp, vertical = 6.dp)
            .testTag("companion_widget_quick_apps"),
        verticalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        // Slim 32.dp header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(32.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Text(
                text = if (showAppPicker) "Pick Installed App" else "QUICK APPS (${pinnedInfos.size})",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 12.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 0.75.sp
                ),
                color = accentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            if (!showAppPicker && pinnedInfos.size > 1) {
                CompanionIconPillButton(
                    icon = Icons.Default.SwapVert,
                    contentDescription = "Reorder pinned apps",
                    selected = isReordering,
                    accentColor = accentColor,
                    size = 30.dp,
                    iconSize = 16.dp,
                    onClick = { isReordering = !isReordering }
                )
            }
            CompanionSlimPill(
                label = if (showAppPicker) "Done" else "Add",
                icon = if (showAppPicker) Icons.Default.Close else Icons.Default.Add,
                containerColor = if (showAppPicker) CompanionGlassTokens.PanelTop else accentColor,
                contentColor = if (showAppPicker) TextPrimary else ObsidianDeck,
                accentColor = accentColor,
                height = 30.dp,
                onClick = {
                    showAppPicker = !showAppPicker
                    isReordering = false
                    if (!showAppPicker) onRequestImeFocus(false)
                },
                modifier = Modifier.testTag("companion_quick_apps_toggle_picker_button")
            )
            CompanionIconPillButton(
                icon = Icons.Default.Tune,
                contentDescription = "Quick Apps tweaks",
                tint = TextSecondary,
                accentColor = accentColor,
                size = 30.dp,
                iconSize = 16.dp,
                onClick = onOpenTweaks,
                modifier = Modifier.testTag("quick_apps_tweaks_button")
            )
        }

        // Compact 30.dp Recent Strip with REAL 18.dp app icons
        if (!showAppPicker && tweaks.showRecentStrip && recentInfos.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(30.dp)
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "RECENT",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.6.sp
                    ),
                    color = TextMuted
                )
                recentInfos.forEach { app ->
                    Surface(
                        shape = CircleShape,
                        color = CompanionGlassTokens.PanelTop.copy(alpha = 0.80f),
                        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.35f)),
                        modifier = Modifier
                            .height(28.dp)
                            .clip(CircleShape)
                            .clickable { onLaunchAppOnSecondScreen(app.packageName) }
                    ) {
                        Row(
                            modifier = Modifier.padding(start = 5.dp, end = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            QuickAppIconBadge(
                                packageName = app.packageName,
                                label = app.label,
                                accentColor = accentColor,
                                size = 18.dp,
                                cornerRadius = 5.dp
                            )
                            Text(
                                text = app.label,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 12.sp, fontWeight = FontWeight.SemiBold),
                                color = TextPrimary,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }

        if (showAppPicker) {
            com.example.ui.components.UnifiedAppPickerList(
                apps = installedApps,
                selectedPackages = pinnedPackages.toSet(),
                onToggleApp = { app, shouldPin ->
                    if (shouldPin) onAddApp(app.packageName) else onRemoveApp(app.packageName)
                },
                defaultFilter = com.example.ui.components.UnifiedAppFilter.UTILITY_APPS,
                accent = accentColor,
                selectedBadgeLabel = "Pinned",
                unselectedBadgeLabel = "+ Pin",
                searchTestTag = "companion_quick_apps_search_input",
                onRequestImeFocus = onRequestImeFocus,
                modifier = Modifier.weight(1f)
            )
        } else if (pinnedInfos.isEmpty()) {
            CompanionGlassCard(
                accentColor = accentColor,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Default.Apps, contentDescription = null, tint = TextMuted, modifier = Modifier.size(30.dp))
                        Text("No apps pinned yet.", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = TextPrimary)
                        Text("Tap Add to pin Chrome, Discord, or YouTube onto Screen 2.", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    }
                }
            }
        } else if (isReordering || tweaks.tileStyle == QuickAppsTileStyle.COMPACT_LIST) {
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                itemsIndexed(pinnedInfos, key = { _, a -> a.packageName }) { idx, app ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = CompanionGlassTokens.PanelTop.copy(alpha = 0.84f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.10f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(enabled = !isReordering) { onLaunchAppOnSecondScreen(app.packageName) }
                            .testTag("companion_pinned_app_${app.packageName}")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 9.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            QuickAppIconBadge(
                                packageName = app.packageName,
                                label = app.label,
                                accentColor = accentColor,
                                size = 28.dp,
                                cornerRadius = 7.dp
                            )
                            Text(
                                text = app.label,
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                color = TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            if (isReordering) {
                                CompanionIconPillButton(
                                    icon = Icons.Default.ArrowUpward,
                                    contentDescription = "Move up",
                                    enabled = idx > 0,
                                    tint = TextPrimary,
                                    size = 26.dp,
                                    iconSize = 14.dp,
                                    onClick = { onMoveApp(idx, idx - 1) }
                                )
                                CompanionIconPillButton(
                                    icon = Icons.Default.ArrowDownward,
                                    contentDescription = "Move down",
                                    enabled = idx < pinnedInfos.lastIndex,
                                    tint = TextPrimary,
                                    size = 26.dp,
                                    iconSize = 14.dp,
                                    onClick = { onMoveApp(idx, idx + 1) }
                                )
                            }
                            CompanionIconPillButton(
                                icon = Icons.Default.Delete,
                                contentDescription = "Unpin ${app.label}",
                                tint = TextMuted,
                                accentColor = AlertCrimson,
                                size = 26.dp,
                                iconSize = 14.dp,
                                onClick = { onRemoveApp(app.packageName) }
                            )
                        }
                    }
                }
            }
        } else {
            val cols = tweaks.gridColumns.coerceIn(2, 4)
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                items(pinnedInfos.chunked(cols), key = { row -> row.joinToString("|") { it.packageName } }) { rowApps ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        rowApps.forEach { app ->
                            val tileShape = RoundedCornerShape(13.dp)
                            Surface(
                                shape = tileShape,
                                color = Color.Transparent,
                                border = BorderStroke(
                                    1.dp,
                                    Brush.verticalGradient(
                                        listOf(
                                            Color.White.copy(alpha = 0.14f),
                                            accentColor.copy(alpha = 0.24f),
                                            Color.White.copy(alpha = 0.05f)
                                        )
                                    )
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 74.dp)
                                    .clip(tileShape)
                                    .clickable { onLaunchAppOnSecondScreen(app.packageName) }
                                    .testTag("companion_pinned_app_${app.packageName}")
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 9.dp, horizontal = 6.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        QuickAppIconBadge(
                                            packageName = app.packageName,
                                            label = app.label,
                                            accentColor = accentColor,
                                            size = 38.dp,
                                            cornerRadius = 10.dp
                                        )
                                        if (tweaks.tileStyle == QuickAppsTileStyle.ICON_AND_LABEL) {
                                            Text(
                                                text = app.label,
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.SemiBold
                                                ),
                                                color = TextPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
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
 * Widget 4: Zero-Scroll Walkthrough Search & Pinned Guide Bookmarks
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
            .padding(horizontal = 10.dp, vertical = 6.dp)
            .testTag("companion_widget_walkthrough"),
        verticalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        // Slim 32.dp Engine Switcher Bar + Bookmark + Tweaks
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(32.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            CompanionSegmentedBar(
                items = WalkthroughSearchEngine.entries,
                selectedItem = activeEngine,
                labelFor = { it.shortLabel },
                testTagFor = { "companion_engine_${it.id.lowercase()}" },
                onSelect = onSelectEngine,
                accentColor = accentColor,
                height = 32.dp,
                scrollable = true,
                modifier = Modifier.weight(1f)
            )
            CompanionIconPillButton(
                icon = Icons.Default.Bookmark,
                contentDescription = "Pin guide bookmark",
                tint = HardcoreGold,
                accentColor = HardcoreGold,
                size = 30.dp,
                iconSize = 15.dp,
                onClick = { showAddBookmarkDialog = true },
                modifier = Modifier.testTag("companion_guides_add_bookmark_button")
            )
            CompanionIconPillButton(
                icon = Icons.Default.Tune,
                contentDescription = "Guides tweaks",
                tint = TextSecondary,
                accentColor = accentColor,
                size = 30.dp,
                iconSize = 15.dp,
                onClick = onOpenTweaks,
                modifier = Modifier.testTag("guides_tweaks_button")
            )
        }

        // Compact Scoped Search Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            OutlinedTextField(
                value = customTopic,
                onValueChange = { customTopic = it },
                placeholder = { Text("Search \"$baseGamePrefix\" + topic…", style = MaterialTheme.typography.bodySmall) },
                singleLine = true,
                shape = RoundedCornerShape(10.dp),
                textStyle = MaterialTheme.typography.bodySmall.copy(color = TextPrimary),
                modifier = Modifier
                    .weight(1f)
                    .onFocusChanged { onRequestImeFocus(it.isFocused) }
                    .testTag("companion_walkthrough_input")
            )
            CompanionSlimPill(
                label = "Go",
                icon = Icons.Default.Search,
                containerColor = accentColor,
                contentColor = ObsidianDeck,
                accentColor = accentColor,
                height = 42.dp,
                onClick = {
                    val query = if (customTopic.isBlank()) "$baseGamePrefix walkthrough" else "$baseGamePrefix ${customTopic.trim()}"
                    onRequestImeFocus(false)
                    if (tweaks.saveSearchHistory) onRecordSearch(query)
                    onLaunchUrlOnSecondScreen(activeEngine.buildSearchUrl(query))
                },
                modifier = Modifier.testTag("companion_walkthrough_search_button")
            )
        }

        // Horizontal Gold-Accented Bookmarks Strip
        if (bookmarks.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Default.Bookmark, contentDescription = null, tint = HardcoreGold, modifier = Modifier.size(13.dp))
                bookmarks.forEach { bm ->
                    Surface(
                        shape = CircleShape,
                        color = HardcoreGold.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, HardcoreGold.copy(alpha = 0.48f)),
                        modifier = Modifier
                            .height(28.dp)
                            .clip(CircleShape)
                            .clickable { onLaunchUrlOnSecondScreen(bm.url) }
                    ) {
                        Row(
                            modifier = Modifier.padding(start = 9.dp, end = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = bm.title,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 12.sp, fontWeight = FontWeight.Bold),
                                color = HardcoreGold,
                                maxLines = 1
                            )
                            Box(
                                modifier = Modifier
                                    .size(20.dp)
                                    .clip(CircleShape)
                                    .clickable { onDeleteBookmark(bm.id) },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Default.Close, contentDescription = "Delete bookmark", tint = TextSecondary, modifier = Modifier.size(12.dp))
                            }
                        }
                    }
                }
            }
        }

        // Tight 2-Column One-Tap Guide Chips
        CompanionSectionLabel(
            text = "Quick Shortcuts (${activeEngine.label})",
            accent = TextSecondary
        )
        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
            tweaks.customQuickChips.chunked(2).forEach { pair ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    pair.forEach { chip ->
                        CompanionSlimPill(
                            label = chip,
                            icon = Icons.AutoMirrored.Filled.OpenInNew,
                            accentColor = accentColor,
                            contentColor = TextPrimary,
                            height = 34.dp,
                            onClick = {
                                val q = "$baseGamePrefix $chip"
                                if (tweaks.saveSearchHistory) onRecordSearch(q)
                                onLaunchUrlOnSecondScreen(activeEngine.buildSearchUrl(q))
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("companion_walkthrough_chip_${chip.lowercase().replace(" ", "_")}")
                        )
                    }
                    if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
                }
            }
        }

        // Compact Recent Searches Strip
        if (tweaks.saveSearchHistory && recentQueries.isNotEmpty()) {
            Spacer(modifier = Modifier.weight(1f))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    recentQueries.forEach { q ->
                        CompanionSlimPill(
                            label = q,
                            accentColor = TextSecondary,
                            contentColor = TextSecondary,
                            height = 26.dp,
                            onClick = { onLaunchUrlOnSecondScreen(activeEngine.buildSearchUrl(q)) }
                        )
                    }
                }
                CompanionSlimPill(
                    label = "Clear",
                    accentColor = AlertCrimson,
                    contentColor = TextSecondary,
                    height = 26.dp,
                    onClick = onClearSearchHistory
                )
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
 * Widget 5: Zero-Scroll 1-Screen System Vitals Telemetry HUD
 * 3-column compact frosted metric grid + gradient-filled area sparklines + slim Sleep pill.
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
    var latestRamPct by remember { mutableStateOf(0f) }
    var tempHistory by remember { mutableStateOf(emptyList<Float>()) }
    var ramHistory by remember { mutableStateOf(emptyList<Float>()) }

    LaunchedEffect(effectiveRomsPath, tweaks.pollIntervalSec) {
        val intervalMs = (tweaks.pollIntervalSec.coerceIn(1, 10)) * 1_000L
        while (true) {
            val snap = withContext(Dispatchers.IO) { HardwareTelemetryReader.readSnapshot(context, effectiveRomsPath) }
            telemetry = snap
            ramLabel = if (snap.ramTotalGb > 0f) {
                String.format(Locale.US, "%.1f/%.0fG", snap.ramUsedGb, snap.ramTotalGb)
            } else {
                "—"
            }
            latestRamPct = snap.ramUsedFraction * 100f
            snap.effectiveTempCelsius?.let { t ->
                tempHistory = (tempHistory + t).takeLast(24)
            }
            ramHistory = (ramHistory + latestRamPct).takeLast(24)
            delay(intervalMs)
        }
    }

    val tempVal = telemetry.effectiveTempCelsius
    val warnThreshold = if (telemetry.isSocTemp) {
        maxOf(tweaks.thermalWarningCelsius.toFloat(), 75f)
    } else {
        tweaks.thermalWarningCelsius.toFloat()
    }
    val isThermalWarning = tempVal != null && tempVal >= warnThreshold
    val isLowBattery = telemetry.batteryPercent in 1..tweaks.lowBatteryWarningPercent
    val tempDisplay = tempVal?.let { celsius ->
        if (tweaks.useFahrenheit) {
            String.format(Locale.US, "%.1f°F", celsius * 9f / 5f + 32f)
        } else {
            String.format(Locale.US, "%.1f°C", celsius)
        }
    } ?: "—"
    val cpuDisplay = telemetry.cpuMaxGhz?.let { String.format(Locale.US, "%.2f GHz", it) } ?: "—"
    val gpuDisplay = telemetry.gpuMhz?.let { "$it MHz" } ?: "—"
    val pwrDisplay = telemetry.powerWatts?.let { watts ->
        if (watts > 0.05f) String.format(Locale.US, "+%.1f W", watts)
        else String.format(Locale.US, "%.1f W", watts)
    } ?: "—"

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 10.dp, vertical = 6.dp)
            .testTag("companion_widget_vitals"),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        // Slim 28.dp header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(28.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            CompanionSectionLabel(
                text = "System Vitals • ${tweaks.pollIntervalSec}s Poll",
                accent = accentColor,
                modifier = Modifier.weight(1f)
            )
            CompanionIconPillButton(
                icon = Icons.Default.Tune,
                contentDescription = "Vitals tweaks",
                tint = TextSecondary,
                accentColor = accentColor,
                size = 28.dp,
                iconSize = 15.dp,
                onClick = onOpenTweaks,
                modifier = Modifier.testTag("vitals_tweaks_button")
            )
        }

        // Tight 3-column Metric Grid
        val tiles = buildList {
            if (tweaks.showSessionTile) add(
                Triple("Session", CompanionProfileRules.formatSessionClock(sessionElapsedMs), accentColor to Icons.Default.AccessTime)
            )
            if (tweaks.showPlaytimeTile) add(
                Triple("Playtime", CompanionProfileRules.formatLifetimePlaytime(game.totalPlayTimeMs + sessionElapsedMs), HardcoreGold to Icons.Default.EmojiEvents)
            )
            if (tweaks.showBatteryTile) add(
                Triple(
                    if (telemetry.isCharging) "Charging" else if (isLowBattery) "Low Bat!" else "Battery",
                    "${telemetry.batteryPercent}%",
                    (if (isLowBattery) AlertCrimson else CloudEmerald) to (if (telemetry.isCharging) Icons.Default.BatteryChargingFull else Icons.Default.BatteryStd)
                )
            )
            if (tweaks.showThermalTile) add(
                Triple(
                    when {
                        isThermalWarning -> "Warm!"
                        telemetry.isSocTemp -> "SoC Temp"
                        else -> "Temp"
                    },
                    tempDisplay,
                    (if (isThermalWarning) AlertCrimson else accentColor) to Icons.Default.Thermostat
                )
            )
            if (tweaks.showRamTile) add(
                Triple("RAM", ramLabel, ScrapeLavender to Icons.Default.Memory)
            )
            if (tweaks.showStorageTile) {
                val freeGb = telemetry.storageFreeBytes / (1024.0 * 1024.0 * 1024.0)
                add(
                    Triple(
                        "Free Disk",
                        if (telemetry.storageTotalBytes > 0L) String.format(Locale.US, "%.1f GB", freeGb) else "-- GB",
                        CloudEmerald to Icons.Default.Storage
                    )
                )
            }
            add(Triple("CPU", cpuDisplay, accentColor to Icons.Default.Speed))
            add(Triple("GPU", gpuDisplay, com.example.ui.theme.SoftcoreSky to Icons.Default.Memory))
            add(Triple("Power", pwrDisplay, HardcoreGold to Icons.Default.Bolt))
        }
        tiles.chunked(3).forEach { rowTiles ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                rowTiles.forEach { (label, value, style) ->
                    CompanionMetricTile(
                        label = label,
                        value = value,
                        accent = style.first,
                        icon = style.second,
                        modifier = Modifier.weight(1f)
                    )
                }
                repeat(3 - rowTiles.size) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }

        // Gradient-Filled Area Sparklines filling remaining height cleanly
        if (tweaks.showSparklines) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                VitalsSparklineCard(
                    title = if (telemetry.isSocTemp) "SoC Trend" else "Thermal Trend",
                    readingLabel = tempDisplay,
                    samples = tempHistory,
                    lineColor = if (isThermalWarning) AlertCrimson else accentColor,
                    minVal = if (telemetry.isSocTemp) 25f else 20f,
                    maxVal = if (telemetry.isSocTemp) 95f else 55f,
                    modifier = Modifier.weight(1f)
                )
                VitalsSparklineCard(
                    title = "RAM Load",
                    readingLabel = "${latestRamPct.toInt()}%",
                    samples = ramHistory,
                    lineColor = ScrapeLavender,
                    minVal = 0f,
                    maxVal = 100f,
                    modifier = Modifier.weight(1f)
                )
            }
        } else {
            Spacer(modifier = Modifier.weight(1f))
        }

        // Slim 38.dp Sleep 2nd Screen Pill
        CompanionSlimPill(
            label = if (isOledDimmed) "Wake 2nd Screen" else "Sleep 2nd Screen (OLED Dim)",
            icon = Icons.Default.Bedtime,
            accentColor = accentColor,
            contentColor = TextPrimary,
            height = 38.dp,
            onClick = onToggleOledDim,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("companion_vitals_oled_dim_button")
        )
    }
}

@Composable
private fun VitalsSparklineCard(
    title: String,
    readingLabel: String,
    samples: List<Float>,
    lineColor: Color,
    minVal: Float,
    maxVal: Float,
    modifier: Modifier = Modifier
) {
    CompanionGlassCard(
        accentColor = lineColor,
        borderAccentAlpha = 0.28f,
        contentPadding = PaddingValues(9.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = modifier.fillMaxSize()
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title.uppercase(),
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.5.sp
                ),
                color = TextSecondary,
                maxLines = 1
            )
            Surface(
                shape = CircleShape,
                color = lineColor.copy(alpha = 0.16f),
                border = BorderStroke(1.dp, lineColor.copy(alpha = 0.42f))
            ) {
                Text(
                    text = readingLabel,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        fontFeatureSettings = "tnum"
                    ),
                    color = lineColor,
                    maxLines = 1,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                )
            }
        }
        val linePath = remember { Path() }
        val fillPath = remember { Path() }
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .heightIn(min = 38.dp)
        ) {
            if (samples.size < 2) return@Canvas
            val span = (maxVal - minVal).coerceAtLeast(1f)
            val stepX = size.width / (samples.size - 1).coerceAtLeast(1)
            linePath.reset()
            fillPath.reset()
            samples.forEachIndexed { idx, v ->
                val x = idx * stepX
                val norm = ((v - minVal) / span).coerceIn(0f, 1f)
                val y = size.height - (norm * size.height)
                if (idx == 0) {
                    linePath.moveTo(x, y)
                    fillPath.moveTo(x, size.height)
                    fillPath.lineTo(x, y)
                } else {
                    linePath.lineTo(x, y)
                    fillPath.lineTo(x, y)
                }
            }
            fillPath.lineTo(size.width, size.height)
            fillPath.close()

            drawPath(
                path = fillPath,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        lineColor.copy(alpha = 0.34f),
                        lineColor.copy(alpha = 0.02f)
                    )
                )
            )
            drawPath(
                path = linePath,
                color = lineColor,
                style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round)
            )
            val lastNorm = ((samples.last() - minVal) / span).coerceIn(0f, 1f)
            val lastY = size.height - (lastNorm * size.height)
            drawCircle(
                color = lineColor.copy(alpha = 0.35f),
                radius = 6.dp.toPx(),
                center = Offset(size.width, lastY)
            )
            drawCircle(
                color = Color.White,
                radius = 3.dp.toPx(),
                center = Offset(size.width, lastY)
            )
        }
    }
}

