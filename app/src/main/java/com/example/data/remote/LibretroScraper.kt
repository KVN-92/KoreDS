package com.example.data.remote

import android.net.Uri
import com.example.core.network.BoundedLruCache
import com.example.core.storage.KoreWorkspaceManager
import com.example.data.local.GameEntity
import com.example.data.local.KoreDao
import com.example.model.ConsoleCatalog
import com.example.util.TitleNormalizer
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.net.URLDecoder
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger

data class ScrapeProgress(
    val isScraping: Boolean = false,
    val completed: Int = 0,
    val total: Int = 0,
    val hits: Int = 0,
    val currentTitle: String = "",
    val wasCancelled: Boolean = false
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

    // Bounded LRU cache of directory listings per (systemName + artFolder)
    private val directoryIndexCache = BoundedLruCache<String, List<String>>(maxEntries = 48)
    private val indexMutex = Mutex()

    private val _progress = MutableStateFlow(ScrapeProgress())
    val progress: StateFlow<ScrapeProgress> = _progress.asStateFlow()

    suspend fun scrapeSingleGame(
        game: GameEntity,
        mediaRootPath: String? = null,
        overwriteLocal: Boolean = false
    ): Boolean = withContext(Dispatchers.IO) {
        currentCoroutineContext().ensureActive()
        val systemName = ConsoleCatalog.getBySlug(game.consoleSlug)?.libretroSystemName
            ?: return@withContext false

        val cleanMediaRoot = mediaRootPath?.trim().orEmpty()

        val existingLocalBoxart = if (!overwriteLocal && cleanMediaRoot.isNotBlank()) {
            KoreWorkspaceManager.resolveExistingEsdeBoxart(cleanMediaRoot, game.consoleSlug, game.fileName)
        } else {
            null
        }
        val existingLocalTitle = if (!overwriteLocal && cleanMediaRoot.isNotBlank()) {
            KoreWorkspaceManager.resolveExistingEsdeTitleScreen(cleanMediaRoot, game.consoleSlug, game.fileName)
        } else {
            null
        }

        val resolvedBoxart = existingLocalBoxart ?: run {
            currentCoroutineContext().ensureActive()
            val remoteUrl = resolveArtUrl(systemName, "Named_Boxarts", game)
            if (remoteUrl != null && cleanMediaRoot.isNotBlank()) {
                KoreWorkspaceManager.downloadArtworkToEsdeMedia(
                    httpClient = httpClient,
                    imageUrl = remoteUrl,
                    mediaRootPath = cleanMediaRoot,
                    consoleSlug = game.consoleSlug,
                    romFileName = game.fileName,
                    mediaSubfolder = "covers",
                    overwrite = overwriteLocal
                ) ?: remoteUrl
            } else {
                remoteUrl
            }
        }

        val resolvedTitleScreen = existingLocalTitle ?: run {
            currentCoroutineContext().ensureActive()
            val remoteUrl = resolveArtUrl(systemName, "Named_Titles", game)
            if (remoteUrl != null && cleanMediaRoot.isNotBlank()) {
                KoreWorkspaceManager.downloadArtworkToEsdeMedia(
                    httpClient = httpClient,
                    imageUrl = remoteUrl,
                    mediaRootPath = cleanMediaRoot,
                    consoleSlug = game.consoleSlug,
                    romFileName = game.fileName,
                    mediaSubfolder = "titlescreens",
                    overwrite = overwriteLocal
                ) ?: remoteUrl
            } else {
                remoteUrl
            }
        }

        dao.updateArtwork(game.id, boxartUrl = resolvedBoxart, titleScreenUrl = resolvedTitleScreen)
        resolvedBoxart != null || resolvedTitleScreen != null
    }

    /**
     * Runs 4-way bounded parallel artwork scraping with cooperative cancellation so large
     * 1,000+ ROM libraries scrape up to 4x faster and stop immediately when the user taps Cancel.
     */
    suspend fun scrapeGames(
        games: List<GameEntity>,
        onlyMissing: Boolean,
        mediaRootPath: String? = null,
        maxConcurrency: Int = 4
    ) = withContext(Dispatchers.IO) {
        if (_progress.value.isScraping) return@withContext
        val targets = games.filter { game ->
            !game.isAndroidApp &&
                !game.isHidden &&
                ConsoleCatalog.getBySlug(game.consoleSlug)?.libretroSystemName != null &&
                (!onlyMissing || (game.boxartUrl == null && game.titleScreenUrl == null))
        }
        if (targets.isEmpty()) return@withContext

        val completedCounter = AtomicInteger(0)
        val hitCounter = AtomicInteger(0)
        val semaphore = Semaphore(maxConcurrency.coerceIn(1, 6))
        var cancelled = false

        _progress.value = ScrapeProgress(
            isScraping = true,
            completed = 0,
            total = targets.size,
            hits = 0,
            currentTitle = targets.first().displayTitle,
            wasCancelled = false
        )

        try {
            coroutineScope {
                targets.map { game ->
                    async(Dispatchers.IO) {
                        semaphore.withPermit {
                            currentCoroutineContext().ensureActive()
                            _progress.value = _progress.value.copy(currentTitle = game.displayTitle)
                            val found = try {
                                scrapeSingleGame(
                                    game = game,
                                    mediaRootPath = mediaRootPath,
                                    overwriteLocal = !onlyMissing
                                )
                            } catch (ce: CancellationException) {
                                throw ce
                            } catch (_: Throwable) {
                                false
                            }
                            if (found) hitCounter.incrementAndGet()
                            val done = completedCounter.incrementAndGet()
                            _progress.value = _progress.value.copy(
                                completed = done,
                                hits = hitCounter.get()
                            )
                        }
                    }
                }.awaitAll()
            }
        } catch (ce: CancellationException) {
            cancelled = true
            throw ce
        } finally {
            _progress.value = ScrapeProgress(
                isScraping = false,
                completed = completedCounter.get(),
                total = targets.size,
                hits = hitCounter.get(),
                currentTitle = "",
                wasCancelled = cancelled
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
        val cleanTitle = TitleNormalizer.sanitizeForLibretroFileName(game.displayTitle)

        // 1. Fast direct HEAD probes for exact No-Intro filename or common region variants
        val directCandidates = linkedSetOf(
            "$rawNoExt.png",
            "$cleanTitle.png",
            "$cleanTitle (USA).png",
            "$cleanTitle (World).png",
            "$cleanTitle (Europe).png"
        )

        for (fileName in directCandidates) {
            currentCoroutineContext().ensureActive()
            val url = buildLibretroUrl(libretroSystem, artFolder, fileName)
            if (urlExists(url)) return url
        }

        // 2. Fuzzy No-Intro directory index match
        val indexEntries = getOrFetchDirectoryIndex(libretroSystem, artFolder)
        val matchedPngName = TitleNormalizer.bestFuzzyMatch(
            queryTitle = game.displayTitle,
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
