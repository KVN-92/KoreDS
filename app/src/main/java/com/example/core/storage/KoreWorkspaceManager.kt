package com.example.core.storage

import android.content.Context
import androidx.compose.runtime.Immutable
import androidx.core.net.toUri
import com.example.model.ConsoleCatalog
import com.example.util.TitleNormalizer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream

@Immutable
data class WorkspaceStatusSnapshot(
    val workspaceRootExists: Boolean = false,
    val romsDirReady: Boolean = false,
    val mediaDirReady: Boolean = false,
    val coversDirReady: Boolean = false,
    val updatesDirReady: Boolean = false,
    val esdeRomFoldersCount: Int = 0,
    val esdeMediaFoldersCount: Int = 0,
    val totalSupportedSystems: Int = ConsoleCatalog.supportedRomSystems.size
) {
    val isFullyInitialized: Boolean
        get() = workspaceRootExists &&
            romsDirReady &&
            mediaDirReady &&
            coversDirReady &&
            updatesDirReady &&
            esdeRomFoldersCount >= totalSupportedSystems &&
            esdeMediaFoldersCount >= totalSupportedSystems
}

data class WorkspaceCreationReport(
    val foldersCreated: Int,
    val romFoldersCreated: Int,
    val mediaFoldersCreated: Int,
    val rootPath: String,
    val romsPath: String,
    val mediaPath: String
)

/**
 * Manages the unified, visible, ES-DE-standard KoreDS Root Workspace:
 *
 *   <KoreDS Root>/
 *   ├── ROMs/<esde-system>/
 *   ├── downloaded_media/ (.nomedia)
 *   │   └── <esde-system>/
 *   │       ├── covers/<romBaseName>.png
 *   │       ├── titlescreens/<romBaseName>.png
 *   │       ├── screenshots/  miximages/  marquees/  fanart/  3dboxes/  backcovers/  physicalmedia/  videos/
 *   ├── console_covers/ (.nomedia)
 *   └── updates/ (.nomedia)
 *
 * Supports independent overrides for existing ROMs or ES-DE downloaded_media folders on internal
 * storage or microSD cards while ensuring deleting <KoreDS Root> leaves no hidden files behind.
 */
object KoreWorkspaceManager {

    const val DEFAULT_ROOT_FOLDER_NAME = "KoreDS"
    const val ROMS_DIR_NAME = "ROMs"
    const val MEDIA_DIR_NAME = "downloaded_media"
    const val COVERS_DIR_NAME = "console_covers"
    const val UPDATES_DIR_NAME = "updates"

    /** Full standard ES-DE downloaded_media subfolder tree per system. */
    val ESDE_MEDIA_SUBFOLDERS: List<String> = listOf(
        "covers",
        "titlescreens",
        "screenshots",
        "marquees",
        "miximages",
        "fanart",
        "3dboxes",
        "backcovers",
        "physicalmedia",
        "videos"
    )

    private val SUPPORTED_IMAGE_EXTENSIONS = listOf("png", "jpg", "jpeg", "webp")

    fun defaultRomsDirForRoot(workspaceRootPath: String): File =
        File(workspaceRootPath.trim(), ROMS_DIR_NAME)

    fun defaultMediaDirForRoot(workspaceRootPath: String): File =
        File(workspaceRootPath.trim(), MEDIA_DIR_NAME)

    fun consoleCoversDirForRoot(workspaceRootPath: String): File =
        File(workspaceRootPath.trim(), COVERS_DIR_NAME)

    fun updatesDirForRoot(workspaceRootPath: String): File =
        File(workspaceRootPath.trim(), UPDATES_DIR_NAME)

    fun formatStorageVolumeLabel(path: String): String {
        val clean = path.trim()
        return when {
            clean.startsWith("/storage/emulated") || clean.startsWith("/sdcard") -> "Internal Storage"
            clean.startsWith("/storage/") -> "SD Card"
            else -> "Device Storage"
        }
    }

