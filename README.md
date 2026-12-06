# ⚡ Velocity — Glowing Crystal Downloader & Browser

[![Download APK](https://img.shields.io/badge/Download-Velocity%20v1.0.0%20APK-00F0FF?style=for-the-badge&logo=android&logoColor=050811)](https://github.com/notrizvizzz/Velocity/releases/download/Velocity-v1.0.0.apk/Velocity-v1.0.0.apk)
[![Website](https://img.shields.io/badge/Website-Velocity%20Page-38BDF8?style=for-the-badge)](https://notrizvizzz.github.io/Velocity/)
[![Latest Release](https://img.shields.io/github/v/release/notrizvizzz/Velocity?style=for-the-badge&color=8B5CF6)](https://github.com/notrizvizzz/Velocity/releases/latest)
[![License: MIT](https://img.shields.io/badge/License-MIT-10B981?style=for-the-badge)](LICENSE)

**Velocity** is an open-source native Android (Kotlin + Jetpack Compose) multi-thread download accelerator and tabbed Google browser inspired by IDM / 1DM / Prism, styled with a smooth **Glowing Crystal** UI.

---

## 📲 Download & Install
1. Tap **[Download Velocity-v1.0.0.apk](https://github.com/notrizvizzz/Velocity/releases/download/Velocity-v1.0.0.apk/Velocity-v1.0.0.apk)** (or browse [Releases](https://github.com/notrizvizzz/Velocity/releases/latest)).
2. Open the downloaded `.apk` on your Android device (Android 8.0 / API 26+) and allow **Install unknown apps** if prompted.

---

## ✨ Features
- **16-Thread Parallel HTTP `Range` Engine:** Splits supported files into up to 16 concurrent byte-range connections (`OkHttp` + positional `FileChannel` writes), with automatic fallback to single-stream when servers don't support `Accept-Ranges`.
- **Glowing Crystal UI:** Deep obsidian-abyss canvas with ambient aurora orbs, faceted translucent glass cards, prismatic borders, a live cubic-Bezier **Crystal Speed Sparkline**, and a **16-segment chunk matrix** with an expandable per-thread inspector.
- **Pause, Resume & Auto-Retry:** Chunk progress is persisted in Room so paused or interrupted downloads resume from exact byte offsets.
- **Foreground Service & Notifications:** Live speed, ETA, progress bar, and a **Pause All** action in the notification shade.
- **Download Scheduler & Wi-Fi Only:** Schedule downloads via WorkManager presets (`+10m`, `+30m`, `+1h`, `+3h`, `2:00 AM`) with optional unmetered Wi-Fi constraints.
- **Custom Save Folder & File Categories:** Save to `Downloads/Velocity` (`MediaStore.Downloads`) or pick any folder via SAF (`OpenDocumentTree`), with filters for `Video`, `Audio`, `Docs`, `APKs`, `Archives`, `Images`, and `Other`.
- **Full Tabbed Google Browser:**
  - Google search omnibox, normal & **Incognito** tabs, **Desktop Site** toggle, **Bookmarks**, **History**, **Ad/Popup Blocker**, and **Force Dark Web Pages** (Android 13+).
  - **Auto-Catch Downloads** + pulsing **Media Sniffer** badge that detects `.mp4`, `.mkv`, `.webm`, `.mp3`, `.m4a`, `.m3u8`, and `.mpd` streams on pages.
- **Share from Chrome:** Tap *Share → Velocity* in Chrome to send any download link straight into Velocity's multi-thread engine.

---

## 🛠️ Build from Source (GitHub Actions / Android Studio)
- **GitHub Actions:** Every push to `main` builds a debug APK via [`.github/workflows/build-apk.yml`](.github/workflows/build-apk.yml) and uploads `Velocity-Debug-APK`.
- **Android Studio:** Clone the repo (`git clone https://github.com/notrizvizzz/Velocity.git`), open in Android Studio, and run on Android 8.0+ (minSdk 26, targetSdk 35).

## 📄 License
Licensed under the [MIT License](LICENSE).
