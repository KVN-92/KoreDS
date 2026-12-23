# Changelog

All notable updates to **KoreDS** are documented here, newest first. Every release includes a plain-English summary alongside grouped **Added**, **Improved**, and **Fixed** highlights that also power GitHub Pre-Release notes and KoreDS's in-app **What's New** splash screen.

## [Unreleased]

**Exact-Fit 5×2 Game Cards & 6×3 Android Apps, Zero Hover Clipping, Cloud Electric Magenta Theme, Cleaner Top Bar & No APK Popups.** Refines viewport grid math so game posters and Android apps fit cleanly without vertical or hover cutoff, gives the Cloud page a distinct unified color across both screens, removes global APK install banners, and moves the active console title directly onto the top bar.

### Improved
- **Exact-Fit 6×3 Android Apps Viewport**: Recalculated vertical tile heights to account for the active alphabetical divider and vertical gaps so 3 full rows fit cleanly without bottom cutoff.
- **Exact-Fit 5×2 Game Cards**: Sized Local Library and Cloud Library game grids to a crisp 5×2 layout with proportional poster height and compact footers so both rows fit completely on screen.
- **Cloud Electric Magenta Theme Throughout**: Updated the Cloud tab accent to **Electric Magenta (`#F45BA5`)** and unified all Cloud login cards, headers, download queues, badges, platform/ROM cards, and Companion views to match.
- **Console Title on Top-Left Bar**: Removed the `Page X / Y` badge and placed the active console or Cloud platform name (with back button and accent dot) on the far top-left on the same line as the centered pages bar, trimming the duplicate inner title bar.

### Fixed
- **Zero Hover & Focus-Halo Cutoff**: Raised focused tile `zIndex` inside `koreConsoleFocusHalo`, clipped shimmer to card corners, inset focus strokes, and added breathing `contentPadding` across Home, Console, Game, Android Apps, and Cloud grids (plus refined 2-row viewport scroll framing).
- **Removed App-Wide APK Install Popups**: Removed the global `GitHubUpdateBanner` across tabs and disabled the startup `NewUpdateApkDetected` banner; updates remain available anytime in **Settings → Updates**.

## [v1.0-pre.14] - 2026-12-23

**Per-Page Colored Themes, Redesigned Top Bar & Quick Settings Blade, Real Hardware Vitals, L2/R2 Page Switching, 6×3 A–Z Android Apps Grid, AYN/Nintendo Auto A/B Swap, Controller Stability & SAF-Only Storage.** This update gives every top-level space its own color identity, modernizes the HUD and right-edge Quick Settings Blade with accurate SoC telemetry, upgrades Android Apps into a vertical A–Z grid, eliminates raw folder paths across the app, and fixes every root cause of controller unresponsiveness.

### Added
- **Per-Page Colored Themes**: Assigned distinct accent palettes across both Primary and Companion screens—Home (Cyan `#00E5FF`), Library (Indigo `#818CF8`), Apps (Emerald `#10B981`), Cloud (Sky `#38BDF8`), Trophies (Gold `#FFB800`), Downloads (Coral `#FF7849`), and Settings (Lavender `#C084FC`)—with a new **Per-Page Colored Themes** toggle under Settings → General (ON by default) to lock to a single accent.
- **AYN Button Style & Automatic A/B Swap**: Added **AYN** alongside **Nintendo** and **Xbox** face-button styles; selecting **Nintendo** or **AYN** automatically swaps physical A/B signals so printed A confirms and B cancels, while **Xbox** uses standard South A confirm and East B cancel (manual override remains available).
- **Accurate Device Vitals & Live Metrics**: Upgraded hardware telemetry to read SoC thermal zones with `HardwarePropertiesManager` and battery fallbacks, displaying CPU peak GHz, GPU MHz, RAM GB, and Power W across Home Device Vitals, Game Companion Vitals, and the Quick Settings Blade vitals strip.
- **Vertical 6×3 Android Apps Grid with A–Z Rail**: Replaced the horizontal pager with a smooth 6-column vertical grid sized for 3 rows per viewport, generous side padding to prevent focus-halo clipping, `#` / `A–Z` section dividers, and a far-right frosted jump rail controllable by D-pad, tap, or drag.
- **Custom Percentage-Fill Battery Icon**: Added a custom Canvas battery icon whose internal fill level matches the exact battery percentage without any surrounding pill chrome.

