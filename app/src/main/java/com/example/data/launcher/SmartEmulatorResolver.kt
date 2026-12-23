package com.example.data.launcher

import androidx.compose.runtime.Immutable
import com.example.data.local.ConsoleOverrideEntity
import com.example.data.local.GameEntity
import com.example.model.ConsoleCatalog
import com.example.model.EmulatorLaunchRecipe
import com.example.model.EmulatorPreset
import com.example.model.SecondScreenLaunchPolicy
import java.io.File
import java.util.zip.ZipFile

enum class ResolutionSource(val badgeLabel: String) {
    PER_GAME_OVERRIDE("MANUAL"),
    PER_CONSOLE_OVERRIDE("MANUAL"),
    SMART_AUTO_MATCH("AUTO"),
    AUTO_FALLBACK("FALLBACK"),
    UNASSIGNED("MISSING")
}

@Immutable
data class EmulatorAssignment(
    val presetId: String? = null,
    val customPackage: String? = null,
    val retroArchCoreName: String? = null,
    val retroArchPackage: String? = null
) {
    val isAuto: Boolean
        get() = presetId.isNullOrBlank() &&
            customPackage.isNullOrBlank() &&
            retroArchCoreName.isNullOrBlank()

    companion object {
        val Auto = EmulatorAssignment()
    }
}

@Immutable
data class RomFormatInspection(
    val outerExtension: String,
    val innerZipExtension: String? = null,
    val effectiveExtension: String = innerZipExtension ?: outerExtension,
    val isArchive: Boolean = outerExtension in setOf("zip", "7z"),
    val isMultiDiscPlaylist: Boolean = outerExtension == "m3u",
    val isChd: Boolean = outerExtension == "chd"
)

@Immutable
data class ResolvedEmulatorTarget(
    val displayName: String,
    val packageName: String?,
    val activityName: String? = null,
    val preset: EmulatorPreset? = null,
    val retroArchCoreName: String? = null,
    val retroArchConfigPath: String? = null,
    val launchRecipe: EmulatorLaunchRecipe = EmulatorLaunchRecipe.GENERIC_VIEW,
    val resolutionSource: ResolutionSource = ResolutionSource.UNASSIGNED,
    val matchReason: String = "",
    val isInstalled: Boolean = false,
    val releasesSecondScreen: Boolean = false,
    val usedFallback: Boolean = false
) {
    val isManual: Boolean
        get() = resolutionSource == ResolutionSource.PER_GAME_OVERRIDE ||
            resolutionSource == ResolutionSource.PER_CONSOLE_OVERRIDE

    val isRetroArch: Boolean
        get() = !retroArchCoreName.isNullOrBlank() || launchRecipe == EmulatorLaunchRecipe.RETROARCH
}

/**
 * Pure, unit-testable smart ROM-to-emulator resolution engine:
 * - Inspects console folder, file extension, ZIP inner entry extension, and multi-disc (.m3u/.chd) cues
 * - Enforces override precedence: Per-Game Override -> Per-Console Override -> Smart Auto-Match
 * - Protects manual overrides across Auto-Scans while falling back gracefully if an assigned app is uninstalled
 */
object SmartEmulatorResolver {

    fun inspectRomFile(fileName: String, filePath: String? = null): RomFormatInspection {
        val outerExt = fileName.substringAfterLast('.', "").lowercase()
        var innerExt: String? = null

        if (outerExt == "zip" && !filePath.isNullOrBlank()) {
            val zipFileObj = File(filePath)
            if (zipFileObj.isFile && zipFileObj.canRead()) {
                innerExt = inspectZipInnerExtension(zipFileObj)
            }
        }

        val effective = innerExt ?: outerExt
        return RomFormatInspection(
            outerExtension = outerExt,
            innerZipExtension = innerExt,
            effectiveExtension = effective,
            isArchive = outerExt in setOf("zip", "7z"),
            isMultiDiscPlaylist = outerExt == "m3u",
            isChd = outerExt == "chd"
        )
    }

