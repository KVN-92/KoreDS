package com.example.data.launcher

import android.content.Context
import androidx.compose.runtime.Immutable
import com.example.data.local.KorePreferences
import com.example.model.ConsoleCatalog
import com.example.model.EmulatorPreset
import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.net.URLEncoder

@JsonClass(generateAdapter = true)
internal data class GitHubLatestReleaseAssetJson(
    @Json(name = "name") val name: String = "",
    @Json(name = "browser_download_url") val browserDownloadUrl: String = ""
)

@JsonClass(generateAdapter = true)
internal data class GitHubLatestReleaseJson(
    @Json(name = "tag_name") val tagName: String = "",
    @Json(name = "assets") val assets: List<GitHubLatestReleaseAssetJson> = emptyList()
)

@Immutable
data class ObtainiumPackAppEntry(
    val id: String,
    val name: String,
    val packageName: String?,
    val url: String,
    val author: String,
    val about: String,
    val categories: List<String>,
    val rawAppJson: String,
    val isDualScreenFork: Boolean,
    val consoleSlugs: Set<String>
) {
    fun buildObtainiumDeepLink(): String =
        ObtainiumEmulationPackCatalog.buildObtainiumDeepLink(rawAppJson)
}

@Immutable
data class ObtainiumPackSnapshot(
    val versionTag: String = ObtainiumEmulationPackCatalog.BUNDLED_VERSION,
    val sourceLabel: String = "Bundled ${ObtainiumEmulationPackCatalog.BUNDLED_VERSION}",
    val fetchedAtMs: Long = 0L,
    val apps: List<ObtainiumPackAppEntry> = emptyList(),
    val isFromLiveCache: Boolean = false
) {
    val emulatorApps: List<ObtainiumPackAppEntry>
        get() = apps.filter { entry ->
            entry.categories.any { it.equals("Emulator", ignoreCase = true) || it.equals("Emulators", ignoreCase = true) }
        }

    companion object {
        fun empty(versionTag: String = ObtainiumEmulationPackCatalog.BUNDLED_VERSION): ObtainiumPackSnapshot =
            ObtainiumPackSnapshot(versionTag = versionTag, sourceLabel = "Bundled $versionTag")
    }
}

sealed class RecommendedEmulatorOption {
    abstract val isPrimary: Boolean
    abstract val reason: String

    @Immutable
    data class StandaloneObtainium(
        val entry: ObtainiumPackAppEntry,
        val preset: EmulatorPreset?,
        val isDualScreenRecommended: Boolean,
        override val isPrimary: Boolean = false,
        override val reason: String
    ) : RecommendedEmulatorOption() {
        fun obtainiumDeepLink(): String = entry.buildObtainiumDeepLink()
    }

    @Immutable
    data class RetroArchCoreOption(
        val preset: EmulatorPreset,
        val coreFileName: String,
        val coreDisplayName: String,
        val coreDownloaderPath: String,
        val isRetroArchInstalled: Boolean,
        val retroArchObtainiumEntry: ObtainiumPackAppEntry?,
        override val isPrimary: Boolean = false,
        override val reason: String
    ) : RecommendedEmulatorOption()
}

@Immutable
data class ConsoleRecommendationPlan(
    val consoleSlug: String,
    val preferRetroArchFirst: Boolean,
    val primaryStandalone: RecommendedEmulatorOption.StandaloneObtainium?,
    val primaryRetroArchCore: RecommendedEmulatorOption.RetroArchCoreOption?,
    val allStandaloneOptions: List<RecommendedEmulatorOption.StandaloneObtainium>,
    val allRetroArchCoreOptions: List<RecommendedEmulatorOption.RetroArchCoreOption>,
    val isDualScreenActive: Boolean,
    val packVersionTag: String
) {
    val orderedTopOptions: List<RecommendedEmulatorOption>
        get() = if (preferRetroArchFirst) {
            listOfNotNull(primaryRetroArchCore, primaryStandalone)
        } else {
            listOfNotNull(primaryStandalone, primaryRetroArchCore)
        }

    val hasAnyRecommendation: Boolean
        get() = allStandaloneOptions.isNotEmpty() || allRetroArchCoreOptions.isNotEmpty()
}

