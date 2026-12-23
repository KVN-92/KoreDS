package com.example.core.plugins

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Android
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.outlined.Android
import androidx.compose.material.icons.outlined.Cloud
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.SportsEsports
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.R
import com.example.data.local.GameEntity
import com.example.ui.theme.AndroidGreen
import com.example.ui.theme.CloudEmerald
import com.example.ui.theme.HardcoreGold
import com.example.ui.theme.KoreCyan
import com.example.ui.theme.LuminousIndigo
import com.example.ui.theme.ScrapeLavender
import com.example.ui.theme.SoftcoreSky

/**
 * Built-in primary navigation destinations in exact LB / RB order:
 * Home -> Library -> Android -> Cloud (optional) -> Trophies (optional) -> Downloads -> Settings.
 */
enum class KoreTab {
    HOME,
    LOCAL_LIBRARY,
    ANDROID_APPS,
    CLOUD_LIBRARY,
    RETRO_ACHIEVEMENTS,
    DOWNLOADS,
    SETTINGS
}

/**
 * Declarative descriptor for a top-level navigation tab in KoreDS.
 */
@Immutable
data class KoreTabDescriptor(
    val id: String,
    val tab: KoreTab,
    @StringRes val labelRes: Int,
    val railLabel: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String,
    val accentColor: Color = KoreCyan
) {
    /** Concise 1-word label for compact top docks. */
    val shortLabel: String get() = railLabel
}

data class TabCycleResult(
    val targetTab: KoreTab,
    val hitBoundary: Boolean
)

/**
 * Registry of top-level navigation tabs driving the unified slim LB/RB bar and visibility filtering.
 */
class KoreTabRegistry(
    initialTabs: List<KoreTabDescriptor> = defaultTabs()
) {
    private val tabs = initialTabs.toMutableList()

    fun orderedTabs(): List<KoreTabDescriptor> = tabs.toList()

    fun visibleTabs(
        showAppsPage: Boolean = true,
        showCloudPage: Boolean = true,
        showTrophiesPage: Boolean = true,
        showDownloadsPage: Boolean = true
    ): List<KoreTabDescriptor> = tabs.filter { desc ->
        when (desc.tab) {
            KoreTab.ANDROID_APPS -> showAppsPage
            KoreTab.CLOUD_LIBRARY -> showCloudPage
            KoreTab.RETRO_ACHIEVEMENTS -> showTrophiesPage
            KoreTab.DOWNLOADS -> showDownloadsPage
            else -> true
        }
    }

    fun register(descriptor: KoreTabDescriptor) {
        val existingIdx = tabs.indexOfFirst { it.id == descriptor.id }
        if (existingIdx >= 0) {
            tabs[existingIdx] = descriptor
        } else {
            tabs.add(descriptor)
        }
    }

    fun descriptorFor(tab: KoreTab): KoreTabDescriptor =
        tabs.firstOrNull { it.tab == tab } ?: tabs.first()

    /**
     * Steps to the adjacent visible tab without wrapping around.
     * Reports [TabCycleResult.hitBoundary] when pressing LB on the first visible tab or RB on the last.
     */
    fun cycleTabWithBoundary(
        current: KoreTab,
        delta: Int,
        showAppsPage: Boolean = true,
        showCloudPage: Boolean = true,
        showTrophiesPage: Boolean = true,
        showDownloadsPage: Boolean = true
    ): TabCycleResult {
        val activeTabs = visibleTabs(
            showAppsPage = showAppsPage,
            showCloudPage = showCloudPage,
            showTrophiesPage = showTrophiesPage,
            showDownloadsPage = showDownloadsPage
        )
        if (activeTabs.isEmpty()) return TabCycleResult(current, hitBoundary = true)
        val currentIdx = activeTabs.indexOfFirst { it.tab == current }.coerceAtLeast(0)
        val clampedIdx = (currentIdx + delta).coerceIn(0, activeTabs.lastIndex)
        return TabCycleResult(
            targetTab = activeTabs[clampedIdx].tab,
            hitBoundary = clampedIdx == currentIdx && delta != 0
        )
    }

    fun cycleTab(
        current: KoreTab,
        delta: Int,
        showAppsPage: Boolean = true,
        showCloudPage: Boolean = true,
        showTrophiesPage: Boolean = true,
        showDownloadsPage: Boolean = true
    ): KoreTab = cycleTabWithBoundary(
        current = current,
        delta = delta,
        showAppsPage = showAppsPage,
        showCloudPage = showCloudPage,
        showTrophiesPage = showTrophiesPage,
        showDownloadsPage = showDownloadsPage
    ).targetTab

    companion object {
        fun defaultTabs(): List<KoreTabDescriptor> = listOf(
            KoreTabDescriptor(
                id = "home",
                tab = KoreTab.HOME,
                labelRes = R.string.tab_home,
                railLabel = "Home",
                selectedIcon = Icons.Filled.Home,
                unselectedIcon = Icons.Outlined.Home,
                testTag = "tab_home",
                accentColor = KoreCyan
            ),
            KoreTabDescriptor(
                id = "local_library",
                tab = KoreTab.LOCAL_LIBRARY,
                labelRes = R.string.tab_local_library,
                railLabel = "Library",
                selectedIcon = Icons.Filled.SportsEsports,
                unselectedIcon = Icons.Outlined.SportsEsports,
                testTag = "tab_local_library",
                accentColor = LuminousIndigo
            ),
            KoreTabDescriptor(
                id = "android_apps",
                tab = KoreTab.ANDROID_APPS,
                labelRes = R.string.tab_android,
                railLabel = "Android",
                selectedIcon = Icons.Filled.Android,
                unselectedIcon = Icons.Outlined.Android,
                testTag = "tab_android",
                accentColor = AndroidGreen
            ),
            KoreTabDescriptor(
                id = "cloud_library",
                tab = KoreTab.CLOUD_LIBRARY,
                labelRes = R.string.tab_cloud_library,
                railLabel = "Cloud",
                selectedIcon = Icons.Filled.Cloud,
                unselectedIcon = Icons.Outlined.Cloud,
                testTag = "tab_cloud_library",
                accentColor = CloudEmerald
            ),
            KoreTabDescriptor(
                id = "retro_achievements",
                tab = KoreTab.RETRO_ACHIEVEMENTS,
                labelRes = R.string.tab_retro_achievements,
                railLabel = "Trophies",
                selectedIcon = Icons.Filled.EmojiEvents,
                unselectedIcon = Icons.Outlined.EmojiEvents,
                testTag = "tab_retro_achievements",
                accentColor = HardcoreGold
            ),
            KoreTabDescriptor(
                id = "downloads",
                tab = KoreTab.DOWNLOADS,
                labelRes = R.string.tab_downloads,
                railLabel = "Downloads",
                selectedIcon = Icons.Filled.Download,
                unselectedIcon = Icons.Outlined.Download,
                testTag = "tab_downloads",
                accentColor = SoftcoreSky
            ),
            KoreTabDescriptor(
                id = "settings",
                tab = KoreTab.SETTINGS,
                labelRes = R.string.tab_settings,
                railLabel = "Settings",
                selectedIcon = Icons.Filled.Settings,
                unselectedIcon = Icons.Outlined.Settings,
                testTag = "tab_settings",
                accentColor = ScrapeLavender
            )
        )
    }
}