### Improved
- **Redesigned 3-Zone Top Bar**: Placed Home Search and Add Widget on the far top-left (and `Page X / Y` only on Library), centered the `[L2/LT] Pages [R2/RT]` bar with a minimal glowing underline under the active icon and label, and pinned larger bare Wi-Fi, Bluetooth, Clock, and percentage-fill Battery indicators to the far top-right.
- **Remapped Global Triggers (`L2/R2` & `L1/R1`)**: Moved top-level page switching to **L2 / R2** (supporting both digital and Hall-effect analog triggers, labeled **LT / RT** on Xbox), while **L1 / R1** drive sub-tabs, filter pills, Emulator Manager/Picker filters, A–Z jumping, and fast scrolling.
- **Flush Right-Edge Quick Settings Blade**: Rebuilt the slide-over Quick Settings panel as a docked translucent Obsidian Glass blade featuring a luminous left-edge rim (zero 4-sided border), subtle top radial glow, bare BT/Battery header, live vitals strip, inset rounded sliders with vertical glowing thumb nubs, toggle tiles with left active indicator bars, and circular button-layout keycap prompts.
- **SAF-Only Folder Pickers Everywhere**: Removed all raw directory text inputs and hardcoded path strings across Storage settings, Emulator Picker, Library, Cloud, and companion views, replacing them with Android folder pickers, a `.so` core file picker, and clean volume/folder badges.

### Fixed
- **Controller Unresponsiveness & Focus Recovery**: Fixed all six root causes of dropped gamepad input by reclaiming focus after non-text touches on the second screen, clearing stale Cloud/RA companion search focus on exit, unconditionally releasing D-pad and L2/R2 latches on `ACTION_UP`, resetting stale search/quick-action ticks across tab switches, locking Cloud/RA navigation properly, and wiring inline modal hosts across every companion deck.
- **Hall-Effect Trigger Double-Skip Prevention**: Preserved composite L2/R2 trigger latches during directional hold resets on page switches so analog axis events firing milliseconds after digital presses cannot skip two pages at once.

## [v1.0-pre.13] - 2026-12-23

**Unified Obsidian Glass Handheld Console OS.** Brought the entire KoreDS experience under one cohesive Obsidian Glass design system with global accent customization, atmospheric backdrops, animated console focus halos, streamlined navigation chrome, and consistent controller parity across every screen and dialog.

### Added
- **Unified Obsidian Glass Design System**: Introduced shared glass surface tokens, an OS theme accent picker, atmospheric backdrops, a **Reduce Motion** toggle, and draw-phase animated console focus halos.
- **Always-Visible Controller Prompt Bar**: Kept bottom shortcut prompts visible whenever navigating with a controller while hiding them completely in touch mode.

### Improved
- **Condensed Home Hub & Fixed Top Pages Bar**: Tightened Home widget spacing, removed the redundant Home Hub title bar, aligned Home search and widget buttons with the top pages bar, and fixed page-switching truncation and visual glitches.
- **Unified Settings & Companion Parity**: Standardized Settings styling with L1/R1 pill navigation and full controller coverage (keeping Immersive Mode and Display Mode above the fold), streamlined the Quick Settings blade, and aligned Companion, Game Companion, Library, Android Apps, Cloud, RetroAchievements, Downloads, Emulator Manager, and modals to the Obsidian Glass aesthetic.

### Fixed
- **Test Coverage Alignment**: Updated Robolectric UI tests to verify the always-visible controller prompt bar, Glass Cards default ON behavior, and OS Appearance toggles (68/68 passing).

## [v1.0-pre.12] - 2026-12-22

**Customizable Bento Home Hub, Live Weather/Calendar/Notes & Unified App Picker.** Transformed the Home screen and Companion Home into a customizable 11-widget Bento dashboard with free live weather, calendar/reminders, daily checklists, Library batch tools, consistent search everywhere, and expanded quick settings.