    fun formatFriendlyFolder(path: String, fallbackName: String = DEFAULT_ROOT_FOLDER_NAME): Pair<String, String> {
        val clean = path.trim()
        if (clean.isEmpty()) return fallbackName to "Not Selected"
        val volume = formatStorageVolumeLabel(clean)
        val trimmed = clean.trimEnd('/', '\\')
        val rawName = File(trimmed).name
        val name = when {
            rawName.isBlank() -> fallbackName
            clean.startsWith("/storage/") && rawName == trimmed.removePrefix("/storage/").substringBefore('/') -> fallbackName
            else -> rawName
        }
        return name to volume
    }

    fun formatFriendlyFolderBadge(path: String, fallbackName: String = DEFAULT_ROOT_FOLDER_NAME): String {
        val clean = path.trim()
        if (clean.isEmpty()) return "Not Selected"
        val (name, volume) = formatFriendlyFolder(clean, fallbackName)
        return "$name · $volume"
    }

    /**
     * Resolves the target ROM directory for a console inside [romsRootPath], preferring the exact
     * ES-DE folder name (e.g., `n3ds`, `dreamcast`, `megadrive`) while respecting an existing
     * legacy folder (`3ds`, `dc`, `md`) if one is already present.
     */
    fun resolveRomConsoleDir(romsRootPath: String, consoleSlug: String): File {
        val esdeName = ConsoleCatalog.esdeFolderNameFor(consoleSlug)
        val esdeDir = File(romsRootPath, esdeName)
        if (esdeDir.exists() || esdeName == consoleSlug) {
            return esdeDir
        }
        val legacyDir = File(romsRootPath, consoleSlug)
        return if (legacyDir.exists() && legacyDir.isDirectory) legacyDir else esdeDir
    }

    /**
     * Creates the complete KoreDS Root Workspace plus all missing ES-DE ROM and full ES-DE media
     * folders in the active ROMs and Media directories. Non-destructive and idempotent.
     */
    suspend fun createFullWorkspace(
        workspaceRootPath: String,
        effectiveRomsPath: String,
        effectiveMediaPath: String
    ): Result<WorkspaceCreationReport> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanRoot = workspaceRootPath.trim()
            require(cleanRoot.isNotBlank()) { "KoreDS root path cannot be empty." }

            var extraCreated = 0
            val rootDir = File(cleanRoot)
            if (ensureDir(rootDir)) extraCreated++

            val defaultRoms = defaultRomsDirForRoot(cleanRoot)
            val defaultMedia = defaultMediaDirForRoot(cleanRoot)
            val coversDir = consoleCoversDirForRoot(cleanRoot)
            val updatesDir = updatesDirForRoot(cleanRoot)

            if (ensureDir(defaultRoms)) extraCreated++
            if (ensureDir(defaultMedia)) extraCreated++
            if (ensureDir(coversDir)) extraCreated++
            if (ensureDir(updatesDir)) extraCreated++

            ensureNoMediaFile(defaultMedia)
            ensureNoMediaFile(coversDir)
            ensureNoMediaFile(updatesDir)

            val romFoldersCreated = createEsdeRomFoldersInternal(effectiveRomsPath)
            val mediaFoldersCreated = createEsdeMediaFoldersInternal(effectiveMediaPath)

