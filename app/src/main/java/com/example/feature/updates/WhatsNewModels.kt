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
            if (trimmed.startsWith("### Build & Install Notes", ignoreCase = true)) break
            if (trimmed.startsWith(">")) continue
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
            title = "Per-Page Colored Themes",
            detail = "Every top-level page now carries its own accent color across both screens, with a Settings toggle to lock to one global accent anytime."
        ),
        WhatsNewChangeItem(
            title = "Redesigned Top Bar & Quick Settings Blade",
            detail = "Centered L2/R2 page switcher, bare top-right status icons with a percentage-fill battery, and a flush right-edge Obsidian Glass Quick Settings blade."
        ),
        WhatsNewChangeItem(
            title = "Accurate Hardware Vitals",
            detail = "SoC temperature readings now sit alongside live CPU peak GHz, GPU MHz, RAM GB, and Power W across Home, In-Game Companion, and Quick Settings."
        ),
        WhatsNewChangeItem(
            title = "L2/R2 Page Switch & AYN/Nintendo Auto A/B Swap",
            detail = "L2/R2 switch top-level pages while L1/R1 handle sub-tabs and filters. Picking Nintendo or AYN automatically swaps physical A/B confirm and cancel signals."
        ),
        WhatsNewChangeItem(
            title = "Vertical 6×3 Android Apps A–Z Grid",
            detail = "Browse Android apps vertically in a crisp 6×3 viewport with alphabetical section dividers and a far-right # A–Z jump rail for D-pad and touch."
        ),
        WhatsNewChangeItem(
            title = "SAF-Only Pickers & Controller Reliability",
            detail = "Replaced raw directory text fields with clean Android folder pickers and resolved focus recovery, trigger latch, and companion modal input bugs."
        )
    )
}
