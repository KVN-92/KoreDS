package com.example.data.local

import android.content.Context
import android.os.Environment
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.core.storage.KoreWorkspaceManager
import com.example.system.AppRefreshRate
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.io.File

private val Context.koreDataStore by preferencesDataStore(name = "koreds_settings")

enum class DisplayMode {
    AUTO,
    SINGLE_SCREEN,
    DUAL_SCREEN
}

enum class FaceButtonLayout {
    NINTENDO,
    AYN,
    XBOX;

    val isNintendoLike: Boolean
        get() = this == NINTENDO || this == AYN
}

enum class RommAuthMode {
    OAUTH,
    API_TOKEN
}

enum class GridDensity {
    COMPACT,
    COZY,
    SPACIOUS
}

enum class LandscapeTopBarMode(val label: String) {
    AUTO("Auto"),
    ALWAYS_HOVER("Always Hover"),
    ALWAYS_AUTO_HIDE("Always Auto-Hide")
}

enum class OsThemeAccent(val id: String, val label: String, val colorHex: Long) {
    CYAN("cyan", "Cyan", 0xFF00E5FF),
    LAVENDER("lavender", "Lavender", 0xFFC084FC),
    INDIGO("indigo", "Indigo", 0xFF818CF8),
    EMERALD("emerald", "Emerald", 0xFF10B981),
    GOLD("gold", "Gold", 0xFFFFB800),
    CRIMSON("crimson", "Crimson", 0xFFFF4D6D)
}

enum class ConsoleBackdropStyle(val id: String, val label: String, val subtitle: String) {
    SILK_WAVES("silk_waves", "Silk Waves", "Flowing translucent light ribbons"),
    AMBIENT_GLOW("ambient_glow", "Ambient Glow", "Drifting atmospheric light blooms"),
    DOT_MATRIX("dot_matrix", "Dot Matrix", "Precision hardware dot-grid texture"),
    PURE_OLED("pure_oled", "Pure OLED", "Deep AMOLED black with art bloom")
}

enum class ConsoleSoundPack(val id: String, val label: String, val subtitle: String) {
    TACTILE_CONSOLE("tactile_console", "Tactile Console", "Warm Switch-style clicks & marimba chimes"),
    CLASSIC_CHIME("classic_chime", "Classic Chime", "Playful 3DS & Wii U harmonies"),
    CRISP_MINIMAL("crisp_minimal", "Crisp Minimal", "Tight Steam Deck mechanical ticks"),
    OFF("off", "Off", "Mute all UI navigation sounds")
}

const val DEFAULT_GITHUB_REPO = "KVN-92/KoreDS"

data class UserSettings(
    val rootRomsPath: String,
    val buttonLayout: FaceButtonLayout,
    val focusHapticsEnabled: Boolean,
    val rommBaseUrl: String,
    val rommAuthMode: RommAuthMode,
    val rommUsername: String,
    val rommAccessToken: String,
    val rommApiToken: String,
    val raUsername: String,
    val raApiKey: String,
    val githubRepo: String = DEFAULT_GITHUB_REPO,
    val githubToken: String = "",
    val includePreReleases: Boolean = true,
    val autoCheckUpdates: Boolean = true,
    val dismissedUpdateTag: String = "",
    val gridDensity: GridDensity = GridDensity.COZY,
    val displayMode: DisplayMode = DisplayMode.AUTO,
    val swapPrimaryAndSecondaryScreens: Boolean = false,
    val appRefreshRate: AppRefreshRate = AppRefreshRate.HZ_60,
    val persistentSecondaryOverlay: Boolean = true,
    val autoGamingDnd: Boolean = false,
    val showCompanionTicker: Boolean = true,
    val workspaceRootPath: String = "/storage/emulated/0/KoreDS",
    val useCustomRomsPath: Boolean = false,
    val useCustomMediaPath: Boolean = false,
    val customMediaPath: String = "",
    val useSecondaryRomsPath: Boolean = false,
    val secondaryRomsPath: String = "",
    val hideEmptyConsoles: Boolean = true,
    val showHiddenGames: Boolean = false,
    val companionOledDimSeconds: Int = 120,
    val analogDeadzone: Float = 0.25f,
    val smoothRepeatScroll: Boolean = true,
    val uiSoundsEnabled: Boolean = true,
    val landscapeTopBarMode: LandscapeTopBarMode = LandscapeTopBarMode.AUTO,
    val immersiveMode: Boolean = true,
    val swapPhysicalAbSignals: Boolean = true,
    val showAppsPage: Boolean = true,
    val showCloudPage: Boolean = true,
    val showTrophiesPage: Boolean = true,
    val showDownloadsPage: Boolean = true,
    val hiddenAndroidPackages: Set<String> = emptySet(),
    val lastRomFingerprint: String = "",
    val lastUpdatesFingerprint: String = "",
    val walkthroughSearchEngine: String = "GOOGLE",
    val companionRaAutoRefresh: Boolean = false,
    val speedrunShowCentiseconds: Boolean = true,
    val speedrunSplitHaptics: Boolean = true,
    val lastSeenVersionCode: Int = 0,
    val lastSeenVersionName: String = "",
    val pendingWhatsNewTag: String = "",
    val pendingWhatsNewTitle: String = "",
    val pendingWhatsNewNotes: String = "",
    val companionTweaksJson: String = "",
    val speedrunShortcutsJson: String = "",
    val homeHubConfigJson: String = "",
    val osThemeAccent: OsThemeAccent = OsThemeAccent.CYAN,
    val atmosphericBackdropEnabled: Boolean = true,
    val reduceMotion: Boolean = false,
    val perPageThemesEnabled: Boolean = true,
    val dualScreenBrightnessSplit: Boolean = false,
    val topScreenBrightness: Int = 180,
    val bottomScreenBrightness: Int = 180,
    val onboardingCompleted: Boolean? = null,
    val confirmedRetroArchCores: Set<String> = emptySet(),
    val obtainiumPackCacheJson: String = "",
    val obtainiumPackVersionTag: String = "",
    val obtainiumPackFetchedAtMs: Long = 0L,
    val consoleBackdropStyle: ConsoleBackdropStyle = ConsoleBackdropStyle.SILK_WAVES,
    val consoleSoundPack: ConsoleSoundPack = ConsoleSoundPack.TACTILE_CONSOLE
) {
    val effectiveSoundPack: ConsoleSoundPack
        get() = if (!uiSoundsEnabled) ConsoleSoundPack.OFF else consoleSoundPack
    val effectiveRomsPath: String
        get() = if (useCustomRomsPath && rootRomsPath.isNotBlank()) {
            rootRomsPath.trim()
        } else {
            KoreWorkspaceManager.defaultRomsDirForRoot(workspaceRootPath).absolutePath
        }

    val allConfiguredRomsPaths: List<String>
        get() = buildList {
            val primary = effectiveRomsPath.trim()
            if (primary.isNotBlank()) add(primary)
            val secondary = secondaryRomsPath.trim()
            if (useSecondaryRomsPath && secondary.isNotBlank() && !secondary.equals(primary, ignoreCase = true)) {
                add(secondary)
            }
        }

    val effectiveMediaPath: String
        get() = if (useCustomMediaPath && customMediaPath.isNotBlank()) {
            customMediaPath.trim()
        } else {
            KoreWorkspaceManager.defaultMediaDirForRoot(workspaceRootPath).absolutePath
        }

    val consoleCoversPath: String
        get() = KoreWorkspaceManager.consoleCoversDirForRoot(workspaceRootPath).absolutePath

    val updatesPath: String
        get() = KoreWorkspaceManager.updatesDirForRoot(workspaceRootPath).absolutePath

    fun isDualScreenModeActive(hardwareSecondaryConnected: Boolean): Boolean = when (displayMode) {
        DisplayMode.AUTO -> hardwareSecondaryConnected
        DisplayMode.SINGLE_SCREEN -> false
        DisplayMode.DUAL_SCREEN -> true
    }

    val isRommConfigured: Boolean
        get() = rommBaseUrl.isNotBlank() && (
            (rommAuthMode == RommAuthMode.OAUTH && rommAccessToken.isNotBlank()) ||
                (rommAuthMode == RommAuthMode.API_TOKEN && rommApiToken.isNotBlank())
            )

    val activeRommBearerToken: String
        get() = if (rommAuthMode == RommAuthMode.API_TOKEN) rommApiToken else rommAccessToken

    val isRaConfigured: Boolean
        get() = raUsername.isNotBlank() && raApiKey.isNotBlank()

    val isGitHubUpdatesConfigured: Boolean
        get() = githubRepo.isNotBlank()
}