    internal fun inspectZipInnerExtension(zipFile: File): String? {
        return runCatching {
            ZipFile(zipFile).use { zf ->
                val entries = zf.entries()
                var scanned = 0
                while (entries.hasMoreElements() && scanned < 64) {
                    val entry = entries.nextElement()
                    scanned++
                    if (entry.isDirectory) continue
                    val entryName = entry.name.substringAfterLast('/')
                    if (ConsoleCatalog.isKnownBiosOrNonGameFile(entryName)) continue
                    val ext = entryName.substringAfterLast('.', "").lowercase()
                    if (ext.isNotBlank() && ext !in setOf("zip", "7z", "txt", "nfo", "xml", "json", "md", "diz")) {
                        return@use ext
                    }
                }
                null
            }
        }.getOrNull()
    }

    fun resolveForConsole(
        consoleSlug: String,
        consoleOverride: ConsoleOverrideEntity?,
        inventory: EmulatorInventorySnapshot,
        isDualScreenActive: Boolean = false
    ): ResolvedEmulatorTarget {
        val policy = SecondScreenLaunchPolicy.fromStorageKey(consoleOverride?.secondScreenMode)

        // 1. Explicit Per-Console Override (locked until user taps Reset to Auto)
        if (consoleOverride?.hasManualEmulatorOverride == true) {
            val manual = resolveAssignment(
                consoleSlug = consoleSlug,
                assignment = EmulatorAssignment(
                    presetId = consoleOverride.preferredPresetId,
                    customPackage = consoleOverride.customEmulatorPackage,
                    retroArchCoreName = consoleOverride.preferredRetroArchCore,
                    retroArchPackage = consoleOverride.preferredRetroArchPackage
                ),
                source = ResolutionSource.PER_CONSOLE_OVERRIDE,
                policy = policy,
                inventory = inventory
            )
            if (manual.isInstalled) return manual

            // Assigned app was uninstalled -> auto-fallback to best installed match
            val fallback = resolveSmartAuto(
                consoleSlug = consoleSlug,
                inspection = null,
                policy = policy,
                inventory = inventory,
                sourceOverride = ResolutionSource.AUTO_FALLBACK,
                usedFallback = true,
                isDualScreenActive = isDualScreenActive
            )
            return if (fallback.isInstalled) {
                fallback.copy(matchReason = "${manual.displayName} unavailable • Fallback to ${fallback.displayName}")
            } else {
                manual
            }
        }

        // 2. Smart Auto-Match for console
        return resolveSmartAuto(
            consoleSlug = consoleSlug,
            inspection = null,
            policy = policy,
            inventory = inventory,
            isDualScreenActive = isDualScreenActive
        )
    }

