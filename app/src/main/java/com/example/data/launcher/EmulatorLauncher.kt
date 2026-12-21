package com.example.data.launcher

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import com.example.data.local.ConsoleOverrideEntity
import com.example.data.local.GameEntity
import com.example.data.scanner.InstalledAppInfo
import com.example.model.ConsoleCatalog
import com.example.model.EmulatorPreset
import java.io.File

sealed class LaunchOutcome {
    data class Launched(val targetLabel: String) : LaunchOutcome()
    data class MissingEmulator(
        val game: GameEntity,
        val recommendedPresets: List<EmulatorPreset>,
        val installedApps: List<InstalledAppInfo>
    ) : LaunchOutcome()
    data class Error(val message: String) : LaunchOutcome()
}

class EmulatorLauncher(private val context: Context) {

    fun isPackageInstalled(packageName: String): Boolean {
        val pm = context.packageManager
        return pm.getLaunchIntentForPackage(packageName) != null ||
            runCatching { pm.getPackageInfo(packageName, 0) }.isSuccess
    }

    fun launchGame(
        game: GameEntity,
        consoleOverride: ConsoleOverrideEntity?,
        installedAppsSnapshot: List<InstalledAppInfo>,
        onReleaseSecondaryDisplay: () -> Unit
    ): LaunchOutcome {
        val pm = context.packageManager

        if (game.isAndroidApp) {
            val launchIntent = pm.getLaunchIntentForPackage(game.filePath)?.apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            } ?: return LaunchOutcome.Error("App ${game.title} is no longer installed.")

            onReleaseSecondaryDisplay()
            return runCatching {
                context.startActivity(launchIntent)
                LaunchOutcome.Launched(game.title)
            }.getOrElse { e ->
                LaunchOutcome.Error("Failed to open ${game.title}: ${e.localizedMessage}")
            }
        }

        val romFile = File(game.filePath)
        if (!romFile.exists()) {
            return LaunchOutcome.Error("ROM file missing at ${game.filePath}")
        }

        val presets = ConsoleCatalog.presetsForConsole(game.consoleSlug)

        // Resolve assigned emulator package or installed preset
        val targetPreset: EmulatorPreset? = when {
            !game.emulatorOverridePackage.isNullOrBlank() -> null
            !consoleOverride?.preferredPresetId.isNullOrBlank() ->
                presets.firstOrNull { it.id == consoleOverride?.preferredPresetId && isPackageInstalled(it.packageName) }
            else -> presets.firstOrNull { isPackageInstalled(it.packageName) }
        }

        val targetPackage: String? = when {
            !game.emulatorOverridePackage.isNullOrBlank() && isPackageInstalled(game.emulatorOverridePackage) ->
                game.emulatorOverridePackage
            targetPreset != null -> targetPreset.packageName
            !consoleOverride?.customEmulatorPackage.isNullOrBlank() &&
                isPackageInstalled(consoleOverride!!.customEmulatorPackage!!) ->
                consoleOverride.customEmulatorPackage
            else -> null
        }

        if (targetPackage == null) {
            return LaunchOutcome.MissingEmulator(
                game = game,
                recommendedPresets = presets,
                installedApps = installedAppsSnapshot
            )
        }

        val romUri = runCatching {
            FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                romFile
            )
        }.getOrElse { e ->
            return LaunchOutcome.Error("Unable to expose ROM URI: ${e.localizedMessage}")
        }

        // Release secondary Presentation window BEFORE launching emulator so DS/3DS emulators claim bottom screen
        onReleaseSecondaryDisplay()

        if (targetPreset?.retroArchCoreName != null && targetPreset.activityName != null) {
            val retroIntent = Intent(Intent.ACTION_MAIN).apply {
                component = ComponentName(targetPreset.packageName, targetPreset.activityName)
                putExtra("ROM", romFile.absolutePath)
                putExtra("LIBRETRO", "/data/data/${targetPreset.packageName}/cores/${targetPreset.retroArchCoreName}")
                putExtra("CONFIGFILE", "/storage/emulated/0/Android/data/${targetPreset.packageName}/files/retroarch.cfg")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val started = runCatching { context.startActivity(retroIntent) }.isSuccess
            if (started) {
                return LaunchOutcome.Launched(targetPreset.displayName)
            }
        }

        val viewIntent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(romUri, "*/*")
            setPackage(targetPackage)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }

        val startedView = runCatching { context.startActivity(viewIntent) }.isSuccess
        if (startedView) {
            return LaunchOutcome.Launched(targetPreset?.displayName ?: targetPackage)
        }

        // Fallback to target emulator's main launch intent with data extra
        val fallbackLaunch = pm.getLaunchIntentForPackage(targetPackage)?.apply {
            data = romUri
            putExtra("ROM", romFile.absolutePath)
            putExtra("path", romFile.absolutePath)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        return if (fallbackLaunch != null && runCatching { context.startActivity(fallbackLaunch) }.isSuccess) {
            LaunchOutcome.Launched(targetPreset?.displayName ?: targetPackage)
        } else {
            LaunchOutcome.Error("Emulator $targetPackage could not open ${romFile.name}.")
        }
    }
}
