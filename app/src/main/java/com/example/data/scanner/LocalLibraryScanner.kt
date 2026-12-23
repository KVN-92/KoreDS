package com.example.data.scanner

import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Environment
import com.example.core.storage.KoreWorkspaceManager
import com.example.data.local.GameEntity
import com.example.data.local.KoreDao
import com.example.model.ConsoleCatalog
import com.example.util.TitleNormalizer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import android.content.pm.ApplicationInfo

data class InstalledAppInfo(
    val packageName: String,
    val label: String,
    val isGame: Boolean = false
)

internal fun isAndroidGameApp(appInfo: ApplicationInfo?): Boolean {
    if (appInfo == null) return false
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
        appInfo.category == ApplicationInfo.CATEGORY_GAME
    ) {
        return true
    }
    @Suppress("DEPRECATION")
    return (appInfo.flags and ApplicationInfo.FLAG_IS_GAME) != 0
}

data class ScanReport(
    val consolesMatched: Int,
    val totalGamesIndexed: Int,
    val newGamesAdded: Int,
    val removedMissingGames: Int,
    val rootExists: Boolean,
    val skippedUnmountedRoots: List<String> = emptyList(),
    val hiddenMultiDiscChildFiles: Int = 0
)

/**
 * Pure multi-disc / multi-track descriptor parser for `.m3u`, `.cue`, and `.gdi` sets.
 * Computes the set of child disc/track files referenced by parent playlist/sheet files so
 * KoreDS shows one clean playable entry instead of 10 duplicate `.bin` tracks or individual discs.
 */
object MultiDiscFilter {

    private val cueFileRegex = Regex("""^\s*FILE\s+(?:"([^"]+)"|(\S+))""", RegexOption.IGNORE_CASE)
    private val gdiTrackRegex = Regex("""^\s*\d+\s+\d+\s+\d+\s+\d+\s+(?:"([^"]+)"|(\S+))""")

    data class DeduplicationResult(
        val suppressedPaths: Set<String>,
        val multiDiscParentPaths: Set<String>
    )

    fun analyzeFiles(files: List<File>): DeduplicationResult {
        val suppressed = HashSet<String>()
        val multiDiscParents = HashSet<String>()

        // 1. Parse .m3u playlists first (highest-level multi-disc containers)
        files.filter { it.extension.equals("m3u", ignoreCase = true) }.forEach { m3uFile ->
            val parentDir = m3uFile.parentFile ?: return@forEach
            val referenced = parseM3uEntries(m3uFile, parentDir)
            if (referenced.isNotEmpty()) {
                suppressed.addAll(referenced)
                if (referenced.size >= 2) {
                    multiDiscParents.add(canonicalKey(m3uFile))
                }
            }
        }

        // 2. Parse .cue sheets (hide referenced .bin/.img/.wav/.iso tracks)
        files.filter { it.extension.equals("cue", ignoreCase = true) }.forEach { cueFile ->
            val parentDir = cueFile.parentFile ?: return@forEach
            val referenced = parseCueEntries(cueFile, parentDir)
            if (referenced.isNotEmpty()) {
                suppressed.addAll(referenced)
            }
        }

        // 3. Parse .gdi Dreamcast sheets (hide referenced .bin/.raw tracks)
        files.filter { it.extension.equals("gdi", ignoreCase = true) }.forEach { gdiFile ->
            val parentDir = gdiFile.parentFile ?: return@forEach
            val referenced = parseGdiEntries(gdiFile, parentDir)
            if (referenced.isNotEmpty()) {
                suppressed.addAll(referenced)
            }
        }

        return DeduplicationResult(
            suppressedPaths = suppressed,
            multiDiscParentPaths = multiDiscParents
        )
    }

    private fun parseM3uEntries(m3uFile: File, parentDir: File): Set<String> {
        val out = HashSet<String>()
        runCatching {
            m3uFile.forEachLine { raw ->
                val line = raw.trim()
                if (line.isEmpty() || line.startsWith("#")) return@forEachLine
                val normalizedRel = line.replace('\\', '/')
                val resolved = File(parentDir, normalizedRel)
                out.add(canonicalKey(resolved))
                // If an .m3u points to a .cue, also suppress the .cue's tracks even if nested
                if (resolved.extension.equals("cue", ignoreCase = true) && resolved.isFile) {
                    out.addAll(parseCueEntries(resolved, resolved.parentFile ?: parentDir))
                }
            }
        }
        return out
    }