class KorePreferences(private val context: Context) {
    private object Keys {
        val ROOT_ROMS_PATH = stringPreferencesKey("root_roms_path")
        // Legacy read-only migration key (no longer exposed in UserSettings)
        val LEGACY_SPLIT_SIMULATOR = booleanPreferencesKey("split_dual_screen_simulator")
        val BUTTON_LAYOUT = stringPreferencesKey("button_layout")
        val FOCUS_HAPTICS = booleanPreferencesKey("focus_haptics")
        val ROMM_BASE_URL = stringPreferencesKey("romm_base_url")
        val ROMM_AUTH_MODE = stringPreferencesKey("romm_auth_mode")
        val ROMM_USERNAME = stringPreferencesKey("romm_username")
        val ROMM_ACCESS_TOKEN = stringPreferencesKey("romm_access_token")
        val ROMM_API_TOKEN = stringPreferencesKey("romm_api_token")
        val RA_USERNAME = stringPreferencesKey("ra_username")
        val RA_API_KEY = stringPreferencesKey("ra_api_key")
        val GITHUB_REPO = stringPreferencesKey("github_repo")
        val GITHUB_TOKEN = stringPreferencesKey("github_token")
        val INCLUDE_PRE_RELEASES = booleanPreferencesKey("include_pre_releases")
        val AUTO_CHECK_UPDATES = booleanPreferencesKey("auto_check_updates")
        val DISMISSED_UPDATE_TAG = stringPreferencesKey("dismissed_update_tag")
        val GRID_DENSITY = stringPreferencesKey("grid_density")
        val DISPLAY_MODE = stringPreferencesKey("display_mode")
        val SWAP_PRIMARY_SECONDARY = booleanPreferencesKey("swap_primary_secondary_screens")
        val APP_REFRESH_RATE = stringPreferencesKey("app_refresh_rate")
        val PERSISTENT_SECONDARY_OVERLAY = booleanPreferencesKey("persistent_secondary_overlay")
        val AUTO_GAMING_DND = booleanPreferencesKey("auto_gaming_dnd")
        val SHOW_COMPANION_TICKER = booleanPreferencesKey("show_companion_ticker")
        val WORKSPACE_ROOT_PATH = stringPreferencesKey("workspace_root_path")
        val USE_CUSTOM_ROMS_PATH = booleanPreferencesKey("use_custom_roms_path")
        val USE_CUSTOM_MEDIA_PATH = booleanPreferencesKey("use_custom_media_path")
        val CUSTOM_MEDIA_PATH = stringPreferencesKey("custom_media_path")
        val USE_SECONDARY_ROMS_PATH = booleanPreferencesKey("use_secondary_roms_path")
        val SECONDARY_ROMS_PATH = stringPreferencesKey("secondary_roms_path")
        val HIDE_EMPTY_CONSOLES = booleanPreferencesKey("hide_empty_consoles")
        val SHOW_HIDDEN_GAMES = booleanPreferencesKey("show_hidden_games")
        val COMPANION_OLED_DIM_SECONDS = intPreferencesKey("companion_oled_dim_seconds")
        val ANALOG_DEADZONE = floatPreferencesKey("analog_deadzone")
        val SMOOTH_REPEAT_SCROLL = booleanPreferencesKey("smooth_repeat_scroll")
        val UI_SOUNDS_ENABLED = booleanPreferencesKey("ui_sounds_enabled")
        val LANDSCAPE_TOP_BAR_MODE = stringPreferencesKey("landscape_top_bar_mode")
        val IMMERSIVE_MODE = booleanPreferencesKey("immersive_mode")
        val SWAP_PHYSICAL_AB_SIGNALS = booleanPreferencesKey("swap_physical_ab_signals")
        val SHOW_APPS_PAGE = booleanPreferencesKey("show_apps_page")
        val SHOW_CLOUD_PAGE = booleanPreferencesKey("show_cloud_page")
        val SHOW_TROPHIES_PAGE = booleanPreferencesKey("show_trophies_page")
        val SHOW_DOWNLOADS_PAGE = booleanPreferencesKey("show_downloads_page")
        val HIDDEN_ANDROID_PACKAGES = stringSetPreferencesKey("hidden_android_packages")
        val LAST_ROM_FINGERPRINT = stringPreferencesKey("last_rom_fingerprint")
        val LAST_UPDATES_FINGERPRINT = stringPreferencesKey("last_updates_fingerprint")
        val WALKTHROUGH_SEARCH_ENGINE = stringPreferencesKey("walkthrough_search_engine")
        val COMPANION_RA_AUTO_REFRESH = booleanPreferencesKey("companion_ra_auto_refresh")
        val SPEEDRUN_SHOW_CENTISECONDS = booleanPreferencesKey("speedrun_show_centiseconds")
        val SPEEDRUN_SPLIT_HAPTICS = booleanPreferencesKey("speedrun_split_haptics")
        val LAST_SEEN_VERSION_CODE = intPreferencesKey("last_seen_version_code")
        val LAST_SEEN_VERSION_NAME = stringPreferencesKey("last_seen_version_name")
        val PENDING_WHATS_NEW_TAG = stringPreferencesKey("pending_whats_new_tag")
        val PENDING_WHATS_NEW_TITLE = stringPreferencesKey("pending_whats_new_title")
        val PENDING_WHATS_NEW_NOTES = stringPreferencesKey("pending_whats_new_notes")
        val COMPANION_TWEAKS_JSON = stringPreferencesKey("companion_tweaks_json")
        val SPEEDRUN_SHORTCUTS_JSON = stringPreferencesKey("speedrun_shortcuts_json")
        val HOME_HUB_CONFIG_JSON = stringPreferencesKey("home_hub_config_json")
        val OS_THEME_ACCENT = stringPreferencesKey("os_theme_accent")
        val ATMOSPHERIC_BACKDROP_ENABLED = booleanPreferencesKey("atmospheric_backdrop_enabled")
        val REDUCE_MOTION = booleanPreferencesKey("reduce_motion")
        val PER_PAGE_THEMES_ENABLED = booleanPreferencesKey("per_page_themes_enabled")
        val DUAL_SCREEN_BRIGHTNESS_SPLIT = booleanPreferencesKey("dual_screen_brightness_split")
        val TOP_SCREEN_BRIGHTNESS = intPreferencesKey("top_screen_brightness")
        val BOTTOM_SCREEN_BRIGHTNESS = intPreferencesKey("bottom_screen_brightness")
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val CONFIRMED_RA_CORES = stringSetPreferencesKey("confirmed_retroarch_cores")
        val OBTAINIUM_PACK_JSON = stringPreferencesKey("obtainium_pack_cache_json")
        val OBTAINIUM_PACK_VERSION = stringPreferencesKey("obtainium_pack_version_tag")
        val OBTAINIUM_PACK_FETCHED_AT = longPreferencesKey("obtainium_pack_fetched_at_ms")
        val CONSOLE_BACKDROP_STYLE = stringPreferencesKey("console_backdrop_style")
        val CONSOLE_SOUND_PACK = stringPreferencesKey("console_sound_pack")
    }

