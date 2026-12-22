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
    val studioSelectedGameId: String? = null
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
}

/**
 * Owns the In-Game Companion lifecycle:
 * - Active single-screen game session clock (1s tick)
 * - High-precision Speedrun stopwatch (~33ms tick), splits, Undo/Pause/Reset confirm & Save PB prompt
 * - Per-game Room profile CRUD (max 4 custom tabs, reorder, notes, checklists, unlimited trophy pins, quick apps)
 * - Live Preview mode & Studio per-game editor state
 */
class GameCompanionViewModel(
    private val container: AppContainer
) : ViewModel() {

    private val repository = container.gameCompanionRepository
    private val preferences = container.preferences
    private val statusBus = container.statusBus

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

    private val companionControlsSliceFlow = combine(
        _speedrunState,
        _isManualOledDimmed,
        _isOverlayMinimizedToPill,
        _activeWalkthroughEngine,
        _studioSelectedGameId
    ) { speedrun, dimmed, minimized, engine, studioGameId ->
        ControlsSlice(speedrun, dimmed, minimized, engine, studioGameId)
    }

    private val raSliceFlow = combine(
        _raAutoRefreshEnabled,
        _isRaRefreshing,
        _activeRaAchievements
    ) { autoRefresh, refreshing, achievements ->
        RaSlice(autoRefresh, refreshing, achievements)
    }

    val uiState: StateFlow<GameCompanionUiState> = combine(
        sessionSliceFlow,
        profilesByGameId,
        companionControlsSliceFlow,
        raSliceFlow
    ) { session, profiles, controls, ra ->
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
            raAutoRefreshEnabled = ra.autoRefreshEnabled,
            isRaRefreshing = ra.isRefreshing,
            activeRaAchievements = ra.achievements,
            studioSelectedGameId = controls.studioSelectedGameId
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = GameCompanionUiState()
    )

    init {
        viewModelScope.launch {
            preferences.settingsFlow.collect { s ->
                _activeWalkthroughEngine.value = WalkthroughSearchEngine.fromId(s.walkthroughSearchEngine)
                _raAutoRefreshEnabled.value = s.companionRaAutoRefresh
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

    fun setWalkthroughEngine(engine: WalkthroughSearchEngine, persistDefault: Boolean = false) {
        _activeWalkthroughEngine.value = engine
        if (persistDefault) {
            viewModelScope.launch { preferences.setWalkthroughSearchEngine(engine.id) }
        }
    }

    fun setRaAutoRefreshEnabled(enabled: Boolean) {
        _raAutoRefreshEnabled.value = enabled
        viewModelScope.launch { preferences.setCompanionRaAutoRefresh(enabled) }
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

    // ── Trophies Pins (Unlimited) ──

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

    // ── Notes & Checklists ──

    fun updateNotesText(gameId: String, text: String) {
        viewModelScope.launch {
            repository.updateProfile(gameId) { it.copy(notesText = text) }
        }
    }

    fun appendNoteSnippet(gameId: String, snippet: String) {
        viewModelScope.launch {
            repository.updateProfile(gameId) { current ->
                val existing = current.notesText
                val joined = when {
                    existing.isBlank() -> snippet
                    existing.endsWith("\n") || existing.endsWith(" ") -> "$existing$snippet"
                    else -> "$existing\n$snippet"
                }
                current.copy(notesText = joined)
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

    // ── Quick Apps (Starts Empty Per Game) ──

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

    // ── Speedrun Splits CRUD ──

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

    fun deleteSpeedrunSplit(gameId: String, splitId: String) {
        viewModelScope.launch {
            repository.updateProfile(gameId) { current ->
                current.copy(speedrunSplits = current.speedrunSplits.filterNot { it.id == splitId })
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

    // ── Speedrun Timer Controls (Manual Start Only, Giant Split, Reset Confirm, Save PB Prompt) ──

    fun startSpeedrun(gameId: String) {
        val current = _speedrunState.value
        if (current.gameId == gameId && current.status == SpeedrunRunStatus.RUNNING) return

        if (current.gameId == gameId && current.status == SpeedrunRunStatus.PAUSED) {
            speedrunRunStartRealtimeMs = System.currentTimeMillis()
            _speedrunState.value = current.copy(status = SpeedrunRunStatus.RUNNING)
            startSpeedrunTicker()
            return
        }

        // Fresh run start
        speedrunAccumulatedMs = 0L
        speedrunRunStartRealtimeMs = System.currentTimeMillis()
        _speedrunState.value = SpeedrunLiveState(
            gameId = gameId,
            status = SpeedrunRunStatus.RUNNING,
            elapsedMs = 0L,
            currentSplitIndex = 0,
            recordedSplits = emptyList(),
            pendingPbSave = null,
            showResetConfirmDialog = false
        )
        startSpeedrunTicker()
        viewModelScope.launch {
            repository.updateProfile(gameId) { profile ->
                val splits = profile.speedrunSplits.ifEmpty { CompanionProfileRules.defaultStarterSpeedrunSplits() }
                profile.copy(
                    speedrunSplits = splits,
                    speedrunAttempts = profile.speedrunAttempts + 1
                )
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
        val profile = uiState.value.profileFor(gameId)
        val splits = profile.speedrunSplits.ifEmpty { CompanionProfileRules.defaultStarterSpeedrunSplits() }
        val nowElapsed = currentLiveSpeedrunElapsedMs()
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
            // Always persist any newly improved Gold best segments if no PB prompt is waiting
            if (next.pendingPbSave == null) {
                viewModelScope.launch {
                    repository.updateProfile(gameId) { p ->
                        val base = p.speedrunSplits.ifEmpty { splits }
                        p.copy(speedrunSplits = SpeedrunEngine.applyBestSegmentsOnly(base, next.recordedSplits))
                    }
                }
            }
        }
        return next.recordedSplits.lastOrNull()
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

    fun confirmSaveNewPb(gameId: String) {
        val current = _speedrunState.value
        val prompt = current.pendingPbSave ?: return
        _speedrunState.value = current.copy(pendingPbSave = null)
        viewModelScope.launch {
            repository.updateProfile(gameId) { profile ->
                val base = profile.speedrunSplits.ifEmpty { CompanionProfileRules.defaultStarterSpeedrunSplits() }
                profile.copy(
                    speedrunSplits = SpeedrunEngine.applySavedPbToSplits(base, current.recordedSplits),
                    speedrunPbMs = prompt.finalTimeMs
                )
            }
        }
    }

    fun declineSaveNewPb(gameId: String) {
        val current = _speedrunState.value
        _speedrunState.value = current.copy(pendingPbSave = null)
        viewModelScope.launch {
            repository.updateProfile(gameId) { profile ->
                val base = profile.speedrunSplits.ifEmpty { CompanionProfileRules.defaultStarterSpeedrunSplits() }
                profile.copy(
                    speedrunSplits = SpeedrunEngine.applyBestSegmentsOnly(base, current.recordedSplits)
                )
            }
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

    private data class RaSlice(
        val autoRefreshEnabled: Boolean,
        val isRefreshing: Boolean,
        val achievements: List<RaAchievementItem>
    )
}
