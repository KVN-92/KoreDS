package com.example.data.remote

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import androidx.core.content.pm.PackageInfoCompat
import androidx.core.net.toUri
import java.security.MessageDigest
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.TimeUnit
import kotlin.coroutines.coroutineContext

data class GitHubReleaseInfo(
    val tagName: String,
    val name: String,
    val changelogSummary: String,
    val isPreRelease: Boolean,
    val publishedAt: String,
    val htmlUrl: String,
    val apkAssetName: String?,
    val apkAssetSizeBytes: Long,
    val apkDownloadUrl: String?,
    val apkApiAssetUrl: String? = null,
    val isPrivateRepo: Boolean
) {
    val hasDownloadableApk: Boolean
        get() = !apkDownloadUrl.isNullOrBlank() || !apkApiAssetUrl.isNullOrBlank()

    fun preferredBrowserUrl(): String {
        return if (!isPrivateRepo && !apkDownloadUrl.isNullOrBlank()) {
            apkDownloadUrl
        } else {
            htmlUrl
        }
    }
}

sealed class UpdateCheckState {
    data object Idle : UpdateCheckState()
    data object Checking : UpdateCheckState()
    data class UpToDate(val latestTag: String) : UpdateCheckState()
    data class UpdateAvailable(val release: GitHubReleaseInfo) : UpdateCheckState()
    data class Error(val message: String) : UpdateCheckState()
}

sealed class ApkUpdateDownloadState {
    data object Idle : ApkUpdateDownloadState()
    data class Downloading(
        val tagName: String,
        val fileName: String,
        val downloadedBytes: Long,
        val totalBytes: Long
    ) : ApkUpdateDownloadState() {
        val progressFraction: Float
            get() = if (totalBytes > 0L) {
                (downloadedBytes.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f)
            } else {
                0f
            }
    }

    data class ReadyToInstall(
        val tagName: String,
        val fileName: String,
        val apkFilePath: String
    ) : ApkUpdateDownloadState()

    data class Error(val message: String) : ApkUpdateDownloadState()
}

sealed class ApkInstallPreflight {
    data class Compatible(
        val archiveVersionName: String,
        val archiveVersionCode: Long
    ) : ApkInstallPreflight()

    data class SignatureMismatch(
        val message: String
    ) : ApkInstallPreflight()

    data class InvalidOrIncompatible(
        val message: String
    ) : ApkInstallPreflight()
}

