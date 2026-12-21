package com.example.model

enum class EmulatorLaunchRecipe {
    RETROARCH,
    DOLPHIN,
    NETHERSX2,
    DUCKSTATION,
    PPSSPP,
    CITRA_FAMILY,
    MELONDS,
    DRASTIC,
    FLYCAST,
    REDREAM,
    M64PLUS_FZ,
    PIZZABOY,
    YABA_SANSHIRO,
    SWITCH_FORK,
    GENERIC_VIEW
}

enum class SecondScreenLaunchPolicy(val storageKey: String, val label: String) {
    AUTO("AUTO", "Smart Auto"),
    RELEASE_SECOND_SCREEN("RELEASE_SECOND_SCREEN", "Release 2nd Screen"),
    KEEP_COMPANION_OVERLAY("KEEP_COMPANION_OVERLAY", "Keep Companion");

    companion object {
        fun fromStorageKey(raw: String?): SecondScreenLaunchPolicy =
            entries.firstOrNull { it.storageKey.equals(raw, ignoreCase = true) } ?: AUTO
    }
}

data class RetroArchVariant(
    val packageName: String,
    val displayName: String,
    val shortLabel: String,
    val activityName: String = "com.retroarch.browser.retroactivity.RetroActivityFuture",
    val priorityRank: Int
)

data class ConsoleSystem(
    val slug: String,
    val displayName: String,
    val shortBadge: String,
    val manufacturer: String,
    val generationLabel: String,
    val libretroSystemName: String?,
    val raConsoleId: Int?,
    val rommSlugs: List<String>,
    val extensions: Set<String>,
    val accentColorHex: Long,
    val posterAspectRatio: Float,
    val esdeFolderName: String = slug,
    val isDualScreenNative: Boolean = false,
    val isVirtualAndroid: Boolean = false,
    val isMultiDiscCapable: Boolean = false
)

data class EmulatorPreset(
    val id: String,
    val displayName: String,
    val consoleSlugs: Set<String>,
    val packageName: String,
    val activityName: String? = null,
    val retroArchCoreName: String? = null,
    val alternatePackageNames: List<String> = emptyList(),
    val supportedExtensions: Set<String> = emptySet(),
    val preferredExtensions: Set<String> = emptySet(),
    val supportsMultiDiscM3u: Boolean = false,
    val supportsChd: Boolean = false,
    val priorityPerConsole: Map<String, Int> = emptyMap(),
    val launchRecipe: EmulatorLaunchRecipe = EmulatorLaunchRecipe.GENERIC_VIEW,
    val defaultReleasesSecondScreen: Boolean = false
) {
    val isRetroArchCore: Boolean
        get() = !retroArchCoreName.isNullOrBlank() || launchRecipe == EmulatorLaunchRecipe.RETROARCH

    val allCandidatePackages: List<String>
        get() = listOf(packageName) + alternatePackageNames

    fun priorityFor(consoleSlug: String): Int =
        priorityPerConsole[consoleSlug] ?: priorityPerConsole.values.firstOrNull() ?: 50
}

object ConsoleCatalog {
    private val archiveExtensions = setOf("zip", "7z")
    const val RETROARCH_ACTIVITY = "com.retroarch.browser.retroactivity.RetroActivityFuture"

    val manufacturerOrder: List<String> = listOf("Nintendo", "Sony", "Sega", "Arcade")

    val retroArchVariants: List<RetroArchVariant> = listOf(
        RetroArchVariant(
            packageName = "com.retroarch.aarch64",
            displayName = "RetroArch 64-bit",
            shortLabel = "64-bit",
            priorityRank = 100
        ),
        RetroArchVariant(
            packageName = "com.retroarch",
            displayName = "RetroArch Play",
            shortLabel = "Play",
            priorityRank = 85
        ),
        RetroArchVariant(
            packageName = "com.retroarch.ra32",
            displayName = "RetroArch 32-bit",
            shortLabel = "32-bit",
            priorityRank = 70
        )
    )