    private fun defaultWorkspaceRootPath(): String {
        val externalRoot = runCatching {
            Environment.getExternalStorageDirectory()?.absolutePath
        }.getOrNull()
        return if (!externalRoot.isNullOrBlank()) {
            File(externalRoot, KoreWorkspaceManager.DEFAULT_ROOT_FOLDER_NAME).absolutePath
        } else {
            File(
                context.getExternalFilesDir(null) ?: context.filesDir,
                KoreWorkspaceManager.DEFAULT_ROOT_FOLDER_NAME
            ).absolutePath
        }
    }

    val settingsFlow: Flow<UserSettings> = context.koreDataStore.data.map { prefs ->
        val layoutRaw = prefs[Keys.BUTTON_LAYOUT] ?: FaceButtonLayout.NINTENDO.name
        val resolvedButtonLayout = runCatching { FaceButtonLayout.valueOf(layoutRaw) }
            .getOrDefault(FaceButtonLayout.NINTENDO)
        val authModeRaw = prefs[Keys.ROMM_AUTH_MODE] ?: RommAuthMode.OAUTH.name
        val densityRaw = prefs[Keys.GRID_DENSITY] ?: GridDensity.COZY.name
        val legacySplit = prefs[Keys.LEGACY_SPLIT_SIMULATOR] ?: false
        val displayModeRaw = prefs[Keys.DISPLAY_MODE]
        val resolvedDisplayMode = if (displayModeRaw != null) {
            runCatching { DisplayMode.valueOf(displayModeRaw) }.getOrDefault(DisplayMode.AUTO)
        } else if (legacySplit) {
            DisplayMode.DUAL_SCREEN
        } else {
            DisplayMode.AUTO
        }
        val refreshRateRaw = prefs[Keys.APP_REFRESH_RATE] ?: AppRefreshRate.HZ_60.name
        val workspaceRoot = prefs[Keys.WORKSPACE_ROOT_PATH]
            ?.takeIf { it.isNotBlank() }
            ?: defaultWorkspaceRootPath()
        val defaultWorkspaceRoms = KoreWorkspaceManager.defaultRomsDirForRoot(workspaceRoot).absolutePath
        val defaultWorkspaceMedia = KoreWorkspaceManager.defaultMediaDirForRoot(workspaceRoot).absolutePath

        val savedRoms = prefs[Keys.ROOT_ROMS_PATH]?.takeIf { it.isNotBlank() }
        val resolvedUseCustomRoms = prefs[Keys.USE_CUSTOM_ROMS_PATH]
            ?: (savedRoms != null && savedRoms != defaultWorkspaceRoms)
        val resolvedRomsPath = savedRoms ?: defaultWorkspaceRoms

        val savedMedia = prefs[Keys.CUSTOM_MEDIA_PATH]?.takeIf { it.isNotBlank() }
        val resolvedUseCustomMedia = prefs[Keys.USE_CUSTOM_MEDIA_PATH] ?: false
        val resolvedCustomMedia = savedMedia ?: defaultWorkspaceMedia

        UserSettings(
            rootRomsPath = resolvedRomsPath,
            buttonLayout = resolvedButtonLayout,
            focusHapticsEnabled = prefs[Keys.FOCUS_HAPTICS] ?: true,
            rommBaseUrl = prefs[Keys.ROMM_BASE_URL] ?: "",
            rommAuthMode = runCatching { RommAuthMode.valueOf(authModeRaw) }
                .getOrDefault(RommAuthMode.OAUTH),
            rommUsername = prefs[Keys.ROMM_USERNAME] ?: "",
            rommAccessToken = prefs[Keys.ROMM_ACCESS_TOKEN] ?: "",
            rommApiToken = prefs[Keys.ROMM_API_TOKEN] ?: "",
            raUsername = prefs[Keys.RA_USERNAME] ?: "",
            raApiKey = prefs[Keys.RA_API_KEY] ?: "",
            githubRepo = prefs[Keys.GITHUB_REPO]?.trim().orEmpty().ifBlank { DEFAULT_GITHUB_REPO },
            githubToken = prefs[Keys.GITHUB_TOKEN] ?: "",
            includePreReleases = prefs[Keys.INCLUDE_PRE_RELEASES] ?: true,
            autoCheckUpdates = prefs[Keys.AUTO_CHECK_UPDATES] ?: true,
            dismissedUpdateTag = prefs[Keys.DISMISSED_UPDATE_TAG] ?: "",
            gridDensity = runCatching { GridDensity.valueOf(densityRaw) }
                .getOrDefault(GridDensity.COZY),
            displayMode = resolvedDisplayMode,
            swapPrimaryAndSecondaryScreens = prefs[Keys.SWAP_PRIMARY_SECONDARY] ?: false,
            appRefreshRate = runCatching { AppRefreshRate.valueOf(refreshRateRaw) }
                .getOrDefault(AppRefreshRate.HZ_60),
            persistentSecondaryOverlay = prefs[Keys.PERSISTENT_SECONDARY_OVERLAY] ?: true,
            autoGamingDnd = prefs[Keys.AUTO_GAMING_DND] ?: false,
            showCompanionTicker = prefs[Keys.SHOW_COMPANION_TICKER] ?: true,
            workspaceRootPath = workspaceRoot,
            useCustomRomsPath = resolvedUseCustomRoms,
            useCustomMediaPath = resolvedUseCustomMedia,
            customMediaPath = resolvedCustomMedia,
            useSecondaryRomsPath = prefs[Keys.USE_SECONDARY_ROMS_PATH] ?: false,
            secondaryRomsPath = prefs[Keys.SECONDARY_ROMS_PATH] ?: "",
            hideEmptyConsoles = prefs[Keys.HIDE_EMPTY_CONSOLES] ?: true,
            showHiddenGames = prefs[Keys.SHOW_HIDDEN_GAMES] ?: false,
            companionOledDimSeconds = (prefs[Keys.COMPANION_OLED_DIM_SECONDS] ?: 120).coerceIn(0, 600),
            analogDeadzone = (prefs[Keys.ANALOG_DEADZONE] ?: 0.25f).coerceIn(0.10f, 0.45f),
            smoothRepeatScroll = prefs[Keys.SMOOTH_REPEAT_SCROLL] ?: true,
            uiSoundsEnabled = prefs[Keys.UI_SOUNDS_ENABLED] ?: true,
            landscapeTopBarMode = runCatching {
                LandscapeTopBarMode.valueOf(
                    prefs[Keys.LANDSCAPE_TOP_BAR_MODE] ?: LandscapeTopBarMode.AUTO.name
                )
            }.getOrDefault(LandscapeTopBarMode.AUTO),
            immersiveMode = prefs[Keys.IMMERSIVE_MODE] ?: true,
            swapPhysicalAbSignals = prefs[Keys.SWAP_PHYSICAL_AB_SIGNALS] ?: resolvedButtonLayout.isNintendoLike,
            showAppsPage = prefs[Keys.SHOW_APPS_PAGE] ?: true,
            showCloudPage = prefs[Keys.SHOW_CLOUD_PAGE] ?: true,
            showTrophiesPage = prefs[Keys.SHOW_TROPHIES_PAGE] ?: true,
            showDownloadsPage = prefs[Keys.SHOW_DOWNLOADS_PAGE] ?: true,
            hiddenAndroidPackages = prefs[Keys.HIDDEN_ANDROID_PACKAGES] ?: emptySet(),
            lastRomFingerprint = prefs[Keys.LAST_ROM_FINGERPRINT] ?: "",
            lastUpdatesFingerprint = prefs[Keys.LAST_UPDATES_FINGERPRINT] ?: "",
            walkthroughSearchEngine = prefs[Keys.WALKTHROUGH_SEARCH_ENGINE]?.takeIf { it.isNotBlank() } ?: "GOOGLE",
            companionRaAutoRefresh = prefs[Keys.COMPANION_RA_AUTO_REFRESH] ?: false,
            speedrunShowCentiseconds = prefs[Keys.SPEEDRUN_SHOW_CENTISECONDS] ?: true,
            speedrunSplitHaptics = prefs[Keys.SPEEDRUN_SPLIT_HAPTICS] ?: true,
            lastSeenVersionCode = prefs[Keys.LAST_SEEN_VERSION_CODE] ?: 0,
            lastSeenVersionName = prefs[Keys.LAST_SEEN_VERSION_NAME] ?: "",
            pendingWhatsNewTag = prefs[Keys.PENDING_WHATS_NEW_TAG] ?: "",
            pendingWhatsNewTitle = prefs[Keys.PENDING_WHATS_NEW_TITLE] ?: "",
            pendingWhatsNewNotes = prefs[Keys.PENDING_WHATS_NEW_NOTES] ?: "",
            companionTweaksJson = prefs[Keys.COMPANION_TWEAKS_JSON] ?: "",
            speedrunShortcutsJson = prefs[Keys.SPEEDRUN_SHORTCUTS_JSON] ?: "",
            homeHubConfigJson = prefs[Keys.HOME_HUB_CONFIG_JSON] ?: "",
            osThemeAccent = runCatching {
                OsThemeAccent.valueOf(prefs[Keys.OS_THEME_ACCENT] ?: OsThemeAccent.CYAN.name)
            }.getOrDefault(OsThemeAccent.CYAN),
            atmosphericBackdropEnabled = prefs[Keys.ATMOSPHERIC_BACKDROP_ENABLED] ?: true,
            reduceMotion = prefs[Keys.REDUCE_MOTION] ?: false,
            perPageThemesEnabled = prefs[Keys.PER_PAGE_THEMES_ENABLED] ?: true,
            dualScreenBrightnessSplit = prefs[Keys.DUAL_SCREEN_BRIGHTNESS_SPLIT] ?: false,
            topScreenBrightness = (prefs[Keys.TOP_SCREEN_BRIGHTNESS] ?: 180).coerceIn(10, 255),
            bottomScreenBrightness = (prefs[Keys.BOTTOM_SCREEN_BRIGHTNESS] ?: 180).coerceIn(10, 255),
            onboardingCompleted = prefs[Keys.ONBOARDING_COMPLETED],
            confirmedRetroArchCores = prefs[Keys.CONFIRMED_RA_CORES] ?: emptySet(),
            obtainiumPackCacheJson = prefs[Keys.OBTAINIUM_PACK_JSON] ?: "",
            obtainiumPackVersionTag = prefs[Keys.OBTAINIUM_PACK_VERSION] ?: "",
            obtainiumPackFetchedAtMs = prefs[Keys.OBTAINIUM_PACK_FETCHED_AT] ?: 0L,
            consoleBackdropStyle = runCatching {
                ConsoleBackdropStyle.valueOf(
                    prefs[Keys.CONSOLE_BACKDROP_STYLE] ?: ConsoleBackdropStyle.SILK_WAVES.name
                )
            }.getOrDefault(ConsoleBackdropStyle.SILK_WAVES),
            consoleSoundPack = runCatching {
                ConsoleSoundPack.valueOf(
                    prefs[Keys.CONSOLE_SOUND_PACK] ?: ConsoleSoundPack.TACTILE_CONSOLE.name
                )
            }.getOrDefault(ConsoleSoundPack.TACTILE_CONSOLE)
        )
    }

