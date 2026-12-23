package com.example.feature.onboarding

import androidx.compose.runtime.Immutable
import com.example.data.local.FaceButtonLayout
import com.example.data.local.UserSettings
import com.example.feature.home.HomeHubPreset
import com.example.system.SystemPermissionState

/**
 * 8 welcoming first-time console setup steps for KoreDS.
 * Controls appear early so Nintendo/AYN/Xbox A/B mapping feels natural immediately.
 */
enum class OnboardingStep(
    val index: Int,
    val shortLabel: String,
    val title: String,
    val subtitle: String
) {
    WELCOME(
        index = 0,
        shortLabel = "Welcome",
        title = "Welcome home, player",
        subtitle = "Let's tailor KoreDS to your handheld in about two minutes — everything stays right on your device."
    ),
    CONTROLS(
        index = 1,
        shortLabel = "Controls",
        title = "Choose Your Button Style",
        subtitle = "Pick the layout printed on your handheld so Confirm and Back feel natural right away."
    ),
    DISPLAY_THEME(
        index = 2,
        shortLabel = "Display",
        title = "Display & Console Look",
        subtitle = "Dial in your screens, smoothness, and colors — changes preview live behind this card."
    ),
    PERMISSIONS(
        index = 3,
        shortLabel = "Permissions",
        title = "Quick Android Permissions",
        subtitle = "Plain-English permissions that let KoreDS find your games, track playtime, and keep both screens working smoothly."
    ),
    FOLDERS_EMULATORS(
        index = 4,
        shortLabel = "Folders",
        title = "Your Games & Emulators",
        subtitle = "Point KoreDS to your games with Android's folder picker — no typing file paths."
    ),
    HOME_PAGES(
        index = 5,
        shortLabel = "Home Hub",
        title = "Personalize Your Home",
        subtitle = "Pick a starting widget layout and choose which pages show up in your top bar."
    ),
    ACCOUNTS(
        index = 6,
        shortLabel = "Accounts",
        title = "Cloud & Trophies (Optional)",
        subtitle = "Totally optional — link RomM or RetroAchievements now, or skip straight ahead."
    ),
    READY(
        index = 7,
        shortLabel = "Ready",
        title = "You're All Set!",
        subtitle = "Here's a quick recap of your setup. Jump in whenever you're ready to play."
    );

    companion object {
        fun fromIndex(index: Int): OnboardingStep =
            entries.getOrNull(index.coerceIn(0, entries.lastIndex)) ?: WELCOME
    }
}

enum class OnboardingAccountModal {
    NONE,
    ROMM,
    RETRO_ACHIEVEMENTS
}

@Immutable
data class OnboardingSessionState(
    val isActive: Boolean = false,
    val isRerunFromSettings: Boolean = false,
    val currentStep: OnboardingStep = OnboardingStep.WELCOME,
    val highestStepReached: Int = 0,
    val focusedItemId: String? = null,
    val showSkipConfirmDialog: Boolean = false,
    val activeAccountModal: OnboardingAccountModal = OnboardingAccountModal.NONE,
    val showMorePermissions: Boolean = false
)

@Immutable
data class OnboardingFocusGuide(
    val title: String,
    val badge: String,
    val explanation: String,
    val tip: String
)

/**
 * Pure launch gate ensuring onboarding appears automatically only on true fresh installs,
 * while auto-skipping existing upgraders who already have version history, accounts, or games.
 */
object OnboardingEvaluator {
    fun shouldShowOnLaunch(
        savedOnboardingCompleted: Boolean?,
        lastSeenVersionCode: Int,
        lastSeenVersionName: String,
        hasConfiguredAccounts: Boolean,
        hasExistingGames: Boolean
    ): Boolean {
        if (savedOnboardingCompleted != null) {
            return !savedOnboardingCompleted
        }
        if (lastSeenVersionCode > 0 ||
            lastSeenVersionName.isNotBlank() ||
            hasConfiguredAccounts ||
            hasExistingGames
        ) {
            return false
        }
        return true
    }
}

/**
 * Warm, jargon-free plain-English guide shown on Screen 2 (Companion Welcome Guide)
 * during first-time setup. Never exposes raw Android permission constants.
 */
object OnboardingGuideCatalog {