    val systems: List<ConsoleSystem> = listOf(
        ConsoleSystem(
            slug = "nds",
            displayName = "Nintendo DS",
            shortBadge = "NDS",
            manufacturer = "Nintendo",
            generationLabel = "Dual-Screen Handheld",
            libretroSystemName = "Nintendo - Nintendo DS",
            raConsoleId = 18,
            rommSlugs = listOf("nds", "nintendo-ds"),
            extensions = setOf("nds", "dsi", "ids") + archiveExtensions,
            accentColorHex = 0xFF00E5FF,
            posterAspectRatio = 1.08f,
            isDualScreenNative = true
        ),
        ConsoleSystem(
            slug = "3ds",
            displayName = "Nintendo 3DS",
            shortBadge = "3DS",
            manufacturer = "Nintendo",
            generationLabel = "Stereoscopic Dual-Screen",
            libretroSystemName = "Nintendo - Nintendo 3DS",
            raConsoleId = 62,
            rommSlugs = listOf("3ds", "nintendo-3ds", "n3ds"),
            extensions = setOf("3ds", "cci", "cia", "cxi", "3dsx") + archiveExtensions,
            accentColorHex = 0xFFFF3366,
            posterAspectRatio = 1.08f,
            esdeFolderName = "n3ds",
            isDualScreenNative = true
        ),
        ConsoleSystem(
            slug = "gba",
            displayName = "Game Boy Advance",
            shortBadge = "GBA",
            manufacturer = "Nintendo",
            generationLabel = "32-Bit Handheld",
            libretroSystemName = "Nintendo - Game Boy Advance",
            raConsoleId = 5,
            rommSlugs = listOf("gba", "game-boy-advance"),
            extensions = setOf("gba", "agb") + archiveExtensions,
            accentColorHex = 0xFF8B5CF6,
            posterAspectRatio = 1.0f
        ),
        ConsoleSystem(
            slug = "gbc",
            displayName = "Game Boy Color",
            shortBadge = "GBC",
            manufacturer = "Nintendo",
            generationLabel = "8-Bit Color Handheld",
            libretroSystemName = "Nintendo - Game Boy Color",
            raConsoleId = 6,
            rommSlugs = listOf("gbc", "game-boy-color"),
            extensions = setOf("gbc") + archiveExtensions,
            accentColorHex = 0xFFF59E0B,
            posterAspectRatio = 1.0f
        ),
        ConsoleSystem(
            slug = "gb",
            displayName = "Game Boy",
            shortBadge = "GB",
            manufacturer = "Nintendo",
            generationLabel = "Classic Handheld",
            libretroSystemName = "Nintendo - Game Boy",
            raConsoleId = 4,
            rommSlugs = listOf("gb", "game-boy"),
            extensions = setOf("gb", "dmg") + archiveExtensions,
            accentColorHex = 0xFF84CC16,
            posterAspectRatio = 1.0f
        ),
        ConsoleSystem(
            slug = "snes",
            displayName = "Super Nintendo",
            shortBadge = "SNES",
            manufacturer = "Nintendo",
            generationLabel = "16-Bit Console",
            libretroSystemName = "Nintendo - Super Nintendo Entertainment System",
            raConsoleId = 3,
            rommSlugs = listOf("snes", "sfc", "super-nintendo-entertainment-system"),
            extensions = setOf("sfc", "smc", "fig") + archiveExtensions,
            accentColorHex = 0xFFA855F7,
            posterAspectRatio = 1.32f
        ),
        ConsoleSystem(
            slug = "nes",
            displayName = "Nintendo Entertainment System",
            shortBadge = "NES",
            manufacturer = "Nintendo",
            generationLabel = "8-Bit Console",
            libretroSystemName = "Nintendo - Nintendo Entertainment System",
            raConsoleId = 7,
            rommSlugs = listOf("nes", "famicom", "nintendo-entertainment-system"),
            extensions = setOf("nes", "fds", "unf") + archiveExtensions,
            accentColorHex = 0xFFEF4444,
            posterAspectRatio = 0.74f
        ),
        ConsoleSystem(
            slug = "n64",
            displayName = "Nintendo 64",
            shortBadge = "N64",
            manufacturer = "Nintendo",
            generationLabel = "64-Bit Console",
            libretroSystemName = "Nintendo - Nintendo 64",
            raConsoleId = 2,
            rommSlugs = listOf("n64", "nintendo-64"),
            extensions = setOf("z64", "n64", "v64", "ndd") + archiveExtensions,
            accentColorHex = 0xFF22C55E,
            posterAspectRatio = 1.35f
        ),
        ConsoleSystem(
            slug = "gc",
            displayName = "Nintendo GameCube",
            shortBadge = "NGC",
            manufacturer = "Nintendo",
            generationLabel = "128-Bit Console",
            libretroSystemName = "Nintendo - GameCube",
            raConsoleId = 16,
            rommSlugs = listOf("ngc", "gc", "gamecube", "nintendo-gamecube"),
            extensions = setOf("rvz", "iso", "gcm", "gcz", "ciso", "dol"),
            accentColorHex = 0xFF6366F1,
            posterAspectRatio = 0.72f
        ),
        ConsoleSystem(
            slug = "wii",
            displayName = "Nintendo Wii",
            shortBadge = "WII",
            manufacturer = "Nintendo",
            generationLabel = "Motion Console",
            libretroSystemName = "Nintendo - Wii",
            raConsoleId = null,
            rommSlugs = listOf("wii", "nintendo-wii"),
            extensions = setOf("rvz", "wbfs", "iso", "wia", "gcz"),
            accentColorHex = 0xFF38BDF8,
            posterAspectRatio = 0.72f
        ),
        ConsoleSystem(
            slug = "switch",
            displayName = "Nintendo Switch",
            shortBadge = "NSW",
            manufacturer = "Nintendo",
            generationLabel = "Hybrid Console",
            libretroSystemName = "Nintendo - Switch",
            raConsoleId = null,
            rommSlugs = listOf("switch", "nintendo-switch", "nsw"),
            extensions = setOf("nsp", "xci", "nsz", "nro"),
            accentColorHex = 0xFFE60012,
            posterAspectRatio = 0.65f
        ),
        ConsoleSystem(
            slug = "psx",
            displayName = "PlayStation",
            shortBadge = "PSX",
            manufacturer = "Sony",
            generationLabel = "32-Bit Disc Console",
            libretroSystemName = "Sony - PlayStation",
            raConsoleId = 12,
            rommSlugs = listOf("psx", "ps", "ps1", "playstation"),
            extensions = setOf("chd", "pbp", "cue", "iso", "m3u") + archiveExtensions,
            accentColorHex = 0xFF3B82F6,
            posterAspectRatio = 1.0f,
            isMultiDiscCapable = true
        ),
        ConsoleSystem(
            slug = "ps2",
            displayName = "PlayStation 2",
            shortBadge = "PS2",
            manufacturer = "Sony",
            generationLabel = "128-Bit Emotion Engine",
            libretroSystemName = "Sony - PlayStation 2",
            raConsoleId = 21,
            rommSlugs = listOf("ps2", "playstation-2"),
            extensions = setOf("chd", "iso", "cso", "zso", "gz") + archiveExtensions,
            accentColorHex = 0xFF2563EB,
            posterAspectRatio = 0.72f,
            isMultiDiscCapable = true
        ),
        ConsoleSystem(
            slug = "psp",
            displayName = "PlayStation Portable",
            shortBadge = "PSP",
            manufacturer = "Sony",
            generationLabel = "Handheld Media Console",
            libretroSystemName = "Sony - PlayStation Portable",
            raConsoleId = 41,
            rommSlugs = listOf("psp", "playstation-portable"),
            extensions = setOf("iso", "cso", "chd", "pbp") + archiveExtensions,
            accentColorHex = 0xFF0EA5E9,
            posterAspectRatio = 0.62f
        ),
        ConsoleSystem(
            slug = "dc",
            displayName = "Sega Dreamcast",
            shortBadge = "DC",
            manufacturer = "Sega",
            generationLabel = "128-Bit Arcade Home",
            libretroSystemName = "Sega - Dreamcast",
            raConsoleId = 40,
            rommSlugs = listOf("dc", "dreamcast", "sega-dreamcast"),
            extensions = setOf("chd", "gdi", "cdi", "cue", "m3u") + archiveExtensions,
            accentColorHex = 0xFFF97316,
            posterAspectRatio = 1.0f,
            esdeFolderName = "dreamcast",
            isMultiDiscCapable = true
        ),
        ConsoleSystem(
            slug = "md",
            displayName = "Sega Genesis / Mega Drive",
            shortBadge = "MD",
            manufacturer = "Sega",
            generationLabel = "16-Bit Blast Processing",
            libretroSystemName = "Sega - Mega Drive - Genesis",
            raConsoleId = 1,
            rommSlugs = listOf("genesis", "megadrive", "md", "sega-mega-drive-genesis"),
            extensions = setOf("md", "gen", "smd", "bin", "chd") + archiveExtensions,
            accentColorHex = 0xFF14B8A6,
            posterAspectRatio = 0.74f,
            esdeFolderName = "megadrive"
        ),
        ConsoleSystem(
            slug = "saturn",
            displayName = "Sega Saturn",
            shortBadge = "SAT",
            manufacturer = "Sega",
            generationLabel = "32-Bit Dual-CPU",
            libretroSystemName = "Sega - Saturn",
            raConsoleId = 39,
            rommSlugs = listOf("saturn", "sega-saturn"),
            extensions = setOf("chd", "cue", "iso", "m3u") + archiveExtensions,
            accentColorHex = 0xFFD97706,
            posterAspectRatio = 0.72f,
            isMultiDiscCapable = true
        ),
        ConsoleSystem(
            slug = "arcade",
            displayName = "Arcade / FBNeo",
            shortBadge = "ARC",
            manufacturer = "Arcade",
            generationLabel = "Coin-Op Classics",
            libretroSystemName = "FBNeo - Arcade Games",
            raConsoleId = 27,
            rommSlugs = listOf("arcade", "fbneo", "mame"),
            extensions = archiveExtensions,
            accentColorHex = 0xFFEC4899,
            posterAspectRatio = 0.75f
        ),
        ConsoleSystem(
            slug = "android",
            displayName = "Android Games",
            shortBadge = "APK",
            manufacturer = "Android",
            generationLabel = "Native Snapdragon Titles",
            libretroSystemName = null,
            raConsoleId = null,
            rommSlugs = emptyList(),
            extensions = emptySet(),
            accentColorHex = 0xFF10B981,
            posterAspectRatio = 1.0f,
            isVirtualAndroid = true
        )
    )