    suspend fun setRootRomsPath(path: String) {
        context.koreDataStore.edit { it[Keys.ROOT_ROMS_PATH] = path.trim() }
    }

    suspend fun saveWorkspaceSettings(
        workspaceRootPath: String,
        useCustomRomsPath: Boolean,
        customRomsPath: String,
        useCustomMediaPath: Boolean,
        customMediaPath: String,
        useSecondaryRomsPath: Boolean = false,
        secondaryRomsPath: String = ""
    ) {
        val cleanRoot = workspaceRootPath.trim().ifBlank { defaultWorkspaceRootPath() }
        val cleanRoms = customRomsPath.trim().ifBlank {
            KoreWorkspaceManager.defaultRomsDirForRoot(cleanRoot).absolutePath
        }
        val cleanMedia = customMediaPath.trim().ifBlank {
            KoreWorkspaceManager.defaultMediaDirForRoot(cleanRoot).absolutePath
        }
        context.koreDataStore.edit { prefs ->
            prefs[Keys.WORKSPACE_ROOT_PATH] = cleanRoot
            prefs[Keys.USE_CUSTOM_ROMS_PATH] = useCustomRomsPath
            prefs[Keys.ROOT_ROMS_PATH] = cleanRoms
            prefs[Keys.USE_CUSTOM_MEDIA_PATH] = useCustomMediaPath
            prefs[Keys.CUSTOM_MEDIA_PATH] = cleanMedia
            prefs[Keys.USE_SECONDARY_ROMS_PATH] = useSecondaryRomsPath && secondaryRomsPath.isNotBlank()
            prefs[Keys.SECONDARY_ROMS_PATH] = secondaryRomsPath.trim()
        }
    }

