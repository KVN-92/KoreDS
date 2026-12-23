package com.example.data.launcher

import android.content.Context
import android.content.Intent
import android.os.Environment
import androidx.compose.runtime.Immutable
import com.example.data.scanner.InstalledAppInfo
import com.example.model.ConsoleCatalog
import com.example.model.EmulatorPreset
import com.example.model.RetroArchVariant
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import java.io.File

@JsonClass(generateAdapter = true)
internal data class LplPlaylistItemJson(
    @Json(name = "core_path") val corePath: String? = null
)

@JsonClass(generateAdapter = true)
internal data class LplPlaylistJson(
    @Json(name = "default_core_path") val defaultCorePath: String? = null,
    @Json(name = "items") val items: List<LplPlaylistItemJson> = emptyList()
)

@Immutable
data class DetectedRetroArchInstall(
    val variant: RetroArchVariant,
    val configFilePath: String?,
    val coreDirectoryPath: String?,
    val infoDirectoryPath: String?
)

@Immutable
data class DetectedRetroArchCore(
    val coreFileName: String,
    val displayName: String,
    val presetId: String?,
    val consoleSlugs: Set<String>,
    val source: String,
    val retroArchPackage: String,
    val isUserConfirmed: Boolean = false
)

@Immutable
data class DetectedStandaloneEmulator(
    val preset: EmulatorPreset,
    val installedPackageName: String,
    val appLabel: String
)

@Immutable
data class EmulatorInventorySnapshot(
    val installedRetroArch: List<DetectedRetroArchInstall> = emptyList(),
    val detectedCores: List<DetectedRetroArchCore> = emptyList(),
    val installedStandalone: List<DetectedStandaloneEmulator> = emptyList(),
    val allInstalledApps: List<InstalledAppInfo> = emptyList(),
    val scannedAtMs: Long = 0L
) {
    val preferredRetroArch: DetectedRetroArchInstall?
        get() = installedRetroArch.maxByOrNull { it.variant.priorityRank }

    val hasAnyRetroArch: Boolean
        get() = installedRetroArch.isNotEmpty()

    val isObtainiumInstalled: Boolean
        get() = ObtainiumEmulationPackCatalog.OBTAINIUM_PACKAGES.any { it in installedPackageSet }

    val installedPackageSet: Set<String>
        get() = buildSet {
            allInstalledApps.forEach { add(it.packageName) }
            installedStandalone.forEach { add(it.installedPackageName) }
            installedRetroArch.forEach { add(it.variant.packageName) }
        }

    val detectedCoreFileSet: Set<String>
        get() = detectedCores.map { it.coreFileName.lowercase() }.toSet()

    val emulatorLikeApps: List<InstalledAppInfo>
        get() = allInstalledApps.filter { EmulatorInventoryScanner.isLikelyEmulatorApp(it) }

    fun isPackageInstalled(packageName: String?): Boolean =
        !packageName.isNullOrBlank() && packageName in installedPackageSet

    fun isCoreDetected(coreFileName: String?): Boolean =
        !coreFileName.isNullOrBlank() && coreFileName.lowercase() in detectedCoreFileSet

    fun retroArchInstallFor(packageName: String?): DetectedRetroArchInstall? =
        if (packageName.isNullOrBlank()) preferredRetroArch
        else installedRetroArch.firstOrNull { it.variant.packageName == packageName } ?: preferredRetroArch

    fun installedStandaloneForConsole(slug: String): List<DetectedStandaloneEmulator> =
        installedStandalone
            .filter { slug in it.preset.consoleSlugs }
            .sortedByDescending { it.preset.priorityFor(slug) }

    fun detectedCoresForConsole(slug: String): List<DetectedRetroArchCore> =
        detectedCores
            .filter { slug in it.consoleSlugs }
            .sortedByDescending { core ->
                ConsoleCatalog.findPresetByCoreFile(core.coreFileName)?.priorityFor(slug) ?: 50
            }

    fun installedCountForConsole(slug: String): Int {
        val standaloneCount = installedStandaloneForConsole(slug).size
        val raCount = if (hasAnyRetroArch) detectedCoresForConsole(slug).size else 0
        return standaloneCount + raCount
    }
}