/**
 * Pure-JVM parser, deep-link builder, and catalog mapper for RJNY/Obtainium-Emulation-Pack.
 * Uses Moshi + java.net.URLEncoder so parsing and deep-link tests run without Android framework mocks.
 */
object ObtainiumEmulationPackCatalog {
    const val OBTAINIUM_REPO_OWNER = "RJNY"
    const val OBTAINIUM_REPO_NAME = "Obtainium-Emulation-Pack"
    const val OBTAINIUM_REPO_URL = "https://github.com/RJNY/Obtainium-Emulation-Pack"
    const val OBTAINIUM_RELEASES_URL = "https://github.com/RJNY/Obtainium-Emulation-Pack/releases/latest"
    const val OBTAINIUM_LATEST_API_URL = "https://api.github.com/repos/RJNY/Obtainium-Emulation-Pack/releases/latest"
    const val OBTAINIUM_APP_URL = "https://obtainium.imranr.dev"
    const val BUNDLED_ASSET_NAME = "obtainium_emulation_pack_v9_0_0.json"
    const val BUNDLED_VERSION = "v9.0.0"
    const val REFRESH_INTERVAL_MS = 24L * 60L * 60L * 1000L

    val OBTAINIUM_PACKAGES: Set<String> = setOf(
        "dev.imranr.obtainium",
        "dev.imranr.obtainium.fdroid"
    )

    private val moshi: Moshi = Moshi.Builder().build()
    private val mapType = Types.newParameterizedType(
        Map::class.java,
        String::class.java,
        Any::class.java
    )
    private val mapAdapter = moshi.adapter<Map<String, Any?>>(mapType)
    internal val latestReleaseAdapter = moshi.adapter(GitHubLatestReleaseJson::class.java)

    private val DUAL_SCREEN_FORK_PACKAGES = setOf(
        "me.magnum.melondualds",
        "org.azahar_emu.azahar",
        "io.github.rfandango.azahar",
        "dev.igawa6.edenduo"
    )

    private val PACKAGE_TO_CONSOLES: Map<String, Set<String>> = mapOf(
        "me.magnum.melonds" to setOf("nds"),
        "me.magnum.melonds.nightly" to setOf("nds"),
        "me.magnum.melondualds" to setOf("nds"),
        "org.azahar_emu.azahar" to setOf("3ds"),
        "io.github.azahar_emu.azahar" to setOf("3ds"),
        "io.github.rfandango.azahar" to setOf("3ds"),
        "org.citra.emu" to setOf("3ds"),
        "io.github.gopher64.gopher64" to setOf("n64"),
        "com.joeysretro.joey64" to setOf("n64"),
        "org.dolphinemu.dolphinemu" to setOf("gc", "wii"),
        "org.dolphinemu.mmjr" to setOf("gc", "wii"),
        "info.cemu.cemu" to setOf("wiiu"),
        "dev.eden.eden_emulator" to setOf("switch"),
        "dev.eden.eden_nightly" to setOf("switch"),
        "dev.igawa6.edenduo" to setOf("switch"),
        "org.citron.citron_emu" to setOf("switch"),
        "dev.lemon.lemon_emulator" to setOf("switch"),
        "dev.nxnative.android.peanuts" to setOf("switch"),
        "com.github.stenzek.duckstation" to setOf("psx"),
        "com.nanodata.armsx" to setOf("psx"),
        "xyz.aethersx2.android" to setOf("ps2"),
        "xyz.aethersx2.tturnip" to setOf("ps2"),
        "com.armsx2" to setOf("ps2"),
        "com.armsx2.nightly" to setOf("ps2"),
        "com.virtualapplications.play" to setOf("ps2"),
        "org.ppsspp.ppsspp" to setOf("psp"),
        "org.vita3k.emulator" to setOf("psvita"),
        "aenu.aps3e" to setOf("ps3"),
        "com.armsx3" to setOf("ps3"),
        "net.rpcsx" to setOf("ps4"),
        "com.izzy2lost.x1box" to setOf("xbox"),
        "com.rfandango.haku_x" to setOf("xbox"),
        "xendroid.compose" to setOf("xbox360"),
        "emu.x360mobile.com" to setOf("xbox360"),
        "com.flycast.emulator" to setOf("dc"),
        "io.wip.pico8" to setOf("pico8"),
        "org.scummvm.scummvm" to setOf("scummvm"),
        "io.navivani.swiff" to setOf("flash"),
        "org.tvp.kirikiri2_yuri_debloated_10309" to setOf("kirikiri"),
        "com.retroarch.aarch64" to emptySet()
    )

