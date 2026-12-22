# Changelog

All notable updates to **KoreDS** are summarized here. The latest section is automatically included in GitHub Pre-Release notes alongside commit highlights since the previous build.

## [Unreleased]

### Latest Updates (2026-12-22)
- **Automatic Updates Repository Link**: Pre-filled the app's update checker with the official KoreDS GitHub Releases repository (`KVN-92/KoreDS`) so update checks work right away without typing the link in Settings (and clearing the box restores it automatically).
- **Revamped Controller Shortcuts**: Reset all shortcuts to a snappy tap-and-hold layout — Tap Y to search, Hold Y to favorite retro games or pin/unpin Android apps, Tap X for each page's main action, Hold X to swap screens, Tap Start to open the Quick Settings drawer, Hold Start for game actions, Select for the game randomizer, and L2/R2 to jump A–Z, flip pages, or filter emulators.
- **Right-Side Quick Settings Drawer & Notification Light**: Added a slide-over right-side drawer (opened with Start or a right-edge pull handle in touch mode) for live brightness, media volume, mute, screen swap, second-screen sleep, Bluetooth, Wi-Fi, Now Playing controls, and dismissible notifications. New notifications flash a quick up-down-up light along the right screen edge and keep the top-right corner softly pulsing until you check or clear them.
- **Cleaner Borderless Settings & Live Second-Screen Guide**: Removed the heavy outer boxes from Settings in favor of a clean single divider line, added a smooth center-glide animation when hovering categories with a controller, and turned the Settings second screen into a live plain-English guide that explains whichever option you highlight (switching to the Controller Tester only when you start testing).
- **Condensed Top-Left Pages Bar**: Streamlined the top navigation bar into a borderless top-left cluster where inactive pages appear as clean outlined icons and the active page expands with its title and a soft color glow.
- **Decluttered Second-Screen Companion**: Removed duplicate shortcut strips and redundant buttons across every second-screen view so each page focuses cleanly on live artwork, console/game info, progress bars, and controller hints.

### Highlights & Features
- **GitHub Pre-Release Pipeline**: Automated GitHub Actions workflow builds and publishes testable Pre-Release APKs on every push to `main` with a summarized changelog.
- **In-App GitHub Update Checker**: Auto-checks GitHub Releases on startup (supporting public & private repos plus a Pre-Release channel toggle), displays the summarized changelog in-app, and opens the APK download directly.
- **AYN Thor Dual-Screen Foundation**: Top 6.0" adaptive console/game poster grid paired with a bottom 3.92" Android `Presentation` companion deck (with single-screen Split Preview simulator and automatic second-screen release before emulator launch).
- **Local Library & Free Libretro Scraper**: Recursive short-slug ROM indexing, curated native Android games, emulator/RetroArch core presets, and fuzzy No-Intro boxart/title scraping from `thumbnails.libretro.com`.
- **RomM Cloud & RetroAchievements**: Self-hosted RomM platform browsing and lid-safe background ROM downloads plus live RetroAchievements Hardcore/Softcore progress tracking.
