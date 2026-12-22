package com.example

import com.example.core.plugins.CompanionDeckMode
import com.example.core.plugins.CompanionDeckResolver
import com.example.core.plugins.KoreTab
import com.example.core.storage.FullBackupCodec
import com.example.data.local.FaceButtonLayout
import com.example.data.local.GameCompanionProfileEntity
import com.example.data.local.GameEntity
import com.example.data.local.RommAuthMode
import com.example.data.local.UserSettings
import com.example.feature.gamecompanion.CompanionChecklistItem
import com.example.feature.gamecompanion.CompanionProfileRules
import com.example.feature.gamecompanion.GameCompanionCodec
import com.example.feature.gamecompanion.GameCompanionProfile
import com.example.feature.gamecompanion.GameCompanionWidget
import com.example.feature.gamecompanion.MAX_CUSTOM_COMPANION_TABS
import com.example.feature.gamecompanion.SpeedrunEngine
import com.example.feature.gamecompanion.SpeedrunLiveState
import com.example.feature.gamecompanion.SpeedrunRunStatus
import com.example.feature.gamecompanion.SpeedrunSplit
import com.example.feature.gamecompanion.WalkthroughSearchEngine
import com.example.feature.settings.SettingsGuideCatalog
import com.example.feature.shell.SettingsCategory
import com.example.system.SystemPermissionState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pure JVM unit tests for the Customizable Full-Screen In-Game Companion,
 * Speedrun Engine, Walkthrough URL builder, Settings Guide entries, and Backup v2 serialization.
 */
class GameCompanionUnitTest {

    @Test
    fun companionProfileRules_enforcesHomeOnlyDefaultMax4TabsReorderingAndWrapAroundLoop() {
        // Default profile starts Home-only (0 custom tabs)
        val blank = GameCompanionProfile(gameId = "gba::mzm")
        assertTrue(blank.enabledWidgets.isEmpty())
        assertTrue(blank.canAddMoreTabs)
        assertEquals(MAX_CUSTOM_COMPANION_TABS, blank.remainingTabSlots)

        // Adding up to 4 custom widgets succeeds; adding a 5th is blocked cleanly
        var list = emptyList<GameCompanionWidget>()
        list = CompanionProfileRules.toggleWidget(list, GameCompanionWidget.SPEEDRUN)
        list = CompanionProfileRules.toggleWidget(list, GameCompanionWidget.NOTES)
        list = CompanionProfileRules.toggleWidget(list, GameCompanionWidget.TROPHIES)
        list = CompanionProfileRules.toggleWidget(list, GameCompanionWidget.VITALS)
        assertEquals(MAX_CUSTOM_COMPANION_TABS, list.size)

        val blockedFifth = CompanionProfileRules.toggleWidget(list, GameCompanionWidget.WALKTHROUGH)
        assertEquals(list, blockedFifth)

        // Reordering via moveWidget works cleanly
        val reordered = CompanionProfileRules.moveWidget(list, fromIndex = 0, toIndex = 2)
        assertEquals(
            listOf(
                GameCompanionWidget.NOTES,
                GameCompanionWidget.TROPHIES,
                GameCompanionWidget.SPEEDRUN,
                GameCompanionWidget.VITALS
            ),
            reordered
        )

        val removed = CompanionProfileRules.toggleWidget(reordered, GameCompanionWidget.TROPHIES)
        assertEquals(3, removed.size)
        assertFalse(GameCompanionWidget.TROPHIES in removed)

        // Two-finger swipe wrap-around looping works smoothly in both directions
        assertEquals(0, CompanionProfileRules.wrapPageIndex(currentIndex = 0, delta = 1, totalPages = 1))
        assertEquals(0, CompanionProfileRules.wrapPageIndex(currentIndex = 3, delta = 1, totalPages = 4))
        assertEquals(3, CompanionProfileRules.wrapPageIndex(currentIndex = 0, delta = -1, totalPages = 4))
        assertEquals(2, CompanionProfileRules.wrapPageIndex(currentIndex = 1, delta = 1, totalPages = 4))
    }

