package com.example.model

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
    val isDualScreenNative: Boolean = false,
    val isVirtualAndroid: Boolean = false
)

data class EmulatorPreset(
    val id: String,
    val displayName: String,
    val consoleSlugs: Set<String>,
    val packageName: String,
    val activityName: String? = null,
    val retroArchCoreName: String? = null
)

object ConsoleCatalog {
    private val archiveExtensions = setOf("zip", "7z")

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
            posterAspectRatio = 1.0f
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
            posterAspectRatio = 0.72f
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
            posterAspectRatio = 1.0f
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
            extensions = setOf("md", "gen", "smd", "bin") + archiveExtensions,
            accentColorHex = 0xFF14B8A6,
            posterAspectRatio = 0.74f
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
            posterAspectRatio = 0.72f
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

    private val bySlug: Map<String, ConsoleSystem> = systems.associateBy { it.slug }

    private val aliasMap: Map<String, String> = buildMap {
        systems.forEach { sys ->
            put(sys.slug, sys.slug)
            sys.rommSlugs.forEach { alias -> put(alias.lowercase(), sys.slug) }
        }
        put("ps1", "psx")
        put("ngc", "gc")
        put("gamecube", "gc")
        put("genesis", "md")
        put("megadrive", "md")
        put("sfc", "snes")
        put("famicom", "nes")
        put("nsw", "switch")
    }

    val emulatorPresets: List<EmulatorPreset> = listOf(
        EmulatorPreset("melonds", "melonDS Dual-Screen", setOf("nds"), "me.magnum.melonds"),
        EmulatorPreset("drastic", "DraStic DS", setOf("nds"), "com.dsemu.drastic"),
        EmulatorPreset(
            "ra_melonds",
            "RetroArch64 (melonDS DS)",
            setOf("nds"),
            "com.retroarch.aarch64",
            "com.retroarch.browser.retroactivity.RetroActivityFuture",
            "melondsds_libretro_android.so"
        ),
        EmulatorPreset("azahar", "Azahar 3DS", setOf("3ds"), "io.github.azahar_emu.azahar"),
        EmulatorPreset("lime3ds", "Lime3DS", setOf("3ds"), "io.github.lime3ds.android"),
        EmulatorPreset("citra", "Citra 3DS", setOf("3ds"), "org.citra.citra_emu"),
        EmulatorPreset(
            "ra_mgba",
            "RetroArch64 (mGBA)",
            setOf("gba", "gbc", "gb"),
            "com.retroarch.aarch64",
            "com.retroarch.browser.retroactivity.RetroActivityFuture",
            "mgba_libretro_android.so"
        ),
        EmulatorPreset("pizzaboy_a", "Pizza Boy A", setOf("gba"), "it.dbtecno.pizzaboygba"),
        EmulatorPreset(
            "ra_snes9x",
            "RetroArch64 (Snes9x)",
            setOf("snes"),
            "com.retroarch.aarch64",
            "com.retroarch.browser.retroactivity.RetroActivityFuture",
            "snes9x_libretro_android.so"
        ),
        EmulatorPreset("snes9x_ex", "Snes9x EX+", setOf("snes"), "com.explusalpha.Snes9xPlus"),
        EmulatorPreset(
            "ra_mesen",
            "RetroArch64 (Mesen)",
            setOf("nes"),
            "com.retroarch.aarch64",
            "com.retroarch.browser.retroactivity.RetroActivityFuture",
            "mesen_libretro_android.so"
        ),
        EmulatorPreset("m64plus_fz", "M64Plus FZ", setOf("n64"), "org.mupen64plusae.v3.fzurita"),
        EmulatorPreset("dolphin", "Dolphin Emulator", setOf("gc", "wii"), "org.dolphinemu.dolphinemu"),
        EmulatorPreset("eden", "Eden Switch", setOf("switch"), "dev.eden.eden_emulator"),
        EmulatorPreset("citron", "Citron Switch", setOf("switch"), "org.citron.citron_emu"),
        EmulatorPreset("sudachi", "Sudachi Switch", setOf("switch"), "org.sudachi.sudachi_emu"),
        EmulatorPreset("duckstation", "DuckStation", setOf("psx"), "com.github.stenzek.duckstation"),
        EmulatorPreset("nethersx2", "NetherSX2 / AetherSX2", setOf("ps2"), "xyz.aethersx2.android"),
        EmulatorPreset("ppsspp", "PPSSPP", setOf("psp"), "org.ppsspp.ppsspp"),
        EmulatorPreset("ppsspp_gold", "PPSSPP Gold", setOf("psp"), "org.ppsspp.ppssppgold"),
        EmulatorPreset("flycast", "Flycast", setOf("dc"), "com.flycast.emulator"),
        EmulatorPreset("redream", "Redream", setOf("dc"), "io.recompiled.redream"),
        EmulatorPreset(
            "ra_genesis_gx",
            "RetroArch64 (Genesis Plus GX)",
            setOf("md"),
            "com.retroarch.aarch64",
            "com.retroarch.browser.retroactivity.RetroActivityFuture",
            "genesis_plus_gx_libretro_android.so"
        ),
        EmulatorPreset("yabasanshiro", "Yaba Sanshiro 2", setOf("saturn"), "org.devmiyax.yabasanshioro2"),
        EmulatorPreset(
            "ra_fbneo",
            "RetroArch64 (FBNeo)",
            setOf("arcade"),
            "com.retroarch.aarch64",
            "com.retroarch.browser.retroactivity.RetroActivityFuture",
            "fbneo_libretro_android.so"
        )
    )

    fun findByFolderOrRommSlug(rawSlug: String): ConsoleSystem? {
        val normalized = rawSlug.trim().lowercase()
        val canonical = aliasMap[normalized] ?: return null
        return bySlug[canonical]
    }

    fun getBySlug(slug: String): ConsoleSystem? = bySlug[slug.lowercase()]

    fun presetsForConsole(slug: String): List<EmulatorPreset> =
        emulatorPresets.filter { slug in it.consoleSlugs }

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