    private fun parseCueEntries(cueFile: File, parentDir: File): Set<String> {
        val out = HashSet<String>()
        runCatching {
            cueFile.forEachLine { raw ->
                val match = cueFileRegex.find(raw) ?: return@forEachLine
                val name = (match.groupValues[1].ifBlank { match.groupValues[2] }).trim()
                if (name.isNotBlank()) {
                    val resolved = File(parentDir, name.replace('\\', '/'))
                    out.add(canonicalKey(resolved))
                }
            }
        }
        return out
    }

    private fun parseGdiEntries(gdiFile: File, parentDir: File): Set<String> {
        val out = HashSet<String>()
        runCatching {
            gdiFile.forEachLine { raw ->
                val match = gdiTrackRegex.find(raw) ?: return@forEachLine
                val name = (match.groupValues[1].ifBlank { match.groupValues[2] }).trim()
                if (name.isNotBlank()) {
                    val resolved = File(parentDir, name.replace('\\', '/'))
                    out.add(canonicalKey(resolved))
                }
            }
        }
        return out
    }

    fun canonicalKey(file: File): String =
        runCatching { file.canonicalPath }.getOrDefault(file.absolutePath).lowercase()
}

class LocalLibraryScanner(
    private val context: Context,
    private val dao: KoreDao
) {
    fun hasAllFilesAccess(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            runCatching { Environment.isExternalStorageManager() }.getOrDefault(false)
        } else {
            true
        }
    }

    suspend fun generateConsoleSlugFolders(rootPath: String): Result<Int> =
        KoreWorkspaceManager.createEsdeRomFolders(rootPath)

    /**
     * Backward-compatible single-root scan wrapper delegating to [scanRootDirectories].
     */
    suspend fun scanRootDirectory(
        rootPath: String,
        mediaRootPath: String = ""
    ): ScanReport = scanRootDirectories(
        rootPaths = listOf(rootPath),
        mediaRootPath = mediaRootPath
    )

    /**
     * Scans one or more ROM root paths (e.g., internal KoreDS/ROMs + secondary microSD ROMs):
     * - Builds a single-pass in-memory ES-DE media index per console for fast microSD performance
     * - Parses `.m3u` / `.cue` / `.gdi` files to hide referenced `.bin` tracks and child discs
     * - Preserves 100% of existing metadata (playtime, favorites, hidden, customTitle, MD5, overrides, 2nd-screen)
     * - Skips pruning for any root path that is currently unmounted/unreadable (SD card protection)
     * - Batches Room deletions in chunks of 500 to prevent SQLite's 999-parameter limit crash
     */
    suspend fun scanRootDirectories(
        rootPaths: List<String>,
        mediaRootPath: String = ""
    ): ScanReport = withContext(Dispatchers.IO) {
        val cleanedRoots = rootPaths.map { it.trim() }.filter { it.isNotBlank() }.distinct()
        val mountedRootDirs = mutableListOf<File>()
        val unmountedRoots = mutableListOf<String>()

        for (path in cleanedRoots) {
            val dir = File(path)
            val readable = dir.exists() && dir.isDirectory && runCatching { dir.canRead() }.getOrDefault(false)
            if (readable) {
                mountedRootDirs += dir
            } else {
                unmountedRoots += path
            }
        }

        if (mountedRootDirs.isEmpty()) {
            return@withContext ScanReport(
                consolesMatched = 0,
                totalGamesIndexed = 0,
                newGamesAdded = 0,
                removedMissingGames = 0,
                rootExists = false,
                skippedUnmountedRoots = unmountedRoots
            )
        }

        val existingRoms = dao.getAllRomGamesOnce().associateBy { it.id }
        val discoveredById = LinkedHashMap<String, GameEntity>()
        val mediaIndexCache = HashMap<String, KoreWorkspaceManager.EsdeConsoleMediaIndex>()
        val matchedConsoleSlugs = HashSet<String>()
        var hiddenChildFileCount = 0

        for (rootDir in mountedRootDirs) {
            val subDirs = rootDir.listFiles()?.filter { it.isDirectory }.orEmpty()
            for (consoleDir in subDirs) {
                val system = ConsoleCatalog.findByFolderOrRommSlug(consoleDir.name) ?: continue
                if (system.isVirtualAndroid) continue
                matchedConsoleSlugs.add(system.slug)

                val mediaIndex = mediaIndexCache.getOrPut(system.slug) {
                    KoreWorkspaceManager.buildConsoleMediaIndex(
                        mediaRootPath = mediaRootPath,
                        consoleSlug = system.slug
                    )
                }

                // Collect candidate files first so multi-disc (.m3u/.cue/.gdi) filtering is exact
                val allDirFiles = consoleDir.walkTopDown()
                    .filter { it.isFile && !it.name.startsWith(".") }
                    .toList()
                val dedup = MultiDiscFilter.analyzeFiles(allDirFiles)

                for (file in allDirFiles) {
                    val ext = file.extension.lowercase()
                    if (ext !in system.extensions || ConsoleCatalog.isKnownBiosOrNonGameFile(file.name)) {
                        continue
                    }
                    val canonical = MultiDiscFilter.canonicalKey(file)
                    if (canonical in dedup.suppressedPaths) {
                        hiddenChildFileCount++
                        continue
                    }

                    val id = "${system.slug}::${file.absolutePath}"
                    val prev = existingRoms[id]
                    val cleanDisplay = TitleNormalizer.displayTitleFromFileName(file.name)
                    val normalized = TitleNormalizer.normalizeForMatch(file.name)

                    val localBoxart = mediaIndex.findBoxart(file.name)
                    val localTitleScreen = mediaIndex.findTitleScreen(file.name)
                    val prevBoxart = prev?.boxartUrl?.takeUnless { it.startsWith("/") && !File(it).exists() }
                    val prevTitle = prev?.titleScreenUrl?.takeUnless { it.startsWith("/") && !File(it).exists() }

                    val isMultiDisc = canonical in dedup.multiDiscParentPaths ||
                        ext == "m3u"

                    discoveredById[id] = GameEntity(
                        id = id,
                        consoleSlug = system.slug,
                        title = prev?.title ?: cleanDisplay,
                        cleanSearchTitle = normalized,
                        filePath = file.absolutePath,
                        fileName = file.name,
                        fileSizeBytes = file.length(),
                        boxartUrl = prevBoxart ?: localBoxart,
                        titleScreenUrl = prevTitle ?: localTitleScreen,
                        scrapeAttempted = prev?.scrapeAttempted ?: (localBoxart != null || localTitleScreen != null),
                        lastPlayedAt = prev?.lastPlayedAt,
                        launchCount = prev?.launchCount ?: 0,
                        emulatorOverridePackage = prev?.emulatorOverridePackage,
                        emulatorOverridePresetId = prev?.emulatorOverridePresetId,
                        emulatorOverrideCoreName = prev?.emulatorOverrideCoreName,
                        emulatorOverrideRetroArchPackage = prev?.emulatorOverrideRetroArchPackage,
                        raGameId = prev?.raGameId,
                        raTotalAchievements = prev?.raTotalAchievements ?: 0,
                        raUnlockedSoftcore = prev?.raUnlockedSoftcore ?: 0,
                        raUnlockedHardcore = prev?.raUnlockedHardcore ?: 0,
                        isAndroidApp = false,
                        totalPlayTimeMs = prev?.totalPlayTimeMs ?: 0L,
                        isFavorite = prev?.isFavorite ?: false,
                        isHidden = prev?.isHidden ?: false,
                        customTitle = prev?.customTitle,
                        secondScreenMode = prev?.secondScreenMode,
                        romMd5Hash = prev?.romMd5Hash,
                        isMultiDisc = isMultiDisc
                    )
                }
            }
        }

        val discoveredList = discoveredById.values.toList()
        if (discoveredList.isNotEmpty()) {
            // Chunk inserts too for huge libraries to avoid large transaction spikes
            discoveredList.chunked(500).forEach { batch ->
                dao.upsertGames(batch)
            }
        }

        // Unmounted SD Guard: ONLY prune missing ROMs that live inside roots that were actually mounted & scanned
        val mountedPrefixes = mountedRootDirs.flatMap { dir ->
            val paths = linkedSetOf(dir.absolutePath)
            runCatching { dir.canonicalPath }.getOrNull()?.let { paths += it }
            paths.map { p -> if (p.endsWith(File.separator)) p else "$p${File.separator}" }
        }
        val unmountedPrefixes = unmountedRoots.flatMap { path ->
            val trimmed = path.trimEnd('/')
            val paths = linkedSetOf(trimmed)
            runCatching { File(trimmed).canonicalPath }.getOrNull()?.let { paths += it.trimEnd('/') }
            paths.map { p -> "$p${File.separator}" }
        }

        val missingIds = existingRoms.values
            .filter { old ->
                if (old.id in discoveredById) return@filter false
                // Never prune if file belongs to an explicitly configured but currently unmounted SD root
                if (unmountedPrefixes.any { prefix -> old.filePath.startsWith(prefix, ignoreCase = true) }) {
                    return@filter false
                }
                // Only prune if it lives under one of the mounted roots we just scanned (or all configured roots were mounted)
                val belongsToMounted = mountedPrefixes.any { prefix ->
                    old.filePath.startsWith(prefix, ignoreCase = true)
                }
                belongsToMounted || unmountedRoots.isEmpty()
            }
            .map { it.id }

        if (missingIds.isNotEmpty()) {
            dao.deleteGamesByIdsSafely(missingIds)
        }

        val newCount = discoveredList.count { it.id !in existingRoms }
        ScanReport(
            consolesMatched = matchedConsoleSlugs.size,
            totalGamesIndexed = discoveredList.size,
            newGamesAdded = newCount,
            removedMissingGames = missingIds.size,
            rootExists = true,
            skippedUnmountedRoots = unmountedRoots,
            hiddenMultiDiscChildFiles = hiddenChildFileCount
        )
    }

    /**
     * Lightweight O(consoles) directory fingerprint checking only console folder `lastModified`
     * timestamps and direct entry counts so startup/resume can prompt "New ROMs found" with zero
     * deep filesystem traversal.
     */
    suspend fun computeRomsFingerprint(rootPaths: List<String>): String = withContext(Dispatchers.IO) {
        val parts = mutableListOf<String>()
        rootPaths.map { it.trim() }.filter { it.isNotBlank() }.distinct().sorted().forEach { path ->
            val rootDir = File(path)
            if (!rootDir.exists() || !rootDir.isDirectory || !rootDir.canRead()) return@forEach
            val subDirs = rootDir.listFiles()?.filter { it.isDirectory }?.sortedBy { it.name.lowercase() }.orEmpty()
            for (dir in subDirs) {
                val system = ConsoleCatalog.findByFolderOrRommSlug(dir.name) ?: continue
                if (system.isVirtualAndroid) continue
                val count = dir.list()?.size ?: 0
                parts += "${path}|${dir.name}|${count}|${dir.lastModified()}"
            }
        }
        parts.joinToString(";")
    }

    /**
     * Lightweight check for newly downloaded `.apk` files inside `<KoreDS Root>/updates`.
     */
    suspend fun findUpdateApks(updatesDirPath: String): List<File> = withContext(Dispatchers.IO) {
        val dir = File(updatesDirPath.trim())
        if (!dir.exists() || !dir.isDirectory || !dir.canRead()) return@withContext emptyList()
        dir.listFiles()
            ?.filter { it.isFile && it.extension.equals("apk", ignoreCase = true) && it.length() > 0L }
            ?.sortedByDescending { it.lastModified() }
            .orEmpty()
    }

    suspend fun computeUpdatesApkFingerprint(updatesDirPath: String): String {
        val apks = findUpdateApks(updatesDirPath)
        return apks.joinToString(";") { "${it.name}|${it.length()}|${it.lastModified()}" }
    }

    suspend fun queryLaunchableInstalledApps(): List<InstalledAppInfo> = withContext(Dispatchers.IO) {
        val pm = context.packageManager
        val mainIntent = Intent(Intent.ACTION_MAIN, null).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        val resolveInfos = pm.queryIntentActivities(mainIntent, 0)
        val ownPackage = context.packageName

        resolveInfos
            .mapNotNull { info ->
                val pkg = info.activityInfo?.packageName ?: return@mapNotNull null
                if (pkg == ownPackage) return@mapNotNull null
                val label = info.loadLabel(pm).toString().trim().takeUnless { it.isEmpty() } ?: pkg
                InstalledAppInfo(
                    packageName = pkg,
                    label = label,
                    isGame = isAndroidGameApp(info.activityInfo?.applicationInfo)
                )
            }
            .distinctBy { it.packageName }
            .sortedBy { it.label.lowercase() }
    }

    suspend fun setAndroidGameIncluded(app: InstalledAppInfo, included: Boolean) = withContext(Dispatchers.IO) {
        if (included) {
            val id = "android::${app.packageName}"
            val existing = dao.getGameById(id)
            val entity = existing?.copy(
                title = app.label,
                cleanSearchTitle = TitleNormalizer.normalizeForMatch(app.label),
                filePath = app.packageName,
                fileName = app.packageName,
                isAndroidApp = true
            ) ?: GameEntity(
                id = id,
                consoleSlug = "android",
                title = app.label,
                cleanSearchTitle = TitleNormalizer.normalizeForMatch(app.label),
                filePath = app.packageName,
                fileName = app.packageName,
                fileSizeBytes = 0L,
                isAndroidApp = true
            )
            dao.upsertGame(entity)
        } else {
            dao.deleteAndroidGameByPackage(app.packageName)
        }
    }
}