/**
 * Plug-in contract for discovering playable game entries from any source:
 * Local ROM folders, Curated Android Apps, or future PC/Console Streaming providers
 * (Moonlight, PXPlay, Steam Link).
 */
interface GameSourceProvider {
    val sourceId: String
    val displayName: String
    fun isAvailable(): Boolean = true
    suspend fun discoverGames(rootRomsPath: String): List<GameEntity>
}

/**
 * Registry coordinating all active [GameSourceProvider] implementations so future streaming or
 * catalog integrations plug into library scanning without modifying scanner internals.
 */
class GameSourceRegistry(
    initialProviders: List<GameSourceProvider> = emptyList()
) {
    private val providers = linkedMapOf<String, GameSourceProvider>()

    init {
        initialProviders.forEach { register(it) }
    }

    fun register(provider: GameSourceProvider) {
        providers[provider.sourceId] = provider
    }

    fun unregister(sourceId: String) {
        providers.remove(sourceId)
    }

    fun activeProviders(): List<GameSourceProvider> =
        providers.values.filter { it.isAvailable() }

    suspend fun discoverAll(rootRomsPath: String): List<GameEntity> {
        return activeProviders().flatMap { provider ->
            runCatching { provider.discoverGames(rootRomsPath) }.getOrDefault(emptyList())
        }
    }
}

/**
 * Context key identifying which strictly touch-only Companion Deck surface should render.
 */
enum class CompanionDeckMode {
    HOME,
    LOCAL_CONSOLE,
    LOCAL_GAME,
    ANDROID_APPS,
    ANDROID_APP_INSPECTOR,
    CLOUD,
    RETRO_ACHIEVEMENTS,
    DOWNLOADS,
    SETTINGS,
    EMULATOR_MANAGER,
    GAME_COMPANION
}

/**
 * Maps current navigation/overlay state into the active [CompanionDeckMode].
 */
object CompanionDeckResolver {
    fun resolve(
        activeTab: KoreTab,
        hasOpenLocalFolder: Boolean,
        hasHighlightedLocalGame: Boolean,
        forceLocalGameOverlay: Boolean,
        isEmulatorManagerOpen: Boolean = false,
        hasHighlightedAndroidApp: Boolean = false,
        isGameCompanionActive: Boolean = false
    ): CompanionDeckMode {
        if (isGameCompanionActive) {
            return CompanionDeckMode.GAME_COMPANION
        }
        if (forceLocalGameOverlay) {
            return when {
                hasHighlightedAndroidApp -> CompanionDeckMode.ANDROID_APP_INSPECTOR
                hasHighlightedLocalGame -> CompanionDeckMode.LOCAL_GAME
                else -> CompanionDeckMode.LOCAL_CONSOLE
            }
        }
        if (activeTab == KoreTab.SETTINGS && isEmulatorManagerOpen) {
            return CompanionDeckMode.EMULATOR_MANAGER
        }
        return when (activeTab) {
            KoreTab.HOME -> when {
                hasHighlightedAndroidApp -> CompanionDeckMode.ANDROID_APP_INSPECTOR
                hasHighlightedLocalGame -> CompanionDeckMode.LOCAL_GAME
                else -> CompanionDeckMode.HOME
            }
            KoreTab.LOCAL_LIBRARY -> {
                if (hasOpenLocalFolder && hasHighlightedLocalGame) {
                    CompanionDeckMode.LOCAL_GAME
                } else {
                    CompanionDeckMode.LOCAL_CONSOLE
                }
            }
            KoreTab.ANDROID_APPS -> {
                if (hasHighlightedAndroidApp) {
                    CompanionDeckMode.ANDROID_APP_INSPECTOR
                } else {
                    CompanionDeckMode.ANDROID_APPS
                }
            }
            KoreTab.CLOUD_LIBRARY -> CompanionDeckMode.CLOUD
            KoreTab.RETRO_ACHIEVEMENTS -> CompanionDeckMode.RETRO_ACHIEVEMENTS
            KoreTab.DOWNLOADS -> CompanionDeckMode.DOWNLOADS
            KoreTab.SETTINGS -> CompanionDeckMode.SETTINGS
        }
    }
}
