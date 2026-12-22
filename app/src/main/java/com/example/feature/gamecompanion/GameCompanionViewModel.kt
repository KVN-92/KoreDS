package com.example.feature.gamecompanion

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.di.AppContainer
import com.example.data.local.GameEntity
import com.example.data.remote.RaAchievementItem
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.UUID

@Immutable
data class GameCompanionUiState(
    val activeSessionGame: GameEntity? = null,
    val previewGame: GameEntity? = null,
    val isLivePreviewOpen: Boolean = false,
    val isLiveSessionActive: Boolean = false,
    val sessionElapsedMs: Long = 0L,
    val profilesByGameId: Map<String, GameCompanionProfile> = emptyMap(),
    val speedrunState: SpeedrunLiveState = SpeedrunLiveState(),
    val isManualOledDimmed: Boolean = false,
    val isOverlayMinimizedToPill: Boolean = false,
    val activeWalkthroughEngine: WalkthroughSearchEngine = WalkthroughSearchEngine.GOOGLE,
    val raAutoRefreshEnabled: Boolean = false,
    val isRaRefreshing: Boolean = false,
    val activeRaAchievements: List<RaAchievementItem> = emptyList(),
    val studioSelectedGameId: String? = null,
    val globalTweaks: CompanionTweaksConfig = CompanionTweaksConfig.DEFAULT,
    val shortcutsConfig: SpeedrunShortcutsConfig = SpeedrunShortcutsConfig.DEFAULT,
    val shortcutCapture: ShortcutCaptureUiState = ShortcutCaptureUiState(),
    val pendingImportPreview: SpeedrunImportPreview? = null,
    val companionNotice: String? = null,
    val recentQuickApps: List<String> = emptyList(),
    val recentWalkthroughQueries: List<String> = emptyList()
) {
    val displayedGame: GameEntity?
        get() = when {
            isLiveSessionActive && activeSessionGame != null -> activeSessionGame
            isLivePreviewOpen && previewGame != null -> previewGame
            else -> activeSessionGame ?: previewGame
        }

    fun profileFor(gameId: String?): GameCompanionProfile {
        if (gameId.isNullOrBlank()) return GameCompanionProfile(gameId = "")
        return profilesByGameId[gameId] ?: GameCompanionProfile(gameId = gameId)
    }

    fun effectiveTweaksFor(gameId: String?): CompanionTweaksConfig =
        CompanionTweaksResolver.effectiveFor(globalTweaks, profileFor(gameId))
}

/**
 * Owns the In-Game Companion lifecycle:
 * - Active single-screen game session clock (1s tick)
 * - Pro LiveSplit & Simple Casual Lap speedrun engine, signed start offsets, Skip/Undo/PB logic,
 *   .lss/.json/.csv import preview & export
 * - Custom Speedrun Shortcuts (controller buttons, LS/RS analog directions, 2-input chords, USB/BT keyboard)
 * - Global & Per-Game Override Companion Tweaks + Playstyle Presets
 * - Multi-page Notes, Checklists, Trophies pins, Quick Apps order/recents, Guide Bookmarks & Vitals
 */
