package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Android
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.scanner.InstalledAppInfo
import com.example.feature.androidapps.rememberAndroidAppIcon
import com.example.ui.theme.AndroidGreen
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.KoreCyan
import com.example.ui.theme.ObsidianDeck
import com.example.ui.theme.SlateCard
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextSecondary

enum class UnifiedAppFilter(val label: String) {
    ALL("All"),
    GAMES("Android Games"),
    UTILITY_APPS("Utility Apps"),
    SELECTED("Selected")
}

/**
 * Pure filter helper for the unified app picker shared across Library Android Games,
 * Home Favorite Apps, and Game Companion Quick Apps.
 */
object UnifiedAppPickerFilter {
    fun filterApps(
        apps: List<InstalledAppInfo>,
        selectedPackages: Set<String>,
        category: UnifiedAppFilter,
        query: String
    ): List<InstalledAppInfo> {
        val q = query.trim().lowercase()
        val byCategory = when (category) {
            UnifiedAppFilter.ALL -> apps
            UnifiedAppFilter.GAMES -> apps.filter { it.isGame }
            UnifiedAppFilter.UTILITY_APPS -> apps.filter { !it.isGame }
            UnifiedAppFilter.SELECTED -> apps.filter { it.packageName in selectedPackages }
        }
        val matching = if (q.isBlank()) {
            byCategory
        } else {
            byCategory.filter {
                it.label.lowercase().contains(q) || it.packageName.lowercase().contains(q)
            }
        }
        // Keep selected apps easy to verify while preserving alphabetical order within groups
        return matching.sortedWith(
            compareByDescending<InstalledAppInfo> { it.packageName in selectedPackages }
                .thenBy { it.label.lowercase() }
        )
    }
}

/**
 * Reusable inline installed-app picker with search, Android Games vs Utility Apps separation,
 * real app icons, and 48.dp touch targets.
 */
