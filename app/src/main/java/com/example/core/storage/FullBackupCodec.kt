package com.example.core.storage

import com.example.data.launcher.PortableConsoleEmulatorRule
import com.example.data.local.CollectionEntity
import com.example.data.local.CollectionGameCrossRef
import com.example.data.local.ConsoleOverrideEntity
import com.example.data.local.DisplayMode
import com.example.data.local.FaceButtonLayout
import com.example.data.local.GameCompanionProfileEntity
import com.example.data.local.GameEntity
import com.example.data.local.GridDensity
import com.example.data.local.LandscapeTopBarMode
import com.example.data.local.UserSettings
import com.example.system.AppRefreshRate
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

@JsonClass(generateAdapter = true)
data class PortableNonSecretSettings(
    val displayMode: String = DisplayMode.AUTO.name,
    val swapPrimaryAndSecondaryScreens: Boolean = false,
    val appRefreshRate: String = AppRefreshRate.HZ_60.name,
    val gridDensity: String = GridDensity.COZY.name,
    val buttonLayout: String = FaceButtonLayout.NINTENDO.name,
    val focusHapticsEnabled: Boolean = true,
    val persistentSecondaryOverlay: Boolean = true,
    val autoGamingDnd: Boolean = false,
    val showCompanionTicker: Boolean = true,
    val hideEmptyConsoles: Boolean = true,
    val showHiddenGames: Boolean = false,
    val companionOledDimSeconds: Int = 120,
    val analogDeadzone: Float = 0.25f,
    val smoothRepeatScroll: Boolean = true,
    val uiSoundsEnabled: Boolean = true,
    val landscapeTopBarMode: String = LandscapeTopBarMode.AUTO.name,
    val immersiveMode: Boolean = true,
    val swapPhysicalAbSignals: Boolean = true,
    val showAppsPage: Boolean = true,
    val showCloudPage: Boolean = true,
    val showTrophiesPage: Boolean = true,
    val showDownloadsPage: Boolean = true,
    val hiddenAndroidPackages: List<String> = emptyList(),
    val walkthroughSearchEngine: String = "GOOGLE",
    val companionRaAutoRefresh: Boolean = false,
    val speedrunShowCentiseconds: Boolean = true,
    val speedrunSplitHaptics: Boolean = true,
    val workspaceRootPath: String? = null,
    val useCustomRomsPath: Boolean? = null,
    val customRomsPath: String? = null,
    val useCustomMediaPath: Boolean? = null,
    val customMediaPath: String? = null,
    val useSecondaryRomsPath: Boolean? = null,
    val secondaryRomsPath: String? = null,
    val homeHubConfigJson: String? = null,
    val dualScreenBrightnessSplit: Boolean = false,
    val topScreenBrightness: Int = 180,
    val bottomScreenBrightness: Int = 180,
    val consoleBackdropStyle: String = com.example.data.local.ConsoleBackdropStyle.SILK_WAVES.name,
    val consoleSoundPack: String = com.example.data.local.ConsoleSoundPack.TACTILE_CONSOLE.name
)

@JsonClass(generateAdapter = true)
data class PortableGameBackupRecord(
    val consoleSlug: String = "",
    val fileName: String = "",
    val customTitle: String? = null,
    val isFavorite: Boolean = false,
    val isHidden: Boolean = false,
    val totalPlayTimeMs: Long = 0L,
    val launchCount: Int = 0,
    val lastPlayedAt: Long? = null,
    val secondScreenMode: String? = null,
    val romMd5Hash: String? = null,
    val raGameId: Int? = null,
    val emulatorOverridePackage: String? = null,
    val emulatorOverridePresetId: String? = null,
    val emulatorOverrideCoreName: String? = null,
    val emulatorOverrideRetroArchPackage: String? = null
)

@JsonClass(generateAdapter = true)
data class PortableCollectionBackup(
    val id: String = "",
    val name: String = "",
    val accentColorHex: Long = 0xFF00E5FF,
    val createdAt: Long = 0L,
    val gameKeys: List<String> = emptyList()
)

@JsonClass(generateAdapter = true)
data class PortableCompanionProfileBackup(
    val gameKey: String = "",
    val enabledWidgetsCsv: String = "",
    val notesText: String = "",
    val checklistJson: String = "[]",
    val pinnedAchievementIdsCsv: String = "",
    val pinnedAppPackagesCsv: String = "",
    val speedrunSplitsJson: String = "[]",
    val speedrunPbMs: Long? = null,
    val speedrunAttempts: Int = 0
)

@JsonClass(generateAdapter = true)
data class PortableFullBackup(
    val schemaVersion: Int = 2,
    val exportedAtMs: Long = 0L,
    val settings: PortableNonSecretSettings = PortableNonSecretSettings(),
    val consoleOverrides: List<PortableConsoleEmulatorRule> = emptyList(),
    val collections: List<PortableCollectionBackup> = emptyList(),
    val games: List<PortableGameBackupRecord> = emptyList(),
    val pinnedAndroidPackages: List<String> = emptyList(),
    val companionProfiles: List<PortableCompanionProfileBackup> = emptyList()
)