class GameCompanionViewModel(
    private val container: AppContainer
) : ViewModel() {

    private val repository = container.gameCompanionRepository
    private val preferences = container.preferences
    private val statusBus = container.statusBus
    private val shortcutController = SpeedrunShortcutController()

    private val _activeSessionGame = MutableStateFlow<GameEntity?>(null)
    private val _previewGame = MutableStateFlow<GameEntity?>(null)
    private val _isLivePreviewOpen = MutableStateFlow(false)
    private val _isLiveSessionActive = MutableStateFlow(false)
    private val _sessionElapsedMs = MutableStateFlow(0L)
    private val _speedrunState = MutableStateFlow(SpeedrunLiveState())
    private val _isManualOledDimmed = MutableStateFlow(false)
    private val _isOverlayMinimizedToPill = MutableStateFlow(false)
    private val _activeWalkthroughEngine = MutableStateFlow(WalkthroughSearchEngine.GOOGLE)
    private val _raAutoRefreshEnabled = MutableStateFlow(false)
    private val _isRaRefreshing = MutableStateFlow(false)
    private val _activeRaAchievements = MutableStateFlow<List<RaAchievementItem>>(emptyList())
    private val _studioSelectedGameId = MutableStateFlow<String?>(null)
    private val _globalTweaks = MutableStateFlow(CompanionTweaksConfig.DEFAULT)
    private val _shortcutsConfig = MutableStateFlow(SpeedrunShortcutsConfig.DEFAULT)
    private val _pendingImportPreview = MutableStateFlow<SpeedrunImportPreview?>(null)
    private val _companionNotice = MutableStateFlow<String?>(null)
    private val _recentQuickApps = MutableStateFlow<List<String>>(emptyList())
    private val _recentWalkthroughQueries = MutableStateFlow<List<String>>(emptyList())

    private var sessionStartMs: Long = 0L
    private var sessionClockJob: Job? = null

    private var speedrunRunStartRealtimeMs: Long = 0L
    private var speedrunAccumulatedMs: Long = 0L
    private var speedrunTickJob: Job? = null

    val profilesByGameId: StateFlow<Map<String, GameCompanionProfile>> =
        repository.observeAllProfiles().stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = emptyMap()
        )

    private val sessionSliceFlow = combine(
        _activeSessionGame,
        _previewGame,
        _isLivePreviewOpen,
        _isLiveSessionActive,
        _sessionElapsedMs
    ) { active, preview, previewOpen, liveActive, elapsed ->
        SessionSlice(active, preview, previewOpen, liveActive, elapsed)
    }

    private val controlsSliceFlow = combine(
        _speedrunState,
        _isManualOledDimmed,
        _isOverlayMinimizedToPill,
        _activeWalkthroughEngine,
        _studioSelectedGameId
    ) { speedrun, dimmed, minimized, engine, studioGameId ->
        ControlsSlice(speedrun, dimmed, minimized, engine, studioGameId)
    }

    private val raAndExtrasSliceFlow = combine(
        _raAutoRefreshEnabled,
        _isRaRefreshing,
        _activeRaAchievements,
        _pendingImportPreview,
        _companionNotice
    ) { autoRefresh, refreshing, achievements, preview, notice ->
        RaExtrasSlice(autoRefresh, refreshing, achievements, preview, notice)
    }

    private val tweaksAndShortcutsSliceFlow = combine(
        _globalTweaks,
        _shortcutsConfig,
        shortcutController.captureState,
        _recentQuickApps,
        _recentWalkthroughQueries
    ) { tweaks, shortcuts, capture, recentApps, recentQueries ->
        TweaksShortcutsSlice(tweaks, shortcuts, capture, recentApps, recentQueries)
    }

    val uiState: StateFlow<GameCompanionUiState> = combine(
        sessionSliceFlow,
        profilesByGameId,
        controlsSliceFlow,
        raAndExtrasSliceFlow,
        tweaksAndShortcutsSliceFlow
    ) { session, profiles, controls, raExtras, tweaksSlice ->
        GameCompanionUiState(
            activeSessionGame = session.activeSessionGame,
            previewGame = session.previewGame,
            isLivePreviewOpen = session.isLivePreviewOpen,
            isLiveSessionActive = session.isLiveSessionActive,
            sessionElapsedMs = session.sessionElapsedMs,
            profilesByGameId = profiles,
            speedrunState = controls.speedrunState,
            isManualOledDimmed = controls.isManualOledDimmed,
            isOverlayMinimizedToPill = controls.isOverlayMinimizedToPill,
            activeWalkthroughEngine = controls.activeWalkthroughEngine,
            raAutoRefreshEnabled = raExtras.autoRefreshEnabled,
            isRaRefreshing = raExtras.isRefreshing,
            activeRaAchievements = raExtras.achievements,
            studioSelectedGameId = controls.studioSelectedGameId,
            globalTweaks = tweaksSlice.globalTweaks,
            shortcutsConfig = tweaksSlice.shortcutsConfig,
            shortcutCapture = tweaksSlice.shortcutCapture,
            pendingImportPreview = raExtras.pendingImportPreview,
            companionNotice = raExtras.companionNotice,
            recentQuickApps = tweaksSlice.recentQuickApps,
            recentWalkthroughQueries = tweaksSlice.recentWalkthroughQueries
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = GameCompanionUiState()
    )

    init {
        viewModelScope.launch {
            preferences.settingsFlow.collect { s ->
                val loadedTweaks = if (s.companionTweaksJson.isNotBlank()) {
                    CompanionTweaksConfig.fromJson(s.companionTweaksJson)
                } else {
                    // Seed cleanly from existing legacy preferences on first load
                    CompanionTweaksConfig.DEFAULT.copy(
                        speedrun = SpeedrunTweaks(
                            showCentiseconds = s.speedrunShowCentiseconds,
                            splitHaptics = s.speedrunSplitHaptics
                        ),
                        trophies = TrophiesTweaks(
                            refreshIntervalSec = if (s.companionRaAutoRefresh) 60 else 0
                        ),
                        guides = GuidesTweaks(
                            defaultEngineId = WalkthroughSearchEngine.fromId(s.walkthroughSearchEngine).id
                        )
                    )
                }
                _globalTweaks.value = loadedTweaks
                _shortcutsConfig.value = SpeedrunShortcutsConfig.fromJson(s.speedrunShortcutsJson)
                _activeWalkthroughEngine.value = WalkthroughSearchEngine.fromId(loadedTweaks.guides.defaultEngineId)
                _raAutoRefreshEnabled.value = loadedTweaks.trophies.refreshIntervalSec > 0 || s.companionRaAutoRefresh
            }
        }
    }

    // ── Session & Live Preview Lifecycle ──

    fun startLiveSession(game: GameEntity) {
        _activeSessionGame.value = game
        _isLiveSessionActive.value = true
        _isManualOledDimmed.value = false
        _isOverlayMinimizedToPill.value = false
        if (_speedrunState.value.gameId != game.id) {
            resetSpeedrunImmediate(game.id)
        }
        startSessionClock()
    }

    fun endLiveSession() {
        _isLiveSessionActive.value = false
        _isManualOledDimmed.value = false
        _isOverlayMinimizedToPill.value = false
        shortcutController.clearMatcherState()
        stopSessionClock()
        if (_speedrunState.value.status == SpeedrunRunStatus.RUNNING) {
            pauseSpeedrun()
        }
    }

    fun openLivePreview(game: GameEntity) {
        _previewGame.value = game
        _studioSelectedGameId.value = game.id
        _isLivePreviewOpen.value = true
        _isManualOledDimmed.value = false
        if (_speedrunState.value.gameId != game.id) {
            resetSpeedrunImmediate(game.id)
        }
        startSessionClock()
    }

    fun closeLivePreview() {
        _isLivePreviewOpen.value = false
        _isManualOledDimmed.value = false
        shortcutController.clearMatcherState()
        if (!_isLiveSessionActive.value) {
            stopSessionClock()
            if (_speedrunState.value.status == SpeedrunRunStatus.RUNNING) {
                pauseSpeedrun()
            }
        }
    }

    fun selectStudioGame(gameId: String?) {
        _studioSelectedGameId.value = gameId
    }

    fun setManualOledDimmed(dimmed: Boolean) {
        _isManualOledDimmed.value = dimmed
    }

    fun setOverlayMinimizedToPill(minimized: Boolean) {
        _isOverlayMinimizedToPill.value = minimized
    }

    fun postCompanionNotice(message: String) {
        _companionNotice.value = message
    }

    fun dismissCompanionNotice() {
        _companionNotice.value = null
    }

    // ── Deep Per-Widget Tweaks (Global + Per-Game Override + Presets) ──

    fun updateGlobalTweaks(transform: (CompanionTweaksConfig) -> CompanionTweaksConfig) {
        val updated = transform(_globalTweaks.value)
        persistGlobalTweaks(updated)
    }

    fun applyPlaystylePreset(preset: CompanionPlaystylePreset) {
        val updated = preset.applyTo(_globalTweaks.value)
        persistGlobalTweaks(updated)
        statusBus.postInline("game_companion", "Applied ${preset.label} preset ✓")
    }

    fun resetTweaksCategory(category: CompanionSettingsCategory, gameId: String? = null) {
        if (gameId != null && uiState.value.profileFor(gameId).tweaksOverride != null) {
            updateEffectiveTweaks(gameId) { it.resetCategory(category) }
            postCompanionNotice("Reset ${category.label} for this game")
            return
        }
        val updated = _globalTweaks.value.resetCategory(category)
        persistGlobalTweaks(updated)
        statusBus.postInline("game_companion", "Reset ${category.label} to defaults ✓")
    }

    fun setGameTweaksOverrideEnabled(gameId: String, enabled: Boolean) {
        viewModelScope.launch {
            repository.updateProfile(gameId) { current ->
                current.copy(
                    tweaksOverride = if (enabled) {
                        current.tweaksOverride ?: _globalTweaks.value
                    } else {
                        null
                    }
                )
            }
        }
    }

    fun updateEffectiveTweaks(gameId: String?, transform: (CompanionTweaksConfig) -> CompanionTweaksConfig) {
        val profile = uiState.value.profileFor(gameId)
        if (!gameId.isNullOrBlank() && profile.tweaksOverride != null) {
            val next = transform(profile.tweaksOverride)
            viewModelScope.launch {
                repository.updateProfile(gameId) { it.copy(tweaksOverride = next) }
            }
        } else {
            updateGlobalTweaks(transform)
        }
    }

    private fun persistGlobalTweaks(updated: CompanionTweaksConfig) {
        _globalTweaks.value = updated
        _activeWalkthroughEngine.value = WalkthroughSearchEngine.fromId(updated.guides.defaultEngineId)
        _raAutoRefreshEnabled.value = updated.trophies.refreshIntervalSec > 0
        viewModelScope.launch {
            preferences.setCompanionTweaksJson(updated.toJson())
            // Keep legacy keys in sync for backup v2 compatibility
            preferences.setSpeedrunShowCentiseconds(updated.speedrun.showCentiseconds)
            preferences.setSpeedrunSplitHaptics(updated.speedrun.splitHaptics)
            preferences.setWalkthroughSearchEngine(updated.guides.defaultEngineId)
            preferences.setCompanionRaAutoRefresh(updated.trophies.refreshIntervalSec > 0)
        }
    }

    // ── Speedrun Shortcuts & External Keyboard Capture / Dispatch ──

    val isCapturingShortcut: Boolean
        get() = shortcutController.captureState.value.activeAction != null

    fun setExternalKeyboardConnected(connected: Boolean) {
        shortcutController.setExternalKeyboardConnected(connected)
    }

    fun updateShortcutsConfig(transform: (SpeedrunShortcutsConfig) -> SpeedrunShortcutsConfig) {
        val next = transform(_shortcutsConfig.value)
        _shortcutsConfig.value = next
        viewModelScope.launch { preferences.setSpeedrunShortcutsJson(next.toJson()) }
    }

    fun startShortcutCapture(action: SpeedrunShortcutAction) = shortcutController.startCapture(action)

    fun cancelShortcutCapture() = shortcutController.cancelCapture()

    fun dismissShortcutConflict() = shortcutController.dismissConflict()

    fun feedCapturedInputToken(token: SpeedrunInputToken): Boolean = shortcutController.feedCapturedToken(token)

    fun commitCapturedShortcut() {
        val updated = shortcutController.commitCapturedBinding(_shortcutsConfig.value) ?: return
        _shortcutsConfig.value = updated
        viewModelScope.launch { preferences.setSpeedrunShortcutsJson(updated.toJson()) }
        statusBus.postInline("game_companion", "Saved Speedrun shortcut ✓")
    }

    fun saveConflictingShortcutAnyway() {
        val updated = shortcutController.confirmSaveConflictAnyway(_shortcutsConfig.value) ?: return
        _shortcutsConfig.value = updated
        viewModelScope.launch { preferences.setSpeedrunShortcutsJson(updated.toJson()) }
        statusBus.postInline("game_companion", "Saved Speedrun shortcut ✓")
    }

    fun clearShortcutBinding(action: SpeedrunShortcutAction) {
        updateShortcutsConfig { it.withBinding(action, SpeedrunShortcutBinding.UNASSIGNED) }
    }

    fun dispatchLiveSpeedrunKeyEvent(
        gameId: String,
        keyCode: Int,
        action: Int,
        repeatCount: Int,
        nowMs: Long = System.currentTimeMillis()
    ): Boolean {
        val matched = shortcutController.matchKeyEvent(
            keyCode = keyCode,
            action = action,
            repeatCount = repeatCount,
            config = _shortcutsConfig.value,
            nowMs = nowMs
        ) ?: return false
        executeSpeedrunShortcutAction(gameId, matched)
        return true
    }

    fun dispatchLiveSpeedrunAnalogAxes(
        gameId: String,
        leftX: Float,
        leftY: Float,
        rightX: Float,
        rightY: Float,
        nowMs: Long = System.currentTimeMillis()
    ): Boolean {
        val matched = shortcutController.matchAnalogAxes(
            leftX = leftX,
            leftY = leftY,
            rightX = rightX,
            rightY = rightY,
            config = _shortcutsConfig.value,
            nowMs = nowMs
        ) ?: return false
        executeSpeedrunShortcutAction(gameId, matched)
        return true
    }

    fun executeSpeedrunShortcutAction(gameId: String, action: SpeedrunShortcutAction) {
        val state = _speedrunState.value
        val simpleMode = uiState.value.effectiveTweaksFor(gameId).speedrun.simpleMode
        when (action) {
            SpeedrunShortcutAction.SPLIT -> {
                when (state.status) {
                    SpeedrunRunStatus.IDLE, SpeedrunRunStatus.FINISHED -> startSpeedrun(gameId)
                    SpeedrunRunStatus.PAUSED -> startSpeedrun(gameId)
                    SpeedrunRunStatus.RUNNING -> recordSpeedrunSplit(gameId)
                }
            }
            SpeedrunShortcutAction.UNDO -> if (!simpleMode) undoLastSpeedrunSplit()
            SpeedrunShortcutAction.SKIP -> if (!simpleMode) skipSpeedrunSegment(gameId)
            SpeedrunShortcutAction.PAUSE -> {
                if (state.status == SpeedrunRunStatus.RUNNING) pauseSpeedrun()
                else if (state.status == SpeedrunRunStatus.PAUSED) startSpeedrun(gameId)
            }
            SpeedrunShortcutAction.RESET -> requestResetSpeedrun(gameId)
        }
    }

    // ── Walkthrough / Trophies Legacy-Compatible Helpers ──

    fun setWalkthroughEngine(engine: WalkthroughSearchEngine, persistDefault: Boolean = false) {
        _activeWalkthroughEngine.value = engine
        if (persistDefault) {
            updateGlobalTweaks { it.copy(guides = it.guides.copy(defaultEngineId = engine.id)) }
        }
    }

    fun setRaAutoRefreshEnabled(enabled: Boolean) {
        _raAutoRefreshEnabled.value = enabled
        updateGlobalTweaks {
            it.copy(trophies = it.trophies.copy(refreshIntervalSec = if (enabled) 60 else 0))
        }
    }

    fun updateActiveRaAchievements(items: List<RaAchievementItem>, isRefreshing: Boolean = false) {
        _activeRaAchievements.value = items
        _isRaRefreshing.value = isRefreshing
    }

    fun setRaRefreshing(refreshing: Boolean) {
        _isRaRefreshing.value = refreshing
    }

    private fun startSessionClock() {
        sessionClockJob?.cancel()
        sessionStartMs = System.currentTimeMillis()
        _sessionElapsedMs.value = 0L
        sessionClockJob = viewModelScope.launch {
            while (isActive) {
                delay(1_000L)
                _sessionElapsedMs.value = (System.currentTimeMillis() - sessionStartMs).coerceAtLeast(0L)
            }
        }
    }

    private fun stopSessionClock() {
        sessionClockJob?.cancel()
        sessionClockJob = null
    }

    // ── Per-Game Tab & Profile Customization ──

    fun toggleWidget(gameId: String, widget: GameCompanionWidget) {
        viewModelScope.launch {
            repository.updateProfile(gameId) { current ->
                val nextWidgets = CompanionProfileRules.toggleWidget(current.enabledWidgets, widget)
                val addedSpeedrun = widget == GameCompanionWidget.SPEEDRUN &&
                    GameCompanionWidget.SPEEDRUN in nextWidgets &&
                    current.speedrunSplits.isEmpty()
                current.copy(
                    enabledWidgets = nextWidgets,
                    speedrunSplits = if (addedSpeedrun) {
                        CompanionProfileRules.defaultStarterSpeedrunSplits()
                    } else {
                        current.speedrunSplits
                    }
                )
            }
        }
    }

    fun moveWidget(gameId: String, fromIndex: Int, toIndex: Int) {
        viewModelScope.launch {
            repository.updateProfile(gameId) { current ->
                current.copy(
                    enabledWidgets = CompanionProfileRules.moveWidget(current.enabledWidgets, fromIndex, toIndex)
                )
            }
        }
    }

    fun copyLayoutFromGame(sourceGameId: String, targetGameId: String, sourceTitle: String) {
        if (sourceGameId == targetGameId) return
        viewModelScope.launch {
            repository.copyLayout(sourceGameId, targetGameId)
            statusBus.postInline("game_companion", "Copied tab layout from $sourceTitle ✓")
        }
    }

    fun resetGameToHomeOnly(gameId: String) {
        viewModelScope.launch {
            repository.resetProfileToHomeOnly(gameId)
            statusBus.postInline("game_companion", "Reset companion to Home tab only ✓")
        }
    }

    // ── Trophies Pins ──

    fun togglePinnedAchievement(gameId: String, achievementId: Int) {
        viewModelScope.launch {
            repository.updateProfile(gameId) { current ->
                val next = if (achievementId in current.pinnedAchievementIds) {
                    current.pinnedAchievementIds - achievementId
                } else {
                    current.pinnedAchievementIds + achievementId
                }
                current.copy(pinnedAchievementIds = next)
            }
        }
    }

    // ── Notes (Multi-Page) & Checklists ──

    fun updateNotesText(gameId: String, text: String) {
        viewModelScope.launch {
            repository.updateProfile(gameId) { it.copy(notesText = text) }
        }
    }

    fun appendNoteSnippet(gameId: String, snippet: String) {
        viewModelScope.launch {
            repository.updateProfile(gameId) { current ->
                current.copy(notesText = appendWithLineBreak(current.notesText, snippet))
            }
        }
    }

    fun addNotePage(gameId: String, title: String) {
        val clean = title.trim().ifBlank { return }
        viewModelScope.launch {
            repository.updateProfile(gameId) { current ->
                val page = CompanionNotePage(id = UUID.randomUUID().toString(), title = clean, body = "")
                current.copy(notePages = current.notePages + page)
            }
        }
    }

    fun renameNotePage(gameId: String, pageId: String, newTitle: String) {
        val clean = newTitle.trim().ifBlank { return }
        viewModelScope.launch {
            repository.updateProfile(gameId) { current ->
                current.copy(
                    notePages = current.notePages.map { p -> if (p.id == pageId) p.copy(title = clean) else p }
                )
            }
        }
    }

    fun deleteNotePage(gameId: String, pageId: String) {
        viewModelScope.launch {
            repository.updateProfile(gameId) { current ->
                current.copy(notePages = current.notePages.filterNot { it.id == pageId })
            }
        }
    }

    fun updateNotePageBody(gameId: String, pageId: String, body: String) {
        viewModelScope.launch {
            repository.updateProfile(gameId) { current ->
                current.copy(
                    notePages = current.notePages.map { p -> if (p.id == pageId) p.copy(body = body) else p }
                )
            }
        }
    }

    fun appendNotePageSnippet(gameId: String, pageId: String, snippet: String) {
        viewModelScope.launch {
            repository.updateProfile(gameId) { current ->
                current.copy(
                    notePages = current.notePages.map { p ->
                        if (p.id == pageId) p.copy(body = appendWithLineBreak(p.body, snippet)) else p
                    }
                )
            }
        }
    }

    fun addChecklistItem(gameId: String, text: String) {
        val clean = text.trim()
        if (clean.isBlank()) return
        viewModelScope.launch {
            repository.updateProfile(gameId) { current ->
                current.copy(
                    checklist = current.checklist + CompanionChecklistItem(
                        id = UUID.randomUUID().toString(),
                        text = clean,
                        isChecked = false
                    )
                )
            }
        }
    }

    fun toggleChecklistItem(gameId: String, itemId: String) {
        viewModelScope.launch {
            repository.updateProfile(gameId) { current ->
                current.copy(
                    checklist = current.checklist.map { item ->
                        if (item.id == itemId) item.copy(isChecked = !item.isChecked) else item
                    }
                )
            }
        }
    }

    fun deleteChecklistItem(gameId: String, itemId: String) {
        viewModelScope.launch {
            repository.updateProfile(gameId) { current ->
                current.copy(checklist = current.checklist.filterNot { it.id == itemId })
            }
        }
    }

    fun resetAllChecklistItems(gameId: String) {
        viewModelScope.launch {
            repository.updateProfile(gameId) { current ->
                current.copy(checklist = current.checklist.map { it.copy(isChecked = false) })
            }
            postCompanionNotice("All checklist items reset")
        }
    }

    fun buildNotesExportMarkdown(gameTitle: String, profile: GameCompanionProfile): String = buildString {
        appendLine("# $gameTitle — Companion Notes")
        appendLine()
        if (profile.notesText.isNotBlank()) {
            appendLine("## Main Notes")
            appendLine(profile.notesText.trim())
            appendLine()
        }
        profile.notePages.forEach { page ->
            appendLine("## ${page.title}")
            appendLine(page.body.trim())
            appendLine()
        }
        if (profile.checklist.isNotEmpty()) {
            appendLine("## Checklist")
            profile.checklist.forEach { item ->
                val mark = if (item.isChecked) "x" else " "
                appendLine("- [$mark] ${item.text}")
            }
        }
    }

    private fun appendWithLineBreak(existing: String, snippet: String): String = when {
        existing.isBlank() -> snippet
        existing.endsWith("\n") || existing.endsWith(" ") -> "$existing$snippet"
        else -> "$existing\n$snippet"
    }

    // ── Quick Apps & Guides Bookmarks / History ──

    fun addPinnedApp(gameId: String, packageName: String) {
        val clean = packageName.trim()
        if (clean.isBlank()) return
        viewModelScope.launch {
            repository.updateProfile(gameId) { current ->
                if (clean in current.pinnedAppPackages) current
                else current.copy(pinnedAppPackages = current.pinnedAppPackages + clean)
            }
        }
    }

    fun removePinnedApp(gameId: String, packageName: String) {
        viewModelScope.launch {
            repository.updateProfile(gameId) { current ->
                current.copy(pinnedAppPackages = current.pinnedAppPackages.filterNot { it == packageName })
            }
        }
    }

    fun movePinnedApp(gameId: String, fromIndex: Int, toIndex: Int) {
        viewModelScope.launch {
            repository.updateProfile(gameId) { current ->
                val list = current.pinnedAppPackages
                if (fromIndex !in list.indices || toIndex !in list.indices || fromIndex == toIndex) {
                    return@updateProfile current
                }
                val mutable = list.toMutableList()
                val item = mutable.removeAt(fromIndex)
                mutable.add(toIndex, item)
                current.copy(pinnedAppPackages = mutable)
            }
        }
    }

    fun recordQuickAppLaunch(packageName: String) {
        val clean = packageName.trim()
        if (clean.isBlank()) return
        _recentQuickApps.value = (listOf(clean) + _recentQuickApps.value.filterNot { it == clean }).take(5)
    }

    fun addGuideBookmark(gameId: String, title: String, url: String) {
        val cleanTitle = title.trim()
        val rawUrl = url.trim()
        if (cleanTitle.isBlank() || rawUrl.isBlank()) return
        val normalizedUrl = if (rawUrl.startsWith("http://") || rawUrl.startsWith("https://")) {
            rawUrl
        } else {
            "https://$rawUrl"
        }
        viewModelScope.launch {
            repository.updateProfile(gameId) { current ->
                val item = CompanionGuideBookmark(
                    id = UUID.randomUUID().toString(),
                    title = cleanTitle,
                    url = normalizedUrl
                )
                current.copy(guideBookmarks = current.guideBookmarks + item)
            }
        }
    }

    fun deleteGuideBookmark(gameId: String, bookmarkId: String) {
        viewModelScope.launch {
            repository.updateProfile(gameId) { current ->
                current.copy(guideBookmarks = current.guideBookmarks.filterNot { it.id == bookmarkId })
            }
        }
    }

    fun recordWalkthroughSearch(query: String) {
        val clean = query.trim()
        if (clean.isBlank()) return
        _recentWalkthroughQueries.value = (listOf(clean) + _recentWalkthroughQueries.value.filterNot {
            it.equals(clean, ignoreCase = true)
        }).take(8)
    }

    fun clearWalkthroughHistory() {
        _recentWalkthroughQueries.value = emptyList()
    }

    // ── Speedrun Metadata, Splits CRUD & Bidirectional Import/Export ──

    fun ensureStarterSplits(gameId: String) {
        viewModelScope.launch {
            repository.updateProfile(gameId) { current ->
                if (current.speedrunSplits.isEmpty()) {
                    current.copy(speedrunSplits = CompanionProfileRules.defaultStarterSpeedrunSplits())
                } else {
                    current
                }
            }
        }
    }

    fun updateSpeedrunMetadata(gameId: String, gameName: String, categoryName: String, offsetMs: Long) {
        viewModelScope.launch {
            repository.updateProfile(gameId) { current ->
                current.copy(
                    speedrunGameName = gameName.trim(),
                    speedrunCategoryName = categoryName.trim().ifBlank { "Any%" },
                    speedrunOffsetMs = offsetMs
                )
            }
        }
    }

    fun addSpeedrunSplit(gameId: String, name: String) {
        val clean = name.trim()
        if (clean.isBlank()) return
        viewModelScope.launch {
            repository.updateProfile(gameId) { current ->
                val base = current.speedrunSplits.ifEmpty { CompanionProfileRules.defaultStarterSpeedrunSplits() }
                current.copy(
                    speedrunSplits = base + SpeedrunSplit(
                        id = UUID.randomUUID().toString(),
                        name = clean
                    )
                )
            }
        }
    }

    fun renameSpeedrunSplit(gameId: String, splitId: String, newName: String) {
        val clean = newName.trim()
        if (clean.isBlank()) return
        viewModelScope.launch {
            repository.updateProfile(gameId) { current ->
                current.copy(
                    speedrunSplits = current.speedrunSplits.map { s ->
                        if (s.id == splitId) s.copy(name = clean) else s
                    }
                )
            }
        }
    }

    fun updateSpeedrunSplitDetails(
        gameId: String,
        splitId: String,
        name: String,
        pbSplitTimeMs: Long?,
        bestSegmentMs: Long?
    ) {
        val clean = name.trim()
        if (clean.isBlank()) return
        viewModelScope.launch {
            repository.updateProfile(gameId) { current ->
                val updatedSplits = current.speedrunSplits.map { s ->
                    if (s.id == splitId) {
                        s.copy(name = clean, pbSplitTimeMs = pbSplitTimeMs, bestSegmentMs = bestSegmentMs)
                    } else {
                        s
                    }
                }
                val derivedTotalPb = updatedSplits.lastOrNull()?.pbSplitTimeMs ?: current.speedrunPbMs
                current.copy(
                    speedrunSplits = updatedSplits,
                    speedrunPbMs = derivedTotalPb
                )
            }
        }
    }

    fun deleteSpeedrunSplit(gameId: String, splitId: String) {
        viewModelScope.launch {
            repository.updateProfile(gameId) { current ->
                val remaining = current.speedrunSplits.filterNot { it.id == splitId }
                current.copy(
                    speedrunSplits = remaining,
                    speedrunPbMs = remaining.lastOrNull()?.pbSplitTimeMs
                )
            }
        }
    }

    fun moveSpeedrunSplit(gameId: String, fromIndex: Int, toIndex: Int) {
        viewModelScope.launch {
            repository.updateProfile(gameId) { current ->
                val list = current.speedrunSplits
                if (fromIndex !in list.indices || toIndex !in list.indices || fromIndex == toIndex) {
                    return@updateProfile current
                }
                val mutable = list.toMutableList()
                val item = mutable.removeAt(fromIndex)
                mutable.add(toIndex, item)
                current.copy(speedrunSplits = mutable)
            }
        }
    }

    fun prepareSpeedrunImport(rawContent: String, fileName: String?, fallbackGameName: String) {
        val result = SpeedrunFileCodec.parseImport(rawContent, fileName, fallbackGameName)
        result.onSuccess { preview ->
            _pendingImportPreview.value = preview
        }.onFailure { err ->
            postCompanionNotice("Import failed: ${err.message ?: "Invalid file"}")
        }
    }

    fun dismissSpeedrunImportPreview() {
        _pendingImportPreview.value = null
    }

    fun applySpeedrunImportPreview(gameId: String) {
        val preview = _pendingImportPreview.value ?: return
        _pendingImportPreview.value = null
        val imported = preview.runData
        resetSpeedrunImmediate(gameId)
        viewModelScope.launch {
            repository.updateProfile(gameId) { current ->
                current.copy(
                    speedrunGameName = imported.gameName,
                    speedrunCategoryName = imported.categoryName.ifBlank { "Any%" },
                    speedrunOffsetMs = imported.offsetMs,
                    speedrunSplits = imported.segments,
                    speedrunPbMs = imported.personalBestTotalMs,
                    speedrunAttempts = imported.attemptCount.coerceAtLeast(current.speedrunAttempts)
                )
            }
            postCompanionNotice("Imported ${imported.segments.size} splits (${preview.format.label})")
        }
    }

    fun buildSpeedrunExportPayload(
        gameId: String,
        fallbackGameName: String,
        format: SpeedrunExportFormat
    ): Pair<String, String> {
        val profile = uiState.value.profileFor(gameId)
        val runData = profile.toSpeedrunRunData(fallbackGameName)
        val liveSplits = if (_speedrunState.value.gameId == gameId) {
            _speedrunState.value.recordedSplits
        } else {
            emptyList()
        }
        val fileName = SpeedrunFileCodec.suggestedFileName(runData, format)
        val body = SpeedrunFileCodec.serializeExport(runData, format, liveSplits)
        return fileName to body
    }

    // ── Live Timer Controls (Pro LiveSplit + Simple Casual Lap Mode) ──

    fun startSpeedrun(gameId: String) {
        val current = _speedrunState.value
        if (current.gameId == gameId && current.status == SpeedrunRunStatus.RUNNING) return

        if (current.gameId == gameId && current.status == SpeedrunRunStatus.PAUSED) {
            speedrunRunStartRealtimeMs = System.currentTimeMillis()
            _speedrunState.value = current.copy(status = SpeedrunRunStatus.RUNNING)
            startSpeedrunTicker()
            return
        }

        val profile = uiState.value.profileFor(gameId)
        val simpleMode = uiState.value.effectiveTweaksFor(gameId).speedrun.simpleMode
        val startOffsetMs = if (simpleMode) 0L else profile.speedrunOffsetMs

        speedrunAccumulatedMs = startOffsetMs
        speedrunRunStartRealtimeMs = System.currentTimeMillis()
        _speedrunState.value = SpeedrunLiveState(
            gameId = gameId,
            status = SpeedrunRunStatus.RUNNING,
            elapsedMs = startOffsetMs,
            currentSplitIndex = 0,
            recordedSplits = emptyList(),
            pendingPbSave = null,
            lastAutoSavedPb = null,
            simpleLaps = emptyList(),
            showResetConfirmDialog = false
        )
        startSpeedrunTicker()
        if (!simpleMode) {
            viewModelScope.launch {
                repository.updateProfile(gameId) { p ->
                    val splits = p.speedrunSplits.ifEmpty { CompanionProfileRules.defaultStarterSpeedrunSplits() }
                    p.copy(
                        speedrunSplits = splits,
                        speedrunAttempts = p.speedrunAttempts + 1
                    )
                }
            }
        }
    }

    fun pauseSpeedrun() {
        val current = _speedrunState.value
        if (current.status != SpeedrunRunStatus.RUNNING) return
        val nowElapsed = currentLiveSpeedrunElapsedMs()
        speedrunAccumulatedMs = nowElapsed
        stopSpeedrunTicker()
        _speedrunState.value = current.copy(
            status = SpeedrunRunStatus.PAUSED,
            elapsedMs = nowElapsed
        )
    }

    fun recordSpeedrunSplit(gameId: String): SpeedrunRecordedSplit? {
        val current = _speedrunState.value
        if (current.gameId != gameId || current.status != SpeedrunRunStatus.RUNNING) return null
        val simpleMode = uiState.value.effectiveTweaksFor(gameId).speedrun.simpleMode
        val nowElapsed = currentLiveSpeedrunElapsedMs()

        if (simpleMode) {
            _speedrunState.value = SpeedrunEngine.recordSimpleLap(current, nowElapsed)
            return null
        }

        val profile = uiState.value.profileFor(gameId)
        val splits = profile.speedrunSplits.ifEmpty { CompanionProfileRules.defaultStarterSpeedrunSplits() }
        val next = SpeedrunEngine.recordSplit(
            splits = splits,
            state = current,
            elapsedMs = nowElapsed,
            previousPbMs = profile.speedrunPbMs
        )
        _speedrunState.value = next

        if (next.status == SpeedrunRunStatus.FINISHED) {
            speedrunAccumulatedMs = nowElapsed
            stopSpeedrunTicker()
            val attemptId = profile.speedrunAttempts.coerceAtLeast(1)
            val autoSaved = next.lastAutoSavedPb
            if (autoSaved != null) {
                // Faster than PB (or first completed run): auto-save PB, Best Segments & history
                viewModelScope.launch {
                    repository.updateProfile(gameId) { p ->
                        val base = p.speedrunSplits.ifEmpty { splits }
                        p.copy(
                            speedrunSplits = SpeedrunEngine.applySavedPbToSplits(base, next.recordedSplits, attemptId),
                            speedrunPbMs = autoSaved.finalTimeMs
                        )
                    }
                }
            } else {
                // Slower than existing PB: save any Gold Best Segments & history now, ask before overwriting PB
                viewModelScope.launch {
                    repository.updateProfile(gameId) { p ->
                        val base = p.speedrunSplits.ifEmpty { splits }
                        p.copy(
                            speedrunSplits = SpeedrunEngine.applyBestSegmentsOnly(base, next.recordedSplits, attemptId)
                        )
                    }
                }
            }
        }
        return next.recordedSplits.lastOrNull()
    }

    fun skipSpeedrunSegment(gameId: String) {
        val current = _speedrunState.value
        if (current.gameId != gameId) return
        val profile = uiState.value.profileFor(gameId)
        val splits = profile.speedrunSplits.ifEmpty { CompanionProfileRules.defaultStarterSpeedrunSplits() }
        _speedrunState.value = SpeedrunEngine.skipSegment(splits, current)
    }

    fun undoLastSpeedrunSplit() {
        val current = _speedrunState.value
        if (current.recordedSplits.isEmpty()) return
        val wasFinished = current.status == SpeedrunRunStatus.FINISHED
        val next = SpeedrunEngine.undoLastSplit(current)
        _speedrunState.value = next
        if (wasFinished) {
            speedrunRunStartRealtimeMs = System.currentTimeMillis()
            startSpeedrunTicker()
        }
    }

    fun requestResetSpeedrun(gameId: String) {
        val current = _speedrunState.value
        if (current.isRunInProgress) {
            _speedrunState.value = current.copy(showResetConfirmDialog = true)
        } else {
            resetSpeedrunImmediate(gameId)
        }
    }

    fun dismissResetSpeedrunDialog() {
        _speedrunState.value = _speedrunState.value.copy(showResetConfirmDialog = false)
    }

    fun confirmResetSpeedrun(gameId: String) {
        resetSpeedrunImmediate(gameId)
    }

    private fun resetSpeedrunImmediate(gameId: String?) {
        stopSpeedrunTicker()
        speedrunAccumulatedMs = 0L
        speedrunRunStartRealtimeMs = 0L
        _speedrunState.value = SpeedrunLiveState(gameId = gameId)
    }

    fun dismissAutoSavedPbBanner() {
        _speedrunState.value = _speedrunState.value.copy(lastAutoSavedPb = null)
    }

    fun confirmSaveNewPb(gameId: String) {
        val current = _speedrunState.value
        val prompt = current.pendingPbSave ?: return
        _speedrunState.value = current.copy(pendingPbSave = null)
        viewModelScope.launch {
            repository.updateProfile(gameId) { profile ->
                val base = profile.speedrunSplits.ifEmpty { CompanionProfileRules.defaultStarterSpeedrunSplits() }
                val attemptId = profile.speedrunAttempts.coerceAtLeast(1)
                profile.copy(
                    speedrunSplits = SpeedrunEngine.applySavedPbToSplits(base, current.recordedSplits, attemptId),
                    speedrunPbMs = prompt.finalTimeMs
                )
            }
            postCompanionNotice("Updated Personal Best")
        }
    }

    fun declineSaveNewPb(gameId: String) {
        val current = _speedrunState.value
        _speedrunState.value = current.copy(pendingPbSave = null)
        // Best segments were already preserved; ensure nothing is lost
        viewModelScope.launch {
            repository.updateProfile(gameId) { profile ->
                val base = profile.speedrunSplits.ifEmpty { CompanionProfileRules.defaultStarterSpeedrunSplits() }
                profile.copy(
                    speedrunSplits = SpeedrunEngine.applyBestSegmentsOnly(base, current.recordedSplits, attemptId = 0)
                )
            }
        }
    }

    fun promoteSimpleLapsToSplits(gameId: String, switchToProMode: Boolean = true) {
        val laps = _speedrunState.value.simpleLaps
        if (laps.isEmpty()) return
        val promoted = SpeedrunEngine.promoteSimpleLapsToSplits(laps)
        val totalMs = laps.last().cumulativeMs
        viewModelScope.launch {
            repository.updateProfile(gameId) { current ->
                current.copy(
                    speedrunSplits = promoted,
                    speedrunPbMs = totalMs,
                    speedrunAttempts = (current.speedrunAttempts + 1).coerceAtLeast(1)
                )
            }
            if (switchToProMode) {
                updateEffectiveTweaks(gameId) { it.copy(speedrun = it.speedrun.copy(simpleMode = false)) }
            }
            resetSpeedrunImmediate(gameId)
            postCompanionNotice("Saved ${promoted.size} laps as Pro splits ✓")
        }
    }

    private fun currentLiveSpeedrunElapsedMs(): Long {
        val delta = (System.currentTimeMillis() - speedrunRunStartRealtimeMs).coerceAtLeast(0L)
        return speedrunAccumulatedMs + delta
    }

    private fun startSpeedrunTicker() {
        speedrunTickJob?.cancel()
        speedrunTickJob = viewModelScope.launch {
            while (isActive) {
                delay(33L)
                val current = _speedrunState.value
                if (current.status != SpeedrunRunStatus.RUNNING) break
                _speedrunState.value = current.copy(elapsedMs = currentLiveSpeedrunElapsedMs())
            }
        }
    }

    private fun stopSpeedrunTicker() {
        speedrunTickJob?.cancel()
        speedrunTickJob = null
    }

    override fun onCleared() {
        stopSessionClock()
        stopSpeedrunTicker()
        super.onCleared()
    }

    private data class SessionSlice(
        val activeSessionGame: GameEntity?,
        val previewGame: GameEntity?,
        val isLivePreviewOpen: Boolean,
        val isLiveSessionActive: Boolean,
        val sessionElapsedMs: Long
    )

    private data class ControlsSlice(
        val speedrunState: SpeedrunLiveState,
        val isManualOledDimmed: Boolean,
        val isOverlayMinimizedToPill: Boolean,
        val activeWalkthroughEngine: WalkthroughSearchEngine,
        val studioSelectedGameId: String?
    )

    private data class RaExtrasSlice(
        val autoRefreshEnabled: Boolean,
        val isRefreshing: Boolean,
        val achievements: List<RaAchievementItem>,
        val pendingImportPreview: SpeedrunImportPreview?,
        val companionNotice: String?
    )

    private data class TweaksShortcutsSlice(
        val globalTweaks: CompanionTweaksConfig,
        val shortcutsConfig: SpeedrunShortcutsConfig,
        val shortcutCapture: ShortcutCaptureUiState,
        val recentQuickApps: List<String>,
        val recentWalkthroughQueries: List<String>
    )
}