/**
 * Discovers installed standalone Android emulators, all installed RetroArch builds
 * (64-bit, Play Store, 32-bit), and downloaded RetroArch cores using non-root-safe signals
 * (`retroarch.cfg`, readable `cores/` `.so` files, `playlists/` `.lpl`, history/favorites `.lpl`,
 * `config/<Core>/`, `saves/<Core>/`, `states/<Core>/`, `retroarch-core-options.cfg`,
 * and user-confirmed cores when RetroArch is installed).
 */
class EmulatorInventoryScanner(private val context: Context) {

    suspend fun scanAll(userConfirmedCores: Set<String> = emptySet()): EmulatorInventorySnapshot =
        withContext(Dispatchers.IO) {
            val allApps = queryLaunchableApps()

            // Check known packages directly too (in case a launcher activity isn't exposed uniformly)
            val installedPkgMap = mutableMapOf<String, String>()
            allApps.forEach { installedPkgMap[it.packageName] = it.label }

            val knownPackages = buildSet {
                ConsoleCatalog.retroArchVariants.forEach { add(it.packageName) }
                ConsoleCatalog.allStandalonePresets.forEach { addAll(it.allCandidatePackages) }
                addAll(ObtainiumEmulationPackCatalog.OBTAINIUM_PACKAGES)
            }
            knownPackages.forEach { pkg ->
                if (pkg !in installedPkgMap && isPackageDirectlyInstalled(pkg)) {
                    val label = resolvePackageLabel(pkg) ?: pkg
                    installedPkgMap[pkg] = label
                }
            }

            // Include Obtainium in allInstalledApps snapshot if directly installed but missing from launcher query
            val enrichedApps = if (ObtainiumEmulationPackCatalog.OBTAINIUM_PACKAGES.any {
                    it in installedPkgMap && allApps.none { app -> app.packageName == it }
                }
            ) {
                val extras = ObtainiumEmulationPackCatalog.OBTAINIUM_PACKAGES
                    .filter { it in installedPkgMap && allApps.none { app -> app.packageName == it } }
                    .map { pkg -> InstalledAppInfo(pkg, installedPkgMap[pkg] ?: "Obtainium", isGame = false) }
                (allApps + extras).sortedBy { it.label.lowercase() }
            } else {
                allApps
            }

            // 1. Standalone emulators
            val detectedStandalone = ConsoleCatalog.allStandalonePresets.mapNotNull { preset ->
                val matchedPkg = preset.allCandidatePackages.firstOrNull { it in installedPkgMap }
                    ?: return@mapNotNull null
                DetectedStandaloneEmulator(
                    preset = preset,
                    installedPackageName = matchedPkg,
                    appLabel = installedPkgMap[matchedPkg] ?: preset.displayName
                )
            }

            // 2. RetroArch builds + non-root multi-signal core discovery
            val extRoot = runCatching { Environment.getExternalStorageDirectory() }
                .getOrDefault(File("/storage/emulated/0"))

            val detectedRaInstalls = mutableListOf<DetectedRetroArchInstall>()
            val discoveredCoresByFile = linkedMapOf<String, DetectedRetroArchCore>()

            ConsoleCatalog.retroArchVariants.forEach { variant ->
                if (variant.packageName in installedPkgMap) {
                    val searchRoots = listOf(
                        File(extRoot, "Android/data/${variant.packageName}/files"),
                        File(extRoot, "RetroArch")
                    )
                    val scanResult = scanRetroArchDirectories(
                        variant = variant,
                        searchRoots = searchRoots,
                        userConfirmedCores = userConfirmedCores
                    )
                    detectedRaInstalls.add(scanResult.install)
                    scanResult.cores.forEach { core ->
                        val key = core.coreFileName.lowercase()
                        if (key !in discoveredCoresByFile) {
                            discoveredCoresByFile[key] = core
                        }
                    }
                }
            }

            EmulatorInventorySnapshot(
                installedRetroArch = detectedRaInstalls.sortedByDescending { it.variant.priorityRank },
                detectedCores = discoveredCoresByFile.values.toList(),
                installedStandalone = detectedStandalone,
                allInstalledApps = enrichedApps,
                scannedAtMs = System.currentTimeMillis()
            )
        }

