package com.example.core.di

import android.content.Context
import com.example.core.network.KoreNetworkProvider
import com.example.core.plugins.GameSourceProvider
import com.example.core.plugins.GameSourceRegistry
import com.example.core.plugins.KoreTabRegistry
import com.example.data.launcher.EmulatorLauncher
import com.example.data.local.GameEntity
import com.example.data.local.KoreDao
import com.example.data.local.KoreDatabase
import com.example.data.local.KorePreferences
import com.example.data.remote.GitHubUpdateClient
import com.example.data.remote.LibretroScraper
import com.example.data.remote.RetroAchievementsClient
import com.example.data.remote.RommClient
import com.example.data.scanner.LocalLibraryScanner
import com.example.system.PlaytimeTracker
import com.example.system.SystemPermissionsManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class InlineCardFeedback(
    val message: String,
    val isError: Boolean = false,
    val timestampMs: Long = System.currentTimeMillis()
)

/**
 * Lightweight shared feedback bus allowing feature ViewModels to emit scoped inline card
 * confirmations/errors directly inside the active Settings/Downloads card (with zero pop-up toast banners).
 */
class KoreStatusBus {
    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    private val _inlineFeedback = MutableStateFlow<Map<String, InlineCardFeedback>>(emptyMap())
    val inlineFeedback: StateFlow<Map<String, InlineCardFeedback>> = _inlineFeedback.asStateFlow()

    fun post(message: String?) {
        _statusBanner.value = message
    }

    fun postInline(cardKey: String, message: String, isError: Boolean = false) {
        _inlineFeedback.value = _inlineFeedback.value + (
            cardKey to InlineCardFeedback(message = message, isError = isError)
        )
    }

    fun clearInline(cardKey: String) {
        if (cardKey in _inlineFeedback.value) {
            _inlineFeedback.value = _inlineFeedback.value - cardKey
        }
    }

    fun clear() {
        _statusBanner.value = null
    }
}

/**
 * Application-scoped constructor-injected service container.
 * Centralizes database, DataStore, shared OkHttp pool, remote clients, system managers, and
 * plug-in registries so feature ViewModels stay focused, modular, and unit-testable.
 */
class AppContainer(context: Context) {
    val appContext: Context = context.applicationContext

    val statusBus: KoreStatusBus = KoreStatusBus()
    val networkProvider: KoreNetworkProvider = KoreNetworkProvider()

    val database: KoreDatabase by lazy { KoreDatabase.getInstance(appContext) }
    val dao: KoreDao by lazy { database.koreDao() }
    val preferences: KorePreferences by lazy { KorePreferences(appContext) }
    val gameCompanionRepository: com.example.feature.gamecompanion.GameCompanionRepository by lazy {
        com.example.feature.gamecompanion.GameCompanionRepository(dao)
    }

    val scanner: LocalLibraryScanner by lazy { LocalLibraryScanner(appContext, dao) }
    val emulatorScanner: com.example.data.launcher.EmulatorInventoryScanner by lazy {
        com.example.data.launcher.EmulatorInventoryScanner(appContext)
    }
    val launcher: EmulatorLauncher by lazy { EmulatorLauncher(appContext) }
    val scraper: LibretroScraper by lazy { LibretroScraper(dao, networkProvider.scraperClient) }
    val rommClient: RommClient by lazy {
        RommClient(
            httpClient = networkProvider.downloadClient,
            historyFile = java.io.File(appContext.filesDir, "romm_download_history.json")
        )
    }
    val raClient: RetroAchievementsClient by lazy {
        RetroAchievementsClient(dao, networkProvider.apiClient)
    }
    val githubUpdateClient: GitHubUpdateClient by lazy {
        GitHubUpdateClient(networkProvider.apiClient)
    }
    val obtainiumPackRepository: com.example.data.launcher.ObtainiumPackRepository by lazy {
        com.example.data.launcher.ObtainiumPackRepository(
            context = appContext,
            preferences = preferences,
            httpClient = networkProvider.apiClient
        )
    }

    val permissionsManager: SystemPermissionsManager by lazy {
        SystemPermissionsManager(appContext)
    }
    val playtimeTracker: PlaytimeTracker by lazy { PlaytimeTracker(appContext) }

    val tabRegistry: KoreTabRegistry = KoreTabRegistry()

    val gameSourceRegistry: GameSourceRegistry by lazy {
        GameSourceRegistry(
            initialProviders = listOf(
                object : GameSourceProvider {
                    override val sourceId: String = "local_roms_fs"
                    override val displayName: String = "Local ROM Folders"
                    override suspend fun discoverGames(rootRomsPath: String): List<GameEntity> {
                        // LocalLibraryScanner handles full upsert + stale pruning; exposed here so
                        // future streaming providers (Moonlight/PXPlay/Steam Link) share one contract.
                        return emptyList()
                    }
                }
            )
        )
    }

    companion object {
        @Volatile
        private var instance: AppContainer? = null

        fun getInstance(context: Context): AppContainer {
            return instance ?: synchronized(this) {
                instance ?: AppContainer(context.applicationContext).also { instance = it }
            }
        }
    }
}
