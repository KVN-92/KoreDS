package com.example.util

import java.text.Normalizer
import java.util.Locale

data class ArtIndexEntry(
    val fileName: String,
    val normalized: String,
    val matchKey: String,
    val tokens: Set<String>,
    val qualityScore: Double,
    val isSymlink: Boolean = false
)

class NormalizedArtIndex(entries: List<ArtIndexEntry>) {
    val allEntries: List<ArtIndexEntry> = entries
    val exactByKey: Map<String, List<ArtIndexEntry>> = entries
        .filter { it.matchKey.isNotBlank() }
        .groupBy { it.matchKey }
        .mapValues { (_, list) ->
            list.sortedWith(
                compareByDescending<ArtIndexEntry> { it.qualityScore }
                    .thenBy { it.isSymlink }
                    .thenBy { it.fileName }
            )
        }
}

object TitleNormalizer {
    private val leadingNumberRegex = Regex("^\\d{3,4}\\s*[-_.]\\s*")
    private val bracketTagRegex = Regex("\\[[^\\]]*\\]")
    private val parenTagRegex = Regex("\\([^)]*\\)")
    private val discTagRegex = Regex("\\((Disc|Disk|Side)\\s*\\d+[^)]*\\)", RegexOption.IGNORE_CASE)
    private val libretroSanitizeRegex = Regex("[&*/:`<>?\\\\|\"]")
    private val nonAlphaNumRegex = Regex("[^a-z0-9]+")
    private val multiSpaceRegex = Regex("\\s+")
    private val diacriticMarksRegex = Regex("\\p{M}+")
    private val trailingArticleRegex = Regex(",\\s+(the|a|an)(?=\\s*[-:]|\\s*$)", RegexOption.IGNORE_CASE)
    private val apostropheRegex = Regex("['\u2019`]")
    private val knownExtensionRegex = Regex(
        "\\.(png|jpe?g|webp|gif|nds|dsi|ids|3ds|cci|cia|cxi|3dsx|gba|agb|gbc|gb|dmg|" +
            "sfc|smc|fig|nes|fds|unf|z64|n64|v64|ndd|rvz|iso|gcm|gcz|ciso|dol|wbfs|wia|" +
            "wua|wux|wud|rpx|wuhb|nsp|xci|nsz|nro|chd|pbp|cue|m3u|cso|zso|gz|vpk|psvita|" +
            "pkg|ps3|ps4|bin|xiso|xex|zar|god|gdi|cdi|md|gen|smd|p8|scummvm|svm|swf|xp3|" +
            "exe|zip|7z|rar)$",
        RegexOption.IGNORE_CASE
    )
    private val numericEntityRegex = Regex("&#(\\d+);")
    private val hexEntityRegex = Regex("&#x([0-9a-fA-F]+);")
    private val trailingNumberTokenRegex = Regex("^\\d+$")

    private val stopArticles = setOf("the", "a", "an")
    private val romanToArabic = mapOf(
        "ii" to "2",
        "iii" to "3",
        "iv" to "4",
        "v" to "5",
        "vi" to "6",
        "vii" to "7",
        "viii" to "8",
        "ix" to "9",
        "x" to "10",
        "xi" to "11",
        "xii" to "12"
    )

    private val unreservedUriBytes: BooleanArray = BooleanArray(128).apply {
        for (c in 'A'..'Z') this[c.code] = true
        for (c in 'a'..'z') this[c.code] = true
        for (c in '0'..'9') this[c.code] = true
        this['-'.code] = true
        this['.'.code] = true
        this['_'.code] = true
        this['~'.code] = true
    }

    fun displayTitleFromFileName(fileName: String): String {
        val noExt = stripKnownExtensions(fileName)
        val discMatch = discTagRegex.find(noExt)?.value
        var cleaned = noExt
            .replace(leadingNumberRegex, "")
            .replace(bracketTagRegex, " ")
            .replace(parenTagRegex, " ")
            .replace('_', ' ')
            .replace(multiSpaceRegex, " ")
            .trim()
        if (cleaned.isEmpty()) {
            cleaned = noExt.trim()
        }
        return if (discMatch != null && !cleaned.contains(discMatch, ignoreCase = true)) {
            "$cleaned $discMatch"
        } else {
            cleaned
        }
    }