    private fun queryLaunchableApps(): List<InstalledAppInfo> {
        val pm = context.packageManager
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val resolved = runCatching { pm.queryIntentActivities(intent, 0) }.getOrDefault(emptyList())
        return resolved
            .asSequence()
            .filter { it.activityInfo.packageName != context.packageName }
            .distinctBy { it.activityInfo.packageName }
            .map { info ->
                InstalledAppInfo(
                    packageName = info.activityInfo.packageName,
                    label = info.loadLabel(pm).toString().trim()
                        .ifBlank { info.activityInfo.packageName },
                    isGame = com.example.data.scanner.isAndroidGameApp(info.activityInfo?.applicationInfo)
                )
            }
            .sortedBy { it.label.lowercase() }
            .toList()
    }

    private fun isPackageDirectlyInstalled(packageName: String): Boolean {
        val pm = context.packageManager
        return pm.getLaunchIntentForPackage(packageName) != null ||
            runCatching { pm.getPackageInfo(packageName, 0) }.isSuccess
    }

    private fun resolvePackageLabel(packageName: String): String? {
        val pm = context.packageManager
        return runCatching {
            val appInfo = pm.getApplicationInfo(packageName, 0)
            pm.getApplicationLabel(appInfo).toString().trim().takeIf { it.isNotBlank() }
        }.getOrNull()
    }

    data class RetroArchDirectoryScanResult(
        val install: DetectedRetroArchInstall,
        val cores: List<DetectedRetroArchCore>
    )