            WorkspaceCreationReport(
                foldersCreated = extraCreated + romFoldersCreated + mediaFoldersCreated,
                romFoldersCreated = romFoldersCreated,
                mediaFoldersCreated = mediaFoldersCreated,
                rootPath = cleanRoot,
                romsPath = effectiveRomsPath.trim(),
                mediaPath = effectiveMediaPath.trim()
            )
        }
    }

    /**
     * Creates all missing ES-DE lowercase system folders inside [romsRootPath].
     */
    suspend fun createEsdeRomFolders(romsRootPath: String): Result<Int> = withContext(Dispatchers.IO) {
        runCatching { createEsdeRomFoldersInternal(romsRootPath) }
    }

    /**
     * Creates all missing ES-DE system folders and all 10 standard ES-DE media subfolders
     * (`covers`, `titlescreens`, `screenshots`, `marquees`, `miximages`, `fanart`, `3dboxes`,
     * `backcovers`, `physicalmedia`, `videos`) plus `.nomedia` inside [mediaRootPath].
     */
    suspend fun createEsdeMediaFolders(mediaRootPath: String): Result<Int> = withContext(Dispatchers.IO) {
        runCatching { createEsdeMediaFoldersInternal(mediaRootPath) }
    }

    private fun createEsdeRomFoldersInternal(romsRootPath: String): Int {
        val cleanPath = romsRootPath.trim()
        require(cleanPath.isNotBlank()) { "ROMs folder path cannot be empty." }
        var created = 0
        val romsDir = File(cleanPath)
        if (ensureDir(romsDir)) created++

        ConsoleCatalog.supportedRomSystems.forEach { system ->
            val sysDir = File(romsDir, system.esdeFolderName)
            if (ensureDir(sysDir)) created++
        }
        return created
    }

    private fun createEsdeMediaFoldersInternal(mediaRootPath: String): Int {
        val cleanPath = mediaRootPath.trim()
        require(cleanPath.isNotBlank()) { "Scraped media folder path cannot be empty." }
        var created = 0
        val mediaDir = File(cleanPath)
        if (ensureDir(mediaDir)) created++
        ensureNoMediaFile(mediaDir)

        ConsoleCatalog.supportedRomSystems.forEach { system ->
            val sysDir = File(mediaDir, system.esdeFolderName)
            if (ensureDir(sysDir)) created++
            ESDE_MEDIA_SUBFOLDERS.forEach { sub ->
                val subDir = File(sysDir, sub)
                if (ensureDir(subDir)) created++
            }
        }
        return created
    }

    /**
     * Audits the current workspace root and active ROMs/Media paths so Settings displays accurate
     * live readiness chips.
     */
    fun inspectStatus(
        workspaceRootPath: String,
        effectiveRomsPath: String,
        effectiveMediaPath: String
    ): WorkspaceStatusSnapshot {
        val rootDir = File(workspaceRootPath)
        val romsDir = File(effectiveRomsPath)
        val mediaDir = File(effectiveMediaPath)
        val coversDir = consoleCoversDirForRoot(workspaceRootPath)
        val updatesDir = updatesDirForRoot(workspaceRootPath)

        val systems = ConsoleCatalog.supportedRomSystems
        val romCount = if (romsDir.exists() && romsDir.isDirectory) {
            systems.count { sys ->
                File(romsDir, sys.esdeFolderName).isDirectory || File(romsDir, sys.slug).isDirectory
            }
        } else {
            0
        }
        val mediaCount = if (mediaDir.exists() && mediaDir.isDirectory) {
            systems.count { sys ->
                val sysDir = File(mediaDir, sys.esdeFolderName)
                File(sysDir, "covers").isDirectory && File(sysDir, "titlescreens").isDirectory
            }
        } else {
            0
        }

        return WorkspaceStatusSnapshot(
            workspaceRootExists = rootDir.exists() && rootDir.isDirectory,
            romsDirReady = romsDir.exists() && romsDir.isDirectory,
            mediaDirReady = mediaDir.exists() && mediaDir.isDirectory,
            coversDirReady = coversDir.exists() && coversDir.isDirectory,
            updatesDirReady = updatesDir.exists() && updatesDir.isDirectory,
            esdeRomFoldersCount = romCount,
            esdeMediaFoldersCount = mediaCount,
            totalSupportedSystems = systems.size
        )
    }

    /**
     * Computes ES-DE's exact ROM base name (filename without extension, safe for single-segment file).
     */
    fun romBaseName(romFileName: String): String {
        val lastSegment = romFileName
            .substringAfterLast('/')
            .substringAfterLast('\\')
            .replace("\u0000", "")
            .trim()
        val base = lastSegment.substringBeforeLast('.', lastSegment)
            .replace('/', '_')
            .replace('\\', '_')
            .trim('.')
            .trim()
        return if (base.isBlank() || base == "." || base == "..") "game" else base
    }

    /**
     * Looks up local ES-DE box art for a ROM:
     * checks `covers/` first, then falls back to `miximages/` (supporting both ES-DE system name
     * and legacy slug folder if present).
     */
    fun resolveExistingEsdeBoxart(
        mediaRootPath: String,
        consoleSlug: String,
        romFileName: String
    ): String? {
        if (mediaRootPath.isBlank()) return null
        val baseName = romBaseName(romFileName)
        return findFirstExistingMedia(
            mediaRootPath = mediaRootPath,
            consoleSlug = consoleSlug,
            baseName = baseName,
            subfolderPriority = listOf("covers", "miximages")
        )
    }

    /**
     * Looks up local ES-DE title screen for a ROM:
     * checks `titlescreens/` first, then falls back to `screenshots/`.
     */
    fun resolveExistingEsdeTitleScreen(
        mediaRootPath: String,
        consoleSlug: String,
        romFileName: String
    ): String? {
        if (mediaRootPath.isBlank()) return null
        val baseName = romBaseName(romFileName)
        return findFirstExistingMedia(
            mediaRootPath = mediaRootPath,
            consoleSlug = consoleSlug,
            baseName = baseName,
            subfolderPriority = listOf("titlescreens", "screenshots")
        )
    }

    /**
     * Pre-indexed per-console ES-DE media lookup maps built with a single directory listing per
     * subfolder (eliminating O(N * 20+) per-ROM `File.exists()` microSD stat calls during scans).
     */
    class EsdeConsoleMediaIndex(
        private val boxartByStemLower: Map<String, String>,
        private val titleScreenByStemLower: Map<String, String>
    ) {
        fun findBoxart(romFileName: String): String? =
            boxartByStemLower[romBaseName(romFileName).lowercase()]

        fun findTitleScreen(romFileName: String): String? =
            titleScreenByStemLower[romBaseName(romFileName).lowercase()]
    }

    fun buildConsoleMediaIndex(
        mediaRootPath: String,
        consoleSlug: String
    ): EsdeConsoleMediaIndex {
        if (mediaRootPath.isBlank()) {
            return EsdeConsoleMediaIndex(emptyMap(), emptyMap())
        }
        val mediaRoot = File(mediaRootPath)
        if (!mediaRoot.exists() || !mediaRoot.isDirectory) {
            return EsdeConsoleMediaIndex(emptyMap(), emptyMap())
        }
        val esdeName = ConsoleCatalog.esdeFolderNameFor(consoleSlug)
        val systemFolderCandidates = listOf(esdeName, consoleSlug).distinct()

        fun scanSubfolders(prioritySubfolders: List<String>): Map<String, String> {
            val map = HashMap<String, String>()
            // Iterate lowest-priority to highest-priority or putIfAbsent in high->low priority order
            for (sysFolder in systemFolderCandidates) {
                val sysDir = File(mediaRoot, sysFolder)
                if (!sysDir.exists() || !sysDir.isDirectory) continue
                for (sub in prioritySubfolders) {
                    val subDir = File(sysDir, sub)
                    if (!subDir.exists() || !subDir.isDirectory) continue
                    val files = subDir.listFiles() ?: continue
                    for (f in files) {
                        if (!f.isFile || f.length() <= 0L) continue
                        val ext = f.extension.lowercase()
                        if (ext !in SUPPORTED_IMAGE_EXTENSIONS) continue
                        val stemLower = f.nameWithoutExtension.trim().lowercase()
                        if (stemLower.isNotEmpty() && !map.containsKey(stemLower)) {
                            map[stemLower] = f.absolutePath
                        }
                    }
                }
            }
            return map
        }

        return EsdeConsoleMediaIndex(
            boxartByStemLower = scanSubfolders(listOf("covers", "miximages")),
            titleScreenByStemLower = scanSubfolders(listOf("titlescreens", "screenshots"))
        )
    }

    /**
     * Detects mounted removable storage volumes (e.g., microSD cards at `/storage/XXXX-XXXX`)
     * so Settings can offer one-tap secondary ROMs path chips without manual path typing.
     */
    fun detectRemovableStorageRoots(): List<String> {
        val storageRoot = File("/storage")
        val children = runCatching { storageRoot.listFiles() }.getOrNull() ?: return emptyList()
        return children
            .filter { dir ->
                dir.isDirectory &&
                    dir.name != "emulated" &&
                    dir.name != "self" &&
                    !dir.name.startsWith(".") &&
                    runCatching { dir.canRead() }.getOrDefault(false)
            }
            .map { it.absolutePath }
            .sorted()
    }

    /**
     * Copies a user-picked custom cover for a specific game into ES-DE's standard
     * `<mediaRootPath>/<esde-system>/covers/<romBaseName>.<ext>` path so it stays portable.
     */
    suspend fun persistGameCustomCover(
        context: Context,
        sourceUriString: String?,
        mediaRootPath: String,
        consoleSlug: String,
        romFileName: String
    ): String? = withContext(Dispatchers.IO) {
        if (sourceUriString.isNullOrBlank()) return@withContext null
        val parsed = runCatching { sourceUriString.toUri() }.getOrNull() ?: return@withContext sourceUriString
        if (parsed.scheme == "file" || sourceUriString.startsWith("/")) {
            return@withContext sourceUriString
        }
        if (mediaRootPath.isBlank()) return@withContext sourceUriString

        runCatching {
            val esdeName = ConsoleCatalog.esdeFolderNameFor(consoleSlug)
            val baseName = romBaseName(romFileName)
            val mediaRoot = File(mediaRootPath)
            val targetDir = File(File(mediaRoot, esdeName), "covers")
            if (!targetDir.exists() && !targetDir.mkdirs()) return@runCatching sourceUriString
            ensureNoMediaFile(mediaRoot)
            val mime = context.contentResolver.getType(parsed)?.lowercase().orEmpty()
            val ext = when {
                mime.contains("png") -> "png"
                mime.contains("webp") -> "webp"
                else -> "jpg"
            }
            val destFile = File(targetDir, "$baseName.$ext")
            val canonicalPrefix = targetDir.canonicalFile.path.trimEnd(File.separatorChar) + File.separator
            if (!destFile.canonicalFile.path.startsWith(canonicalPrefix)) {
                return@runCatching sourceUriString
            }
            context.contentResolver.openInputStream(parsed)?.use { input ->
                FileOutputStream(destFile).use { output -> input.copyTo(output) }
            } ?: return@runCatching sourceUriString
            if (destFile.exists() && destFile.length() > 0L) destFile.absolutePath else sourceUriString
        }.getOrDefault(sourceUriString)
    }

    private fun findFirstExistingMedia(
        mediaRootPath: String,
        consoleSlug: String,
        baseName: String,
        subfolderPriority: List<String>
    ): String? {
        val mediaRoot = File(mediaRootPath)
        if (!mediaRoot.exists() || !mediaRoot.isDirectory) return null

        val esdeName = ConsoleCatalog.esdeFolderNameFor(consoleSlug)
        val systemFolderCandidates = listOf(esdeName, consoleSlug).distinct()

        for (sysFolder in systemFolderCandidates) {
            val sysDir = File(mediaRoot, sysFolder)
            if (!sysDir.exists() || !sysDir.isDirectory) continue
            for (sub in subfolderPriority) {
                val subDir = File(sysDir, sub)
                if (!subDir.exists() || !subDir.isDirectory) continue
                for (ext in SUPPORTED_IMAGE_EXTENSIONS) {
                    val candidate = File(subDir, "$baseName.$ext")
                    if (candidate.exists() && candidate.isFile && candidate.length() > 0L) {
                        return candidate.absolutePath
                    }
                }
            }
        }
        return null
    }

    /**
     * Inspects leading bytes to verify a downloaded payload is a real image (rejecting HTML 404s,
     * error JSON, or Git symlink text stubs).
     */
    fun detectImageExtensionFromMagicBytes(bytes: ByteArray, length: Int = bytes.size): String? {
        if (length >= 8 &&
            (bytes[0].toInt() and 0xFF) == 0x89 &&
            (bytes[1].toInt() and 0xFF) == 0x50 &&
            (bytes[2].toInt() and 0xFF) == 0x4E &&
            (bytes[3].toInt() and 0xFF) == 0x47 &&
            (bytes[4].toInt() and 0xFF) == 0x0D &&
            (bytes[5].toInt() and 0xFF) == 0x0A &&
            (bytes[6].toInt() and 0xFF) == 0x1A &&
            (bytes[7].toInt() and 0xFF) == 0x0A
        ) {
            return "png"
        }
        if (length >= 3 &&
            (bytes[0].toInt() and 0xFF) == 0xFF &&
            (bytes[1].toInt() and 0xFF) == 0xD8 &&
            (bytes[2].toInt() and 0xFF) == 0xFF
        ) {
            return "jpg"
        }
        if (length >= 12 &&
            bytes[0] == 'R'.code.toByte() &&
            bytes[1] == 'I'.code.toByte() &&
            bytes[2] == 'F'.code.toByte() &&
            bytes[3] == 'F'.code.toByte() &&
            bytes[8] == 'W'.code.toByte() &&
            bytes[9] == 'E'.code.toByte() &&
            bytes[10] == 'B'.code.toByte() &&
            bytes[11] == 'P'.code.toByte()
        ) {
            return "webp"
        }
        if (length >= 6 &&
            bytes[0] == 'G'.code.toByte() &&
            bytes[1] == 'I'.code.toByte() &&
            bytes[2] == 'F'.code.toByte() &&
            bytes[3] == '8'.code.toByte() &&
            (bytes[4] == '7'.code.toByte() || bytes[4] == '9'.code.toByte()) &&
            bytes[5] == 'a'.code.toByte()
        ) {
            return "gif"
        }
        return null
    }

    /**
     * Resolves a relative image symlink body served as `text/plain` by `raw.githubusercontent.com`
     * (common in `libretro-thumbnails` repos for No-Intro revision aliases) while preventing path
     * traversal outside `<owner>/<repo>/<ref>/`.
     */
    fun resolveGitHubRawSymlinkTarget(
        currentUrl: String,
        payload: ByteArray,
        length: Int = payload.size
    ): String? {
        val rawPrefix = "https://raw.githubusercontent.com/"
        if (!currentUrl.startsWith(rawPrefix, ignoreCase = true)) return null
        if (length !in 5..512) return null

        val targetText = String(payload, 0, length, Charsets.UTF_8).trim()
        if (targetText.isEmpty() || targetText.contains('\n') || targetText.contains('\r')) return null
        if (targetText.startsWith("<") || targetText.startsWith("{") || targetText.startsWith("/")) return null
        val lowerTarget = targetText.lowercase()
        val isImageExt = lowerTarget.endsWith(".png") ||
            lowerTarget.endsWith(".jpg") ||
            lowerTarget.endsWith(".jpeg") ||
            lowerTarget.endsWith(".webp")
        if (!isImageExt) return null

        val pathPart = currentUrl.substring(rawPrefix.length).substringBefore('?').substringBefore('#')
        val segments = pathPart.split('/').filter { it.isNotEmpty() }
        if (segments.size < 4) return null

        val owner = segments[0]
        val repo = segments[1]
        val ref = segments[2]
        val dirStack = ArrayDeque<String>()
        for (i in 3 until segments.lastIndex) {
            val decoded = runCatching {
                java.net.URLDecoder.decode(segments[i].replace("+", "%2B"), "UTF-8")
            }.getOrDefault(segments[i])
            dirStack.addLast(decoded)
        }

        val relParts = targetText.split('/')
        for (part in relParts) {
            when {
                part.isEmpty() || part == "." -> continue
                part == ".." -> {
                    if (dirStack.isEmpty()) return null
                    dirStack.removeLast()
                }
                else -> dirStack.addLast(part)
            }
        }
        if (dirStack.isEmpty()) return null

        val encodedPath = dirStack.joinToString("/") { TitleNormalizer.encodeUrlPathSegment(it) }
        val resolved = "$rawPrefix$owner/$repo/$ref/$encodedPath"
        return if (resolved == currentUrl) null else resolved
    }

    /**
     * Downloads a remote artwork URL (Libretro, GitHub Raw, Switch CDN, or RomM) directly into
     * the exact ES-DE media path:
     * `<mediaRootPath>/<esde-system>/<mediaSubfolder>/<romBaseName>.<ext>`
     * Validates image magic bytes and resolves GitHub raw symlink hops before writing to disk.
     * Returns the saved local absolute file path on success, or null if unavailable or invalid.
     */
    suspend fun downloadArtworkToEsdeMedia(
        httpClient: OkHttpClient,
        imageUrl: String,
        mediaRootPath: String,
        consoleSlug: String,
        romFileName: String,
        mediaSubfolder: String,
        overwrite: Boolean = false
    ): String? = withContext(Dispatchers.IO) {
        if (mediaRootPath.isBlank() || imageUrl.isBlank()) return@withContext null
        runCatching {
            val esdeName = ConsoleCatalog.esdeFolderNameFor(consoleSlug)
            val baseName = romBaseName(romFileName)
            val mediaRoot = File(mediaRootPath)
            val targetDir = File(File(mediaRoot, esdeName), mediaSubfolder)
            if (!targetDir.exists() && !targetDir.mkdirs()) return@runCatching null
            ensureNoMediaFile(mediaRoot)

            val canonicalPrefix = targetDir.canonicalFile.path.trimEnd(File.separatorChar) + File.separator
            if (!overwrite) {
                for (existingExt in SUPPORTED_IMAGE_EXTENSIONS) {
                    val existingFile = File(targetDir, "$baseName.$existingExt")
                    if (existingFile.canonicalFile.path.startsWith(canonicalPrefix) &&
                        existingFile.exists() &&
                        existingFile.isFile &&
                        existingFile.length() > 0L
                    ) {
                        return@runCatching existingFile.absolutePath
                    }
                }
            }

            var activeUrl = imageUrl
            repeat(3) {
                val request = Request.Builder()
                    .url(activeUrl)
                    .header("User-Agent", "KoreDS-Android/1.0")
                    .get()
                    .build()

                val nextHopUrl: String? = httpClient.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) return@runCatching null
                    val body = response.body ?: return@runCatching null
                    body.byteStream().use { input ->
                        val headerBuf = ByteArray(512)
                        var headerLen = 0
                        while (headerLen < headerBuf.size) {
                            val n = input.read(headerBuf, headerLen, headerBuf.size - headerLen)
                            if (n <= 0) break
                            headerLen += n
                        }
                        if (headerLen <= 0) return@runCatching null

                        val detectedExt = detectImageExtensionFromMagicBytes(headerBuf, headerLen)
                        if (detectedExt == null) {
                            val extraOut = ByteArrayOutputStream(1024)
                            extraOut.write(headerBuf, 0, headerLen)
                            val scratch = ByteArray(256)
                            while (extraOut.size() < 1024) {
                                val n = input.read(scratch, 0, minOf(scratch.size, 1024 - extraOut.size()))
                                if (n <= 0) break
                                extraOut.write(scratch, 0, n)
                            }
                            val allBytes = extraOut.toByteArray()
                            val symlinkTarget = resolveGitHubRawSymlinkTarget(activeUrl, allBytes, allBytes.size)
                            return@use symlinkTarget ?: return@runCatching null
                        }

                        val targetFile = File(targetDir, "$baseName.$detectedExt")
                        val tempFile = File(targetDir, "$baseName.$detectedExt.part")
                        if (!targetFile.canonicalFile.path.startsWith(canonicalPrefix) ||
                            !tempFile.canonicalFile.path.startsWith(canonicalPrefix)
                        ) {
                            return@runCatching null
                        }

                        try {
                            FileOutputStream(tempFile).use { output ->
                                output.write(headerBuf, 0, headerLen)
                                input.copyTo(output)
                            }
                        } catch (e: Exception) {
                            runCatching { tempFile.delete() }
                            throw e
                        }

                        if (tempFile.length() <= 0L) {
                            tempFile.delete()
                            return@runCatching null
                        }

                        if (overwrite) {
                            SUPPORTED_IMAGE_EXTENSIONS.forEach { siblingExt ->
                                if (siblingExt != detectedExt) {
                                    runCatching { File(targetDir, "$baseName.$siblingExt").delete() }
                                }
                            }
                        }
                        if (targetFile.exists()) targetFile.delete()
                        if (!tempFile.renameTo(targetFile)) {
                            tempFile.copyTo(targetFile, overwrite = true)
                            tempFile.delete()
                        }
                        return@runCatching targetFile.absolutePath
                    }
                }

                if (nextHopUrl == null) return@runCatching null
                activeUrl = nextHopUrl
            }
            null
        }.getOrNull()
    }

    /**
     * Copies a user-picked custom console cover image from Android's Photo Picker into
     * `<workspaceRootPath>/console_covers/<esde-system>.jpg` so it persists offline and moves
     * cleanly with the KoreDS root folder. Falls back to [sourceUriString] if storage isn't writable.
     */
    suspend fun persistConsoleCover(
        context: Context,
        sourceUriString: String?,
        workspaceRootPath: String,
        consoleSlug: String
    ): String? = withContext(Dispatchers.IO) {
        val esdeName = ConsoleCatalog.esdeFolderNameFor(consoleSlug)
        val coversDir = consoleCoversDirForRoot(workspaceRootPath)
        if (sourceUriString.isNullOrBlank()) {
            SUPPORTED_IMAGE_EXTENSIONS.forEach { ext ->
                runCatching { File(coversDir, "$esdeName.$ext").delete() }
            }
            return@withContext null
        }

        val parsed = runCatching { sourceUriString.toUri() }.getOrNull() ?: return@withContext sourceUriString
        if (parsed.scheme == "file" || sourceUriString.startsWith("/")) {
            return@withContext sourceUriString
        }

        runCatching {
            if (!coversDir.exists() && !coversDir.mkdirs()) return@runCatching sourceUriString
            ensureNoMediaFile(coversDir)
            val mime = context.contentResolver.getType(parsed)?.lowercase().orEmpty()
            val ext = when {
                mime.contains("png") -> "png"
                mime.contains("webp") -> "webp"
                else -> "jpg"
            }
            val destFile = File(coversDir, "$esdeName.$ext")
            context.contentResolver.openInputStream(parsed)?.use { input ->
                FileOutputStream(destFile).use { output ->
                    input.copyTo(output)
                }
            } ?: return@runCatching sourceUriString

            if (destFile.exists() && destFile.length() > 0L) {
                destFile.absolutePath
            } else {
                sourceUriString
            }
        }.getOrDefault(sourceUriString)
    }

    /**
     * Resolves the visible `<workspaceRootPath>/updates` directory for GitHub APK updates when
     * writable, falling back gracefully to [fallbackCacheDir]/updates if external storage access
     * has not been granted yet.
     */
    fun resolveUpdatesDirectory(workspaceRootPath: String, fallbackCacheDir: File): File {
        val workspaceUpdates = updatesDirForRoot(workspaceRootPath)
        val usable = runCatching {
            if (!workspaceUpdates.exists()) workspaceUpdates.mkdirs()
            workspaceUpdates.exists() && workspaceUpdates.isDirectory && workspaceUpdates.canWrite()
        }.getOrDefault(false)
        if (usable) {
            ensureNoMediaFile(workspaceUpdates)
            return workspaceUpdates
        }
        return File(fallbackCacheDir, UPDATES_DIR_NAME).apply { mkdirs() }
    }

    private fun ensureDir(dir: File): Boolean {
        if (dir.exists()) return false
        return dir.mkdirs()
    }

    private fun ensureNoMediaFile(dir: File) {
        runCatching {
            if (dir.exists() && dir.isDirectory) {
                val noMedia = File(dir, ".nomedia")
                if (!noMedia.exists()) {
                    noMedia.createNewFile()
                }
            }
        }
    }
}
