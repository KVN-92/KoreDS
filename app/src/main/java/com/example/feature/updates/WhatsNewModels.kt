package com.example.feature.updates

import androidx.compose.runtime.Immutable

@Immutable
data class WhatsNewChangeItem(
    val title: String,
    val detail: String
)

@Immutable
data class WhatsNewSplashContent(
    val versionLabel: String,
    val releaseTitle: String,
    val items: List<WhatsNewChangeItem>,
    val isFromCachedRelease: Boolean
)

/**
 * Pure domain logic for detecting post-update app launches, parsing GitHub Release
 * Markdown changelogs into clean highlights, and providing a bundled fallback when
 * an update was sideloaded manually without cached release notes.
 */
object WhatsNewEvaluator {

    fun normalizeVersionTag(raw: String): String =
        raw.trim().removePrefix("v").removePrefix("V")

    fun tagsMatch(tagA: String, tagB: String): Boolean {
        val a = normalizeVersionTag(tagA)
        val b = normalizeVersionTag(tagB)
        return a.isNotBlank() && b.isNotBlank() && a.equals(b, ignoreCase = true)
    }

    /**
     * Returns true when the app was upgraded since the user's last recorded session.
     * Brand-new fresh installs (no prior baseline and no cached update) return false
     * so we quietly record the baseline instead of interrupting first-time launch.
     */
    fun shouldShowSplash(
        installedVersionCode: Int,
        installedVersionName: String,
        lastSeenVersionCode: Int,
        lastSeenVersionName: String,
        pendingWhatsNewTag: String
    ): Boolean {
        val hasPriorBaseline = lastSeenVersionCode > 0 || lastSeenVersionName.isNotBlank()
        if (!hasPriorBaseline) {
            return pendingWhatsNewTag.isNotBlank() && tagsMatch(pendingWhatsNewTag, installedVersionName)
        }
        if (lastSeenVersionCode > 0 && installedVersionCode > lastSeenVersionCode) {
            return true
        }
        if (lastSeenVersionName.isNotBlank() &&
            !normalizeVersionTag(installedVersionName).equals(normalizeVersionTag(lastSeenVersionName), ignoreCase = true)
        ) {
            return true
        }
        return pendingWhatsNewTag.isNotBlank() && tagsMatch(pendingWhatsNewTag, installedVersionName)
    }

    fun resolveSplashContent(
        installedVersionName: String,
        pendingTag: String,
        pendingTitle: String,
        pendingNotes: String
    ): WhatsNewSplashContent {
        val normalizedInstalled = normalizeVersionTag(installedVersionName).ifBlank { "Latest" }
        val formattedVersion = "v$normalizedInstalled"
        val parsedCached = if (pendingNotes.isNotBlank()) parseMarkdownChangelog(pendingNotes) else emptyList()

        return if (parsedCached.isNotEmpty()) {
            val cleanTitle = pendingTitle.trim().takeIf { it.isNotBlank() }
                ?: "KoreDS ${pendingTag.trim().ifBlank { formattedVersion }}"
            WhatsNewSplashContent(
                versionLabel = pendingTag.trim().ifBlank { formattedVersion },
                releaseTitle = cleanTitle,
                items = parsedCached,
                isFromCachedRelease = true
            )
        } else {
            WhatsNewSplashContent(
                versionLabel = formattedVersion,
                releaseTitle = "KoreDS $formattedVersion",
                items = BundledChangelogCatalog.latestItems(),
                isFromCachedRelease = false
            )
        }
    }

    fun parseMarkdownChangelog(rawMarkdown: String): List<WhatsNewChangeItem> {
        if (rawMarkdown.isBlank()) return emptyList()
        val items = mutableListOf<WhatsNewChangeItem>()
        val bulletPrefixRegex = Regex("""^\s*(?:[-*•]|\d+\.)\s+(.+)$""")
        val boldLeadRegex = Regex("""^\*\*(.+?)\*\*\s*[:—–-]\s*(.+)$""")

        for (rawLine in rawMarkdown.lineSequence()) {
            val trimmed = rawLine.trim()
            if (trimmed.isBlank()) continue
            if (trimmed.startsWith("#") || trimmed.startsWith("---") || trimmed.startsWith("```")) continue
            if (trimmed.startsWith("Full Changelog:", ignoreCase = true)) continue

            val bulletMatch = bulletPrefixRegex.matchEntire(trimmed)
            val cleanedBody = (bulletMatch?.groupValues?.getOrNull(1) ?: trimmed)
                .replace(Regex("""`([^`]+)`"""), "$1")
                .trim()
            if (cleanedBody.length < 4) continue

            val boldLead = boldLeadRegex.matchEntire(cleanedBody)
            if (boldLead != null) {
                val title = boldLead.groupValues[1].trim()
                val detail = boldLead.groupValues[2]
                    .replace("**", "")
                    .trim()
                if (title.isNotBlank() && detail.isNotBlank()) {
                    items.add(WhatsNewChangeItem(title = title, detail = detail))
                }
            } else {
                val plain = cleanedBody.replace("**", "").trim()
                val colonIdx = plain.indexOf(": ")
                if (colonIdx in 3..48) {
                    items.add(
                        WhatsNewChangeItem(
                            title = plain.substring(0, colonIdx).trim(),
                            detail = plain.substring(colonIdx + 2).trim()
                        )
                    )
                } else {
                    items.add(WhatsNewChangeItem(title = "", detail = plain))
                }
            }
        }
        return items.take(12)
    }
}

/**
 * Bundled fallback highlights shipped inside the APK so sideloaded updates or offline
 * upgrades always show clear, human-readable changes on the What's New splash screen.
 */
object BundledChangelogCatalog {
    fun latestItems(): List<WhatsNewChangeItem> = listOf(
        WhatsNewChangeItem(
            title = "Streamlined One-Tap GitHub Updates",
            detail = "Scan for updates directly in Settings, watch the Download button fill live with progress, and tap Install right in place when finished."
        ),
        WhatsNewChangeItem(
            title = "Post-Update What's New Screen",
            detail = "Every time KoreDS updates, a clean full-screen summary highlights what changed with full touch and controller support."
        ),
        WhatsNewChangeItem(
            title = "Full-Screen Per-Game In-Game Companion",
            detail = "Enjoy a zero-chrome second-screen companion while playing with two-finger page swiping, a 2-second drop-down page banner, Speedrun Timer, Notes, Walkthrough Search, Quick Apps, Trophies, and System Vitals."
        ),
        WhatsNewChangeItem(
            title = "Controller-Only Bottom Shortcuts & Cleaner Settings",
            detail = "Bottom shortcut prompts now appear only when navigating with a gamepad, the active top-bar page stands out brighter, and Settings expands into a single full-width layout."
        )
    )
}