    companion object {
        private val EMULATOR_KEYWORDS = listOf(
            "emu", "retro", "melon", "drastic", "azahar", "citra", "lime3ds",
            "pizza", "mgba", "myboy", "gba", "gbc", "snes", "nes", "mupen", "m64",
            "dolphin", "eden", "citron", "sudachi", "yuzu", "ryujinx", "duckstation",
            "aethersx", "nethersx", "ppsspp", "flycast", "redream", "yaba", "saturn",
            "mame", "fbneo", "scumm", "dosbox", "vita3k", "cemu", "lemuroid", "explusalpha",
            "armsx", "watermelonds", "gopher64", "joey64", "aps3e", "rpcsx",
            "x1box", "xemu", "hakux", "xendroid", "x360", "peanuts", "pico8", "swiff", "kirikiri"
        )

        private val CORE_CONFIG_FOLDER_TO_SO: Map<String, String> = mapOf(
            "mgba" to "mgba_libretro_android.so",
            "gpsp" to "gpsp_libretro_android.so",
            "vba-m" to "vbam_libretro_android.so",
            "vbam" to "vbam_libretro_android.so",
            "vba next" to "vba_next_libretro_android.so",
            "gambatte" to "gambatte_libretro_android.so",
            "sameboy" to "sameboy_libretro_android.so",
            "melonds ds" to "melondsds_libretro_android.so",
            "melonds" to "melondsds_libretro_android.so",
            "desmume" to "desmume_libretro_android.so",
            "citra" to "citra_libretro_android.so",
            "snes9x" to "snes9x_libretro_android.so",
            "bsnes" to "bsnes_libretro_android.so",
            "mesen" to "mesen_libretro_android.so",
            "nestopia" to "nestopia_libretro_android.so",
            "fceumm" to "fceumm_libretro_android.so",
            "mupen64plus-next" to "mupen64plus_next_gles3_libretro_android.so",
            "parallel n64" to "parallel_n64_libretro_android.so",
            "dolphin" to "dolphin_libretro_android.so",
            "swanstation" to "swanstation_libretro_android.so",
            "beetle psx hw" to "mednafen_psx_hw_libretro_android.so",
            "pcsx-rearmed" to "pcsx_rearmed_libretro_android.so",
            "pcsx rearmed" to "pcsx_rearmed_libretro_android.so",
            "lrps2" to "pcsx2_libretro_android.so",
            "pcsx2" to "pcsx2_libretro_android.so",
            "ppsspp" to "ppsspp_libretro_android.so",
            "flycast" to "flycast_libretro_android.so",
            "genesis plus gx" to "genesis_plus_gx_libretro_android.so",
            "picodrive" to "picodrive_libretro_android.so",
            "beetle saturn" to "mednafen_saturn_libretro_android.so",
            "kronos" to "kronos_libretro_android.so",
            "finalburn neo" to "fbneo_libretro_android.so",
            "fbneo" to "fbneo_libretro_android.so",
            "mame" to "mame_libretro_android.so",
            "mame 2003-plus" to "mame2003_plus_libretro_android.so",
            "fake-08" to "fake08_libretro_android.so",
            "fake08" to "fake08_libretro_android.so",
            "scummvm" to "scummvm_libretro_android.so"
        )

        private val CORE_OPTION_PREFIX_TO_SO: List<Pair<String, String>> = listOf(
            "mgba_" to "mgba_libretro_android.so",
            "gpsp_" to "gpsp_libretro_android.so",
            "vbam_" to "vbam_libretro_android.so",
            "gambatte_" to "gambatte_libretro_android.so",
            "sameboy_" to "sameboy_libretro_android.so",
            "melonds_" to "melondsds_libretro_android.so",
            "desmume_" to "desmume_libretro_android.so",
            "citra_" to "citra_libretro_android.so",
            "snes9x_" to "snes9x_libretro_android.so",
            "bsnes_" to "bsnes_libretro_android.so",
            "mesen_" to "mesen_libretro_android.so",
            "nestopia_" to "nestopia_libretro_android.so",
            "fceumm_" to "fceumm_libretro_android.so",
            "mupen64plus-" to "mupen64plus_next_gles3_libretro_android.so",
            "parallel-n64-" to "parallel_n64_libretro_android.so",
            "dolphin_" to "dolphin_libretro_android.so",
            "swanstation_" to "swanstation_libretro_android.so",
            "beetle_psx_" to "mednafen_psx_hw_libretro_android.so",
            "pcsx_rearmed_" to "pcsx_rearmed_libretro_android.so",
            "pcsx2_" to "pcsx2_libretro_android.so",
            "ppsspp_" to "ppsspp_libretro_android.so",
            "reicast_" to "flycast_libretro_android.so",
            "flycast_" to "flycast_libretro_android.so",
            "genesis_plus_gx_" to "genesis_plus_gx_libretro_android.so",
            "picodrive_" to "picodrive_libretro_android.so",
            "beetle_saturn_" to "mednafen_saturn_libretro_android.so",
            "kronos_" to "kronos_libretro_android.so",
            "fbneo-" to "fbneo_libretro_android.so",
            "mame2003-plus_" to "mame2003_plus_libretro_android.so",
            "fake08_" to "fake08_libretro_android.so",
            "scummvm_" to "scummvm_libretro_android.so"
        )

        fun isLikelyEmulatorApp(app: InstalledAppInfo): Boolean {
            val haystack = "${app.label} ${app.packageName}".lowercase()
            return EMULATOR_KEYWORDS.any { haystack.contains(it) }
        }

        /**
         * Pure, unit-testable multi-signal RetroArch filesystem scanner.
         * Inspects `retroarch.cfg`, readable `cores/` `.so` binaries, `playlists/` `.lpl` files,
         * `content_history.lpl` / `content_favorites.lpl`, `config/<Core>/`, `saves/<Core>/`,
         * `states/<Core>/`, `retroarch-core-options.cfg`, and user-confirmed cores without root access.
         */
        fun scanRetroArchDirectories(
            variant: RetroArchVariant,
            searchRoots: List<File>,
            userConfirmedCores: Set<String> = emptySet()
        ): RetroArchDirectoryScanResult {
            var configFile: File? = null
            var cfgLibretroDir: String? = null
            var cfgInfoDir: String? = null
            var cfgPlaylistDir: String? = null
            var cfgConfigDir: String? = null
            var cfgSaveDir: String? = null
            var cfgStateDir: String? = null

            for (root in searchRoots) {
                val candidate = File(root, "retroarch.cfg")
                if (candidate.isFile && candidate.canRead()) {
                    configFile = candidate
                    val parsed = parseRetroArchConfig(candidate)
                    cfgLibretroDir = parsed["libretro_directory"]
                    cfgInfoDir = parsed["libretro_info_path"]
                    cfgPlaylistDir = parsed["playlist_directory"]
                    cfgConfigDir = parsed["rgui_config_directory"]
                    cfgSaveDir = parsed["savefile_directory"]
                    cfgStateDir = parsed["savestate_directory"]
                    break
                }
            }

            // Build info-file display name index (metadata enrichment only, not treated as downloaded alone)
            val infoNamesByCore = mutableMapOf<String, String>()
            val infoDirs = buildList {
                cfgInfoDir?.let { add(File(it)) }
                searchRoots.forEach { add(File(it, "info")) }
            }
            infoDirs.forEach { dir ->
                if (dir.isDirectory && dir.canRead()) {
                    dir.listFiles { f -> f.isFile && f.name.endsWith(".info", ignoreCase = true) }
                        ?.forEach { infoFile ->
                            val coreSoName = normalizeToAndroidCoreFilename(infoFile.name)
                            val displayName = parseCoreDisplayNameFromInfo(infoFile)
                            if (displayName != null) {
                                infoNamesByCore[coreSoName.lowercase()] = displayName
                            }
                        }
                }
            }

            val discovered = linkedMapOf<String, DetectedRetroArchCore>()

            fun registerCore(rawCoreRef: String, sourceLabel: String, userConfirmed: Boolean = false) {
                val soFile = normalizeToAndroidCoreFilename(rawCoreRef)
                if (!soFile.endsWith(".so", ignoreCase = true) || soFile.length < 6) return
                val key = soFile.lowercase()
                if (key in discovered) return

                val knownPreset = ConsoleCatalog.findPresetByCoreFile(soFile)
                val friendlyName = knownPreset?.displayName
                    ?: infoNamesByCore[key]?.let { "RetroArch ($it)" }
                    ?: "RetroArch (${formatCoreFriendlyName(soFile)})"

                discovered[key] = DetectedRetroArchCore(
                    coreFileName = soFile,
                    displayName = friendlyName,
                    presetId = knownPreset?.id,
                    consoleSlugs = knownPreset?.consoleSlugs ?: emptySet(),
                    source = sourceLabel,
                    retroArchPackage = variant.packageName,
                    isUserConfirmed = userConfirmed
                )
            }

            // Signal 1: Readable cores/*.so directories (e.g., user-configured external cores folder)
            val coreDirs = buildList {
                cfgLibretroDir?.let { add(File(it)) }
                searchRoots.forEach { add(File(it, "cores")) }
            }
            var detectedCoreDir: String? = cfgLibretroDir
            coreDirs.forEach { dir ->
                if (dir.isDirectory && dir.canRead()) {
                    if (detectedCoreDir == null) detectedCoreDir = dir.absolutePath
                    dir.listFiles { f -> f.isFile && f.name.endsWith(".so", ignoreCase = true) }
                        ?.forEach { soFile ->
                            registerCore(soFile.name, "cores/")
                        }
                }
            }

            // Signal 2: RetroArch playlists/*.lpl + root content_history.lpl & content_favorites.lpl
            val playlistDirs = buildList {
                cfgPlaylistDir?.let { add(File(it)) }
                searchRoots.forEach { add(File(it, "playlists")) }
            }
            playlistDirs.forEach { dir ->
                if (dir.isDirectory && dir.canRead()) {
                    dir.listFiles { f -> f.isFile && f.name.endsWith(".lpl", ignoreCase = true) }
                        ?.forEach { lpl ->
                            extractCoreRefsFromPlaylist(lpl).forEach { ref ->
                                registerCore(ref, "playlist")
                            }
                        }
                }
            }
            searchRoots.forEach { root ->
                listOf("content_history.lpl" to "history", "content_favorites.lpl" to "favorites")
                    .forEach { (fileName, label) ->
                        val lpl = File(root, fileName)
                        if (lpl.isFile && lpl.canRead()) {
                            extractCoreRefsFromPlaylist(lpl).forEach { ref ->
                                registerCore(ref, label)
                            }
                        }
                    }
            }

            // Signal 3: Per-core config folders (config/<CoreName>/*.opt or *.cfg)
            val configDirs = buildList {
                cfgConfigDir?.let { add(File(it)) }
                searchRoots.forEach { add(File(it, "config")) }
            }
            configDirs.forEach { dir ->
                if (dir.isDirectory && dir.canRead()) {
                    dir.listFiles { f -> f.isDirectory }?.forEach { sub ->
                        val mapped = CORE_CONFIG_FOLDER_TO_SO[sub.name.trim().lowercase()]
                        if (mapped != null) {
                            registerCore(mapped, "core config")
                        }
                    }
                }
            }

            // Signal 4: Per-core saves/<CoreName>/ and states/<CoreName>/ directories
            val saveDirs = buildList {
                cfgSaveDir?.let { add(File(it)) }
                searchRoots.forEach { add(File(it, "saves")) }
            }
            saveDirs.forEach { dir ->
                if (dir.isDirectory && dir.canRead()) {
                    dir.listFiles { f -> f.isDirectory }?.forEach { sub ->
                        val mapped = CORE_CONFIG_FOLDER_TO_SO[sub.name.trim().lowercase()]
                        if (mapped != null) {
                            registerCore(mapped, "saves/")
                        }
                    }
                }
            }
            val stateDirs = buildList {
                cfgStateDir?.let { add(File(it)) }
                searchRoots.forEach { add(File(it, "states")) }
            }
            stateDirs.forEach { dir ->
                if (dir.isDirectory && dir.canRead()) {
                    dir.listFiles { f -> f.isDirectory }?.forEach { sub ->
                        val mapped = CORE_CONFIG_FOLDER_TO_SO[sub.name.trim().lowercase()]
                        if (mapped != null) {
                            registerCore(mapped, "states/")
                        }
                    }
                }
            }

            // Signal 5: retroarch-core-options.cfg key prefixes
            searchRoots.forEach { root ->
                val optsFile = File(root, "retroarch-core-options.cfg")
                if (optsFile.isFile && optsFile.canRead()) {
                    runCatching {
                        optsFile.forEachLine { rawLine ->
                            val line = rawLine.trim().lowercase()
                            if (line.isEmpty() || line.startsWith("#")) return@forEachLine
                            val eqIdx = line.indexOf('=')
                            if (eqIdx <= 0) return@forEachLine
                            val key = line.substring(0, eqIdx).trim()
                            CORE_OPTION_PREFIX_TO_SO.forEach { (prefix, coreSo) ->
                                if (key.startsWith(prefix)) {
                                    registerCore(coreSo, "core options")
                                }
                            }
                        }
                    }
                }
            }

            // Signal 6: Explicitly user-confirmed cores (only registered for an installed RetroArch build)
            userConfirmedCores.forEach { rawCore ->
                val trimmed = rawCore.trim()
                if (trimmed.isNotBlank()) {
                    registerCore(trimmed, "Confirmed by you", userConfirmed = true)
                }
            }

            val resolvedInfoDir = infoDirs.firstOrNull { it.isDirectory }?.absolutePath ?: cfgInfoDir

            return RetroArchDirectoryScanResult(
                install = DetectedRetroArchInstall(
                    variant = variant,
                    configFilePath = configFile?.absolutePath,
                    coreDirectoryPath = detectedCoreDir,
                    infoDirectoryPath = resolvedInfoDir
                ),
                cores = discovered.values.toList()
            )
        }

        fun parseRetroArchConfig(configFile: File): Map<String, String> {
            val result = mutableMapOf<String, String>()
            runCatching {
                configFile.forEachLine { rawLine ->
                    val line = rawLine.trim()
                    if (line.isEmpty() || line.startsWith("#")) return@forEachLine
                    val eqIdx = line.indexOf('=')
                    if (eqIdx <= 0) return@forEachLine
                    val key = line.substring(0, eqIdx).trim()
                    val value = line.substring(eqIdx + 1).trim().trim('"').trim()
                    if (key.isNotEmpty() && value.isNotEmpty() && !value.equals("default", ignoreCase = true)) {
                        result[key] = value
                    }
                }
            }
            return result
        }

        private fun parseCoreDisplayNameFromInfo(infoFile: File): String? {
            return runCatching {
                var display: String? = null
                infoFile.forEachLine { line ->
                    val trimmed = line.trim()
                    if (trimmed.startsWith("display_name") || trimmed.startsWith("corename")) {
                        val value = trimmed.substringAfter('=', "").trim().trim('"').trim()
                        if (value.isNotBlank() && display == null) {
                            display = value
                        }
                    }
                }
                display
            }.getOrNull()
        }

        private val playlistMoshiAdapter = Moshi.Builder().build().adapter(LplPlaylistJson::class.java)

        private fun extractCoreRefsFromPlaylist(playlistFile: File): Set<String> {
            val found = linkedSetOf<String>()
            runCatching {
                val text = playlistFile.readText()
                if (text.trimStart().startsWith("{")) {
                    val root = playlistMoshiAdapter.fromJson(text)
                    val defaultCore = root?.defaultCorePath.orEmpty()
                    if (defaultCore.contains(".so")) found.add(defaultCore)
                    root?.items?.forEach { elem ->
                        val corePath = elem.corePath.orEmpty()
                        if (corePath.contains(".so")) found.add(corePath)
                    }
                } else {
                    text.lineSequence().forEach { line ->
                        if (line.contains("_libretro", ignoreCase = true) && line.contains(".so")) {
                            found.add(line.trim())
                        }
                    }
                }
            }
            return found
        }

        fun normalizeToAndroidCoreFilename(rawPathOrName: String): String {
            val fileName = rawPathOrName
                .trim()
                .replace('\\', '/')
                .substringAfterLast('/')
            return when {
                fileName.endsWith("_libretro_android.so", ignoreCase = true) -> fileName
                fileName.endsWith("_libretro.so", ignoreCase = true) ->
                    fileName.removeSuffix("_libretro.so") + "_libretro_android.so"
                fileName.endsWith("_libretro.info", ignoreCase = true) ->
                    fileName.removeSuffix("_libretro.info") + "_libretro_android.so"
                fileName.endsWith(".info", ignoreCase = true) ->
                    fileName.removeSuffix(".info") + "_libretro_android.so"
                fileName.endsWith(".so", ignoreCase = true) -> fileName
                fileName.isNotBlank() -> "${fileName}_libretro_android.so"
                else -> ""
            }
        }

        fun formatCoreFriendlyName(coreFileName: String): String {
            return coreFileName
                .removeSuffix("_libretro_android.so")
                .removeSuffix("_libretro.so")
                .removeSuffix(".so")
                .replace('_', ' ')
                .split(' ')
                .filter { it.isNotBlank() }
                .joinToString(" ") { word ->
                    word.replaceFirstChar { it.uppercase() }
                }
        }
    }
}
