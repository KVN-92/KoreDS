package com.example.data.remote

import android.net.Uri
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
import okhttp3.Credentials
import okhttp3.FormBody
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.TimeUnit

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
    val coverUrl: String?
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
    val errorMessage: String? = null
) {
    val progressFraction: Float
        get() = if (totalBytes > 0L) {
            (downloadedBytes.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f)
        } else {
            0f
        }
}

class RommClient(
    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .build()
) {
    // Lifecycle-independent background scope so AYN Thor lid closure never aborts ROM downloads
    private val downloadScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val downloadSemaphore = Semaphore(2)

    private val _downloads = MutableStateFlow<List<RommDownloadTask>>(emptyList())
    val downloads: StateFlow<List<RommDownloadTask>> = _downloads.asStateFlow()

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
                        val id = obj.optInt("id", -1)
                        if (id < 0) continue
                        val fileName = obj.optString("fs_name")
                            .ifBlank { obj.optString("file_name") }
                            .ifBlank { "${obj.optString("name", "rom_$id")}.zip" }
                        val title = obj.optString("name").ifBlank { fileName.substringBeforeLast('.') }
                        val size = obj.optLong("fs_size_bytes", obj.optLong("file_size_bytes", 0L))
                        val rawCover = obj.optString("url_cover").ifBlank { obj.optString("path_cover_l") }
                        val coverUrl = when {
                            rawCover.startsWith("http://") || rawCover.startsWith("https://") -> rawCover
                            rawCover.startsWith("/") -> "$baseUrl$rawCover"
                            else -> null
                        }

                        add(
                            RommRomItem(
                                id = id,
                                platformId = platform.id,
                                platformSlug = platform.slug,
                                mappedLocalSlug = platform.mappedLocalSlug,
                                name = title,
                                fileName = fileName,
                                fileSizeBytes = size,
                                coverUrl = coverUrl
                            )
                        )
                    }
                }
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
        val existing = _downloads.value.firstOrNull { it.romId == rom.id && it.status == DownloadStatus.DOWNLOADING }
        if (existing != null) return

        val consoleDir = File(rootRomsPath, rom.mappedLocalSlug)
        val targetFile = File(consoleDir, rom.fileName)

        val initialTask = RommDownloadTask(
            romId = rom.id,
            title = rom.name,
            fileName = rom.fileName,
            consoleSlug = rom.mappedLocalSlug,
            totalBytes = rom.fileSizeBytes,
            status = DownloadStatus.QUEUED,
            targetPath = targetFile.absolutePath
        )

        _downloads.update { list ->
            list.filterNot { it.romId == rom.id } + initialTask
        }

        downloadScope.launch {
            downloadSemaphore.withPermit {
                updateTask(rom.id) { it.copy(status = DownloadStatus.DOWNLOADING, errorMessage = null) }
                runCatching {
                    if (!consoleDir.exists() && !consoleDir.mkdirs()) {
                        error("Cannot write to ${consoleDir.absolutePath}. Grant storage access in Settings.")
                    }
                    val baseUrl = normalizeBaseUrl(rawBaseUrl)
                    val encodedFile = Uri.encode(rom.fileName)
                    val downloadUrl = "$baseUrl/api/roms/${rom.id}/content/$encodedFile"

                    val req = Request.Builder()
                        .url(downloadUrl)
                        .header("Authorization", formatAuthHeader(authToken))
                        .get()
                        .build()

                    val tempFile = File(consoleDir, "${rom.fileName}.part")
                    httpClient.newCall(req).execute().use { resp ->
                        if (!resp.isSuccessful) {
                            error("HTTP ${resp.code} while downloading ${rom.fileName}")
                        }
                        val body = resp.body ?: error("Empty response stream")
                        val contentLen = body.contentLength().takeIf { it > 0L } ?: rom.fileSizeBytes

                        body.byteStream().use { input ->
                            FileOutputStream(tempFile).use { output ->
                                val buffer = ByteArray(64 * 1024)
                                var bytesRead: Int
                                var accumulated = 0L
                                var lastUiEmit = 0L

                                while (input.read(buffer).also { bytesRead = it } != -1) {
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

                    updateTask(rom.id) { it.copy(status = DownloadStatus.COMPLETED) }
                    onDownloadCompleted(targetFile, rom)
                }.onFailure { err ->
                    updateTask(rom.id) {
                        it.copy(
                            status = DownloadStatus.FAILED,
                            errorMessage = err.localizedMessage ?: "Download failed"
                        )
                    }
                }
            }
        }
    }

    private fun updateTask(romId: Int, transform: (RommDownloadTask) -> RommDownloadTask) {
        _downloads.update { list ->
            list.map { if (it.romId == romId) transform(it) else it }
        }
    }

    private fun normalizeBaseUrl(rawUrl: String): String {
        val trimmed = rawUrl.trim().trimEnd('/')
        return if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) {
            trimmed
        } else {
            "http://$trimmed"
        }
    }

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
}