    @Test
    fun speedrunEngine_seeds3StarterSplitsComputesPbDeltasGoldSegmentsUndoAndPbSave() {
        val starters = CompanionProfileRules.defaultStarterSpeedrunSplits()
        assertEquals(listOf("Start", "Midgame", "Final Boss"), starters.map { it.name })

        // Seed existing PB & best segments: 10s, 30s (seg 20s), 60s (seg 30s)
        val splitsWithPb = listOf(
            SpeedrunSplit("s1", "Start", bestSegmentMs = 9_500L, pbSplitTimeMs = 10_000L),
            SpeedrunSplit("s2", "Midgame", bestSegmentMs = 19_000L, pbSplitTimeMs = 30_000L),
            SpeedrunSplit("s3", "Final Boss", bestSegmentMs = 28_000L, pbSplitTimeMs = 60_000L)
        )
        val previousPbMs = 60_000L
        val runningState = SpeedrunLiveState(
            gameId = "gba::mzm",
            status = SpeedrunRunStatus.RUNNING,
            elapsedMs = 0L,
            currentSplitIndex = 0
        )

        // Split 1 at 9.0s -> -1.0s ahead of PB AND beats bestSegment (9.5s) -> Gold!
        val afterSplit1 = SpeedrunEngine.recordSplit(
            splits = splitsWithPb,
            state = runningState,
            elapsedMs = 9_000L,
            previousPbMs = previousPbMs
        )
        assertEquals(SpeedrunRunStatus.RUNNING, afterSplit1.status)
        assertEquals(1, afterSplit1.recordedSplits.size)
        assertEquals(-1_000L, afterSplit1.recordedSplits[0].deltaVsPbMs)
        assertEquals(9_000L, afterSplit1.recordedSplits[0].segmentMs)
        assertTrue(afterSplit1.recordedSplits[0].isGoldSegment)

        // Split 2 at 31.0s -> segment 22.0s (not gold), +1.0s behind PB
        val afterSplit2 = SpeedrunEngine.recordSplit(
            splits = splitsWithPb,
            state = afterSplit1,
            elapsedMs = 31_000L,
            previousPbMs = previousPbMs
        )
        assertEquals(2, afterSplit2.recordedSplits.size)
        assertEquals(1_000L, afterSplit2.recordedSplits[1].deltaVsPbMs)
        assertEquals(22_000L, afterSplit2.recordedSplits[1].segmentMs)
        assertFalse(afterSplit2.recordedSplits[1].isGoldSegment)

        // Undo removes Split 2 cleanly
        val afterUndo = SpeedrunEngine.undoLastSplit(afterSplit2)
        assertEquals(1, afterUndo.recordedSplits.size)
        assertEquals(1, afterUndo.currentSplitIndex)

        // Finish Split 2 at 27.0s (seg 18.0s -> Gold!) and Final Boss at 55.0s (seg 28.0s, -5.0s ahead of PB -> auto-saves PB)
        val afterSplit2Fast = SpeedrunEngine.recordSplit(splitsWithPb, afterUndo, elapsedMs = 27_000L, previousPbMs = previousPbMs)
        assertTrue(afterSplit2Fast.recordedSplits[1].isGoldSegment)

        val finished = SpeedrunEngine.recordSplit(splitsWithPb, afterSplit2Fast, elapsedMs = 55_000L, previousPbMs = previousPbMs)
        assertEquals(SpeedrunRunStatus.FINISHED, finished.status)
        assertEquals(-5_000L, finished.recordedSplits[2].deltaVsPbMs)
        assertNull(finished.pendingPbSave)
        assertNotNull(finished.lastAutoSavedPb)
        assertEquals(55_000L, finished.lastAutoSavedPb!!.finalTimeMs)
        assertEquals(5_000L, finished.lastAutoSavedPb!!.improvedByMs)
        assertTrue(finished.lastAutoSavedPb!!.isFasterThanPb)

        // Finishing slower than PB (65.0s vs 60.0s) prompts before overwriting PB
        val finishedSlower = SpeedrunEngine.recordSplit(splitsWithPb, afterSplit2Fast, elapsedMs = 65_000L, previousPbMs = previousPbMs)
        assertEquals(SpeedrunRunStatus.FINISHED, finishedSlower.status)
        assertNull(finishedSlower.lastAutoSavedPb)
        assertNotNull(finishedSlower.pendingPbSave)
        assertFalse(finishedSlower.pendingPbSave!!.isFasterThanPb)
        assertEquals(65_000L, finishedSlower.pendingPbSave!!.finalTimeMs)

        // Saving PB updates pbSplitTimeMs and bestSegmentMs accurately
        val updatedSplits = SpeedrunEngine.applySavedPbToSplits(
            splits = splitsWithPb,
            recordedSplits = finished.recordedSplits
        )
        assertEquals(9_000L, updatedSplits[0].pbSplitTimeMs)
        assertEquals(9_000L, updatedSplits[0].bestSegmentMs)
        assertEquals(27_000L, updatedSplits[1].pbSplitTimeMs)
        assertEquals(18_000L, updatedSplits[1].bestSegmentMs)
        assertEquals(55_000L, updatedSplits[2].pbSplitTimeMs)
        assertEquals(28_000L, updatedSplits[2].bestSegmentMs)

        // Formatters render centiseconds and signed deltas cleanly
        assertEquals("01:05.25", CompanionProfileRules.formatSpeedrunTime(65_250L, showCentiseconds = true))
        assertEquals("01:05", CompanionProfileRules.formatSpeedrunTime(65_250L, showCentiseconds = false))
        assertEquals("-05.00", CompanionProfileRules.formatSplitDelta(-5_000L, showCentiseconds = true))
        assertEquals("+01.50", CompanionProfileRules.formatSplitDelta(1_500L, showCentiseconds = true))
        assertEquals("-1:05.00", CompanionProfileRules.formatSplitDelta(-65_000L, showCentiseconds = true))
    }

