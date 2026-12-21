package com.example.data.scanner

import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Environment
import com.example.data.local.GameEntity
import com.example.data.local.KoreDao
import com.example.model.ConsoleCatalog
import com.example.util.TitleNormalizer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

data class InstalledAppInfo(
    val packageName: String,
    val label: String
)

data class ScanReport(
    val consolesMatched: Int,
    val totalGamesIndexed: Int,
    val newGamesAdded: Int,
    val removedMissingGames: Int,
    val rootExists: Boolean
)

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

    suspend fun generateConsoleSlugFolders(rootPath: String): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val rootDir = File(rootPath)
            if (!rootDir.exists()) {
                rootDir.mkdirs()
            }
            var created = 0
            ConsoleCatalog.systems
                .filter { !it.isVirtualAndroid }
                .forEach { system ->
                    val folder = File(rootDir, system.slug)
                    if (!folder.exists() && folder.mkdirs()) {
                        created++
                    }
                }
            created
        }
    }

    suspend fun scanRootDirectory(rootPath: String): ScanReport = withContext(Dispatchers.IO) {
        val rootDir = File(rootPath)
        if (!rootDir.exists() || !rootDir.isDirectory) {
            return@withContext ScanReport(
                consolesMatched = 0,
                totalGamesIndexed = 0,
                newGamesAdded = 0,
                removedMissingGames = 0,
                rootExists = false
            )
        }

        val existingRoms = dao.getAllRomGamesOnce().associateBy { it.id }
        val discoveredEntities = mutableListOf<GameEntity>()
        var matchedConsoles = 0

        val subDirs = rootDir.listFiles()?.filter { it.isDirectory }.orEmpty()
        for (consoleDir in subDirs) {
            val system = ConsoleCatalog.findByFolderOrRommSlug(consoleDir.name) ?: continue
            if (system.isVirtualAndroid) continue
            matchedConsoles++

            // Full recursive scan across all nested subfolders
            consoleDir.walkTopDown()
                .filter { it.isFile && !it.name.startsWith(".") }
                .forEach { file ->
                    val ext = file.extension.lowercase()
                    if (ext in system.extensions && !ConsoleCatalog.isKnownBiosOrNonGameFile(file.name)) {
                        val id = "${system.slug}::${file.absolutePath}"
                        val prev = existingRoms[id]
                        val cleanDisplay = TitleNormalizer.displayTitleFromFileName(file.name)
                        val normalized = TitleNormalizer.normalizeForMatch(file.name)

                        discoveredEntities += GameEntity(
                            id = id,
                            consoleSlug = system.slug,
                            title = prev?.title ?: cleanDisplay,
                            cleanSearchTitle = normalized,
                            filePath = file.absolutePath,
                            fileName = file.name,
                            fileSizeBytes = file.length(),
                            boxartUrl = prev?.boxartUrl,
                            titleScreenUrl = prev?.titleScreenUrl,
                            scrapeAttempted = prev?.scrapeAttempted ?: false,
                            lastPlayedAt = prev?.lastPlayedAt,
                            launchCount = prev?.launchCount ?: 0,
                            emulatorOverridePackage = prev?.emulatorOverridePackage,
                            raGameId = prev?.raGameId,
                            raTotalAchievements = prev?.raTotalAchievements ?: 0,
                            raUnlockedSoftcore = prev?.raUnlockedSoftcore ?: 0,
                            raUnlockedHardcore = prev?.raUnlockedHardcore ?: 0,
                            isAndroidApp = false
                        )
                    }
                }
        }

        if (discoveredEntities.isNotEmpty()) {
            dao.upsertGames(discoveredEntities)
        }

        val discoveredIds = discoveredEntities.map { it.id }.toSet()
        val missingIds = existingRoms.keys.filter { it !in discoveredIds }
        if (missingIds.isNotEmpty()) {
            dao.deleteGamesByIds(missingIds)
        }

        val newCount = discoveredEntities.count { it.id !in existingRoms }
        ScanReport(
            consolesMatched = matchedConsoles,
            totalGamesIndexed = discoveredEntities.size,
            newGamesAdded = newCount,
            removedMissingGames = missingIds.size,
            rootExists = true
        )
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
                val label = info.loadLabel(pm)?.toString()?.trim().takeUnless { it.isNullOrEmpty() } ?: pkg
                InstalledAppInfo(packageName = pkg, label = label)
            }
            .distinctBy { it.packageName }
            .sortedBy { it.label.lowercase() }
    }

    suspend fun setAndroidGameIncluded(app: InstalledAppInfo, included: Boolean) = withContext(Dispatchers.IO) {
        if (included) {
            val id = "android::${app.packageName}"
            val existing = dao.getGameById(id)
            dao.upsertGame(
                GameEntity(
                    id = id,
                    consoleSlug = "android",
                    title = app.label,
                    cleanSearchTitle = TitleNormalizer.normalizeForMatch(app.label),
                    filePath = app.packageName,
                    fileName = app.packageName,
                    fileSizeBytes = 0L,
                    lastPlayedAt = existing?.lastPlayedAt,
                    launchCount = existing?.launchCount ?: 0,
                    isAndroidApp = true
                )
            )
        } else {
            dao.deleteAndroidGameByPackage(app.packageName)
        }
    }
}
