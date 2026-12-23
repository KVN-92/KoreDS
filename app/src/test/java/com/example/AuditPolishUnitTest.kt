package com.example

import com.example.core.plugins.KoreTab
import com.example.core.plugins.KoreTabRegistry
import com.example.core.storage.FullBackupCodec
import com.example.data.local.FaceButtonLayout
import com.example.data.local.GameEntity
import com.example.data.local.RommAuthMode
import com.example.data.local.UserSettings
import com.example.data.scanner.InstalledAppInfo
import com.example.feature.library.GameSortOrder
import com.example.feature.library.LocalLibraryDomain
import com.example.feature.settings.SettingsGuideCatalog
import com.example.feature.shell.SettingsCategory
import com.example.system.SystemPermissionState
import com.example.ui.components.UnifiedAppFilter
import com.example.ui.components.UnifiedAppPickerFilter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AuditPolishUnitTest {

    private fun sampleSettings(
        showAppsPage: Boolean = true,
        showDownloadsPage: Boolean = true
    ) = UserSettings(
        rootRomsPath = "/storage/emulated/0/KoreDS/ROMs",
        buttonLayout = FaceButtonLayout.NINTENDO,
        focusHapticsEnabled = true,
        rommBaseUrl = "",
        rommAuthMode = RommAuthMode.OAUTH,
        rommUsername = "",
        rommAccessToken = "",
        rommApiToken = "",
        raUsername = "",
        raApiKey = "",
        showAppsPage = showAppsPage,
        showDownloadsPage = showDownloadsPage
    )

    @Test
    fun unifiedAppPickerFilter_separatesGamesUtilityAppsAndSelectedWithSearch() {
        val apps = listOf(
            InstalledAppInfo(packageName = "com.game.deadcells", label = "Dead Cells", isGame = true),
            InstalledAppInfo(packageName = "com.spotify.music", label = "Spotify", isGame = false),
            InstalledAppInfo(packageName = "com.game.hades", label = "Hades", isGame = true),
            InstalledAppInfo(packageName = "com.discord", label = "Discord", isGame = false)
        )
        val selected = setOf("com.spotify.music", "com.game.hades")

        val gamesOnly = UnifiedAppPickerFilter.filterApps(apps, selected, UnifiedAppFilter.GAMES, "")
        assertEquals(listOf("com.game.hades", "com.game.deadcells"), gamesOnly.map { it.packageName })

        val utilitiesOnly = UnifiedAppPickerFilter.filterApps(apps, selected, UnifiedAppFilter.UTILITY_APPS, "")
        assertEquals(listOf("com.spotify.music", "com.discord"), utilitiesOnly.map { it.packageName })

        val selectedOnly = UnifiedAppPickerFilter.filterApps(apps, selected, UnifiedAppFilter.SELECTED, "")
        assertEquals(listOf("com.game.hades", "com.spotify.music"), selectedOnly.map { it.packageName })

        val searched = UnifiedAppPickerFilter.filterApps(apps, selected, UnifiedAppFilter.ALL, "disc")
        assertEquals(listOf("com.discord"), searched.map { it.packageName })
    }

    @Test
    fun koreTabRegistry_hidesAppsAndDownloadsWhenToggledOff() {
        val registry = KoreTabRegistry()
        val visible = registry.visibleTabs(
            showAppsPage = false,
            showCloudPage = true,
            showTrophiesPage = true,
            showDownloadsPage = false
        ).map { it.tab }
        assertFalse(KoreTab.ANDROID_APPS in visible)
        assertFalse(KoreTab.DOWNLOADS in visible)
        assertTrue(KoreTab.HOME in visible)
        assertTrue(KoreTab.LOCAL_LIBRARY in visible)
        assertTrue(KoreTab.SETTINGS in visible)

        // Cycling forward from LOCAL_LIBRARY skips hidden ANDROID_APPS directly to CLOUD_LIBRARY
        val cycle = registry.cycleTabWithBoundary(
            current = KoreTab.LOCAL_LIBRARY,
            delta = 1,
            showAppsPage = false,
            showCloudPage = true,
            showTrophiesPage = true,
            showDownloadsPage = false
        )
        assertFalse(cycle.hitBoundary)
        assertEquals(KoreTab.CLOUD_LIBRARY, cycle.targetTab)
    }

    @Test
    fun fullBackupCodec_preservesShowAppsAndDownloadsVisibility() {
        val settings = sampleSettings(showAppsPage = false, showDownloadsPage = false)
        val json = FullBackupCodec.serialize(
            settings = settings,
            consoleOverrides = emptyList(),
            games = emptyList(),
            collections = emptyList(),
            collectionRefs = emptyList()
        )
        val decoded = FullBackupCodec.deserialize(json)
        assertNotNull(decoded)
        assertFalse(decoded.settings.showAppsPage)
        assertFalse(decoded.settings.showDownloadsPage)
    }

    @Test
    fun gameSortOrder_sortsFavoritesFirstAndCyclesThroughAllFourModes() {
        assertEquals(GameSortOrder.RECENTLY_PLAYED, GameSortOrder.TITLE.next())
        assertEquals(GameSortOrder.MOST_PLAYED, GameSortOrder.RECENTLY_PLAYED.next())
        assertEquals(GameSortOrder.FAVORITES_FIRST, GameSortOrder.MOST_PLAYED.next())
        assertEquals(GameSortOrder.TITLE, GameSortOrder.FAVORITES_FIRST.next())

        val games = listOf(
            GameEntity(
                id = "1",
                title = "Alpha",
                cleanSearchTitle = "alpha",
                consoleSlug = "gba",
                filePath = "/a",
                fileName = "a.gba",
                fileSizeBytes = 100L,
                isFavorite = false
            ),
            GameEntity(
                id = "2",
                title = "Zelda",
                cleanSearchTitle = "zelda",
                consoleSlug = "gba",
                filePath = "/z",
                fileName = "z.gba",
                fileSizeBytes = 100L,
                isFavorite = true
            ),
            GameEntity(
                id = "3",
                title = "Metroid",
                cleanSearchTitle = "metroid",
                consoleSlug = "gba",
                filePath = "/m",
                fileName = "m.gba",
                fileSizeBytes = 100L,
                isFavorite = true
            )
        )
        val sorted = LocalLibraryDomain.filterAndSortGames(
            games = games,
            consoleSlug = "gba",
            query = "",
            sort = GameSortOrder.FAVORITES_FIRST
        )
        assertEquals(listOf("Metroid", "Zelda", "Alpha"), sorted.map { it.title })
    }

    @Test
    fun permissionsStateAndSettingsGuides_includeWeatherCalendarAndNewSettingsRows() {
        val state = SystemPermissionState(
            hasCoarseLocationPermission = true,
            hasReadCalendarPermission = true
        )
        assertEquals(14, state.totalCount)
        assertEquals(2, state.grantedCount)

        val settings = sampleSettings()
        val homeHubRows = listOf(
            "show_apps_page",
            "show_downloads_page",
            "home_hub_presets",
            "home_hub_transparent_cards",
            "home_hub_actions"
        )
        val homeHubOverview = SettingsGuideCatalog.resolve(
            activeCategory = SettingsCategory.HOME_HUB,
            focusedRowId = null,
            settings = settings,
            permissionState = state,
            isControllerTesting = false
        )
        homeHubRows.forEach { rowId ->
            val guide = SettingsGuideCatalog.resolve(
                activeCategory = SettingsCategory.HOME_HUB,
                focusedRowId = rowId,
                settings = settings,
                permissionState = state,
                isControllerTesting = false
            )
            assertNotEquals("Expected dedicated guide for $rowId", homeHubOverview.title, guide.title)
        }

        val permissionsRows = listOf(
            "perm_weather_location",
            "perm_calendar_read"
        )
        val permissionsOverview = SettingsGuideCatalog.resolve(
            activeCategory = SettingsCategory.PERMISSIONS,
            focusedRowId = null,
            settings = settings,
            permissionState = state,
            isControllerTesting = false
        )
        permissionsRows.forEach { rowId ->
            val guide = SettingsGuideCatalog.resolve(
                activeCategory = SettingsCategory.PERMISSIONS,
                focusedRowId = rowId,
                settings = settings,
                permissionState = state,
                isControllerTesting = false
            )
            assertNotEquals("Expected dedicated guide for $rowId", permissionsOverview.title, guide.title)
        }

        val companionOverview = SettingsGuideCatalog.resolve(
            activeCategory = SettingsCategory.GAME_COMPANION,
            focusedRowId = null,
            settings = settings,
            permissionState = state,
            isControllerTesting = false
        )
        listOf("companion_widget_category", "companion_playstyle_presets").forEach { rowId ->
            val guide = SettingsGuideCatalog.resolve(
                activeCategory = SettingsCategory.GAME_COMPANION,
                focusedRowId = rowId,
                settings = settings,
                permissionState = state,
                isControllerTesting = false
            )
            assertNotEquals("Expected dedicated guide for $rowId", companionOverview.title, guide.title)
        }
    }
}