    val supportedRomSystems: List<ConsoleSystem>
        get() = systems.filter { !it.isVirtualAndroid }

    private val bySlug: Map<String, ConsoleSystem> = systems.associateBy { it.slug }

    private val aliasMap: Map<String, String> = buildMap {
        systems.forEach { sys ->
            put(sys.slug, sys.slug)
            put(sys.esdeFolderName.lowercase(), sys.slug)
            sys.rommSlugs.forEach { alias -> put(alias.lowercase(), sys.slug) }
        }
        put("ps1", "psx")
        put("ngc", "gc")
        put("gamecube", "gc")
        put("genesis", "md")
        put("megadrive", "md")
        put("dreamcast", "dc")
        put("n3ds", "3ds")
        put("sfc", "snes")
        put("famicom", "nes")
        put("nsw", "switch")
    }

    val emulatorPresets: List<EmulatorPreset> = listOf(
        // ── Nintendo DS ───────────────────────────────────────────────────────
        EmulatorPreset(
            id = "melonds",
            displayName = "melonDS Dual-Screen",
            consoleSlugs = setOf("nds"),
            packageName = "me.magnum.melonds",
            alternatePackageNames = listOf("me.magnum.melonds.nightly"),
            supportedExtensions = setOf("nds", "dsi", "ids", "zip", "7z"),
            preferredExtensions = setOf("nds", "dsi"),
            priorityPerConsole = mapOf("nds" to 100),
            launchRecipe = EmulatorLaunchRecipe.MELONDS,
            defaultReleasesSecondScreen = true
        ),
        EmulatorPreset(
            id = "drastic",
            displayName = "DraStic DS",
            consoleSlugs = setOf("nds"),
            packageName = "com.dsemu.drastic",
            supportedExtensions = setOf("nds", "zip", "7z"),
            preferredExtensions = setOf("nds"),
            priorityPerConsole = mapOf("nds" to 95),
            launchRecipe = EmulatorLaunchRecipe.DRASTIC,
            defaultReleasesSecondScreen = true
        ),
        EmulatorPreset(
            id = "ra_melonds",
            displayName = "RetroArch (melonDS DS)",
            consoleSlugs = setOf("nds"),
            packageName = "com.retroarch.aarch64",
            activityName = RETROARCH_ACTIVITY,
            retroArchCoreName = "melondsds_libretro_android.so",
            supportedExtensions = setOf("nds", "dsi", "ids", "zip", "7z"),
            priorityPerConsole = mapOf("nds" to 85),
            launchRecipe = EmulatorLaunchRecipe.RETROARCH,
            defaultReleasesSecondScreen = true
        ),
        EmulatorPreset(
            id = "ra_desmume",
            displayName = "RetroArch (DeSmuME)",
            consoleSlugs = setOf("nds"),
            packageName = "com.retroarch.aarch64",
            activityName = RETROARCH_ACTIVITY,
            retroArchCoreName = "desmume_libretro_android.so",
            supportedExtensions = setOf("nds", "zip", "7z"),
            priorityPerConsole = mapOf("nds" to 72),
            launchRecipe = EmulatorLaunchRecipe.RETROARCH,
            defaultReleasesSecondScreen = true
        ),

        // ── Nintendo 3DS ──────────────────────────────────────────────────────
        EmulatorPreset(
            id = "azahar",
            displayName = "Azahar 3DS",
            consoleSlugs = setOf("3ds"),
            packageName = "io.github.azahar_emu.azahar",
            alternatePackageNames = listOf("io.github.azahar_emu.azahar.plus"),
            supportedExtensions = setOf("3ds", "cci", "cia", "cxi", "3dsx"),
            preferredExtensions = setOf("cci", "3ds", "cia", "cxi"),
            priorityPerConsole = mapOf("3ds" to 100),
            launchRecipe = EmulatorLaunchRecipe.CITRA_FAMILY,
            defaultReleasesSecondScreen = true
        ),
        EmulatorPreset(
            id = "lime3ds",
            displayName = "Lime3DS",
            consoleSlugs = setOf("3ds"),
            packageName = "io.github.lime3ds.android",
            supportedExtensions = setOf("3ds", "cci", "cia", "cxi", "3dsx"),
            preferredExtensions = setOf("3ds", "cci", "cia"),
            priorityPerConsole = mapOf("3ds" to 92),
            launchRecipe = EmulatorLaunchRecipe.CITRA_FAMILY,
            defaultReleasesSecondScreen = true
        ),
        EmulatorPreset(
            id = "citra",
            displayName = "Citra 3DS",
            consoleSlugs = setOf("3ds"),
            packageName = "org.citra.citra_emu",
            alternatePackageNames = listOf("org.citra.citra_emu.canary", "org.citra.emu"),
            supportedExtensions = setOf("3ds", "cci", "cia", "cxi", "3dsx"),
            preferredExtensions = setOf("3ds", "cci", "cia"),
            priorityPerConsole = mapOf("3ds" to 86),
            launchRecipe = EmulatorLaunchRecipe.CITRA_FAMILY,
            defaultReleasesSecondScreen = true
        ),
        EmulatorPreset(
            id = "ra_citra",
            displayName = "RetroArch (Citra)",
            consoleSlugs = setOf("3ds"),
            packageName = "com.retroarch.aarch64",
            activityName = RETROARCH_ACTIVITY,
            retroArchCoreName = "citra_libretro_android.so",
            supportedExtensions = setOf("3ds", "cci", "cxi", "3dsx"),
            priorityPerConsole = mapOf("3ds" to 72),
            launchRecipe = EmulatorLaunchRecipe.RETROARCH,
            defaultReleasesSecondScreen = true
        ),

        // ── Game Boy Advance / Color / Classic ────────────────────────────────
        EmulatorPreset(
            id = "ra_mgba",
            displayName = "RetroArch (mGBA)",
            consoleSlugs = setOf("gba", "gbc", "gb"),
            packageName = "com.retroarch.aarch64",
            activityName = RETROARCH_ACTIVITY,
            retroArchCoreName = "mgba_libretro_android.so",
            supportedExtensions = setOf("gba", "agb", "gbc", "gb", "dmg", "zip", "7z"),
            preferredExtensions = setOf("gba", "agb"),
            priorityPerConsole = mapOf("gba" to 100, "gbc" to 88, "gb" to 88),
            launchRecipe = EmulatorLaunchRecipe.RETROARCH
        ),
        EmulatorPreset(
            id = "pizzaboy_a",
            displayName = "Pizza Boy A",
            consoleSlugs = setOf("gba"),
            packageName = "it.dbtecno.pizzaboygba",
            alternatePackageNames = listOf("it.dbtecno.pizzaboygbapro"),
            supportedExtensions = setOf("gba", "agb", "zip"),
            preferredExtensions = setOf("gba"),
            priorityPerConsole = mapOf("gba" to 96),
            launchRecipe = EmulatorLaunchRecipe.PIZZABOY
        ),
        EmulatorPreset(
            id = "myboy",
            displayName = "My Boy! GBA",
            consoleSlugs = setOf("gba"),
            packageName = "com.fastemulator.gba",
            alternatePackageNames = listOf("com.fastemulator.gbafree"),
            supportedExtensions = setOf("gba", "zip"),
            priorityPerConsole = mapOf("gba" to 84),
            launchRecipe = EmulatorLaunchRecipe.GENERIC_VIEW
        ),
        EmulatorPreset(
            id = "ra_gpsp",
            displayName = "RetroArch (gpSP)",
            consoleSlugs = setOf("gba"),
            packageName = "com.retroarch.aarch64",
            activityName = RETROARCH_ACTIVITY,
            retroArchCoreName = "gpsp_libretro_android.so",
            supportedExtensions = setOf("gba", "agb", "zip", "7z"),
            priorityPerConsole = mapOf("gba" to 82),
            launchRecipe = EmulatorLaunchRecipe.RETROARCH
        ),
        EmulatorPreset(
            id = "ra_vbam",
            displayName = "RetroArch (VBA-M)",
            consoleSlugs = setOf("gba", "gbc", "gb"),
            packageName = "com.retroarch.aarch64",
            activityName = RETROARCH_ACTIVITY,
            retroArchCoreName = "vbam_libretro_android.so",
            supportedExtensions = setOf("gba", "gbc", "gb", "zip", "7z"),
            priorityPerConsole = mapOf("gba" to 76, "gbc" to 70, "gb" to 70),
            launchRecipe = EmulatorLaunchRecipe.RETROARCH
        ),
        EmulatorPreset(
            id = "ra_vba_next",
            displayName = "RetroArch (VBA Next)",
            consoleSlugs = setOf("gba"),
            packageName = "com.retroarch.aarch64",
            activityName = RETROARCH_ACTIVITY,
            retroArchCoreName = "vba_next_libretro_android.so",
            supportedExtensions = setOf("gba", "zip", "7z"),
            priorityPerConsole = mapOf("gba" to 70),
            launchRecipe = EmulatorLaunchRecipe.RETROARCH
        ),
        EmulatorPreset(
            id = "ra_gambatte",
            displayName = "RetroArch (Gambatte)",
            consoleSlugs = setOf("gbc", "gb"),
            packageName = "com.retroarch.aarch64",
            activityName = RETROARCH_ACTIVITY,
            retroArchCoreName = "gambatte_libretro_android.so",
            supportedExtensions = setOf("gbc", "gb", "dmg", "zip", "7z"),
            preferredExtensions = setOf("gbc", "gb"),
            priorityPerConsole = mapOf("gbc" to 100, "gb" to 100),
            launchRecipe = EmulatorLaunchRecipe.RETROARCH
        ),
        EmulatorPreset(
            id = "ra_sameboy",
            displayName = "RetroArch (SameBoy)",
            consoleSlugs = setOf("gbc", "gb"),
            packageName = "com.retroarch.aarch64",
            activityName = RETROARCH_ACTIVITY,
            retroArchCoreName = "sameboy_libretro_android.so",
            supportedExtensions = setOf("gbc", "gb", "dmg", "zip", "7z"),
            priorityPerConsole = mapOf("gbc" to 95, "gb" to 95),
            launchRecipe = EmulatorLaunchRecipe.RETROARCH
        ),
        EmulatorPreset(
            id = "pizzaboy_c",
            displayName = "Pizza Boy C",
            consoleSlugs = setOf("gbc", "gb"),
            packageName = "it.dbtecno.pizzaboy",
            alternatePackageNames = listOf("it.dbtecno.pizzaboypro"),
            supportedExtensions = setOf("gbc", "gb", "zip"),
            priorityPerConsole = mapOf("gbc" to 92, "gb" to 92),
            launchRecipe = EmulatorLaunchRecipe.PIZZABOY
        ),

        // ── Super Nintendo & NES ──────────────────────────────────────────────
        EmulatorPreset(
            id = "ra_snes9x",
            displayName = "RetroArch (Snes9x)",
            consoleSlugs = setOf("snes"),
            packageName = "com.retroarch.aarch64",
            activityName = RETROARCH_ACTIVITY,
            retroArchCoreName = "snes9x_libretro_android.so",
            supportedExtensions = setOf("sfc", "smc", "fig", "zip", "7z"),
            preferredExtensions = setOf("sfc", "smc"),
            priorityPerConsole = mapOf("snes" to 100),
            launchRecipe = EmulatorLaunchRecipe.RETROARCH
        ),
        EmulatorPreset(
            id = "ra_bsnes",
            displayName = "RetroArch (bsnes)",
            consoleSlugs = setOf("snes"),
            packageName = "com.retroarch.aarch64",
            activityName = RETROARCH_ACTIVITY,
            retroArchCoreName = "bsnes_libretro_android.so",
            supportedExtensions = setOf("sfc", "smc", "zip", "7z"),
            priorityPerConsole = mapOf("snes" to 90),
            launchRecipe = EmulatorLaunchRecipe.RETROARCH
        ),
        EmulatorPreset(
            id = "snes9x_ex",
            displayName = "Snes9x EX+",
            consoleSlugs = setOf("snes"),
            packageName = "com.explusalpha.Snes9xPlus",
            supportedExtensions = setOf("sfc", "smc", "fig", "zip", "7z"),
            priorityPerConsole = mapOf("snes" to 84),
            launchRecipe = EmulatorLaunchRecipe.GENERIC_VIEW
        ),
        EmulatorPreset(
            id = "ra_mesen",
            displayName = "RetroArch (Mesen)",
            consoleSlugs = setOf("nes"),
            packageName = "com.retroarch.aarch64",
            activityName = RETROARCH_ACTIVITY,
            retroArchCoreName = "mesen_libretro_android.so",
            supportedExtensions = setOf("nes", "fds", "unf", "zip", "7z"),
            preferredExtensions = setOf("nes", "fds"),
            priorityPerConsole = mapOf("nes" to 100),
            launchRecipe = EmulatorLaunchRecipe.RETROARCH
        ),
        EmulatorPreset(
            id = "ra_nestopia",
            displayName = "RetroArch (Nestopia UE)",
            consoleSlugs = setOf("nes"),
            packageName = "com.retroarch.aarch64",
            activityName = RETROARCH_ACTIVITY,
            retroArchCoreName = "nestopia_libretro_android.so",
            supportedExtensions = setOf("nes", "fds", "unf", "zip", "7z"),
            priorityPerConsole = mapOf("nes" to 92),
            launchRecipe = EmulatorLaunchRecipe.RETROARCH
        ),
        EmulatorPreset(
            id = "ra_fceumm",
            displayName = "RetroArch (FCEUmm)",
            consoleSlugs = setOf("nes"),
            packageName = "com.retroarch.aarch64",
            activityName = RETROARCH_ACTIVITY,
            retroArchCoreName = "fceumm_libretro_android.so",
            supportedExtensions = setOf("nes", "fds", "unf", "zip", "7z"),
            priorityPerConsole = mapOf("nes" to 86),
            launchRecipe = EmulatorLaunchRecipe.RETROARCH
        ),
        EmulatorPreset(
            id = "nes_emu",
            displayName = "NES.emu",
            consoleSlugs = setOf("nes"),
            packageName = "com.explusalpha.NesEmu",
            supportedExtensions = setOf("nes", "fds", "unf", "zip", "7z"),
            priorityPerConsole = mapOf("nes" to 80),
            launchRecipe = EmulatorLaunchRecipe.GENERIC_VIEW
        ),

        // ── Nintendo 64 / GameCube / Wii / Switch ─────────────────────────────
        EmulatorPreset(
            id = "m64plus_fz",
            displayName = "M64Plus FZ",
            consoleSlugs = setOf("n64"),
            packageName = "org.mupen64plusae.v3.fzurita",
            alternatePackageNames = listOf("org.mupen64plusae.v3.fzurita.pro"),
            supportedExtensions = setOf("z64", "n64", "v64", "ndd", "zip", "7z"),
            preferredExtensions = setOf("z64", "n64", "v64"),
            priorityPerConsole = mapOf("n64" to 100),
            launchRecipe = EmulatorLaunchRecipe.M64PLUS_FZ
        ),
        EmulatorPreset(
            id = "ra_mupen64plus_next",
            displayName = "RetroArch (Mupen64Plus-Next)",
            consoleSlugs = setOf("n64"),
            packageName = "com.retroarch.aarch64",
            activityName = RETROARCH_ACTIVITY,
            retroArchCoreName = "mupen64plus_next_gles3_libretro_android.so",
            supportedExtensions = setOf("z64", "n64", "v64", "zip", "7z"),
            priorityPerConsole = mapOf("n64" to 90),
            launchRecipe = EmulatorLaunchRecipe.RETROARCH
        ),
        EmulatorPreset(
            id = "ra_parallel_n64",
            displayName = "RetroArch (ParaLLEl N64)",
            consoleSlugs = setOf("n64"),
            packageName = "com.retroarch.aarch64",
            activityName = RETROARCH_ACTIVITY,
            retroArchCoreName = "parallel_n64_libretro_android.so",
            supportedExtensions = setOf("z64", "n64", "v64", "zip", "7z"),
            priorityPerConsole = mapOf("n64" to 78),
            launchRecipe = EmulatorLaunchRecipe.RETROARCH
        ),
        EmulatorPreset(
            id = "dolphin",
            displayName = "Dolphin Emulator",
            consoleSlugs = setOf("gc", "wii"),
            packageName = "org.dolphinemu.dolphinemu",
            alternatePackageNames = listOf("org.dolphinemu.mmjr", "org.mm.jr"),
            supportedExtensions = setOf("rvz", "iso", "gcm", "gcz", "ciso", "dol", "wbfs", "wia"),
            preferredExtensions = setOf("rvz", "wbfs", "wia", "iso"),
            priorityPerConsole = mapOf("gc" to 100, "wii" to 100),
            launchRecipe = EmulatorLaunchRecipe.DOLPHIN
        ),
        EmulatorPreset(
            id = "ra_dolphin",
            displayName = "RetroArch (Dolphin)",
            consoleSlugs = setOf("gc", "wii"),
            packageName = "com.retroarch.aarch64",
            activityName = RETROARCH_ACTIVITY,
            retroArchCoreName = "dolphin_libretro_android.so",
            supportedExtensions = setOf("rvz", "iso", "gcm", "gcz", "wbfs", "wia"),
            priorityPerConsole = mapOf("gc" to 78, "wii" to 78),
            launchRecipe = EmulatorLaunchRecipe.RETROARCH
        ),
        EmulatorPreset(
            id = "eden",
            displayName = "Eden Switch",
            consoleSlugs = setOf("switch"),
            packageName = "dev.eden.eden_emulator",
            supportedExtensions = setOf("nsp", "xci", "nsz", "nro"),
            preferredExtensions = setOf("nsp", "xci"),
            priorityPerConsole = mapOf("switch" to 100),
            launchRecipe = EmulatorLaunchRecipe.SWITCH_FORK
        ),
        EmulatorPreset(
            id = "citron",
            displayName = "Citron Switch",
            consoleSlugs = setOf("switch"),
            packageName = "org.citron.citron_emu",
            supportedExtensions = setOf("nsp", "xci", "nsz", "nro"),
            preferredExtensions = setOf("nsp", "xci"),
            priorityPerConsole = mapOf("switch" to 95),
            launchRecipe = EmulatorLaunchRecipe.SWITCH_FORK
        ),
        EmulatorPreset(
            id = "sudachi",
            displayName = "Sudachi Switch",
            consoleSlugs = setOf("switch"),
            packageName = "org.sudachi.sudachi_emu",
            supportedExtensions = setOf("nsp", "xci", "nsz", "nro"),
            preferredExtensions = setOf("nsp", "xci"),
            priorityPerConsole = mapOf("switch" to 90),
            launchRecipe = EmulatorLaunchRecipe.SWITCH_FORK
        ),
        EmulatorPreset(
            id = "yuzu",
            displayName = "Yuzu Switch",
            consoleSlugs = setOf("switch"),
            packageName = "org.yuzu.yuzu_emu",
            supportedExtensions = setOf("nsp", "xci", "nro"),
            priorityPerConsole = mapOf("switch" to 82),
            launchRecipe = EmulatorLaunchRecipe.SWITCH_FORK
        ),

        // ── Sony PlayStation / PS2 / PSP ──────────────────────────────────────
        EmulatorPreset(
            id = "duckstation",
            displayName = "DuckStation",
            consoleSlugs = setOf("psx"),
            packageName = "com.github.stenzek.duckstation",
            supportedExtensions = setOf("chd", "pbp", "cue", "iso", "m3u"),
            preferredExtensions = setOf("chd", "m3u", "pbp"),
            supportsMultiDiscM3u = true,
            supportsChd = true,
            priorityPerConsole = mapOf("psx" to 100),
            launchRecipe = EmulatorLaunchRecipe.DUCKSTATION
        ),
        EmulatorPreset(
            id = "ra_swanstation",
            displayName = "RetroArch (SwanStation)",
            consoleSlugs = setOf("psx"),
            packageName = "com.retroarch.aarch64",
            activityName = RETROARCH_ACTIVITY,
            retroArchCoreName = "swanstation_libretro_android.so",
            supportedExtensions = setOf("chd", "pbp", "cue", "iso", "m3u"),
            preferredExtensions = setOf("chd", "m3u", "pbp"),
            supportsMultiDiscM3u = true,
            supportsChd = true,
            priorityPerConsole = mapOf("psx" to 94),
            launchRecipe = EmulatorLaunchRecipe.RETROARCH
        ),
        EmulatorPreset(
            id = "ra_beetle_psx_hw",
            displayName = "RetroArch (Beetle PSX HW)",
            consoleSlugs = setOf("psx"),
            packageName = "com.retroarch.aarch64",
            activityName = RETROARCH_ACTIVITY,
            retroArchCoreName = "mednafen_psx_hw_libretro_android.so",
            supportedExtensions = setOf("chd", "pbp", "cue", "m3u"),
            supportsMultiDiscM3u = true,
            supportsChd = true,
            priorityPerConsole = mapOf("psx" to 88),
            launchRecipe = EmulatorLaunchRecipe.RETROARCH
        ),
        EmulatorPreset(
            id = "ra_pcsx_rearmed",
            displayName = "RetroArch (PCSX ReARMed)",
            consoleSlugs = setOf("psx"),
            packageName = "com.retroarch.aarch64",
            activityName = RETROARCH_ACTIVITY,
            retroArchCoreName = "pcsx_rearmed_libretro_android.so",
            supportedExtensions = setOf("chd", "pbp", "cue", "iso", "m3u"),
            supportsMultiDiscM3u = true,
            supportsChd = true,
            priorityPerConsole = mapOf("psx" to 80),
            launchRecipe = EmulatorLaunchRecipe.RETROARCH
        ),
        EmulatorPreset(
            id = "nethersx2",
            displayName = "NetherSX2 / AetherSX2",
            consoleSlugs = setOf("ps2"),
            packageName = "xyz.aethersx2.android",
            supportedExtensions = setOf("chd", "iso", "cso", "zso", "gz"),
            preferredExtensions = setOf("chd", "iso"),
            supportsChd = true,
            priorityPerConsole = mapOf("ps2" to 100),
            launchRecipe = EmulatorLaunchRecipe.NETHERSX2
        ),
        EmulatorPreset(
            id = "ra_pcsx2",
            displayName = "RetroArch (LRPS2)",
            consoleSlugs = setOf("ps2"),
            packageName = "com.retroarch.aarch64",
            activityName = RETROARCH_ACTIVITY,
            retroArchCoreName = "pcsx2_libretro_android.so",
            supportedExtensions = setOf("chd", "iso", "cso", "gz"),
            supportsChd = true,
            priorityPerConsole = mapOf("ps2" to 72),
            launchRecipe = EmulatorLaunchRecipe.RETROARCH
        ),
        EmulatorPreset(
            id = "ppsspp_gold",
            displayName = "PPSSPP Gold",
            consoleSlugs = setOf("psp"),
            packageName = "org.ppsspp.ppssppgold",
            supportedExtensions = setOf("iso", "cso", "chd", "pbp"),
            preferredExtensions = setOf("chd", "iso", "cso"),
            supportsChd = true,
            priorityPerConsole = mapOf("psp" to 100),
            launchRecipe = EmulatorLaunchRecipe.PPSSPP
        ),
        EmulatorPreset(
            id = "ppsspp",
            displayName = "PPSSPP",
            consoleSlugs = setOf("psp"),
            packageName = "org.ppsspp.ppsspp",
            supportedExtensions = setOf("iso", "cso", "chd", "pbp"),
            preferredExtensions = setOf("chd", "iso", "cso"),
            supportsChd = true,
            priorityPerConsole = mapOf("psp" to 98),
            launchRecipe = EmulatorLaunchRecipe.PPSSPP
        ),
        EmulatorPreset(
            id = "ra_ppsspp",
            displayName = "RetroArch (PPSSPP)",
            consoleSlugs = setOf("psp"),
            packageName = "com.retroarch.aarch64",
            activityName = RETROARCH_ACTIVITY,
            retroArchCoreName = "ppsspp_libretro_android.so",
            supportedExtensions = setOf("iso", "cso", "chd", "pbp"),
            supportsChd = true,
            priorityPerConsole = mapOf("psp" to 82),
            launchRecipe = EmulatorLaunchRecipe.RETROARCH
        ),

        // ── Sega Dreamcast / Genesis / Saturn ─────────────────────────────────
        EmulatorPreset(
            id = "flycast",
            displayName = "Flycast",
            consoleSlugs = setOf("dc"),
            packageName = "com.flycast.emulator",
            supportedExtensions = setOf("chd", "gdi", "cdi", "cue", "m3u"),
            preferredExtensions = setOf("chd", "m3u", "gdi"),
            supportsMultiDiscM3u = true,
            supportsChd = true,
            priorityPerConsole = mapOf("dc" to 100),
            launchRecipe = EmulatorLaunchRecipe.FLYCAST
        ),
        EmulatorPreset(
            id = "redream",
            displayName = "Redream",
            consoleSlugs = setOf("dc"),
            packageName = "io.recompiled.redream",
            supportedExtensions = setOf("chd", "gdi", "cdi", "cue"),
            preferredExtensions = setOf("chd", "gdi"),
            supportsChd = true,
            priorityPerConsole = mapOf("dc" to 92),
            launchRecipe = EmulatorLaunchRecipe.REDREAM
        ),
        EmulatorPreset(
            id = "ra_flycast",
            displayName = "RetroArch (Flycast)",
            consoleSlugs = setOf("dc"),
            packageName = "com.retroarch.aarch64",
            activityName = RETROARCH_ACTIVITY,
            retroArchCoreName = "flycast_libretro_android.so",
            supportedExtensions = setOf("chd", "gdi", "cdi", "cue", "m3u"),
            preferredExtensions = setOf("chd", "m3u"),
            supportsMultiDiscM3u = true,
            supportsChd = true,
            priorityPerConsole = mapOf("dc" to 88),
            launchRecipe = EmulatorLaunchRecipe.RETROARCH
        ),
        EmulatorPreset(
            id = "ra_genesis_gx",
            displayName = "RetroArch (Genesis Plus GX)",
            consoleSlugs = setOf("md"),
            packageName = "com.retroarch.aarch64",
            activityName = RETROARCH_ACTIVITY,
            retroArchCoreName = "genesis_plus_gx_libretro_android.so",
            supportedExtensions = setOf("md", "gen", "smd", "bin", "chd", "zip", "7z"),
            preferredExtensions = setOf("md", "gen", "chd"),
            supportsMultiDiscM3u = true,
            supportsChd = true,
            priorityPerConsole = mapOf("md" to 100),
            launchRecipe = EmulatorLaunchRecipe.RETROARCH
        ),
        EmulatorPreset(
            id = "ra_picodrive",
            displayName = "RetroArch (PicoDrive)",
            consoleSlugs = setOf("md"),
            packageName = "com.retroarch.aarch64",
            activityName = RETROARCH_ACTIVITY,
            retroArchCoreName = "picodrive_libretro_android.so",
            supportedExtensions = setOf("md", "gen", "smd", "bin", "chd", "zip", "7z"),
            supportsChd = true,
            priorityPerConsole = mapOf("md" to 88),
            launchRecipe = EmulatorLaunchRecipe.RETROARCH
        ),
        EmulatorPreset(
            id = "md_emu",
            displayName = "MD.emu",
            consoleSlugs = setOf("md"),
            packageName = "com.explusalpha.MdEmu",
            supportedExtensions = setOf("md", "gen", "smd", "bin", "zip", "7z"),
            priorityPerConsole = mapOf("md" to 84),
            launchRecipe = EmulatorLaunchRecipe.GENERIC_VIEW
        ),
        EmulatorPreset(
            id = "ra_beetle_saturn",
            displayName = "RetroArch (Beetle Saturn)",
            consoleSlugs = setOf("saturn"),
            packageName = "com.retroarch.aarch64",
            activityName = RETROARCH_ACTIVITY,
            retroArchCoreName = "mednafen_saturn_libretro_android.so",
            supportedExtensions = setOf("chd", "cue", "m3u"),
            preferredExtensions = setOf("chd", "m3u"),
            supportsMultiDiscM3u = true,
            supportsChd = true,
            priorityPerConsole = mapOf("saturn" to 96),
            launchRecipe = EmulatorLaunchRecipe.RETROARCH
        ),
        EmulatorPreset(
            id = "yabasanshiro",
            displayName = "Yaba Sanshiro 2",
            consoleSlugs = setOf("saturn"),
            packageName = "org.devmiyax.yabasanshioro2",
            alternatePackageNames = listOf("org.devmiyax.yabasanshioro2.pro"),
            supportedExtensions = setOf("chd", "cue", "iso", "zip"),
            preferredExtensions = setOf("chd", "iso"),
            supportsChd = true,
            priorityPerConsole = mapOf("saturn" to 94),
            launchRecipe = EmulatorLaunchRecipe.YABA_SANSHIRO
        ),
        EmulatorPreset(
            id = "ra_kronos",
            displayName = "RetroArch (Kronos)",
            consoleSlugs = setOf("saturn"),
            packageName = "com.retroarch.aarch64",
            activityName = RETROARCH_ACTIVITY,
            retroArchCoreName = "kronos_libretro_android.so",
            supportedExtensions = setOf("chd", "cue", "iso"),
            supportsChd = true,
            priorityPerConsole = mapOf("saturn" to 82),
            launchRecipe = EmulatorLaunchRecipe.RETROARCH
        ),

        // ── Arcade ────────────────────────────────────────────────────────────
        EmulatorPreset(
            id = "ra_fbneo",
            displayName = "RetroArch (FBNeo)",
            consoleSlugs = setOf("arcade"),
            packageName = "com.retroarch.aarch64",
            activityName = RETROARCH_ACTIVITY,
            retroArchCoreName = "fbneo_libretro_android.so",
            supportedExtensions = setOf("zip", "7z"),
            preferredExtensions = setOf("zip", "7z"),
            priorityPerConsole = mapOf("arcade" to 100),
            launchRecipe = EmulatorLaunchRecipe.RETROARCH
        ),
        EmulatorPreset(
            id = "ra_mame",
            displayName = "RetroArch (MAME Current)",
            consoleSlugs = setOf("arcade"),
            packageName = "com.retroarch.aarch64",
            activityName = RETROARCH_ACTIVITY,
            retroArchCoreName = "mame_libretro_android.so",
            supportedExtensions = setOf("zip", "7z"),
            priorityPerConsole = mapOf("arcade" to 90),
            launchRecipe = EmulatorLaunchRecipe.RETROARCH
        ),
        EmulatorPreset(
            id = "ra_mame2003_plus",
            displayName = "RetroArch (MAME 2003-Plus)",
            consoleSlugs = setOf("arcade"),
            packageName = "com.retroarch.aarch64",
            activityName = RETROARCH_ACTIVITY,
            retroArchCoreName = "mame2003_plus_libretro_android.so",
            supportedExtensions = setOf("zip", "7z"),
            priorityPerConsole = mapOf("arcade" to 82),
            launchRecipe = EmulatorLaunchRecipe.RETROARCH
        )
    )

