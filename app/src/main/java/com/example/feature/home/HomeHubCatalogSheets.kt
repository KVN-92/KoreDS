package com.example.feature.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.CollectionEntity
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.KoreCyan
import com.example.ui.theme.LuminousIndigo
import com.example.ui.theme.ObsidianDeck
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextSecondary

// ── Add Widget Catalog Sheet ──

@Composable
internal fun AddWidgetCatalogDialog(
    existingWidgets: List<HomeWidgetItem>,
    collections: List<CollectionEntity>,
    onDismiss: () -> Unit,
    onAddWidget: (HomeWidgetType, String?) -> Unit
) {
    val activeTypes = remember(existingWidgets) { existingWidgets.map { it.type }.toSet() }
    val grouped = remember { HomeWidgetType.entries.groupBy { it.category } }

    HomeModalShell(
        title = "Add Home Widget",
        accent = KoreCyan,
        testTag = "home_add_widget_sheet",
        onDismiss = onDismiss
    ) {
        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            HomeWidgetCategory.entries.forEach { category ->
                item(key = "cat_${category.name}") {
                    Text(
                        text = category.label.uppercase(),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = KoreCyan,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
                val widgets = grouped[category].orEmpty()
                items(widgets, key = { it.id }) { type ->
                    val alreadyAdded = !type.allowMultiple && type in activeTypes
                    val accent = widgetAccentColor(type)
                    Surface(
                        onClick = {
                            if (!alreadyAdded) {
                                val defaultCollId = if (type == HomeWidgetType.PINNED_COLLECTION) {
                                    collections.firstOrNull()?.id
                                } else null
                                onAddWidget(type, defaultCollId)
                                onDismiss()
                            }
                        },
                        enabled = !alreadyAdded,
                        shape = RoundedCornerShape(14.dp),
                        color = ObsidianDeck,
                        border = BorderStroke(
                            1.dp,
                            if (alreadyAdded) HairlineBorder else accent.copy(alpha = 0.45f)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("home_catalog_add_${type.id}")
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(accent.copy(alpha = 0.16f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = widgetIcon(type),
                                    contentDescription = null,
                                    tint = accent,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = type.title,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (alreadyAdded) TextMuted else Color.White
                                )
                                Text(
                                    text = type.description,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondary,
                                    maxLines = 2
                                )
                            }
                            Text(
                                text = if (alreadyAdded) "Added" else "+ Add",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = if (alreadyAdded) TextMuted else accent
                            )
                        }
                    }
                }
            }
        }
    }
}

// ── Home Presets & Glass Polish Sheet ──

@Composable
internal fun HomePresetsDialog(
    useTransparentCards: Boolean,
    onDismiss: () -> Unit,
    onApplyPreset: (HomeHubPreset) -> Unit,
    onToggleTransparentCards: () -> Unit,
    onResetHomeToDefault: () -> Unit
) {
    HomeModalShell(
        title = "Home Presets & Style",
        accent = KoreCyan,
        testTag = "home_presets_sheet",
        onDismiss = onDismiss
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = ObsidianDeck,
                border = BorderStroke(1.dp, HairlineBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Transparent Glass Cards", style = MaterialTheme.typography.bodyMedium, color = Color.White)
                        Text("Subtle translucent finish over the Obsidian backdrop", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                    }
                    Switch(
                        checked = useTransparentCards,
                        onCheckedChange = { onToggleTransparentCards() },
                        modifier = Modifier.testTag("home_transparent_cards_switch")
                    )
                }
            }

            Text(
                text = "ONE-TAP LAYOUT PRESETS",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = KoreCyan
            )
            HomeHubPreset.entries.forEach { preset ->
                Surface(
                    onClick = { onApplyPreset(preset) },
                    shape = RoundedCornerShape(14.dp),
                    color = ObsidianDeck,
                    border = BorderStroke(1.dp, KoreCyan.copy(alpha = 0.35f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("home_preset_${preset.id}")
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text(
                            text = preset.label,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = Color.White
                        )
                        Text(
                            text = preset.subtitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                    }
                }
            }

            OutlinedButton(
                onClick = onResetHomeToDefault,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("home_reset_default_button")
            ) {
                Icon(Icons.Default.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Reset Home Layout to Default")
            }
        }
    }
}

// ── Per-Widget Options Dialog ──

@Composable
internal fun WidgetOptionsDialog(
    widget: HomeWidgetItem,
    clockPrefs: HomeClockPrefs,
    collections: List<CollectionEntity>,
    onDismiss: () -> Unit,
    onUpdateClockPrefs: (String?, Boolean?) -> Unit,
    onSetWidgetCollection: (String, String?) -> Unit,
    onOpenWeather: () -> Unit,
    onOpenCalendar: () -> Unit,
    onOpenNotes: () -> Unit
) {
    HomeModalShell(
        title = "${widget.type.title} Options",
        accent = widgetAccentColor(widget.type),
        testTag = "home_widget_options_dialog",
        onDismiss = onDismiss
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            when (widget.type) {
                HomeWidgetType.CLOCK_GREETING -> {
                    var name by remember(clockPrefs.greetingName) { mutableStateOf(clockPrefs.greetingName) }
                    OutlinedTextField(
                        value = name,
                        onValueChange = {
                            name = it
                            onUpdateClockPrefs(it, null)
                        },
                        label = { Text("Your name (optional greeting)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Use 24-hour clock", style = MaterialTheme.typography.bodyMedium, color = Color.White)
                        Switch(
                            checked = clockPrefs.use24HourClock,
                            onCheckedChange = { onUpdateClockPrefs(null, it) }
                        )
                    }
                }

                HomeWidgetType.PINNED_COLLECTION -> {
                    if (collections.isEmpty()) {
                        Text(
                            text = "No custom collections exist yet. Create one in Collections first.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    } else {
                        collections.forEach { coll ->
                            val selected = widget.collectionId == coll.id
                            Surface(
                                onClick = {
                                    onSetWidgetCollection(widget.id, coll.id)
                                    onDismiss()
                                },
                                shape = RoundedCornerShape(12.dp),
                                color = if (selected) LuminousIndigo.copy(alpha = 0.22f) else ObsidianDeck,
                                border = BorderStroke(
                                    1.dp,
                                    if (selected) LuminousIndigo else HairlineBorder
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(coll.name, color = Color.White, style = MaterialTheme.typography.bodyMedium)
                                    if (selected) {
                                        Icon(Icons.Default.Check, contentDescription = "Selected", tint = LuminousIndigo)
                                    }
                                }
                            }
                        }
                    }
                }

                HomeWidgetType.WEATHER -> {
                    Button(onClick = onOpenWeather, modifier = Modifier.fillMaxWidth()) {
                        Text("Open Full Forecast & City Picker")
                    }
                }

                HomeWidgetType.CALENDAR -> {
                    Button(onClick = onOpenCalendar, modifier = Modifier.fillMaxWidth()) {
                        Text("Open Calendar & Reminder Settings")
                    }
                }

                HomeWidgetType.QUICK_NOTES -> {
                    Button(onClick = onOpenNotes, modifier = Modifier.fillMaxWidth()) {
                        Text("Open Notes & Daily Checklist Settings")
                    }
                }

                else -> {
                    Text(
                        text = "Use the Edit Home controls to resize, reorder, or switch screen placement.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
            }
        }
    }
}
