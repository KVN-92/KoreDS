package com.example.feature.settings

import androidx.compose.runtime.Immutable
import com.example.core.storage.KoreWorkspaceManager
import com.example.data.local.DisplayMode
import com.example.data.local.FaceButtonLayout
import com.example.data.local.GridDensity
import com.example.data.local.UserSettings
import com.example.feature.shell.SettingsCategory
import com.example.system.SystemPermissionState
import kotlin.math.roundToInt

@Immutable
data class SettingGuideEntry(
    val title: String,
    val categoryLabel: String,
    val currentValue: String?,
    val description: String,
    val tip: String? = null
)

/**
 * Plain-English Setting Description Guide driving the live Settings Companion inspector.
 * Every Settings category and every individual SettingsRowSpec ID resolves to a detailed,
 * human-readable explanation and live current value.
 */
object SettingsGuideCatalog {

    fun resolve(
        activeCategory: SettingsCategory,
        focusedRowId: String?,
        settings: UserSettings,
        permissionState: SystemPermissionState,
        isControllerTesting: Boolean
    ): SettingGuideEntry {
        if (focusedRowId == null) {
            return categoryOverview(activeCategory)
        }
        return rowGuide(
            rowId = focusedRowId,
            activeCategory = activeCategory,
            settings = settings,
            permissionState = permissionState,
            isControllerTesting = isControllerTesting
        )
    }

    private fun categoryOverview(category: SettingsCategory): SettingGuideEntry = when (category) {
        SettingsCategory.DISPLAY -> SettingGuideEntry(
            title = "Display & Dual-Screen",
            categoryLabel = "CATEGORY",
            currentValue = "Immersion • Dual-Screen • Hz",
            description = "Configure full-screen immersion, Auto / Single / Dual-Screen layout, top & bottom screen swapping, AMOLED burn-in auto-dimming, and panel refresh rate (30 / 60 / 120 Hz).",
            tip = "Use L1 / R1 to step across categories, or open Quick Settings Blade for Split Brightness."
        )

        SettingsCategory.APPEARANCE -> SettingGuideEntry(
            title = "Appearance & Motion",
            categoryLabel = "CATEGORY",
            currentValue = "Themes • Glass • Grid Density",
            description = "Toggle unique per-page colored themes, pick a global OS Theme Accent, enable live blurred artwork backdrops, reduce motion animations, and adjust game grid density.",
            tip = "Switch pages with L2 / R2 (or LT / RT) to preview each page's signature glow."
        )

        SettingsCategory.HOME_HUB -> SettingGuideEntry(
            title = "Home Hub & Pages",
            categoryLabel = "CATEGORY",
            currentValue = "Widgets • Page Visibility",
            description = "Apply Home Hub widget presets, customize translucent card glass, manage hidden games, and toggle optional top-bar pages (Android Apps, Cloud, Trophies, Downloads).",
            tip = "Hide any top-bar page you don't use to keep navigation ultra-compact."
        )

        SettingsCategory.CONTROLLER -> SettingGuideEntry(
            title = "Controller & Audio",
            categoryLabel = "CATEGORY",
            currentValue = "Gamepad • Haptics • Audio",
            description = "Tailor face-button layout (Nintendo, AYN, or Xbox), hardware A/B signal remapping, left analog stick deadzone, smooth accelerated scrolling, tactile vibration feedback, UI click sounds, and live gamepad testing.",
            tip = "Nintendo and AYN layouts automatically swap A/B signals for Confirm and Cancel."
        )

        SettingsCategory.GAME_COMPANION -> SettingGuideEntry(
            title = "Game Companion Studio",
            categoryLabel = "CATEGORY",
            currentValue = "Home + Up to 4 Tabs Per Game",
            description = "Customize the second-screen Game Companion that activates when you launch any single-screen game or emulator. Configure per-game tabs, copy layouts between games, or launch a live interactive preview.",
            tip = "Press L1 / R1 inside Game Companion settings to switch between its 8 sub-tabs."
        )

        SettingsCategory.EMULATORS -> SettingGuideEntry(
            title = "Emulators & Cores",
            categoryLabel = "CATEGORY",
            currentValue = "Auto-Detect & Overrides",
            description = "Inspect installed standalone emulators and RetroArch cores detected on your handheld, rescan newly installed apps, or open the full-screen Emulator Manager to fine-tune per-console launch assignments.",
            tip = "KoreDS matches installed emulators automatically and lets you override any system individually."
        )

        SettingsCategory.STORAGE_ARTWORK -> SettingGuideEntry(
            title = "Storage & Artwork",
            categoryLabel = "CATEGORY",
            currentValue = "Folders • MicroSD • Scraper",
            description = "Pick where KoreDS stores ROMs and scraped boxart using the folder picker, connect a secondary microSD card, generate standard console folders, and batch-scrape missing covers.",
            tip = "All folder locations use the Android folder picker for clean SAF-safe setup."
        )

        SettingsCategory.BACKUP_MAINTENANCE -> SettingGuideEntry(
            title = "Backup & Maintenance",
            categoryLabel = "CATEGORY",
            currentValue = "JSON Backup • Cache Tools",
            description = "Export or restore full portable KoreDS backups (settings, favorites, collections, pinned apps, console rules), export emulator launch configs, and clear cached images or old update APKs.",
            tip = "API keys and login tokens are never written into backup JSON files."
        )

        SettingsCategory.PERMISSIONS -> SettingGuideEntry(
            title = "Permissions & Default Home",
            categoryLabel = "CATEGORY",
            currentValue = "Launcher Role • System Access",
            description = "Set KoreDS as your Default Home Launcher so pressing Home restores both Display 0 and Display 1 reliably, and grant storage, overlay, brightness, DND, notifications, Bluetooth, mic, location, and calendar permissions.",
            tip = "When KoreDS is your default launcher, Display 1 stays anchored by SecondaryHomeActivity."
        )

        SettingsCategory.UPDATES_ABOUT -> SettingGuideEntry(
            title = "Updates & About",
            categoryLabel = "CATEGORY",
            currentValue = "GitHub Releases • Privacy",
            description = "Connect KoreDS to your GitHub Releases repository for automatic in-app APK update checks, toggle beta pre-release builds, view build info, or wipe saved tokens.",
            tip = "Enable Pre-Releases to receive the newest test builds automatically as soon as they publish."
        )
    }

