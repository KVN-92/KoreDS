package com.example.util

import java.util.Locale

object TitleNormalizer {
    private val leadingNumberRegex = Regex("^\\d{3,4}\\s*[-_.]\\s*")
    private val bracketTagRegex = Regex("\\[[^\\]]*\\]")
    private val parenTagRegex = Regex("\\([^)]*\\)")
    private val discTagRegex = Regex("\\((Disc|Disk|Side)\\s*\\d+[^)]*\\)", RegexOption.IGNORE_CASE)
    private val libretroSanitizeRegex = Regex("[&*/:`<>?\\\\|\"]")
    private val nonAlphaNumRegex = Regex("[^a-z0-9]+")

    fun displayTitleFromFileName(fileName: String): String {
        val noExt = fileName.substringBeforeLast('.', fileName)
        val discMatch = discTagRegex.find(noExt)?.value
        var cleaned = noExt
            .replace(leadingNumberRegex, "")
            .replace(bracketTagRegex, " ")
            .replace(parenTagRegex, " ")
            .replace('_', ' ')
            .replace(Regex("\\s+"), " ")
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
        val base = raw
            .substringBeforeLast('.', raw)
            .replace(leadingNumberRegex, "")
            .replace(bracketTagRegex, " ")
            .replace(parenTagRegex, " ")
            .lowercase(Locale.US)
            .replace("&", " and ")
            .replace(nonAlphaNumRegex, " ")
            .trim()
        return base.replace(Regex("\\s+"), " ")
    }

    fun sanitizeForLibretroFileName(title: String): String {
        return title.replace(libretroSanitizeRegex, "_").trim()
    }

    fun bestFuzzyMatch(
        queryTitle: String,
        candidates: List<String>,
        minScore: Double = 0.62
    ): String? {
        val normQuery = normalizeForMatch(queryTitle)
        if (normQuery.isBlank() || candidates.isEmpty()) return null
        val queryTokens = normQuery.split(' ').filter { it.isNotBlank() }.toSet()

        var bestCandidate: String? = null
        var bestScore = 0.0

        for (candidate in candidates) {
            val normCand = normalizeForMatch(candidate)
            if (normCand.isBlank()) continue

            val regionBonus = when {
                candidate.contains("(USA", ignoreCase = true) -> 0.04
                candidate.contains("(World", ignoreCase = true) -> 0.035
                candidate.contains("(Europe", ignoreCase = true) -> 0.025
                else -> 0.0
            }

            if (normCand == normQuery) {
                val exactScore = 1.0 + regionBonus
                if (exactScore > bestScore) {
                    bestScore = exactScore
                    bestCandidate = candidate
                }
                continue
            }

            val candTokens = normCand.split(' ').filter { it.isNotBlank() }.toSet()
            if (candTokens.isEmpty() || queryTokens.isEmpty()) continue

            val intersection = queryTokens.intersect(candTokens).size.toDouble()
            val union = queryTokens.union(candTokens).size.toDouble()
            var score = intersection / union

            if (normCand.startsWith(normQuery) || normQuery.startsWith(normCand)) {
                score += 0.15
            }
            score += regionBonus

            if (score > bestScore) {
                bestScore = score
                bestCandidate = candidate
            }
        }

        return if (bestScore >= minScore) bestCandidate else null
    }
}