    @Test
    fun walkthroughSearchEngine_buildsScopedUrlsAcrossAllFiveEngines() {
        val query = "Chrono Trigger SNES Magus boss"

        val google = WalkthroughSearchEngine.GOOGLE.buildSearchUrl(query)
        assertTrue(google.startsWith("https://www.google.com/search?q="))
        assertTrue(google.contains("Chrono"))
        assertTrue(google.contains("Magus"))

        val gamefaqs = WalkthroughSearchEngine.GAMEFAQS.buildSearchUrl(query)
        assertTrue(gamefaqs.contains("gamefaqs.gamespot.com"))

        val wiki = WalkthroughSearchEngine.STRATEGYWIKI.buildSearchUrl(query)
        assertTrue(wiki.contains("strategywiki.org"))

        val yt = WalkthroughSearchEngine.YOUTUBE.buildSearchUrl(query)
        assertTrue(yt.contains("youtube.com/results"))

        val ddg = WalkthroughSearchEngine.DUCKDUCKGO.buildSearchUrl(query)
        assertTrue(ddg.contains("duckduckgo.com/?q="))
    }

    @Test
    fun gameCompanionCodec_andFullBackupCodecV2_roundTripProfilesAndPreferences() {
        val original = GameCompanionProfile(
            gameId = "gba::mzm",
            enabledWidgets = listOf(GameCompanionWidget.SPEEDRUN, GameCompanionWidget.NOTES, GameCompanionWidget.QUICK_APPS),
            notesText = "[00:12] Secret energy tank in Brinstar [Secret]",
            checklist = listOf(
                CompanionChecklistItem("c1", "Beat Kraid", true),
                CompanionChecklistItem("c2", "Get Gravity Suit", false)
            ),
            pinnedAchievementIds = setOf(101, 202),
            pinnedAppPackages = listOf("com.android.chrome"),
            speedrunSplits = CompanionProfileRules.defaultStarterSpeedrunSplits(),
            speedrunPbMs = 2_450_000L,
            speedrunAttempts = 7
        )
        val entity: GameCompanionProfileEntity = GameCompanionCodec.toEntity(original)
        val decoded: GameCompanionProfile = GameCompanionCodec.toDomain(entity)
        assertEquals(original.enabledWidgets, decoded.enabledWidgets)
        assertEquals(original.notesText, decoded.notesText)
        assertEquals(original.checklist, decoded.checklist)
        assertEquals(original.pinnedAppPackages, decoded.pinnedAppPackages)
        assertEquals(original.pinnedAchievementIds, decoded.pinnedAchievementIds)
        assertEquals(original.speedrunPbMs, decoded.speedrunPbMs)
        assertEquals(original.speedrunAttempts, decoded.speedrunAttempts)

        val settings = UserSettings(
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
            persistentSecondaryOverlay = true,
            walkthroughSearchEngine = WalkthroughSearchEngine.DUCKDUCKGO.id,
            companionRaAutoRefresh = true,
            speedrunShowCentiseconds = false,
            speedrunSplitHaptics = false
        )
        val game = GameEntity(
            id = "gba::mzm",
            consoleSlug = "gba",
            title = "Metroid Zero Mission",
            cleanSearchTitle = "metroid zero mission",
            filePath = "/storage/emulated/0/KoreDS/ROMs/gba/Metroid Zero Mission.gba",
            fileName = "Metroid Zero Mission.gba",
            fileSizeBytes = 8_388_608L
        )
        val json = FullBackupCodec.serialize(
            settings = settings,
            consoleOverrides = emptyList(),
            games = listOf(game),
            collections = emptyList(),
            collectionRefs = emptyList(),
            companionProfiles = listOf(entity),
            exportedAtMs = 42_000L
        )
        val restored = requireNotNull(FullBackupCodec.deserialize(json))
        assertEquals(2, restored.schemaVersion)
        assertTrue(restored.settings.persistentSecondaryOverlay)
        assertEquals(WalkthroughSearchEngine.DUCKDUCKGO.id, restored.settings.walkthroughSearchEngine)
        assertTrue(restored.settings.companionRaAutoRefresh)
        assertFalse(restored.settings.speedrunShowCentiseconds)
        assertFalse(restored.settings.speedrunSplitHaptics)
        assertEquals(1, restored.companionProfiles.size)
        assertEquals(
            FullBackupCodec.gamePortableKey("gba", "Metroid Zero Mission.gba"),
            restored.companionProfiles.first().gameKey
        )
        assertEquals(2_450_000L, restored.companionProfiles.first().speedrunPbMs)
        assertEquals(7, restored.companionProfiles.first().speedrunAttempts)
    }

