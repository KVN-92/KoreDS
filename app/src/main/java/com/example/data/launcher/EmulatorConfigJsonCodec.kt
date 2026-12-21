package com.example.data.launcher

import com.example.data.local.ConsoleOverrideEntity
import com.example.data.local.GameEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import java.io.File

@JsonClass(generateAdapter = true)
data class PortableConsoleEmulatorRule(
    val consoleSlug: String = "",
    val preferredPresetId: String? = null,
    val customEmulatorPackage: String? = null,
    val preferredRetroArchCore: String? = null,
    val preferredRetroArchPackage: String? = null,
    val secondScreenMode: String? = null
)

@JsonClass(generateAdapter = true)
data class PortableGameEmulatorRule(
    val consoleSlug: String = "",
    val fileName: String = "",
    val emulatorOverridePackage: String? = null,
    val emulatorOverridePresetId: String? = null,
    val emulatorOverrideCoreName: String? = null,
    val emulatorOverrideRetroArchPackage: String? = null
)

@JsonClass(generateAdapter = true)
data class PortableEmulatorConfig(
    val schemaVersion: Int = 1,
    val exportedAtMs: Long = 0L,
    @Json(name = "consoleOverrides")
    val consoleRules: List<PortableConsoleEmulatorRule> = emptyList(),
    @Json(name = "gameOverrides")
    val gameRules: List<PortableGameEmulatorRule> = emptyList()
)

/**
 * Exports and imports all console overrides, per-game overrides, RetroArch core selections,
 * and AYN Thor 2nd-screen policies as a single human-readable `<KoreDS Root>/emulators.json`.
 */
object EmulatorConfigJsonCodec {

    const val CONFIG_FILE_NAME = "emulators.json"

    private val moshi: Moshi = Moshi.Builder().build()
    private val configAdapter = moshi.adapter(PortableEmulatorConfig::class.java).indent("  ")

    fun configFileForRoot(workspaceRootPath: String): File =
        File(workspaceRootPath.trim(), CONFIG_FILE_NAME)

    fun serialize(
        consoleOverrides: List<ConsoleOverrideEntity>,
        gamesWithOverrides: List<GameEntity>,
        exportedAtMs: Long = System.currentTimeMillis()
    ): String {
        val consoleRules = consoleOverrides
            .filter { it.hasManualEmulatorOverride || !it.secondScreenMode.isNullOrBlank() }
            .sortedBy { it.consoleSlug }
            .map { ov ->
                PortableConsoleEmulatorRule(
                    consoleSlug = ov.consoleSlug,
                    preferredPresetId = ov.preferredPresetId,
                    customEmulatorPackage = ov.customEmulatorPackage,
                    preferredRetroArchCore = ov.preferredRetroArchCore,
                    preferredRetroArchPackage = ov.preferredRetroArchPackage,
                    secondScreenMode = ov.secondScreenMode
                )
            }

        val gameRules = gamesWithOverrides
            .filter { !it.isAndroidApp && it.hasManualEmulatorOverride }
            .sortedWith(compareBy<GameEntity> { it.consoleSlug }.thenBy { it.fileName.lowercase() })
            .map { g ->
                PortableGameEmulatorRule(
                    consoleSlug = g.consoleSlug,
                    fileName = g.fileName,
                    emulatorOverridePackage = g.emulatorOverridePackage,
                    emulatorOverridePresetId = g.emulatorOverridePresetId,
                    emulatorOverrideCoreName = g.emulatorOverrideCoreName,
                    emulatorOverrideRetroArchPackage = g.emulatorOverrideRetroArchPackage
                )
            }

        val config = PortableEmulatorConfig(
            schemaVersion = 1,
            exportedAtMs = exportedAtMs,
            consoleRules = consoleRules,
            gameRules = gameRules
        )
        return configAdapter.toJson(config)
    }

    fun deserialize(rawJson: String): PortableEmulatorConfig {
        val decoded = requireNotNull(configAdapter.fromJson(rawJson)) {
            "Invalid emulators.json payload"
        }
        return decoded.copy(
            consoleRules = decoded.consoleRules
                .filter { it.consoleSlug.isNotBlank() }
                .map { it.copy(consoleSlug = it.consoleSlug.trim().lowercase()) },
            gameRules = decoded.gameRules
                .filter { it.consoleSlug.isNotBlank() && it.fileName.isNotBlank() }
                .map {
                    it.copy(
                        consoleSlug = it.consoleSlug.trim().lowercase(),
                        fileName = it.fileName.trim()
                    )
                }
        )
    }

    suspend fun exportToWorkspace(
        workspaceRootPath: String,
        consoleOverrides: List<ConsoleOverrideEntity>,
        gamesWithOverrides: List<GameEntity>
    ): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            val rootDir = File(workspaceRootPath.trim())
            if (!rootDir.exists()) rootDir.mkdirs()
            val targetFile = configFileForRoot(workspaceRootPath)
            val payload = serialize(consoleOverrides, gamesWithOverrides)
            targetFile.writeText(payload)
            targetFile
        }
    }

    suspend fun importFromWorkspace(workspaceRootPath: String): Result<PortableEmulatorConfig> =
        withContext(Dispatchers.IO) {
            runCatching {
                val sourceFile = configFileForRoot(workspaceRootPath)
                require(sourceFile.isFile && sourceFile.canRead()) {
                    "No emulators.json found at ${sourceFile.absolutePath}"
                }
                deserialize(sourceFile.readText())
            }
        }
}