### Added
- **11-Widget Bento Home Hub**: Rebuilt Home and Companion Home into resizable Small, Medium, and Wide cards covering Clock & Greeting, Weather, Calendar & Reminders, Recently Played, Favorite Games, Favorite Apps, Device Vitals, RetroAchievements, Quick Actions & Randomizer, Pinned Collections, and Quick Notes & Daily Checklist, with per-widget Main/Companion/Auto screen routing and **Pin Hub** lock.
- **Live Open-Meteo Weather, Mini Calendar & Daily Notes**: Added free 30-minute weather updates (city search, optional GPS, °F/°C toggle, 12-hour & 4-day forecast sheet), a mini calendar (Sunday/Monday start, tap-to-add reminders, Android Calendar sync), and checkable daily notes with optional morning auto-reset.
- **5 Home Presets, Edit Mode & 5-Second Undo**: Added one-tap layout presets, move/resize/screen-swap/glass controls in Edit Home mode, a floating 5-second **Undo** bar after destructive edits, and Full Backup inclusion for Home layout, weather city, reminders, and notes.
- **Unified App Picker**: Replaced three separate app lists with one picker featuring real app icons, instant search, and **All / Games / Utility Apps / Selected** filters across Library Android Games, Home Favorite Apps, and Game Companion Quick Apps.
- **Library Sort & Multi-Select Batch Actions**: Added **A–Z**, **Recent**, **Most Played**, and **Favorites First** sorting plus multi-select batch actions to favorite, add to a collection, or hide multiple games at once.
- **Tab Visibility & Complete Permissions Hub**: Added Settings → General toggles to hide the **Apps** or **Downloads** tabs, expanded the Quick Settings drawer to 6 toggles (**Gaming DND** and **Companion**), and added **Weather Location** and **Calendar Events** permissions to the Permissions Hub.

### Improved
- **Consistent Compact Search Everywhere**: Unified Home, Library, Android Apps, Cloud, and Trophies behind one compact Search icon button that opens an expandable search bar immediately via touch or **Y**.
- **Upgraded Home Hub & Game Companion Settings**: Aligned both sections to the borderless Settings layout with smooth D-pad traversal and live second-screen explanations.

## [v1.0-pre.11] - 2026-12-22

**LiveSplit Speedrun Splitter, Custom Shortcuts, Deep Companion Tweaks & What's New Splash.** Upgraded the In-Game Companion into a full speedrunning toolkit with LiveSplit import/export, keyboard/controller bindings, per-widget playstyle presets, a morphing update button, and a post-update What's New screen.

### Added
- **LiveSplit-Compatible Speedrun Splitter**: Added game/category metadata, start offsets, attempt counts, personal bests, gold best segments, Skip Segment, Undo Split, live pace deltas, and `.lss` / `.json` / `.csv` import and export with preview before applying.
- **Casual Simple Splitter Mode**: Added a one-tap Simple Mode with a giant timer, on-the-fly laps with fastest-lap highlight, a full lower-half touchscreen split pad, Pause/Reset controls, and **Save Laps as Splits**.
- **Custom Split Shortcuts & Keyboard Support**: Added configurable bindings for Start/Split, Undo, Skip, Pause, and Reset across gamepad buttons, analog stick directions, two-button combos, and USB/Bluetooth keyboards (default Space), with collision warnings and a 0–1000ms double-tap cooldown slider.
- **Deep Per-Widget Tweaks & Playstyle Presets**: Added widget switcher chips (`Studio`, `Home`, `Speedrun`, `Trophies`, `Notes`, `Apps`, `Guides`, `Vitals`), four one-tap presets (Speedrunner, Trophy Hunter, RPG, Minimal OLED), per-game overrides, multi-page markdown-exportable notes, trophy spoiler shield, walkthrough bookmarks/history, live sparklines, session goals, and 3 OLED dim styles.
- **Post-Update What's New Splash Screen**: Added an automatic full-screen launch summary after every update, showing cached GitHub release highlights (with bundled fallback) and full touch/controller navigation.

### Improved
- **Streamlined Settings Updates & Morphing Action Button**: Removed manual GitHub link/token fields from the default flow, added **Scan for Updates**, and turned the update button into a live left-to-right progress fill that morphs directly into **Install** when ready.

## [v1.0-pre.10] - 2026-12-22