    suspend fun setButtonLayout(layout: FaceButtonLayout) {
        context.koreDataStore.edit { prefs ->
            prefs[Keys.BUTTON_LAYOUT] = layout.name
            prefs[Keys.SWAP_PHYSICAL_AB_SIGNALS] = layout.isNintendoLike
        }
    }

    suspend fun setFocusHaptics(enabled: Boolean) {
        context.koreDataStore.edit { it[Keys.FOCUS_HAPTICS] = enabled }
    }

    suspend fun setGridDensity(density: GridDensity) {
        context.koreDataStore.edit { it[Keys.GRID_DENSITY] = density.name }
    }

    suspend fun setDisplayMode(mode: DisplayMode) {
        context.koreDataStore.edit { prefs ->
            prefs[Keys.DISPLAY_MODE] = mode.name
            prefs.remove(Keys.LEGACY_SPLIT_SIMULATOR)
        }
    }

    suspend fun setSwapPrimaryAndSecondaryScreens(enabled: Boolean) {
        context.koreDataStore.edit { it[Keys.SWAP_PRIMARY_SECONDARY] = enabled }
    }

    suspend fun setAppRefreshRate(rate: AppRefreshRate) {
        context.koreDataStore.edit { it[Keys.APP_REFRESH_RATE] = rate.name }
    }

    suspend fun setPersistentSecondaryOverlay(enabled: Boolean) {
        context.koreDataStore.edit { it[Keys.PERSISTENT_SECONDARY_OVERLAY] = enabled }
    }

    suspend fun setAutoGamingDnd(enabled: Boolean) {
        context.koreDataStore.edit { it[Keys.AUTO_GAMING_DND] = enabled }
    }

    suspend fun setShowCompanionTicker(enabled: Boolean) {
        context.koreDataStore.edit { it[Keys.SHOW_COMPANION_TICKER] = enabled }
    }

    suspend fun setHideEmptyConsoles(enabled: Boolean) {
        context.koreDataStore.edit { it[Keys.HIDE_EMPTY_CONSOLES] = enabled }
    }

    suspend fun setShowHiddenGames(enabled: Boolean) {
        context.koreDataStore.edit { it[Keys.SHOW_HIDDEN_GAMES] = enabled }
    }