    fun resolveForGame(
        game: GameEntity,
        consoleOverride: ConsoleOverrideEntity?,
        inventory: EmulatorInventorySnapshot,
        inspectionOverride: RomFormatInspection? = null,
        isDualScreenActive: Boolean = false
    ): ResolvedEmulatorTarget {
        val inspection = inspectionOverride ?: inspectRomFile(game.fileName, game.filePath)
        val effectiveSecondScreenKey = game.secondScreenMode?.takeIf { it.isNotBlank() }
            ?: consoleOverride?.secondScreenMode
        val policy = SecondScreenLaunchPolicy.fromStorageKey(effectiveSecondScreenKey)

        // 1. Per-Game Override (highest precedence)
        if (game.hasManualEmulatorOverride) {
            val gameManual = resolveAssignment(
                consoleSlug = game.consoleSlug,
                assignment = EmulatorAssignment(
                    presetId = game.emulatorOverridePresetId,
                    customPackage = game.emulatorOverridePackage,
                    retroArchCoreName = game.emulatorOverrideCoreName,
                    retroArchPackage = game.emulatorOverrideRetroArchPackage
                ),
                source = ResolutionSource.PER_GAME_OVERRIDE,
                policy = policy,
                inventory = inventory
            )
            if (gameManual.isInstalled) return gameManual

            // Fallback cleanly to next best installed match
            val fallback = resolveSmartAuto(
                consoleSlug = game.consoleSlug,
                inspection = inspection,
                policy = policy,
                inventory = inventory,
                sourceOverride = ResolutionSource.AUTO_FALLBACK,
                usedFallback = true,
                isDualScreenActive = isDualScreenActive
            )
            return if (fallback.isInstalled) {
                fallback.copy(matchReason = "${gameManual.displayName} missing • Auto-fallback to ${fallback.displayName}")
            } else {
                gameManual
            }
        }

        // 2. Per-Console Override (second precedence)
        if (consoleOverride?.hasManualEmulatorOverride == true) {
            val consoleManual = resolveAssignment(
                consoleSlug = game.consoleSlug,
                assignment = EmulatorAssignment(
                    presetId = consoleOverride.preferredPresetId,
                    customPackage = consoleOverride.customEmulatorPackage,
                    retroArchCoreName = consoleOverride.preferredRetroArchCore,
                    retroArchPackage = consoleOverride.preferredRetroArchPackage
                ),
                source = ResolutionSource.PER_CONSOLE_OVERRIDE,
                policy = policy,
                inventory = inventory
            )
            if (consoleManual.isInstalled) return consoleManual

            val fallback = resolveSmartAuto(
                consoleSlug = game.consoleSlug,
                inspection = inspection,
                policy = policy,
                inventory = inventory,
                sourceOverride = ResolutionSource.AUTO_FALLBACK,
                usedFallback = true,
                isDualScreenActive = isDualScreenActive
            )
            return if (fallback.isInstalled) {
                fallback.copy(matchReason = "${consoleManual.displayName} missing • Auto-fallback to ${fallback.displayName}")
            } else {
                consoleManual
            }
        }

        // 3. Smart ROM-aware Auto-Match (console + extension + ZIP inner extension + .m3u/.chd)
        return resolveSmartAuto(
            consoleSlug = game.consoleSlug,
            inspection = inspection,
            policy = policy,
            inventory = inventory,
            isDualScreenActive = isDualScreenActive
        )
    }

