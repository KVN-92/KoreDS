package com.example.data.remote

import android.net.Uri
import com.example.data.local.GameEntity
import com.example.data.local.KoreDao
import com.example.data.local.RaConsoleGameEntity
import com.example.model.ConsoleCatalog
import com.example.util.TitleNormalizer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

data class RaRecentUnlock(
    val achievementId: Int,
    val title: String,
    val description: String,
    val points: Int,
    val gameTitle: String,
    val consoleName: String,
    val badgeUrl: String,
    val dateUnlocked: String,
    val isHardcore: Boolean
)

data class RaPlayedGameProgress(
    val gameId: Int,
    val title: String,
    val consoleName: String,
    val iconUrl: String,
    val numPossible: Int,
    val unlockedSoftcore: Int,
    val unlockedHardcore: Int,
    val lastPlayed: String
)

data class RaUserProfile(
    val username: String,
    val motto: String,
    val avatarUrl: String,
    val hardcorePoints: Int,
    val softcorePoints: Int,
    val trueRatioPoints: Int,
    val rank: Int?,
    val recentUnlocks: List<RaRecentUnlock>,
    val playedGames: List<RaPlayedGameProgress>
)

data class RaAchievementItem(
    val id: Int,
    val title: String,
    val description: String,
    val points: Int,
    val badgeUrl: String,
    val unlockedSoftcore: Boolean,
    val unlockedHardcore: Boolean,
    val displayOrder: Int
)

data class RaGameProgressDetail(
    val raGameId: Int,
    val title: String,
    val consoleName: String,
    val iconUrl: String?,
    val totalAchievements: Int,
    val unlockedSoftcore: Int,
    val unlockedHardcore: Int,
    val achievements: List<RaAchievementItem>
)

data class RaMd5VerificationResult(
    val md5Hex: String?,
    val methodNote: String,
    val matchedRaGameId: Int?,
    val matchedTitle: String?,
    val matchedByHash: Boolean
)

