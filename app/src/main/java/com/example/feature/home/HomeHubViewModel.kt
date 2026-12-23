package com.example.feature.home

import android.content.Context
import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.di.AppContainer
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

sealed interface HomeHubSheet {
    data object None : HomeHubSheet
    data object Weather : HomeHubSheet
    data object Calendar : HomeHubSheet
    data object Notes : HomeHubSheet
    data object AddWidget : HomeHubSheet
    data object Presets : HomeHubSheet
    data object AddApp : HomeHubSheet
    data class WidgetOptions(val widgetId: String) : HomeHubSheet
}

@Immutable
data class HomeUndoBanner(
    val message: String,
    val previousConfig: HomeHubConfig,
    val id: Long = System.currentTimeMillis()
)

@Immutable
data class HomeHubUiState(
    val config: HomeHubConfig = HomeHubConfig.DEFAULT,
    val isEditMode: Boolean = false,
    val isCompanionHubPinned: Boolean = false,
    val isLoadingWeather: Boolean = false,
    val weatherError: String? = null,
    val citySearchQuery: String = "",
    val citySearchResults: List<WeatherCityResult> = emptyList(),
    val isSearchingCities: Boolean = false,
    val deviceCalendarEvents: List<DeviceCalendarEvent> = emptyList(),
    val isCalendarPermissionGranted: Boolean = false,
    val selectedCalendarDateIso: String = HomeCalendarService.todayIso(),
    val displayedYear: Int = HomeCalendarService.currentYearMonth().first,
    val displayedMonth: Int = HomeCalendarService.currentYearMonth().second,
    val activeSheet: HomeHubSheet = HomeHubSheet.None,
    val undoBanner: HomeUndoBanner? = null
)

/**
 * Owns all Home Bento Hub customization, Weather (Open-Meteo + optional coarse GPS),
 * Mini Calendar & Reminders (+ optional Android Calendar sync), Quick Notes & Daily Checklist,
 * and Companion Hub pin-lock state.
 */
