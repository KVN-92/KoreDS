package com.example

import android.view.KeyEvent
import com.example.feature.gamecompanion.CompanionAccentChoice
import com.example.feature.gamecompanion.CompanionBackgroundStyle
import com.example.feature.gamecompanion.CompanionPlaystylePreset
import com.example.feature.gamecompanion.CompanionSettingsCategory
import com.example.feature.gamecompanion.CompanionTweaksConfig
import com.example.feature.gamecompanion.CompanionTweaksResolver
import com.example.feature.gamecompanion.GameCompanionProfile
import com.example.feature.gamecompanion.SpeedrunAnalogDirection
import com.example.feature.gamecompanion.SpeedrunAnalogStick
import com.example.feature.gamecompanion.SpeedrunEngine
import com.example.feature.gamecompanion.SpeedrunExportFormat
import com.example.feature.gamecompanion.SpeedrunFileCodec
import com.example.feature.gamecompanion.SpeedrunInputToken
import com.example.feature.gamecompanion.SpeedrunLiveState
import com.example.feature.gamecompanion.SpeedrunRunData
import com.example.feature.gamecompanion.SpeedrunRunStatus
import com.example.feature.gamecompanion.SpeedrunSegmentHistoryEntry
import com.example.feature.gamecompanion.SpeedrunShortcutAction
import com.example.feature.gamecompanion.SpeedrunShortcutBinding
import com.example.feature.gamecompanion.SpeedrunShortcutConflictChecker
import com.example.feature.gamecompanion.SpeedrunShortcutController
import com.example.feature.gamecompanion.SpeedrunShortcutMatcher
import com.example.feature.gamecompanion.SpeedrunShortcutsConfig
import com.example.feature.gamecompanion.SpeedrunSplit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Robolectric unit tests covering:
 * - LiveSplit .lss (XML v1.7+), .json, and .csv bidirectional import/export
 * - SpeedrunEngine Skip/Undo/Offset/Auto-PB/Slower-PB/Simple-Lap/Promote logic
 * - Custom Speedrun shortcuts (buttons, LS/RS analog directions, 2-input chords, cooldown, conflicts, keyboard)
 * - Deep CompanionTweaksConfig JSON persistence, Playstyle Presets, Reset, and Per-Game Overrides
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SpeedrunUpgradeUnitTest {

    private fun sampleRunData(): SpeedrunRunData = SpeedrunRunData(
        gameName = "Super Metroid",
        categoryName = "Any% PRKD",
        attemptCount = 42,
        offsetMs = -5_250L,
        segments = listOf(
            SpeedrunSplit(
                id = "seg-1",
                name = "Ceres Escape",
                pbSplitTimeMs = 135_500L,
                bestSegmentMs = 128_250L,
                segmentHistory = listOf(
                    SpeedrunSegmentHistoryEntry(attemptId = 41, timeMs = 130_000L),
                    SpeedrunSegmentHistoryEntry(attemptId = 42, timeMs = 128_250L)
                )
            ),
            SpeedrunSplit(
                id = "seg-2",
                name = "Kraid",
                pbSplitTimeMs = 490_000L,
                bestSegmentMs = 340_000L,
                segmentHistory = listOf(SpeedrunSegmentHistoryEntry(attemptId = 42, timeMs = 354_500L))
            ),
            SpeedrunSplit(
                id = "seg-3",
                name = "Mother Brain",
                pbSplitTimeMs = 1_820_750L,
                bestSegmentMs = 1_295_000L,
                segmentHistory = emptyList()
            )
        )
    )

    @Test
    fun speedrunFileCodec_lssXmlV17_roundTripsMetadataNegativeOffsetSplitsAndHistory() {
        val original = sampleRunData()
        val xml = SpeedrunFileCodec.serializeExport(original, SpeedrunExportFormat.LSS)
        assertTrue(xml.contains("<Run version=\"1.7.0\">"))
        assertTrue(xml.contains("<GameName>Super Metroid</GameName>"))
        assertTrue(xml.contains("<CategoryName>Any% PRKD</CategoryName>"))
        assertTrue(xml.contains("<AttemptCount>42</AttemptCount>"))
        assertTrue(xml.contains("<Offset>-00:00:05.2500000</Offset>"))
        assertTrue(xml.contains("<SplitTime name=\"Personal Best\">"))
        assertTrue(xml.contains("<BestSegmentTime>"))
        assertTrue(xml.contains("<RealTime>00:02:15.5000000</RealTime>"))

        val parsed = SpeedrunFileCodec.parseImport(xml, "super_metroid.lss", "Fallback").getOrThrow()
        assertEquals(SpeedrunExportFormat.LSS, parsed.format)
        assertEquals("Super Metroid", parsed.runData.gameName)
        assertEquals("Any% PRKD", parsed.runData.categoryName)
        assertEquals(42, parsed.runData.attemptCount)
        assertEquals(-5_250L, parsed.runData.offsetMs)
        assertEquals(3, parsed.runData.segments.size)
        assertEquals("Ceres Escape", parsed.runData.segments[0].name)
        assertEquals(135_500L, parsed.runData.segments[0].pbSplitTimeMs)
        assertEquals(128_250L, parsed.runData.segments[0].bestSegmentMs)
        assertEquals(2, parsed.runData.segments[0].segmentHistory.size)
        assertEquals(1_820_750L, parsed.runData.personalBestTotalMs)
    }

    @Test
    fun speedrunFileCodec_jsonAndCsv_roundTripAccurately() {
        val original = sampleRunData()

        // JSON exact schema round-trip
        val json = SpeedrunFileCodec.serializeExport(original, SpeedrunExportFormat.JSON)
        val fromJson = SpeedrunFileCodec.parseImport(json, "sm.json", "Fallback").getOrThrow()
        assertEquals(SpeedrunExportFormat.JSON, fromJson.format)
        assertEquals(original.gameName, fromJson.runData.gameName)
        assertEquals(original.categoryName, fromJson.runData.categoryName)
        assertEquals(original.attemptCount, fromJson.runData.attemptCount)
        assertEquals(original.offsetMs, fromJson.runData.offsetMs)
        assertEquals(original.segments.map { it.name }, fromJson.runData.segments.map { it.name })
        assertEquals(original.segments.map { it.pbSplitTimeMs }, fromJson.runData.segments.map { it.pbSplitTimeMs })
        assertEquals(original.segments.map { it.bestSegmentMs }, fromJson.runData.segments.map { it.bestSegmentMs })

        // CSV 5-column export & import
        val csv = SpeedrunFileCodec.serializeExport(original, SpeedrunExportFormat.CSV)
        val firstLine = csv.lineSequence().first()
        assertEquals("Segment,Current Split,Personal Best,Best Segment,Delta", firstLine)
        val fromCsv = SpeedrunFileCodec.parseImport(csv, "sm_splits.csv", "Super Metroid").getOrThrow()
        assertEquals(SpeedrunExportFormat.CSV, fromCsv.format)
        assertEquals(3, fromCsv.runData.segments.size)
        assertEquals("Kraid", fromCsv.runData.segments[1].name)
        assertEquals(490_000L, fromCsv.runData.segments[1].pbSplitTimeMs)
        assertEquals(340_000L, fromCsv.runData.segments[1].bestSegmentMs)
    }

    @Test
    fun speedrunEngine_skipUndoLiveDeltaSobAndSimpleLapsPromotion() {
        val splits = listOf(
            SpeedrunSplit("s1", "Area 1", bestSegmentMs = 10_000L, pbSplitTimeMs = 12_000L),
            SpeedrunSplit("s2", "Area 2", bestSegmentMs = 18_000L, pbSplitTimeMs = 32_000L),
            SpeedrunSplit("s3", "Final Boss", bestSegmentMs = 25_000L, pbSplitTimeMs = 60_000L)
        )
        val runData = SpeedrunRunData(gameName = "Demo", segments = splits)
        assertEquals(53_000L, runData.sumOfBestMs)

        // Start running and verify live delta computation
        val running = SpeedrunLiveState(
            gameId = "g1",
            status = SpeedrunRunStatus.RUNNING,
            elapsedMs = 15_000L,
            currentSplitIndex = 0
        )
        val liveDelta = SpeedrunEngine.computeLiveDelta(splits, running)
        assertNotNull(liveDelta)
        assertEquals(3_000L, liveDelta!!.deltaMs)
        assertFalse(liveDelta.isAhead)

        // Skip segment 1 cleanly
        val skipped = SpeedrunEngine.skipSegment(splits, running)
        assertEquals(1, skipped.currentSplitIndex)
        assertTrue(skipped.recordedSplits[0].isSkipped)
        assertNull(skipped.recordedSplits[0].cumulativeMs)

        // Split segment 2 after a skip -> segment duration cannot be trusted as gold, delta vs PB still computes
        val split2 = SpeedrunEngine.recordSplit(splits, skipped, elapsedMs = 30_000L, previousPbMs = 60_000L)
        assertEquals(-2_000L, split2.recordedSplits[1].deltaVsPbMs)
        assertFalse(split2.recordedSplits[1].isGoldSegment)

        // Finish run and then undo right back into RUNNING state
        val finished = SpeedrunEngine.recordSplit(splits, split2, elapsedMs = 58_000L, previousPbMs = 60_000L)
        assertEquals(SpeedrunRunStatus.FINISHED, finished.status)
        assertNotNull(finished.lastAutoSavedPb)

        val undoneAfterFinish = SpeedrunEngine.undoLastSplit(finished)
        assertEquals(SpeedrunRunStatus.RUNNING, undoneAfterFinish.status)
        assertEquals(2, undoneAfterFinish.currentSplitIndex)
        assertNull(undoneAfterFinish.lastAutoSavedPb)

        // Simple Mode unlimited laps & promotion to Pro splits
        var simple = SpeedrunLiveState(gameId = "g1", status = SpeedrunRunStatus.RUNNING)
        simple = SpeedrunEngine.recordSimpleLap(simple, 12_000L) // Lap 1: 12s
        simple = SpeedrunEngine.recordSimpleLap(simple, 21_500L) // Lap 2: 9.5s (Fastest)
        simple = SpeedrunEngine.recordSimpleLap(simple, 35_000L) // Lap 3: 13.5s
        assertEquals(3, simple.simpleLaps.size)
        assertEquals(2, SpeedrunEngine.fastestSimpleLapNumber(simple.simpleLaps))

        val promoted = SpeedrunEngine.promoteSimpleLapsToSplits(simple.simpleLaps)
        assertEquals(listOf("Lap 1", "Lap 2", "Lap 3"), promoted.map { it.name })
        assertEquals(12_000L, promoted[0].pbSplitTimeMs)
        assertEquals(9_500L, promoted[1].bestSegmentMs)
        assertEquals(35_000L, promoted[2].pbSplitTimeMs)
    }

    @Test
    fun speedrunShortcuts_handlesAnalogDirectionsChordsCooldownKeyboardAndConflicts() {
        val matcher = SpeedrunShortcutMatcher()

        // 1. Default plugged-in keyboard Space splits & respects cooldown
        val defaultCfg = SpeedrunShortcutsConfig.DEFAULT.copy(splitCooldownMs = 400)
        assertEquals(
            SpeedrunShortcutAction.SPLIT,
            matcher.onKeyEvent(KeyEvent.KEYCODE_SPACE, KeyEvent.ACTION_DOWN, 0, defaultCfg, isExternalKeyboardConnected = true, nowMs = 1_000L)
        )
        matcher.onKeyEvent(KeyEvent.KEYCODE_SPACE, KeyEvent.ACTION_UP, 0, defaultCfg, isExternalKeyboardConnected = true, nowMs = 1_050L)
        // Within 400ms cooldown -> suppressed
        assertNull(
            matcher.onKeyEvent(KeyEvent.KEYCODE_SPACE, KeyEvent.ACTION_DOWN, 0, defaultCfg, isExternalKeyboardConnected = true, nowMs = 1_250L)
        )
        matcher.onKeyEvent(KeyEvent.KEYCODE_SPACE, KeyEvent.ACTION_UP, 0, defaultCfg, isExternalKeyboardConnected = true, nowMs = 1_300L)
        // Past cooldown -> fires cleanly
        assertEquals(
            SpeedrunShortcutAction.SPLIT,
            matcher.onKeyEvent(KeyEvent.KEYCODE_SPACE, KeyEvent.ACTION_DOWN, 0, defaultCfg, isExternalKeyboardConnected = true, nowMs = 1_500L)
        )
        matcher.clear()

        // 2. Two-button combo L3 + R3 and Right-Stick Up analog direction
        val chordCfg = defaultCfg
            .withBinding(
                SpeedrunShortcutAction.SPLIT,
                SpeedrunShortcutBinding(
                    listOf(
                        SpeedrunInputToken.key(KeyEvent.KEYCODE_BUTTON_THUMBL),
                        SpeedrunInputToken.key(KeyEvent.KEYCODE_BUTTON_THUMBR)
                    )
                )
            )
            .withBinding(
                SpeedrunShortcutAction.SKIP,
                SpeedrunShortcutBinding(
                    listOf(SpeedrunInputToken.analog(SpeedrunAnalogStick.RIGHT, SpeedrunAnalogDirection.UP))
                )
            )

        // Pressing only L3 doesn't fire chord
        assertNull(matcher.onKeyEvent(KeyEvent.KEYCODE_BUTTON_THUMBL, KeyEvent.ACTION_DOWN, 0, chordCfg, false, 3_000L))
        // Pressing R3 while L3 held fires SPLIT chord
        assertEquals(
            SpeedrunShortcutAction.SPLIT,
            matcher.onKeyEvent(KeyEvent.KEYCODE_BUTTON_THUMBR, KeyEvent.ACTION_DOWN, 0, chordCfg, false, 3_050L)
        )
        // Pushing Right Stick UP fires SKIP
        assertEquals(
            SpeedrunShortcutAction.SKIP,
            matcher.onAnalogAxes(0f, 0f, 0f, -0.9f, chordCfg, false, 3_200L)
        )

        // 3. Collision warning names colliding KoreDS & gameplay shortcuts and supports Save Anyway
        val report = SpeedrunShortcutConflictChecker.inspect(
            targetAction = SpeedrunShortcutAction.SPLIT,
            candidate = SpeedrunShortcutBinding(listOf(SpeedrunInputToken.key(KeyEvent.KEYCODE_BUTTON_A))),
            currentConfig = defaultCfg
        )
        assertTrue(report.hasConflicts)
        assertTrue(report.conflicts.any { it.contains("KoreDS") })
        assertTrue(report.conflicts.any { it.contains("in-game") })

        val controller = SpeedrunShortcutController()
        controller.startCapture(SpeedrunShortcutAction.SPLIT)
        controller.feedCapturedToken(SpeedrunInputToken.key(KeyEvent.KEYCODE_BUTTON_A))
        assertNull(controller.commitCapturedBinding(defaultCfg))
        assertNotNull(controller.captureState.value.pendingConflict)
        val forcedSave = controller.confirmSaveConflictAnyway(defaultCfg)
        assertNotNull(forcedSave)
        assertEquals(
            listOf(SpeedrunInputToken.key(KeyEvent.KEYCODE_BUTTON_A)),
            forcedSave!!.bindingFor(SpeedrunShortcutAction.SPLIT).tokens
        )

        // JSON config persistence round-trip
        val serialized = chordCfg.toJson()
        val restored = SpeedrunShortcutsConfig.fromJson(serialized)
        assertEquals(chordCfg.splitCooldownMs, restored.splitCooldownMs)
        assertEquals(chordCfg.bindingFor(SpeedrunShortcutAction.SPLIT).tokens, restored.bindingFor(SpeedrunShortcutAction.SPLIT).tokens)
        assertEquals(chordCfg.bindingFor(SpeedrunShortcutAction.SKIP).tokens, restored.bindingFor(SpeedrunShortcutAction.SKIP).tokens)
    }

    @Test
    fun companionTweaksConfig_jsonRoundTripPresetsResetAndPerGameOverride() {
        val presetApplied = CompanionPlaystylePreset.MINIMAL_OLED.applyTo(CompanionTweaksConfig.DEFAULT)
        assertEquals(CompanionBackgroundStyle.AMOLED_BLACK, presetApplied.deck.backgroundStyle)
        assertEquals(0, presetApplied.deck.bannerDurationSec)

        val serialized = presetApplied.toJson()
        val restored = CompanionTweaksConfig.fromJson(serialized)
        assertEquals(presetApplied, restored)

        val speedrunTweaked = restored.copy(
            speedrun = restored.speedrun.copy(simpleMode = true, showCentiseconds = false)
        )
        val afterReset = speedrunTweaked.resetCategory(CompanionSettingsCategory.SPEEDRUN)
        assertFalse(afterReset.speedrun.simpleMode)
        assertTrue(afterReset.speedrun.showCentiseconds)
        // Other categories remain untouched after per-widget reset
        assertEquals(CompanionBackgroundStyle.AMOLED_BLACK, afterReset.deck.backgroundStyle)

        // Per-game override precedence
        val global = CompanionTweaksConfig.DEFAULT
        val override = global.copy(deck = global.deck.copy(accentChoice = CompanionAccentChoice.EMERALD))
        val profileWithOverride = GameCompanionProfile(gameId = "g1", tweaksOverride = override)
        val profileGlobal = GameCompanionProfile(gameId = "g2", tweaksOverride = null)
        assertEquals(CompanionAccentChoice.EMERALD, CompanionTweaksResolver.effectiveFor(global, profileWithOverride).deck.accentChoice)
        assertEquals(CompanionAccentChoice.AUTO_CONSOLE, CompanionTweaksResolver.effectiveFor(global, profileGlobal).deck.accentChoice)
    }
}
