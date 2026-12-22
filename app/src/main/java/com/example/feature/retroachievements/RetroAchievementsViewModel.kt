package com.example.feature.retroachievements

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.di.AppContainer
import com.example.data.local.GameEntity
import com.example.data.local.UserSettings
import com.example.data.remote.RaGameProgressDetail
import com.example.data.remote.RaMd5VerificationResult
import com.example.data.remote.RaPlayedGameProgress
import com.example.data.remote.RaUserProfile
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@Immutable
sealed class Md5VerificationUiState {
    data object Idle : Md5VerificationUiState()
    data object Hashing : Md5VerificationUiState()
    data class Done(val result: RaMd5VerificationResult) : Md5VerificationUiState()
    data class Error(val message: String) : Md5VerificationUiState()
}

@Immutable
data class RetroAchievementsUiState(
    val profile: RaUserProfile? = null,
    val highlightedPlayedGame: RaPlayedGameProgress? = null,
    val highlightedTabDetail: RaGameProgressDetail? = null,
    val isLoadingTabDetail: Boolean = false,
    val highlightedLocalGameDetail: RaGameProgressDetail? = null,
    val isLoadingLocalGameDetail: Boolean = false,
    val isLoading: Boolean = false,
    val errorMessage: String? = null
)

/**
 * Owns RetroAchievements profile syncing, RA-tab trophy checklist fetching, 220ms-debounced
 * live local-game achievement previews for the Companion Deck, and on-demand ROM MD5 verification.
 */