    fun buildObtainiumDeepLink(rawAppJson: String): String {
        val encoded = URLEncoder.encode(rawAppJson, Charsets.UTF_8.name())
            .replace("+", "%20")
        return "obtainium://app/$encoded"
    }

    fun isRetroArchEntry(entry: ObtainiumPackAppEntry): Boolean =
        entry.packageName == "com.retroarch.aarch64" ||
            entry.name.contains("RetroArch", ignoreCase = true)

    fun parsePackJson(
        rawJson: String,
        versionTag: String = BUNDLED_VERSION,
        fetchedAtMs: Long = 0L,
        isFromLiveCache: Boolean = false
    ): ObtainiumPackSnapshot? {
        return runCatching {
            val root = mapAdapter.fromJson(rawJson) ?: return null
            @Suppress("UNCHECKED_CAST")
            val rawApps = root["apps"] as? List<Map<String, Any?>> ?: return null

            val parsed = rawApps.mapNotNull { appMap ->
                val id = (appMap["id"] as? String)?.trim().orEmpty()
                val name = (appMap["name"] as? String)?.trim().orEmpty()
                val url = (appMap["url"] as? String)?.trim().orEmpty()
                if (name.isBlank() || url.isBlank()) return@mapNotNull null

                val author = (appMap["author"] as? String)?.trim().orEmpty()
                @Suppress("UNCHECKED_CAST")
                val categories = (appMap["categories"] as? List<*>)
                    ?.mapNotNull { it?.toString()?.trim()?.takeIf(String::isNotBlank) }
                    .orEmpty()

                val about = parseAboutField(appMap["additionalSettings"])
                val resolvedPkg = resolvePackageName(id, name)
                val isDualFork = resolveIsDualScreenFork(resolvedPkg, name)
                val consoles = resolveConsoleSlugs(resolvedPkg, name, categories)
                val serialized = mapAdapter.toJson(normalizeJsonNumbers(appMap))

                ObtainiumPackAppEntry(
                    id = id.ifBlank { name },
                    name = name,
                    packageName = resolvedPkg,
                    url = url,
                    author = author,
                    about = about,
                    categories = categories,
                    rawAppJson = serialized,
                    isDualScreenFork = isDualFork,
                    consoleSlugs = consoles
                )
            }

            ObtainiumPackSnapshot(
                versionTag = versionTag.ifBlank { BUNDLED_VERSION },
                sourceLabel = if (isFromLiveCache) {
                    "Live cache ($versionTag)"
                } else {
                    "Bundled $versionTag"
                },
                fetchedAtMs = fetchedAtMs,
                apps = parsed,
                isFromLiveCache = isFromLiveCache
            )
        }.getOrNull()
    }

    @Suppress("UNCHECKED_CAST")
    private fun normalizeJsonNumbers(map: Map<String, Any?>): Map<String, Any?> =
        map.mapValues { (_, value) ->
            when (value) {
                is Double -> if (value % 1.0 == 0.0) value.toLong() else value
                is Map<*, *> -> normalizeJsonNumbers(value as Map<String, Any?>)
                is List<*> -> value.map { item ->
                    when (item) {
                        is Double -> if (item % 1.0 == 0.0) item.toLong() else item
                        is Map<*, *> -> normalizeJsonNumbers(item as Map<String, Any?>)
                        else -> item
                    }
                }
                else -> value
            }
        }

    private fun parseAboutField(additionalSettingsRaw: Any?): String {
        val rawStr = additionalSettingsRaw as? String ?: return ""
        if (rawStr.isBlank()) return ""
        return runCatching {
            val map = mapAdapter.fromJson(rawStr)
            (map?.get("about") as? String)?.trim().orEmpty()
        }.getOrDefault("")
    }

