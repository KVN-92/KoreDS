package com.example

import com.example.feature.updates.BundledChangelogCatalog
import com.example.feature.updates.WhatsNewEvaluator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Unit tests for post-update version detection, GitHub Markdown changelog parsing,
 * and bundled What's New fallback resolution.
 */
class WhatsNewUpdatesUnitTest {

    @Test
    fun whatsNewEvaluator_detectsUpgradesWithoutTriggeringOnFreshInstallOrSameVersion() {
        // Brand-new fresh install stays quiet
        assertFalse(
            WhatsNewEvaluator.shouldShowSplash(
                installedVersionCode = 10,
                installedVersionName = "1.0.0",
                lastSeenVersionCode = 0,
                lastSeenVersionName = "",
                pendingWhatsNewTag = ""
            )
        )

        // Same version already seen stays quiet
        assertFalse(
            WhatsNewEvaluator.shouldShowSplash(
                installedVersionCode = 10,
                installedVersionName = "1.0.0",
                lastSeenVersionCode = 10,
                lastSeenVersionName = "1.0.0",
                pendingWhatsNewTag = ""
            )
        )

        // Newer versionCode triggers What's New splash
        assertTrue(
            WhatsNewEvaluator.shouldShowSplash(
                installedVersionCode = 11,
                installedVersionName = "1.0.1",
                lastSeenVersionCode = 10,
                lastSeenVersionName = "1.0.0",
                pendingWhatsNewTag = ""
            )
        )

        // Newer versionName (e.g. pre-release tag bump) triggers What's New splash
        assertTrue(
            WhatsNewEvaluator.shouldShowSplash(
                installedVersionCode = 10,
                installedVersionName = "1.0.1-pre2",
                lastSeenVersionCode = 10,
                lastSeenVersionName = "1.0.1-pre1",
                pendingWhatsNewTag = ""
            )
        )

        // Cached pending update tag matching newly installed version triggers splash
        assertTrue(
            WhatsNewEvaluator.shouldShowSplash(
                installedVersionCode = 10,
                installedVersionName = "1.2.0",
                lastSeenVersionCode = 10,
                lastSeenVersionName = "1.2.0",
                pendingWhatsNewTag = "v1.2.0"
            )
        )
    }

    @Test
    fun whatsNewEvaluator_parsesGitHubMarkdownAndFallsBackToBundledChangelog() {
        val markdown = """
            ## What's New
            - **Faster Scanning**: Library folder scans now finish twice as fast.
            - **Cleaner Updates**: Download button fills like a progress bar and flips to Install.
            - Fixed controller focus jump on launch
            Full Changelog: https://github.com/KVN-92/KoreDS/compare/v1.0...v1.1
        """.trimIndent()

        val cached = WhatsNewEvaluator.resolveSplashContent(
            installedVersionName = "1.1.0",
            pendingTag = "v1.1.0",
            pendingTitle = "KoreDS v1.1.0 Pre-Release",
            pendingNotes = markdown
        )
        assertTrue(cached.isFromCachedRelease)
        assertEquals("v1.1.0", cached.versionLabel)
        assertEquals(3, cached.items.size)
        assertEquals("Faster Scanning", cached.items[0].title)
        assertEquals("Library folder scans now finish twice as fast.", cached.items[0].detail)
        assertEquals("Cleaner Updates", cached.items[1].title)
        assertEquals("", cached.items[2].title)
        assertEquals("Fixed controller focus jump on launch", cached.items[2].detail)

        // Empty cached notes fall back to bundled release highlights
        val fallback = WhatsNewEvaluator.resolveSplashContent(
            installedVersionName = "1.1.0",
            pendingTag = "",
            pendingTitle = "",
            pendingNotes = ""
        )
        assertFalse(fallback.isFromCachedRelease)
        assertEquals("v1.1.0", fallback.versionLabel)
        assertEquals(BundledChangelogCatalog.latestItems().size, fallback.items.size)
        assertTrue(fallback.items.isNotEmpty())

        // GitHub warning callouts and Build & Install Notes are excluded
        val githubBody = """
            ## KoreDS `v1.0-pre.13` — Pre-Release Summary

            > ⚠️ **Action Needed**: Informational callout that should be ignored.

            ### What Changed in This Update
            - **Per-Page Themes**: Each tab uses its own color accent.

            ### Build & Install Notes
            - **APK Asset**: `KoreDS-v1.0-pre.13-release.apk` (Build `65001301`)
            - **Signing**: Persistent key
        """.trimIndent()
        val parsedGithub = WhatsNewEvaluator.parseMarkdownChangelog(githubBody)
        assertEquals(1, parsedGithub.size)
        assertEquals("Per-Page Themes", parsedGithub[0].title)
        assertEquals("Each tab uses its own color accent.", parsedGithub[0].detail)
    }
}
