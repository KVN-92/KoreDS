<div align="center">

![KoreDS — Obsidian Glass Dual-Screen Console OS](assets/koreds-hero.svg)

<br/>

[![Latest Pre-Release](https://img.shields.io/github/v/release/KVN-92/KoreDS?include_prereleases&style=for-the-badge&color=00E5FF&labelColor=0A0D14&label=Pre-Release)](https://github.com/KVN-92/KoreDS/releases)
[![Android 7.0+](https://img.shields.io/badge/Android-7.0%2B%20(API%2024%2B)-10B981?style=for-the-badge&logo=android&logoColor=white&labelColor=0A0D14)](https://github.com/KVN-92/KoreDS/releases)
[![Kotlin & Jetpack Compose](https://img.shields.io/badge/Kotlin-Jetpack%20Compose-818CF8?style=for-the-badge&logo=kotlin&logoColor=white&labelColor=0A0D14)](#developer--ci-signing-notes)
[![Dual-Screen Ready](https://img.shields.io/badge/Form%20Factor-Dual--Screen%20%26%20Handheld-C084FC?style=for-the-badge&labelColor=0A0D14)](#dual-screen-deck)

**KoreDS** is a controller-first, Obsidian Glass Android gaming frontend crafted for the **AYN Thor** dual-screen clamshell handheld—and built to scale gracefully across landscape handhelds (Odin, Retroid), phones, foldables, and tablets. It brings together your local ROM collection, native Android apps, self-hosted **RomM** cloud library, free **Libretro** artwork scraping, **RetroAchievements** tracking, and a full-screen **In-Game Companion** with a **LiveSplit-compatible speedrun splitter** into one unified console OS.

[**Overview**](#what-makes-koreds-different) · [**Features**](#seven-color-themed-spaces) · [**Dual-Screen Deck**](#dual-screen-deck) · [**Screenshots**](#screenshots) · [**Controls**](#controller-shortcuts) · [**Quick Start**](#quick-start) · [**Changelog**](CHANGELOG.md)

</div>

---

## Dual-Screen Deck

![KoreDS Dual-Screen Architecture — Top Screen, Quick Settings Blade, and Bottom Companion Deck](assets/dual-screen-deck.svg)

KoreDS treats both displays as one purposeful console rather than mirroring duplicate controls:

- **Top Screen (Primary Display — Controller-First)**: Clean, pitch-black OLED glass grids with a 3-zone top bar—far-left quick actions (`Search` / `Add Widget` on Home, or the active console/platform name when browsing games), centered `[L2] Pages [R2]` switcher with a glowing active underline, and always-pinned bare status (`Wi-Fi`, `Bluetooth`, `Clock`, and a custom percentage-fill battery icon). Controller shortcut prompts appear automatically in Controller mode and vanish in Touch mode.
- **Bottom Screen (Touch-Only Companion Deck)**: Contextual second-screen deck that adapts to every tab—artwork, synopses, trophy checklists, download queues, live Settings explanations, and a **Pin Hub** Home lock—without duplicating primary-screen clutter.
- **Automatic Native Dual-Screen Handoff**: Single-screen games automatically open KoreDS's customizable **In-Game Companion** on Screen 2, while native dual-screen emulators (**DS**, **3DS**, and **Wii U**) automatically reclaim the bottom screen when launched.
- **Adaptive Single-Screen Mode**: On phones, single-screen handhelds, foldables, and tablets, companion widgets and detail panes fold seamlessly into the main layout with zero dead settings.

---

## Seven Color-Themed Spaces

Each top-level page shifts both Primary and Companion accents so you always know where you are (with a **Per-Page Colored Themes** toggle under **Settings → General** to lock to one global accent if you prefer):

| Space | Theme Accent | What It Does |
| :--- | :--- | :--- |
| **Home** | ![#00E5FF](https://img.shields.io/badge/-Electric%20Cyan-00E5FF?style=flat-square) | Customizable **11-widget Bento Hub** (Clock, Open-Meteo Weather, Calendar & Reminders, Recently Played, Favorite Games, Favorite Apps, Device Vitals, RetroAchievements, Quick Actions & Randomizer, Pinned Collections, Quick Notes & Daily Checklist), 5 one-tap presets, Edit Mode, and 5-second **Undo**. |
| **Library** | ![#818CF8](https://img.shields.io/badge/-Royal%20Indigo-818CF8?style=flat-square) | Recursive ROM scanner, exact-fit **5×2** game poster grids, **Smart Emulator Resolver** with automatic fallbacks, Emulator Manager & Picker, free **Libretro** fuzzy boxart scraping, **Usage Access** playtime tracking, **Sort**, and **Multi-Select** batch actions. |
| **Apps** | ![#10B981](https://img.shields.io/badge/-Vivid%20Emerald-10B981?style=flat-square) | Clean **6×3 vertical grid** of installed Android apps with real icons, `All / Pinned / Hidden` filter tabs, `#` & `A–Z` alphabetical dividers, and a far-right jump rail you can glide through with the D-pad or touch. |
| **Cloud** | ![#F45BA5](https://img.shields.io/badge/-Electric%20Magenta-F45BA5?style=flat-square) | Connect your self-hosted **RomM** server (HTTPS or LAN / Tailscale HTTP via OAuth or `rmm_` API token), browse matching platform & 5×2 ROM grids with `DOWNLOADED` badges, and stream ROMs over a clamshell-safe foreground service. |
| **Trophies** | ![#FFB800](https://img.shields.io/badge/-Hardcore%20Gold-FFB800?style=flat-square) | Live **RetroAchievements** profile hero, Hardcore vs. Softcore mastery ring, recent unlocks, game completion progress, and instant lower-screen trophy checklists as you browse local games. |
| **Downloads** | ![#FF7849](https://img.shields.io/badge/-Coral-FF7849?style=flat-square) | Dedicated active download queue, progress tracking, and completed transfer history paired with live companion controls (can be hidden anytime in Settings → General). |
| **Settings** | ![#C084FC](https://img.shields.io/badge/-Soft%20Lavender-C084FC?style=flat-square) | Unified borderless Obsidian Glass Settings with full controller navigation, **L1/R1** sub-tabs, live plain-English explanations on the second screen, **Permissions Hub**, **Full Backup**, **Game Companion Studio**, and **In-App GitHub Updates**. |

---

## What Makes KoreDS Different

- **Full-Screen Per-Game In-Game Companion**: Add and reorder up to 4 zero-chrome pages per game (plus the fixed Home overview) and loop through them with two-finger swipes and a 2-second drop-down page pill—featuring **Trophies**, **Notes & Checklists** (markdown exportable), **Quick Apps** (with a floating return pill), **Walkthrough Search** (Google, GameFAQs, StrategyWiki, YouTube, DuckDuckGo), **System Vitals** sparklines, and **Playstyle Presets** (Speedrunner, Trophy Hunter, RPG, Minimal OLED).
- **LiveSplit-Compatible Speedrun Splitter**: Full centisecond timer with `.lss`, `.json`, and `.csv` import/export, personal bests, gold best segments, live pace deltas, **Skip / Undo**, a one-tap **Casual Simple Mode** with a lower-half touchscreen split pad, and customizable controller, stick-direction, combo, or USB/Bluetooth keyboard bindings.
- **Flush Right-Edge Quick Settings Blade**: Press **START** (or swipe from the right edge) to slide open a translucent Obsidian Glass panel with a luminous left-edge rim, bare Bluetooth & percentage-fill Battery header, live vitals strip, inset sliders, 6 quick toggles (Wi-Fi, Bluetooth, Companion, Gaming DND, Swap Screens, Sleep 2nd Screen), Now Playing controls, and dismissible notifications with a right-edge pulse light.
- **Real SoC Hardware Vitals**: Accurate SoC thermal readings (with `HardwarePropertiesManager` and battery fallbacks) alongside **CPU peak GHz**, **GPU MHz**, **RAM GB**, and **Power W** across Home Device Vitals, Game Companion Vitals, and the Quick Settings Blade.
- **Zero Raw Folder Paths**: Built exclusively around Android's system **Folder Picker** (and `.so` core file picker), showing clean volume/folder badges instead of clunky typed directory paths.
- **Default Home Launcher**: Register KoreDS as your Android Home app so pressing **Home** always brings you back to your exact tab and reclaims Screen 2 reliably—with a one-tap **Switch Launcher** escape hatch in Settings.

---

## Screenshots

> Real AYN Thor dual-screen captures will drop straight into `assets/screenshots/` below.

| Home Hub (Bento + Top Bar) | Library & Companion Deck |
| :---: | :---: |
| *Coming soon — add `assets/screenshots/home-hub.png`* | *Coming soon — add `assets/screenshots/library-companion.png`* |
| **Per-Game In-Game Companion** | **Quick Settings Blade** |
| *Coming soon — add `assets/screenshots/ingame-companion.png`* | *Coming soon — add `assets/screenshots/quick-settings-blade.png`* |

---

## Controller Shortcuts

KoreDS supports **Nintendo**, **AYN**, and **Xbox** face-button styles under **Settings → Display & Input**:
- Selecting **Nintendo** or **AYN** **automatically swaps physical A/B signals** so your printed **A** always confirms and **B** always cancels.
- Selecting **Xbox** uses standard South **A** confirm / East **B** cancel (manual override stays available anytime).

| Input | Action |
| :--- | :--- |
| **L2 / R2** *(LT / RT)* | Switch top-level pages globally (digital & Hall-effect analog trigger support) |
| **L1 / R1** *(LB / RB)* | Sub-tabs, filter pills, Emulator Manager/Picker filters, A–Z jump & fast scroll |
| **A / B** | Confirm / Back (auto-swapped for Nintendo & AYN styles) |
| **Tap Y** / **Hold Y (400ms)** | Expandable Search / Favorite retro game or pin Android app |
| **Tap X** / **Hold X** | Context action (Collections / Scan / Sort / Hide / Sync / Clear / Reset) / Swap screens |
| **Tap START** / **Hold START** | Open Quick Settings Blade / Game Quick Actions & Page Tools |
| **SELECT** | Launch Game Randomizer |
| **D-Pad / Analog Stick** | 3-stage smooth repeat scroll (220ms ramp to turbo) + far-right entry into Android Apps `# A–Z` rail |

---

## Quick Start

1. **Install the Latest Pre-Release**: Download `KoreDS-*.apk` from the [**Releases**](https://github.com/KVN-92/KoreDS/releases) page and install it on your **AYN Thor**, Android handheld, phone, foldable, or tablet (Android 7.0+ / API 24+).
2. **Pick Your Folders**: Launch KoreDS and select your ROMs, Workspace, Media, or Emulator Core folders using Android's built-in **Folder Picker**—no raw paths required. KoreDS works with short-slug system folders and ES-DE naming aliases out of the box.
3. **Stay Up to Date In-App**: Updates are pre-wired to **`KVN-92/KoreDS`**. Open **Settings → Updates** and tap **Scan for Updates**—the **Download** button fills live with progress and morphs directly into **Install**, followed by a full-screen **What's New** splash on your next launch.

### Supported Systems (19 Platforms)

| Family | Folder Slugs |
| :--- | :--- |
| **Nintendo (11)** | `nds` · `3ds` *(alias `n3ds`)* · `gba` · `gbc` · `gb` · `snes` · `nes` · `n64` · `gc` · `wii` · `switch` |
| **Sony (3)** | `psx` · `ps2` · `psp` |
| **Sega (3)** | `dc` *(alias `dreamcast`)* · `md` *(alias `megadrive`)* · `saturn` |
| **Arcade & Native (2)** | `arcade` *(FBNeo)* · `android` *(native Android games)* |

### Optional Integrations

- **RomM Cloud**: Enter your server URL plus username/password or an `rmm_` API token in **Cloud** (or Settings) to browse and download games over HTTPS, LAN, or Tailscale.
- **RetroAchievements**: Enter your RA username and Web API key to unlock live profile stats, mastery rings, and per-game trophy checklists.
- **Open-Meteo Weather**: Search any city or grant optional location access inside the Home Weather widget—no API key needed.

---

## Recent Updates & Changelog

Every update has a full plain-English summary and grouped **Added / Improved / Fixed** notes in [**CHANGELOG.md**](CHANGELOG.md) and on the [**GitHub Releases**](https://github.com/KVN-92/KoreDS/releases) page.

- **Upcoming (`[Unreleased]`)**: Per-page colored themes, redesigned 3-zone top bar with bare percentage-fill battery, flush right-edge Quick Settings Blade, accurate SoC/CPU/GPU/RAM/Power vitals, L2/R2 global page switch, AYN/Nintendo auto A/B swap, vertical 6×3 Android Apps A–Z grid, SAF-only folder pickers, and controller stability fixes.
- **`v1.0-pre.13`**: Unified Obsidian Glass OS design system across every screen and companion deck.
- **`v1.0-pre.12`**: 11-widget Bento Home Hub, live Weather/Calendar/Notes, Unified App Picker, Library Sort & Multi-Select.
- **`v1.0-pre.11`**: LiveSplit-compatible speedrun splitter, custom shortcuts, deep companion tweaks, morphing updates, and What's New splash.

---

<details>
<summary><strong>Developer & CI Signing Notes</strong></summary>

### Automated Pre-Release Pipeline & In-Place Updates
Every push to `main` (and manual run under **Actions**) builds an APK and publishes a GitHub **Pre-Release** whose notes are automatically pulled from the matching section (or `[Unreleased]`) in [CHANGELOG.md](CHANGELOG.md).

To let Android install every update **in-place** without uninstalling, all builds must share the same signing certificate:

- **Public Repositories (Recommended — Zero `keytool` Needed)**: Add **one** repository secret under **Settings → Secrets and variables → Actions**:
  | Secret Name | Value |
  | :--- | :--- |
  | `KORE_SIGNING_SECRET` | Any passphrase you choose — `.github/scripts/derive_signing_keystore.py` deterministically derives a permanent RSA-2048 release certificate on every run. |
- **Private Repositories (Automatic)**: GitHub Actions creates and reuses an internal draft signing vault (`_koreds-signing-vault`) automatically.
- **Custom Keystore (Advanced)**: Supply `KEYSTORE_BASE64`, `STORE_PASSWORD`, and `KEY_PASSWORD` (alias `upload`).
- **Private Repo In-App Updates**: Paste a read-only GitHub Personal Access Token (`Contents: Read`) in **Settings → App Updates** to stream private Pre-Release APKs in-app.

### Tech Stack & Local Verification
- **Language / UI**: Kotlin, Jetpack Compose, Material 3, custom Obsidian Glass design tokens
- **Architecture**: Single-activity dual-screen `Presentation` shell, Room persistence, Coroutines/StateFlow, Storage Access Framework (SAF)
- **SDK Targets**: `minSdk 24` (Android 7.0) · `targetSdk 37` · `compileSdk 37`
- **Local Checks**: `./gradlew compileDebugKotlin` and targeted `./gradlew testDebugUnitTest --tests ...` Robolectric/unit test suites.

</details>
