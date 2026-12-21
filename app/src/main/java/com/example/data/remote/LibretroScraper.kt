package com.example.data.remote

import android.net.Uri
import com.example.data.local.GameEntity
import com.example.data.local.KoreDao
import com.example.model.ConsoleCatalog
import com.example.util.TitleNormalizer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.net.URLDecoder
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

data class ScrapeProgress(
    val isScraping: Boolean = false,
    val completed: Int = 0,
    val total: Int = 0,
    val hits: Int = 0,
    val currentTitle: String = ""
)

class LibretroScraper(
    private val dao: KoreDao,
    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(18, TimeUnit.SECONDS)
        .build()
) {
    private val baseUrl = "http://thumbnails.libretro.com"
    private val hrefPngRegex = Regex("""href="([^"]+\.png)"""", RegexOption.IGNORE_CASE)

    // Cache directory listings per (systemName + artFolder) so batch scraping is fast and gentle on Libretro
    private val directoryIndexCache = ConcurrentHashMap<String, List<String>>()
    private val indexMutex = Mutex()

    private val _progress = MutableStateFlow(ScrapeProgress())
    val progress: StateFlow<ScrapeProgress> = _progress.asStateFlow()

    suspend fun scrapeSingleGame(game: GameEntity): Boolean = withContext(Dispatchers.IO) {
        val systemName = ConsoleCatalog.getBySlug(game.consoleSlug)?.libretroSystemName
            ?: return@withContext false

        val boxart = resolveArtUrl(systemName, "Named_Boxarts", game)
        val titleScreen = resolveArtUrl(systemName, "Named_Titles", game)
        dao.updateArtwork(game.id, boxartUrl = boxart, titleScreenUrl = titleScreen)
        boxart != null || titleScreen != null
    }

    suspend fun scrapeGames(games: List<GameEntity>, onlyMissing: Boolean) = withContext(Dispatchers.IO) {
        if (_progress.value.isScraping) return@withContext
        val targets = games.filter { game ->
            !game.isAndroidApp &&
                ConsoleCatalog.getBySlug(game.consoleSlug)?.libretroSystemName != null &&
                (!onlyMissing || (game.boxartUrl == null && game.titleScreenUrl == null))
        }
        if (targets.isEmpty()) return@withContext

        _progress.value = ScrapeProgress(isScraping = true, completed = 0, total = targets.size, hits = 0)
        var hitCount = 0

        try {
            targets.forEachIndexed { index, game ->
                _progress.value = _progress.value.copy(
                    completed = index,
                    currentTitle = game.title
                )
                val found = runCatching { scrapeSingleGame(game) }.getOrDefault(false)
                if (found) hitCount++
                _progress.value = _progress.value.copy(
                    completed = index + 1,
                    hits = hitCount
                )
            }
        } finally {
            _progress.value = ScrapeProgress(
                isScraping = false,
                completed = targets.size,
                total = targets.size,
                hits = hitCount,
                currentTitle = ""
            )
        }
    }

    private suspend fun resolveArtUrl(
        libretroSystem: String,
        artFolder: String,
        game: GameEntity
    ): String? {
        val rawNoExt = TitleNormalizer.sanitizeForLibretroFileName(
            game.fileName.substringBeforeLast('.', game.fileName)
        )
        val cleanTitle = TitleNormalizer.sanitizeForLibretroFileName(game.title)

        // 1. Fast direct HEAD probes for exact No-Intro filename or common region variants
        val directCandidates = linkedSetOf(
            "$rawNoExt.png",
            "$cleanTitle.png",
            "$cleanTitle (USA).png",
            "$cleanTitle (World).png",
            "$cleanTitle (Europe).png"
        )

        for (fileName in directCandidates) {
            val url = buildLibretroUrl(libretroSystem, artFolder, fileName)
            if (urlExists(url)) return url
        }

        // 2. Fuzzy No-Intro directory index match
        val indexEntries = getOrFetchDirectoryIndex(libretroSystem, artFolder)
        val matchedPngName = TitleNormalizer.bestFuzzyMatch(
            queryTitle = game.title,
            candidates = indexEntries
        ) ?: return null

        return buildLibretroUrl(libretroSystem, artFolder, matchedPngName)
    }

    private fun buildLibretroUrl(systemName: String, folder: String, pngFileName: String): String {
        val sysEncoded = Uri.encode(systemName)
        val fileEncoded = Uri.encode(pngFileName)
        return "$baseUrl/$sysEncoded/$folder/$fileEncoded"
    }

    private fun urlExists(url: String): Boolean {
        val req = Request.Builder().url(url).head().build()
        return runCatching {
            httpClient.newCall(req).execute().use { it.isSuccessful }
        }.getOrDefault(false)
    }

    private suspend fun getOrFetchDirectoryIndex(systemName: String, folder: String): List<String> {
        val cacheKey = "$systemName::$folder"
        directoryIndexCache[cacheKey]?.let { return it }

        return indexMutex.withLock {
            directoryIndexCache[cacheKey]?.let { return@withLock it }
            val dirUrl = "$baseUrl/${Uri.encode(systemName)}/$folder/"
            val req = Request.Builder().url(dirUrl).get().build()
            val parsed = runCatching {
                httpClient.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) return@use emptyList()
                    val html = resp.body?.string().orEmpty()
                    hrefPngRegex.findAll(html)
                        .mapNotNull { match ->
                            val rawHref = match.groupValues[1].substringAfterLast('/')
                            runCatching { URLDecoder.decode(rawHref, "UTF-8") }.getOrNull()
                        }
                        .distinct()
                        .toList()
                }
            }.getOrDefault(emptyList())

            directoryIndexCache[cacheKey] = parsed
            parsed
        }
    }
}
