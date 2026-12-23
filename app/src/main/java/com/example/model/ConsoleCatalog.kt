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
    CEMU,
    VITA3K,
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
    val isMultiDiscCapable: Boolean = false,
    val preferRetroArchRecommendation: Boolean = false
)

data class EmulatorPreset(
    val id: String,
    val displayName: String,
    val consoleSlugs: Set<String>,
    val packageName: String,
    val activityName: String? = null,
    val retroArchCoreName: String? = null,
    val retroArchCoreDisplayName: String? = null,
    val alternatePackageNames: List<String> = emptyList(),
    val supportedExtensions: Set<String> = emptySet(),
    val preferredExtensions: Set<String> = emptySet(),
    val supportsMultiDiscM3u: Boolean = false,
    val supportsChd: Boolean = false,
    val priorityPerConsole: Map<String, Int> = emptyMap(),
    val launchRecipe: EmulatorLaunchRecipe = EmulatorLaunchRecipe.GENERIC_VIEW,
    val defaultReleasesSecondScreen: Boolean = false,
    val isDualScreenFork: Boolean = false,
    val isObtainiumCurated: Boolean = false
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

    val manufacturerOrder: List<String> = listOf(
        "Nintendo",
        "Sony",
        "Microsoft",
        "Sega",
        "Arcade",
        "Home & Indie"
    )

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
            posterAspectRatio = 1.0f,
            preferRetroArchRecommendation = true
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
            posterAspectRatio = 1.0f,
            preferRetroArchRecommendation = true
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
            posterAspectRatio = 1.0f,
            preferRetroArchRecommendation = true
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
            posterAspectRatio = 1.32f,
            preferRetroArchRecommendation = true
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
            posterAspectRatio = 0.74f,
            preferRetroArchRecommendation = true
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
            slug = "wiiu",
            displayName = "Nintendo Wii U",
            shortBadge = "WIIU",
            manufacturer = "Nintendo",
            generationLabel = "HD Dual-Screen Console",
            libretroSystemName = "Nintendo - Wii U",
            raConsoleId = null,
            rommSlugs = listOf("wiiu", "wii-u", "nintendo-wii-u"),
            extensions = setOf("wua", "wux", "wud", "rpx", "wuhb"),
            accentColorHex = 0xFF00A8E8,
            posterAspectRatio = 0.72f,
            esdeFolderName = "wiiu",
            isDualScreenNative = true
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
            slug = "psvita",
            displayName = "PlayStation Vita",
            shortBadge = "VITA",
            manufacturer = "Sony",
            generationLabel = "OLED Handheld Console",
            libretroSystemName = "Sony - PlayStation Vita",
            raConsoleId = null,
            rommSlugs = listOf("psvita", "vita", "playstation-vita"),
            extensions = setOf("vpk", "psvita") + archiveExtensions,
            accentColorHex = 0xFF0284C7,
            posterAspectRatio = 0.78f,
            esdeFolderName = "psvita"
        ),
        ConsoleSystem(
            slug = "ps3",
            displayName = "PlayStation 3",
            shortBadge = "PS3",
            manufacturer = "Sony",
            generationLabel = "HD Cell Console",
            libretroSystemName = "Sony - PlayStation 3",
            raConsoleId = null,
            rommSlugs = listOf("ps3", "playstation-3"),
            extensions = setOf("iso", "pkg", "ps3", "bin"),
            accentColorHex = 0xFF1D4ED8,
            posterAspectRatio = 0.85f,
            esdeFolderName = "ps3"
        ),
        ConsoleSystem(
            slug = "ps4",
            displayName = "PlayStation 4",
            shortBadge = "PS4",
            manufacturer = "Sony",
            generationLabel = "x86 HD Console",
            libretroSystemName = "Sony - PlayStation 4",
            raConsoleId = null,
            rommSlugs = listOf("ps4", "playstation-4"),
            extensions = setOf("pkg", "iso", "ps4"),
            accentColorHex = 0xFF1E40AF,
            posterAspectRatio = 0.78f,
            esdeFolderName = "ps4"
        ),
        ConsoleSystem(
            slug = "xbox",
            displayName = "Original Xbox",
            shortBadge = "XBOX",
            manufacturer = "Microsoft",
            generationLabel = "128-Bit Console",
            libretroSystemName = "Microsoft - Xbox",
            raConsoleId = null,
            rommSlugs = listOf("xbox", "microsoft-xbox"),
            extensions = setOf("xiso", "iso", "cci"),
            accentColorHex = 0xFF10B981,
            posterAspectRatio = 0.72f,
            esdeFolderName = "xbox"
        ),
        ConsoleSystem(
            slug = "xbox360",
            displayName = "Xbox 360",
            shortBadge = "X360",
            manufacturer = "Microsoft",
            generationLabel = "HD Console",
            libretroSystemName = "Microsoft - Xbox 360",
            raConsoleId = null,
            rommSlugs = listOf("xbox360", "x360", "xbox-360"),
            extensions = setOf("iso", "xex", "zar", "god"),
            accentColorHex = 0xFF22C55E,
            posterAspectRatio = 0.72f,
            esdeFolderName = "xbox360"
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
            esdeFolderName = "megadrive",
            preferRetroArchRecommendation = true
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
            isMultiDiscCapable = true,
            preferRetroArchRecommendation = true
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
            posterAspectRatio = 0.75f,
            preferRetroArchRecommendation = true
        ),
        ConsoleSystem(
            slug = "pico8",
            displayName = "PICO-8",
            shortBadge = "P8",
            manufacturer = "Home & Indie",
            generationLabel = "Fantasy Console",
            libretroSystemName = "PICO-8",
            raConsoleId = null,
            rommSlugs = listOf("pico8", "pico-8"),
            extensions = setOf("p8", "png") + archiveExtensions,
            accentColorHex = 0xFFFF004D,
            posterAspectRatio = 1.0f,
            esdeFolderName = "pico8"
        ),
        ConsoleSystem(
            slug = "scummvm",
            displayName = "ScummVM",
            shortBadge = "SCUMM",
            manufacturer = "Home & Indie",
            generationLabel = "Classic Adventures & RPGs",
            libretroSystemName = "ScummVM",
            raConsoleId = null,
            rommSlugs = listOf("scummvm", "svm"),
            extensions = setOf("scummvm", "svm") + archiveExtensions,
            accentColorHex = 0xFFF59E0B,
            posterAspectRatio = 0.80f,
            esdeFolderName = "scummvm"
        ),
        ConsoleSystem(
            slug = "flash",
            displayName = "Adobe Flash",
            shortBadge = "SWF",
            manufacturer = "Home & Indie",
            generationLabel = "Classic Web Games",
            libretroSystemName = null,
            raConsoleId = null,
            rommSlugs = listOf("flash", "swf"),
            extensions = setOf("swf"),
            accentColorHex = 0xFFDC2626,
            posterAspectRatio = 1.25f,
            esdeFolderName = "flash"
        ),
        ConsoleSystem(
            slug = "kirikiri",
            displayName = "KiriKiri Visual Novels",
            shortBadge = "KRKR",
            manufacturer = "Home & Indie",
            generationLabel = "Visual Novel Engine",
            libretroSystemName = null,
            raConsoleId = null,
            rommSlugs = listOf("kirikiri", "krkr", "xp3"),
            extensions = setOf("xp3", "exe") + archiveExtensions,
            accentColorHex = 0xFFC084FC,
            posterAspectRatio = 0.72f,
            esdeFolderName = "kirikiri"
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
        put("wii-u", "wiiu")
        put("vita", "psvita")
        put("x360", "xbox360")
        put("pico-8", "pico8")
        put("swf", "flash")
        put("krkr", "kirikiri")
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
            defaultReleasesSecondScreen = true,
            isObtainiumCurated = true
        ),
        EmulatorPreset(
            id = "watermelonds",
            displayName = "WatermelonDS",
            consoleSlugs = setOf("nds"),
            packageName = "me.magnum.melondualds",
            supportedExtensions = setOf("nds", "dsi", "ids", "zip", "7z"),
            preferredExtensions = setOf("nds", "dsi"),
            priorityPerConsole = mapOf("nds" to 98),
            launchRecipe = EmulatorLaunchRecipe.MELONDS,
            defaultReleasesSecondScreen = true,
            isDualScreenFork = true,
            isObtainiumCurated = true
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
            defaultReleasesSecondScreen = true,
            isObtainiumCurated = false
        ),
        EmulatorPreset(
            id = "ra_melonds",
            displayName = "RetroArch (melonDS DS)",
            consoleSlugs = setOf("nds"),
            packageName = "com.retroarch.aarch64",
            activityName = RETROARCH_ACTIVITY,
            retroArchCoreName = "melondsds_libretro_android.so",
            retroArchCoreDisplayName = "Nintendo - DS (melonDS DS)",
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
            retroArchCoreDisplayName = "Nintendo - DS (DeSmuME)",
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
            packageName = "org.azahar_emu.azahar",
            alternatePackageNames = listOf("io.github.azahar_emu.azahar", "io.github.azahar_emu.azahar.plus"),
            supportedExtensions = setOf("3ds", "cci", "cia", "cxi", "3dsx"),
            preferredExtensions = setOf("cci", "3ds", "cia", "cxi"),
            priorityPerConsole = mapOf("3ds" to 100),
            launchRecipe = EmulatorLaunchRecipe.CITRA_FAMILY,
            defaultReleasesSecondScreen = true,
            isDualScreenFork = true,
            isObtainiumCurated = true
        ),
        EmulatorPreset(
            id = "azahar_rf",
            displayName = "Azahar RF",
            consoleSlugs = setOf("3ds"),
            packageName = "io.github.rfandango.azahar",
            supportedExtensions = setOf("3ds", "cci", "cia", "cxi", "3dsx"),
            preferredExtensions = setOf("cci", "3ds", "cia", "cxi"),
            priorityPerConsole = mapOf("3ds" to 96),
            launchRecipe = EmulatorLaunchRecipe.CITRA_FAMILY,
            defaultReleasesSecondScreen = true,
            isDualScreenFork = true,
            isObtainiumCurated = true
        ),
        EmulatorPreset(
            id = "citra_mmj",
            displayName = "Citra MMJ",
            consoleSlugs = setOf("3ds"),
            packageName = "org.citra.emu",
            supportedExtensions = setOf("3ds", "cci", "cia", "cxi", "3dsx"),
            preferredExtensions = setOf("3ds", "cci", "cia"),
            priorityPerConsole = mapOf("3ds" to 90),
            launchRecipe = EmulatorLaunchRecipe.CITRA_FAMILY,
            defaultReleasesSecondScreen = true,
            isObtainiumCurated = true
        ),
        EmulatorPreset(
            id = "lime3ds",
            displayName = "Lime3DS",
            consoleSlugs = setOf("3ds"),
            packageName = "io.github.lime3ds.android",
            supportedExtensions = setOf("3ds", "cci", "cia", "cxi", "3dsx"),
            preferredExtensions = setOf("3ds", "cci", "cia"),
            priorityPerConsole = mapOf("3ds" to 88),
            launchRecipe = EmulatorLaunchRecipe.CITRA_FAMILY,
            defaultReleasesSecondScreen = true,
            isObtainiumCurated = false
        ),
        EmulatorPreset(
            id = "citra",
            displayName = "Citra 3DS",
            consoleSlugs = setOf("3ds"),
            packageName = "org.citra.citra_emu",
            alternatePackageNames = listOf("org.citra.citra_emu.canary"),
            supportedExtensions = setOf("3ds", "cci", "cia", "cxi", "3dsx"),
            preferredExtensions = setOf("3ds", "cci", "cia"),
            priorityPerConsole = mapOf("3ds" to 84),
            launchRecipe = EmulatorLaunchRecipe.CITRA_FAMILY,
            defaultReleasesSecondScreen = true,
            isObtainiumCurated = false
        ),
        EmulatorPreset(
            id = "ra_citra",
            displayName = "RetroArch (Citra)",
            consoleSlugs = setOf("3ds"),
            packageName = "com.retroarch.aarch64",
            activityName = RETROARCH_ACTIVITY,
            retroArchCoreName = "citra_libretro_android.so",
            retroArchCoreDisplayName = "Nintendo - 3DS (Citra)",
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
            retroArchCoreDisplayName = "Nintendo - Game Boy Advance (mGBA)",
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
            launchRecipe = EmulatorLaunchRecipe.PIZZABOY,
            isObtainiumCurated = false
        ),
        EmulatorPreset(
            id = "myboy",
            displayName = "My Boy! GBA",
            consoleSlugs = setOf("gba"),
            packageName = "com.fastemulator.gba",
            alternatePackageNames = listOf("com.fastemulator.gbafree"),
            supportedExtensions = setOf("gba", "zip"),
            priorityPerConsole = mapOf("gba" to 84),
            launchRecipe = EmulatorLaunchRecipe.GENERIC_VIEW,
            isObtainiumCurated = false
        ),
        EmulatorPreset(
            id = "ra_gpsp",
            displayName = "RetroArch (gpSP)",
            consoleSlugs = setOf("gba"),
            packageName = "com.retroarch.aarch64",
            activityName = RETROARCH_ACTIVITY,
            retroArchCoreName = "gpsp_libretro_android.so",
            retroArchCoreDisplayName = "Nintendo - Game Boy Advance (gpSP)",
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
            retroArchCoreDisplayName = "Nintendo - Game Boy Advance (VBA-M)",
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
            retroArchCoreDisplayName = "Nintendo - Game Boy Advance (VBA Next)",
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
            retroArchCoreDisplayName = "Nintendo - Game Boy / Color (Gambatte)",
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
            retroArchCoreDisplayName = "Nintendo - Game Boy / Color (SameBoy)",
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
            launchRecipe = EmulatorLaunchRecipe.PIZZABOY,
            isObtainiumCurated = false
        ),

        // ── Super Nintendo & NES ──────────────────────────────────────────────
        EmulatorPreset(
            id = "ra_snes9x",
            displayName = "RetroArch (Snes9x)",
            consoleSlugs = setOf("snes"),
            packageName = "com.retroarch.aarch64",
            activityName = RETROARCH_ACTIVITY,
            retroArchCoreName = "snes9x_libretro_android.so",
            retroArchCoreDisplayName = "Nintendo - SNES / SFC (Snes9x - Current)",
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
            retroArchCoreDisplayName = "Nintendo - SNES / SFC (bsnes)",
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
            launchRecipe = EmulatorLaunchRecipe.GENERIC_VIEW,
            isObtainiumCurated = false
        ),
        EmulatorPreset(
            id = "ra_mesen",
            displayName = "RetroArch (Mesen)",
            consoleSlugs = setOf("nes"),
            packageName = "com.retroarch.aarch64",
            activityName = RETROARCH_ACTIVITY,
            retroArchCoreName = "mesen_libretro_android.so",
            retroArchCoreDisplayName = "Nintendo - NES / Famicom (Mesen)",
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
            retroArchCoreDisplayName = "Nintendo - NES / Famicom (Nestopia UE)",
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
            retroArchCoreDisplayName = "Nintendo - NES / Famicom (FCEUmm)",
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
            launchRecipe = EmulatorLaunchRecipe.GENERIC_VIEW,
            isObtainiumCurated = false
        ),

        // ── Nintendo 64 / GameCube / Wii / Wii U / Switch ─────────────────────
        EmulatorPreset(
            id = "gopher64",
            displayName = "Gopher64",
            consoleSlugs = setOf("n64"),
            packageName = "io.github.gopher64.gopher64",
            supportedExtensions = setOf("z64", "n64", "v64", "ndd", "zip", "7z"),
            preferredExtensions = setOf("z64", "n64", "v64"),
            priorityPerConsole = mapOf("n64" to 97),
            launchRecipe = EmulatorLaunchRecipe.GENERIC_VIEW,
            isObtainiumCurated = true
        ),
        EmulatorPreset(
            id = "joey64",
            displayName = "Joey64",
            consoleSlugs = setOf("n64"),
            packageName = "com.joeysretro.joey64",
            supportedExtensions = setOf("z64", "n64", "v64", "ndd", "zip", "7z"),
            preferredExtensions = setOf("z64", "n64", "v64"),
            priorityPerConsole = mapOf("n64" to 94),
            launchRecipe = EmulatorLaunchRecipe.GENERIC_VIEW,
            isObtainiumCurated = true
        ),
        EmulatorPreset(
            id = "m64plus_fz",
            displayName = "M64Plus FZ",
            consoleSlugs = setOf("n64"),
            packageName = "org.mupen64plusae.v3.fzurita",
            alternatePackageNames = listOf("org.mupen64plusae.v3.fzurita.pro"),
            supportedExtensions = setOf("z64", "n64", "v64", "ndd", "zip", "7z"),
            preferredExtensions = setOf("z64", "n64", "v64"),
            priorityPerConsole = mapOf("n64" to 100),
            launchRecipe = EmulatorLaunchRecipe.M64PLUS_FZ,
            isObtainiumCurated = false
        ),
        EmulatorPreset(
            id = "ra_mupen64plus_next",
            displayName = "RetroArch (Mupen64Plus-Next)",
            consoleSlugs = setOf("n64"),
            packageName = "com.retroarch.aarch64",
            activityName = RETROARCH_ACTIVITY,
            retroArchCoreName = "mupen64plus_next_gles3_libretro_android.so",
            retroArchCoreDisplayName = "Nintendo - Nintendo 64 (Mupen64Plus-Next GLES3)",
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
            retroArchCoreDisplayName = "Nintendo - Nintendo 64 (ParaLLEl N64)",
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
            launchRecipe = EmulatorLaunchRecipe.DOLPHIN,
            isObtainiumCurated = true
        ),
        EmulatorPreset(
            id = "ra_dolphin",
            displayName = "RetroArch (Dolphin)",
            consoleSlugs = setOf("gc", "wii"),
            packageName = "com.retroarch.aarch64",
            activityName = RETROARCH_ACTIVITY,
            retroArchCoreName = "dolphin_libretro_android.so",
            retroArchCoreDisplayName = "Nintendo - GameCube / Wii (Dolphin)",
            supportedExtensions = setOf("rvz", "iso", "gcm", "gcz", "wbfs", "wia"),
            priorityPerConsole = mapOf("gc" to 78, "wii" to 78),
            launchRecipe = EmulatorLaunchRecipe.RETROARCH
        ),
        EmulatorPreset(
            id = "cemu_ds",
            displayName = "Cemu (DS)",
            consoleSlugs = setOf("wiiu"),
            packageName = "info.cemu.cemu",
            supportedExtensions = setOf("wua", "wux", "wud", "rpx", "wuhb"),
            preferredExtensions = setOf("wua", "rpx"),
            priorityPerConsole = mapOf("wiiu" to 98),
            launchRecipe = EmulatorLaunchRecipe.CEMU,
            defaultReleasesSecondScreen = true,
            isDualScreenFork = true,
            isObtainiumCurated = true
        ),
        EmulatorPreset(
            id = "cemu",
            displayName = "Cemu Wii U",
            consoleSlugs = setOf("wiiu"),
            packageName = "info.cemu.cemu",
            supportedExtensions = setOf("wua", "wux", "wud", "rpx", "wuhb"),
            preferredExtensions = setOf("wua", "rpx"),
            priorityPerConsole = mapOf("wiiu" to 100),
            launchRecipe = EmulatorLaunchRecipe.CEMU,
            defaultReleasesSecondScreen = true,
            isObtainiumCurated = true
        ),
        EmulatorPreset(
            id = "eden",
            displayName = "Eden Switch",
            consoleSlugs = setOf("switch"),
            packageName = "dev.eden.eden_emulator",
            alternatePackageNames = listOf("dev.eden.eden_nightly"),
            supportedExtensions = setOf("nsp", "xci", "nsz", "nro"),
            preferredExtensions = setOf("nsp", "xci"),
            priorityPerConsole = mapOf("switch" to 100),
            launchRecipe = EmulatorLaunchRecipe.SWITCH_FORK,
            isObtainiumCurated = true
        ),
        EmulatorPreset(
            id = "eden_duo",
            displayName = "Eden Duo",
            consoleSlugs = setOf("switch"),
            packageName = "dev.igawa6.edenduo",
            supportedExtensions = setOf("nsp", "xci", "nsz", "nro"),
            preferredExtensions = setOf("nsp", "xci"),
            priorityPerConsole = mapOf("switch" to 98),
            launchRecipe = EmulatorLaunchRecipe.SWITCH_FORK,
            defaultReleasesSecondScreen = true,
            isDualScreenFork = true,
            isObtainiumCurated = true
        ),
        EmulatorPreset(
            id = "citron",
            displayName = "Citron Neo",
            consoleSlugs = setOf("switch"),
            packageName = "org.citron.citron_emu",
            supportedExtensions = setOf("nsp", "xci", "nsz", "nro"),
            preferredExtensions = setOf("nsp", "xci"),
            priorityPerConsole = mapOf("switch" to 95),
            launchRecipe = EmulatorLaunchRecipe.SWITCH_FORK,
            isObtainiumCurated = true
        ),
        EmulatorPreset(
            id = "lemon",
            displayName = "Lemon Switch",
            consoleSlugs = setOf("switch"),
            packageName = "dev.lemon.lemon_emulator",
            supportedExtensions = setOf("nsp", "xci", "nsz", "nro"),
            preferredExtensions = setOf("nsp", "xci"),
            priorityPerConsole = mapOf("switch" to 91),
            launchRecipe = EmulatorLaunchRecipe.SWITCH_FORK,
            isObtainiumCurated = true
        ),
        EmulatorPreset(
            id = "peanuts_native",
            displayName = "Peanuts Native",
            consoleSlugs = setOf("switch"),
            packageName = "dev.nxnative.android.peanuts",
            supportedExtensions = setOf("nsp", "xci", "nsz", "nro"),
            preferredExtensions = setOf("nsp", "xci"),
            priorityPerConsole = mapOf("switch" to 86),
            launchRecipe = EmulatorLaunchRecipe.SWITCH_FORK,
            isObtainiumCurated = true
        ),
        EmulatorPreset(
            id = "sudachi",
            displayName = "Sudachi Switch",
            consoleSlugs = setOf("switch"),
            packageName = "org.sudachi.sudachi_emu",
            supportedExtensions = setOf("nsp", "xci", "nsz", "nro"),
            preferredExtensions = setOf("nsp", "xci"),
            priorityPerConsole = mapOf("switch" to 88),
            launchRecipe = EmulatorLaunchRecipe.SWITCH_FORK,
            isObtainiumCurated = false
        ),
        EmulatorPreset(
            id = "yuzu",
            displayName = "Yuzu Switch",
            consoleSlugs = setOf("switch"),
            packageName = "org.yuzu.yuzu_emu",
            supportedExtensions = setOf("nsp", "xci", "nro"),
            priorityPerConsole = mapOf("switch" to 82),
            launchRecipe = EmulatorLaunchRecipe.SWITCH_FORK,
            isObtainiumCurated = false
        ),

        // ── Sony PlayStation / PS2 / PSP / Vita / PS3 / PS4 ──────────────────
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
            launchRecipe = EmulatorLaunchRecipe.DUCKSTATION,
            isObtainiumCurated = true
        ),
        EmulatorPreset(
            id = "armsx1",
            displayName = "ARMSX1",
            consoleSlugs = setOf("psx"),
            packageName = "com.nanodata.armsx",
            supportedExtensions = setOf("chd", "pbp", "cue", "iso", "m3u"),
            preferredExtensions = setOf("chd", "iso"),
            supportsChd = true,
            priorityPerConsole = mapOf("psx" to 96),
            launchRecipe = EmulatorLaunchRecipe.GENERIC_VIEW,
            isObtainiumCurated = true
        ),
        EmulatorPreset(
            id = "ra_swanstation",
            displayName = "RetroArch (SwanStation)",
            consoleSlugs = setOf("psx"),
            packageName = "com.retroarch.aarch64",
            activityName = RETROARCH_ACTIVITY,
            retroArchCoreName = "swanstation_libretro_android.so",
            retroArchCoreDisplayName = "Sony - PlayStation (SwanStation)",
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
            retroArchCoreDisplayName = "Sony - PlayStation (Beetle PSX HW)",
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
            retroArchCoreDisplayName = "Sony - PlayStation (PCSX ReARMed)",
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
            launchRecipe = EmulatorLaunchRecipe.NETHERSX2,
            isObtainiumCurated = true
        ),
        EmulatorPreset(
            id = "nethersx2_turnip",
            displayName = "NetherSX2-Turnip",
            consoleSlugs = setOf("ps2"),
            packageName = "xyz.aethersx2.tturnip",
            supportedExtensions = setOf("chd", "iso", "cso", "zso", "gz"),
            preferredExtensions = setOf("chd", "iso"),
            supportsChd = true,
            priorityPerConsole = mapOf("ps2" to 96),
            launchRecipe = EmulatorLaunchRecipe.NETHERSX2,
            isObtainiumCurated = true
        ),
        EmulatorPreset(
            id = "armsx2",
            displayName = "ARMSX2",
            consoleSlugs = setOf("ps2"),
            packageName = "com.armsx2",
            alternatePackageNames = listOf("com.armsx2.nightly"),
            supportedExtensions = setOf("chd", "iso", "cso", "zso", "gz"),
            preferredExtensions = setOf("chd", "iso"),
            supportsChd = true,
            priorityPerConsole = mapOf("ps2" to 94),
            launchRecipe = EmulatorLaunchRecipe.GENERIC_VIEW,
            isObtainiumCurated = true
        ),
        EmulatorPreset(
            id = "play_ps2",
            displayName = "Play!",
            consoleSlugs = setOf("ps2"),
            packageName = "com.virtualapplications.play",
            supportedExtensions = setOf("chd", "iso", "cso", "bin"),
            supportsChd = true,
            priorityPerConsole = mapOf("ps2" to 82),
            launchRecipe = EmulatorLaunchRecipe.GENERIC_VIEW,
            isObtainiumCurated = true
        ),
        EmulatorPreset(
            id = "ra_pcsx2",
            displayName = "RetroArch (LRPS2)",
            consoleSlugs = setOf("ps2"),
            packageName = "com.retroarch.aarch64",
            activityName = RETROARCH_ACTIVITY,
            retroArchCoreName = "pcsx2_libretro_android.so",
            retroArchCoreDisplayName = "Sony - PlayStation 2 (LRPS2)",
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
            launchRecipe = EmulatorLaunchRecipe.PPSSPP,
            isObtainiumCurated = false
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
            launchRecipe = EmulatorLaunchRecipe.PPSSPP,
            isObtainiumCurated = true
        ),
        EmulatorPreset(
            id = "ra_ppsspp",
            displayName = "RetroArch (PPSSPP)",
            consoleSlugs = setOf("psp"),
            packageName = "com.retroarch.aarch64",
            activityName = RETROARCH_ACTIVITY,
            retroArchCoreName = "ppsspp_libretro_android.so",
            retroArchCoreDisplayName = "Sony - PlayStation Portable (PPSSPP)",
            supportedExtensions = setOf("iso", "cso", "chd", "pbp"),
            supportsChd = true,
            priorityPerConsole = mapOf("psp" to 82),
            launchRecipe = EmulatorLaunchRecipe.RETROARCH
        ),
        EmulatorPreset(
            id = "vita3k",
            displayName = "Vita3K",
            consoleSlugs = setOf("psvita"),
            packageName = "org.vita3k.emulator",
            supportedExtensions = setOf("vpk", "psvita", "zip"),
            preferredExtensions = setOf("vpk"),
            priorityPerConsole = mapOf("psvita" to 100),
            launchRecipe = EmulatorLaunchRecipe.VITA3K,
            isObtainiumCurated = true
        ),
        EmulatorPreset(
            id = "aps3e",
            displayName = "aPS3e",
            consoleSlugs = setOf("ps3"),
            packageName = "aenu.aps3e",
            supportedExtensions = setOf("iso", "pkg", "ps3", "bin"),
            preferredExtensions = setOf("iso", "pkg"),
            priorityPerConsole = mapOf("ps3" to 100),
            launchRecipe = EmulatorLaunchRecipe.GENERIC_VIEW,
            isObtainiumCurated = true
        ),
        EmulatorPreset(
            id = "armsx3",
            displayName = "ARMSX3",
            consoleSlugs = setOf("ps3"),
            packageName = "com.armsx3",
            supportedExtensions = setOf("iso", "pkg", "ps3", "bin"),
            preferredExtensions = setOf("iso", "pkg"),
            priorityPerConsole = mapOf("ps3" to 94),
            launchRecipe = EmulatorLaunchRecipe.GENERIC_VIEW,
            isObtainiumCurated = true
        ),
        EmulatorPreset(
            id = "rpcsx",
            displayName = "RPCSX",
            consoleSlugs = setOf("ps4"),
            packageName = "net.rpcsx",
            supportedExtensions = setOf("pkg", "iso", "ps4"),
            preferredExtensions = setOf("pkg", "iso"),
            priorityPerConsole = mapOf("ps4" to 100),
            launchRecipe = EmulatorLaunchRecipe.GENERIC_VIEW,
            isObtainiumCurated = true
        ),

        // ── Microsoft Xbox / Xbox 360 ─────────────────────────────────────────
        EmulatorPreset(
            id = "xemu_android",
            displayName = "Xemu Android",
            consoleSlugs = setOf("xbox"),
            packageName = "com.izzy2lost.x1box",
            supportedExtensions = setOf("xiso", "iso", "cci"),
            preferredExtensions = setOf("xiso", "iso"),
            priorityPerConsole = mapOf("xbox" to 100),
            launchRecipe = EmulatorLaunchRecipe.GENERIC_VIEW,
            isObtainiumCurated = true
        ),
        EmulatorPreset(
            id = "hakux",
            displayName = "Hakux",
            consoleSlugs = setOf("xbox"),
            packageName = "com.rfandango.haku_x",
            supportedExtensions = setOf("xiso", "iso", "cci"),
            preferredExtensions = setOf("xiso", "iso"),
            priorityPerConsole = mapOf("xbox" to 94),
            launchRecipe = EmulatorLaunchRecipe.GENERIC_VIEW,
            isObtainiumCurated = true
        ),
        EmulatorPreset(
            id = "xendroid",
            displayName = "Xendroid",
            consoleSlugs = setOf("xbox360"),
            packageName = "xendroid.compose",
            supportedExtensions = setOf("iso", "xex", "zar", "god"),
            preferredExtensions = setOf("iso", "xex"),
            priorityPerConsole = mapOf("xbox360" to 100),
            launchRecipe = EmulatorLaunchRecipe.GENERIC_VIEW,
            isObtainiumCurated = true
        ),
        EmulatorPreset(
            id = "x360_mobile",
            displayName = "X360 Mobile",
            consoleSlugs = setOf("xbox360"),
            packageName = "emu.x360mobile.com",
            supportedExtensions = setOf("iso", "xex", "zar", "god"),
            preferredExtensions = setOf("iso", "xex"),
            priorityPerConsole = mapOf("xbox360" to 92),
            launchRecipe = EmulatorLaunchRecipe.GENERIC_VIEW,
            isObtainiumCurated = true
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
            launchRecipe = EmulatorLaunchRecipe.FLYCAST,
            isObtainiumCurated = true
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
            launchRecipe = EmulatorLaunchRecipe.REDREAM,
            isObtainiumCurated = false
        ),
        EmulatorPreset(
            id = "ra_flycast",
            displayName = "RetroArch (Flycast)",
            consoleSlugs = setOf("dc"),
            packageName = "com.retroarch.aarch64",
            activityName = RETROARCH_ACTIVITY,
            retroArchCoreName = "flycast_libretro_android.so",
            retroArchCoreDisplayName = "Sega - Dreamcast / Naomi (Flycast)",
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
            retroArchCoreDisplayName = "Sega - MS/GG/MD/CD (Genesis Plus GX)",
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
            retroArchCoreDisplayName = "Sega - MS/MD/CD/32X (PicoDrive)",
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
            launchRecipe = EmulatorLaunchRecipe.GENERIC_VIEW,
            isObtainiumCurated = false
        ),
        EmulatorPreset(
            id = "ra_beetle_saturn",
            displayName = "RetroArch (Beetle Saturn)",
            consoleSlugs = setOf("saturn"),
            packageName = "com.retroarch.aarch64",
            activityName = RETROARCH_ACTIVITY,
            retroArchCoreName = "mednafen_saturn_libretro_android.so",
            retroArchCoreDisplayName = "Sega - Saturn (Beetle Saturn)",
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
            launchRecipe = EmulatorLaunchRecipe.YABA_SANSHIRO,
            isObtainiumCurated = false
        ),
        EmulatorPreset(
            id = "ra_kronos",
            displayName = "RetroArch (Kronos)",
            consoleSlugs = setOf("saturn"),
            packageName = "com.retroarch.aarch64",
            activityName = RETROARCH_ACTIVITY,
            retroArchCoreName = "kronos_libretro_android.so",
            retroArchCoreDisplayName = "Sega - Saturn (Kronos)",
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
            retroArchCoreDisplayName = "Arcade (FinalBurn Neo)",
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
            retroArchCoreDisplayName = "Arcade (MAME - Current)",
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
            retroArchCoreDisplayName = "Arcade (MAME 2003-Plus)",
            supportedExtensions = setOf("zip", "7z"),
            priorityPerConsole = mapOf("arcade" to 82),
            launchRecipe = EmulatorLaunchRecipe.RETROARCH
        ),

        // ── Home & Indie (Obtainium Pack v9.0.0) ──────────────────────────────
        EmulatorPreset(
            id = "pico8_android",
            displayName = "Pico8 Android",
            consoleSlugs = setOf("pico8"),
            packageName = "io.wip.pico8",
            supportedExtensions = setOf("p8", "png", "zip", "7z"),
            preferredExtensions = setOf("p8", "png"),
            priorityPerConsole = mapOf("pico8" to 100),
            launchRecipe = EmulatorLaunchRecipe.GENERIC_VIEW,
            isObtainiumCurated = true
        ),
        EmulatorPreset(
            id = "ra_fake08",
            displayName = "RetroArch (FAKE-08)",
            consoleSlugs = setOf("pico8"),
            packageName = "com.retroarch.aarch64",
            activityName = RETROARCH_ACTIVITY,
            retroArchCoreName = "fake08_libretro_android.so",
            retroArchCoreDisplayName = "PICO-8 (FAKE-08)",
            supportedExtensions = setOf("p8", "png", "zip", "7z"),
            preferredExtensions = setOf("p8", "png"),
            priorityPerConsole = mapOf("pico8" to 88),
            launchRecipe = EmulatorLaunchRecipe.RETROARCH
        ),
        EmulatorPreset(
            id = "scummvm",
            displayName = "ScummVM",
            consoleSlugs = setOf("scummvm"),
            packageName = "org.scummvm.scummvm",
            supportedExtensions = setOf("scummvm", "svm", "zip", "7z"),
            preferredExtensions = setOf("scummvm", "svm"),
            priorityPerConsole = mapOf("scummvm" to 100),
            launchRecipe = EmulatorLaunchRecipe.GENERIC_VIEW,
            isObtainiumCurated = true
        ),
        EmulatorPreset(
            id = "ra_scummvm",
            displayName = "RetroArch (ScummVM)",
            consoleSlugs = setOf("scummvm"),
            packageName = "com.retroarch.aarch64",
            activityName = RETROARCH_ACTIVITY,
            retroArchCoreName = "scummvm_libretro_android.so",
            retroArchCoreDisplayName = "ScummVM",
            supportedExtensions = setOf("scummvm", "svm", "zip", "7z"),
            preferredExtensions = setOf("scummvm", "svm"),
            priorityPerConsole = mapOf("scummvm" to 88),
            launchRecipe = EmulatorLaunchRecipe.RETROARCH
        ),
        EmulatorPreset(
            id = "swiff",
            displayName = "Swiff",
            consoleSlugs = setOf("flash"),
            packageName = "io.navivani.swiff",
            supportedExtensions = setOf("swf"),
            preferredExtensions = setOf("swf"),
            priorityPerConsole = mapOf("flash" to 100),
            launchRecipe = EmulatorLaunchRecipe.GENERIC_VIEW,
            isObtainiumCurated = true
        ),
        EmulatorPreset(
            id = "kirikiroid2",
            displayName = "Kirikiroid2-debloated",
            consoleSlugs = setOf("kirikiri"),
            packageName = "org.tvp.kirikiri2_yuri_debloated_10309",
            supportedExtensions = setOf("xp3", "exe", "zip", "7z"),
            preferredExtensions = setOf("xp3"),
            priorityPerConsole = mapOf("kirikiri" to 100),
            launchRecipe = EmulatorLaunchRecipe.GENERIC_VIEW,
            isObtainiumCurated = true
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

    private val presetsBySlug: Map<String, List<EmulatorPreset>> by lazy {
        systems.associate { sys ->
            sys.slug to emulatorPresets
                .filter { sys.slug in it.consoleSlugs }
                .sortedByDescending { it.priorityFor(sys.slug) }
        }
    }

    fun presetsForConsole(slug: String): List<EmulatorPreset> {
        val normalized = slug.lowercase()
        return presetsBySlug[normalized] ?: emulatorPresets
            .filter { normalized in it.consoleSlugs }
            .sortedByDescending { it.priorityFor(normalized) }
    }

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
