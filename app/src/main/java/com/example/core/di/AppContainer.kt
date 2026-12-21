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

/**
 * Lightweight shared status-banner event bus allowing any feature ViewModel to emit concise
 * user-facing status feedback without coupling feature ViewModels directly together.
 */
class KoreStatusBus {
    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    fun post(message: String?) {
        _statusBanner.value = message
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

    val scanner: LocalLibraryScanner by lazy { LocalLibraryScanner(appContext, dao) }
    val emulatorScanner: com.example.data.launcher.EmulatorInventoryScanner by lazy {
        com.example.data.launcher.EmulatorInventoryScanner(appContext)
    }
    val launcher: EmulatorLauncher by lazy { EmulatorLauncher(appContext) }
    val scraper: LibretroScraper by lazy { LibretroScraper(dao, networkProvider.scraperClient) }
    val rommClient: RommClient by lazy { RommClient(networkProvider.downloadClient) }
    val raClient: RetroAchievementsClient by lazy {
        RetroAchievementsClient(dao, networkProvider.apiClient)
    }
    val githubUpdateClient: GitHubUpdateClient by lazy {
        GitHubUpdateClient(networkProvider.apiClient)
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