    private fun resolvePackageName(rawId: String, name: String): String? {
        if (name.contains("RetroArch", ignoreCase = true) && !rawId.contains('.')) {
            return if (name.contains("Nightly", ignoreCase = true)) {
                "com.retroarch.aarch64"
            } else {
                "com.retroarch.aarch64"
            }
        }
        return rawId.takeIf { it.contains('.') && !it.contains(' ') }
    }

    private fun resolveIsDualScreenFork(packageName: String?, name: String): Boolean {
        if (name.contains("Cemu (DS)", ignoreCase = true)) return true
        if (name.contains("Eden Duo", ignoreCase = true)) return true
        if (name.contains("WatermelonDS", ignoreCase = true)) return true
        if (name.contains("Azahar", ignoreCase = true)) return true
        return packageName != null && packageName in DUAL_SCREEN_FORK_PACKAGES
    }

    private fun resolveConsoleSlugs(
        packageName: String?,
        name: String,
        categories: List<String>
    ): Set<String> {
        val isEmulatorCat = categories.any {
            it.equals("Emulator", ignoreCase = true) || it.equals("Emulators", ignoreCase = true)
        }
        if (!isEmulatorCat) return emptySet()

        if (packageName != null) {
            PACKAGE_TO_CONSOLES[packageName]?.let { return it }
            ConsoleCatalog.findPresetByPackage(packageName)
                ?.takeIf { !it.isRetroArchCore }
                ?.let { return it.consoleSlugs }
        }

        val lower = name.lowercase()
        return when {
            "watermelonds" in lower || "melonds" in lower -> setOf("nds")
            "azahar" in lower || "citra" in lower -> setOf("3ds")
            "gopher64" in lower || "joey64" in lower -> setOf("n64")
            "dolphin" in lower -> setOf("gc", "wii")
            "cemu" in lower -> setOf("wiiu")
            "eden" in lower || "citron" in lower || "lemon" in lower || "peanuts" in lower -> setOf("switch")
            "armsx1" in lower || "duckstation" in lower -> setOf("psx")
            "nethersx2" in lower || "armsx2" in lower || lower.startsWith("play!") -> setOf("ps2")
            "ppsspp" in lower -> setOf("psp")
            "vita3k" in lower -> setOf("psvita")
            "aps3e" in lower || "armsx3" in lower -> setOf("ps3")
            "rpcsx" in lower -> setOf("ps4")
            "xemu" in lower || "hakux" in lower -> setOf("xbox")
            "xendroid" in lower || "x360" in lower -> setOf("xbox360")
            "flycast" in lower -> setOf("dc")
            "pico8" in lower -> setOf("pico8")
            "scummvm" in lower -> setOf("scummvm")
            "swiff" in lower -> setOf("flash")
            "kirikiroid" in lower -> setOf("kirikiri")
            else -> emptySet()
        }
    }
}

/**
 * Loads the bundled Obtainium Emulation Pack v9.0.0 offline and refreshes quietly from the latest
 * RJNY/Obtainium-Emulation-Pack GitHub release at most once every 24 hours.
 */