    fun normalizeForMatch(raw: String): String {
        val strippedExt = stripKnownExtensions(raw)
        val withoutTags = strippedExt
            .replace(leadingNumberRegex, "")
            .replace(bracketTagRegex, " ")
            .replace(parenTagRegex, " ")
            .replace(trailingArticleRegex, "")
        val asciiFolded = diacriticMarksRegex.replace(
            Normalizer.normalize(withoutTags, Normalizer.Form.NFD),
            ""
        )
        val base = asciiFolded
            .lowercase(Locale.US)
            .replace(apostropheRegex, "")
            .replace("&", " and ")
            .replace(nonAlphaNumRegex, " ")
            .trim()
        if (base.isEmpty()) return ""

        val rawTokens = base.split(multiSpaceRegex).filter { it.isNotBlank() }
        if (rawTokens.isEmpty()) return ""

        val normalizedTokens = rawTokens.mapIndexed { index, token ->
            if (index > 0) {
                romanToArabic[token] ?: token
            } else {
                token
            }
        }
        return normalizedTokens.joinToString(" ")
    }

    fun matchKey(raw: String): String {
        val norm = normalizeForMatch(raw)
        if (norm.isBlank()) return ""
        val tokens = norm.split(' ').filter { it.isNotBlank() }
        val filtered = tokens.filterNot { it in stopArticles }
        return if (filtered.isNotEmpty()) filtered.joinToString(" ") else norm
    }

    fun sanitizeForLibretroFileName(title: String): String {
        return title.replace(libretroSanitizeRegex, "_").trim()
    }

    /** Pure JVM RFC-3986 UTF-8 path segment encoder (no dependency on android.net.Uri). */
    fun encodeUrlPathSegment(segment: String): String {
        val bytes = segment.toByteArray(Charsets.UTF_8)
        val sb = StringBuilder(bytes.size * 2)
        val hexDigits = "0123456789ABCDEF"
        for (rawByte in bytes) {
            val b = rawByte.toInt() and 0xFF
            if (b < 128 && unreservedUriBytes[b]) {
                sb.append(b.toChar())
            } else {
                sb.append('%')
                sb.append(hexDigits[(b ushr 4) and 0x0F])
                sb.append(hexDigits[b and 0x0F])
            }
        }
        return sb.toString()
    }

    /** Decodes common HTML entities returned by Apache directory listings. */
    fun htmlUnescape(raw: String): String {
        if (!raw.contains('&')) return raw
        var out = raw
            .replace("&quot;", "\"")
            .replace("&#39;", "'")
            .replace("&apos;", "'")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
        out = numericEntityRegex.replace(out) { m ->
            val code = m.groupValues[1].toIntOrNull()
            if (code != null && code in 1..0x10FFFF) String(Character.toChars(code)) else m.value
        }
        out = hexEntityRegex.replace(out) { m ->
            val code = m.groupValues[1].toIntOrNull(16)
            if (code != null && code in 1..0x10FFFF) String(Character.toChars(code)) else m.value
        }
        // Unescape &amp; last so double-encoded sequences like &amp;lt; don't unescape twice.
        return out.replace("&amp;", "&")
    }

    fun candidateQualityScore(fileName: String, isSymlink: Boolean = false): Double {
        val lower = fileName.lowercase(Locale.US)
        var score = 0.0

        // Region preference bonus (USA retail > USA multi > World > Europe > En > Japan)
        score += when {
            lower.contains("(usa)") -> 0.08
            lower.contains("(usa,") -> 0.072
            lower.contains("(world") -> 0.065
            lower.contains("(europe") -> 0.05
            lower.contains("(en") -> 0.035
            lower.contains("(japan") -> 0.02
            else -> 0.0
        }

        // Strongly penalize demos, kiosks, betas, protos, unlicensed, and alternate editions
        if (lower.contains("(demo") || lower.contains("(kiosk") || lower.contains("(sample") ||
            lower.contains("(promo") || lower.contains("(trial")
        ) {
            score -= 0.18
        }
        if (lower.contains("(beta") || lower.contains("(proto") || lower.contains("(alpha") ||
            lower.contains("(debug") || lower.contains("(test")
        ) {
            score -= 0.16
        }
        if (lower.contains("(unl)") || lower.contains("(pirate") ||
            lower.contains("(aftermarket") || lower.contains("(homebrew")
        ) {
            score -= 0.09
        }
        if (lower.contains("(virtual console") || lower.contains("(switch online") ||
            lower.contains("(arcade archives") || lower.contains("(alt")
        ) {
            score -= 0.04
        }

        if (isSymlink) {
            score -= 0.005
        }
        return score
    }

    fun buildArtIndex(
        fileNames: List<String>,
        symlinkNames: Set<String> = emptySet()
    ): NormalizedArtIndex {
        val entries = ArrayList<ArtIndexEntry>(fileNames.size)
        val seen = HashSet<String>(fileNames.size)
        for (name in fileNames) {
            if (!seen.add(name)) continue
            val normalized = normalizeForMatch(name)
            if (normalized.isBlank()) continue
            val key = matchKeyFromNormalized(normalized)
            val tokens = key.split(' ').filter { it.isNotBlank() }.toSet()
            val isSymlink = name in symlinkNames
            entries += ArtIndexEntry(
                fileName = name,
                normalized = normalized,
                matchKey = key,
                tokens = tokens,
                qualityScore = candidateQualityScore(name, isSymlink = isSymlink),
                isSymlink = isSymlink
            )
        }
        return NormalizedArtIndex(entries)
    }