class GitHubUpdateClient(
    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .build()
) {
    private val downloadClient: OkHttpClient by lazy {
        httpClient.newBuilder()
            .readTimeout(60, TimeUnit.SECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .build()
    }

    private val noRedirectClient: OkHttpClient by lazy {
        httpClient.newBuilder()
            .readTimeout(30, TimeUnit.SECONDS)
            .followRedirects(false)
            .followSslRedirects(false)
            .build()
    }

    private val repoRegex = Regex("^[A-Za-z0-9._-]+/[A-Za-z0-9._-]+$")
    private val versionCoreRegex = Regex(
        """v?(\d+)(?:\.(\d+))?(?:\.(\d+))?(?:[-.]?(?:pre|alpha|beta|rc)[.-]?(\d+))?""",
        RegexOption.IGNORE_CASE
    )

    fun normalizeRepoSlug(rawInput: String): String {
        var cleaned = rawInput.trim()
            .removePrefix("https://github.com/")
            .removePrefix("http://github.com/")
            .removePrefix("github.com/")
            .removeSuffix(".git")
            .trim('/')
        val parts = cleaned.split('/').filter { it.isNotBlank() }
        if (parts.size >= 2) {
            cleaned = "${parts[0]}/${parts[1]}"
        }
        return cleaned
    }

    fun isValidRepoSlug(repoSlug: String): Boolean = repoRegex.matches(repoSlug)

    fun isSafeGitHubUrl(url: String): Boolean {
        val parsed = url.trim().toHttpUrlOrNull() ?: return false
        if (parsed.scheme != "https") return false
        val host = parsed.host.lowercase()
        return host == "github.com" ||
            host == "api.github.com" ||
            host == "objects.githubusercontent.com" ||
            host == "release-assets.githubusercontent.com" ||
            host.endsWith(".githubusercontent.com")
    }

    /**
     * Validates HTTPS endpoints used when streaming a GitHub Release APK asset (including
     * signed redirect targets served from GitHub's cloud object storage CDNs).
     */
    fun isSafeAssetDownloadUrl(url: String): Boolean {
        if (isSafeGitHubUrl(url)) return true
        val parsed = url.trim().toHttpUrlOrNull() ?: return false
        if (parsed.scheme != "https") return false
        val host = parsed.host.lowercase()
        return host.endsWith(".amazonaws.com") || host.endsWith(".blob.core.windows.net")
    }

    fun isReleaseNewer(remoteTag: String, installedVersionName: String): Boolean {
        val normRemote = remoteTag.trim().removePrefix("v").removePrefix("V")
        val normLocal = installedVersionName.trim().removePrefix("v").removePrefix("V")
        if (normRemote.equals(normLocal, ignoreCase = true)) return false

        val r = parseVersion(normRemote)
        val l = parseVersion(normLocal)
        if (r != null && l != null) {
            if (r.major != l.major) return r.major > l.major
            if (r.minor != l.minor) return r.minor > l.minor
            if (r.patch != l.patch) return r.patch > l.patch
            if (r.preBuild != l.preBuild) return r.preBuild > l.preBuild
            return false
        }
        return normRemote.isNotBlank() && normRemote != normLocal
    }

    private data class ParsedVersion(
        val major: Int,
        val minor: Int,
        val patch: Int,
        val preBuild: Int
    )

    private fun parseVersion(raw: String): ParsedVersion? {
        val match = versionCoreRegex.find(raw) ?: return null
        val major = match.groupValues[1].toIntOrNull() ?: return null
        val minor = match.groupValues[2].toIntOrNull() ?: 0
        val patch = match.groupValues[3].toIntOrNull() ?: 0
        val preBuild = match.groupValues[4].toIntOrNull() ?: 0
        return ParsedVersion(major, minor, patch, preBuild)
    }

    suspend fun fetchLatestRelease(
        rawRepoInput: String,
        githubToken: String,
        includePreReleases: Boolean
    ): Result<GitHubReleaseInfo?> = withContext(Dispatchers.IO) {
        runCatching {
            val repo = normalizeRepoSlug(rawRepoInput)
            if (!isValidRepoSlug(repo)) {
                error("Enter a valid GitHub repository in owner/repo format.")
            }

            val endpoint = if (includePreReleases) {
                "https://api.github.com/repos/$repo/releases?per_page=15"
            } else {
                "https://api.github.com/repos/$repo/releases/latest"
            }

            val reqBuilder = Request.Builder()
                .url(endpoint)
                .header("Accept", "application/vnd.github+json")
                .header("X-GitHub-Api-Version", "2022-11-28")
                .header("User-Agent", "KoreDS-Android")

            val trimmedToken = githubToken.trim()
            if (trimmedToken.isNotBlank()) {
                reqBuilder.header("Authorization", "Bearer $trimmedToken")
            }

            httpClient.newCall(reqBuilder.build()).execute().use { resp ->
                if (resp.code == 404) {
                    if (includePreReleases) {
                        error("Repository \"$repo\" not found or has no releases yet. For private repos, add a GitHub Token.")
                    } else {
                        return@runCatching null
                    }
                }
                if (resp.code == 401 || resp.code == 403) {
                    error("GitHub rejected credentials or rate-limited this request (HTTP ${resp.code}).")
                }
                if (!resp.isSuccessful) {
                    error("GitHub Releases check failed (HTTP ${resp.code}).")
                }

                val body = resp.body?.string().orEmpty().trim()
                if (body.isEmpty()) return@runCatching null

                val releaseObj: JSONObject? = if (includePreReleases) {
                    val arr = JSONArray(body)
                    var selected: JSONObject? = null
                    for (i in 0 until arr.length()) {
                        val candidate = arr.optJSONObject(i) ?: continue
                        if (!candidate.optBoolean("draft", false)) {
                            selected = candidate
                            break
                        }
                    }
                    selected
                } else {
                    JSONObject(body)
                }

                releaseObj?.let { parseReleaseObject(it, isPrivateRepo = trimmedToken.isNotBlank()) }
            }
        }
    }

    /**
     * Streams the GitHub Release APK directly into app cache for sideload installation.
     * Supports both public repos (direct browser_download_url) and private repos (authenticated
     * GitHub API asset endpoint with token-safe cross-host redirect handling).
     */
    suspend fun downloadReleaseApk(
        release: GitHubReleaseInfo,
        githubToken: String,
        updatesCacheDir: File,
        onProgress: (downloadedBytes: Long, totalBytes: Long) -> Unit
    ): Result<File> = withContext(Dispatchers.IO) {
        val trimmedToken = githubToken.trim()
        val safeFileName = sanitizeApkFileName(release.apkAssetName ?: "KoreDS-${release.tagName}.apk")
        if (!updatesCacheDir.exists()) updatesCacheDir.mkdirs()

        // Remove stale APK files from previous update runs to keep cache clean
        updatesCacheDir.listFiles()?.forEach { old ->
            if (old.isFile && (old.name.endsWith(".apk") || old.name.endsWith(".tmp"))) {
                old.delete()
            }
        }

        val tempFile = File(updatesCacheDir, "$safeFileName.tmp")
        val finalFile = File(updatesCacheDir, safeFileName)
        val canonicalCachePrefix = updatesCacheDir.canonicalFile.path.trimEnd(File.separatorChar) + File.separator
        if (!tempFile.canonicalFile.path.startsWith(canonicalCachePrefix) ||
            !finalFile.canonicalFile.path.startsWith(canonicalCachePrefix)
        ) {
            return@withContext Result.failure(IllegalArgumentException("Blocked unsafe APK destination path."))
        }

        try {
            val resolvedStreamUrl: String = if (trimmedToken.isNotBlank() && !release.apkApiAssetUrl.isNullOrBlank()) {
                if (!isSafeGitHubUrl(release.apkApiAssetUrl)) {
                    return@withContext Result.failure(IllegalArgumentException("Untrusted GitHub asset API URL."))
                }
                val authReq = Request.Builder()
                    .url(release.apkApiAssetUrl)
                    .header("Accept", "application/octet-stream")
                    .header("Authorization", "Bearer $trimmedToken")
                    .header("X-GitHub-Api-Version", "2022-11-28")
                    .header("User-Agent", "KoreDS-Android")
                    .build()

                noRedirectClient.newCall(authReq).execute().use { resp ->
                    if (resp.code in listOf(301, 302, 303, 307, 308)) {
                        val redirectLocation = resp.header("Location")?.trim().orEmpty()
                        if (!isSafeAssetDownloadUrl(redirectLocation)) {
                            return@withContext Result.failure(IllegalStateException("Blocked unsafe redirect host during APK download."))
                        }
                        redirectLocation
                    } else if (resp.isSuccessful) {
                        val body = resp.body ?: return@withContext Result.failure(IllegalStateException("Empty APK response body."))
                        val total = body.contentLength().takeIf { it > 0L } ?: release.apkAssetSizeBytes
                        streamToFile(body.byteStream(), tempFile, total, onProgress)
                        if (finalFile.exists()) finalFile.delete()
                        if (!tempFile.renameTo(finalFile)) {
                            tempFile.copyTo(finalFile, overwrite = true)
                            tempFile.delete()
                        }
                        return@withContext Result.success(finalFile)
                    } else {
                        return@withContext Result.failure(
                            IllegalStateException("GitHub asset download failed (HTTP ${resp.code}). Verify your GitHub token has repo/contents read access.")
                        )
                    }
                }
            } else {
                val directUrl = release.apkDownloadUrl.orEmpty()
                if (!isSafeAssetDownloadUrl(directUrl)) {
                    return@withContext Result.failure(IllegalStateException("This GitHub Release does not contain a valid downloadable .apk asset."))
                }
                directUrl
            }

            // Stream from public URL or signed CDN redirect target WITHOUT sending Authorization header
            val streamReq = Request.Builder()
                .url(resolvedStreamUrl)
                .header("Accept", "application/octet-stream")
                .header("User-Agent", "KoreDS-Android")
                .build()

            downloadClient.newCall(streamReq).execute().use { resp ->
                if (!resp.isSuccessful) {
                    return@withContext Result.failure(IllegalStateException("APK download failed (HTTP ${resp.code})."))
                }
                val body = resp.body ?: return@withContext Result.failure(IllegalStateException("Empty APK download stream."))
                val total = body.contentLength().takeIf { it > 0L } ?: release.apkAssetSizeBytes
                streamToFile(body.byteStream(), tempFile, total, onProgress)
            }

            if (finalFile.exists()) finalFile.delete()
            if (!tempFile.renameTo(finalFile)) {
                tempFile.copyTo(finalFile, overwrite = true)
                tempFile.delete()
            }
            Result.success(finalFile)
        } catch (ce: CancellationException) {
            tempFile.delete()
            throw ce
        } catch (t: Throwable) {
            tempFile.delete()
            Result.failure(t)
        }
    }

    private suspend fun streamToFile(
        input: java.io.InputStream,
        dest: File,
        totalBytes: Long,
        onProgress: (Long, Long) -> Unit
    ) {
        val buffer = ByteArray(16 * 1024)
        var downloaded = 0L
        var lastReported = 0L
        FileOutputStream(dest).use { output ->
            input.use { stream ->
                while (true) {
                    coroutineContext.ensureActive()
                    val read = stream.read(buffer)
                    if (read == -1) break
                    output.write(buffer, 0, read)
                    downloaded += read
                    if (downloaded - lastReported >= 64 * 1024 || downloaded == totalBytes) {
                        lastReported = downloaded
                        onProgress(downloaded, totalBytes)
                    }
                }
                output.flush()
            }
        }
        onProgress(downloaded, totalBytes.coerceAtLeast(downloaded))
    }

    fun sanitizeApkFileName(rawName: String): String {
        val base = rawName.substringAfterLast('/').substringAfterLast('\\')
            .replace(Regex("[^A-Za-z0-9._-]"), "_")
            .trim('.')
            .ifBlank { "KoreDS-update.apk" }
        return if (base.endsWith(".apk", ignoreCase = true)) base else "$base.apk"
    }

    private fun parseReleaseObject(obj: JSONObject, isPrivateRepo: Boolean): GitHubReleaseInfo? {
        val tagName = obj.optString("tag_name").trim()
        val htmlUrl = obj.optString("html_url").trim()
        if (tagName.isBlank() || !isSafeGitHubUrl(htmlUrl)) return null

        val name = obj.optString("name").ifBlank { "KoreDS $tagName" }
        val rawBody = obj.optString("body").trim()
        val changelogSummary = rawBody.ifBlank { "New KoreDS build published on GitHub Releases." }
        val isPreRelease = obj.optBoolean("prerelease", false)
        val publishedAt = obj.optString("published_at")

        var apkName: String? = null
        var apkSize = 0L
        var apkUrl: String? = null
        var apkApiUrl: String? = null

        val assets = obj.optJSONArray("assets")
        if (assets != null) {
            for (i in 0 until assets.length()) {
                val asset = assets.optJSONObject(i) ?: continue
                val fileName = asset.optString("name")
                if (fileName.endsWith(".apk", ignoreCase = true)) {
                    val downloadUrl = asset.optString("browser_download_url").trim()
                    val apiUrl = asset.optString("url").trim()
                    if (isSafeGitHubUrl(downloadUrl) || isSafeGitHubUrl(apiUrl)) {
                        apkName = fileName
                        apkSize = asset.optLong("size", 0L)
                        apkUrl = downloadUrl.takeIf { isSafeGitHubUrl(it) }
                        apkApiUrl = apiUrl.takeIf { isSafeGitHubUrl(it) }
                        break
                    }
                }
            }
        }

        return GitHubReleaseInfo(
            tagName = tagName,
            name = name,
            changelogSummary = changelogSummary,
            isPreRelease = isPreRelease,
            publishedAt = publishedAt,
            htmlUrl = htmlUrl,
            apkAssetName = apkName,
            apkAssetSizeBytes = apkSize,
            apkDownloadUrl = apkUrl,
            apkApiAssetUrl = apkApiUrl,
            isPrivateRepo = isPrivateRepo
        )
    }

    companion object {
        fun canInstallPackages(context: Context): Boolean {
            return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                runCatching { context.packageManager.canRequestPackageInstalls() }.getOrDefault(false)
            } else {
                true
            }
        }

        fun createUnknownSourcesSettingsIntent(context: Context): Intent {
            return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                Intent(
                    Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                    "package:${context.packageName}".toUri()
                )
            } else {
                Intent(Settings.ACTION_SECURITY_SETTINGS)
            }
        }

        fun createAppDetailsSettingsIntent(context: Context): Intent {
            return Intent(
                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                "package:${context.packageName}".toUri()
            ).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        }

        fun createInstallApkIntent(context: Context, apkFile: File): Intent {
            val contentUri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                apkFile
            )
            @Suppress("DEPRECATION")
            return Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(contentUri, "application/vnd.android.package-archive")
                clipData = ClipData.newRawUri("apk", contentUri)
                putExtra(Intent.EXTRA_NOT_UNKNOWN_SOURCE, true)
                putExtra(Intent.EXTRA_INSTALLER_PACKAGE_NAME, context.packageName)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        }

        fun shortCertFingerprint(fingerprint: String): String {
            val bytes = fingerprint.trim().split(':').filter { it.isNotBlank() }
            return if (bytes.size >= 4) {
                bytes.take(4).joinToString(":") { it.uppercase() }
            } else {
                fingerprint.trim().uppercase()
            }
        }

        fun getInstalledSigningKeyShortId(context: Context): String {
            return runCatching {
                val info = getInstalledPackageInfo(context.packageManager, context.packageName)
                extractCertFingerprints(info).firstOrNull()?.let(::shortCertFingerprint).orEmpty()
            }.getOrDefault("")
        }

        /**
         * Pure, unit-testable compatibility evaluator comparing an APK archive's metadata and
         * SHA-256 signing certificate fingerprints against the currently installed application.
         */
        fun evaluateArchiveCompatibility(
            installedPackageName: String,
            installedVersionCode: Long,
            installedCertFingerprints: Set<String>,
            archivePackageName: String?,
            archiveVersionName: String?,
            archiveVersionCode: Long,
            archiveCertFingerprints: Set<String>
        ): ApkInstallPreflight {
            if (archivePackageName.isNullOrBlank()) {
                return ApkInstallPreflight.InvalidOrIncompatible(
                    "Downloaded file is not a valid Android APK (the download may have been interrupted)."
                )
            }
            if (archivePackageName != installedPackageName) {
                return ApkInstallPreflight.InvalidOrIncompatible(
                    "Package ID mismatch ($archivePackageName vs installed $installedPackageName). Export a backup in Settings → Storage & Backup, uninstall once, then install the new APK."
                )
            }
            if (installedCertFingerprints.isNotEmpty() &&
                archiveCertFingerprints.isNotEmpty() &&
                installedCertFingerprints.intersect(archiveCertFingerprints).isEmpty()
            ) {
                val installedShort = shortCertFingerprint(installedCertFingerprints.first())
                val archiveShort = shortCertFingerprint(archiveCertFingerprints.first())
                return ApkInstallPreflight.SignatureMismatch(
                    "Signing key mismatch (Installed $installedShort vs Update $archiveShort). Ensure KORE_SIGNING_SECRET is set in your GitHub repo's Settings → Secrets → Actions so every build keeps one permanent key, then export a backup and uninstall once to switch keys."
                )
            }
            if (installedVersionCode > 0L && archiveVersionCode > 0L && archiveVersionCode < installedVersionCode) {
                return ApkInstallPreflight.InvalidOrIncompatible(
                    "This APK has an older build number ($archiveVersionCode) than your installed app ($installedVersionCode)."
                )
            }
            return ApkInstallPreflight.Compatible(
                archiveVersionName = archiveVersionName.orEmpty(),
                archiveVersionCode = archiveVersionCode
            )
        }

        fun inspectDownloadedApk(context: Context, apkFile: File): ApkInstallPreflight {
            if (!apkFile.exists() || apkFile.length() <= 0L) {
                return ApkInstallPreflight.InvalidOrIncompatible(
                    "Downloaded APK file is missing or empty. Tap Download & Install to retry."
                )
            }
            return runCatching {
                val pm = context.packageManager
                val archiveInfo = getArchivePackageInfo(pm, apkFile.absolutePath)
                    ?: return ApkInstallPreflight.InvalidOrIncompatible(
                        "Downloaded file is corrupted or incomplete. Tap Download & Install to retry."
                    )
                val installedInfo = getInstalledPackageInfo(pm, context.packageName)
                evaluateArchiveCompatibility(
                    installedPackageName = context.packageName,
                    installedVersionCode = installedInfo?.let { PackageInfoCompat.getLongVersionCode(it) } ?: 0L,
                    installedCertFingerprints = extractCertFingerprints(installedInfo),
                    archivePackageName = archiveInfo.packageName,
                    archiveVersionName = archiveInfo.versionName,
                    archiveVersionCode = PackageInfoCompat.getLongVersionCode(archiveInfo),
                    archiveCertFingerprints = extractCertFingerprints(archiveInfo)
                )
            }.getOrElse {
                // If OEM PackageManager blocks archive certificate introspection, fall through to system installer
                ApkInstallPreflight.Compatible(archiveVersionName = "", archiveVersionCode = 0L)
            }
        }

        private fun getArchivePackageInfo(pm: PackageManager, archivePath: String): PackageInfo? {
            return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getPackageArchiveInfo(
                    archivePath,
                    PackageManager.PackageInfoFlags.of(PackageManager.GET_SIGNING_CERTIFICATES.toLong())
                )
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                @Suppress("DEPRECATION")
                pm.getPackageArchiveInfo(archivePath, PackageManager.GET_SIGNING_CERTIFICATES)
            } else {
                @Suppress("DEPRECATION")
                pm.getPackageArchiveInfo(archivePath, PackageManager.GET_SIGNATURES)
            }
        }

        private fun getInstalledPackageInfo(pm: PackageManager, packageName: String): PackageInfo? {
            return runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    pm.getPackageInfo(
                        packageName,
                        PackageManager.PackageInfoFlags.of(PackageManager.GET_SIGNING_CERTIFICATES.toLong())
                    )
                } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    @Suppress("DEPRECATION")
                    pm.getPackageInfo(packageName, PackageManager.GET_SIGNING_CERTIFICATES)
                } else {
                    @Suppress("DEPRECATION")
                    pm.getPackageInfo(packageName, PackageManager.GET_SIGNATURES)
                }
            }.getOrNull()
        }

        private fun extractCertFingerprints(info: PackageInfo?): Set<String> {
            if (info == null) return emptySet()
            val rawSigs = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val signingInfo = info.signingInfo
                val combined = buildList {
                    if (signingInfo != null) {
                        addAll(signingInfo.apkContentsSigners.orEmpty())
                        addAll(signingInfo.signingCertificateHistory.orEmpty())
                    }
                }
                if (combined.isNotEmpty()) {
                    combined
                } else {
                    @Suppress("DEPRECATION")
                    info.signatures?.toList().orEmpty()
                }
            } else {
                @Suppress("DEPRECATION")
                info.signatures?.toList().orEmpty()
            }
            if (rawSigs.isEmpty()) return emptySet()

            return rawSigs.mapNotNull { sig ->
                runCatching {
                    val digest = MessageDigest.getInstance("SHA-256").digest(sig.toByteArray())
                    digest.joinToString(":") { "%02X".format(it) }
                }.getOrNull()
            }.toSet()
        }
    }
}
