# KoreDS — Dual-Screen & Multi-Device Gaming Frontend

**KoreDS** is a controller-first Android gaming frontend built around the **AYN Thor** dual-screen clamshell handheld (6.0" 120Hz top AMOLED + 3.92" 60Hz bottom AMOLED) that scales seamlessly across **landscape Android handhelds** (Odin, Retroid), **portrait & landscape smartphones**, **unfolded foldables**, and **tablets**. It unifies your local retro/modern ROM library, curated native Android games, self-hosted **RomM** cloud downloads, free **Libretro** artwork scraping, and live **RetroAchievements** tracking into a pitch-black OLED console deck.

---

## What KoreDS Does

| Deck / Tab | Purpose |
| :--- | :--- |
| **Top Screen (6.0" 120Hz)** | Clean, full-bleed 3–5 column Console & Game poster grid with hybrid controller + touch navigation (two-tap preview-then-launch in dual mode) and subtle haptic ticks. Automatically restores all offloaded search, sort, and utility controls in Single-Screen mode. |
| **Bottom Screen (3.92" 60Hz)** | Strictly **touch-only**, zero-redundancy context-aware Companion Deck that adapts smoothly per tab: **Local Library** (playtime pulse, Continue Playing, blurred boxart backdrop, RA checklist, touch Search/Mic, Sort, Scan/Scrape, and thumb-zone launch pills), **Cloud Library (RomM)** (live download queue, platform sync coverage, full synopsis, genres, year, regions, screenshots, and Download action), **RetroAchievements** (Profile Hero, OLED Mastery Ring, Hardcore/Softcore breakdown, filter chips, and trophy checklist), and **Settings** (live battery/thermal/Hz telemetry, `/ROMs` storage meter, and opt-in **Start Pad Test** gamepad verifier), plus **Now Playing media controls**, **brightness slider**, **Bluetooth status**, and **All Apps**. |
| **Default Home Launcher** | Register KoreDS as your default Android Home app so pressing **Home** always returns to your exact current view and reliably reclaims the AYN Thor secondary display, with a one-tap **Switch Launcher** escape hatch in Settings. |
| **Local Library** | Recursive short-slug ROM scanner (`/ROMs/<slug>/*`), strict per-console extension filtering, built-in emulator & RetroArch core presets, **Usage Access playtime tracking**, **Voice Game Search**, custom console cover overrides, and curated native Android games. |
| **Cloud Library (RomM)** | Sign into your self-hosted **RomM** server over public HTTPS or local LAN / Tailscale HTTP (via Username/Password OAuth or `rmm_` Client API Token). Browse matching console grids with **DOWNLOADED** status badges and stream ROMs via a clamshell-resilient `dataSync` foreground service with live notifications directly into `/ROMs/<slug>/`. |
| **RetroAchievements** | Connect your RA Username + Web API Key to view your profile card, Gold **Hardcore** vs. **Softcore** points, recent unlocks, per-game completion bars, and live lower-screen achievement previews as you highlight local titles. |
| **Adaptive Multi-Device Shell** | Automatically switches between a bottom **Navigation Bar** on portrait phones, a left **Navigation Rail** on landscape handhelds/foldables/tablets, and an automatic **side-by-side Detail & Achievements Pane** on wide single-screen displays, plus persisted **Compact / Cozy / Spacious** grid density. |
| **Settings & Permissions Hub** | Dedicated live **Home Launcher & Permissions Hub** (one-tap Android permissions with live Granted badges, Auto Gaming DND, Battery Exemption, and Dual-Screen Persistent Overlay), **Display Mode** (`Auto` / `Single Screen` / `Dual Screen`, hiding all dual-screen settings & overlay options in Single-Screen mode), Settings-only **Swap Primary & Secondary Screens**, **App Refresh Rate** (`30 Hz` / `60 Hz` default / `120 Hz`), **Grid Density**, **Nintendo vs. Xbox** ABXY prompts, Libretro scraper controls, RomM/RA logins, and **direct in-app GitHub Pre-Release APK updates**. |

---

## Supported Short-Slug Console Folders

Drop your ROMs inside your configured root directory (default `/storage/emulated/0/ROMs/`):

`nds` • `3ds` • `gba` • `gbc` • `gb` • `snes` • `nes` • `n64` • `gc` • `wii` • `switch` • `psx` • `ps2` • `psp` • `dc` • `md` • `saturn` • `arcade` • plus curated native `android` titles.

---

## Downloading Pre-Release Builds for Testing

Every push to `main` (and every manual run in the **Actions** tab) automatically builds an APK and publishes it under **Releases** marked as a **Pre-Release** with a summarized changelog of what changed in that update.

1. Open the **Releases** page in this repository and expand the latest **Pre-Release**.
2. Sideload the attached `KoreDS-*.apk` onto your **AYN Thor**, handheld, phone, foldable, or tablet.
3. Inside KoreDS, open **Settings → App Updates (GitHub Releases)**, enter this repository (`owner/repo`), and keep **Include Pre-Releases** enabled. KoreDS checks GitHub automatically on startup and lets you **download and install new Pre-Release APKs directly inside the app** with a live progress bar and changelog summary.

> **Private Repository?** Paste a read-only GitHub Personal Access Token (`Contents: Read`) in **Settings → App Updates** to check releases and stream private Pre-Release APKs directly in-app.

---

## Seamless In-Place APK Updates on GitHub Actions

Android requires every update APK to share the **exact same signing key** as the installed version:

- **Private GitHub Repositories (Automatic)**: GitHub Actions automatically creates and reuses an internal draft signing vault (`_koreds-signing-vault`) on your first build—zero setup required.
- **Public GitHub Repositories (1 Secret, No `keytool` Needed)**: Open your GitHub repository's **Settings → Secrets and variables → Actions → New repository secret** and add **one** secret:

| Secret Name | Value |
| :--- | :--- |
| `KORE_SIGNING_SECRET` | Any secret passphrase you choose (derives a permanent RSA-2048 release certificate on every build). |

*(Advanced: You can also supply a custom `.jks` keystore with alias `upload` via `KEYSTORE_BASE64`, `STORE_PASSWORD`, and `KEY_PASSWORD`.)*

---

## Roadmap

- **v0.1 Foundation** *(Current)*: Dual-screen Presentation engine + Split Simulator, Local Library scanner & emulator presets, Libretro fuzzy boxart/title scraper, RomM cloud browser & background downloader, RetroAchievements hub & companion preview, and GitHub Pre-Release updater.
- **Phase 2 (Planned)**: PC & Console Streaming console deck (Moonlight, PXPlay, Steam Link) and MD5 ROM hashing for exact RetroAchievements verification.
