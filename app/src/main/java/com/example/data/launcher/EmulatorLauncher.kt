package com.example.data.launcher

import android.annotation.SuppressLint
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import com.example.data.local.ConsoleOverrideEntity
import com.example.data.local.GameEntity
import com.example.data.scanner.InstalledAppInfo
import com.example.model.ConsoleCatalog
import com.example.model.EmulatorLaunchRecipe
import com.example.model.EmulatorPreset
import java.io.File

sealed class LaunchOutcome {
    data class Launched(
        val targetLabel: String,
        val targetPackage: String,
        val usedFallback: Boolean = false,
        val notice: String? = null
    ) : LaunchOutcome()

    data class MissingEmulator(
        val game: GameEntity,
        val recommendedPresets: List<EmulatorPreset>,
        val installedApps: List<InstalledAppInfo>,
        val missingReason: String = ""
    ) : LaunchOutcome()

    data class Error(val message: String) : LaunchOutcome()
}

/**
 * Direct-boot Android emulator launcher supporting RetroArch (64-bit, Play Store, 32-bit),
 * built-in per-emulator Android intent recipes, AYN Thor 2nd-screen release policy,
 * and automatic graceful fallback to FileProvider VIEW intents.
 */
class EmulatorLauncher(private val context: Context) {

    fun isPackageInstalled(packageName: String): Boolean {
        val pm = context.packageManager
        return pm.getLaunchIntentForPackage(packageName) != null ||
            runCatching { pm.getPackageInfo(packageName, 0) }.isSuccess
    }

    fun launchInstalledApp(
        packageName: String,
        displayLabel: String,
        onBeforeStartExternalApp: (targetPackage: String, releasesSecondScreen: Boolean) -> Unit
    ): LaunchOutcome {
        val launchIntent = context.packageManager.getLaunchIntentForPackage(packageName)?.apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        } ?: return LaunchOutcome.Error("App $displayLabel is no longer installed.")

