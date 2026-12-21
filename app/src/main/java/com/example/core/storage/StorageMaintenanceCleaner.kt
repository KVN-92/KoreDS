package com.example.core.storage

import android.content.Context
import androidx.compose.runtime.Immutable
import coil.Coil
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

@Immutable
data class StorageMaintenanceSnapshot(
    val imageCacheBytes: Long = 0L,
    val updateApksBytes: Long = 0L,
    val updateApksCount: Int = 0
)

/**
 * Inspects and cleans transient caches (Coil image disk/memory cache and old downloaded `.apk`
 * installers inside `<KoreDS Root>/updates/` and internal cache) without ever touching ROMs or covers.
 */
object StorageMaintenanceCleaner {

    const val COIL_CACHE_DIR_NAME = "coil_poster_cache"

    suspend fun inspect(context: Context, workspaceRootPath: String): StorageMaintenanceSnapshot =
        withContext(Dispatchers.IO) {
            val imageCacheDir = File(context.cacheDir, COIL_CACHE_DIR_NAME)
            val legacyCoilDir = File(context.cacheDir, "image_cache")
            val imageBytes = folderSize(imageCacheDir) + folderSize(legacyCoilDir)

            val apkFiles = collectUpdateApkFiles(context, workspaceRootPath)
            StorageMaintenanceSnapshot(
                imageCacheBytes = imageBytes,
                updateApksBytes = apkFiles.sumOf { it.length() },
                updateApksCount = apkFiles.size
            )
        }

    @OptIn(coil.annotation.ExperimentalCoilApi::class)
    suspend fun clearImageCache(context: Context): Long = withContext(Dispatchers.IO) {
        val loader = runCatching { Coil.imageLoader(context) }.getOrNull()
        runCatching { loader?.memoryCache?.clear() }
        runCatching { loader?.diskCache?.clear() }

        val customDir = File(context.cacheDir, COIL_CACHE_DIR_NAME)
        val legacyDir = File(context.cacheDir, "image_cache")
        val freed = folderSize(customDir) + folderSize(legacyDir)
        runCatching { customDir.deleteRecursively() }
        runCatching { legacyDir.deleteRecursively() }
        freed
    }

    suspend fun clearUpdateApks(context: Context, workspaceRootPath: String): Pair<Int, Long> =
        withContext(Dispatchers.IO) {
            val files = collectUpdateApkFiles(context, workspaceRootPath)
            var count = 0
            var freed = 0L
            files.forEach { apk ->
                val len = apk.length()
                if (runCatching { apk.delete() }.getOrDefault(false)) {
                    count++
                    freed += len
                }
            }
            count to freed
        }

    private fun collectUpdateApkFiles(context: Context, workspaceRootPath: String): List<File> {
        val dirs = listOf(
            KoreWorkspaceManager.updatesDirForRoot(workspaceRootPath),
            File(context.cacheDir, KoreWorkspaceManager.UPDATES_DIR_NAME)
        ).distinctBy { it.absolutePath }

        return dirs.flatMap { dir ->
            if (!dir.exists() || !dir.isDirectory) {
                emptyList()
            } else {
                dir.listFiles()
                    ?.filter { it.isFile && (it.extension.equals("apk", ignoreCase = true) || it.name.endsWith(".apk.part")) }
                    .orEmpty()
            }
        }
    }

    private fun folderSize(dir: File): Long {
        if (!dir.exists()) return 0L
        if (dir.isFile) return dir.length()
        return runCatching {
            dir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
        }.getOrDefault(0L)
    }
}
