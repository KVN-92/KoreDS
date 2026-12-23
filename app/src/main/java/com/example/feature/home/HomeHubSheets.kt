package com.example.feature.home

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Android
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckBox
import androidx.compose.material.icons.filled.CheckBoxOutlineBlank
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.local.CollectionEntity
import com.example.data.scanner.InstalledAppInfo
import com.example.feature.androidapps.rememberAndroidAppIcon
import com.example.ui.theme.AlertCrimson
import com.example.ui.theme.AndroidGreen
import com.example.ui.theme.CloudEmerald
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.HardcoreGold
import com.example.ui.theme.KoreAmber
import com.example.ui.theme.KoreCyan
import com.example.ui.theme.LuminousIndigo
import com.example.ui.theme.ObsidianDeck
import com.example.ui.theme.SlateCard
import com.example.ui.theme.SoftcoreSky
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextSecondary
import kotlin.math.roundToInt

/**
 * Shared modal host for all Home Hub interactive sheets and dialogs.
 */
@Composable
fun HomeHubSheetHost(
    hubState: HomeHubUiState,
    collections: List<CollectionEntity>,
    installedApps: List<InstalledAppInfo>,
    pinnedAndroidPackages: Set<String>,
    onDismiss: () -> Unit,
    onUpdateCityQuery: (String) -> Unit,
    onSearchCities: () -> Unit,
    onSelectCity: (WeatherCityResult) -> Unit,
    onUseGpsLocation: () -> Unit,
    onToggleWeatherUnits: () -> Unit,
    onRefreshWeather: () -> Unit,
    onSelectCalendarDate: (String) -> Unit,
    onShiftCalendarMonth: (Int) -> Unit,
    onAddReminder: (title: String, dateIso: String, timeLabel: String) -> Unit,
    onToggleReminder: (String) -> Unit,
    onDeleteReminder: (String) -> Unit,
    onClearCompletedReminders: () -> Unit,
    onSetStartWeekOnMonday: (Boolean) -> Unit,
    onSetSyncAndroidCalendar: (Boolean) -> Unit,
    onUpdateNoteText: (String) -> Unit,
    onAddChecklistItem: (String) -> Unit,
    onToggleChecklistItem: (String) -> Unit,
    onDeleteChecklistItem: (String) -> Unit,
    onResetDailyChecklist: () -> Unit,
    onSetAutoResetDailyChecklist: (Boolean) -> Unit,
    onAddWidget: (HomeWidgetType, String?) -> Unit,
    onApplyPreset: (HomeHubPreset) -> Unit,
    onToggleTransparentCards: () -> Unit,
    onResetHomeToDefault: () -> Unit,
    onUpdateClockPrefs: (String?, Boolean?) -> Unit,
    onSetWidgetCollection: (String, String?) -> Unit,
    onTogglePinAndroidApp: (InstalledAppInfo, Boolean) -> Unit,
    onOpenSheet: (HomeHubSheet) -> Unit
) {
    when (val sheet = hubState.activeSheet) {
        HomeHubSheet.None -> Unit
        HomeHubSheet.Weather -> ExpandedWeatherDialog(
            hubState = hubState,
            onDismiss = onDismiss,
            onUpdateCityQuery = onUpdateCityQuery,
            onSearchCities = onSearchCities,
            onSelectCity = onSelectCity,
            onUseGpsLocation = onUseGpsLocation,
            onToggleWeatherUnits = onToggleWeatherUnits,
            onRefreshWeather = onRefreshWeather
        )

        HomeHubSheet.Calendar -> CalendarRemindersDialog(
            hubState = hubState,
            onDismiss = onDismiss,
            onSelectDate = onSelectCalendarDate,
            onShiftMonth = onShiftCalendarMonth,
            onAddReminder = onAddReminder,
            onToggleReminder = onToggleReminder,
            onDeleteReminder = onDeleteReminder,
            onClearCompleted = onClearCompletedReminders,
            onSetStartWeekOnMonday = onSetStartWeekOnMonday,
            onSetSyncAndroidCalendar = onSetSyncAndroidCalendar
        )

        HomeHubSheet.Notes -> QuickNotesEditorDialog(
            prefs = hubState.config.notesPrefs,
            onDismiss = onDismiss,
            onUpdateNoteText = onUpdateNoteText,
            onAddChecklistItem = onAddChecklistItem,
            onToggleChecklistItem = onToggleChecklistItem,
            onDeleteChecklistItem = onDeleteChecklistItem,
            onResetDailyChecklist = onResetDailyChecklist,
            onSetAutoResetDailyChecklist = onSetAutoResetDailyChecklist
        )

        HomeHubSheet.AddWidget -> AddWidgetCatalogDialog(
            existingWidgets = hubState.config.widgets,
            collections = collections,
            onDismiss = onDismiss,
            onAddWidget = onAddWidget
        )

        HomeHubSheet.Presets -> HomePresetsDialog(
            useTransparentCards = hubState.config.useTransparentCards,
            onDismiss = onDismiss,
            onApplyPreset = {
                onApplyPreset(it)
                onDismiss()
            },
            onToggleTransparentCards = onToggleTransparentCards,
            onResetHomeToDefault = {
                onResetHomeToDefault()
                onDismiss()
            }
        )

        HomeHubSheet.AddApp -> com.example.ui.components.UnifiedAppPickerDialog(
            title = "Manage Favorite Apps",
            subtitle = "Pin utility apps or Android games to your Home Favorite Apps shelf",
            apps = installedApps,
            selectedPackages = pinnedAndroidPackages,
            onToggleApp = onTogglePinAndroidApp,
            onDismiss = onDismiss,
            defaultFilter = com.example.ui.components.UnifiedAppFilter.ALL,
            accent = AndroidGreen,
            selectedBadgeLabel = "Pinned",
            unselectedBadgeLabel = "+ Pin",
            testTag = "home_favorite_apps_picker"
        )

        is HomeHubSheet.WidgetOptions -> {
            val targetWidget = hubState.config.widgets.firstOrNull { it.id == sheet.widgetId }
            if (targetWidget == null) {
                onDismiss()
            } else {
                WidgetOptionsDialog(
                    widget = targetWidget,
                    clockPrefs = hubState.config.clockPrefs,
                    collections = collections,
                    onDismiss = onDismiss,
                    onUpdateClockPrefs = onUpdateClockPrefs,
                    onSetWidgetCollection = onSetWidgetCollection,
                    onOpenWeather = { onOpenSheet(HomeHubSheet.Weather) },
                    onOpenCalendar = { onOpenSheet(HomeHubSheet.Calendar) },
                    onOpenNotes = { onOpenSheet(HomeHubSheet.Notes) }
                )
            }
        }
    }
}