    fun resolve(
        step: OnboardingStep,
        focusedItemId: String?,
        settings: UserSettings,
        permissionState: SystemPermissionState,
        isDualScreenActive: Boolean
    ): OnboardingFocusGuide {
        val itemGuide = focusedItemId?.let {
            guideForItem(it, settings, permissionState, isDualScreenActive)
        }
        return itemGuide ?: guideForStep(step, permissionState, isDualScreenActive)
    }

    private fun guideForStep(
        step: OnboardingStep,
        permissionState: SystemPermissionState,
        isDualScreenActive: Boolean
    ): OnboardingFocusGuide = when (step) {
        OnboardingStep.WELCOME -> OnboardingFocusGuide(
            title = "Your handheld, your way",
            badge = "WELCOME",
            explanation = "This guided setup takes about two minutes. You'll pick your button style, display look, game folders, and a few helpful Android settings — and you can change any of them later.",
            tip = "Everything stays 100% on your device. No accounts are required to play."
        )

        OnboardingStep.CONTROLS -> OnboardingFocusGuide(
            title = "Built for real buttons",
            badge = "STEP 2 • CONTROLS",
            explanation = "Picking Nintendo, AYN, or Xbox immediately matches the Confirm and Back buttons to what's printed on your handheld, plus updates every button icon across KoreDS.",
            tip = "Tap any button style card or use your D-pad and press A to test it live."
        )

        OnboardingStep.DISPLAY_THEME -> OnboardingFocusGuide(
            title = if (isDualScreenActive) "Two screens, one console" else "Make it look yours",
            badge = "STEP 3 • DISPLAY",
            explanation = "Choose how KoreDS uses your screens, how smooth animations feel, and whether every page glows with its own unique color theme or one favorite accent.",
            tip = "Watch the glow and motion update immediately as you switch options."
        )

        OnboardingStep.PERMISSIONS -> {
            val essentialsReady = countEssentialGranted(permissionState, isDualScreenActive)
            val essentialsTotal = essentialCount(isDualScreenActive)
            OnboardingFocusGuide(
                title = "Only what helps you play",
                badge = "$essentialsReady OF $essentialsTotal ESSENTIAL",
                explanation = "Android asks for your okay before apps can open game folders, track playtime, or keep your bottom screen alive. Every button here opens the right system switch and checks it off automatically when you come back.",
                tip = "No pressure! If you're unsure about any switch, hit Set Up Later and turn it on anytime in Settings."
            )
        }

        OnboardingStep.FOLDERS_EMULATORS -> OnboardingFocusGuide(
            title = "Simple, picker-based setup",
            badge = "STEP 5 • GAMES",
            explanation = "Pick the main folder where you keep your games and boxart. KoreDS can create neatly named folders for every retro console so you just drop your ROMs right in.",
            tip = "KoreDS uses Android's built-in folder picker — you never need to type a folder path."
        )

        OnboardingStep.HOME_PAGES -> OnboardingFocusGuide(
            title = "Your starting dashboard",
            badge = "STEP 6 • HOME HUB",
            explanation = "Choose a ready-made Home Hub layout that fits how you play — whether that's pure game shelves, weather and reminders, or a dual-screen command center. You can hide any top-bar page you don't use.",
            tip = "You can rearrange, resize, or add individual widgets anytime right from Home."
        )

        OnboardingStep.ACCOUNTS -> OnboardingFocusGuide(
            title = "Optional cloud & trophies",
            badge = "STEP 7 • OPTIONAL",
            explanation = "Connect a personal RomM game server to browse and download your library over Wi-Fi, or link RetroAchievements to unlock classic game trophies and track mastery.",
            tip = "Skip this anytime if you only play local games — everything works offline too."
        )

        OnboardingStep.READY -> OnboardingFocusGuide(
            title = "Ready to jump in!",
            badge = "ALL SET",
            explanation = "Your preferences are saved and ready. When you press Enter KoreDS, we'll head straight to your Home Hub and quietly scan your games and installed emulators in the background.",
            tip = "Want to revisit this wizard later? You'll find Re-run Setup Wizard in Settings → Updates & About."
        )
    }