    private fun rowGuide(
        rowId: String,
        activeCategory: SettingsCategory,
        settings: UserSettings,
        permissionState: SystemPermissionState,
        isControllerTesting: Boolean
    ): SettingGuideEntry {
        val cat = activeCategory.label.uppercase()
        return when (rowId) {
            // ── GENERAL ──
            "per_page_themes" -> SettingGuideEntry(
                title = "Per-Page Colored Themes",
                categoryLabel = cat,
                currentValue = if (settings.perPageThemesEnabled) "Enabled (Unique per page)" else "Locked to Global Accent",
                description = "Gives every top-level page (Home, Library, Android Apps, Cloud, Trophies, Downloads, Settings) its own distinct colored accent across both primary and companion screens. Turn off to lock the whole app to the single OS Theme Accent below.",
                tip = "Switch pages with L2 / R2 (or LT / RT) to preview each page's signature glow."
            )

            "os_theme_accent" -> SettingGuideEntry(
                title = "OS Theme Accent",
                categoryLabel = cat,
                currentValue = settings.osThemeAccent.label,
                description = "Selects the global console accent color applied when Per-Page Colored Themes is turned off. Semantic indicators like Hardcore Gold, Online Emerald, and Warning Crimson remain dedicated.",
                tip = "Press Left/Right with a controller to audition accents live across the entire launcher."
            )

            "atmospheric_backdrop" -> SettingGuideEntry(
                title = "Live Atmospheric Backdrop",
                categoryLabel = cat,
                currentValue = if (settings.atmosphericBackdropEnabled) "Enabled" else "Solid Obsidian",
                description = "Softly blurs the currently focused game or console artwork behind KoreDS's translucent Obsidian glass cards. Turning this off switches to a crisp deep Obsidian gradient with a subtle OS-accent glow.",
                tip = "Disable on lower-powered devices or if you prefer ultra-minimal dark AMOLED contrast."
            )

            "console_backdrop_style" -> SettingGuideEntry(
                title = "Backdrop Canvas Style",
                categoryLabel = cat,
                currentValue = settings.consoleBackdropStyle.label,
                description = "Selects the living background layer rendered seamlessly across both Primary and Companion screens: Silk Waves ribbons, Ambient Glow blooms, precision Dot Matrix grid, or Pure OLED deep black.",
                tip = "Press Left/Right with your controller to audition each console canvas live."
            )

            "reduce_motion" -> SettingGuideEntry(
                title = "Reduce Motion (Static Focus)",
                categoryLabel = cat,
                currentValue = if (settings.reduceMotion) "Static Focus" else "Full Console Motion",
                description = "Replaces spring focus scaling, shimmer sweeps, breathing focus halos, cross-fades, and the cold-launch boot reveal with instant crisp highlights.",
                tip = "Helpful if you prefer zero motion distraction or want maximum responsiveness."
            )

            "immersive_mode" -> SettingGuideEntry(
                title = "True Full-Screen Immersive Mode",
                categoryLabel = cat,
                currentValue = if (settings.immersiveMode) "Enabled" else "Disabled",
                description = "Hides Android's top status bar and bottom gesture navigation pill so KoreDS fills every pixel of your handheld display like a dedicated gaming console. You can still swipe from the screen edge at any time to reveal system bars temporarily.",
                tip = "Recommended ON for handhelds so artwork and grids stretch cleanly edge-to-edge."
            )

            "display_mode" -> SettingGuideEntry(
                title = "Display Mode",
                categoryLabel = cat,
                currentValue = when (settings.displayMode) {
                    DisplayMode.AUTO -> "Auto Detect"
                    DisplayMode.SINGLE_SCREEN -> "Single Screen"
                    DisplayMode.DUAL_SCREEN -> "Dual Screen"
                },
                description = "Controls whether KoreDS runs as a single-screen launcher or activates the dual-screen Companion Deck. Auto Detect automatically engages dual-screen mode when an external/secondary handheld display is present; Dual Screen forces split mode even on one screen.",
                tip = "Use Auto Detect for everyday play on dual-screen handhelds like the AYN Thor."
            )

            "swap_screens" -> SettingGuideEntry(
                title = "Swap Primary & Secondary Screens",
                categoryLabel = cat,
                currentValue = if (settings.swapPrimaryAndSecondaryScreens) "Swapped" else "Standard",
                description = "Flips the primary controller-navigated launcher and the secondary Companion Deck between your top and bottom screens. Useful if you prefer browsing games on the lower panel while inspecting artwork or guides up top.",
                tip = "Shortcut: Hold X for 400ms anywhere (or use the Quick Settings Blade) to swap screens on the fly."
            )

            "companion_oled_dim" -> SettingGuideEntry(
                title = "Companion OLED Auto-Dim",
                categoryLabel = cat,
                currentValue = when (settings.companionOledDimSeconds) {
                    0 -> "Off"
                    30 -> "30 Seconds"
                    60 -> "1 Minute"
                    120 -> "2 Minutes"
                    300 -> "5 Minutes"
                    else -> "${settings.companionOledDimSeconds}s"
                },
                description = "Automatically fades the secondary AMOLED display to pure black after the chosen idle period to protect against OLED burn-in and conserve battery. Touching the companion screen or moving your controller wakes it immediately.",
                tip = "1 Minute or 2 Minutes balances glanceability with long-term OLED panel health."
            )

            "refresh_rate" -> SettingGuideEntry(
                title = "App Refresh Rate",
                categoryLabel = cat,
                currentValue = settings.appRefreshRate.label,
                description = "Sets the target display refresh rate for the KoreDS interface. Higher refresh rates (120 Hz) make scrolling, glow glides, and drawer animations ultra-fluid, while 60 Hz or 30 Hz lowers power draw during long browsing sessions.",
                tip = "Only affects KoreDS itself — emulators continue using their own frame pacing."
            )

            "grid_density" -> SettingGuideEntry(
                title = "Poster Grid Density",
                categoryLabel = cat,
                currentValue = when (settings.gridDensity) {
                    GridDensity.COMPACT -> "Compact"
                    GridDensity.COZY -> "Cozy"
                    GridDensity.SPACIOUS -> "Spacious"
                },
                description = "Adjusts how many console cards and game boxart posters fit on screen at once. Compact displays more titles per row for huge libraries, Cozy balances art size and density, and Spacious showcases larger hero-style artwork.",
                tip = "Cozy works best on 6-inch 16:9 screens; Compact shines on larger tablets or huge ROM collections."
            )

            "show_hidden_games" -> SettingGuideEntry(
                title = "Show Hidden Games",
                categoryLabel = cat,
                currentValue = if (settings.showHiddenGames) "Showing Hidden" else "Hidden Filtered Out",
                description = "Temporarily reveals ROMs and titles you previously hid via the Game Quick Actions menu so you can launch them or unhide them back into your main shelves and console folders.",
                tip = "Turn this back OFF after unhiding titles to keep BIOS files or duplicates out of sight."
            )

            "show_apps_page" -> SettingGuideEntry(
                title = "Show Android Apps Page",
                categoryLabel = cat,
                currentValue = if (settings.showAppsPage) "Visible" else "Hidden",
                description = "Shows or hides the dedicated Android Apps page in the top bar. Hide it if you prefer launching your pinned apps directly from the Home Favorite Apps widget.",
                tip = "Hiding the Apps tab keeps all your pinned apps and Android games intact."
            )

            "show_cloud_page" -> SettingGuideEntry(
                title = "Show Cloud (RomM) Page",
                categoryLabel = cat,
                currentValue = if (settings.showCloudPage) "Visible" else "Hidden",
                description = "Shows or hides the Cloud (RomM) destination in the top pages bar. Turn this off if you play strictly from local ROM storage and want fewer tabs to step through with L2 and R2.",
                tip = "Hiding the Cloud tab never deletes your saved server credentials or downloaded games."
            )

            "show_trophies_page" -> SettingGuideEntry(
                title = "Show Trophies (RetroAchievements) Page",
                categoryLabel = cat,
                currentValue = if (settings.showTrophiesPage) "Visible" else "Hidden",
                description = "Shows or hides the Trophies destination in the top pages bar and controls whether RetroAchievements trophy checklists load on the Game Inspector companion screen.",
                tip = "Turn off if you do not use RetroAchievements to keep tab cycling snappy and offline-quiet."
            )

            "show_downloads_page" -> SettingGuideEntry(
                title = "Show Downloads Page",
                categoryLabel = cat,
                currentValue = if (settings.showDownloadsPage) "Visible" else "Hidden",
                description = "Shows or hides the Downloads manager tab in the top pages bar. Hide it if you only play local ROMs and want a shorter L2/R2 tab rotation.",
                tip = "You can turn this back on anytime to check completed or queued Cloud downloads."
            )

            "perm_default_home" -> SettingGuideEntry(
                title = "Default Home Launcher",
                categoryLabel = "PERMISSIONS",
                currentValue = if (permissionState.isDefaultHome) "Active Home App" else "Not Default",
                description = "Registers KoreDS as your handheld's system Home screen so booting up or pressing the physical Home button lands straight inside your game dashboard instead of standard Android.",
                tip = "Use 'Switch Launcher' anytime if you ever want to jump back to the stock Android launcher."
            )

            "perm_storage" -> SettingGuideEntry(
                title = "All-Files Storage Access",
                categoryLabel = "PERMISSIONS",
                currentValue = if (permissionState.hasAllFilesAccess) "Granted" else "Required",
                description = "Allows KoreDS to scan ROM folders, save downloaded RomM games directly into console directories, cache artwork in your workspace, and read/write portable backup JSON files across internal storage and microSD cards.",
                tip = "Required for scanning local ROM libraries and saving Cloud downloads."
            )

            "perm_install_apk" -> SettingGuideEntry(
                title = "Install App Updates",
                categoryLabel = "PERMISSIONS",
                currentValue = if (permissionState.canInstallUnknownApps) "Granted" else "Optional",
                description = "Permits KoreDS to hand downloaded GitHub Release APK updates directly to Android's package installer so you can update in place from inside the app.",
                tip = "Only needed if you update KoreDS via the built-in GitHub Releases updater."
            )

            "perm_usage_stats" -> SettingGuideEntry(
                title = "Usage Access (Playtime Tracking)",
                categoryLabel = "PERMISSIONS",
                currentValue = if (permissionState.hasUsageStatsAccess) "Granted" else "Optional",
                description = "Lets KoreDS measure accurate foreground session playtime for external emulators and Android apps so your Continue Playing shelf and inspector playtime totals stay accurate.",
                tip = "Without this permission, KoreDS falls back to simpler launch-to-return elapsed timing."
            )

            "perm_notifications" -> SettingGuideEntry(
                title = "Post Notifications",
                categoryLabel = "PERMISSIONS",
                currentValue = if (permissionState.hasNotificationPermission) "Granted" else "Optional",
                description = "Allows KoreDS to show persistent download progress notifications for large RomM ROM transfers and alert you when a newer GitHub Release build is available.",
                tip = "Helpful when downloading multi-gigabyte disc images in the background."
            )

            "perm_battery" -> SettingGuideEntry(
                title = "Unrestricted Battery Usage",
                categoryLabel = "PERMISSIONS",
                currentValue = if (permissionState.isIgnoringBatteryOptimizations) "Unrestricted" else "Optimized",
                description = "Prevents Android from throttling or killing KoreDS while downloading large Cloud ROMs, batch-scraping hundreds of covers, or keeping your dual-screen companion alive while an emulator runs.",
                tip = "Strongly recommended on handhelds so active downloads never stall mid-transfer."
            )

            "perm_overlay" -> SettingGuideEntry(
                title = "Display Over Other Apps",
                categoryLabel = "PERMISSIONS",
                currentValue = if (permissionState.canDrawOverlays) "Granted" else "Optional",
                description = "Enables the persistent secondary-screen Companion Deck to stay visible with game artwork and RetroAchievements checklists even while a full-screen emulator is running on the primary display.",
                tip = "Pair with 'Persistent 2nd-Screen Overlay' below to keep live trophies visible mid-game."
            )

            "perm_dnd" -> SettingGuideEntry(
                title = "Do Not Disturb Access",
                categoryLabel = "PERMISSIONS",
                currentValue = if (permissionState.hasDndPolicyAccess) "Granted" else "Optional",
                description = "Allows KoreDS to automatically silence distracting heads-up notifications while you are playing a game and restore your normal ringer mode the moment you return to the launcher.",
                tip = "Activate 'Auto Gaming Do Not Disturb' below once granted."
            )

            "perm_brightness" -> SettingGuideEntry(
                title = "Modify System Brightness",
                categoryLabel = "PERMISSIONS",
                currentValue = if (permissionState.canWriteSystemSettings) "Granted" else "Optional",
                description = "Lets the Brightness slider inside the right-side Quick Settings Blade adjust your handheld's system screen brightness directly in 5% controller steps or via touch drag.",
                tip = "You can also unlock this directly from the inline Unlock button inside the Quick Settings Blade."
            )

            "perm_bluetooth" -> SettingGuideEntry(
                title = "Nearby Bluetooth Devices",
                categoryLabel = "PERMISSIONS",
                currentValue = if (permissionState.hasBluetoothConnect) "Granted" else "Optional",
                description = "Displays connected Bluetooth controllers and earbuds (plus battery percentage when reported by the device) in the Quick Settings Blade header and top status area.",
                tip = "Never connects or pairs devices automatically — strictly reads connected status."
            )

            "perm_notification_listener" -> SettingGuideEntry(
                title = "Blade Notification & Media Access",
                categoryLabel = "PERMISSIONS",
                currentValue = if (permissionState.hasNotificationListenerAccess) "Granted" else "Optional",
                description = "Feeds active Now Playing media controls (Play/Pause/Next/Prev), scrollable dismissible notifications inside the Quick Settings Blade, and the razor-thin right-edge notification light sweep.",
                tip = "Required for the right-edge notification light and Quick Settings Blade notifications list."
            )

            "perm_microphone" -> SettingGuideEntry(
                title = "Microphone (Voice Search)",
                categoryLabel = "PERMISSIONS",
                currentValue = if (permissionState.hasRecordAudioPermission) "Granted" else "Optional",
                description = "Enables hands-free voice dictation inside the primary search bar so you can speak game titles instead of typing with an on-screen keyboard.",
                tip = "Only listens when you explicitly tap the microphone button inside Search."
            )

            "perm_toggle_persistent_overlay" -> SettingGuideEntry(
                title = "Persistent 2nd-Screen Overlay",
                categoryLabel = "BEHAVIOR",
                currentValue = if (settings.persistentSecondaryOverlay) "Enabled" else "Disabled",
                description = "Keeps the Companion Deck's game artwork and RetroAchievements checklist alive on the secondary screen while an emulator runs on the primary screen (unless a console uses its own native 2nd screen, like Nintendo DS/3DS).",
                tip = "Dual-screen emulators like MelonDS or Azahar automatically reclaim the 2nd screen when configured."
            )

            "perm_toggle_auto_dnd" -> SettingGuideEntry(
                title = "Auto Gaming Do Not Disturb",
                categoryLabel = "BEHAVIOR",
                currentValue = if (settings.autoGamingDnd) "Enabled" else "Disabled",
                description = "Automatically enables Android Do Not Disturb whenever you launch a ROM or Android game from KoreDS, then restores your previous interruption mode when you exit back to KoreDS.",
                tip = "Requires Do Not Disturb Access above."
            )

            "perm_toggle_companion_ticker" -> SettingGuideEntry(
                title = "Quick Blade Notifications & Media",
                categoryLabel = "BEHAVIOR",
                currentValue = if (settings.showCompanionTicker) "Enabled" else "Disabled",
                description = "Controls whether the right-side Quick Settings Blade displays the Now Playing media bar, active notifications list, and the razor-thin right-edge light alert when new notifications arrive.",
                tip = "Turn off if you want the Quick Settings Blade limited strictly to Brightness, Volume, and Quick Toggles."
            )

            "perm_weather_location" -> SettingGuideEntry(
                title = "Approximate Location (Home Weather)",
                categoryLabel = "PERMISSIONS",
                currentValue = if (permissionState.hasCoarseLocationPermission) "Granted" else "Optional",
                description = "Lets the Home Weather widget detect your approximate city when you tap the GPS button inside the Weather sheet. Never tracks you in the background.",
                tip = "Completely optional — you can also type any city name manually with zero permissions."
            )

            "perm_calendar_read" -> SettingGuideEntry(
                title = "Read Calendar Events (Home Calendar)",
                categoryLabel = "PERMISSIONS",
                currentValue = if (permissionState.hasReadCalendarPermission) "Granted" else "Optional",
                description = "Optionally displays upcoming Android Calendar events from the next 14 days inside your Home mini Calendar widget alongside your KoreDS reminders.",
                tip = "Read-only access. KoreDS never modifies or uploads your personal calendar events."
            )

            "home_hub_presets" -> SettingGuideEntry(
                title = "Home Layout Presets",
                categoryLabel = "HOME HUB",
                currentValue = "5 Curated Layouts",
                description = "Instantly switches your Home Bento dashboard between Dual-Screen Command, Minimal Gamer, Productivity Hub, Retro Collector, or Compact Single-Screen layouts.",
                tip = "Use Left/Right to highlight a preset and press Confirm to apply it — you can always hit Undo on Home."
            )

            "home_hub_transparent_cards" -> SettingGuideEntry(
                title = "Transparent Glass Home Cards",
                categoryLabel = "HOME HUB",
                currentValue = "Card Finish",
                description = "Switches your Home Bento widget cards between crisp solid Obsidian surfaces and a subtle translucent glass finish.",
                tip = "Works across both the Main Screen and the Companion Home dashboard."
            )

            "home_hub_actions" -> SettingGuideEntry(
                title = "Customize or Reset Home Hub",
                categoryLabel = "HOME HUB",
                currentValue = "Direct Editor",
                description = "Jump straight to the Home page in Edit Mode to reorder, resize, add, or swap widgets between Main and Companion screens, or restore the factory layout.",
                tip = "You can also enter Edit Mode anytime by long-pressing any widget on Home."
            )

            // ── CONTROLLER ──
            "button_layout" -> SettingGuideEntry(
                title = "Face Button Layout",
                categoryLabel = cat,
                currentValue = when (settings.buttonLayout) {
                    FaceButtonLayout.NINTENDO -> "Nintendo (A Right / B Bottom)"
                    FaceButtonLayout.AYN -> "AYN (A Right / B Bottom)"
                    FaceButtonLayout.XBOX -> "Xbox (A Bottom / B Right)"
                },
                description = "Matches KoreDS's Confirm/Back logic and on-screen corner shortcut prompts to your handheld's physical face-button layout. Selecting Nintendo or AYN automatically swaps physical A/B signals for Confirm and Cancel.",
                tip = "Use the manual Swap toggle below if a Bluetooth controller sends reversed signals."
            )

            "swap_ab_signals" -> SettingGuideEntry(
                title = "Swap Physical A / B Signals",
                categoryLabel = cat,
                currentValue = if (settings.swapPhysicalAbSignals) "Swapped" else "Default",
                description = "Reverses the raw Android keycodes sent by your controller's South and East face buttons before KoreDS processes them. Useful if your handheld firmware already swaps A/B at the OS level.",
                tip = "Toggle this if Confirm and Back feel inverted even after selecting the right Face Button Layout."
            )

            "analog_deadzone" -> SettingGuideEntry(
                title = "Left Stick Deadzone",
                categoryLabel = cat,
                currentValue = "${(settings.analogDeadzone * 100).roundToInt()}%",
                description = "Sets how far you must push the left analog stick before KoreDS registers a cursor move. Raising this eliminates phantom scrolling caused by minor stick drift; lowering it makes navigation snappier.",
                tip = "Use Left/Right on the D-pad to step between 10% and 45% in 5% increments."
            )

            "smooth_repeat" -> SettingGuideEntry(
                title = "3-Stage Smooth Repeat Scroll",
                categoryLabel = cat,
                currentValue = if (settings.smoothRepeatScroll) "Enabled" else "Disabled",
                description = "When holding down a D-pad direction or analog stick, smoothly ramps from a 220ms initial delay into medium speed and then turbo scrolling—making it effortless to fly through huge ROM libraries.",
                tip = "Disable if you prefer a uniform, single-step pace when holding directional inputs."
            )

            "focus_haptics" -> SettingGuideEntry(
                title = "Tactile Focus Haptics",
                categoryLabel = cat,
                currentValue = if (settings.focusHapticsEnabled) "Enabled" else "Disabled",
                description = "Delivers crisp, rate-limited vibration ticks as you step across posters, distinct confirmation pulses at the 400ms hold threshold (Favorite / Swap Screens / Quick Actions), and soft boundary thuds at grid edges.",
                tip = "Uses lightweight micro-pulses tuned for handheld linear actuators."
            )

            "ui_sounds" -> SettingGuideEntry(
                title = "UI Navigation Sound Effects",
                categoryLabel = cat,
                currentValue = if (settings.uiSoundsEnabled) "Enabled" else "Disabled",
                description = "Plays subtle synthesized console clicks when moving focus, confirming selections, toggling favorites, or reaching list boundaries.",
                tip = "Respects your device's media/system volume and mutes cleanly via the Quick Settings Blade."
            )

            "console_sound_pack" -> SettingGuideEntry(
                title = "Console Sound Pack",
                categoryLabel = cat,
                currentValue = settings.effectiveSoundPack.label,
                description = "Switches the layered multi-harmonic UI audio identity across focus ticks, tab switches, confirmations, game launches, and cold boot: Tactile Console, Classic Chime, Crisp Minimal, or Off.",
                tip = "Tap any pack pill to hear an instant preview chime."
            )

            "controller_tester" -> SettingGuideEntry(
                title = "Controller Input Tester",
                categoryLabel = cat,
                currentValue = if (isControllerTesting) "Capturing Live Inputs" else "Ready",
                description = "Switches the secondary Companion Deck into a live interactive gamepad diagnostic view that lights up every shoulder, trigger, D-pad, face button, stick click, and analog axis in real time.",
                tip = "Press Confirm to start testing; tap Stop Test on the 2nd screen when finished."
            )

            // ── GAME COMPANION ──
            "companion_widget_category" -> SettingGuideEntry(
                title = "Companion Widget Categories",
                categoryLabel = cat,
                currentValue = "Studio & 7 Widgets",
                description = "Switches between the main Companion Studio and deep per-widget settings for Home, Speedrun, Trophies, Notes, Apps, Guides, and Vitals.",
                tip = "Use Left/Right and Confirm to jump between widget settings categories."
            )

            "companion_overlay_setup" -> SettingGuideEntry(
                title = "Persistent In-Game Companion Overlay",
                categoryLabel = cat,
                currentValue = if (settings.persistentSecondaryOverlay && permissionState.canDrawOverlays) {
                    "Active on 2nd Screen"
                } else if (!permissionState.canDrawOverlays) {
                    "Permission Needed"
                } else {
                    "Disabled"
                },
                description = "Automatically displays your per-game Companion on the second screen whenever you launch a single-screen game or emulator, without taking controller focus away from the game. Native dual-screen systems (DS/3DS/Wii U) still release Screen 2 automatically.",
                tip = "Tap Grant Overlay Permission once on Android to unlock seamless 2nd-screen persistence."
            )

            "companion_playstyle_presets" -> SettingGuideEntry(
                title = "Companion Playstyle Presets",
                categoryLabel = cat,
                currentValue = "4 One-Tap Profiles",
                description = "Configures timer layout, trophy refresh, notes, vitals graphs, and OLED dimming across every Game Companion widget in one tap (Speedrunner, Trophy Hunter, RPG, or Minimal OLED).",
                tip = "You can still customize any single game individually using the in-game Tweaks override."
            )

            "companion_ra_auto_refresh" -> SettingGuideEntry(
                title = "RetroAchievements 60s Auto-Refresh",
                categoryLabel = cat,
                currentValue = if (settings.companionRaAutoRefresh) "Every 60 Seconds" else "Manual Refresh Only",
                description = "When enabled, the Trophies companion tab checks RetroAchievements every 60 seconds during gameplay so newly unlocked achievements light up automatically without tapping Refresh.",
                tip = "You can also toggle 60s auto-refresh directly inside the Trophies tab while playing."
            )

            "companion_walkthrough_engine" -> SettingGuideEntry(
                title = "Default Walkthrough Search Engine",
                categoryLabel = cat,
                currentValue = settings.walkthroughSearchEngine,
                description = "Sets the default site used by the Walkthrough Search tab when looking up guides, bosses, maps, or secrets for your active game. You can still switch engines instantly mid-game.",
                tip = "Google is selected by default, with one-tap switches for GameFAQs, StrategyWiki, YouTube, and DuckDuckGo."
            )

            "companion_speedrun_centiseconds" -> SettingGuideEntry(
                title = "Speedrun Centisecond Precision",
                categoryLabel = cat,
                currentValue = if (settings.speedrunShowCentiseconds) "00:00.00" else "00:00",
                description = "Shows hundredths of a second (.00) on the Speedrun Timer stopwatch and split deltas for frame-tight comparisons against your Personal Best and Gold segments.",
                tip = "Turn off for a calmer whole-second display during casual runs."
            )

            "companion_speedrun_haptics" -> SettingGuideEntry(
                title = "Speedrun Split Haptic Pulse",
                categoryLabel = cat,
                currentValue = if (settings.speedrunSplitHaptics) "Enabled" else "Muted",
                description = "Plays a crisp tactile pulse on your handheld whenever you tap Split, set a Gold best segment, or finish a run on the Speedrun Timer.",
                tip = "Makes tapping the bottom Split button unmistakable without looking away from the action."
            )

            "companion_studio_actions" -> SettingGuideEntry(
                title = "Per-Game Layout Editor & Live Preview",
                categoryLabel = cat,
                currentValue = "Per-Game • Copy Layout • Live Preview",
                description = "Pick any game in your library to customize its up to 4 companion tabs, edit speedrun splits, scratchpad notes, checklists, or pinned quick apps, copy a finished layout from another game, or launch a live interactive preview.",
                tip = "Changes save instantly to your library and travel inside koreds_backup.json."
            )

            // ── EMULATORS ──
            "emulator_actions" -> SettingGuideEntry(
                title = "Emulator Manager & Auto-Scan",
                categoryLabel = cat,
                currentValue = "Full-Screen Core Manager",
                description = "Open the full-screen Emulator Manager to inspect or override which emulator and RetroArch core launches each console, configure dual-screen release behavior per system, or run an immediate scan for newly installed emulators.",
                tip = "Use Left/Right to choose between 'Open Emulator Manager' and 'Rescan Installed Emulators'."
            )

            // ── STORAGE & BACKUP ──
            "workspace_root_input", "browse_workspace_root" -> SettingGuideEntry(
                title = "KoreDS Workspace Root",
                categoryLabel = cat,
                currentValue = KoreWorkspaceManager.formatFriendlyFolderBadge(settings.workspaceRootPath),
                description = "The primary base folder where KoreDS organizes your ROMs, scraped artwork, portable backups, and downloaded app updates.",
                tip = "Press Confirm to choose a folder safely using Android's system folder picker."
            )

            "create_esde_folders" -> SettingGuideEntry(
                title = "Generate Standard Console Folders",
                categoryLabel = cat,
                currentValue = "ES-DE Compatible Layout",
                description = "Automatically creates clean, ES-DE compatible subfolders for every supported retro console so you can drop ROMs straight into place.",
                tip = "Safe to run anytime — existing files and folders are never overwritten."
            )

            "use_custom_roms", "custom_roms_input", "browse_custom_roms" -> SettingGuideEntry(
                title = "Custom Primary ROMs Folder",
                categoryLabel = cat,
                currentValue = if (settings.useCustomRomsPath) {
                    KoreWorkspaceManager.formatFriendlyFolderBadge(settings.rootRomsPath)
                } else {
                    "Workspace Default"
                },
                description = "Points KoreDS to an existing ROMs folder you choose anywhere on your device instead of the default workspace folder—ideal if you share one ROM library with ES-DE, Daijisho, or RetroArch.",
                tip = "Remember to tap 'Save & Scan Library' after changing folders."
            )

            "use_secondary_roms", "secondary_roms_input", "browse_secondary_roms" -> SettingGuideEntry(
                title = "Secondary ROMs Folder (microSD)",
                categoryLabel = cat,
                currentValue = if (settings.useSecondaryRomsPath) {
                    KoreWorkspaceManager.formatFriendlyFolderBadge(settings.secondaryRomsPath)
                } else {
                    "Disabled"
                },
                description = "Adds a second ROM folder—typically on a removable microSD card—that KoreDS scans and merges seamlessly into the same console folders alongside your internal storage ROMs.",
                tip = "Great for storing large disc-based PS2/GameCube/PSP libraries on SD while keeping handheld ROMs internal."
            )

            "use_custom_media", "custom_media_input", "browse_custom_media" -> SettingGuideEntry(
                title = "Custom Downloaded Media Folder",
                categoryLabel = cat,
                currentValue = if (settings.useCustomMediaPath) {
                    KoreWorkspaceManager.formatFriendlyFolderBadge(settings.customMediaPath)
                } else {
                    "Workspace Default"
                },
                description = "Sets a custom folder for boxart, title screens, and system covers so you can reuse existing ES-DE scraped artwork folders without re-downloading images.",
                tip = "Supports standard ES-DE cover and screenshot folder layouts."
            )

            "save_and_scan" -> SettingGuideEntry(
                title = "Save Paths & Rescan Library",
                categoryLabel = cat,
                currentValue = "Apply & Index",
                description = "Persists all workspace, ROM, secondary SD, and media folder paths and immediately runs a fresh library scan across every console folder.",
                tip = "A thin cyan line appears along the top screen edge while scanning runs in the background."
            )

            "scraper_actions" -> SettingGuideEntry(
                title = "Artwork Batch Scraper",
                categoryLabel = cat,
                currentValue = "Libretro Thumbnails",
                description = "Downloads official boxart and title-screen artwork automatically for your retro ROMs. 'Scrape Missing' fills only blank games quickly, while 'Re-Scrape All' refreshes artwork across your entire library.",
                tip = "A thin light-purple ambient line tracks progress along the bottom screen edge."
            )

            "full_backup_actions" -> SettingGuideEntry(
                title = "Portable Full Backup & Restore",
                categoryLabel = cat,
                currentValue = "koreds_backup.json",
                description = "Exports or restores all non-secret KoreDS settings, favorites, playtime totals, custom collections, pinned Android apps, hidden apps, top-bar page toggles, and per-console emulator overrides in one portable file.",
                tip = "Passwords and API tokens are intentionally excluded for security so the backup file is safe to share or archive."
            )

            "emulator_json_actions" -> SettingGuideEntry(
                title = "Emulator Rules JSON Export / Import",
                categoryLabel = cat,
                currentValue = "Console Overrides Only",
                description = "Exports or imports just your console-to-emulator and RetroArch core mapping rules without touching your other settings or game stats.",
                tip = "Handy when copying a tuned emulator setup between two handhelds."
            )

            "storage_maintenance_actions" -> SettingGuideEntry(
                title = "Storage Maintenance & Cache Cleanup",
                categoryLabel = cat,
                currentValue = "Image Cache & Old APKs",
                description = "Reclaims storage space by clearing Coil's decoded thumbnail disk cache or deleting previously downloaded KoreDS update APK installers once you've already installed them.",
                tip = "Clearing image cache never deletes your saved workspace boxart files."
            )

            // ── UPDATES & ABOUT ──
            "github_prereleases" -> SettingGuideEntry(
                title = "Include Pre-Release Builds",
                categoryLabel = cat,
                currentValue = if (settings.includePreReleases) "Enabled" else "Stable Only",
                description = "Allows the updater to detect and install beta or nightly pre-release APKs tagged on KoreDS's GitHub Releases (`KVN-92/KoreDS`) rather than waiting for full stable releases.",
                tip = "Enable this if you want the latest automatic builds directly in-app."
            )

            "github_autocheck" -> SettingGuideEntry(
                title = "Auto-Check Updates on Startup",
                categoryLabel = cat,
                currentValue = if (settings.autoCheckUpdates) "Enabled" else "Manual Only",
                description = "Quietly checks KoreDS GitHub Releases in the background when the launcher opens and lets you know whenever a newer build is ready.",
                tip = "Never auto-downloads APKs without your confirmation."
            )

            "github_check_actions" -> SettingGuideEntry(
                title = "Scan, Download & Install Updates",
                categoryLabel = cat,
                currentValue = com.example.data.local.DEFAULT_GITHUB_REPO,
                description = "Press Scan for Updates to check KoreDS GitHub Releases immediately. When a newer build is found, a Download button appears, fills with live progress as the APK downloads, and flips to Install once finished.",
                tip = "After updating, KoreDS will greet you with a What's New screen summarizing the latest changes."
            )

            "rerun_setup_wizard" -> SettingGuideEntry(
                title = "Re-run Setup Wizard",
                categoryLabel = cat,
                currentValue = "8-Step Guided Setup",
                description = "Reopens the welcoming first-time setup wizard so you can revisit controls, display, permissions, folders, Home Hub, or optional accounts. All your current settings stay pre-filled.",
                tip = "Press Back to Settings anytime if you just want to peek around."
            )

            "clear_credentials" -> SettingGuideEntry(
                title = "Clear Saved Accounts & Tokens",
                categoryLabel = cat,
                currentValue = "RomM • RA • GitHub",
                description = "Signs out of RomM Cloud and RetroAchievements and clears any saved GitHub access token from device storage without deleting your local ROMs, favorites, or collections.",
                tip = "Useful before lending out your handheld or switching servers."
            )

            "companion_grant_overlay" -> SettingGuideEntry(
                title = "Grant Overlay Permission",
                categoryLabel = cat,
                currentValue = if (permissionState.canDrawOverlays) "Granted" else "Permission Needed",
                description = "Opens Android's Display Over Other Apps screen so KoreDS can keep your Game Companion visible on the secondary screen while an emulator runs on Screen 1.",
                tip = "Only needs to be granted once."
            )

            "companion_reset_all_tweaks" -> SettingGuideEntry(
                title = "Reset All Companion Tweaks",
                categoryLabel = cat,
                currentValue = "Factory Defaults",
                description = "Restores visual style, timer layout, trophy refresh, notes, guides, and vitals settings across every Game Companion widget back to factory defaults.",
                tip = "Per-game widget tab lists and saved notes stay intact."
            )

            "companion_studio_switch_game" -> SettingGuideEntry(
                title = "Switch Studio Game",
                categoryLabel = cat,
                currentValue = "Per-Game Picker",
                description = "Pick any game in your library to customize its companion tabs, reorder active widgets, or preview its live second-screen deck.",
                tip = "Use D-pad Up/Down inside the picker and press Confirm to select a game."
            )

            "companion_studio_preview_actions" -> SettingGuideEntry(
                title = "Live Preview & Layout Tools",
                categoryLabel = cat,
                currentValue = "Preview • Copy • Reset",
                description = "Launch a full live interactive preview of this game's Companion Deck, copy a finished widget layout from another game, or reset this game back to the fixed Home tab only.",
                tip = "Use Left/Right to highlight Live Preview, Copy Layout, or Reset."
            )

            else -> when {
                rowId.startsWith("companion_widget_active_") -> SettingGuideEntry(
                    title = "Active Companion Tab",
                    categoryLabel = cat,
                    currentValue = "Enabled",
                    description = "Reorder this active Companion widget tab using Move Up / Move Down, or toggle it off to free up one of your 4 custom per-game slots.",
                    tip = "Use Left/Right to pick Move Up, Move Down, or Switch, then press Confirm."
                )

                rowId.startsWith("companion_widget_inactive_") -> SettingGuideEntry(
                    title = "Add Companion Tab",
                    categoryLabel = cat,
                    currentValue = "Available",
                    description = "Enable this widget tab for the selected game (up to 4 custom tabs alongside the fixed Home tab).",
                    tip = "Press Confirm or Right to enable this tab."
                )

                rowId.startsWith("tweak_reset_") -> SettingGuideEntry(
                    title = "Reset Widget Settings",
                    categoryLabel = cat,
                    currentValue = "Category Defaults",
                    description = "Restores all global tweak options in this widget category back to their default values.",
                    tip = "Use L1 / R1 at any time to switch between Game Companion sub-tabs."
                )

                rowId.startsWith("tweak_") -> SettingGuideEntry(
                    title = "Companion Widget Tweak",
                    categoryLabel = cat,
                    currentValue = "Global Default",
                    description = "Fine-tune how this Game Companion widget looks and behaves across all games. Use Left/Right to cycle options, toggle switches, or step sliders.",
                    tip = "Use L1 / R1 to jump between Studio, Home, Speedrun, Trophies, Notes, Apps, Guides, and Vitals."
                )

                rowId.startsWith("speedrun_") -> SettingGuideEntry(
                    title = "Speedrun Split Shortcuts",
                    categoryLabel = cat,
                    currentValue = "Controller & Keyboard",
                    description = "Configure hotkeys, external USB/Bluetooth keyboard splitting, anti-bounce cooldown, and custom Start/Split, Undo, Skip, Pause, or Reset bindings.",
                    tip = "Press Confirm on Bind / Rebind to capture any controller button, stick direction, 2-input chord, or keyboard key."
                )

                else -> categoryOverview(activeCategory)
            }
        }
    }
}