class ObtainiumPackRepository(
    private val context: Context,
    private val preferences: KorePreferences,
    private val httpClient: OkHttpClient
) {
    suspend fun loadInitialSnapshot(): ObtainiumPackSnapshot = withContext(Dispatchers.IO) {
        val s = preferences.settingsFlow.first()
        if (s.obtainiumPackCacheJson.isNotBlank()) {
            val cached = ObtainiumEmulationPackCatalog.parsePackJson(
                rawJson = s.obtainiumPackCacheJson,
                versionTag = s.obtainiumPackVersionTag.ifBlank { ObtainiumEmulationPackCatalog.BUNDLED_VERSION },
                fetchedAtMs = s.obtainiumPackFetchedAtMs,
                isFromLiveCache = true
            )
            if (cached != null && cached.apps.isNotEmpty()) {
                return@withContext cached
            }
        }
        loadBundledSnapshot()
    }

    fun loadBundledSnapshot(): ObtainiumPackSnapshot {
        val raw = runCatching {
            context.assets.open(ObtainiumEmulationPackCatalog.BUNDLED_ASSET_NAME)
                .bufferedReader(Charsets.UTF_8)
                .use { it.readText() }
        }.getOrNull() ?: return ObtainiumPackSnapshot.empty()

        return ObtainiumEmulationPackCatalog.parsePackJson(
            rawJson = raw,
            versionTag = ObtainiumEmulationPackCatalog.BUNDLED_VERSION,
            fetchedAtMs = 0L,
            isFromLiveCache = false
        ) ?: ObtainiumPackSnapshot.empty()
    }

    suspend fun refreshIfStale(force: Boolean = false): ObtainiumPackSnapshot = withContext(Dispatchers.IO) {
        val s = preferences.settingsFlow.first()
        val now = System.currentTimeMillis()
        val current = loadInitialSnapshot()
        if (!force && s.obtainiumPackFetchedAtMs > 0L &&
            (now - s.obtainiumPackFetchedAtMs) < ObtainiumEmulationPackCatalog.REFRESH_INTERVAL_MS
        ) {
            return@withContext current
        }

        val releaseReq = Request.Builder()
            .url(ObtainiumEmulationPackCatalog.OBTAINIUM_LATEST_API_URL)
            .header("Accept", "application/vnd.github+json")
            .header("User-Agent", "KoreDS-Android")
            .build()

        val releaseInfo = runCatching {
            httpClient.newCall(releaseReq).execute().use { resp ->
                if (!resp.isSuccessful) return@use null
                val body = resp.body?.string().orEmpty()
                ObtainiumEmulationPackCatalog.latestReleaseAdapter.fromJson(body)
            }
        }.getOrNull() ?: return@withContext current

        val jsonAsset = releaseInfo.assets.firstOrNull {
            it.name.endsWith(".json", ignoreCase = true) &&
                it.name.contains("obtainium-emulation-pack", ignoreCase = true) &&
                it.browserDownloadUrl.isNotBlank()
        } ?: return@withContext current

        val assetReq = Request.Builder()
            .url(jsonAsset.browserDownloadUrl)
            .header("User-Agent", "KoreDS-Android")
            .build()

        val rawPackJson = runCatching {
            httpClient.newCall(assetReq).execute().use { resp ->
                if (!resp.isSuccessful) return@use null
                resp.body?.string()
            }
        }.getOrNull() ?: return@withContext current

        val tag = releaseInfo.tagName.ifBlank { ObtainiumEmulationPackCatalog.BUNDLED_VERSION }
        val parsed = ObtainiumEmulationPackCatalog.parsePackJson(
            rawJson = rawPackJson,
            versionTag = tag,
            fetchedAtMs = now,
            isFromLiveCache = true
        ) ?: return@withContext current

        if (parsed.apps.isEmpty()) return@withContext current
        preferences.saveObtainiumPackCache(versionTag = tag, rawJson = rawPackJson, fetchedAtMs = now)
        parsed
    }
}

/**
 * Pure recommendation planner strictly backed by RJNY/Obtainium-Emulation-Pack standalone apps
 * and RetroArch cores (never recommends legacy Play Store emulators when missing).
 */
object EmulatorRecommendationEngine {