    private fun guideForItem(
        itemId: String,
        settings: UserSettings,
        permissionState: SystemPermissionState,
        isDualScreenActive: Boolean
    ): OnboardingFocusGuide? = when (itemId) {
        // Step 1
        "welcome_start" -> OnboardingFocusGuide(
            title = "Let's Get Started",
            badge = "BEGIN SETUP",
            explanation = "Steps through controls, display, helpful permissions, folders, Home Hub, and optional accounts one calm card at a time.",
            tip = "Use A to continue, B to go back, or L1/R1 to move between steps."
        )
        "welcome_skip" -> OnboardingFocusGuide(
            title = "Skip Setup",
            badge = "OPTIONAL",
            explanation = "Jumps straight into KoreDS using friendly default settings. You can always re-run this setup wizard from Settings → Updates & About.",
            tip = "A quick confirmation pops up first so you don't skip by accident."
        )

        // Step 2 — Controls & Feel
        "layout_nintendo" -> OnboardingFocusGuide(
            title = "Nintendo Button Style",
            badge = if (settings.buttonLayout == FaceButtonLayout.NINTENDO) "SELECTED" else "BUTTON STYLE",
            explanation = "Right button (A) confirms and bottom button (B) goes back — just like Switch, 3DS, and classic Nintendo handhelds.",
            tip = "KoreDS switches your A/B button signals automatically as soon as you pick this."
        )
        "layout_ayn" -> OnboardingFocusGuide(
            title = "AYN Handheld Style",
            badge = if (settings.buttonLayout == FaceButtonLayout.AYN) "SELECTED" else "BUTTON STYLE",
            explanation = "Matches AYN Thor and Odin physical button legends, with right button (A) to confirm and bottom button (B) to go back.",
            tip = "Confirm and Back swap instantly so navigating the rest of setup already feels right."
        )
        "layout_xbox" -> OnboardingFocusGuide(
            title = "Xbox / PC Style",
            badge = if (settings.buttonLayout == FaceButtonLayout.XBOX) "SELECTED" else "BUTTON STYLE",
            explanation = "Bottom button (A) confirms and right button (B) goes back — familiar if you're used to Xbox, Steam Deck, or PC controllers.",
            tip = "X and Y hints across KoreDS automatically adjust to match too."
        )
        "toggle_haptics" -> OnboardingFocusGuide(
            title = "Haptic Feedback",
            badge = if (settings.focusHapticsEnabled) "ON" else "OFF",
            explanation = "Adds gentle, crisp vibration ticks when moving across games, pressing Confirm, or hitting the edge of a menu.",
            tip = "Turn off anytime if you prefer quieter late-night handheld play."
        )
        "toggle_sounds" -> OnboardingFocusGuide(
            title = "UI Click Sounds",
            badge = if (settings.uiSoundsEnabled) "ON" else "OFF",
            explanation = "Plays subtle console-style chimes as you browse pages, toggle settings, and launch games.",
            tip = "Works independently from your game and media volume."
        )

        // Step 3 — Display & Theme
        "display_auto" -> OnboardingFocusGuide(
            title = "Auto Screen Mode",
            badge = "RECOMMENDED",
            explanation = "Automatically enables the second-screen Companion Deck when a bottom screen is connected, and switches to single-screen mode anywhere else.",
            tip = "Best choice for handhelds like the AYN Thor."
        )
        "display_dual" -> OnboardingFocusGuide(
            title = "Dual-Screen Mode",
            badge = "SCREEN LAYOUT",
            explanation = "Keeps the Companion Deck turned on so you can browse extra info, widgets, and quick game tools on your second screen.",
            tip = "On phones, KoreDS frames both screens comfortably with touch controls."
        )
        "display_single" -> OnboardingFocusGuide(
            title = "Single-Screen Mode",
            badge = "SCREEN LAYOUT",
            explanation = "Runs KoreDS as a clean full-screen launcher on one display without activating the secondary Companion Deck.",
            tip = "Great for battery savings or traditional one-screen handhelds."
        )
        "refresh_30" -> OnboardingFocusGuide(
            title = "30 Hz Battery Saver",
            badge = "SMOOTHNESS",
            explanation = "Lowers menu refresh rate to conserve battery while browsing your library.",
            tip = "Your emulators still control their own in-game frame rates."
        )
        "refresh_60" -> OnboardingFocusGuide(
            title = "60 Hz Balanced",
            badge = "RECOMMENDED",
            explanation = "Smooth, responsive menus with great battery life on every handheld screen.",
            tip = "Ideal everyday default for most players."
        )
        "refresh_120" -> OnboardingFocusGuide(
            title = "120 Hz Ultra Smooth",
            badge = "SMOOTHNESS",
            explanation = "Silky-smooth scrolling and focus animations on high-refresh-rate displays.",
            tip = "Uses slightly more battery than 60 Hz."
        )
        "toggle_per_page_themes" -> OnboardingFocusGuide(
            title = "Per-Page Colored Themes",
            badge = if (settings.perPageThemesEnabled) "ON" else "OFF",
            explanation = "Gives Home, Library, Apps, Cloud, Trophies, Downloads, and Settings their own signature color glow so you always know where you are.",
            tip = "Turn this off to keep one steady color everywhere."
        )
        "toggle_backdrop" -> OnboardingFocusGuide(
            title = "Live Atmospheric Backdrop",
            badge = if (settings.atmosphericBackdropEnabled) "ON" else "OFF",
            explanation = "Gently blurs focused game artwork behind frosted dark glass cards for a rich console look.",
            tip = "Turn off for a flatter, higher-contrast dark background."
        )

        // Step 4 — Permissions (100% plain English, zero Android constants)
        "perm_storage" -> OnboardingFocusGuide(
            title = "Access Your Game Folders",
            badge = if (permissionState.hasAllFilesAccess) "GRANTED" else "ESSENTIAL",
            explanation = "Lets KoreDS discover your games, save artwork, and read folders on internal storage or your MicroSD card. Your files never leave your device.",
            tip = "Tap Allow, turn the switch on, and press Back to return right here."
        )
        "perm_overlay" -> OnboardingFocusGuide(
            title = "Keep Your Second Screen Alive",
            badge = if (permissionState.canDrawOverlays) "GRANTED" else "ESSENTIAL",
            explanation = "Allows KoreDS to display the touch-friendly Game Companion on your second screen while you play single-screen games — and reliably restore it when you press Home.",
            tip = "KoreDS always steps aside for dual-screen consoles like DS, 3DS, and Wii U."
        )
        "perm_home" -> OnboardingFocusGuide(
            title = "Make KoreDS Your Home Screen",
            badge = if (permissionState.isDefaultHome) "ACTIVE HOME" else "ESSENTIAL",
            explanation = "Sets KoreDS as your main launcher so booting up or pressing the Home button brings back both your game hub and second screen every time.",
            tip = "You can switch back to your original Android launcher anytime."
        )
        "perm_usage" -> OnboardingFocusGuide(
            title = "Track Your Playtime",
            badge = if (permissionState.hasUsageStatsAccess) "GRANTED" else "RECOMMENDED",
            explanation = "Measures how many hours and minutes you spend in each game and emulator so Recently Played and favorites stay accurate.",
            tip = "Stays purely on your device for your own stats."
        )
        "perm_brightness" -> OnboardingFocusGuide(
            title = "Quick Brightness Control",
            badge = if (permissionState.canWriteSystemSettings) "GRANTED" else "RECOMMENDED",
            explanation = "Lets the slider inside KoreDS's Quick Settings Blade adjust your screen brightness without leaving the app.",
            tip = "In dual-screen mode, you can even dim your top and bottom screens separately."
        )
        "perm_notifications" -> OnboardingFocusGuide(
            title = "Download & Update Alerts",
            badge = if (permissionState.hasNotificationPermission) "GRANTED" else "RECOMMENDED",
            explanation = "Shows quiet progress alerts when scraping boxart, downloading cloud games, or checking for KoreDS updates.",
            tip = "Keeps long downloads reliable if you close the clamshell."
        )
        "perm_updates" -> OnboardingFocusGuide(
            title = "One-Tap App Updates",
            badge = if (permissionState.canInstallUnknownApps) "GRANTED" else "RECOMMENDED",
            explanation = "Lets you install new KoreDS updates directly from the app without hunting for files manually.",
            tip = "Updates only ever come from the official KoreDS GitHub releases."
        )
        "more_permissions" -> OnboardingFocusGuide(
            title = "More Optional Permissions",
            badge = "EXTRA FEATURES",
            explanation = "Show extra switches for Bluetooth controller battery, weather location, calendar reminders, voice search mic, gaming Do Not Disturb, and media controls.",
            tip = "Only turn on the extras you actually plan to use."
        )
        "perm_battery" -> OnboardingFocusGuide(
            title = "Uninterrupted Background Downloads",
            badge = if (permissionState.isIgnoringBatteryOptimizations) "GRANTED" else "OPTIONAL",
            explanation = "Prevents Android from pausing big cloud ROM downloads or artwork scraping while the screen is off or the lid is closed.",
            tip = "Helpful if you download large disc-based games."
        )
        "perm_bluetooth" -> OnboardingFocusGuide(
            title = "Bluetooth Controller Battery",
            badge = if (permissionState.hasBluetoothConnect) "GRANTED" else "OPTIONAL",
            explanation = "Shows connected wireless controllers and headphones (plus battery level when supported) inside the Quick Settings Blade.",
            tip = "Skip if you only use built-in handheld controls."
        )
        "perm_location" -> OnboardingFocusGuide(
            title = "Home Weather Location",
            badge = if (permissionState.hasCoarseLocationPermission) "GRANTED" else "OPTIONAL",
            explanation = "Fills in approximate local weather for the Home Hub Weather widget. You can also type any city manually instead.",
            tip = "Uses rough area only — never precise GPS."
        )
        "perm_calendar" -> OnboardingFocusGuide(
            title = "Calendar Events & Reminders",
            badge = if (permissionState.hasReadCalendarPermission) "GRANTED" else "OPTIONAL",
            explanation = "Shows your upcoming Android calendar events alongside KoreDS reminders inside the Home Hub Calendar widget.",
            tip = "Read-only — KoreDS never edits or deletes your Android events."
        )
        "perm_mic" -> OnboardingFocusGuide(
            title = "Voice Search Microphone",
            badge = if (permissionState.hasRecordAudioPermission) "GRANTED" else "OPTIONAL",
            explanation = "Lets you tap the mic button to speak a game title instead of typing on a small handheld keyboard.",
            tip = "Only listens when you explicitly tap the microphone icon."
        )
        "perm_dnd" -> OnboardingFocusGuide(
            title = "Auto Gaming Do Not Disturb",
            badge = if (permissionState.hasDndPolicyAccess) "GRANTED" else "OPTIONAL",
            explanation = "Optionally silences distracting pop-up notifications while you're playing, then turns them right back on when you return to KoreDS.",
            tip = "Controlled anytime by a toggle inside the Quick Settings Blade."
        )
        "perm_media" -> OnboardingFocusGuide(
            title = "Media Controls & Alert Ticker",
            badge = if (permissionState.hasNotificationListenerAccess) "GRANTED" else "OPTIONAL",
            explanation = "Lets the Quick Settings Blade show what music or podcasts are playing with play/pause/skip buttons and recent alerts.",
            tip = "KoreDS never stores or sends notification text off your device."
        )

        // Step 5 — Folders & Emulators
        "pick_workspace" -> OnboardingFocusGuide(
            title = "Pick Game Workspace Folder",
            badge = "FOLDER PICKER",
            explanation = "Choose a main folder where KoreDS keeps your ROMs, downloaded boxart, and portable backups. Opens Android's clean folder picker.",
            tip = "Most players create one folder named KoreDS on internal storage or their SD card."
        )
        "create_folders" -> OnboardingFocusGuide(
            title = "Create Standard Console Folders",
            badge = "ONE-TAP SETUP",
            explanation = "Automatically builds neatly named folders for every retro console (SNES, GBA, PS2, 3DS, and more) inside your workspace so organizing games is effortless.",
            tip = "Existing files and folders are never overwritten or deleted."
        )
        "pick_sd" -> OnboardingFocusGuide(
            title = "Add MicroSD ROMs Folder",
            badge = "OPTIONAL",
            explanation = "Already keep games on a MicroSD card? Link a second ROMs folder here so KoreDS scans both locations together.",
            tip = "Great for keeping huge disc libraries on expandable storage."
        )
        "rescan_emulators" -> OnboardingFocusGuide(
            title = "Rescan Installed Emulators",
            badge = "AUTO-DETECT",
            explanation = "Checks which emulators and RetroArch cores are installed so KoreDS automatically pairs each system with the best launcher.",
            tip = "You can always pick a custom emulator per console or game later."
        )
        "obtainium_pack" -> OnboardingFocusGuide(
            title = "Get Safe Emulators (Obtainium Pack)",
            badge = "SIDELOAD PACK",
            explanation = "KoreDS only uses emulators and RetroArch cores already installed on your handheld. If you need any emulators, this opens the community-curated RJNY Obtainium Emulation Pack so you can install safe, official builds.",
            tip = "You can also get per-console recommendations anytime inside Emulator Manager or when launching a game."
        )

        // Step 6 — Home Hub & Pages
        "toggle_glass_cards" -> OnboardingFocusGuide(
            title = "Translucent Glass Cards",
            badge = "HOME STYLE",
            explanation = "Gives your Home Hub widgets frosted, see-through Obsidian glass cards that let your console artwork glow softly behind them.",
            tip = "Turn off for solid dark cards with maximum text contrast."
        )
        "page_apps" -> OnboardingFocusGuide(
            title = "Android Apps Page",
            badge = if (settings.showAppsPage) "VISIBLE" else "HIDDEN",
            explanation = "Shows a dedicated top-bar page for all your installed Android games and apps with an A–Z jump bar.",
            tip = "Hide if you prefer launching favorites straight from Home."
        )
        "page_cloud" -> OnboardingFocusGuide(
            title = "Cloud Library Page",
            badge = if (settings.showCloudPage) "VISIBLE" else "HIDDEN",
            explanation = "Shows the RomM Cloud tab so you can browse and download games from your home server.",
            tip = "You can hide this now and turn it back on anytime in Settings → Home Hub."
        )
        "page_trophies" -> OnboardingFocusGuide(
            title = "Trophies Page",
            badge = if (settings.showTrophiesPage) "VISIBLE" else "HIDDEN",
            explanation = "Shows the RetroAchievements page with your rank, progress, and unlocked badges.",
            tip = "Turn off if you don't chase retro achievements."
        )
        "page_downloads" -> OnboardingFocusGuide(
            title = "Downloads Page",
            badge = if (settings.showDownloadsPage) "VISIBLE" else "HIDDEN",
            explanation = "Shows the queue for cloud game downloads and progress tracking.",
            tip = "Handy whenever you use a RomM server."
        )

        // Step 7 — Accounts
        "connect_romm" -> OnboardingFocusGuide(
            title = "RomM Cloud Library",
            badge = if (settings.isRommConfigured) "CONNECTED" else "OPTIONAL",
            explanation = "Connect your own RomM server URL and sign in to stream your catalog metadata and download games right onto your handheld.",
            tip = "Your server password/token stays strictly on this device."
        )
        "connect_ra" -> OnboardingFocusGuide(
            title = "RetroAchievements",
            badge = if (settings.isRaConfigured) "CONNECTED" else "OPTIONAL",
            explanation = "Link your free RetroAchievements username and Web API Key to see achievement checklists, hardcore progress, and recently mastered games.",
            tip = "You can grab your Web API Key anytime from RetroAchievements account settings."
        )

        // Step 8 & navigation
        "finish_enter" -> OnboardingFocusGuide(
            title = "Enter KoreDS",
            badge = "LAUNCH",
            explanation = "Saves your setup, opens your Home Hub, and quietly scans your games and emulators in the background so you can explore right away.",
            tip = "Press L2/R2 anytime to glide between pages, or START for the Quick Settings Blade."
        )
        "nav_back" -> OnboardingFocusGuide(
            title = "Previous Step",
            badge = "NAVIGATION",
            explanation = "Moves back one step without losing any choices you already made.",
            tip = "Press B on your controller to step back quickly."
        )
        "nav_next" -> OnboardingFocusGuide(
            title = "Next Step",
            badge = "NAVIGATION",
            explanation = "Moves forward to the next setup card. Your changes save immediately as you go.",
            tip = "Press R1 anytime to hop forward, or click a progress pill at the top."
        )

        else -> when {
            itemId.startsWith("accent_") -> OnboardingFocusGuide(
                title = "OS Theme Accent",
                badge = "COLOR",
                explanation = "Sets the main highlight color used across buttons, focus glows, and cards when Per-Page Colored Themes is turned off.",
                tip = "Warning, Gold, and Connected Green colors always stay clear and unmistakable."
            )
            itemId.startsWith("preset_") -> {
                val presetId = itemId.removePrefix("preset_")
                val preset = HomeHubPreset.entries.firstOrNull { it.id == presetId }
                OnboardingFocusGuide(
                    title = preset?.label ?: "Home Hub Preset",
                    badge = "WIDGET LAYOUT",
                    explanation = preset?.subtitle ?: "Applies a ready-made arrangement of Home Hub widgets across your screen(s).",
                    tip = "You can add, remove, or resize any widget later directly on Home."
                )
            }
            else -> null
        }
    }

    fun essentialCount(isDualScreenActive: Boolean): Int =
        if (isDualScreenActive) 3 else 2

    fun countEssentialGranted(
        permissionState: SystemPermissionState,
        isDualScreenActive: Boolean
    ): Int {
        var count = 0
        if (permissionState.hasAllFilesAccess) count++
        if (isDualScreenActive && permissionState.canDrawOverlays) count++
        if (permissionState.isDefaultHome) count++
        return count
    }
}