    val allRetroArchCorePresets: List<EmulatorPreset>
        get() = emulatorPresets.filter { it.isRetroArchCore }

    val allStandalonePresets: List<EmulatorPreset>
        get() = emulatorPresets.filter { !it.isRetroArchCore }

    fun findByFolderOrRommSlug(rawSlug: String): ConsoleSystem? {
        val normalized = rawSlug.trim().lowercase()
        val canonical = aliasMap[normalized] ?: return null
        return bySlug[canonical]
    }

    fun getBySlug(slug: String): ConsoleSystem? = bySlug[slug.lowercase()]

    fun esdeFolderNameFor(slug: String): String =
        getBySlug(slug)?.esdeFolderName ?: slug.lowercase()

    fun presetsForConsole(slug: String): List<EmulatorPreset> =
        emulatorPresets
            .filter { slug in it.consoleSlugs }
            .sortedByDescending { it.priorityFor(slug) }

    fun standalonePresetsForConsole(slug: String): List<EmulatorPreset> =
        presetsForConsole(slug).filter { !it.isRetroArchCore }

    fun retroArchPresetsForConsole(slug: String): List<EmulatorPreset> =
        presetsForConsole(slug).filter { it.isRetroArchCore }

    fun findPresetById(id: String?): EmulatorPreset? =
        if (id.isNullOrBlank()) null else emulatorPresets.firstOrNull { it.id == id }