        onBeforeStartExternalApp(packageName, false)
        return runCatching {
            context.startActivity(launchIntent)
            LaunchOutcome.Launched(displayLabel, packageName)
        }.getOrElse { e ->
            LaunchOutcome.Error("Failed to open $displayLabel: ${e.localizedMessage}")
        }
    }

    fun launchGame(
        game: GameEntity,
        consoleOverride: ConsoleOverrideEntity?,
        inventory: EmulatorInventorySnapshot,
        isDualScreenActive: Boolean = false,
        onBeforeStartExternalApp: (targetPackage: String, releasesSecondScreen: Boolean) -> Unit
    ): LaunchOutcome {
        val pm = context.packageManager

        if (game.isAndroidApp) {
            return launchInstalledApp(
                packageName = game.filePath,
                displayLabel = game.title,
                onBeforeStartExternalApp = onBeforeStartExternalApp
            )
        }

        val romFile = File(game.filePath)
        if (!romFile.exists()) {
            return LaunchOutcome.Error("ROM file missing at ${game.filePath}")
        }

        val resolved = SmartEmulatorResolver.resolveForGame(
            game = game,
            consoleOverride = consoleOverride,
            inventory = inventory,
            isDualScreenActive = isDualScreenActive
        )

        val targetPackage = resolved.packageName
        if (!resolved.isInstalled || targetPackage.isNullOrBlank() || !isPackageInstalled(targetPackage)) {
            return LaunchOutcome.MissingEmulator(
                game = game,
                recommendedPresets = ConsoleCatalog.presetsForConsole(game.consoleSlug),
                installedApps = inventory.allInstalledApps,
                missingReason = resolved.matchReason
            )
        }

        // Always attempt FileProvider URI first; gracefully fall back to file:// + raw path extras
        // if an unusual removable microSD mount point is outside FileProvider paths.
        val romUri: Uri = runCatching {
            FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                romFile
            )
        }.getOrElse {
            Uri.fromFile(romFile)
        }

        // Release secondary Presentation OR transition to persistent overlay BEFORE launching emulator
        onBeforeStartExternalApp(targetPackage, resolved.releasesSecondScreen)

        // 1. Try specialized direct-boot intent recipe first
        val recipeIntents = buildRecipeIntents(
            resolved = resolved,
            targetPackage = targetPackage,
            romFile = romFile,
            romUri = romUri
        )
        for (intent in recipeIntents) {
            if (runCatching { context.startActivity(intent) }.isSuccess) {
                return LaunchOutcome.Launched(
                    targetLabel = resolved.displayName,
                    targetPackage = targetPackage,
                    usedFallback = resolved.usedFallback,
                    notice = if (resolved.usedFallback) resolved.matchReason else null
                )
            }
        }

        // 2. Fallback: standard Android ACTION_VIEW with resolved URI + raw path extras
        val viewIntent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(romUri, "*/*")
            setPackage(targetPackage)
            putExtra("ROM", romFile.absolutePath)
            putExtra("path", romFile.absolutePath)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        if (runCatching { context.startActivity(viewIntent) }.isSuccess) {
            return LaunchOutcome.Launched(
                targetLabel = resolved.displayName,
                targetPackage = targetPackage,
                usedFallback = resolved.usedFallback,
                notice = if (resolved.usedFallback) resolved.matchReason else null
            )
        }

        // 3. Final fallback: target app's main launcher activity with raw ROM path extras
        val fallbackLaunch = pm.getLaunchIntentForPackage(targetPackage)?.apply {
            data = romUri
            putExtra("ROM", romFile.absolutePath)
            putExtra("path", romFile.absolutePath)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        return if (fallbackLaunch != null && runCatching { context.startActivity(fallbackLaunch) }.isSuccess) {
            LaunchOutcome.Launched(
                targetLabel = resolved.displayName,
                targetPackage = targetPackage,
                usedFallback = resolved.usedFallback,
                notice = if (resolved.usedFallback) resolved.matchReason else null
            )
        } else {
            LaunchOutcome.Error("Emulator ${resolved.displayName} could not open ${romFile.name}.")
        }
    }

    @SuppressLint("SdCardPath")
    private fun buildRecipeIntents(
        resolved: ResolvedEmulatorTarget,
        targetPackage: String,
        romFile: File,
        romUri: Uri
    ): List<Intent> {
        val baseFlags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION
        return when (resolved.launchRecipe) {
            EmulatorLaunchRecipe.RETROARCH -> {
                val coreName = resolved.retroArchCoreName ?: return emptyList()
                val cfgPath = resolved.retroArchConfigPath
                    ?: "/storage/emulated/0/Android/data/$targetPackage/files/retroarch.cfg"
                listOf(
                    Intent(Intent.ACTION_MAIN).apply {
                        component = ComponentName(targetPackage, ConsoleCatalog.RETROARCH_ACTIVITY)
                        putExtra("ROM", romFile.absolutePath)
                        putExtra("LIBRETRO", "/data/data/$targetPackage/cores/$coreName")
                        putExtra("CONFIGFILE", cfgPath)
                        putExtra("IME", "com.android.inputmethod.latin/.LatinIME")
                        addFlags(baseFlags)
                    }
                )
            }

            EmulatorLaunchRecipe.DOLPHIN -> listOf(
                Intent(Intent.ACTION_MAIN).apply {
                    component = ComponentName(targetPackage, "org.dolphinemu.dolphinemu.ui.main.MainActivity")
                    putExtra("AutoStartFile", romFile.absolutePath)
                    addFlags(baseFlags)
                },
                Intent(Intent.ACTION_VIEW).apply {
                    component = ComponentName(targetPackage, "org.dolphinemu.dolphinemu.activities.EmulationActivity")
                    putExtra("SelectedGame", romFile.absolutePath)
                    addFlags(baseFlags)
                }
            )

            EmulatorLaunchRecipe.NETHERSX2 -> listOf(
                Intent(Intent.ACTION_MAIN).apply {
                    component = ComponentName(targetPackage, "xyz.aethersx2.android.EmulationActivity")
                    putExtra("bootPath", romFile.absolutePath)
                    addFlags(baseFlags)
                }
            )

            EmulatorLaunchRecipe.DUCKSTATION -> listOf(
                Intent(Intent.ACTION_MAIN).apply {
                    component = ComponentName(targetPackage, "com.github.stenzek.duckstation.EmulationActivity")
                    putExtra("bootPath", romFile.absolutePath)
                    addFlags(baseFlags)
                }
            )

            EmulatorLaunchRecipe.PPSSPP -> listOf(
                Intent(Intent.ACTION_VIEW).apply {
                    component = ComponentName(targetPackage, "org.ppsspp.ppsspp.PpssppActivity")
                    setData(romUri)
                    putExtra("org.ppsspp.ppsspp.Shortcuts", romFile.absolutePath)
                    addFlags(baseFlags)
                }
            )

            EmulatorLaunchRecipe.CITRA_FAMILY -> listOf(
                Intent(Intent.ACTION_VIEW).apply {
                    component = ComponentName(targetPackage, "org.citra.citra_emu.activities.EmulationActivity")
                    putExtra("SelectedGame", romFile.absolutePath)
                    putExtra("GamePath", romFile.absolutePath)
                    setData(romUri)
                    addFlags(baseFlags)
                },
                Intent(Intent.ACTION_VIEW).apply {
                    setPackage(targetPackage)
                    setDataAndType(romUri, "*/*")
                    putExtra("GamePath", romFile.absolutePath)
                    addFlags(baseFlags)
                }
            )

            EmulatorLaunchRecipe.MELONDS -> listOf(
                Intent(Intent.ACTION_MAIN).apply {
                    component = ComponentName(targetPackage, "me.magnum.melonds.ui.emulator.EmulatorActivity")
                    putExtra("PATH", romFile.absolutePath)
                    addFlags(baseFlags)
                }
            )

            EmulatorLaunchRecipe.DRASTIC -> listOf(
                Intent(Intent.ACTION_MAIN).apply {
                    component = ComponentName(targetPackage, "com.dsemu.drastic.DraSticActivity")
                    putExtra("GAMEPATH", romFile.absolutePath)
                    addFlags(baseFlags)
                }
            )

            EmulatorLaunchRecipe.FLYCAST -> listOf(
                Intent(Intent.ACTION_VIEW).apply {
                    component = ComponentName(targetPackage, "com.flycast.emulator.MainActivity")
                    setData(romUri)
                    addFlags(baseFlags)
                }
            )

            EmulatorLaunchRecipe.REDREAM -> listOf(
                Intent(Intent.ACTION_VIEW).apply {
                    component = ComponentName(targetPackage, "io.recompiled.redream.MainActivity")
                    setData(romUri)
                    addFlags(baseFlags)
                }
            )

            EmulatorLaunchRecipe.M64PLUS_FZ -> listOf(
                Intent(Intent.ACTION_VIEW).apply {
                    setPackage(targetPackage)
                    setData(romUri)
                    putExtra("romPath", romFile.absolutePath)
                    addFlags(baseFlags)
                }
            )

            EmulatorLaunchRecipe.PIZZABOY -> listOf(
                Intent(Intent.ACTION_VIEW).apply {
                    setPackage(targetPackage)
                    setData(romUri)
                    putExtra("rom_path", romFile.absolutePath)
                    addFlags(baseFlags)
                }
            )

            EmulatorLaunchRecipe.YABA_SANSHIRO -> listOf(
                Intent(Intent.ACTION_VIEW).apply {
                    component = ComponentName(targetPackage, "org.uoyabause.android.Yabause")
                    putExtra("org.uoyabause.android.FileNameEx", romFile.absolutePath)
                    setData(romUri)
                    addFlags(baseFlags)
                }
            )

            EmulatorLaunchRecipe.SWITCH_FORK -> listOf(
                Intent(Intent.ACTION_VIEW).apply {
                    setPackage(targetPackage)
                    setDataAndType(romUri, "*/*")
                    addFlags(baseFlags)
                }
            )

            EmulatorLaunchRecipe.CEMU -> listOf(
                Intent(Intent.ACTION_VIEW).apply {
                    component = ComponentName(targetPackage, "info.cemu.cemu.emulation.EmulationActivity")
                    setDataAndType(romUri, "*/*")
                    addFlags(baseFlags)
                },
                Intent(Intent.ACTION_VIEW).apply {
                    setPackage(targetPackage)
                    setDataAndType(romUri, "*/*")
                    addFlags(baseFlags)
                }
            )

            EmulatorLaunchRecipe.VITA3K -> listOf(
                Intent(Intent.ACTION_VIEW).apply {
                    setPackage(targetPackage)
                    setDataAndType(romUri, "*/*")
                    addFlags(baseFlags)
                }
            )

            EmulatorLaunchRecipe.GENERIC_VIEW -> emptyList()
        }
    }
}
