package com.example.data.remote

import com.example.core.network.BoundedLruCache
import com.example.core.storage.KoreWorkspaceManager
import com.example.data.local.GameEntity
import com.example.data.local.KoreDao
import com.example.model.ConsoleCatalog
import com.example.util.NormalizedArtIndex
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
import java.io.File
import java.net.URLDecoder
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicReference

data class ScrapeProgress(
    val isScraping: Boolean = false,
    val completed: Int = 0,
    val total: Int = 0,
    val hits: Int = 0,
    val currentTitle: String = "",
    val wasCancelled: Boolean = false,
    val lastError: String? = null
)

class LibretroScraper(
    private val dao: KoreDao,
    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(18, TimeUnit.SECONDS)
        .build(),
    private val githubApiBaseUrl: String = "https://api.github.com",
    private val githubRawBaseUrl: String = "https://raw.githubusercontent.com",
    private val libretroHttpBaseUrl: String = "https://thumbnails.libretro.com",
    private val switchArtworkBaseUrl: String = "https://tinfoil.media"
) {
    private val hrefPngRegex = Regex("""href="([^"]+\.png)"""", RegexOption.IGNORE_CASE)
    private val switchTitleIdRegex = Regex("""(?<![0-9A-Fa-f])(0100[0-9A-Fa-f]{12})(?![0-9A-Fa-f])""")
    private val truncatedTrueRegex = Regex(""""truncated"\s*:\s*true""")
    private val jsonStringFieldRegex = Regex(""""([a-zA-Z_]+)"\s*:\s*"((?:\\.|[^"\\])*)"""")
    private val unicodeEscapeRegex = Regex("""\\u([0-9a-fA-F]{4})""")

    // Bounded LRU cache of pre-normalized artwork indexes keyed by "<repoName>::<artFolder>".
    // Never stores empty lists from failed network requests.
    private val directoryIndexCache = BoundedLruCache<String, NormalizedArtIndex>(maxEntries = 64)
    private val indexMutex = Mutex()

    private val _progress = MutableStateFlow(ScrapeProgress())
    val progress: StateFlow<ScrapeProgress> = _progress.asStateFlow()

    private class ScrapeRunState {
        val failedGitHubRepos: MutableSet<String> = ConcurrentHashMap.newKeySet()
        val githubApiRateLimited = AtomicBoolean(false)
        val libretroHttpUnavailable = AtomicBoolean(false)
        val lastError = AtomicReference<String?>(null)

        fun recordError(message: String) {
            lastError.compareAndSet(null, message)
        }
    }

    private data class GitTreeEntry(
        val path: String,
        val mode: String,
        val type: String,
        val sha: String
    )

    private data class ParsedGitTree(
        val truncated: Boolean,
        val entries: List<GitTreeEntry>
    )

    suspend fun scrapeSingleGame(
        game: GameEntity,
        mediaRootPath: String? = null,
        overwriteLocal: Boolean = false
    ): Boolean = withContext(Dispatchers.IO) {
        val runState = ScrapeRunState()
        val found = scrapeSingleGameInternal(
            game = game,
            mediaRootPath = mediaRootPath,
            overwriteLocal = overwriteLocal,
            runState = runState
        )
        _progress.value = _progress.value.copy(
            lastError = if (found) null else runState.lastError.get()
        )
        found
    }

    private suspend fun scrapeSingleGameInternal(
        game: GameEntity,
        mediaRootPath: String?,
        overwriteLocal: Boolean,
        runState: ScrapeRunState
    ): Boolean {
        currentCoroutineContext().ensureActive()
        if (!hasArtworkSource(game.consoleSlug)) return false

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

        // Special case: PICO-8 `.p8.png` cartridges embed their own PNG cover art locally.
        if (game.consoleSlug.equals("pico8", ignoreCase = true)) {
            val localCartCover = resolvePico8SelfArtwork(game, cleanMediaRoot, overwriteLocal)
            val resolvedBoxart = existingLocalBoxart ?: localCartCover
            val finalBoxart = resolvedBoxart ?: game.boxartUrl
            val finalTitle = existingLocalTitle ?: game.titleScreenUrl
            dao.updateArtwork(game.id, boxartUrl = finalBoxart, titleScreenUrl = finalTitle)
            return resolvedBoxart != null || existingLocalTitle != null
        }

        // Special case: Nintendo Switch isn't hosted in libretro-thumbnails; fetch by 16-hex Title ID.
        if (game.consoleSlug.equals("switch", ignoreCase = true)) {
            val resolvedBoxart = existingLocalBoxart ?: resolveSwitchArtwork(
                game = game,
                cleanMediaRoot = cleanMediaRoot,
                overwriteLocal = overwriteLocal,
                runState = runState
            )
            val finalBoxart = resolvedBoxart ?: game.boxartUrl
            val finalTitle = existingLocalTitle ?: game.titleScreenUrl
            dao.updateArtwork(game.id, boxartUrl = finalBoxart, titleScreenUrl = finalTitle)
            return resolvedBoxart != null || existingLocalTitle != null
        }

        val repos = reposForSystem(
            consoleSlug = game.consoleSlug,
            libretroSystemName = ConsoleCatalog.getBySlug(game.consoleSlug)?.libretroSystemName
        )
        if (repos.isEmpty()) return false

        val resolvedBoxart = existingLocalBoxart ?: run {
            currentCoroutineContext().ensureActive()
            resolveAndDownloadArt(
                repos = repos,
                artFolder = "Named_Boxarts",
                mediaSubfolder = "covers",
                game = game,
                cleanMediaRoot = cleanMediaRoot,
                overwriteLocal = overwriteLocal,
                runState = runState
            )
        }

        val resolvedTitleScreen = existingLocalTitle ?: run {
            currentCoroutineContext().ensureActive()
            resolveAndDownloadArt(
                repos = repos,
                artFolder = "Named_Titles",
                mediaSubfolder = "titlescreens",
                game = game,
                cleanMediaRoot = cleanMediaRoot,
                overwriteLocal = overwriteLocal,
                runState = runState
            )
        }

        val finalBoxart = resolvedBoxart ?: game.boxartUrl
        val finalTitleScreen = resolvedTitleScreen ?: game.titleScreenUrl
        dao.updateArtwork(game.id, boxartUrl = finalBoxart, titleScreenUrl = finalTitleScreen)
        return resolvedBoxart != null || resolvedTitleScreen != null
    }

    /**
     * Runs bounded parallel artwork scraping with cooperative cancellation so large
     * libraries scrape quickly and stop immediately when the user cancels.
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
                hasArtworkSource(game.consoleSlug) &&
                (!onlyMissing || (game.boxartUrl == null && game.titleScreenUrl == null))
        }
        if (targets.isEmpty()) return@withContext

        val runState = ScrapeRunState()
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
            wasCancelled = false,
            lastError = null
        )

        try {
            coroutineScope {
                targets.map { game ->
                    async(Dispatchers.IO) {
                        semaphore.withPermit {
                            currentCoroutineContext().ensureActive()
                            _progress.value = _progress.value.copy(currentTitle = game.displayTitle)
                            val found = try {
                                scrapeSingleGameInternal(
                                    game = game,
                                    mediaRootPath = mediaRootPath,
                                    overwriteLocal = !onlyMissing,
                                    runState = runState
                                )
                            } catch (ce: CancellationException) {
                                throw ce
                            } catch (t: Throwable) {
                                runState.recordError(t.message?.takeIf { it.isNotBlank() } ?: "Network error while scraping")
                                false
                            }
                            if (found) hitCounter.incrementAndGet()
                            val done = completedCounter.incrementAndGet()
                            _progress.value = _progress.value.copy(
                                completed = done,
                                hits = hitCounter.get(),
                                lastError = if (hitCounter.get() == 0) runState.lastError.get() else null
                            )
                        }
                    }
                }.awaitAll()
            }
        } catch (ce: CancellationException) {
            cancelled = true
            throw ce
        } finally {
            val hits = hitCounter.get()
            _progress.value = ScrapeProgress(
                isScraping = false,
                completed = completedCounter.get(),
                total = targets.size,
                hits = hits,
                currentTitle = "",
                wasCancelled = cancelled,
                lastError = if (hits == 0) runState.lastError.get() else null
            )
        }
    }

    private fun hasArtworkSource(consoleSlug: String): Boolean {
        val lower = consoleSlug.lowercase(Locale.US)
        if (lower == "switch" || lower == "pico8") return true
        return reposForSystem(
            consoleSlug = consoleSlug,
            libretroSystemName = ConsoleCatalog.getBySlug(consoleSlug)?.libretroSystemName
        ).isNotEmpty()
    }

    private fun reposForSystem(consoleSlug: String, libretroSystemName: String?): List<String> {
        return when (consoleSlug.lowercase(Locale.US)) {
            "switch", "pico8" -> emptyList()
            "3ds" -> listOf("Nintendo_-_Nintendo_3DS", "Nintendo_-_Nintendo_3DS_Digital")
            "nds" -> listOf("Nintendo_-_Nintendo_DS", "Nintendo_-_Nintendo_DSi")
            "nes" -> listOf("Nintendo_-_Nintendo_Entertainment_System", "Nintendo_-_Family_Computer_Disk_System")
            "ps3" -> listOf("Sony_-_PlayStation_3", "Sony_-_PlayStation_3_Downloadable")
            "arcade" -> listOf("FBNeo_-_Arcade_Games", "MAME")
            else -> {
                val system = libretroSystemName?.trim().orEmpty()
                if (system.isEmpty() || system.equals("Nintendo - Switch", ignoreCase = true) ||
                    system.equals("PICO-8", ignoreCase = true)
                ) {
                    emptyList()
                } else {
                    listOf(system.replace(' ', '_'))
                }
            }
        }
    }

    private fun resolvePico8SelfArtwork(
        game: GameEntity,
        cleanMediaRoot: String,
        overwriteLocal: Boolean
    ): String? {
        if (!game.filePath.endsWith(".p8.png", ignoreCase = true)) return null
        val source = File(game.filePath)
        if (!source.exists() || !source.isFile || source.length() <= 0L) return null

        if (cleanMediaRoot.isNotBlank()) {
            val esdeName = ConsoleCatalog.esdeFolderNameFor(game.consoleSlug)
            val baseName = KoreWorkspaceManager.romBaseName(game.fileName)
            val targetDir = File(File(cleanMediaRoot, esdeName), "covers")
            val copied = runCatching {
                if (!targetDir.exists()) targetDir.mkdirs()
                val dest = File(targetDir, "$baseName.png")
                if (overwriteLocal || !dest.exists() || dest.length() <= 0L) {
                    source.copyTo(dest, overwrite = true)
                }
                if (dest.exists() && dest.length() > 0L) dest.absolutePath else null
            }.getOrNull()
            if (copied != null) return copied
        }
        return source.absolutePath
    }

    private suspend fun resolveSwitchArtwork(
        game: GameEntity,
        cleanMediaRoot: String,
        overwriteLocal: Boolean,
        runState: ScrapeRunState
    ): String? {
        val match = switchTitleIdRegex.find(game.fileName) ?: switchTitleIdRegex.find(game.filePath)
            ?: return null
        val titleId = match.groupValues[1].uppercase(Locale.US)
        val url = "${switchArtworkBaseUrl.trimEnd('/')}/ti/$titleId/512/512"
        return downloadOrVerifyUrl(
            url = url,
            game = game,
            mediaSubfolder = "covers",
            cleanMediaRoot = cleanMediaRoot,
            overwriteLocal = overwriteLocal,
            runState = runState
        )
    }

    private suspend fun resolveAndDownloadArt(
        repos: List<String>,
        artFolder: String,
        mediaSubfolder: String,
        game: GameEntity,
        cleanMediaRoot: String,
        overwriteLocal: Boolean,
        runState: ScrapeRunState
    ): String? {
        for (repoName in repos) {
            currentCoroutineContext().ensureActive()
            val index = getOrFetchDirectoryIndex(repoName, artFolder, runState)
            if (index != null) {
                val matched = TitleNormalizer.bestMatchFromIndex(
                    queryTitle = game.displayTitle,
                    rawFileName = game.fileName,
                    index = index
                )
                if (matched != null) {
                    val saved = tryCandidateHosts(
                        repoName = repoName,
                        artFolder = artFolder,
                        pngFileName = matched.fileName,
                        mediaSubfolder = mediaSubfolder,
                        game = game,
                        cleanMediaRoot = cleanMediaRoot,
                        overwriteLocal = overwriteLocal,
                        runState = runState
                    )
                    if (saved != null) return saved
                }
                continue
            }

            // Tertiary zero-API-quota fallback: direct raw.githubusercontent.com HEAD/GET probes
            val candidates = buildDirectCandidates(game)
            for (candidateName in candidates) {
                currentCoroutineContext().ensureActive()
                val rawUrl = buildGitHubRawUrl(repoName, artFolder, candidateName)
                if (urlExists(rawUrl)) {
                    val saved = downloadOrVerifyUrl(
                        url = rawUrl,
                        game = game,
                        mediaSubfolder = mediaSubfolder,
                        cleanMediaRoot = cleanMediaRoot,
                        overwriteLocal = overwriteLocal,
                        runState = runState
                    )
                    if (saved != null) return saved
                }
            }
        }
        return null
    }

    private suspend fun tryCandidateHosts(
        repoName: String,
        artFolder: String,
        pngFileName: String,
        mediaSubfolder: String,
        game: GameEntity,
        cleanMediaRoot: String,
        overwriteLocal: Boolean,
        runState: ScrapeRunState
    ): String? {
        val urls = mutableListOf(buildGitHubRawUrl(repoName, artFolder, pngFileName))
        if (!runState.libretroHttpUnavailable.get()) {
            urls += buildLibretroHttpUrl(repoName.replace('_', ' '), artFolder, pngFileName)
        }
        for (url in urls) {
            currentCoroutineContext().ensureActive()
            val saved = downloadOrVerifyUrl(
                url = url,
                game = game,
                mediaSubfolder = mediaSubfolder,
                cleanMediaRoot = cleanMediaRoot,
                overwriteLocal = overwriteLocal,
                runState = runState
            )
            if (saved != null) return saved
        }
        return null
    }

    private suspend fun downloadOrVerifyUrl(
        url: String,
        game: GameEntity,
        mediaSubfolder: String,
        cleanMediaRoot: String,
        overwriteLocal: Boolean,
        runState: ScrapeRunState
    ): String? {
        return if (cleanMediaRoot.isNotBlank()) {
            val saved = KoreWorkspaceManager.downloadArtworkToEsdeMedia(
                httpClient = httpClient,
                imageUrl = url,
                mediaRootPath = cleanMediaRoot,
                consoleSlug = game.consoleSlug,
                romFileName = game.fileName,
                mediaSubfolder = mediaSubfolder,
                overwrite = overwriteLocal
            )
            if (saved == null) {
                runState.recordError("Artwork server unreachable or returned invalid image data")
            }
            saved
        } else {
            if (urlExists(url)) url else null
        }
    }

    private fun buildDirectCandidates(game: GameEntity): List<String> {
        val rawNoExt = TitleNormalizer.sanitizeForLibretroFileName(
            game.fileName.substringBeforeLast('.', game.fileName)
        )
        val cleanTitle = TitleNormalizer.sanitizeForLibretroFileName(game.displayTitle)
        val candidates = linkedSetOf(
            "$rawNoExt.png",
            "$cleanTitle (USA).png",
            "$cleanTitle (USA, Europe).png",
            "$cleanTitle (USA, Australia).png",
            "$cleanTitle (World).png",
            "$cleanTitle (Europe).png",
            "$cleanTitle (Europe) (En,Fr,De,Es,It).png",
            "$cleanTitle (Japan).png",
            "$cleanTitle.png"
        )
        if (cleanTitle.startsWith("The ", ignoreCase = true) && cleanTitle.length > 4) {
            val withoutThe = cleanTitle.substring(4).trim()
            if (withoutThe.isNotEmpty()) {
                candidates += "$withoutThe, The (USA).png"
                candidates += "$withoutThe, The (USA, Europe).png"
                candidates += "$withoutThe, The (Europe).png"
            }
        }
        return candidates.toList()
    }

    private fun buildGitHubRawUrl(repoName: String, folder: String, pngFileName: String): String {
        val encodedFile = TitleNormalizer.encodeUrlPathSegment(pngFileName)
        return "${githubRawBaseUrl.trimEnd('/')}/libretro-thumbnails/$repoName/HEAD/$folder/$encodedFile"
    }

    private fun buildLibretroHttpUrl(systemName: String, folder: String, pngFileName: String): String {
        val sysEncoded = TitleNormalizer.encodeUrlPathSegment(systemName)
        val fileEncoded = TitleNormalizer.encodeUrlPathSegment(pngFileName)
        return "${libretroHttpBaseUrl.trimEnd('/')}/$sysEncoded/$folder/$fileEncoded"
    }

    private fun urlExists(url: String): Boolean {
        val req = Request.Builder()
            .url(url)
            .header("User-Agent", USER_AGENT)
            .head()
            .build()
        return runCatching {
            httpClient.newCall(req).execute().use { it.isSuccessful }
        }.getOrDefault(false)
    }

    private suspend fun getOrFetchDirectoryIndex(
        repoName: String,
        folder: String,
        runState: ScrapeRunState
    ): NormalizedArtIndex? {
        val cacheKey = "$repoName::$folder"
        directoryIndexCache[cacheKey]?.let { return it }

        return indexMutex.withLock {
            directoryIndexCache[cacheKey]?.let { return@withLock it }

            // 1. Primary: GitHub Git Tree API (single call fetches both Named_Boxarts & Named_Titles)
            if (!runState.githubApiRateLimited.get() && repoName !in runState.failedGitHubRepos) {
                val fetched = fetchGitHubTreeIndexes(repoName, runState)
                if (fetched) {
                    directoryIndexCache[cacheKey]?.let { return@withLock it }
                }
            }

            // 2. Secondary: Apache HTML index on thumbnails.libretro.com (when online)
            if (!runState.libretroHttpUnavailable.get()) {
                val htmlIndex = fetchLibretroHtmlIndex(repoName.replace('_', ' '), folder, runState)
                if (htmlIndex != null) {
                    directoryIndexCache[cacheKey] = htmlIndex
                    return@withLock htmlIndex
                }
            }

            // Never cache empty lists on failure so later retries succeed once connectivity returns.
            null
        }
    }

    private fun fetchGitHubTreeIndexes(repoName: String, runState: ScrapeRunState): Boolean {
        val recursiveUrl = "${githubApiBaseUrl.trimEnd('/')}/repos/libretro-thumbnails/$repoName/git/trees/HEAD?recursive=1"
        val recursiveTree = requestGitTree(recursiveUrl, repoName, runState) ?: return false

        if (!recursiveTree.truncated) {
            return cacheIndexesFromTreeEntries(repoName, recursiveTree.entries)
        }

        // Large repo fallback: fetch non-recursive root tree, then each folder SHA individually.
        val rootUrl = "${githubApiBaseUrl.trimEnd('/')}/repos/libretro-thumbnails/$repoName/git/trees/HEAD"
        val rootTree = requestGitTree(rootUrl, repoName, runState) ?: return false
        var cachedAny = false
        for (targetFolder in listOf("Named_Boxarts", "Named_Titles")) {
            val folderSha = rootTree.entries.firstOrNull {
                it.type == "tree" && it.path == targetFolder && it.sha.isNotBlank()
            }?.sha ?: continue
            val folderUrl = "${githubApiBaseUrl.trimEnd('/')}/repos/libretro-thumbnails/$repoName/git/trees/$folderSha"
            val folderTree = requestGitTree(folderUrl, repoName, runState) ?: continue
            val names = mutableListOf<String>()
            val symlinks = HashSet<String>()
            for (entry in folderTree.entries) {
                if (entry.type != "blob") continue
                if (!entry.path.endsWith(".png", ignoreCase = true)) continue
                if (entry.path.contains('/')) continue
                names += entry.path
                if (entry.mode == "120000") symlinks += entry.path
            }
            if (names.isNotEmpty()) {
                directoryIndexCache["$repoName::$targetFolder"] = TitleNormalizer.buildArtIndex(names, symlinks)
                cachedAny = true
            }
        }
        return cachedAny
    }

    private fun requestGitTree(url: String, repoName: String, runState: ScrapeRunState): ParsedGitTree? {
        val req = Request.Builder()
            .url(url)
            .header("User-Agent", USER_AGENT)
            .header("Accept", "application/vnd.github+json")
            .get()
            .build()

        return try {
            httpClient.newCall(req).execute().use { resp ->
                when (resp.code) {
                    403, 429 -> {
                        runState.githubApiRateLimited.set(true)
                        runState.recordError("GitHub API rate limit reached")
                        null
                    }
                    in 200..299 -> {
                        val json = resp.body?.string().orEmpty()
                        if (json.isBlank()) {
                            runState.failedGitHubRepos += repoName
                            runState.recordError("Empty response from artwork index")
                            null
                        } else {
                            parseGitTreeJson(json)
                        }
                    }
                    else -> {
                        runState.failedGitHubRepos += repoName
                        runState.recordError("Artwork index returned HTTP ${resp.code}")
                        null
                    }
                }
            }
        } catch (t: Throwable) {
            runState.failedGitHubRepos += repoName
            runState.recordError(t.message?.takeIf { it.isNotBlank() } ?: "Unable to reach GitHub artwork index")
            null
        }
    }

    private fun cacheIndexesFromTreeEntries(repoName: String, entries: List<GitTreeEntry>): Boolean {
        val boxarts = mutableListOf<String>()
        val boxartSymlinks = HashSet<String>()
        val titles = mutableListOf<String>()
        val titleSymlinks = HashSet<String>()

        for (entry in entries) {
            if (entry.type != "blob") continue
            val path = entry.path
            when {
                path.startsWith("Named_Boxarts/") -> {
                    val fileName = path.substring("Named_Boxarts/".length)
                    if (!fileName.contains('/') && fileName.endsWith(".png", ignoreCase = true)) {
                        boxarts += fileName
                        if (entry.mode == "120000") boxartSymlinks += fileName
                    }
                }
                path.startsWith("Named_Titles/") -> {
                    val fileName = path.substring("Named_Titles/".length)
                    if (!fileName.contains('/') && fileName.endsWith(".png", ignoreCase = true)) {
                        titles += fileName
                        if (entry.mode == "120000") titleSymlinks += fileName
                    }
                }
            }
        }

        var cachedAny = false
        if (boxarts.isNotEmpty()) {
            directoryIndexCache["$repoName::Named_Boxarts"] =
                TitleNormalizer.buildArtIndex(boxarts, boxartSymlinks)
            cachedAny = true
        }
        if (titles.isNotEmpty()) {
            directoryIndexCache["$repoName::Named_Titles"] =
                TitleNormalizer.buildArtIndex(titles, titleSymlinks)
            cachedAny = true
        }
        return cachedAny
    }

    private fun fetchLibretroHtmlIndex(
        systemName: String,
        folder: String,
        runState: ScrapeRunState
    ): NormalizedArtIndex? {
        val dirUrl = "${libretroHttpBaseUrl.trimEnd('/')}/${TitleNormalizer.encodeUrlPathSegment(systemName)}/$folder/"
        val req = Request.Builder()
            .url(dirUrl)
            .header("User-Agent", USER_AGENT)
            .get()
            .build()

        return try {
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    runState.libretroHttpUnavailable.set(true)
                    runState.recordError("Libretro thumbnail server returned HTTP ${resp.code}")
                    return@use null
                }
                val html = resp.body?.string().orEmpty()
                val parsed = hrefPngRegex.findAll(html)
                    .mapNotNull { match ->
                        val rawHref = match.groupValues[1].substringAfterLast('/')
                        val unescaped = TitleNormalizer.htmlUnescape(rawHref)
                        runCatching {
                            URLDecoder.decode(unescaped.replace("+", "%2B"), "UTF-8")
                        }.getOrNull()
                    }
                    .distinct()
                    .toList()
                if (parsed.isEmpty()) {
                    runState.libretroHttpUnavailable.set(true)
                    runState.recordError("Libretro thumbnail server returned an empty index")
                    null
                } else {
                    TitleNormalizer.buildArtIndex(parsed)
                }
            }
        } catch (t: Throwable) {
            runState.libretroHttpUnavailable.set(true)
            runState.recordError(t.message?.takeIf { it.isNotBlank() } ?: "Unable to reach Libretro thumbnail server")
            null
        }
    }

    /**
     * Pure-Kotlin GitHub tree JSON parser (avoids Android `org.json` stubs in plain JVM tests
     * and keeps memory low on 25,000+ file repositories).
     */
    private fun parseGitTreeJson(json: String): ParsedGitTree {
        val truncated = truncatedTrueRegex.containsMatchIn(json)
        val treeKeyIdx = json.indexOf("\"tree\"")
        if (treeKeyIdx < 0) return ParsedGitTree(truncated = truncated, entries = emptyList())
        val arrayStart = json.indexOf('[', treeKeyIdx)
        if (arrayStart < 0) return ParsedGitTree(truncated = truncated, entries = emptyList())

        val entries = ArrayList<GitTreeEntry>(512)
        var i = arrayStart + 1
        val len = json.length
        while (i < len) {
            val ch = json[i]
            if (ch == ']') break
            if (ch == '{') {
                val objEnd = findJsonObjectEnd(json, i)
                if (objEnd <= i) break
                val objSlice = json.substring(i, objEnd + 1)
                var path = ""
                var mode = ""
                var type = ""
                var sha = ""
                for (m in jsonStringFieldRegex.findAll(objSlice)) {
                    val key = m.groupValues[1]
                    val value = unescapeJsonString(m.groupValues[2])
                    when (key) {
                        "path" -> path = value
                        "mode" -> mode = value
                        "type" -> type = value
                        "sha" -> sha = value
                    }
                }
                if (path.isNotEmpty()) {
                    entries += GitTreeEntry(path = path, mode = mode, type = type, sha = sha)
                }
                i = objEnd + 1
            } else {
                i++
            }
        }
        return ParsedGitTree(truncated = truncated, entries = entries)
    }

    private fun findJsonObjectEnd(json: String, startIndex: Int): Int {
        var depth = 0
        var inString = false
        var escaped = false
        for (i in startIndex until json.length) {
            val c = json[i]
            if (inString) {
                if (escaped) {
                    escaped = false
                } else if (c == '\\') {
                    escaped = true
                } else if (c == '"') {
                    inString = false
                }
                continue
            }
            when (c) {
                '"' -> inString = true
                '{' -> depth++
                '}' -> {
                    depth--
                    if (depth == 0) return i
                }
            }
        }
        return -1
    }

    private fun unescapeJsonString(raw: String): String {
        if (!raw.contains('\\')) return raw
        val sb = StringBuilder(raw.length)
        var i = 0
        while (i < raw.length) {
            val c = raw[i]
            if (c == '\\' && i + 1 < raw.length) {
                when (val next = raw[i + 1]) {
                    '"' -> sb.append('"')
                    '\\' -> sb.append('\\')
                    '/' -> sb.append('/')
                    'b' -> sb.append('\b')
                    'f' -> sb.append('\u000C')
                    'n' -> sb.append('\n')
                    'r' -> sb.append('\r')
                    't' -> sb.append('\t')
                    'u' -> {
                        val match = unicodeEscapeRegex.matchAt(raw, i)
                        if (match != null) {
                            sb.append(match.groupValues[1].toInt(16).toChar())
                            i += 4
                        } else {
                            sb.append(next)
                        }
                    }
                    else -> sb.append(next)
                }
                i += 2
            } else {
                sb.append(c)
                i++
            }
        }
        return sb.toString()
    }

    companion object {
        private const val USER_AGENT = "KoreDS-Android/1.0"
    }
}