    fun bestMatchFromIndex(
        queryTitle: String,
        rawFileName: String? = null,
        index: NormalizedArtIndex,
        minScore: Double = 0.62
    ): ArtIndexEntry? {
        if (index.allEntries.isEmpty()) return null

        val queryKeys = linkedSetOf<String>()
        val normTitleKey = matchKey(queryTitle)
        if (normTitleKey.isNotBlank()) queryKeys += normTitleKey
        if (!rawFileName.isNullOrBlank()) {
            val fileKey = matchKey(displayTitleFromFileName(rawFileName))
            if (fileKey.isNotBlank()) queryKeys += fileKey
            val rawKey = matchKey(rawFileName)
            if (rawKey.isNotBlank()) queryKeys += rawKey
        }
        if (queryKeys.isEmpty()) return null

        // Pass 1: O(1) exact normalized key match (already sorted by qualityScore desc, non-symlink first)
        for (qKey in queryKeys) {
            val exactMatches = index.exactByKey[qKey]
            if (!exactMatches.isNullOrEmpty()) {
                return exactMatches.first()
            }
        }

        // Pass 2: Fast fuzzy token-overlap scan over pre-normalized entries
        var bestEntry: ArtIndexEntry? = null
        var bestBaseScore = 0.0
        var bestTotalScore = Double.NEGATIVE_INFINITY

        val primaryQueries = queryKeys.map { qKey ->
            val qTokens = qKey.split(' ').filter { it.isNotBlank() }.toSet()
            val qTrailingNum = qKey.substringAfterLast(' ', "").takeIf { trailingNumberTokenRegex.matches(it) }
            Triple(qKey, qTokens, qTrailingNum)
        }

        for (entry in index.allEntries) {
            if (entry.tokens.isEmpty()) continue
            val candTrailingNum = entry.matchKey.substringAfterLast(' ', "")
                .takeIf { trailingNumberTokenRegex.matches(it) }

            for ((qKey, qTokens, qTrailingNum) in primaryQueries) {
                if (qTokens.isEmpty()) continue

                val intersection = qTokens.count { it in entry.tokens }.toDouble()
                if (intersection == 0.0) continue
                val union = (qTokens.size + entry.tokens.size).toDouble() - intersection
                var baseScore = intersection / union

                val tokenRatio = minOf(qTokens.size, entry.tokens.size).toDouble() /
                    maxOf(qTokens.size, entry.tokens.size).toDouble()
                if (tokenRatio >= 0.5 && (entry.matchKey.startsWith(qKey) || qKey.startsWith(entry.matchKey))) {
                    baseScore += 0.12
                }

                // Prevent sequel mismatches like "Super Mario Bros 2" matching "Super Mario Bros 3"
                if (qTrailingNum != null && candTrailingNum != null && qTrailingNum != candTrailingNum) {
                    baseScore -= 0.25
                } else if (qTrailingNum != null && candTrailingNum == null && qTrailingNum != "1") {
                    baseScore -= 0.25
                } else if (qTrailingNum == null && candTrailingNum != null && candTrailingNum != "1") {
                    baseScore -= 0.25
                }

                if (baseScore < minScore) continue
                val totalScore = baseScore + entry.qualityScore
                if (totalScore > bestTotalScore ||
                    (totalScore == bestTotalScore && bestEntry != null && !entry.isSymlink && bestEntry.isSymlink)
                ) {
                    bestBaseScore = baseScore
                    bestTotalScore = totalScore
                    bestEntry = entry
                }
            }
        }

        return if (bestBaseScore >= minScore) bestEntry else null
    }

    fun bestFuzzyMatch(
        queryTitle: String,
        candidates: List<String>,
        minScore: Double = 0.62
    ): String? {
        if (candidates.isEmpty()) return null
        val index = buildArtIndex(candidates)
        return bestMatchFromIndex(
            queryTitle = queryTitle,
            rawFileName = null,
            index = index,
            minScore = minScore
        )?.fileName
    }

    private fun stripKnownExtensions(raw: String): String {
        var result = raw.trim()
        repeat(2) {
            val updated = knownExtensionRegex.replace(result, "")
            if (updated == result) return result
            result = updated
        }
        return result
    }

    private fun matchKeyFromNormalized(norm: String): String {
        val tokens = norm.split(' ').filter { it.isNotBlank() }
        val filtered = tokens.filterNot { it in stopArticles }
        return if (filtered.isNotEmpty()) filtered.joinToString(" ") else norm
    }
}