**Full-Screen Per-Game In-Game Companion Suite.** Launched a customizable zero-chrome second-screen companion that automatically opens alongside single-screen games while stepping aside cleanly for native dual-screen systems like DS, 3DS, and Wii U.

### Added
- **Per-Game Full-Screen Companion & Two-Finger Swiping**: Gave every game a fixed Home overview (boxart, session clock, playtime, trophies, PB, notes count, Sleep 2nd Screen, Return to KoreDS) plus up to 4 customizable pages switched via looping two-finger swipes and a temporary 2-second drop-down page pill.
- **Built-In Companion Widgets**: Launched Trophies, centisecond Speedrun Timer, Notes & Checklists (with timestamps and quick tags), Quick Apps (with a floating edge pill to return to KoreDS), pre-scoped Walkthrough Search (Google, GameFAQs, StrategyWiki, YouTube, DuckDuckGo), and System Vitals.
- **Game Companion Settings Studio**: Added overlay permission setup, per-game layout editing, Copy Layout from Another Game, Live Interactive Preview, global preferences, and Full Backup support.

## [v1.0-pre.9] - 2026-12-22

**Zero-Config Official Updates Repository.** Connected KoreDS's in-app updater directly to its official GitHub Releases feed so update checks work right after install with no manual setup.

### Improved
- **Pre-Filled Updates Repository**: Defaulted the update checker to `KVN-92/KoreDS` across Settings and preferences so players receive Pre-Release update notifications automatically.

## [v1.0-pre.8] - 2026-12-22

**Quick Settings Slide-Over Drawer, Notification Edge Light & Live Settings Guide.** Introduced the slide-over Quick Settings drawer with notification pulses, revamped tap-and-hold controller shortcuts, decluttered the second screen, and turned Settings' lower display into a live plain-English guide.

### Added
- **Right-Side Quick Settings Drawer & Notification Light**: Added a slide-over drawer (opened with Start or a right-edge pull handle) for brightness, volume, mute, screen swap, second-screen sleep, Wi-Fi, Bluetooth, Now Playing controls, and dismissible notifications with a subtle right-edge pulse light.
- **Live Plain-English Second-Screen Settings Guide**: Connected every Settings row to `SettingsGuideCatalog` so the companion screen explains whichever option you highlight, switching to the Controller Tester only when you press Start Test.

### Improved
- **Revamped Tap-and-Hold Controller Shortcuts**: Rebuilt the shortcut layout around crisp tap and hold gestures across Y, X, Start, Select, and shoulder triggers.
- **Borderless Settings, Condensed Top Bar & Decluttered Companion**: Simplified Settings panels, condensed the top pages bar with soft color glow on the active tab, removed redundant shortcut strips on companion views, and expanded Settings to full width with controller-only bottom prompts.

## [v1.0-pre.7] - 2026-12-22

**Deterministic Passphrase Signing & Seamless In-Place APK Updates.** Added zero-`keytool` deterministic release signing and monotonic CI versioning so Android updates KoreDS in-place across every GitHub Pre-Release build.

### Added
- **Deterministic Release Keystore Derivation**: Added `derive_signing_keystore.py` to derive a permanent RSA-2048 release certificate from a single `KORE_SIGNING_SECRET` GitHub secret.
- **Update Certificate Verification**: Added certificate fingerprint checks, signing key ID display in Settings, and automatic monotonic CI version codes.

### Fixed
- **APK Install Intent Compatibility**: Added proper `ClipData` flags to package install intents for reliable in-app APK upgrades across modern Android versions.

## [v1.0-pre.6] - 2026-12-22

**Navigation Lock States & Emulator Picker/Manager Stability.** Hardened modal and picker input handling so controller navigation stays strictly inside Emulator Manager, Emulator Picker, and Inspector dialogs.

### Added
- **Scoped Navigation Lock States**: Added explicit lock states across Emulator Manager, Unified Emulator Picker, and Emulator Inspector dialogs so background grids never steal focus behind open overlays.

### Improved
- **Emulator Manager, Android Apps & Service Logins**: Refined keyboard/controller interactions across Android Apps, Shell Chrome, and the Illustrated Service Login cards for RomM and RetroAchievements.

## [v1.0-pre.5] - 2026-12-22

