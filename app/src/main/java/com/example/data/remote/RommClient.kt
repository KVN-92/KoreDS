package com.example.data.remote

import android.net.Uri
import com.example.core.storage.KoreWorkspaceManager
import com.example.model.ConsoleCatalog
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import okhttp3.Credentials
import okhttp3.FormBody
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.TimeUnit

@JsonClass(generateAdapter = true)
internal data class PersistedRommDownloadRecord(
    val romId: Int,
    val title: String,
    val fileName: String,
    val consoleSlug: String,
    val downloadedBytes: Long = 0L,
    val totalBytes: Long = 0L,
    val status: String = DownloadStatus.COMPLETED.name,
    val targetPath: String = "",
    val errorMessage: String? = null,
    val rawFileName: String = "",
    val coverUrl: String? = null,
    val platformId: Int = 0,
    val platformSlug: String = ""
)

data class RommPlatform(
    val id: Int,
    val slug: String,
    val name: String,
    val romCount: Int,
    val mappedLocalSlug: String
)

data class RommRomItem(
    val id: Int,
    val platformId: Int,
    val platformSlug: String,
    val mappedLocalSlug: String,
    val name: String,
    val fileName: String,
    val fileSizeBytes: Long,
    val coverUrl: String?,
    val summary: String = "",
    val genres: List<String> = emptyList(),
    val regions: List<String> = emptyList(),
    val releaseYear: String? = null,
    val publisher: String? = null,
    val screenshotUrls: List<String> = emptyList(),
    val detailLoaded: Boolean = false
)

enum class DownloadStatus {
    QUEUED,
    DOWNLOADING,
    COMPLETED,
    FAILED
}

data class RommDownloadTask(
    val romId: Int,
    val title: String,
    val fileName: String,
    val consoleSlug: String,
    val downloadedBytes: Long = 0L,
    val totalBytes: Long = 0L,
    val status: DownloadStatus = DownloadStatus.QUEUED,
    val targetPath: String = "",
    val errorMessage: String? = null,
    val rawFileName: String = fileName,
    val coverUrl: String? = null,
    val platformId: Int = 0,
    val platformSlug: String = consoleSlug
) {
    val progressFraction: Float
        get() = if (totalBytes > 0L) {
            (downloadedBytes.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f)
        } else {
            0f
        }

    fun toRomItem(): RommRomItem = RommRomItem(
        id = romId,
        platformId = platformId,
        platformSlug = platformSlug,
        mappedLocalSlug = consoleSlug,
        name = title,
        fileName = rawFileName.ifBlank { fileName },
        fileSizeBytes = totalBytes,
        coverUrl = coverUrl
    )
}

