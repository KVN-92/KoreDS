package com.example.feature.emulator

import androidx.compose.runtime.Immutable
import com.example.data.launcher.EmulatorInventorySnapshot
import com.example.data.launcher.ResolvedEmulatorTarget
import com.example.data.launcher.SmartEmulatorResolver
import com.example.data.local.ConsoleOverrideEntity
import com.example.data.local.GameEntity
import com.example.model.ConsoleCatalog
import com.example.model.ConsoleSystem
import com.example.model.SecondScreenLaunchPolicy

enum class EmulatorManagerFilter(val label: String) {
    ALL("All"),
    NEEDS_EMULATOR("Needs Emulator"),
    MANUAL_OVERRIDES("Manual")
}

enum class EmulatorManagerShortcut {
    RESET_FOCUSED_TO_AUTO,
    SECONDARY_ACTION_Y,
    JUMP_TO_ACTION_BAR
}

@Immutable
data class ConsoleEmulatorRowSummary(
    val system: ConsoleSystem,
    val resolved: ResolvedEmulatorTarget,
    val consoleOverride: ConsoleOverrideEntity?,
    val secondScreenPolicy: SecondScreenLaunchPolicy,
    val gameCount: Int,
    val installedMatchCount: Int,
    val perGameOverrides: List<GameEntity>
) {
    val hasAnyManualOverride: Boolean
        get() = (consoleOverride?.hasManualEmulatorOverride == true) || perGameOverrides.isNotEmpty()
}

@Immutable
data class ManufacturerConsoleSection(
    val manufacturer: String,
    val rows: List<ConsoleEmulatorRowSummary>
)

@Immutable
data class DynamicLegendHint(
    val keyLabel: String,
    val actionLabel: String
)

/**
 * Pure domain helpers for manufacturer-grouped Emulator Manager rows, filter pills,
 * wrap-around D-pad index cycling, and filter tab cycling.
 */
object EmulatorManagerDomain {

    fun buildAllConsoleRows(
        allGames: List<GameEntity>,
        overrides: Map<String, ConsoleOverrideEntity>,
        inventory: EmulatorInventorySnapshot,
        isDualScreenActive: Boolean = false
    ): List<ConsoleEmulatorRowSummary> {
        val gamesByConsole = allGames
            .filter { !it.isAndroidApp }
            .groupBy { it.consoleSlug }

        return ConsoleCatalog.supportedRomSystems.mapNotNull { system ->
            val consoleGames = gamesByConsole[system.slug].orEmpty()
            if (consoleGames.isEmpty()) {
                null
            } else {
                val ov = overrides[system.slug]
                val resolved = SmartEmulatorResolver.resolveForConsole(
                    consoleSlug = system.slug,
                    consoleOverride = ov,
                    inventory = inventory,
                    isDualScreenActive = isDualScreenActive
                )
                val customGames = consoleGames.filter { it.hasManualEmulatorOverride }
                ConsoleEmulatorRowSummary(
                    system = system,
                    resolved = resolved,
                    consoleOverride = ov,
                    secondScreenPolicy = SecondScreenLaunchPolicy.fromStorageKey(ov?.secondScreenMode),
                    gameCount = consoleGames.size,
                    installedMatchCount = inventory.installedCountForConsole(system.slug),
                    perGameOverrides = customGames
                )
            }
        }
    }

    fun filterRows(
        allRows: List<ConsoleEmulatorRowSummary>,
        filter: EmulatorManagerFilter
    ): List<ConsoleEmulatorRowSummary> = when (filter) {
        EmulatorManagerFilter.ALL -> allRows
        EmulatorManagerFilter.NEEDS_EMULATOR -> allRows.filter { !it.resolved.isInstalled }
        EmulatorManagerFilter.MANUAL_OVERRIDES -> allRows.filter { it.hasAnyManualOverride }
    }

    fun groupByManufacturer(
        rows: List<ConsoleEmulatorRowSummary>
    ): List<ManufacturerConsoleSection> {
        val byMfg = rows.groupBy { it.system.manufacturer }
        val orderedManufacturers = ConsoleCatalog.manufacturerOrder +
            byMfg.keys.filter { it !in ConsoleCatalog.manufacturerOrder }.sorted()
        return orderedManufacturers.mapNotNull { mfg ->
            val groupRows = byMfg[mfg].orEmpty()
            if (groupRows.isEmpty()) null
            else ManufacturerConsoleSection(manufacturer = mfg, rows = groupRows)
        }
    }

    fun cycleFilter(current: EmulatorManagerFilter, delta: Int): EmulatorManagerFilter {
        val entries = EmulatorManagerFilter.entries
        val nextIdx = (entries.indexOf(current) + delta).mod(entries.size)
        return entries[nextIdx]
    }

    fun wrapIndex(currentIndex: Int, delta: Int, count: Int): Int {
        if (count <= 0) return -1
        return (currentIndex + delta).mod(count)
    }

    fun filterCount(
        allRows: List<ConsoleEmulatorRowSummary>,
        filter: EmulatorManagerFilter
    ): Int = filterRows(allRows, filter).size
}