    suspend fun setCompanionOledDimSeconds(seconds: Int) {
        context.koreDataStore.edit { it[Keys.COMPANION_OLED_DIM_SECONDS] = seconds.coerceIn(0, 600) }
    }

    suspend fun setAnalogDeadzone(deadzone: Float) {
        context.koreDataStore.edit { it[Keys.ANALOG_DEADZONE] = deadzone.coerceIn(0.10f, 0.45f) }
    }

    suspend fun setSmoothRepeatScroll(enabled: Boolean) {
        context.koreDataStore.edit { it[Keys.SMOOTH_REPEAT_SCROLL] = enabled }
    }

    suspend fun setUiSoundsEnabled(enabled: Boolean) {
        context.koreDataStore.edit { it[Keys.UI_SOUNDS_ENABLED] = enabled }
    }

    suspend fun setLandscapeTopBarMode(mode: LandscapeTopBarMode) {
        context.koreDataStore.edit { it[Keys.LANDSCAPE_TOP_BAR_MODE] = mode.name }
    }

    suspend fun setImmersiveMode(enabled: Boolean) {
        context.koreDataStore.edit { it[Keys.IMMERSIVE_MODE] = enabled }
    }

    suspend fun setSwapPhysicalAbSignals(enabled: Boolean) {
        context.koreDataStore.edit { it[Keys.SWAP_PHYSICAL_AB_SIGNALS] = enabled }
    }

    suspend fun setShowAppsPage(enabled: Boolean) {
        context.koreDataStore.edit { it[Keys.SHOW_APPS_PAGE] = enabled }
    }

    suspend fun setShowCloudPage(enabled: Boolean) {
        context.koreDataStore.edit { it[Keys.SHOW_CLOUD_PAGE] = enabled }
    }

    suspend fun setShowTrophiesPage(enabled: Boolean) {
        context.koreDataStore.edit { it[Keys.SHOW_TROPHIES_PAGE] = enabled }
    }

    suspend fun setShowDownloadsPage(enabled: Boolean) {
        context.koreDataStore.edit { it[Keys.SHOW_DOWNLOADS_PAGE] = enabled }
    }

    suspend fun setAndroidPackageHidden(packageName: String, hidden: Boolean) {
        val clean = packageName.trim()
        if (clean.isBlank()) return
        context.koreDataStore.edit { prefs ->
            val current = prefs[Keys.HIDDEN_ANDROID_PACKAGES].orEmpty()
            prefs[Keys.HIDDEN_ANDROID_PACKAGES] = if (hidden) current + clean else current - clean
        }
    }

    suspend fun setHiddenAndroidPackages(packages: Set<String>) {
        val cleaned = packages.map { it.trim() }.filter { it.isNotBlank() }.toSet()
        context.koreDataStore.edit { it[Keys.HIDDEN_ANDROID_PACKAGES] = cleaned }
    }

    suspend fun setLastRomFingerprint(fingerprint: String) {
        context.koreDataStore.edit { it[Keys.LAST_ROM_FINGERPRINT] = fingerprint }
    }

    suspend fun setLastUpdatesFingerprint(fingerprint: String) {
        context.koreDataStore.edit { it[Keys.LAST_UPDATES_FINGERPRINT] = fingerprint }
    }

    suspend fun setWalkthroughSearchEngine(engineId: String) {
        val clean = engineId.trim().uppercase().ifBlank { "GOOGLE" }
        context.koreDataStore.edit { it[Keys.WALKTHROUGH_SEARCH_ENGINE] = clean }
    }

    suspend fun setCompanionRaAutoRefresh(enabled: Boolean) {
        context.koreDataStore.edit { it[Keys.COMPANION_RA_AUTO_REFRESH] = enabled }
    }

    suspend fun setSpeedrunShowCentiseconds(enabled: Boolean) {
        context.koreDataStore.edit { it[Keys.SPEEDRUN_SHOW_CENTISECONDS] = enabled }
    }

    suspend fun setSpeedrunSplitHaptics(enabled: Boolean) {
        context.koreDataStore.edit { it[Keys.SPEEDRUN_SPLIT_HAPTICS] = enabled }
    }

    suspend fun setOsThemeAccent(accent: OsThemeAccent) {
        context.koreDataStore.edit { it[Keys.OS_THEME_ACCENT] = accent.name }
    }

    suspend fun setAtmosphericBackdropEnabled(enabled: Boolean) {
        context.koreDataStore.edit { it[Keys.ATMOSPHERIC_BACKDROP_ENABLED] = enabled }
    }

    suspend fun setReduceMotion(enabled: Boolean) {
        context.koreDataStore.edit { it[Keys.REDUCE_MOTION] = enabled }
    }

    suspend fun setPerPageThemesEnabled(enabled: Boolean) {
        context.koreDataStore.edit { it[Keys.PER_PAGE_THEMES_ENABLED] = enabled }
    }

    suspend fun setConsoleBackdropStyle(style: ConsoleBackdropStyle) {
        context.koreDataStore.edit { it[Keys.CONSOLE_BACKDROP_STYLE] = style.name }
    }

    suspend fun setConsoleSoundPack(pack: ConsoleSoundPack) {
        context.koreDataStore.edit { prefs ->
            prefs[Keys.CONSOLE_SOUND_PACK] = pack.name
            prefs[Keys.UI_SOUNDS_ENABLED] = pack != ConsoleSoundPack.OFF
        }
    }

    suspend fun setDualScreenBrightnessSplit(enabled: Boolean, syncSeedLevel: Int? = null) {
        context.koreDataStore.edit { prefs ->
            prefs[Keys.DUAL_SCREEN_BRIGHTNESS_SPLIT] = enabled
            if (syncSeedLevel != null) {
                val clamped = syncSeedLevel.coerceIn(10, 255)
                prefs[Keys.TOP_SCREEN_BRIGHTNESS] = clamped
                prefs[Keys.BOTTOM_SCREEN_BRIGHTNESS] = clamped
            }
        }
    }

    suspend fun setTopScreenBrightness(level: Int) {
        context.koreDataStore.edit { it[Keys.TOP_SCREEN_BRIGHTNESS] = level.coerceIn(10, 255) }
    }