**Dedicated Home, Android Apps & Downloads Tabs + Illustrated Logins.** Expanded KoreDS into a multi-tab handheld shell with dedicated Home, Android Apps, and Downloads pages, paired with companion views and illustrated cloud/achievement login experiences.

### Added
- **Dedicated Home, Android Apps & Downloads Tabs**: Replaced the modal All Apps drawer with first-class **Home**, **Android Apps** (with async real app icon loading and an App Inspector companion), and **Downloads** tabs.
- **Illustrated RomM & RetroAchievements Login Cards**: Added rich illustrated sign-in experiences for both self-hosted RomM servers and RetroAchievements accounts.

### Improved
- **RomM Cloud Client & Companion Routing**: Hardened `RommClient` API handling and expanded `CompanionDeckRouter` and Full Backup support across the new tabs.

## [v1.0-pre.4] - 2026-12-21

**Full Settings Controller Navigation, Immersive Mode & Motion Engine.** Delivered end-to-end gamepad navigation inside Settings, system-wide immersive edge-to-edge display control, and smoother directional scrolling.

### Added
- **Settings Controller Navigator**: Added `SettingsControllerNavigator` so D-pad and stick navigation flows smoothly across Settings sections and controls.
- **Immersive Mode Controller**: Added `ImmersiveModeController` to manage fullscreen system bars cleanly across dual-screen and handheld form factors.

### Improved
- **Motion Engine, Router & Console Grid**: Upgraded `ControllerMotionEngine`, `ControllerInputRouter`, `ConsoleFolderGrid`, `SecondaryScreenPresentation`, and the Permissions Hub for tighter responsiveness.

## [v1.0-pre.3] - 2026-12-21

**In-App APK Update Compatibility & CI Metadata Hardening.** Strengthened GitHub Releases update parsing, download reliability, and automated pre-release workflow versioning.

### Improved
- **GitHub Update Client & UI**: Expanded `GitHubUpdateClient` and `UpdateComponents` with stronger version comparison, download handling, and clearer update dialogs.
- **Pre-Release Build Metadata**: Improved `app/build.gradle.kts` and `.github/workflows/prerelease.yml` version property wiring for cleaner automated releases.

## [v1.0-pre.2] - 2026-12-21

**Virtual Thor Controller Deck, Unified Modal Host & Typography Refresh.** Added an interactive virtual dual-screen controller deck for testing, unified modal overlays, and upgraded KoreDS's console typography.

### Added
- **Virtual Thor Controller Deck**: Added `VirtualThorControllerDeck` and `VirtualGamepadSink` to simulate clamshell handheld inputs and verify controller routing without external hardware.
- **Unified Modal Host**: Introduced `KoreModalHost` to coordinate in-shell dialogs and overlays consistently across adaptive layouts.

### Improved
- **Typography Refresh**: Replaced bundled fonts with **Outfit** and **Plus Jakarta Sans** across Material typography scales and refined `KoreAppShell` and `KoreShellChrome`.

## [v1.0-pre.1] - 2026-12-21

**KoreDS Dual-Screen Foundation & Smart Emulator Engine.** Initial public pre-release establishing KoreDS's dual-screen AYN Thor Presentation architecture, Room-backed local ROM library, Smart Emulator Resolver, Libretro boxart scraper, RomM cloud downloads, RetroAchievements tracking, and GitHub Pre-Release updater.

### Added
- **Dual-Screen Presentation & Adaptive Shell**: Built the top-screen grid and bottom-screen Android `Presentation` companion deck (with single-screen Split Preview simulator and automatic Screen 2 release before emulator launch), scaling cleanly across phones, handhelds, foldables, and tablets.
- **Local Library & Smart Emulator Resolver**: Added Room database storage, recursive short-slug ROM scanning, `EmulatorInventoryScanner`, `SmartEmulatorResolver` presets/fallbacks, Emulator Manager & Picker, and `KoreWorkspaceManager` with Full Backup export/import.
- **Libretro Scraper, RomM Cloud & RetroAchievements**: Added free fuzzy No-Intro boxart/title scraping from `thumbnails.libretro.com`, self-hosted RomM browsing with clamshell-safe background downloads, RetroAchievements Hardcore/Softcore tracking, and the automated GitHub Pre-Release pipeline.