    fun findPresetByCoreFile(coreFileName: String?): EmulatorPreset? {
        val normalized = coreFileName?.trim()?.lowercase() ?: return null
        if (normalized.isBlank()) return null
        return emulatorPresets.firstOrNull {
            it.retroArchCoreName.equals(normalized, ignoreCase = true)
        }
    }

    fun findPresetByPackage(packageName: String?): EmulatorPreset? {
        val clean = packageName?.trim() ?: return null
        if (clean.isBlank()) return null
        return allStandalonePresets.firstOrNull { clean in it.allCandidatePackages }
    }

    fun findRetroArchVariant(packageName: String?): RetroArchVariant? =
        retroArchVariants.firstOrNull { it.packageName == packageName }

    fun defaultPresetForConsole(slug: String): EmulatorPreset? =
        presetsForConsole(slug).firstOrNull()

    fun isKnownBiosOrNonGameFile(fileName: String): Boolean {
        val lower = fileName.lowercase()
        val ignoredPrefixes = listOf("scph", "bios", "firmware", "nand", "dsi_bios", "gba_bios")
        val ignoredExtensions = setOf("sav", "srm", "dsv", "rtc", "state", "txt", "nfo", "xml", "json", "png", "jpg", "jpeg")
        val ext = lower.substringAfterLast('.', "")
        if (ext in ignoredExtensions) return true
        return ignoredPrefixes.any { lower.startsWith(it) }
    }
}