    fun buildRecommendations(
        consoleSlug: String,
        inventory: EmulatorInventorySnapshot,
        packSnapshot: ObtainiumPackSnapshot,
        isDualScreenActive: Boolean = false
    ): ConsoleRecommendationPlan {
        val system = ConsoleCatalog.getBySlug(consoleSlug)
        val preferRaFirst = system?.preferRetroArchRecommendation == true
        val installedPkgs = inventory.installedPackageSet
        val retroArchEntry = packSnapshot.emulatorApps.firstOrNull {
            ObtainiumEmulationPackCatalog.isRetroArchEntry(it) &&
                !it.name.contains("Nightly", ignoreCase = true)
        } ?: packSnapshot.emulatorApps.firstOrNull {
            ObtainiumEmulationPackCatalog.isRetroArchEntry(it)
        }

        // 1. Standalone Obtainium Pack recommendations (strictly curated, not yet installed)
        val standaloneOptions = packSnapshot.emulatorApps
            .filter { entry ->
                !ObtainiumEmulationPackCatalog.isRetroArchEntry(entry) &&
                    consoleSlug in entry.consoleSlugs
            }
            .filterNot { entry ->
                val pkg = entry.packageName
                pkg != null && pkg in installedPkgs
            }
            .map { entry ->
                val preset = matchPresetForEntry(entry, consoleSlug)
                val dualRecommended = isDualScreenActive && entry.isDualScreenFork
                val reason = buildString {
                    if (dualRecommended) append("Dual-screen fork")
                    else if (entry.about.isNotBlank()) append(entry.about)
                    else append("Obtainium Emulation Pack (${packSnapshot.versionTag})")
                }
                val baseScore = preset?.priorityFor(consoleSlug) ?: 80
                val score = baseScore + if (dualRecommended) 14 else 0
                score to RecommendedEmulatorOption.StandaloneObtainium(
                    entry = entry,
                    preset = preset,
                    isDualScreenRecommended = dualRecommended,
                    isPrimary = false,
                    reason = reason
                )
            }
            .sortedWith(
                compareByDescending<Pair<Int, RecommendedEmulatorOption.StandaloneObtainium>> { it.first }
                    .thenBy { it.second.entry.name.lowercase() }
            )
            .map { it.second }

        // 2. RetroArch Core recommendations (strictly cores not yet detected/confirmed)
        val raInstalled = inventory.hasAnyRetroArch
        val raCoreOptions = ConsoleCatalog.retroArchPresetsForConsole(consoleSlug)
            .filter { preset ->
                val core = preset.retroArchCoreName
                !core.isNullOrBlank() && !inventory.isCoreDetected(core)
            }
            .map { preset ->
                val coreFile = preset.retroArchCoreName.orEmpty()
                val friendlyCore = preset.retroArchCoreDisplayName
                    ?: EmulatorInventoryScanner.formatCoreFriendlyName(coreFile)
                RecommendedEmulatorOption.RetroArchCoreOption(
                    preset = preset,
                    coreFileName = coreFile,
                    coreDisplayName = friendlyCore,
                    coreDownloaderPath = "RetroArch → Online Updater → Core Downloader → $friendlyCore",
                    isRetroArchInstalled = raInstalled,
                    retroArchObtainiumEntry = retroArchEntry,
                    isPrimary = false,
                    reason = if (raInstalled) {
                        "RetroArch is installed — download this core inside Online Updater"
                    } else {
                        "Requires RetroArch (AArch64) from Obtainium Pack"
                    }
                )
            }

        val topStandalone = standaloneOptions.firstOrNull()?.copy(isPrimary = !preferRaFirst)
        val topRa = raCoreOptions.firstOrNull()?.copy(isPrimary = preferRaFirst)

        return ConsoleRecommendationPlan(
            consoleSlug = consoleSlug,
            preferRetroArchFirst = preferRaFirst,
            primaryStandalone = topStandalone,
            primaryRetroArchCore = topRa,
            allStandaloneOptions = standaloneOptions.mapIndexed { idx, opt ->
                if (idx == 0 && !preferRaFirst) opt.copy(isPrimary = true) else opt
            },
            allRetroArchCoreOptions = raCoreOptions.mapIndexed { idx, opt ->
                if (idx == 0 && preferRaFirst) opt.copy(isPrimary = true) else opt
            },
            isDualScreenActive = isDualScreenActive,
            packVersionTag = packSnapshot.versionTag
        )
    }

    private fun matchPresetForEntry(entry: ObtainiumPackAppEntry, consoleSlug: String): EmulatorPreset? {
        val byName = ConsoleCatalog.allStandalonePresets.firstOrNull { preset ->
            consoleSlug in preset.consoleSlugs &&
                (preset.displayName.equals(entry.name, ignoreCase = true) ||
                    (entry.name.equals("Cemu (DS)", ignoreCase = true) && preset.id == "cemu_ds") ||
                    (entry.name.equals("MelonDS", ignoreCase = true) && preset.id == "melonds") ||
                    (entry.name.equals("Citra", ignoreCase = true) && preset.id == "citra_mmj"))
        }
        if (byName != null) return byName
        val pkg = entry.packageName ?: return null
        return ConsoleCatalog.allStandalonePresets.firstOrNull {
            consoleSlug in it.consoleSlugs && pkg in it.allCandidatePackages
        }
    }
}
