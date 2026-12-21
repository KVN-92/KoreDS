package com.example.core.plugins

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.outlined.Cloud
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.SportsEsports
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.R
import com.example.data.local.GameEntity

/**
 * Built-in primary navigation destinations. New tabs (such as PC/Console Streaming or Favorites)
 * can be registered in [KoreTabRegistry] without modifying shell layout boilerplate.
 */
enum class KoreTab {
    LOCAL_LIBRARY,
    CLOUD_LIBRARY,
    RETRO_ACHIEVEMENTS,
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
    val testTag: String
) {
    /** Concise 1-word label for compact top docks. */
    val shortLabel: String get() = railLabel
}

data class TabCycleResult(
    val targetTab: KoreTab,
    val hitBoundary: Boolean
)

/**
 * Registry of top-level navigation tabs driving BottomBar, NavigationRail, L1/R1 tab cycling,
 * and wide Side-Pane eligibility.
 */
class KoreTabRegistry(
    initialTabs: List<KoreTabDescriptor> = defaultTabs()
) {
    private val tabs = initialTabs.toMutableList()

    fun orderedTabs(): List<KoreTabDescriptor> = tabs.toList()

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
     * Steps to the adjacent tab without wrapping around.
     * Reports [TabCycleResult.hitBoundary] when pressing LB on the first tab or RB on the last tab.
     */
    fun cycleTabWithBoundary(current: KoreTab, delta: Int): TabCycleResult {
        if (tabs.isEmpty()) return TabCycleResult(current, hitBoundary = true)
        val currentIdx = tabs.indexOfFirst { it.tab == current }.coerceAtLeast(0)
        val clampedIdx = (currentIdx + delta).coerceIn(0, tabs.lastIndex)
        return TabCycleResult(
            targetTab = tabs[clampedIdx].tab,
            hitBoundary = clampedIdx == currentIdx && delta != 0
        )
    }

    fun cycleTab(current: KoreTab, delta: Int): KoreTab =
        cycleTabWithBoundary(current, delta).targetTab

    companion object {
        fun defaultTabs(): List<KoreTabDescriptor> = listOf(
            KoreTabDescriptor(
                id = "local_library",
                tab = KoreTab.LOCAL_LIBRARY,
                labelRes = R.string.tab_local_library,
                railLabel = "Library",
                selectedIcon = Icons.Filled.SportsEsports,
                unselectedIcon = Icons.Outlined.SportsEsports,
                testTag = "tab_local_library"
            ),
            KoreTabDescriptor(
                id = "cloud_library",
                tab = KoreTab.CLOUD_LIBRARY,
                labelRes = R.string.tab_cloud_library,
                railLabel = "Cloud",
                selectedIcon = Icons.Filled.Cloud,
                unselectedIcon = Icons.Outlined.Cloud,
                testTag = "tab_cloud_library"
            ),
            KoreTabDescriptor(
                id = "retro_achievements",
                tab = KoreTab.RETRO_ACHIEVEMENTS,
                labelRes = R.string.tab_retro_achievements,
                railLabel = "Trophies",
                selectedIcon = Icons.Filled.EmojiEvents,
                unselectedIcon = Icons.Outlined.EmojiEvents,
                testTag = "tab_retro_achievements"
            ),
            KoreTabDescriptor(
                id = "settings",
                tab = KoreTab.SETTINGS,
                labelRes = R.string.tab_settings,
                railLabel = "Settings",
                selectedIcon = Icons.Filled.Settings,
                unselectedIcon = Icons.Outlined.Settings,
                testTag = "tab_settings"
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
    LOCAL_CONSOLE,
    LOCAL_GAME,
    CLOUD,
    RETRO_ACHIEVEMENTS,
    SETTINGS,
    EMULATOR_MANAGER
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
        isEmulatorManagerOpen: Boolean = false
    ): CompanionDeckMode {
        if (forceLocalGameOverlay) {
            return if (hasHighlightedLocalGame) {
                CompanionDeckMode.LOCAL_GAME
            } else {
                CompanionDeckMode.LOCAL_CONSOLE
            }
        }
        if (activeTab == KoreTab.SETTINGS && isEmulatorManagerOpen) {
            return CompanionDeckMode.EMULATOR_MANAGER
        }
        return when (activeTab) {
            KoreTab.LOCAL_LIBRARY -> {
                if (hasOpenLocalFolder && hasHighlightedLocalGame) {
                    CompanionDeckMode.LOCAL_GAME
                } else {
                    CompanionDeckMode.LOCAL_CONSOLE
                }
            }
            KoreTab.CLOUD_LIBRARY -> CompanionDeckMode.CLOUD
            KoreTab.RETRO_ACHIEVEMENTS -> CompanionDeckMode.RETRO_ACHIEVEMENTS
            KoreTab.SETTINGS -> CompanionDeckMode.SETTINGS
        }
    }
}