class RetroAchievementsViewModel(
    private val container: AppContainer
) : ViewModel() {

    companion object {
        const val LOCAL_PREVIEW_DEBOUNCE_MS = 220L
    }

    private val preferences = container.preferences
    private val raClient = container.raClient
    private val statusBus = container.statusBus

    private val _profile = MutableStateFlow<RaUserProfile?>(null)
    private val _highlightedPlayedGame = MutableStateFlow<RaPlayedGameProgress?>(null)
    private val _highlightedTabDetail = MutableStateFlow<RaGameProgressDetail?>(null)
    private val _isLoadingTabDetail = MutableStateFlow(false)
    private val _highlightedLocalGameDetail = MutableStateFlow<RaGameProgressDetail?>(null)
    private val _isLoadingLocalGameDetail = MutableStateFlow(false)
    private val _isLoading = MutableStateFlow(false)
    private val _error = MutableStateFlow<String?>(null)

    private val _md5VerificationState = MutableStateFlow<Md5VerificationUiState>(Md5VerificationUiState.Idle)
    val md5VerificationState: StateFlow<Md5VerificationUiState> = _md5VerificationState.asStateFlow()

    private var lastLocalGameId: String? = null
    private var localPreviewJob: Job? = null
    private var tabDetailJob: Job? = null
    private var md5Job: Job? = null

    val uiState: StateFlow<RetroAchievementsUiState> = combine(
        combine(_profile, _highlightedPlayedGame, _highlightedTabDetail, _isLoadingTabDetail) { profile, played, tabDetail, loadingTab ->
            RaTabSlice(profile, played, tabDetail, loadingTab)
        },
        combine(_highlightedLocalGameDetail, _isLoadingLocalGameDetail, _isLoading, _error) { localDetail, loadingLocal, loading, err ->
            RaLocalSlice(localDetail, loadingLocal, loading, err)
        }
    ) { tab, local ->
        RetroAchievementsUiState(
            profile = tab.profile,
            highlightedPlayedGame = tab.highlightedPlayedGame,
            highlightedTabDetail = tab.highlightedTabDetail,
            isLoadingTabDetail = tab.isLoadingTabDetail,
            highlightedLocalGameDetail = local.localGameDetail,
            isLoadingLocalGameDetail = local.isLoadingLocalGameDetail,
            isLoading = local.isLoading,
            errorMessage = local.errorMessage
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = RetroAchievementsUiState()
    )

    init {
        viewModelScope.launch {
            val s = preferences.settingsFlow.first()
            if (s.showTrophiesPage && s.isRaConfigured) {
                refreshProfile(settingsSnapshot = s)
            }
        }
        viewModelScope.launch {
            preferences.settingsFlow.collect { s ->
                if (!s.showTrophiesPage) {
                    clearLocalGamePreview()
                    tabDetailJob?.cancel()
                    _isLoadingTabDetail.value = false
                }
            }
        }
    }

    fun saveAndSync(username: String, apiKey: String) {
        val cleanUser = username.trim()
        val cleanKey = apiKey.trim()
        if (cleanUser.isBlank() || cleanKey.isBlank()) {
            _error.value = "Enter both your RetroAchievements username and Web API Key."
            return
        }
        viewModelScope.launch {
            _error.value = null
            preferences.saveRaCredentials(cleanUser, cleanKey)
            refreshProfile(explicitUser = cleanUser, explicitKey = cleanKey, forceEvenIfHidden = true)
        }
    }

    fun refreshProfile(
        settingsSnapshot: UserSettings? = null,
        explicitUser: String? = null,
        explicitKey: String? = null,
        highlightedLocalGame: GameEntity? = null,
        forceEvenIfHidden: Boolean = false
    ) {
        viewModelScope.launch {
            val s = settingsSnapshot ?: preferences.settingsFlow.first()
            if (!forceEvenIfHidden && !s.showTrophiesPage) return@launch
            val user = (explicitUser ?: s.raUsername).trim()
            val key = (explicitKey ?: s.raApiKey).trim()
            if (user.isBlank() || key.isBlank()) return@launch

            _isLoading.value = true
            _error.value = null
            raClient.fetchUserProfileAndProgress(user, key)
                .onSuccess { profile ->
                    _profile.value = profile
                    _isLoading.value = false
                    highlightedLocalGame?.let {
                        onLocalGameHighlighted(it, s.copy(raUsername = user, raApiKey = key))
                    }
                    val currentSelected = _highlightedPlayedGame.value
                    val nextRaGame = profile.playedGames.firstOrNull { it.gameId == currentSelected?.gameId }
                        ?: profile.playedGames.firstOrNull()
                    onPlayedGameHighlighted(nextRaGame, s.copy(raUsername = user, raApiKey = key))
                }
                .onFailure { err ->
                    _isLoading.value = false
                    val msg = err.localizedMessage ?: "RetroAchievements sync failed"
                    _error.value = msg
                }
        }
    }

    fun onPlayedGameHighlighted(item: RaPlayedGameProgress?, currentSettings: UserSettings) {
        _highlightedPlayedGame.value = item
        tabDetailJob?.cancel()
        if (item == null || !currentSettings.isRaConfigured || !currentSettings.showTrophiesPage) {
            _highlightedTabDetail.value = null
            _isLoadingTabDetail.value = false
            return
        }
        tabDetailJob = viewModelScope.launch {
            delay(LOCAL_PREVIEW_DEBOUNCE_MS)
            _isLoadingTabDetail.value = true
            val detail = raClient.fetchGameProgressById(
                raGameId = item.gameId,
                fallbackTitle = item.title,
                fallbackConsole = item.consoleName,
                username = currentSettings.raUsername,
                apiKey = currentSettings.raApiKey
            ).getOrNull()
            if (_highlightedPlayedGame.value?.gameId == item.gameId) {
                _highlightedTabDetail.value = detail
                _isLoadingTabDetail.value = false
            }
        }
    }

    /**
     * Debounces RetroAchievements lookups by 220ms so holding D-pad / analog stick across
     * large poster grids stays butter-smooth at 120Hz without firing network calls per poster.
     * Completely paused while Trophies page visibility is turned off in Settings.
     */
    fun onLocalGameHighlighted(game: GameEntity?, currentSettings: UserSettings) {
        lastLocalGameId = game?.id
        localPreviewJob?.cancel()
        if (game == null ||
            !currentSettings.showTrophiesPage ||
            !currentSettings.isRaConfigured ||
            game.isAndroidApp
        ) {
            _highlightedLocalGameDetail.value = null
            _isLoadingLocalGameDetail.value = false
            return
        }
        localPreviewJob = viewModelScope.launch {
            delay(LOCAL_PREVIEW_DEBOUNCE_MS)
            if (lastLocalGameId != game.id) return@launch
            _isLoadingLocalGameDetail.value = true
            val detail = raClient.resolveAndFetchGameProgress(
                game = game,
                username = currentSettings.raUsername,
                apiKey = currentSettings.raApiKey
            ).getOrNull()
            if (lastLocalGameId == game.id) {
                _highlightedLocalGameDetail.value = detail
                _isLoadingLocalGameDetail.value = false
            }
        }
    }

    /**
     * Computes header-aware ROM MD5 hash and verifies it against RetroAchievements' `h=1`
     * hash catalog (falling back to normalized title match if no exact hash hit exists).
     */
    fun verifyGameByMd5(
        game: GameEntity,
        currentSettings: UserSettings,
        onMatchedGameUpdated: () -> Unit = {}
    ) {
        md5Job?.cancel()
        md5Job = viewModelScope.launch {
            _md5VerificationState.value = Md5VerificationUiState.Hashing
            val result = raClient.verifyAndMatchGameByMd5(
                game = game,
                username = currentSettings.raUsername,
                apiKey = currentSettings.raApiKey
            )
            result.onSuccess { outcome ->
                _md5VerificationState.value = Md5VerificationUiState.Done(outcome)
                onMatchedGameUpdated()
                if (outcome.matchedRaGameId != null && currentSettings.isRaConfigured) {
                    val refreshed = game.copy(
                        romMd5Hash = outcome.md5Hex,
                        raGameId = outcome.matchedRaGameId
                    )
                    onLocalGameHighlighted(refreshed, currentSettings)
                }
            }.onFailure { err ->
                _md5VerificationState.value = Md5VerificationUiState.Error(
                    err.localizedMessage ?: "Failed to hash ROM file."
                )
            }
        }
    }

    fun clearMd5VerificationState() {
        md5Job?.cancel()
        _md5VerificationState.value = Md5VerificationUiState.Idle
    }

    fun clearLocalGamePreview() {
        lastLocalGameId = null
        localPreviewJob?.cancel()
        _highlightedLocalGameDetail.value = null
        _isLoadingLocalGameDetail.value = false
    }

    fun signOut() {
        viewModelScope.launch {
            preferences.signOutRa()
            clearSession()
        }
    }

    fun clearError() {
        _error.value = null
    }

    fun clearSession() {
        localPreviewJob?.cancel()
        tabDetailJob?.cancel()
        md5Job?.cancel()
        _profile.value = null
        _highlightedPlayedGame.value = null
        _highlightedTabDetail.value = null
        _highlightedLocalGameDetail.value = null
        _isLoadingTabDetail.value = false
        _isLoadingLocalGameDetail.value = false
        _md5VerificationState.value = Md5VerificationUiState.Idle
        _error.value = null
    }

    private data class RaTabSlice(
        val profile: RaUserProfile?,
        val highlightedPlayedGame: RaPlayedGameProgress?,
        val highlightedTabDetail: RaGameProgressDetail?,
        val isLoadingTabDetail: Boolean
    )

    private data class RaLocalSlice(
        val localGameDetail: RaGameProgressDetail?,
        val isLoadingLocalGameDetail: Boolean,
        val isLoading: Boolean,
        val errorMessage: String?
    )
}
