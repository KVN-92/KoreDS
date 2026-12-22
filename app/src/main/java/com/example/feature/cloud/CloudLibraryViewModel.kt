package com.example.feature.cloud

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.di.AppContainer
import com.example.data.local.RommAuthMode
import com.example.data.local.UserSettings
import com.example.data.remote.RommDownloadTask
import com.example.data.remote.RommPlatform
import com.example.data.remote.RommRomItem
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File

@Immutable
data class CloudLibraryUiState(
    val platforms: List<RommPlatform> = emptyList(),
    val selectedPlatform: RommPlatform? = null,
    val highlightedPlatform: RommPlatform? = null,
    val roms: List<RommRomItem> = emptyList(),
    val highlightedRom: RommRomItem? = null,
    val isLoadingRomDetail: Boolean = false,
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val downloads: List<RommDownloadTask> = emptyList()
)

/**
 * Owns self-hosted RomM Cloud Library authentication, platform/ROM browsing, bounded metadata
 * enrichment, and clamshell-resilient ROM download queueing.
 */
class CloudLibraryViewModel(
    private val container: AppContainer
) : ViewModel() {

    private val preferences = container.preferences
    private val rommClient = container.rommClient
    private val statusBus = container.statusBus

    private val _platforms = MutableStateFlow<List<RommPlatform>>(emptyList())
    private val _selectedPlatform = MutableStateFlow<RommPlatform?>(null)
    private val _highlightedPlatform = MutableStateFlow<RommPlatform?>(null)
    private val _roms = MutableStateFlow<List<RommRomItem>>(emptyList())
    private val _highlightedRom = MutableStateFlow<RommRomItem?>(null)
    private val _isLoadingRomDetail = MutableStateFlow(false)
    private val _isLoading = MutableStateFlow(false)
    private val _error = MutableStateFlow<String?>(null)

    private var romDetailJob: Job? = null

    val downloads: StateFlow<List<RommDownloadTask>> = rommClient.downloads
    val selectedPlatform: StateFlow<RommPlatform?> = _selectedPlatform.asStateFlow()

    val uiState: StateFlow<CloudLibraryUiState> = combine(
        combine(_platforms, _selectedPlatform, _highlightedPlatform, _roms, _highlightedRom) { p, sel, hlP, roms, hlR ->
            CloudDataSlice(p, sel, hlP, roms, hlR)
        },
        combine(_isLoadingRomDetail, _isLoading, _error, downloads) { detailLoad, load, err, dls ->
            CloudStatusSlice(detailLoad, load, err, dls)
        }
    ) { data, status ->
        CloudLibraryUiState(
            platforms = data.platforms,
            selectedPlatform = data.selectedPlatform,
            highlightedPlatform = data.highlightedPlatform,
            roms = data.roms,
            highlightedRom = data.highlightedRom,
            isLoadingRomDetail = status.isLoadingRomDetail,
            isLoading = status.isLoading,
            errorMessage = status.errorMessage,
            downloads = status.downloads
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = CloudLibraryUiState()
    )

    init {
        viewModelScope.launch {
            val s = preferences.settingsFlow.first()
            if (s.isRommConfigured) {
                refreshPlatforms(s)
            }
        }
    }

    fun login(
        baseUrl: String,
        authMode: RommAuthMode,
        username: String,
        password: String,
        apiToken: String
    ) {
        viewModelScope.launch {
            val normalizedUrl = com.example.data.remote.RommClient.normalizeServerUrl(baseUrl)
            if (normalizedUrl.isBlank()) {
                _error.value = "Enter your RomM server URL or LAN IP."
                return@launch
            }
            _isLoading.value = true
            _error.value = null
            val authResult = when (authMode) {
                RommAuthMode.OAUTH -> rommClient.authenticateOAuthOrBasic(normalizedUrl, username, password)
                RommAuthMode.API_TOKEN -> rommClient.verifyApiToken(normalizedUrl, apiToken)
            }
            authResult
                .onSuccess { verifiedHeader ->
                    preferences.saveRommSession(
                        baseUrl = normalizedUrl,
                        authMode = authMode,
                        username = username,
                        accessToken = if (authMode == RommAuthMode.OAUTH) verifiedHeader else "",
                        apiToken = if (authMode == RommAuthMode.API_TOKEN) verifiedHeader else ""
                    )
                    refreshPlatforms(
                        explicitUrl = normalizedUrl,
                        explicitToken = verifiedHeader
                    )
                }
                .onFailure { err ->
                    _isLoading.value = false
                    val msg = err.localizedMessage ?: "RomM authentication failed"
                    _error.value = msg
                }
        }
    }

    fun refreshPlatforms(
        settingsSnapshot: UserSettings? = null,
        explicitUrl: String? = null,
        explicitToken: String? = null
    ) {
        viewModelScope.launch {
            val s = settingsSnapshot ?: preferences.settingsFlow.first()
            val url = explicitUrl ?: s.rommBaseUrl
            val token = explicitToken ?: s.activeRommBearerToken
            if (url.isBlank() || token.isBlank()) return@launch

            _isLoading.value = true
            _error.value = null
            rommClient.fetchPlatforms(url, token)
                .onSuccess { platforms ->
                    _platforms.value = platforms
                    if (_highlightedPlatform.value == null || platforms.none { it.id == _highlightedPlatform.value?.id }) {
                        _highlightedPlatform.value = platforms.firstOrNull()
                    }
                    _isLoading.value = false
                }
                .onFailure { err ->
                    _isLoading.value = false
                    _error.value = err.localizedMessage ?: "Could not load RomM platforms"
                }
        }
    }

    fun onPlatformHighlighted(platform: RommPlatform?) {
        _highlightedPlatform.value = platform
    }

    fun onRomHighlighted(rom: RommRomItem?, currentSettings: UserSettings) {
        _highlightedRom.value = rom
        romDetailJob?.cancel()
        if (rom == null || rom.detailLoaded || !currentSettings.isRommConfigured) {
            _isLoadingRomDetail.value = false
            return
        }
        romDetailJob = viewModelScope.launch {
            _isLoadingRomDetail.value = true
            val enriched = rommClient.fetchRomDetail(
                rawBaseUrl = currentSettings.rommBaseUrl,
                authToken = currentSettings.activeRommBearerToken,
                baseRom = rom
            ).getOrNull()
            if (enriched != null) {
                if (_highlightedRom.value?.id == rom.id) {
                    _highlightedRom.value = enriched
                }
                _roms.value = _roms.value.map { item ->
                    if (item.id == enriched.id) enriched else item
                }
            }
            if (_highlightedRom.value?.id == rom.id) {
                _isLoadingRomDetail.value = false
            }
        }
    }

    fun openPlatform(platform: RommPlatform, currentSettings: UserSettings) {
        _selectedPlatform.value = platform
        _highlightedPlatform.value = platform
        _highlightedRom.value = null
        viewModelScope.launch {
            _isLoading.value = true
            _error.value = null
            rommClient.fetchRomsForPlatform(
                currentSettings.rommBaseUrl,
                currentSettings.activeRommBearerToken,
                platform
            ).onSuccess { roms ->
                _roms.value = roms
                _isLoading.value = false
                roms.firstOrNull()?.let { onRomHighlighted(it, currentSettings) }
            }.onFailure { err ->
                _isLoading.value = false
                _error.value = err.localizedMessage ?: "Failed to load ${platform.name} ROMs"
            }
        }
    }

    fun closePlatform() {
        romDetailJob?.cancel()
        _selectedPlatform.value = null
        _roms.value = emptyList()
        _highlightedRom.value = null
        _isLoadingRomDetail.value = false
    }

    fun downloadRom(
        rom: RommRomItem,
        currentSettings: UserSettings,
        onDownloaded: suspend (File, RommRomItem) -> Unit
    ) {
        if (!currentSettings.isRommConfigured) return
        rommClient.enqueueDownload(
            rawBaseUrl = currentSettings.rommBaseUrl,
            authToken = currentSettings.activeRommBearerToken,
            rom = rom,
            rootRomsPath = currentSettings.effectiveRomsPath,
            onDownloadCompleted = onDownloaded
        )
    }

    fun cancelDownload(romId: Int) {
        rommClient.cancelDownload(romId)
    }

    fun retryDownload(
        romId: Int,
        currentSettings: UserSettings,
        onDownloaded: suspend (File, RommRomItem) -> Unit
    ) {
        if (!currentSettings.isRommConfigured) return
        val task = downloads.value.firstOrNull { it.romId == romId } ?: return
        val rom = _roms.value.firstOrNull { it.id == romId } ?: task.toRomItem()
        downloadRom(rom = rom, currentSettings = currentSettings, onDownloaded = onDownloaded)
    }

    fun clearFinishedDownloads() {
        rommClient.clearFinishedDownloads()
    }

    fun signOut() {
        viewModelScope.launch {
            preferences.signOutRomm()
            clearSession()
        }
    }

    fun clearError() {
        _error.value = null
    }

    fun clearSession() {
        romDetailJob?.cancel()
        _platforms.value = emptyList()
        _selectedPlatform.value = null
        _highlightedPlatform.value = null
        _roms.value = emptyList()
        _highlightedRom.value = null
        _isLoadingRomDetail.value = false
        _error.value = null
    }

    private data class CloudDataSlice(
        val platforms: List<RommPlatform>,
        val selectedPlatform: RommPlatform?,
        val highlightedPlatform: RommPlatform?,
        val roms: List<RommRomItem>,
        val highlightedRom: RommRomItem?
    )

    private data class CloudStatusSlice(
        val isLoadingRomDetail: Boolean,
        val isLoading: Boolean,
        val errorMessage: String?,
        val downloads: List<RommDownloadTask>
    )
}