class RommClient(
    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .build(),
    private val historyFile: File? = null,
    private val availableBytesProvider: (File) -> Long = { dir ->
        runCatching { android.os.StatFs(dir.absolutePath).availableBytes }.getOrDefault(Long.MAX_VALUE)
    }
) {
    // Lifecycle-independent background scope so AYN Thor lid closure never aborts ROM downloads
    private val downloadScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val downloadSemaphore = Semaphore(2)

    private val activeJobs = java.util.concurrent.ConcurrentHashMap<Int, kotlinx.coroutines.Job>()
    private val activeCalls = java.util.concurrent.ConcurrentHashMap<Int, okhttp3.Call>()

    private val _downloads = MutableStateFlow<List<RommDownloadTask>>(loadInitialHistory())
    val downloads: StateFlow<List<RommDownloadTask>> = _downloads.asStateFlow()

    private val romDetailCache = com.example.core.network.BoundedLruCache<Int, RommRomItem>(maxEntries = 128)

    suspend fun authenticateOAuthOrBasic(
        rawBaseUrl: String,
        username: String,
        password: String
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val baseUrl = normalizeBaseUrl(rawBaseUrl)
            val form = FormBody.Builder()
                .add("grant_type", "password")
                .add("username", username)
                .add("password", password)
                .add("scope", "roms.read platforms.read")
                .build()

            val tokenReq = Request.Builder()
                .url("$baseUrl/api/token")
                .post(form)
                .build()

            val oauthToken = runCatching {
                httpClient.newCall(tokenReq).execute().use { resp ->
                    if (resp.isSuccessful) {
                        val json = JSONObject(resp.body?.string().orEmpty())
                        json.optString("access_token").takeIf { it.isNotBlank() }
                    } else {
                        null
                    }
                }
            }.getOrNull()

            if (!oauthToken.isNullOrBlank()) {
                return@runCatching "Bearer $oauthToken"
            }

            // Fallback verification via HTTP Basic for older self-hosted RomM setups
            val basicHeader = Credentials.basic(username, password)
            val verifyReq = Request.Builder()
                .url("$baseUrl/api/platforms")
                .header("Authorization", basicHeader)
                .get()
                .build()

            httpClient.newCall(verifyReq).execute().use { resp ->
                if (!resp.isSuccessful) {
                    error("RomM login failed (HTTP ${resp.code}). Check URL and credentials.")
                }
            }
            basicHeader
        }
    }

    suspend fun verifyApiToken(rawBaseUrl: String, rawToken: String): Result<String> =
        withContext(Dispatchers.IO) {
            runCatching {
                val baseUrl = normalizeBaseUrl(rawBaseUrl)
                val header = formatAuthHeader(rawToken)
                val req = Request.Builder()
                    .url("$baseUrl/api/platforms")
                    .header("Authorization", header)
                    .get()
                    .build()

                httpClient.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) {
                        error("RomM token verification failed (HTTP ${resp.code}).")
                    }
                }
                header
            }
        }

    suspend fun fetchPlatforms(rawBaseUrl: String, authToken: String): Result<List<RommPlatform>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val baseUrl = normalizeBaseUrl(rawBaseUrl)
                val req = Request.Builder()
                    .url("$baseUrl/api/platforms")
                    .header("Authorization", formatAuthHeader(authToken))
                    .get()
                    .build()

                httpClient.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) {
                        error("Failed to load RomM platforms (HTTP ${resp.code}).")
                    }
                    val rawBody = resp.body?.string().orEmpty()
                    val arr = parseArrayPayload(rawBody)
                    buildList {
                        for (i in 0 until arr.length()) {
                            val obj = arr.optJSONObject(i) ?: continue
                            val id = obj.optInt("id", -1)
                            if (id < 0) continue
                            val slug = obj.optString("slug", obj.optString("fs_slug", "unknown"))
                            val name = obj.optString("name", obj.optString("display_name", slug))
                            val count = obj.optInt("rom_count", obj.optInt("n_roms", 0))
                            val mapped = ConsoleCatalog.findByFolderOrRommSlug(slug)?.slug ?: slug.lowercase()
                            add(
                                RommPlatform(
                                    id = id,
                                    slug = slug,
                                    name = name,
                                    romCount = count,
                                    mappedLocalSlug = mapped
                                )
                            )
                        }
                    }
                }
            }
        }

    suspend fun fetchRomsForPlatform(
        rawBaseUrl: String,
        authToken: String,
        platform: RommPlatform
    ): Result<List<RommRomItem>> = withContext(Dispatchers.IO) {
        runCatching {
            val baseUrl = normalizeBaseUrl(rawBaseUrl)
            val req = Request.Builder()
                .url("$baseUrl/api/roms?platform_id=${platform.id}&limit=250")
                .header("Authorization", formatAuthHeader(authToken))
                .get()
                .build()

            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    error("Failed to fetch ROMs for ${platform.name} (HTTP ${resp.code}).")
                }
                val rawBody = resp.body?.string().orEmpty()
                val arr = parseArrayPayload(rawBody)
                buildList {
                    for (i in 0 until arr.length()) {
                        val obj = arr.optJSONObject(i) ?: continue
                        val parsed = parseRomJson(
                            obj = obj,
                            baseUrl = baseUrl,
                            platformId = platform.id,
                            platformSlug = platform.slug,
                            mappedLocalSlug = platform.mappedLocalSlug,
                            markDetailLoaded = false
                        ) ?: continue
                        add(romDetailCache[parsed.id] ?: parsed)
                    }
                }
            }
        }
    }

    suspend fun fetchRomDetail(
        rawBaseUrl: String,
        authToken: String,
        baseRom: RommRomItem
    ): Result<RommRomItem> = withContext(Dispatchers.IO) {
        romDetailCache[baseRom.id]?.let { return@withContext Result.success(it) }
        runCatching {
            val baseUrl = normalizeBaseUrl(rawBaseUrl)
            val req = Request.Builder()
                .url("$baseUrl/api/roms/${baseRom.id}")
                .header("Authorization", formatAuthHeader(authToken))
                .get()
                .build()

            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    return@runCatching baseRom.copy(detailLoaded = true)
                }
                val obj = JSONObject(resp.body?.string().orEmpty())
                val enriched = parseRomJson(
                    obj = obj,
                    baseUrl = baseUrl,
                    platformId = baseRom.platformId,
                    platformSlug = baseRom.platformSlug,
                    mappedLocalSlug = baseRom.mappedLocalSlug,
                    markDetailLoaded = true
                ) ?: baseRom.copy(detailLoaded = true)
                val merged = enriched.copy(
                    coverUrl = enriched.coverUrl ?: baseRom.coverUrl,
                    fileSizeBytes = enriched.fileSizeBytes.takeIf { it > 0L } ?: baseRom.fileSizeBytes,
                    summary = enriched.summary.ifBlank { baseRom.summary },
                    genres = enriched.genres.ifEmpty { baseRom.genres },
                    regions = enriched.regions.ifEmpty { baseRom.regions },
                    releaseYear = enriched.releaseYear ?: baseRom.releaseYear,
                    publisher = enriched.publisher ?: baseRom.publisher,
                    screenshotUrls = enriched.screenshotUrls.ifEmpty { baseRom.screenshotUrls },
                    detailLoaded = true
                )
                romDetailCache[baseRom.id] = merged
                merged
            }
        }
    }

    private fun parseRomJson(
        obj: JSONObject,
        baseUrl: String,
        platformId: Int,
        platformSlug: String,
        mappedLocalSlug: String,
        markDetailLoaded: Boolean
    ): RommRomItem? {
        val id = obj.optInt("id", -1)
        if (id < 0) return null
        val fileName = obj.optString("fs_name")
            .ifBlank { obj.optString("file_name") }
            .ifBlank { "${obj.optString("name", "rom_$id")}.zip" }
        val title = obj.optString("name").ifBlank { fileName.substringBeforeLast('.') }
        val size = obj.optLong("fs_size_bytes", obj.optLong("file_size_bytes", 0L))
        val rawCover = obj.optString("url_cover")
            .ifBlank { obj.optString("path_cover_large") }
            .ifBlank { obj.optString("path_cover_l") }
            .ifBlank { obj.optString("path_cover_small") }
        val coverUrl = resolveMediaUrl(baseUrl, rawCover)

        val meta = obj.optJSONObject("metadatum")
            ?: obj.optJSONObject("igdb_metadata")
            ?: obj.optJSONObject("moby_metadata")
        val summary = obj.optString("summary")
            .ifBlank { meta?.optString("summary").orEmpty() }
            .ifBlank { obj.optString("description") }
            .trim()
            .takeIf { it != "null" }
            .orEmpty()

        val genres = parseStringList(obj.optJSONArray("genres"))
            .ifEmpty { parseStringList(meta?.optJSONArray("genres")) }
        val regions = parseStringList(obj.optJSONArray("regions"))
            .ifEmpty { parseStringList(obj.optJSONArray("languages")) }
        val companies = parseStringList(obj.optJSONArray("companies"))
            .ifEmpty { parseStringList(meta?.optJSONArray("companies")) }
        val publisher = companies.firstOrNull()

        val rawReleaseEpoch = meta?.optLong("first_release_date", 0L)
            ?.takeIf { it > 0L }
            ?: obj.optLong("first_release_date", 0L).takeIf { it > 0L }
        val releaseYear = when {
            rawReleaseEpoch != null -> {
                val millis = if (rawReleaseEpoch > 10_000_000_000L) rawReleaseEpoch else rawReleaseEpoch * 1000L
                val cal = java.util.Calendar.getInstance().apply { timeInMillis = millis }
                cal.get(java.util.Calendar.YEAR).takeIf { it in 1970..2035 }?.toString()
            }
            else -> obj.optString("release_year").takeIf { it.length == 4 && it.all(Char::isDigit) }
        }

        val screenshots = (
            parseStringList(obj.optJSONArray("url_screenshots")) +
                parseStringList(obj.optJSONArray("path_screenshots")) +
                parseStringList(meta?.optJSONArray("screenshots"))
            )
            .mapNotNull { resolveMediaUrl(baseUrl, it) }
            .distinct()
            .take(6)

        return RommRomItem(
            id = id,
            platformId = platformId,
            platformSlug = platformSlug,
            mappedLocalSlug = mappedLocalSlug,
            name = title,
            fileName = fileName,
            fileSizeBytes = size,
            coverUrl = coverUrl,
            summary = summary,
            genres = genres,
            regions = regions,
            releaseYear = releaseYear,
            publisher = publisher,
            screenshotUrls = screenshots,
            detailLoaded = markDetailLoaded || summary.isNotBlank()
        )
    }

    private fun resolveMediaUrl(baseUrl: String, raw: String): String? {
        val clean = raw.trim()
        if (clean.isBlank() || clean == "null") return null
        return when {
            clean.startsWith("http://") || clean.startsWith("https://") -> clean
            clean.startsWith("/") -> "$baseUrl$clean"
            else -> "$baseUrl/$clean"
        }
    }

    private fun parseStringList(array: JSONArray?): List<String> {
        if (array == null) return emptyList()
        return buildList {
            for (i in 0 until array.length()) {
                val raw = array.opt(i)
                val value = when (raw) {
                    is String -> raw
                    is JSONObject -> raw.optString("name").ifBlank { raw.optString("url") }
                    else -> ""
                }.trim()
                if (value.isNotBlank() && value != "null") add(value)
            }
        }
    }

    fun enqueueDownload(
        rawBaseUrl: String,
        authToken: String,
        rom: RommRomItem,
        rootRomsPath: String,
        onDownloadCompleted: suspend (File, RommRomItem) -> Unit
    ) {
        val existingActive = _downloads.value.firstOrNull {
            it.romId == rom.id && (it.status == DownloadStatus.DOWNLOADING || it.status == DownloadStatus.QUEUED)
        }
        if (existingActive != null) return

        val consoleDir = KoreWorkspaceManager.resolveRomConsoleDir(rootRomsPath, rom.mappedLocalSlug)
        val safeFileName = sanitizeRomFileName(rom.fileName, fallbackId = rom.id)
        val targetFile = File(consoleDir, safeFileName)
        val tempFile = File(consoleDir, "$safeFileName.part")

        // Pre-check available disk space before starting transfer
        if (rom.fileSizeBytes > 0L) {
            val probeDir = generateSequence(consoleDir) { it.parentFile }
                .firstOrNull { it.exists() }
                ?: consoleDir
            val freeBytes = availableBytesProvider(probeDir)
            val requiredBytes = rom.fileSizeBytes + MIN_FREE_SPACE_HEADROOM_BYTES
            if (freeBytes < requiredBytes) {
                runCatching { if (tempFile.exists()) tempFile.delete() }
                val needLabel = com.example.core.util.KoreFormatters.formatBytes(requiredBytes)
                val freeLabel = com.example.core.util.KoreFormatters.formatBytes(freeBytes.coerceAtLeast(0L))
                val lowStorageTask = RommDownloadTask(
                    romId = rom.id,
                    title = rom.name,
                    fileName = safeFileName,
                    consoleSlug = rom.mappedLocalSlug,
                    totalBytes = rom.fileSizeBytes,
                    status = DownloadStatus.FAILED,
                    targetPath = targetFile.absolutePath,
                    errorMessage = "Low Storage: need $needLabel free ($freeLabel available)",
                    rawFileName = rom.fileName,
                    coverUrl = rom.coverUrl,
                    platformId = rom.platformId,
                    platformSlug = rom.platformSlug
                )
                _downloads.update { list ->
                    list.filterNot { it.romId == rom.id } + lowStorageTask
                }
                persistHistorySnapshot()
                return
            }
        }

        val initialTask = RommDownloadTask(
            romId = rom.id,
            title = rom.name,
            fileName = safeFileName,
            consoleSlug = rom.mappedLocalSlug,
            totalBytes = rom.fileSizeBytes,
            status = DownloadStatus.QUEUED,
            targetPath = targetFile.absolutePath,
            rawFileName = rom.fileName,
            coverUrl = rom.coverUrl,
            platformId = rom.platformId,
            platformSlug = rom.platformSlug
        )

        _downloads.update { list ->
            list.filterNot { it.romId == rom.id } + initialTask
        }

        val job = downloadScope.launch {
            try {
                downloadSemaphore.withPermit {
                    if (_downloads.value.none { it.romId == rom.id }) return@withPermit
                    updateTask(rom.id) { it.copy(status = DownloadStatus.DOWNLOADING, errorMessage = null) }
                    runCatching {
                        if (!consoleDir.exists() && !consoleDir.mkdirs()) {
                            error("Cannot write to ${consoleDir.absolutePath}. Grant storage access in Settings.")
                        }
                        val canonicalDir = consoleDir.canonicalFile.path.trimEnd(File.separatorChar) + File.separator
                        if (!targetFile.canonicalFile.path.startsWith(canonicalDir) ||
                            !tempFile.canonicalFile.path.startsWith(canonicalDir)
                        ) {
                            error("Blocked unsafe destination path for downloaded ROM.")
                        }

                        val baseUrl = normalizeBaseUrl(rawBaseUrl)
                        val encodedFile = Uri.encode(rom.fileName)
                        val downloadUrl = "$baseUrl/api/roms/${rom.id}/content/$encodedFile"

                        val req = Request.Builder()
                            .url(downloadUrl)
                            .header("Authorization", formatAuthHeader(authToken))
                            .get()
                            .build()

                        val call = httpClient.newCall(req)
                        activeCalls[rom.id] = call
                        call.execute().use { resp ->
                            if (!resp.isSuccessful) {
                                error("HTTP ${resp.code} while downloading ${rom.fileName}")
                            }
                            val body = resp.body ?: error("Empty response stream")
                            val contentLen = body.contentLength().takeIf { it > 0L } ?: rom.fileSizeBytes

                            if (contentLen > 0L) {
                                val freeBytes = availableBytesProvider(consoleDir)
                                val requiredBytes = contentLen + MIN_FREE_SPACE_HEADROOM_BYTES
                                if (freeBytes < requiredBytes) {
                                    val needLabel = com.example.core.util.KoreFormatters.formatBytes(requiredBytes)
                                    val freeLabel = com.example.core.util.KoreFormatters.formatBytes(freeBytes.coerceAtLeast(0L))
                                    error("Low Storage: need $needLabel free ($freeLabel available)")
                                }
                            }

                            body.byteStream().use { input ->
                                FileOutputStream(tempFile).use { output ->
                                    val buffer = ByteArray(64 * 1024)
                                    var bytesRead: Int
                                    var accumulated = 0L
                                    var lastUiEmit = 0L

                                    while (input.read(buffer).also { bytesRead = it } != -1) {
                                        if (!kotlinx.coroutines.currentCoroutineContext()[kotlinx.coroutines.Job]!!.isActive) {
                                            throw kotlinx.coroutines.CancellationException("Download cancelled")
                                        }
                                        output.write(buffer, 0, bytesRead)
                                        accumulated += bytesRead
                                        val now = System.currentTimeMillis()
                                        if (now - lastUiEmit > 150L) {
                                            lastUiEmit = now
                                            updateTask(rom.id) {
                                                it.copy(
                                                    downloadedBytes = accumulated,
                                                    totalBytes = contentLen
                                                )
                                            }
                                        }
                                    }
                                    output.flush()
                                    updateTask(rom.id) {
                                        it.copy(
                                            downloadedBytes = accumulated,
                                            totalBytes = maxOf(contentLen, accumulated)
                                        )
                                    }
                                }
                            }
                        }

                        if (targetFile.exists()) targetFile.delete()
                        if (!tempFile.renameTo(targetFile)) {
                            tempFile.copyTo(targetFile, overwrite = true)
                            tempFile.delete()
                        }

                        updateTask(rom.id) { it.copy(status = DownloadStatus.COMPLETED, errorMessage = null) }
                        persistHistorySnapshot()
                        onDownloadCompleted(targetFile, rom)
                    }.onFailure { err ->
                        runCatching { if (tempFile.exists()) tempFile.delete() }
                        val stillPresent = _downloads.value.any { it.romId == rom.id }
                        if (stillPresent && err !is kotlinx.coroutines.CancellationException) {
                            updateTask(rom.id) {
                                it.copy(
                                    status = DownloadStatus.FAILED,
                                    errorMessage = err.localizedMessage ?: "Download failed"
                                )
                            }
                            persistHistorySnapshot()
                        }
                    }
                }
            } finally {
                activeCalls.remove(rom.id)
                activeJobs.remove(rom.id)
            }
        }
        activeJobs[rom.id] = job
    }

    fun cancelDownload(romId: Int) {
        val task = _downloads.value.firstOrNull { it.romId == romId }
        _downloads.update { list -> list.filterNot { it.romId == romId } }
        activeCalls.remove(romId)?.cancel()
        activeJobs.remove(romId)?.cancel()
        if (task != null && task.targetPath.isNotBlank()) {
            runCatching {
                val partFile = File("${task.targetPath}.part")
                if (partFile.exists()) partFile.delete()
            }
        }
        persistHistorySnapshot()
    }

    fun clearFinishedDownloads() {
        _downloads.update { list ->
            list.filter { it.status == DownloadStatus.DOWNLOADING || it.status == DownloadStatus.QUEUED }
        }
        persistHistorySnapshot()
    }

    internal fun sanitizeRomFileName(rawFileName: String, fallbackId: Int = 0): String {
        val baseSegment = rawFileName
            .substringAfterLast('/')
            .substringAfterLast('\\')
            .replace("\u0000", "")
            .trim()
        val cleaned = baseSegment
            .replace(Regex("[/\\\\:*?\"<>|]"), "_")
            .trimStart('.')
            .trim()
        return if (cleaned.isBlank() || cleaned == "." || cleaned == "..") {
            "rom_$fallbackId.bin"
        } else {
            cleaned
        }
    }

    private fun updateTask(romId: Int, transform: (RommDownloadTask) -> RommDownloadTask) {
        _downloads.update { list ->
            list.map { if (it.romId == romId) transform(it) else it }
        }
    }

    private fun loadInitialHistory(): List<RommDownloadTask> {
        val file = historyFile ?: return emptyList()
        if (!file.isFile || !file.canRead()) return emptyList()
        return runCatching {
            val records = historyListAdapter.fromJson(file.readText()).orEmpty()
            records.mapNotNull { rec ->
                if (rec.romId < 0) return@mapNotNull null
                val parsedStatus = runCatching { DownloadStatus.valueOf(rec.status) }
                    .getOrDefault(DownloadStatus.FAILED)
                val finalStatus = if (parsedStatus == DownloadStatus.COMPLETED || parsedStatus == DownloadStatus.FAILED) {
                    parsedStatus
                } else {
                    DownloadStatus.FAILED
                }
                RommDownloadTask(
                    romId = rec.romId,
                    title = rec.title.ifBlank { rec.fileName },
                    fileName = rec.fileName,
                    consoleSlug = rec.consoleSlug,
                    downloadedBytes = rec.downloadedBytes,
                    totalBytes = rec.totalBytes,
                    status = finalStatus,
                    targetPath = rec.targetPath,
                    errorMessage = rec.errorMessage?.takeIf { it.isNotBlank() }
                        ?: if (finalStatus == DownloadStatus.FAILED) "Interrupted — tap Retry" else null,
                    rawFileName = rec.rawFileName.ifBlank { rec.fileName },
                    coverUrl = rec.coverUrl?.takeIf { it.isNotBlank() },
                    platformId = rec.platformId,
                    platformSlug = rec.platformSlug.ifBlank { rec.consoleSlug }
                )
            }
        }.getOrDefault(emptyList())
    }

    private fun persistHistorySnapshot() {
        val file = historyFile ?: return
        val finished = _downloads.value
            .filter { it.status == DownloadStatus.COMPLETED || it.status == DownloadStatus.FAILED }
            .takeLast(MAX_SAVED_HISTORY_ITEMS)
            .map { task ->
                PersistedRommDownloadRecord(
                    romId = task.romId,
                    title = task.title,
                    fileName = task.fileName,
                    consoleSlug = task.consoleSlug,
                    downloadedBytes = task.downloadedBytes,
                    totalBytes = task.totalBytes,
                    status = task.status.name,
                    targetPath = task.targetPath,
                    errorMessage = task.errorMessage?.takeIf { it.isNotBlank() },
                    rawFileName = task.rawFileName,
                    coverUrl = task.coverUrl?.takeIf { it.isNotBlank() },
                    platformId = task.platformId,
                    platformSlug = task.platformSlug
                )
            }
        runCatching {
            file.parentFile?.mkdirs()
            file.writeText(historyListAdapter.toJson(finished))
        }
    }

    private fun normalizeBaseUrl(rawUrl: String): String = normalizeServerUrl(rawUrl)

    private fun formatAuthHeader(tokenOrHeader: String): String {
        val trimmed = tokenOrHeader.trim()
        return if (trimmed.startsWith("Bearer ", ignoreCase = true) ||
            trimmed.startsWith("Basic ", ignoreCase = true)
        ) {
            trimmed
        } else {
            "Bearer $trimmed"
        }
    }

    private fun parseArrayPayload(rawJson: String): JSONArray {
        val trimmed = rawJson.trim()
        if (trimmed.startsWith("[")) {
            return JSONArray(trimmed)
        }
        val obj = JSONObject(trimmed)
        return obj.optJSONArray("items")
            ?: obj.optJSONArray("results")
            ?: obj.optJSONArray("data")
            ?: JSONArray()
    }

    companion object {
        const val MIN_FREE_SPACE_HEADROOM_BYTES = 32L * 1024L * 1024L
        private const val MAX_SAVED_HISTORY_ITEMS = 50
        private val historyMoshi: Moshi = Moshi.Builder().build()
        private val historyListAdapter = historyMoshi.adapter<List<PersistedRommDownloadRecord>>(
            Types.newParameterizedType(List::class.java, PersistedRommDownloadRecord::class.java)
        )
        private val ipv4Regex = Regex("""^\d{1,3}(\.\d{1,3}){3}$""")

        /**
         * Auto-trims trailing slashes (and accidental `/api` suffixes) and prepends `http://` for
         * `localhost`, LAN IPv4 addresses, `.local` / `.lan` mDNS hosts, or bare single-label/port
         * hostnames, and `https://` for public/custom multi-label domain names.
         */
        fun normalizeServerUrl(rawUrl: String): String {
            var cleaned = rawUrl.trim().trimEnd('/')
            if (cleaned.isBlank()) return ""

            if (cleaned.endsWith("/api", ignoreCase = true)) {
                cleaned = cleaned.dropLast(4).trimEnd('/')
            }
            if (cleaned.isBlank()) return ""

            val lower = cleaned.lowercase()
            if (lower.startsWith("http://")) {
                return "http://" + cleaned.substring(7).trimEnd('/')
            }
            if (lower.startsWith("https://")) {
                return "https://" + cleaned.substring(8).trimEnd('/')
            }

            val authority = cleaned.substringBefore('/').substringAfterLast('@')
            val hostOnly = if (authority.startsWith("[")) {
                authority.substringBefore(']') + "]"
            } else {
                authority.substringBefore(':')
            }.lowercase()

            val isLocalOrIp = hostOnly == "localhost" ||
                hostOnly.startsWith("[") ||
                ipv4Regex.matches(hostOnly) ||
                hostOnly.endsWith(".local") ||
                hostOnly.endsWith(".lan") ||
                hostOnly.endsWith(".home") ||
                hostOnly.endsWith(".internal") ||
                !hostOnly.contains('.')

            val scheme = if (isLocalOrIp) "http://" else "https://"
            return "$scheme$cleaned"
        }
    }
}