@Composable
internal fun HomeModalShell(
    title: String,
    accent: Color,
    testTag: String,
    onDismiss: () -> Unit,
    headerAction: (@Composable () -> Unit)? = null,
    content: @Composable () -> Unit
) {
    val shape = RoundedCornerShape(20.dp)
    com.example.ui.components.KoreDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = shape,
            color = Color.Transparent,
            shadowElevation = 18.dp,
            border = BorderStroke(
                width = 1.dp,
                brush = androidx.compose.ui.graphics.Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.16f),
                        accent.copy(alpha = 0.36f),
                        Color.White.copy(alpha = 0.06f)
                    )
                )
            ),
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .heightIn(max = 620.dp)
                .clip(shape)
                .background(
                    androidx.compose.ui.graphics.Brush.verticalGradient(
                        colors = listOf(
                            com.example.ui.components.KoreConsoleTokens.ModalTop,
                            com.example.ui.components.KoreConsoleTokens.ModalBottom
                        )
                    ),
                    shape
                )
                .testTag(testTag)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (headerAction != null) headerAction()
                        com.example.ui.components.KoreConsoleIconPill(
                            icon = Icons.Default.Close,
                            contentDescription = "Close",
                            onClick = onDismiss,
                            modifier = Modifier.testTag("${testTag}_close")
                        )
                    }
                }
                HorizontalDivider(color = Color.White.copy(alpha = 0.08f))
                content()
            }
        }
    }
}