class RetroAchievementsClient(
    private val dao: KoreDao,
    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .build()
) {
    private val apiRoot = "https://retroachievements.org/API"
    private val mediaRoot = "https://media.retroachievements.org"
    private val gameDetailCache = com.example.core.network.BoundedLruCache<Int, RaGameProgressDetail>(maxEntries = 64)

    suspend fun fetchUserProfileAndProgress(
        username: String,
        apiKey: String
    ): Result<RaUserProfile> = withContext(Dispatchers.IO) {
        runCatching {
            val u = Uri.encode(username.trim())
            val y = Uri.encode(apiKey.trim())

            val summaryUrl = "$apiRoot/API_GetUserSummary.php?z=$u&y=$y&u=$u&g=12&a=12"
            val summaryJson = executeGetJson(summaryUrl)

            val recentPlayedUrl = "$apiRoot/API_GetUserRecentlyPlayedGames.php?z=$u&y=$y&u=$u&c=24"
            val recentPlayedArray = runCatching { executeGetArray(recentPlayedUrl) }.getOrNull()

            val userPic = summaryJson.optString("UserPic", "/UserPic/${username.trim()}.png")
            val avatarUrl = if (userPic.startsWith("http")) userPic else "$mediaRoot$userPic"

            val recentUnlocks = parseRecentAchievements(summaryJson.optJSONObject("RecentAchievements"))
            val playedGames = parseRecentlyPlayed(recentPlayedArray, summaryJson.optJSONObject("RecentlyPlayed"))

            RaUserProfile(
                username = summaryJson.optString("User").ifBlank { username.trim() },
                motto = summaryJson.optString("Motto"),
                avatarUrl = avatarUrl,
                hardcorePoints = summaryJson.optInt("TotalPoints", 0),
                softcorePoints = summaryJson.optInt("TotalSoftcorePoints", 0),
                trueRatioPoints = summaryJson.optInt("TotalTruePoints", 0),
                rank = summaryJson.optInt("Rank", 0).takeIf { it > 0 },
                recentUnlocks = recentUnlocks,
                playedGames = playedGames
            )
        }
    }

    suspend fun resolveAndFetchGameProgress(
        game: GameEntity,
        username: String,
        apiKey: String
    ): Result<RaGameProgressDetail?> = withContext(Dispatchers.IO) {
        runCatching {
            if (game.isAndroidApp || username.isBlank() || apiKey.isBlank()) return@runCatching null
            val raConsoleId = ConsoleCatalog.getBySlug(game.consoleSlug)?.raConsoleId ?: return@runCatching null

            val resolvedId = game.raGameId ?: matchLocalGameToRaId(game, raConsoleId, username, apiKey)
                ?: return@runCatching null

            val u = Uri.encode(username.trim())
            val y = Uri.encode(apiKey.trim())
            val url = "$apiRoot/API_GetGameInfoAndUserProgress.php?z=$u&y=$y&u=$u&g=$resolvedId"
            val obj = executeGetJson(url)

            val achContainer = obj.optJSONObject("Achievements")
            val items = mutableListOf<RaAchievementItem>()
            if (achContainer != null) {
                val keys = achContainer.keys()
                while (keys.hasNext()) {
                    val key = keys.next()
                    val ach = achContainer.optJSONObject(key) ?: continue
                    val id = ach.optInt("ID", key.toIntOrNull() ?: 0)
                    val badgeName = ach.optString("BadgeName")
                    val dateEarned = ach.optString("DateEarned")
                    val dateHardcore = ach.optString("DateEarnedHardcore")
                    val isHardcore = dateHardcore.isNotBlank() && dateHardcore != "null"
                    val isSoftcore = isHardcore || (dateEarned.isNotBlank() && dateEarned != "null")
                    val badgeSuffix = if (isSoftcore) ".png" else "_lock.png"

                    items += RaAchievementItem(
                        id = id,
                        title = ach.optString("Title"),
                        description = ach.optString("Description"),
                        points = ach.optInt("Points", 0),
                        badgeUrl = "$mediaRoot/Badge/$badgeName$badgeSuffix",
                        unlockedSoftcore = isSoftcore,
                        unlockedHardcore = isHardcore,
                        displayOrder = ach.optInt("DisplayOrder", 999)
                    )
                }
            }

            val sorted = items.sortedWith(
                compareByDescending<RaAchievementItem> { it.unlockedHardcore }
                    .thenByDescending { it.unlockedSoftcore }
                    .thenBy { it.displayOrder }
            )

            val total = obj.optInt("NumAchievements", sorted.size)
            val softCount = sorted.count { it.unlockedSoftcore }
            val hardCount = sorted.count { it.unlockedHardcore }

            dao.updateGameRaSummary(
                gameId = game.id,
                raGameId = resolvedId,
                total = total,
                softcore = softCount,
                hardcore = hardCount
            )

            val iconPath = obj.optString("ImageIcon")
            RaGameProgressDetail(
                raGameId = resolvedId,
                title = obj.optString("Title", game.title),
                consoleName = obj.optString("ConsoleName"),
                iconUrl = iconPath.takeIf { it.isNotBlank() }?.let { "$mediaRoot$it" },
                totalAchievements = total,
                unlockedSoftcore = softCount,
                unlockedHardcore = hardCount,
                achievements = sorted
            ).also { gameDetailCache[resolvedId] = it }
        }
    }

    suspend fun fetchGameProgressById(
        raGameId: Int,
        fallbackTitle: String,
        fallbackConsole: String,
        username: String,
        apiKey: String
    ): Result<RaGameProgressDetail?> = withContext(Dispatchers.IO) {
        if (raGameId <= 0 || username.isBlank() || apiKey.isBlank()) {
            return@withContext Result.success(null)
        }
        gameDetailCache[raGameId]?.let { return@withContext Result.success(it) }
        runCatching {
            val u = Uri.encode(username.trim())
            val y = Uri.encode(apiKey.trim())
            val url = "$apiRoot/API_GetGameInfoAndUserProgress.php?z=$u&y=$y&u=$u&g=$raGameId"
            val obj = executeGetJson(url)

            val achContainer = obj.optJSONObject("Achievements")
            val items = mutableListOf<RaAchievementItem>()
            if (achContainer != null) {
                val keys = achContainer.keys()
                while (keys.hasNext()) {
                    val key = keys.next()
                    val ach = achContainer.optJSONObject(key) ?: continue
                    val id = ach.optInt("ID", key.toIntOrNull() ?: 0)
                    val badgeName = ach.optString("BadgeName")
                    val dateEarned = ach.optString("DateEarned")
                    val dateHardcore = ach.optString("DateEarnedHardcore")
                    val isHardcore = dateHardcore.isNotBlank() && dateHardcore != "null"
                    val isSoftcore = isHardcore || (dateEarned.isNotBlank() && dateEarned != "null")
                    val badgeSuffix = if (isSoftcore) ".png" else "_lock.png"

                    items += RaAchievementItem(
                        id = id,
                        title = ach.optString("Title"),
                        description = ach.optString("Description"),
                        points = ach.optInt("Points", 0),
                        badgeUrl = "$mediaRoot/Badge/$badgeName$badgeSuffix",
                        unlockedSoftcore = isSoftcore,
                        unlockedHardcore = isHardcore,
                        displayOrder = ach.optInt("DisplayOrder", 999)
                    )
                }
            }

            val sorted = items.sortedWith(
                compareByDescending<RaAchievementItem> { it.unlockedHardcore }
                    .thenByDescending { it.unlockedSoftcore }
                    .thenBy { it.displayOrder }
            )
            val total = obj.optInt("NumAchievements", sorted.size)
            val softCount = sorted.count { it.unlockedSoftcore }
            val hardCount = sorted.count { it.unlockedHardcore }
            val iconPath = obj.optString("ImageIcon")

            RaGameProgressDetail(
                raGameId = raGameId,
                title = obj.optString("Title").ifBlank { fallbackTitle },
                consoleName = obj.optString("ConsoleName").ifBlank { fallbackConsole },
                iconUrl = iconPath.takeIf { it.isNotBlank() }?.let { "$mediaRoot$it" },
                totalAchievements = total,
                unlockedSoftcore = softCount,
                unlockedHardcore = hardCount,
                achievements = sorted
            ).also { gameDetailCache[raGameId] = it }
        }
    }

    /**
     * Explicit on-demand ROM MD5 calculation + RetroAchievements catalog verification invoked
     * from the Per-Game Metadata Editor.
     */
    suspend fun verifyAndMatchGameByMd5(
        game: GameEntity,
        username: String,
        apiKey: String
    ): Result<RaMd5VerificationResult> = withContext(Dispatchers.IO) {
        runCatching {
            val hashRes = com.example.util.RomHasher.computeRaMd5(game.filePath, game.consoleSlug)
            val md5 = hashRes?.md5Hex?.lowercase()
            val method = hashRes?.methodNote ?: "File too large or unreadable for cartridge MD5"

            val raConsoleId = ConsoleCatalog.getBySlug(game.consoleSlug)?.raConsoleId
            if (raConsoleId == null || username.isBlank() || apiKey.isBlank()) {
                dao.updateGameMd5AndRaId(game.id, md5, game.raGameId)
                return@runCatching RaMd5VerificationResult(
                    md5Hex = md5,
                    methodNote = method,
                    matchedRaGameId = game.raGameId,
                    matchedTitle = null,
                    matchedByHash = false
                )
            }

            ensureConsoleCatalogLoaded(
                raConsoleId = raConsoleId,
                username = username,
                apiKey = apiKey,
                requireHashes = md5 != null
            )

            val catalog = dao.getRaGamesForConsole(raConsoleId)
            val hashHit = if (md5 != null) {
                catalog.firstOrNull { entry ->
                    entry.hashesCsv.isNotBlank() &&
                        entry.hashesCsv.split(',').any { it.equals(md5, ignoreCase = true) }
                }
            } else {
                null
            }

            if (hashHit != null) {
                dao.updateGameMd5AndRaId(game.id, md5, hashHit.raGameId)
                return@runCatching RaMd5VerificationResult(
                    md5Hex = md5,
                    methodNote = method,
                    matchedRaGameId = hashHit.raGameId,
                    matchedTitle = hashHit.title,
                    matchedByHash = true
                )
            }

            val titleHitId = matchCatalogByTitle(game, catalog)
            val titleHit = catalog.firstOrNull { it.raGameId == titleHitId }
            dao.updateGameMd5AndRaId(game.id, md5, titleHit?.raGameId ?: game.raGameId)

            RaMd5VerificationResult(
                md5Hex = md5,
                methodNote = method,
                matchedRaGameId = titleHit?.raGameId,
                matchedTitle = titleHit?.title,
                matchedByHash = false
            )
        }
    }

    private suspend fun ensureConsoleCatalogLoaded(
        raConsoleId: Int,
        username: String,
        apiKey: String,
        requireHashes: Boolean
    ) {
        val existingCount = dao.countRaGamesForConsole(raConsoleId)
        val hasHashes = if (requireHashes) {
            dao.countRaGamesWithHashesForConsole(raConsoleId) > 0
        } else {
            true
        }
        if (existingCount > 0 && hasHashes) return

        val u = Uri.encode(username.trim())
        val y = Uri.encode(apiKey.trim())
        val listUrl = "$apiRoot/API_GetGameList.php?z=$u&y=$y&i=$raConsoleId&f=1&h=1"
        val arr = runCatching { executeGetArray(listUrl) }.getOrNull() ?: return
        val entities = buildList {
            for (i in 0 until arr.length()) {
                val item = arr.optJSONObject(i) ?: continue
                val id = item.optInt("ID", 0)
                val title = item.optString("Title")
                if (id <= 0 || title.isBlank()) continue
                val hashesArr = item.optJSONArray("Hashes")
                val hashesCsv = buildString {
                    if (hashesArr != null) {
                        for (h in 0 until hashesArr.length()) {
                            val hash = hashesArr.optString(h).trim().lowercase()
                            if (hash.isNotBlank()) {
                                if (isNotEmpty()) append(',')
                                append(hash)
                            }
                        }
                    }
                }
                add(
                    RaConsoleGameEntity(
                        raGameId = id,
                        raConsoleId = raConsoleId,
                        title = title,
                        normalizedTitle = TitleNormalizer.normalizeForMatch(title),
                        imageIcon = item.optString("ImageIcon"),
                        numAchievements = item.optInt("NumAchievements", 0),
                        points = item.optInt("Points", 0),
                        hashesCsv = hashesCsv
                    )
                )
            }
        }
        if (entities.isNotEmpty()) {
            entities.chunked(500).forEach { batch ->
                dao.upsertRaConsoleGames(batch)
            }
        }
    }

    private suspend fun matchLocalGameToRaId(
        game: GameEntity,
        raConsoleId: Int,
        username: String,
        apiKey: String
    ): Int? {
        val cachedMd5 = game.romMd5Hash?.takeIf { it.isNotBlank() }?.lowercase()
        val resolvedMd5 = cachedMd5 ?: com.example.util.RomHasher
            .computeRaMd5(game.filePath, game.consoleSlug)
            ?.md5Hex
            ?.lowercase()

        ensureConsoleCatalogLoaded(
            raConsoleId = raConsoleId,
            username = username,
            apiKey = apiKey,
            requireHashes = resolvedMd5 != null
        )

        val catalog = dao.getRaGamesForConsole(raConsoleId)
        if (catalog.isEmpty()) return null

        // 1. Exact ROM MD5 hash match (highest accuracy)
        if (resolvedMd5 != null) {
            val hashMatch = catalog.firstOrNull { entry ->
                entry.hashesCsv.isNotBlank() &&
                    entry.hashesCsv.split(',').any { it.equals(resolvedMd5, ignoreCase = true) }
            }
            if (hashMatch != null) {
                dao.updateGameMd5AndRaId(game.id, resolvedMd5, hashMatch.raGameId)
                return hashMatch.raGameId
            }
            if (cachedMd5 == null) {
                dao.updateGameMd5AndRaId(game.id, resolvedMd5, game.raGameId)
            }
        }

        // 2. Normalized & fuzzy title fallback
        return matchCatalogByTitle(game, catalog)
    }

    private fun matchCatalogByTitle(
        game: GameEntity,
        catalog: List<RaConsoleGameEntity>
    ): Int? {
        val searchNorm = TitleNormalizer.normalizeForMatch(game.displayTitle)
        val exact = catalog.firstOrNull {
            it.normalizedTitle == searchNorm || it.normalizedTitle == game.cleanSearchTitle
        }
        if (exact != null) return exact.raGameId

        val matchedTitle = TitleNormalizer.bestFuzzyMatch(
            queryTitle = game.displayTitle,
            candidates = catalog.map { it.title },
            minScore = 0.68
        ) ?: return null

        return catalog.firstOrNull { it.title == matchedTitle }?.raGameId
    }

    private fun parseRecentAchievements(recentContainer: JSONObject?): List<RaRecentUnlock> {
        if (recentContainer == null) return emptyList()
        val list = mutableListOf<RaRecentUnlock>()
        val gameKeys = recentContainer.keys()
        while (gameKeys.hasNext()) {
            val gKey = gameKeys.next()
            val perGameObj = recentContainer.optJSONObject(gKey) ?: continue
            val achKeys = perGameObj.keys()
            while (achKeys.hasNext()) {
                val aKey = achKeys.next()
                val ach = perGameObj.optJSONObject(aKey) ?: continue
                val badge = ach.optString("BadgeName")
                val hardcoreFlag = ach.optInt("HardcoreAchieved", 0) == 1
                list += RaRecentUnlock(
                    achievementId = ach.optInt("ID", 0),
                    title = ach.optString("Title"),
                    description = ach.optString("Description"),
                    points = ach.optInt("Points", 0),
                    gameTitle = ach.optString("GameTitle"),
                    consoleName = ach.optString("ConsoleName"),
                    badgeUrl = "$mediaRoot/Badge/$badge.png",
                    dateUnlocked = ach.optString("DateAwarded"),
                    isHardcore = hardcoreFlag
                )
            }
        }
        return list.sortedByDescending { it.dateUnlocked }.take(16)
    }

    private fun parseRecentlyPlayed(
        directArray: JSONArray?,
        fallbackSummaryMap: JSONObject?
    ): List<RaPlayedGameProgress> {
        val result = mutableListOf<RaPlayedGameProgress>()
        if (directArray != null && directArray.length() > 0) {
            for (i in 0 until directArray.length()) {
                val g = directArray.optJSONObject(i) ?: continue
                val numPossible = g.optInt("NumPossibleAchievements", 0)
                result += RaPlayedGameProgress(
                    gameId = g.optInt("GameID", 0),
                    title = g.optString("Title"),
                    consoleName = g.optString("ConsoleName"),
                    iconUrl = "$mediaRoot${g.optString("ImageIcon")}",
                    numPossible = numPossible,
                    unlockedSoftcore = g.optInt("NumAchieved", 0),
                    unlockedHardcore = g.optInt("NumAchievedHardcore", 0),
                    lastPlayed = g.optString("LastPlayed")
                )
            }
            return result
        }

        if (fallbackSummaryMap != null) {
            val keys = fallbackSummaryMap.keys()
            while (keys.hasNext()) {
                val g = fallbackSummaryMap.optJSONObject(keys.next()) ?: continue
                result += RaPlayedGameProgress(
                    gameId = g.optInt("GameID", 0),
                    title = g.optString("Title"),
                    consoleName = g.optString("ConsoleName"),
                    iconUrl = "$mediaRoot${g.optString("ImageIcon")}",
                    numPossible = g.optInt("NumPossibleAchievements", 0),
                    unlockedSoftcore = g.optInt("NumAchieved", 0),
                    unlockedHardcore = g.optInt("NumAchievedHardcore", 0),
                    lastPlayed = g.optString("LastPlayed")
                )
            }
        }
        return result
    }

    private fun executeGetJson(url: String): JSONObject {
        val req = Request.Builder().url(url).get().build()
        httpClient.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) {
                error("RetroAchievements API error (HTTP ${resp.code})")
            }
            return JSONObject(resp.body?.string().orEmpty())
        }
    }

    private fun executeGetArray(url: String): JSONArray {
        val req = Request.Builder().url(url).get().build()
        httpClient.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) {
                error("RetroAchievements API error (HTTP ${resp.code})")
            }
            return JSONArray(resp.body?.string().orEmpty())
        }
    }
}
