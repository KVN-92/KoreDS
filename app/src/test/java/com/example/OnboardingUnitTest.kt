package com.example

import com.example.data.local.FaceButtonLayout
import com.example.data.local.RommAuthMode
import com.example.data.local.UserSettings
import com.example.feature.onboarding.OnboardingEvaluator
import com.example.feature.onboarding.OnboardingGuideCatalog
import com.example.feature.onboarding.OnboardingStep
import com.example.system.SystemPermissionState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class OnboardingUnitTest {

    private fun sampleSettings() = UserSettings(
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

    @Test
    fun onboardingEvaluator_showsOnlyOnTrueFreshInstallsAndRespectsSavedFlag() {
        // True fresh install -> show onboarding
        assertTrue(
            OnboardingEvaluator.shouldShowOnLaunch(
                savedOnboardingCompleted = null,
                lastSeenVersionCode = 0,
                lastSeenVersionName = "",
                hasConfiguredAccounts = false,
                hasExistingGames = false
            )
        )

        // Existing users auto-skip
        assertFalse(
            OnboardingEvaluator.shouldShowOnLaunch(
                savedOnboardingCompleted = null,
                lastSeenVersionCode = 15,
                lastSeenVersionName = "",
                hasConfiguredAccounts = false,
                hasExistingGames = false
            )
        )
        assertFalse(
            OnboardingEvaluator.shouldShowOnLaunch(
                savedOnboardingCompleted = null,
                lastSeenVersionCode = 0,
                lastSeenVersionName = "1.0-pre.15",
                hasConfiguredAccounts = false,
                hasExistingGames = false
            )
        )
        assertFalse(
            OnboardingEvaluator.shouldShowOnLaunch(
                savedOnboardingCompleted = null,
                lastSeenVersionCode = 0,
                lastSeenVersionName = "",
                hasConfiguredAccounts = true,
                hasExistingGames = false
            )
        )
        assertFalse(
            OnboardingEvaluator.shouldShowOnLaunch(
                savedOnboardingCompleted = null,
                lastSeenVersionCode = 0,
                lastSeenVersionName = "",
                hasConfiguredAccounts = false,
                hasExistingGames = true
            )
        )

        // Explicit flag always wins
        assertFalse(
            OnboardingEvaluator.shouldShowOnLaunch(
                savedOnboardingCompleted = true,
                lastSeenVersionCode = 0,
                lastSeenVersionName = "",
                hasConfiguredAccounts = false,
                hasExistingGames = false
            )
        )
        assertTrue(
            OnboardingEvaluator.shouldShowOnLaunch(
                savedOnboardingCompleted = false,
                lastSeenVersionCode = 15,
                lastSeenVersionName = "1.0-pre.15",
                hasConfiguredAccounts = true,
                hasExistingGames = true
            )
        )
    }

    @Test
    fun onboardingGuideCatalog_hasEightWarmStepsWithZeroAndroidPermissionJargon() {
        assertEquals(8, OnboardingStep.entries.size)
        val settings = sampleSettings()
        val perms = SystemPermissionState()
        val bannedConstants = listOf(
            "MANAGE_EXTERNAL_STORAGE",
            "SYSTEM_ALERT_WINDOW",
            "WRITE_SETTINGS",
            "PACKAGE_USAGE_STATS",
            "POST_NOTIFICATIONS",
            "REQUEST_INSTALL_PACKAGES",
            "BLUETOOTH_CONNECT",
            "ACCESS_COARSE_LOCATION",
            "READ_CALENDAR",
            "RECORD_AUDIO",
            "BIND_NOTIFICATION_LISTENER_SERVICE"
        )

        OnboardingStep.entries.forEach { step ->
            val guide = OnboardingGuideCatalog.resolve(
                step = step,
                focusedItemId = null,
                settings = settings,
                permissionState = perms,
                isDualScreenActive = true
            )
            assertTrue("Step ${step.name} title blank", guide.title.isNotBlank())
            assertTrue("Step ${step.name} explanation blank", guide.explanation.isNotBlank())
            assertTrue("Step ${step.name} tip blank", guide.tip.isNotBlank())
            bannedConstants.forEach { constant ->
                assertFalse("${step.name} contains raw constant $constant", guide.explanation.contains(constant))
                assertFalse("${step.name} tip contains raw constant $constant", guide.tip.contains(constant))
            }
        }

        val itemIds = listOf(
            "welcome_start", "welcome_skip",
            "layout_nintendo", "layout_ayn", "layout_xbox",
            "toggle_haptics", "toggle_sounds",
            "display_auto", "display_dual", "display_single",
            "refresh_30", "refresh_60", "refresh_120",
            "toggle_per_page_themes", "accent_cyan", "toggle_backdrop",
            "perm_storage", "perm_overlay", "perm_home", "perm_usage",
            "perm_brightness", "perm_notifications", "perm_updates",
            "more_permissions", "perm_battery", "perm_bluetooth",
            "perm_location", "perm_calendar", "perm_mic", "perm_dnd", "perm_media",
            "pick_workspace", "create_folders", "pick_sd", "rescan_emulators", "obtainium_pack",
            "preset_BALANCED_HUB", "toggle_glass_cards",
            "page_apps", "page_cloud", "page_trophies", "page_downloads",
            "connect_romm", "connect_ra", "finish_enter"
        )
        itemIds.forEach { id ->
            val guide = OnboardingGuideCatalog.resolve(
                step = OnboardingStep.PERMISSIONS,
                focusedItemId = id,
                settings = settings,
                permissionState = perms,
                isDualScreenActive = true
            )
            assertTrue("Item $id title blank", guide.title.isNotBlank())
            assertTrue("Item $id explanation blank", guide.explanation.isNotBlank())
            bannedConstants.forEach { constant ->
                assertFalse("Item $id contains raw constant $constant", guide.explanation.contains(constant))
                assertFalse("Item $id tip contains raw constant $constant", guide.tip.contains(constant))
            }
        }
    }

    @Test
    fun onboardingEssentialCounter_accountsForDualScreenMode() {
        val empty = SystemPermissionState()
        assertEquals(3, OnboardingGuideCatalog.essentialCount(isDualScreenActive = true))
        assertEquals(2, OnboardingGuideCatalog.essentialCount(isDualScreenActive = false))
        assertEquals(0, OnboardingGuideCatalog.countEssentialGranted(empty, isDualScreenActive = true))

        val partial = SystemPermissionState(hasAllFilesAccess = true, isDefaultHome = true, canDrawOverlays = false)
        assertEquals(2, OnboardingGuideCatalog.countEssentialGranted(partial, isDualScreenActive = true))
        assertEquals(2, OnboardingGuideCatalog.countEssentialGranted(partial, isDualScreenActive = false))

        val all = SystemPermissionState(hasAllFilesAccess = true, isDefaultHome = true, canDrawOverlays = true)
        assertEquals(3, OnboardingGuideCatalog.countEssentialGranted(all, isDualScreenActive = true))
    }
}