    fun resolveSmartAuto(
        consoleSlug: String,
        inspection: RomFormatInspection?,
        policy: SecondScreenLaunchPolicy = SecondScreenLaunchPolicy.AUTO,
        inventory: EmulatorInventorySnapshot,
        sourceOverride: ResolutionSource = ResolutionSource.SMART_AUTO_MATCH,
        usedFallback: Boolean = false,
        isDualScreenActive: Boolean = false
    ): ResolvedEmulatorTarget {
        val system = ConsoleCatalog.getBySlug(consoleSlug)
        val presets = ConsoleCatalog.presetsForConsole(consoleSlug)
        val preferredRa = inventory.preferredRetroArch

        data class ScoredCandidate(
            val preset: EmulatorPreset,
            val score: Int,
            val resolvedPackage: String,
            val isDownloadedCore: Boolean,
            val reason: String
        )

        val candidates = mutableListOf<ScoredCandidate>()

        presets.forEach { preset ->
            if (preset.isRetroArchCore) {
                val raInstall = preferredRa ?: return@forEach
                val coreFile = preset.retroArchCoreName ?: return@forEach
                // Strict local-only rule: never auto-assign an undetected RetroArch core
                if (!inventory.isCoreDetected(coreFile)) return@forEach
                val coreEntry = inventory.detectedCores.firstOrNull {
                    it.coreFileName.equals(coreFile, ignoreCase = true)
                }

                var score = preset.priorityFor(consoleSlug) + 18
                val reasons = mutableListOf(
                    if (coreEntry?.isUserConfirmed == true) "Confirmed RA core" else "Detected RA core"
                )
                score += scoreForInspection(preset, inspection, reasons)

                candidates.add(
                    ScoredCandidate(
                        preset = preset,
                        score = score,
                        resolvedPackage = raInstall.variant.packageName,
                        isDownloadedCore = true,
                        reason = reasons.joinToString(" • ")
                    )
                )
            } else {
                val installedMatch = inventory.installedStandalone.firstOrNull { it.preset.id == preset.id }
                    ?: return@forEach
                var score = preset.priorityFor(consoleSlug)
                val reasons = mutableListOf("Installed standalone")
                if (isDualScreenActive && preset.isDualScreenFork) {
                    score += 14
                    reasons.add("Dual-screen fork")
                }
                score += scoreForInspection(preset, inspection, reasons)

                candidates.add(
                    ScoredCandidate(
                        preset = preset,
                        score = score,
                        resolvedPackage = installedMatch.installedPackageName,
                        isDownloadedCore = false,
                        reason = reasons.joinToString(" • ")
                    )
                )
            }
        }

        val winner = candidates.maxByOrNull { it.score }
        if (winner != null) {
            val isRa = winner.preset.isRetroArchCore
            val raInstall = if (isRa) inventory.retroArchInstallFor(winner.resolvedPackage) else null
            return ResolvedEmulatorTarget(
                displayName = winner.preset.displayName,
                packageName = winner.resolvedPackage,
                activityName = if (isRa) ConsoleCatalog.RETROARCH_ACTIVITY else winner.preset.activityName,
                preset = winner.preset,
                retroArchCoreName = winner.preset.retroArchCoreName,
                retroArchConfigPath = raInstall?.configFilePath,
                launchRecipe = winner.preset.launchRecipe,
                resolutionSource = sourceOverride,
                matchReason = winner.reason,
                isInstalled = true,
                releasesSecondScreen = resolveReleasesSecondScreen(policy, winner.preset, system?.isDualScreenNative == true),
                usedFallback = usedFallback
            )
        }

        return ResolvedEmulatorTarget(
            displayName = "Not Installed",
            packageName = null,
            preset = null,
            retroArchCoreName = null,
            launchRecipe = EmulatorLaunchRecipe.GENERIC_VIEW,
            resolutionSource = ResolutionSource.UNASSIGNED,
            matchReason = if (inventory.hasAnyRetroArch) {
                "No installed emulator or downloaded RetroArch core detected"
            } else {
                "No compatible emulator installed on this device"
            },
            isInstalled = false,
            releasesSecondScreen = resolveReleasesSecondScreen(policy, null, system?.isDualScreenNative == true),
            usedFallback = false
        )
    }

    private fun scoreForInspection(
        preset: EmulatorPreset,
        inspection: RomFormatInspection?,
        reasons: MutableList<String>
    ): Int {
        if (inspection == null) return 0
        var delta = 0

        if (inspection.isMultiDiscPlaylist) {
            if (preset.supportsMultiDiscM3u) {
                delta += 24
                reasons.add(".m3u multi-disc")
            } else {
                delta -= 35
            }
        } else if (inspection.isChd) {
            if (preset.supportsChd) {
                delta += 10
                reasons.add(".chd native")
            } else {
                delta -= 20
            }
        }

        val ext = inspection.effectiveExtension
        if (ext.isNotBlank()) {
            if (inspection.innerZipExtension != null) {
                reasons.add(".zip→.$ext")
            }
            if (preset.preferredExtensions.isNotEmpty() && ext in preset.preferredExtensions) {
                delta += 12
                if (!inspection.isMultiDiscPlaylist && !inspection.isChd && inspection.innerZipExtension == null) {
                    reasons.add(".$ext match")
                }
            } else if (preset.supportedExtensions.isNotEmpty() && ext !in preset.supportedExtensions) {
                delta -= 26
            }
        }
        return delta
    }