// ── Expanded Weather Sheet (Hourly + 4-Day + City Search + Opt-In Coarse GPS) ──

@Composable
private fun ExpandedWeatherDialog(
    hubState: HomeHubUiState,
    onDismiss: () -> Unit,
    onUpdateCityQuery: (String) -> Unit,
    onSearchCities: () -> Unit,
    onSelectCity: (WeatherCityResult) -> Unit,
    onUseGpsLocation: () -> Unit,
    onToggleWeatherUnits: () -> Unit,
    onRefreshWeather: () -> Unit
) {
    val context = LocalContext.current
    val prefs = hubState.config.weatherPrefs
    val snapshot = prefs.cachedForecast
    val useF = prefs.effectiveUseFahrenheit()
    val unitSuffix = if (useF) "°F" else "°C"
    val windSuffix = if (useF) "mph" else "km/h"

    val locationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            onUseGpsLocation()
        }
    }

    HomeModalShell(
        title = prefs.cityName.ifBlank { "Weather Forecast" },
        accent = SoftcoreSky,
        testTag = "home_weather_sheet",
        onDismiss = onDismiss,
        headerAction = {
            Surface(
                onClick = onToggleWeatherUnits,
                shape = RoundedCornerShape(999.dp),
                color = SoftcoreSky.copy(alpha = 0.16f),
                border = BorderStroke(1.dp, SoftcoreSky.copy(alpha = 0.55f)),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("home_weather_unit_toggle")
            ) {
                Text(
                    text = if (useF) "°F" else "°C",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = SoftcoreSky,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }
            if (prefs.isLocationConfigured) {
                IconButton(
                    onClick = onRefreshWeather,
                    modifier = Modifier.testTag("home_weather_sheet_refresh")
                ) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = "Refresh forecast",
                        tint = SoftcoreSky
                    )
                }
            }
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (snapshot != null) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = ObsidianDeck,
                    border = BorderStroke(1.dp, SoftcoreSky.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = weatherConditionIcon(snapshot.weatherCode, snapshot.isDay),
                                contentDescription = null,
                                tint = SoftcoreSky,
                                modifier = Modifier.size(42.dp)
                            )
                            Column {
                                Text(
                                    text = "${snapshot.currentTemp.roundToInt()}$unitSuffix",
                                    style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.ExtraBold),
                                    color = Color.White
                                )
                                Text(
                                    text = HomeWeatherService.wmoDescription(snapshot.weatherCode),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = SoftcoreSky
                                )
                            }
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = "Feels ${snapshot.feelsLikeTemp.roundToInt()}$unitSuffix",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White
                            )
                            Text(
                                text = "Humidity ${snapshot.humidityPercent}%",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary
                            )
                            Text(
                                text = "Wind ${snapshot.windSpeed.roundToInt()} $windSuffix",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary
                            )
                        }
                    }
                }

                // 12-hour hourly strip
                if (snapshot.hourly.isNotEmpty()) {
                    Text(
                        text = "HOURLY OUTLOOK",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = SoftcoreSky
                    )
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(end = 6.dp)
                    ) {
                        items(snapshot.hourly) { hour ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = ObsidianDeck,
                                border = BorderStroke(1.dp, HairlineBorder)
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = hour.timeLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextSecondary
                                    )
                                    Icon(
                                        imageVector = weatherConditionIcon(hour.weatherCode, true),
                                        contentDescription = null,
                                        tint = SoftcoreSky,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = "${hour.tempValue.roundToInt()}°",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                        color = Color.White
                                    )
                                    if (hour.precipChance > 0) {
                                        Text(
                                            text = "${hour.precipChance}%",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = KoreCyan
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // 4-day daily forecast
                if (snapshot.daily.isNotEmpty()) {
                    Text(
                        text = "4-DAY FORECAST",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = SoftcoreSky
                    )
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = ObsidianDeck,
                        border = BorderStroke(1.dp, HairlineBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            snapshot.daily.forEach { day ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = day.dayLabel,
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = Color.White,
                                        modifier = Modifier.width(68.dp)
                                    )
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(
                                            imageVector = weatherConditionIcon(day.weatherCode, true),
                                            contentDescription = null,
                                            tint = SoftcoreSky,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = HomeWeatherService.wmoDescription(day.weatherCode),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = TextSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Text(
                                        text = "${day.maxTemp.roundToInt()}° / ${day.minTemp.roundToInt()}°",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = Color.White
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // City search + optional GPS button
            Text(
                text = "LOCATION",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = SoftcoreSky
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = hubState.citySearchQuery,
                    onValueChange = onUpdateCityQuery,
                    label = { Text("Search city (e.g. Tokyo, Seattle)") },
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("home_weather_city_input"),
                    trailingIcon = {
                        IconButton(onClick = onSearchCities) {
                            Icon(Icons.Default.Search, contentDescription = "Search city")
                        }
                    }
                )
                OutlinedButton(
                    onClick = {
                        if (HomeWeatherService.hasCoarseLocationPermission(context)) {
                            onUseGpsLocation()
                        } else {
                            locationLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
                        }
                    },
                    modifier = Modifier
                        .heightIn(min = 52.dp)
                        .testTag("home_weather_gps_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.MyLocation,
                        contentDescription = "Use current GPS location",
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("GPS")
                }
            }

            if (hubState.weatherError != null) {
                Text(
                    text = hubState.weatherError,
                    style = MaterialTheme.typography.bodySmall,
                    color = AlertCrimson
                )
            }

            if (hubState.citySearchResults.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    hubState.citySearchResults.forEach { city ->
                        Surface(
                            onClick = { onSelectCity(city) },
                            shape = RoundedCornerShape(12.dp),
                            color = ObsidianDeck,
                            border = BorderStroke(1.dp, HairlineBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = city.displayLabel,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color.White,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = "Select",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = SoftcoreSky
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

// ── Calendar & Reminders Sheet (Day-Tap Prefill + Clear Completed + Optional Android Calendar Sync) ──

@Composable
private fun CalendarRemindersDialog(
    hubState: HomeHubUiState,
    onDismiss: () -> Unit,
    onSelectDate: (String) -> Unit,
    onShiftMonth: (Int) -> Unit,
    onAddReminder: (title: String, dateIso: String, timeLabel: String) -> Unit,
    onToggleReminder: (String) -> Unit,
    onDeleteReminder: (String) -> Unit,
    onClearCompleted: () -> Unit,
    onSetStartWeekOnMonday: (Boolean) -> Unit,
    onSetSyncAndroidCalendar: (Boolean) -> Unit
) {
    val context = LocalContext.current
    val calPrefs = hubState.config.calendarPrefs
    var titleInput by remember { mutableStateOf("") }
    var timeInput by remember { mutableStateOf("") }

    val calendarPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        onSetSyncAndroidCalendar(granted)
    }

    val monthTitle = remember(hubState.displayedYear, hubState.displayedMonth) {
        HomeCalendarService.monthTitle(hubState.displayedYear, hubState.displayedMonth)
    }
    val headers = remember(calPrefs.startWeekOnMonday) {
        HomeCalendarService.weekdayHeaders(calPrefs.startWeekOnMonday)
    }
    val cells = remember(hubState.displayedYear, hubState.displayedMonth, calPrefs.startWeekOnMonday) {
        HomeCalendarService.buildMonthGridDays(
            year = hubState.displayedYear,
            month1Based = hubState.displayedMonth,
            startWeekOnMonday = calPrefs.startWeekOnMonday
        )
    }
    val hasCompleted = calPrefs.reminders.any { it.isCompleted }

    HomeModalShell(
        title = "Calendar & Reminders",
        accent = LuminousIndigo,
        testTag = "home_calendar_sheet",
        onDismiss = onDismiss
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Compact date picker strip
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = ObsidianDeck,
                border = BorderStroke(1.dp, HairlineBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = monthTitle,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = Color.White
                        )
                        Row {
                            IconButton(onClick = { onShiftMonth(-1) }) {
                                Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Previous month", tint = TextSecondary)
                            }
                            IconButton(onClick = { onShiftMonth(+1) }) {
                                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Next month", tint = TextSecondary)
                            }
                        }
                    }
                    Row(modifier = Modifier.fillMaxWidth()) {
                        headers.forEach { d ->
                            Text(
                                text = d,
                                style = MaterialTheme.typography.labelSmall,
                                color = TextMuted,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    cells.chunked(7).forEach { week ->
                        Row(modifier = Modifier.fillMaxWidth()) {
                            week.forEach { cell ->
                                val selected = cell.dateIso == hubState.selectedCalendarDateIso
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(
                                            when {
                                                selected -> KoreCyan.copy(alpha = 0.28f)
                                                cell.isToday -> LuminousIndigo.copy(alpha = 0.25f)
                                                else -> Color.Transparent
                                            }
                                        )
                                        .clickable { onSelectDate(cell.dateIso) }
                                        .padding(vertical = 6.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = cell.dayOfMonth.toString(),
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = if (selected || cell.isToday) FontWeight.Bold else FontWeight.Normal
                                        ),
                                        color = if (cell.inCurrentMonth) Color.White else TextMuted.copy(alpha = 0.45f)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Add Reminder prefilled with selected date
            Text(
                text = "ADD REMINDER FOR ${HomeCalendarService.formatShortDateLabel(hubState.selectedCalendarDateIso).uppercase()}",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = KoreCyan,
                modifier = Modifier.testTag("home_calendar_selected_date_label")
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = titleInput,
                    onValueChange = { titleInput = it },
                    label = { Text("Reminder title") },
                    singleLine = true,
                    modifier = Modifier
                        .weight(1.6f)
                        .testTag("home_calendar_reminder_input")
                )
                OutlinedTextField(
                    value = timeInput,
                    onValueChange = { timeInput = it },
                    label = { Text("Time") },
                    placeholder = { Text("7:00 PM") },
                    singleLine = true,
                    modifier = Modifier.weight(0.9f)
                )
            }
            Button(
                onClick = {
                    onAddReminder(titleInput, hubState.selectedCalendarDateIso, timeInput)
                    titleInput = ""
                    timeInput = ""
                },
                enabled = titleInput.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = LuminousIndigo),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("home_calendar_save_reminder")
            ) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Add Reminder")
            }

            // Reminders list
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "KOREDS REMINDERS (${calPrefs.reminders.size})",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = TextSecondary
                )
                if (hasCompleted) {
                    OutlinedButton(
                        onClick = onClearCompleted,
                        modifier = Modifier.testTag("home_calendar_sheet_clear_completed")
                    ) {
                        Text("Clear Completed", color = AlertCrimson)
                    }
                }
            }

            if (calPrefs.reminders.isEmpty()) {
                Text(
                    text = "No reminders saved yet.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMuted
                )
            } else {
                calPrefs.reminders.forEach { reminder ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = ObsidianDeck,
                        border = BorderStroke(1.dp, HairlineBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onToggleReminder(reminder.id) }
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = if (reminder.isCompleted) Icons.Default.CheckBox else Icons.Default.CheckBoxOutlineBlank,
                                contentDescription = null,
                                tint = if (reminder.isCompleted) CloudEmerald else LuminousIndigo
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = reminder.title,
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        textDecoration = if (reminder.isCompleted) TextDecoration.LineThrough else TextDecoration.None
                                    ),
                                    color = if (reminder.isCompleted) TextMuted else Color.White
                                )
                                Text(
                                    text = buildString {
                                        append(HomeCalendarService.formatShortDateLabel(reminder.dateIso))
                                        if (reminder.timeLabel.isNotBlank()) {
                                            append(" · ")
                                            append(reminder.timeLabel)
                                        }
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextMuted
                                )
                            }
                            IconButton(onClick = { onDeleteReminder(reminder.id) }) {
                                Icon(Icons.Default.DeleteOutline, contentDescription = "Delete reminder", tint = TextMuted)
                            }
                        }
                    }
                }
            }

            HorizontalDivider(color = HairlineBorder)
            // Settings switches: Monday start + Optional Android Calendar Sync
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Start week on Monday", style = MaterialTheme.typography.bodyMedium, color = Color.White)
                    Text("Default is Sunday start", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                }
                Switch(
                    checked = calPrefs.startWeekOnMonday,
                    onCheckedChange = onSetStartWeekOnMonday,
                    modifier = Modifier.testTag("home_calendar_monday_switch")
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Sync Android Calendar", style = MaterialTheme.typography.bodyMedium, color = Color.White)
                    Text(
                        "Optional read-only view of your next 14 days",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted
                    )
                }
                Switch(
                    checked = calPrefs.syncAndroidCalendar && hubState.isCalendarPermissionGranted,
                    onCheckedChange = { wantSync ->
                        if (!wantSync) {
                            onSetSyncAndroidCalendar(false)
                        } else if (HomeCalendarService.hasCalendarPermission(context)) {
                            onSetSyncAndroidCalendar(true)
                        } else {
                            calendarPermissionLauncher.launch(Manifest.permission.READ_CALENDAR)
                        }
                    },
                    modifier = Modifier.testTag("home_calendar_android_sync_switch")
                )
            }
        }
    }
}

// ── Quick Notes & Daily Checklist Editor (with Optional Morning Auto-Reset) ──

@Composable
private fun QuickNotesEditorDialog(
    prefs: HomeNotesPrefs,
    onDismiss: () -> Unit,
    onUpdateNoteText: (String) -> Unit,
    onAddChecklistItem: (String) -> Unit,
    onToggleChecklistItem: (String) -> Unit,
    onDeleteChecklistItem: (String) -> Unit,
    onResetDailyChecklist: () -> Unit,
    onSetAutoResetDailyChecklist: (Boolean) -> Unit
) {
    var taskInput by remember { mutableStateOf("") }

    HomeModalShell(
        title = "Quick Notes & Checklist",
        accent = KoreAmber,
        testTag = "home_notes_sheet",
        onDismiss = onDismiss
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedTextField(
                value = prefs.noteText,
                onValueChange = onUpdateNoteText,
                label = { Text("Scratchpad note") },
                minLines = 3,
                maxLines = 6,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("home_notes_text_input")
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = taskInput,
                    onValueChange = { taskInput = it },
                    label = { Text("New checklist task") },
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("home_notes_task_input")
                )
                Button(
                    onClick = {
                        onAddChecklistItem(taskInput)
                        taskInput = ""
                    },
                    enabled = taskInput.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = KoreAmber, contentColor = Color.Black),
                    modifier = Modifier
                        .heightIn(min = 52.dp)
                        .testTag("home_notes_task_add")
                ) {
                    Text("Add", fontWeight = FontWeight.Bold)
                }
            }

            if (prefs.checklist.isNotEmpty()) {
                prefs.checklist.forEach { item ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = ObsidianDeck,
                        border = BorderStroke(1.dp, HairlineBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onToggleChecklistItem(item.id) }
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = if (item.isDone) Icons.Default.CheckBox else Icons.Default.CheckBoxOutlineBlank,
                                contentDescription = null,
                                tint = if (item.isDone) CloudEmerald else KoreAmber
                            )
                            Text(
                                text = item.text,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    textDecoration = if (item.isDone) TextDecoration.LineThrough else TextDecoration.None
                                ),
                                color = if (item.isDone) TextMuted else Color.White,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(onClick = { onDeleteChecklistItem(item.id) }) {
                                Icon(Icons.Default.DeleteOutline, contentDescription = "Delete task", tint = TextMuted)
                            }
                        }
                    }
                }
            }

            HorizontalDivider(color = HairlineBorder)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Auto-uncheck tasks each morning", style = MaterialTheme.typography.bodyMedium, color = Color.White)
                    Text("Fresh daily checklist every new calendar day", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                }
                Switch(
                    checked = prefs.autoResetDailyChecklist,
                    onCheckedChange = onSetAutoResetDailyChecklist,
                    modifier = Modifier.testTag("home_notes_morning_reset_switch")
                )
            }
            if (prefs.checklist.any { it.isDone }) {
                OutlinedButton(
                    onClick = onResetDailyChecklist,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Uncheck All Tasks Now")
                }
            }
        }
    }
}

// Catalog, Presets, and Widget Options dialogs live in HomeHubCatalogSheets.kt