/**
 * Full portable JSON backup & restore codec (`<KoreDS Root>/koreds_backup.json`).
 * Deliberately excludes API keys and OAuth tokens, and keys per-game metadata by
 * `(consoleSlug, fileName)` so backups remain portable across microSD volume ID swaps.
 */
object FullBackupCodec {

    const val BACKUP_FILE_NAME = "koreds_backup.json"

    private val moshi: Moshi = Moshi.Builder().build()
    private val adapter = moshi.adapter(PortableFullBackup::class.java).indent("  ")

    fun backupFileForRoot(workspaceRootPath: String): File =
        File(workspaceRootPath.trim(), BACKUP_FILE_NAME)

    fun gamePortableKey(consoleSlug: String, fileName: String): String =
        "${consoleSlug.trim().lowercase()}::${fileName.trim().lowercase()}"

    fun serialize(
        settings: UserSettings,
        consoleOverrides: List<ConsoleOverrideEntity>,
        games: List<GameEntity>,
        collections: List<CollectionEntity>,
        collectionRefs: List<CollectionGameCrossRef>,
        companionProfiles: List<GameCompanionProfileEntity> = emptyList(),
        exportedAtMs: Long = System.currentTimeMillis()
    ): String {
        val gameById = games.associateBy { it.id }
        val refsByCollection = collectionRefs.groupBy { it.collectionId }

        val portableSettings = PortableNonSecretSettings(
            displayMode = settings.displayMode.name,
            swapPrimaryAndSecondaryScreens = settings.swapPrimaryAndSecondaryScreens,
            appRefreshRate = settings.appRefreshRate.name,
            gridDensity = settings.gridDensity.name,
            buttonLayout = settings.buttonLayout.name,
            focusHapticsEnabled = settings.focusHapticsEnabled,
            persistentSecondaryOverlay = settings.persistentSecondaryOverlay,
            autoGamingDnd = settings.autoGamingDnd,
            showCompanionTicker = settings.showCompanionTicker,
            hideEmptyConsoles = settings.hideEmptyConsoles,
            showHiddenGames = settings.showHiddenGames,
            companionOledDimSeconds = settings.companionOledDimSeconds,
            analogDeadzone = settings.analogDeadzone,
            smoothRepeatScroll = settings.smoothRepeatScroll,
            uiSoundsEnabled = settings.uiSoundsEnabled,
            landscapeTopBarMode = settings.landscapeTopBarMode.name,
            immersiveMode = settings.immersiveMode,
            swapPhysicalAbSignals = settings.swapPhysicalAbSignals,
            showAppsPage = settings.showAppsPage,
            showCloudPage = settings.showCloudPage,
            showTrophiesPage = settings.showTrophiesPage,
            showDownloadsPage = settings.showDownloadsPage,
            hiddenAndroidPackages = settings.hiddenAndroidPackages
                .map { it.trim() }
                .filter { it.isNotBlank() }
                .distinct()
                .sorted(),
            walkthroughSearchEngine = settings.walkthroughSearchEngine,
            companionRaAutoRefresh = settings.companionRaAutoRefresh,
            speedrunShowCentiseconds = settings.speedrunShowCentiseconds,
            speedrunSplitHaptics = settings.speedrunSplitHaptics,
            workspaceRootPath = settings.workspaceRootPath,
            useCustomRomsPath = settings.useCustomRomsPath,
            customRomsPath = settings.rootRomsPath,
            useCustomMediaPath = settings.useCustomMediaPath,
            customMediaPath = settings.customMediaPath,
            useSecondaryRomsPath = settings.useSecondaryRomsPath,
            secondaryRomsPath = settings.secondaryRomsPath,
            homeHubConfigJson = settings.homeHubConfigJson.takeIf { it.isNotBlank() },
            dualScreenBrightnessSplit = settings.dualScreenBrightnessSplit,
            topScreenBrightness = settings.topScreenBrightness,
            bottomScreenBrightness = settings.bottomScreenBrightness,
            consoleBackdropStyle = settings.consoleBackdropStyle.name,
            consoleSoundPack = settings.consoleSoundPack.name
        )

        val portableConsoles = consoleOverrides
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

        val portableCollections = collections.map { coll ->
            val keys = refsByCollection[coll.id].orEmpty()
                .mapNotNull { ref -> gameById[ref.gameId] }
                .map { g -> gamePortableKey(g.consoleSlug, g.fileName) }
                .distinct()
            PortableCollectionBackup(
                id = coll.id,
                name = coll.name,
                accentColorHex = coll.accentColorHex,
                createdAt = coll.createdAt,
                gameKeys = keys
            )
        }

        val portableGames = games
            .filter { g ->
                g.isAndroidApp ||
                    g.isFavorite ||
                    g.isHidden ||
                    !g.customTitle.isNullOrBlank() ||
                    g.totalPlayTimeMs > 0L ||
                    g.launchCount > 0 ||
                    g.hasManualEmulatorOverride ||
                    !g.secondScreenMode.isNullOrBlank() ||
                    !g.romMd5Hash.isNullOrBlank() ||
                    g.raGameId != null
            }
            .sortedWith(compareBy<GameEntity> { it.consoleSlug }.thenBy { it.fileName.lowercase() })
            .map { g ->
                PortableGameBackupRecord(
                    consoleSlug = g.consoleSlug,
                    fileName = g.fileName,
                    customTitle = g.customTitle,
                    isFavorite = g.isFavorite,
                    isHidden = g.isHidden,
                    totalPlayTimeMs = g.totalPlayTimeMs,
                    launchCount = g.launchCount,
                    lastPlayedAt = g.lastPlayedAt,
                    secondScreenMode = g.secondScreenMode,
                    romMd5Hash = g.romMd5Hash,
                    raGameId = g.raGameId,
                    emulatorOverridePackage = g.emulatorOverridePackage,
                    emulatorOverridePresetId = g.emulatorOverridePresetId,
                    emulatorOverrideCoreName = g.emulatorOverrideCoreName,
                    emulatorOverrideRetroArchPackage = g.emulatorOverrideRetroArchPackage
                )
            }

        val pinnedPackages = games
            .filter { it.isAndroidApp }
            .map { it.filePath.trim() }
            .filter { it.isNotBlank() }
            .distinct()
            .sorted()

        val portableCompanionProfiles = companionProfiles
            .mapNotNull { prof ->
                val game = gameById[prof.gameId] ?: return@mapNotNull null
                PortableCompanionProfileBackup(
                    gameKey = gamePortableKey(game.consoleSlug, game.fileName),
                    enabledWidgetsCsv = prof.enabledWidgetsCsv,
                    notesText = prof.notesText,
                    checklistJson = prof.checklistJson,
                    pinnedAchievementIdsCsv = prof.pinnedAchievementIdsCsv,
                    pinnedAppPackagesCsv = prof.pinnedAppPackagesCsv,
                    speedrunSplitsJson = prof.speedrunSplitsJson,
                    speedrunPbMs = prof.speedrunPbMs,
                    speedrunAttempts = prof.speedrunAttempts
                )
            }
            .sortedBy { it.gameKey }

        return adapter.toJson(
            PortableFullBackup(
                schemaVersion = 2,
                exportedAtMs = exportedAtMs,
                settings = portableSettings,
                consoleOverrides = portableConsoles,
                collections = portableCollections,
                games = portableGames,
                pinnedAndroidPackages = pinnedPackages,
                companionProfiles = portableCompanionProfiles
            )
        )
    }