class HomeHubViewModel(
    private val container: AppContainer,
    private val weatherService: HomeWeatherService = HomeWeatherService(container.networkProvider.apiClient)
) : ViewModel() {

    private val preferences = container.preferences
    private val appContext = container.appContext

    private val _uiState = MutableStateFlow(
        HomeHubUiState(
            isCalendarPermissionGranted = HomeCalendarService.hasCalendarPermission(appContext)
        )
    )
    val uiState: StateFlow<HomeHubUiState> = _uiState.asStateFlow()

    private var citySearchJob: Job? = null
    private var weatherFetchJob: Job? = null
    private var undoDismissJob: Job? = null
    private var initialRefreshDone = false

    init {
        viewModelScope.launch {
            preferences.settingsFlow
                .map { it.homeHubConfigJson }
                .distinctUntilChanged()
                .collect { rawJson ->
                    val parsed = HomeHubConfig.fromJson(rawJson)
                    val (checkedConfig, didReset) = applyMorningChecklistResetIfNeeded(parsed)
                    _uiState.update { it.copy(config = checkedConfig) }
                    if (didReset) {
                        persistConfig(checkedConfig)
                    }
                    if (!initialRefreshDone) {
                        initialRefreshDone = true
                        if (checkedConfig.weatherPrefs.isLocationConfigured &&
                            HomeWeatherService.isForecastStale(checkedConfig.weatherPrefs.cachedForecast)
                        ) {
                            refreshWeather(force = false)
                        }
                        if (checkedConfig.calendarPrefs.syncAndroidCalendar) {
                            refreshDeviceCalendar(appContext)
                        }
                    }
                }
        }

        // Periodic 30-minute Weather auto-refresh ticker while app is alive
        viewModelScope.launch {
            while (true) {
                delay(5L * 60L * 1000L)
                val cfg = _uiState.value.config
                val (checkedConfig, didReset) = applyMorningChecklistResetIfNeeded(cfg)
                if (didReset) {
                    updateAndPersist { checkedConfig }
                }
                if (cfg.weatherPrefs.isLocationConfigured &&
                    HomeWeatherService.isForecastStale(cfg.weatherPrefs.cachedForecast)
                ) {
                    refreshWeather(force = false)
                }
            }
        }
    }

    fun onHostResumed(context: Context = appContext) {
        val current = _uiState.value.config
        val (checkedConfig, didReset) = applyMorningChecklistResetIfNeeded(current)
        if (didReset) {
            updateAndPersist { checkedConfig }
        }
        val calGranted = HomeCalendarService.hasCalendarPermission(context)
        _uiState.update { it.copy(isCalendarPermissionGranted = calGranted) }
        if (current.calendarPrefs.syncAndroidCalendar && calGranted) {
            refreshDeviceCalendar(context)
        }
        if (current.weatherPrefs.isLocationConfigured &&
            HomeWeatherService.isForecastStale(current.weatherPrefs.cachedForecast)
        ) {
            refreshWeather(force = false)
        }
    }

    // ── Edit Mode, Sheets & Companion Pin Lock ──

    fun setEditMode(enabled: Boolean) {
        _uiState.update { it.copy(isEditMode = enabled) }
    }

    fun toggleEditMode() {
        _uiState.update { it.copy(isEditMode = !it.isEditMode) }
    }

    fun toggleCompanionHubPinned() {
        _uiState.update { it.copy(isCompanionHubPinned = !it.isCompanionHubPinned) }
    }

    fun setCompanionHubPinned(pinned: Boolean) {
        _uiState.update { it.copy(isCompanionHubPinned = pinned) }
    }

    fun openSheet(sheet: HomeHubSheet) {
        _uiState.update { it.copy(activeSheet = sheet, weatherError = null) }
        if (sheet == HomeHubSheet.Weather) {
            val prefs = _uiState.value.config.weatherPrefs
            if (prefs.isLocationConfigured && HomeWeatherService.isForecastStale(prefs.cachedForecast)) {
                refreshWeather(force = false)
            }
        } else if (sheet == HomeHubSheet.Calendar) {
            refreshDeviceCalendar(appContext)
        }
    }

    fun closeSheet() {
        _uiState.update { it.copy(activeSheet = HomeHubSheet.None) }
    }

    // ── Bento Widget Layout Operations ──

    fun addWidget(
        type: HomeWidgetType,
        collectionId: String? = null,
        targetOverride: HomeWidgetScreenTarget? = null
    ) {
        updateAndPersist { cfg ->
            if (!type.allowMultiple && cfg.widgets.any { it.type == type }) {
                return@updateAndPersist cfg
            }
            val newItem = HomeWidgetItem(
                id = "w_${type.id.lowercase()}_${UUID.randomUUID().toString().take(6)}",
                typeId = type.id,
                sizeId = type.defaultSize.id,
                targetId = (targetOverride ?: type.defaultTarget).id,
                collectionId = collectionId
            )
            cfg.copy(widgets = cfg.widgets + newItem)
        }
    }

    fun removeWidget(widgetId: String) {
        val current = _uiState.value.config
        if (current.widgets.size <= 1) return
        val removed = current.widgets.firstOrNull { it.id == widgetId } ?: return
        updateAndPersist { cfg ->
            if (cfg.widgets.size <= 1) return@updateAndPersist cfg
            cfg.copy(widgets = cfg.widgets.filterNot { it.id == widgetId })
        }
        showUndoBanner("Removed ${removed.type.title}", current)
    }

    fun moveWidget(widgetId: String, delta: Int) {
        if (delta == 0) return
        updateAndPersist { cfg ->
            val list = cfg.widgets.toMutableList()
            val index = list.indexOfFirst { it.id == widgetId }
            if (index < 0) return@updateAndPersist cfg
            val targetIdx = (index + delta).coerceIn(0, list.lastIndex)
            if (targetIdx == index) return@updateAndPersist cfg
            val item = list.removeAt(index)
            list.add(targetIdx, item)
            cfg.copy(widgets = list)
        }
    }

    fun cycleWidgetSize(widgetId: String) {
        updateAndPersist { cfg ->
            cfg.copy(
                widgets = cfg.widgets.map { w ->
                    if (w.id == widgetId) w.copy(sizeId = w.size.next().id) else w
                }
            )
        }
    }

    fun cycleWidgetTarget(widgetId: String) {
        updateAndPersist { cfg ->
            cfg.copy(
                widgets = cfg.widgets.map { w ->
                    if (w.id == widgetId) w.copy(targetId = w.target.next().id) else w
                }
            )
        }
    }

    fun setWidgetCollection(widgetId: String, collectionId: String?) {
        updateAndPersist { cfg ->
            cfg.copy(
                widgets = cfg.widgets.map { w ->
                    if (w.id == widgetId) w.copy(collectionId = collectionId) else w
                }
            )
        }
    }

    fun toggleTransparentCards() {
        updateAndPersist { cfg ->
            cfg.copy(useTransparentCards = !cfg.useTransparentCards)
        }
    }

    fun setTransparentCards(enabled: Boolean) {
        updateAndPersist { cfg ->
            cfg.copy(useTransparentCards = enabled)
        }
    }

    fun applyPreset(preset: HomeHubPreset) {
        val previous = _uiState.value.config
        updateAndPersist { cfg ->
            preset.applyPreservingUserData(cfg)
        }
        showUndoBanner("Applied ${preset.label}", previous)
    }

    fun resetToDefault() {
        val previous = _uiState.value.config
        updateAndPersist { cfg ->
            HomeHubPreset.BALANCED_HUB.applyPreservingUserData(cfg)
                .copy(useTransparentCards = false)
        }
        showUndoBanner("Reset Home layout", previous)
    }

    fun undoLastEdit() {
        val banner = _uiState.value.undoBanner ?: return
        undoDismissJob?.cancel()
        _uiState.update { it.copy(config = banner.previousConfig, undoBanner = null) }
        persistConfig(banner.previousConfig)
    }

    fun dismissUndoBanner() {
        undoDismissJob?.cancel()
        _uiState.update { it.copy(undoBanner = null) }
    }

    private fun showUndoBanner(message: String, previousConfig: HomeHubConfig) {
        undoDismissJob?.cancel()
        val banner = HomeUndoBanner(message = message, previousConfig = previousConfig)
        _uiState.update { it.copy(undoBanner = banner) }
        undoDismissJob = viewModelScope.launch {
            delay(5_000L)
            _uiState.update { current ->
                if (current.undoBanner?.id == banner.id) current.copy(undoBanner = null) else current
            }
        }
    }

    // ── Clock & Greeting Prefs ──

    fun updateClockPrefs(greetingName: String? = null, use24HourClock: Boolean? = null) {
        updateAndPersist { cfg ->
            cfg.copy(
                clockPrefs = cfg.clockPrefs.copy(
                    greetingName = greetingName?.trim() ?: cfg.clockPrefs.greetingName,
                    use24HourClock = use24HourClock ?: cfg.clockPrefs.use24HourClock
                )
            )
        }
    }

    // ── Weather (Open-Meteo + Opt-In Coarse GPS) ──

    fun updateCitySearchQuery(query: String) {
        _uiState.update { it.copy(citySearchQuery = query, weatherError = null) }
        citySearchJob?.cancel()
        val trimmed = query.trim()
        if (trimmed.length < 2) {
            _uiState.update { it.copy(citySearchResults = emptyList(), isSearchingCities = false) }
            return
        }
        citySearchJob = viewModelScope.launch {
            delay(320L)
            searchWeatherCities(trimmed)
        }
    }

    fun searchWeatherCities(query: String = _uiState.value.citySearchQuery) {
        val trimmed = query.trim()
        if (trimmed.length < 2) return
        citySearchJob?.cancel()
        citySearchJob = viewModelScope.launch {
            _uiState.update { it.copy(isSearchingCities = true, weatherError = null) }
            weatherService.searchCities(trimmed)
                .onSuccess { results ->
                    _uiState.update {
                        it.copy(
                            citySearchResults = results,
                            isSearchingCities = false,
                            weatherError = if (results.isEmpty()) "No cities matched \"$trimmed\"." else null
                        )
                    }
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(
                            isSearchingCities = false,
                            weatherError = err.localizedMessage ?: "City lookup failed."
                        )
                    }
                }
        }
    }

    fun selectWeatherCity(city: WeatherCityResult) {
        val label = city.displayLabel.ifBlank { city.name }
        updateAndPersist { cfg ->
            cfg.copy(
                weatherPrefs = cfg.weatherPrefs.copy(
                    cityName = label,
                    latitude = city.latitude,
                    longitude = city.longitude
                )
            )
        }
        _uiState.update {
            it.copy(
                citySearchQuery = "",
                citySearchResults = emptyList(),
                weatherError = null
            )
        }
        refreshWeather(force = true)
    }

    fun useGpsLocation(context: Context = appContext) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingWeather = true, weatherError = null) }
            weatherService.resolveCoarseLocation(context)
                .onSuccess { resolved ->
                    updateAndPersist { cfg ->
                        cfg.copy(
                            weatherPrefs = cfg.weatherPrefs.copy(
                                cityName = resolved.cityName,
                                latitude = resolved.latitude,
                                longitude = resolved.longitude
                            )
                        )
                    }
                    refreshWeather(force = true)
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(
                            isLoadingWeather = false,
                            weatherError = err.localizedMessage ?: "Could not read location."
                        )
                    }
                }
        }
    }

    fun toggleWeatherUnits() {
        val currentUseF = _uiState.value.config.weatherPrefs.effectiveUseFahrenheit()
        val nextUseF = !currentUseF
        updateAndPersist { cfg ->
            cfg.copy(
                weatherPrefs = cfg.weatherPrefs.copy(useFahrenheitOverride = nextUseF)
            )
        }
        if (_uiState.value.config.weatherPrefs.isLocationConfigured) {
            refreshWeather(force = true)
        }
    }

    fun refreshWeather(force: Boolean = true) {
        val prefs = _uiState.value.config.weatherPrefs
        val lat = prefs.latitude ?: return
        val lon = prefs.longitude ?: return
        if (!force && !HomeWeatherService.isForecastStale(prefs.cachedForecast)) return

        weatherFetchJob?.cancel()
        weatherFetchJob = viewModelScope.launch {
            _uiState.update { it.copy(isLoadingWeather = true, weatherError = null) }
            val useF = prefs.effectiveUseFahrenheit()
            weatherService.fetchForecast(
                latitude = lat,
                longitude = lon,
                cityName = prefs.cityName,
                useFahrenheit = useF
            ).onSuccess { snapshot ->
                updateAndPersist { cfg ->
                    cfg.copy(weatherPrefs = cfg.weatherPrefs.copy(cachedForecast = snapshot))
                }
                _uiState.update { it.copy(isLoadingWeather = false, weatherError = null) }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isLoadingWeather = false,
                        weatherError = err.localizedMessage ?: "Could not refresh forecast."
                    )
                }
            }
        }
    }

    // ── Mini Calendar, KoreDS Reminders & Opt-In Android Calendar Sync ──

    fun selectCalendarDate(dateIso: String) {
        _uiState.update { it.copy(selectedCalendarDateIso = dateIso) }
    }

    fun selectCalendarDateAndOpenSheet(dateIso: String) {
        _uiState.update {
            it.copy(
                selectedCalendarDateIso = dateIso,
                activeSheet = HomeHubSheet.Calendar
            )
        }
        refreshDeviceCalendar(appContext)
    }

    fun shiftCalendarMonth(deltaMonths: Int) {
        _uiState.update { state ->
            val (nextY, nextM) = HomeCalendarService.shiftYearMonth(
                year = state.displayedYear,
                month1Based = state.displayedMonth,
                deltaMonths = deltaMonths
            )
            state.copy(displayedYear = nextY, displayedMonth = nextM)
        }
    }

    fun addCalendarReminder(title: String, dateIso: String, timeLabel: String = "") {
        val cleanTitle = title.trim()
        if (cleanTitle.isBlank()) return
        val cleanDate = dateIso.trim().ifBlank { HomeCalendarService.todayIso() }
        val reminder = HomeCalendarReminder(
            id = UUID.randomUUID().toString(),
            title = cleanTitle,
            dateIso = cleanDate,
            timeLabel = timeLabel.trim(),
            isCompleted = false
        )
        updateAndPersist { cfg ->
            val updated = (cfg.calendarPrefs.reminders + reminder)
                .sortedWith(compareBy<HomeCalendarReminder> { it.isCompleted }.thenBy { it.dateIso }.thenBy { it.timeLabel })
            cfg.copy(calendarPrefs = cfg.calendarPrefs.copy(reminders = updated))
        }
    }

    fun toggleCalendarReminder(reminderId: String) {
        updateAndPersist { cfg ->
            val updated = cfg.calendarPrefs.reminders.map { r ->
                if (r.id == reminderId) r.copy(isCompleted = !r.isCompleted) else r
            }
            cfg.copy(calendarPrefs = cfg.calendarPrefs.copy(reminders = updated))
        }
    }

    fun deleteCalendarReminder(reminderId: String) {
        updateAndPersist { cfg ->
            val updated = cfg.calendarPrefs.reminders.filterNot { it.id == reminderId }
            cfg.copy(calendarPrefs = cfg.calendarPrefs.copy(reminders = updated))
        }
    }

    fun clearCompletedReminders() {
        updateAndPersist { cfg ->
            val updated = cfg.calendarPrefs.reminders.filterNot { it.isCompleted }
            cfg.copy(calendarPrefs = cfg.calendarPrefs.copy(reminders = updated))
        }
    }

    fun setStartWeekOnMonday(enabled: Boolean) {
        updateAndPersist { cfg ->
            cfg.copy(calendarPrefs = cfg.calendarPrefs.copy(startWeekOnMonday = enabled))
        }
    }

    fun setSyncAndroidCalendar(enabled: Boolean, context: Context = appContext) {
        updateAndPersist { cfg ->
            cfg.copy(calendarPrefs = cfg.calendarPrefs.copy(syncAndroidCalendar = enabled))
        }
        if (enabled) {
            refreshDeviceCalendar(context)
        } else {
            _uiState.update { it.copy(deviceCalendarEvents = emptyList()) }
        }
    }

    fun refreshDeviceCalendar(context: Context = appContext) {
        val granted = HomeCalendarService.hasCalendarPermission(context)
        _uiState.update { it.copy(isCalendarPermissionGranted = granted) }
        if (!granted || !_uiState.value.config.calendarPrefs.syncAndroidCalendar) {
            _uiState.update { it.copy(deviceCalendarEvents = emptyList()) }
            return
        }
        viewModelScope.launch {
            val events = HomeCalendarService.readUpcomingAndroidEvents(context, daysAhead = 14)
            _uiState.update { it.copy(deviceCalendarEvents = events) }
        }
    }

    // ── Quick Notes & Daily Checklist ──

    fun updateQuickNoteText(text: String) {
        updateAndPersist { cfg ->
            cfg.copy(notesPrefs = cfg.notesPrefs.copy(noteText = text))
        }
    }

    fun addDailyChecklistItem(text: String) {
        val clean = text.trim()
        if (clean.isBlank()) return
        val item = HomeChecklistItem(
            id = UUID.randomUUID().toString(),
            text = clean,
            isDone = false
        )
        updateAndPersist { cfg ->
            cfg.copy(notesPrefs = cfg.notesPrefs.copy(checklist = cfg.notesPrefs.checklist + item))
        }
    }

    fun toggleDailyChecklistItem(itemId: String) {
        updateAndPersist { cfg ->
            val updated = cfg.notesPrefs.checklist.map { item ->
                if (item.id == itemId) item.copy(isDone = !item.isDone) else item
            }
            cfg.copy(notesPrefs = cfg.notesPrefs.copy(checklist = updated))
        }
    }

    fun deleteDailyChecklistItem(itemId: String) {
        updateAndPersist { cfg ->
            val updated = cfg.notesPrefs.checklist.filterNot { it.id == itemId }
            cfg.copy(notesPrefs = cfg.notesPrefs.copy(checklist = updated))
        }
    }

    fun resetDailyChecklist() {
        val today = HomeCalendarService.todayIso()
        updateAndPersist { cfg ->
            val unchecked = cfg.notesPrefs.checklist.map { it.copy(isDone = false) }
            cfg.copy(
                notesPrefs = cfg.notesPrefs.copy(
                    checklist = unchecked,
                    lastResetDateIso = today
                )
            )
        }
    }

    fun setAutoResetDailyChecklist(enabled: Boolean) {
        val today = HomeCalendarService.todayIso()
        updateAndPersist { cfg ->
            cfg.copy(
                notesPrefs = cfg.notesPrefs.copy(
                    autoResetDailyChecklist = enabled,
                    lastResetDateIso = if (enabled && cfg.notesPrefs.lastResetDateIso.isBlank()) {
                        today
                    } else {
                        cfg.notesPrefs.lastResetDateIso
                    }
                )
            )
        }
    }

    // ── Internal Persistence ──

    private fun updateAndPersist(transform: (HomeHubConfig) -> HomeHubConfig) {
        val updated = transform(_uiState.value.config)
        _uiState.update { it.copy(config = updated) }
        persistConfig(updated)
    }

    private fun persistConfig(config: HomeHubConfig) {
        viewModelScope.launch {
            val encoded = HomeHubConfig.toJson(config)
            if (encoded.isNotBlank()) {
                preferences.setHomeHubConfigJson(encoded)
            }
        }
    }

    companion object {
        /**
         * Pure helper for morning auto-reset of the Daily Checklist.
         * If [HomeNotesPrefs.autoResetDailyChecklist] is enabled and the date rolled over
         * past [HomeNotesPrefs.lastResetDateIso], all checklist tasks are unchecked.
         */
        fun applyMorningChecklistResetIfNeeded(
            config: HomeHubConfig,
            todayIso: String = HomeCalendarService.todayIso()
        ): Pair<HomeHubConfig, Boolean> {
            val notes = config.notesPrefs
            if (!notes.autoResetDailyChecklist) return config to false
            if (notes.lastResetDateIso == todayIso) return config to false
            if (notes.lastResetDateIso.isBlank()) {
                return config.copy(notesPrefs = notes.copy(lastResetDateIso = todayIso)) to true
            }
            val resetList = notes.checklist.map { it.copy(isDone = false) }
            val changed = resetList != notes.checklist || notes.lastResetDateIso != todayIso
            return config.copy(
                notesPrefs = notes.copy(
                    checklist = resetList,
                    lastResetDateIso = todayIso
                )
            ) to changed
        }
    }
}