    suspend fun setBottomScreenBrightness(level: Int) {
        context.koreDataStore.edit { it[Keys.BOTTOM_SCREEN_BRIGHTNESS] = level.coerceIn(10, 255) }
    }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        context.koreDataStore.edit { it[Keys.ONBOARDING_COMPLETED] = completed }
    }

    suspend fun applyRestoredNonSecretSettings(
        displayMode: DisplayMode,
        swapScreens: Boolean,
        appRefreshRate: AppRefreshRate,
        gridDensity: GridDensity,
        buttonLayout: FaceButtonLayout,
        focusHaptics: Boolean,
        persistentOverlay: Boolean,
        autoGamingDnd: Boolean,
        showCompanionTicker: Boolean,
        hideEmptyConsoles: Boolean,
        showHiddenGames: Boolean,
        companionOledDimSeconds: Int,
        analogDeadzone: Float,
        smoothRepeatScroll: Boolean,
        uiSoundsEnabled: Boolean,
        landscapeTopBarMode: LandscapeTopBarMode = LandscapeTopBarMode.AUTO,
        immersiveMode: Boolean = true,
        swapPhysicalAbSignals: Boolean = true,
        showAppsPage: Boolean = true,
        showCloudPage: Boolean = true,
        showTrophiesPage: Boolean = true,
        showDownloadsPage: Boolean = true,
        hiddenAndroidPackages: Set<String> = emptySet(),
        walkthroughSearchEngine: String = "GOOGLE",
        companionRaAutoRefresh: Boolean = false,
        speedrunShowCentiseconds: Boolean = true,
        speedrunSplitHaptics: Boolean = true,
        workspaceRootPath: String?,
        useCustomRomsPath: Boolean?,
        customRomsPath: String?,
        useCustomMediaPath: Boolean?,
        customMediaPath: String?,
        useSecondaryRomsPath: Boolean?,
        secondaryRomsPath: String?,
        homeHubConfigJson: String? = null,
        dualScreenBrightnessSplit: Boolean = false,
        topScreenBrightness: Int = 180,
        bottomScreenBrightness: Int = 180,
        consoleBackdropStyle: ConsoleBackdropStyle = ConsoleBackdropStyle.SILK_WAVES,
        consoleSoundPack: ConsoleSoundPack = ConsoleSoundPack.TACTILE_CONSOLE
    ) {
        context.koreDataStore.edit { prefs ->
            prefs[Keys.DISPLAY_MODE] = displayMode.name
            prefs.remove(Keys.LEGACY_SPLIT_SIMULATOR)
            prefs[Keys.SWAP_PRIMARY_SECONDARY] = swapScreens
            prefs[Keys.APP_REFRESH_RATE] = appRefreshRate.name
            prefs[Keys.GRID_DENSITY] = gridDensity.name
            prefs[Keys.BUTTON_LAYOUT] = buttonLayout.name
            prefs[Keys.FOCUS_HAPTICS] = focusHaptics
            prefs[Keys.PERSISTENT_SECONDARY_OVERLAY] = persistentOverlay
            prefs[Keys.AUTO_GAMING_DND] = autoGamingDnd
            prefs[Keys.SHOW_COMPANION_TICKER] = showCompanionTicker
            prefs[Keys.HIDE_EMPTY_CONSOLES] = true
            prefs[Keys.SHOW_HIDDEN_GAMES] = showHiddenGames
            prefs[Keys.COMPANION_OLED_DIM_SECONDS] = companionOledDimSeconds.coerceIn(0, 600)
            prefs[Keys.ANALOG_DEADZONE] = analogDeadzone.coerceIn(0.10f, 0.45f)
            prefs[Keys.SMOOTH_REPEAT_SCROLL] = smoothRepeatScroll
            prefs[Keys.UI_SOUNDS_ENABLED] = uiSoundsEnabled
            prefs[Keys.LANDSCAPE_TOP_BAR_MODE] = landscapeTopBarMode.name
            prefs[Keys.IMMERSIVE_MODE] = immersiveMode
            prefs[Keys.SWAP_PHYSICAL_AB_SIGNALS] = swapPhysicalAbSignals
            prefs[Keys.SHOW_APPS_PAGE] = showAppsPage
            prefs[Keys.SHOW_CLOUD_PAGE] = showCloudPage
            prefs[Keys.SHOW_TROPHIES_PAGE] = showTrophiesPage
            prefs[Keys.SHOW_DOWNLOADS_PAGE] = showDownloadsPage
            prefs[Keys.HIDDEN_ANDROID_PACKAGES] = hiddenAndroidPackages.map { it.trim() }.filter { it.isNotBlank() }.toSet()
            prefs[Keys.WALKTHROUGH_SEARCH_ENGINE] = walkthroughSearchEngine.trim().uppercase().ifBlank { "GOOGLE" }
            prefs[Keys.COMPANION_RA_AUTO_REFRESH] = companionRaAutoRefresh
            prefs[Keys.SPEEDRUN_SHOW_CENTISECONDS] = speedrunShowCentiseconds
            prefs[Keys.SPEEDRUN_SPLIT_HAPTICS] = speedrunSplitHaptics
            if (!workspaceRootPath.isNullOrBlank()) prefs[Keys.WORKSPACE_ROOT_PATH] = workspaceRootPath.trim()
            if (useCustomRomsPath != null) prefs[Keys.USE_CUSTOM_ROMS_PATH] = useCustomRomsPath
            if (!customRomsPath.isNullOrBlank()) prefs[Keys.ROOT_ROMS_PATH] = customRomsPath.trim()
            if (useCustomMediaPath != null) prefs[Keys.USE_CUSTOM_MEDIA_PATH] = useCustomMediaPath
            if (!customMediaPath.isNullOrBlank()) prefs[Keys.CUSTOM_MEDIA_PATH] = customMediaPath.trim()
            if (useSecondaryRomsPath != null) prefs[Keys.USE_SECONDARY_ROMS_PATH] = useSecondaryRomsPath
            if (secondaryRomsPath != null) prefs[Keys.SECONDARY_ROMS_PATH] = secondaryRomsPath.trim()
            if (!homeHubConfigJson.isNullOrBlank()) prefs[Keys.HOME_HUB_CONFIG_JSON] = homeHubConfigJson
            prefs[Keys.DUAL_SCREEN_BRIGHTNESS_SPLIT] = dualScreenBrightnessSplit
            prefs[Keys.TOP_SCREEN_BRIGHTNESS] = topScreenBrightness.coerceIn(10, 255)
            prefs[Keys.BOTTOM_SCREEN_BRIGHTNESS] = bottomScreenBrightness.coerceIn(10, 255)
            prefs[Keys.CONSOLE_BACKDROP_STYLE] = consoleBackdropStyle.name
            prefs[Keys.CONSOLE_SOUND_PACK] = consoleSoundPack.name
        }
    }

    suspend fun saveRommSession(
        baseUrl: String,
        authMode: RommAuthMode,
        username: String,
        accessToken: String,
        apiToken: String
    ) {
        val cleanUrl = baseUrl.trim().trimEnd('/')
        context.koreDataStore.edit { prefs ->
            prefs[Keys.ROMM_BASE_URL] = cleanUrl
            prefs[Keys.ROMM_AUTH_MODE] = authMode.name
            prefs[Keys.ROMM_USERNAME] = username.trim()
            prefs[Keys.ROMM_ACCESS_TOKEN] = accessToken.trim()
            prefs[Keys.ROMM_API_TOKEN] = apiToken.trim()
        }
    }

    suspend fun saveRaCredentials(username: String, apiKey: String) {
        context.koreDataStore.edit { prefs ->
            prefs[Keys.RA_USERNAME] = username.trim()
            prefs[Keys.RA_API_KEY] = apiKey.trim()
        }
    }

    suspend fun saveGitHubUpdateSettings(
        repo: String,
        token: String,
        includePreReleases: Boolean,
        autoCheckUpdates: Boolean
    ) {
        context.koreDataStore.edit { prefs ->
            prefs[Keys.GITHUB_REPO] = repo.trim().ifBlank { DEFAULT_GITHUB_REPO }
            prefs[Keys.GITHUB_TOKEN] = token.trim()
            prefs[Keys.INCLUDE_PRE_RELEASES] = includePreReleases
            prefs[Keys.AUTO_CHECK_UPDATES] = autoCheckUpdates
        }
    }

    suspend fun setIncludePreReleases(enabled: Boolean) {
        context.koreDataStore.edit { it[Keys.INCLUDE_PRE_RELEASES] = enabled }
    }

    suspend fun setAutoCheckUpdates(enabled: Boolean) {
        context.koreDataStore.edit { it[Keys.AUTO_CHECK_UPDATES] = enabled }
    }

    suspend fun setDismissedUpdateTag(tag: String) {
        context.koreDataStore.edit { it[Keys.DISMISSED_UPDATE_TAG] = tag.trim() }
    }

    suspend fun savePendingWhatsNew(tag: String, title: String, notes: String) {
        context.koreDataStore.edit { prefs ->
            prefs[Keys.PENDING_WHATS_NEW_TAG] = tag.trim()
            prefs[Keys.PENDING_WHATS_NEW_TITLE] = title.trim()
            prefs[Keys.PENDING_WHATS_NEW_NOTES] = notes.trim()
        }
    }

    suspend fun markVersionSeen(versionCode: Int, versionName: String) {
        context.koreDataStore.edit { prefs ->
            prefs[Keys.LAST_SEEN_VERSION_CODE] = versionCode
            prefs[Keys.LAST_SEEN_VERSION_NAME] = versionName.trim()
            prefs.remove(Keys.PENDING_WHATS_NEW_TAG)
            prefs.remove(Keys.PENDING_WHATS_NEW_TITLE)
            prefs.remove(Keys.PENDING_WHATS_NEW_NOTES)
        }
    }

    suspend fun setCompanionTweaksJson(json: String) {
        context.koreDataStore.edit { prefs ->
            prefs[Keys.COMPANION_TWEAKS_JSON] = json
        }
    }

    suspend fun setSpeedrunShortcutsJson(json: String) {
        context.koreDataStore.edit { prefs ->
            prefs[Keys.SPEEDRUN_SHORTCUTS_JSON] = json
        }
    }

    suspend fun setHomeHubConfigJson(json: String) {
        context.koreDataStore.edit { prefs ->
            prefs[Keys.HOME_HUB_CONFIG_JSON] = json
        }
    }

    suspend fun setConfirmedRetroArchCore(coreFileName: String, confirmed: Boolean) {
        val normalized = coreFileName.trim().lowercase()
        if (normalized.isBlank()) return
        context.koreDataStore.edit { prefs ->
            val current = prefs[Keys.CONFIRMED_RA_CORES]?.toMutableSet() ?: mutableSetOf()
            if (confirmed) current.add(normalized) else current.remove(normalized)
            prefs[Keys.CONFIRMED_RA_CORES] = current
        }
    }

    suspend fun clearAllConfirmedRetroArchCores() {
        context.koreDataStore.edit { prefs ->
            prefs.remove(Keys.CONFIRMED_RA_CORES)
        }
    }

    suspend fun saveObtainiumPackCache(versionTag: String, rawJson: String, fetchedAtMs: Long) {
        context.koreDataStore.edit { prefs ->
            prefs[Keys.OBTAINIUM_PACK_VERSION] = versionTag.trim()
            prefs[Keys.OBTAINIUM_PACK_JSON] = rawJson
            prefs[Keys.OBTAINIUM_PACK_FETCHED_AT] = fetchedAtMs
        }
    }

    suspend fun signOutRomm() {
        context.koreDataStore.edit { prefs ->
            prefs.remove(Keys.ROMM_ACCESS_TOKEN)
            prefs.remove(Keys.ROMM_API_TOKEN)
        }
    }

    suspend fun signOutRa() {
        context.koreDataStore.edit { prefs ->
            prefs.remove(Keys.RA_API_KEY)
        }
    }

    suspend fun clearAllCredentials() {
        context.koreDataStore.edit { prefs ->
            prefs.remove(Keys.ROMM_ACCESS_TOKEN)
            prefs.remove(Keys.ROMM_API_TOKEN)
            prefs.remove(Keys.ROMM_USERNAME)
            prefs.remove(Keys.RA_USERNAME)
            prefs.remove(Keys.RA_API_KEY)
            prefs.remove(Keys.GITHUB_TOKEN)
        }
    }
}