    @Test
    fun companionDeckResolver_andSettingsGuide_supportGameCompanionModeAndCategory() {
        assertEquals(
            CompanionDeckMode.GAME_COMPANION,
            CompanionDeckResolver.resolve(
                activeTab = KoreTab.SETTINGS,
                hasOpenLocalFolder = false,
                hasHighlightedLocalGame = false,
                forceLocalGameOverlay = false,
                isEmulatorManagerOpen = true,
                isGameCompanionActive = true
            )
        )

        val defaults = UserSettings(
            rootRomsPath = "/storage/emulated/0/KoreDS/ROMs",
            buttonLayout = FaceButtonLayout.NINTENDO,
            focusHapticsEnabled = true,
            rommBaseUrl = "",
            rommAuthMode = RommAuthMode.OAUTH,
            rommUsername = "",
            rommAccessToken = "",
            rommApiToken = "",
            raUsername = "",
            raApiKey = ""
        )
        assertTrue("Persistent 2nd-Screen Companion Overlay should default ON", defaults.persistentSecondaryOverlay)

        val guide = SettingsGuideCatalog.resolve(
            activeCategory = SettingsCategory.GAME_COMPANION,
            focusedRowId = "companion_studio_overlay",
            settings = defaults,
            permissionState = SystemPermissionState(),
            isControllerTesting = false
        )
        assertTrue(guide.title.isNotBlank())
        assertTrue(guide.description.isNotBlank())
        assertNull(
            CompanionDeckResolver.resolve(
                activeTab = KoreTab.HOME,
                hasOpenLocalFolder = false,
                hasHighlightedLocalGame = false,
                forceLocalGameOverlay = false,
                isGameCompanionActive = false
            ).takeIf { it == CompanionDeckMode.GAME_COMPANION }
        )
    }
}