    private fun resolveAssignment(
        consoleSlug: String,
        assignment: EmulatorAssignment,
        source: ResolutionSource,
        policy: SecondScreenLaunchPolicy,
        inventory: EmulatorInventorySnapshot
    ): ResolvedEmulatorTarget {
        val system = ConsoleCatalog.getBySlug(consoleSlug)
        val preset = ConsoleCatalog.findPresetById(assignment.presetId)
            ?: ConsoleCatalog.findPresetByCoreFile(assignment.retroArchCoreName)
            ?: ConsoleCatalog.findPresetByPackage(assignment.customPackage)

        // Case A: Explicit RetroArch core override (built-in or custom .so filename)
        val coreName = assignment.retroArchCoreName?.takeIf { it.isNotBlank() }
            ?: preset?.retroArchCoreName
        if (!coreName.isNullOrBlank()) {
            val normalizedCore = EmulatorInventoryScanner.normalizeToAndroidCoreFilename(coreName)
            val raInstall = inventory.retroArchInstallFor(assignment.retroArchPackage)
            val coreEntry = inventory.detectedCores.firstOrNull {
                it.coreFileName.equals(normalizedCore, ignoreCase = true)
            }
            val isInstalled = raInstall != null && coreEntry != null
            val friendlyName = preset?.displayName
                ?: "RetroArch (${EmulatorInventoryScanner.formatCoreFriendlyName(normalizedCore)})"
            val variantTag = raInstall?.variant?.shortLabel?.let { " • $it" }.orEmpty()
            val reason = when {
                raInstall == null -> "RetroArch not installed"
                coreEntry == null -> "RetroArch core not detected locally"
                coreEntry.isUserConfirmed -> "Manual RA core • Confirmed by you$variantTag"
                else -> "Manual RA core$variantTag"
            }

            return ResolvedEmulatorTarget(
                displayName = friendlyName,
                packageName = raInstall?.variant?.packageName ?: assignment.retroArchPackage ?: "com.retroarch.aarch64",
                activityName = ConsoleCatalog.RETROARCH_ACTIVITY,
                preset = preset,
                retroArchCoreName = normalizedCore,
                retroArchConfigPath = raInstall?.configFilePath,
                launchRecipe = EmulatorLaunchRecipe.RETROARCH,
                resolutionSource = source,
                matchReason = reason,
                isInstalled = isInstalled,
                releasesSecondScreen = resolveReleasesSecondScreen(policy, preset, system?.isDualScreenNative == true)
            )
        }

        // Case B: Standalone preset override
        if (preset != null && !preset.isRetroArchCore) {
            val installedStandalone = inventory.installedStandalone.firstOrNull { it.preset.id == preset.id }
            val resolvedPkg = installedStandalone?.installedPackageName
                ?: assignment.customPackage
                ?: preset.packageName
            val isInstalled = installedStandalone != null || inventory.isPackageInstalled(resolvedPkg)
            return ResolvedEmulatorTarget(
                displayName = preset.displayName,
                packageName = resolvedPkg,
                activityName = preset.activityName,
                preset = preset,
                launchRecipe = preset.launchRecipe,
                resolutionSource = source,
                matchReason = "Manual standalone override",
                isInstalled = isInstalled,
                releasesSecondScreen = resolveReleasesSecondScreen(policy, preset, system?.isDualScreenNative == true)
            )
        }

        // Case C: Custom unlisted Android app package
        val customPkg = assignment.customPackage.orEmpty()
        val matchedApp = inventory.allInstalledApps.firstOrNull { it.packageName == customPkg }
        val isInstalled = matchedApp != null || inventory.isPackageInstalled(customPkg)
        return ResolvedEmulatorTarget(
            displayName = matchedApp?.label ?: customPkg.ifBlank { "Custom Emulator" },
            packageName = customPkg.takeIf { it.isNotBlank() },
            launchRecipe = EmulatorLaunchRecipe.GENERIC_VIEW,
            resolutionSource = source,
            matchReason = "Manual custom app",
            isInstalled = isInstalled,
            releasesSecondScreen = resolveReleasesSecondScreen(policy, null, system?.isDualScreenNative == true)
        )
    }

    fun resolveReleasesSecondScreen(
        policy: SecondScreenLaunchPolicy,
        preset: EmulatorPreset?,
        consoleIsDualScreenNative: Boolean
    ): Boolean = when (policy) {
        SecondScreenLaunchPolicy.RELEASE_SECOND_SCREEN -> true
        SecondScreenLaunchPolicy.KEEP_COMPANION_OVERLAY -> false
        SecondScreenLaunchPolicy.AUTO ->
            preset?.defaultReleasesSecondScreen == true || consoleIsDualScreenNative
    }
}