@Composable
fun UnifiedAppPickerList(
    apps: List<InstalledAppInfo>,
    selectedPackages: Set<String>,
    onToggleApp: (InstalledAppInfo, Boolean) -> Unit,
    modifier: Modifier = Modifier,
    defaultFilter: UnifiedAppFilter = UnifiedAppFilter.ALL,
    accent: Color = AndroidGreen,
    selectedBadgeLabel: String = "Added",
    unselectedBadgeLabel: String = "+ Add",
    searchTestTag: String = "unified_app_picker_search",
    listMaxHeight: Dp? = null,
    onRequestImeFocus: ((Boolean) -> Unit)? = null
) {
    val hasDetectedGames = remember(apps) { apps.any { it.isGame } }
    val initialFilter = remember(defaultFilter, hasDetectedGames) {
        if (defaultFilter == UnifiedAppFilter.GAMES && !hasDetectedGames) {
            UnifiedAppFilter.ALL
        } else {
            defaultFilter
        }
    }
    var activeFilter by remember(initialFilter) { mutableStateOf(initialFilter) }
    var query by remember { mutableStateOf("") }

    val filtered = remember(apps, selectedPackages, activeFilter, query) {
        UnifiedAppPickerFilter.filterApps(
            apps = apps,
            selectedPackages = selectedPackages,
            category = activeFilter,
            query = query
        )
    }
    val gameCount = remember(apps) { apps.count { it.isGame } }
    val utilityCount = remember(apps) { apps.count { !it.isGame } }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            placeholder = { Text("Search installed apps & games…") },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            trailingIcon = if (query.isNotBlank()) {
                {
                    IconButton(onClick = { query = "" }) {
                        Icon(Icons.Default.Close, contentDescription = "Clear app filter")
                    }
                }
            } else null,
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .let { m ->
                    if (onRequestImeFocus != null) {
                        m.onFocusChanged { onRequestImeFocus(it.isFocused) }
                    } else m
                }
                .testTag(searchTestTag)
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            UnifiedAppFilter.entries.forEach { filter ->
                val countSuffix = when (filter) {
                    UnifiedAppFilter.ALL -> " (${apps.size})"
                    UnifiedAppFilter.GAMES -> " ($gameCount)"
                    UnifiedAppFilter.UTILITY_APPS -> " ($utilityCount)"
                    UnifiedAppFilter.SELECTED -> " (${selectedPackages.size})"
                }
                val isSelected = activeFilter == filter
                Surface(
                    onClick = { activeFilter = filter },
                    shape = RoundedCornerShape(999.dp),
                    color = if (isSelected) accent.copy(alpha = 0.22f) else ObsidianDeck,
                    border = BorderStroke(1.dp, if (isSelected) accent else HairlineBorder),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("unified_app_filter_${filter.name.lowercase()}")
                ) {
                    Text(
                        text = filter.label + countSuffix,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                        ),
                        color = if (isSelected) accent else TextSecondary,
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp)
                    )
                }
            }
        }

        val listModifier = Modifier
            .fillMaxWidth()
            .let { m ->
                if (listMaxHeight != null) m.heightIn(max = listMaxHeight) else m.weight(1f, fill = false)
            }

        if (filtered.isEmpty()) {
            Box(
                modifier = listModifier
                    .padding(vertical = 24.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (query.isNotBlank()) {
                        "No installed apps match \"$query\"."
                    } else if (activeFilter == UnifiedAppFilter.GAMES) {
                        "No Android apps are tagged as games. Switch to All to pick any app."
                    } else if (activeFilter == UnifiedAppFilter.SELECTED) {
                        "Nothing selected yet."
                    } else {
                        "No installed apps found."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = listModifier
            ) {
                items(filtered, key = { it.packageName }) { app ->
                    val isSelected = app.packageName in selectedPackages
                    val icon = rememberAndroidAppIcon(app.packageName)
                    Surface(
                        onClick = { onToggleApp(app, !isSelected) },
                        shape = RoundedCornerShape(12.dp),
                        color = if (isSelected) accent.copy(alpha = 0.14f) else ObsidianDeck,
                        border = BorderStroke(
                            1.dp,
                            if (isSelected) accent.copy(alpha = 0.6f) else HairlineBorder
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 54.dp)
                            .testTag("unified_app_row_${app.packageName}")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            if (icon != null) {
                                Image(
                                    bitmap = icon,
                                    contentDescription = app.label,
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(RoundedCornerShape(8.dp)),
                                    contentScale = ContentScale.Fit
                                )
                            } else {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(accent.copy(alpha = 0.14f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = if (app.isGame) Icons.Default.SportsEsports else Icons.Default.Android,
                                        contentDescription = app.label,
                                        tint = accent,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = app.label,
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = (if (app.isGame) KoreCyan else AndroidGreen).copy(alpha = 0.14f)
                                    ) {
                                        Text(
                                            text = if (app.isGame) "Game" else "App",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (app.isGame) KoreCyan else AndroidGreen,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = app.packageName,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (isSelected) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = selectedBadgeLabel,
                                        tint = accent,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = selectedBadgeLabel,
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = accent
                                    )
                                }
                            } else {
                                Text(
                                    text = unselectedBadgeLabel,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = TextSecondary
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
 * Full modal dialog wrapper around [UnifiedAppPickerList] for Library Android Games
 * and Home Favorite Apps.
 */
@Composable
fun UnifiedAppPickerDialog(
    title: String,
    subtitle: String,
    apps: List<InstalledAppInfo>,
    selectedPackages: Set<String>,
    onToggleApp: (InstalledAppInfo, Boolean) -> Unit,
    onDismiss: () -> Unit,
    defaultFilter: UnifiedAppFilter = UnifiedAppFilter.ALL,
    accent: Color = AndroidGreen,
    selectedBadgeLabel: String = "Added",
    unselectedBadgeLabel: String = "+ Add",
    maxListHeight: Dp = 380.dp,
    testTag: String = "unified_app_picker_dialog"
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = SlateCard,
            border = BorderStroke(1.dp, accent.copy(alpha = 0.5f)),
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .widthIn(max = 560.dp)
                .testTag(testTag)
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Apps,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(22.dp)
                        )
                        Column {
                            Text(
                                text = title,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = Color.White
                            )
                            Text(
                                text = subtitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary
                            )
                        }
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = TextSecondary)
                    }
                }

                UnifiedAppPickerList(
                    apps = apps,
                    selectedPackages = selectedPackages,
                    onToggleApp = onToggleApp,
                    defaultFilter = defaultFilter,
                    accent = accent,
                    selectedBadgeLabel = selectedBadgeLabel,
                    unselectedBadgeLabel = unselectedBadgeLabel,
                    listMaxHeight = maxListHeight
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text("Done", color = accent, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