    fun deserialize(rawJson: String): PortableFullBackup {
        val decoded = requireNotNull(adapter.fromJson(rawJson)) {
            "Invalid koreds_backup.json payload"
        }
        return decoded.copy(
            consoleOverrides = decoded.consoleOverrides.filter { it.consoleSlug.isNotBlank() },
            collections = decoded.collections.filter { it.id.isNotBlank() && it.name.isNotBlank() },
            games = decoded.games.filter { it.consoleSlug.isNotBlank() && it.fileName.isNotBlank() },
            pinnedAndroidPackages = decoded.pinnedAndroidPackages
                .map { it.trim() }
                .filter { it.isNotBlank() }
                .distinct(),
            companionProfiles = decoded.companionProfiles.filter { it.gameKey.isNotBlank() }
        )
    }

    suspend fun exportToWorkspace(
        workspaceRootPath: String,
        settings: UserSettings,
        consoleOverrides: List<ConsoleOverrideEntity>,
        games: List<GameEntity>,
        collections: List<CollectionEntity>,
        collectionRefs: List<CollectionGameCrossRef>,
        companionProfiles: List<GameCompanionProfileEntity> = emptyList()
    ): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            val root = File(workspaceRootPath.trim())
            if (!root.exists()) root.mkdirs()
            val file = backupFileForRoot(workspaceRootPath)
            file.writeText(
                serialize(
                    settings = settings,
                    consoleOverrides = consoleOverrides,
                    games = games,
                    collections = collections,
                    collectionRefs = collectionRefs,
                    companionProfiles = companionProfiles
                )
            )
            file
        }
    }

    suspend fun importFromWorkspace(workspaceRootPath: String): Result<PortableFullBackup> =
        withContext(Dispatchers.IO) {
            runCatching {
                val file = backupFileForRoot(workspaceRootPath)
                require(file.isFile && file.canRead()) {
                    "No koreds_backup.json found at ${file.absolutePath}"
                }
                deserialize(file.readText())
            }
        }
}
