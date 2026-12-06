# Velocity — Glowing Crystal Multi-Thread Downloader & Browser

**Velocity** is a native Android (Kotlin + Jetpack Compose) download accelerator and tabbed browser inspired by IDM / 1DM / Prism.

## Features
- **16-Thread Parallel HTTP `Range` Engine:** Splits supported files into up to 16 concurrent byte-range streams (`OkHttp` + positional `FileChannel` writes), with automatic fallback to single-stream when servers don't support `Accept-Ranges`.
- **Glowing Crystal UI:** Deep obsidian-abyss backdrop, translucent glass cards with prismatic hairline borders, live cubic-Bezier **Crystal Speed Sparkline**, and a **16-segment chunk matrix** with an expandable per-thread inspector.
- **Pause, Resume & Auto-Retry:** Chunk progress is persisted in Room so interrupted or paused downloads resume cleanly.
- **Foreground Service & Notifications:** Live speed, progress bar, and Pause All notification control.
- **Download Scheduler & Wi-Fi Only:** Schedule downloads with WorkManager presets (`+10m`, `+30m`, `+1h`, `+3h`, `2:00 AM`) and optional unmetered Wi-Fi constraint.
- **Custom Save Folder & File Categories:** Save to `Downloads/Velocity` (MediaStore) or pick any folder via SAF (`OpenDocumentTree`), with category filters (`Video`, `Audio`, `Docs`, `APKs`, `Archives`, `Images`, `Other`).
- **Full Tabbed Google Browser:**
  - Google search omnibox, normal & **Incognito** tabs, **Desktop Site** toggle, **Bookmarks**, **History**, **Ad/Popup Blocker**, and **Force Dark Web Pages**.
  - **Auto-Catch Downloads** + **Media/Video Sniffer** badge that detects `.mp4`/`.mkv`/`.mp3`/`.m3u8`/`.webm` streams on pages.
- **Share from Chrome:** Tap *Share → Velocity* in Chrome to send any URL straight into Velocity's multi-thread engine.

## Build the APK via GitHub Actions
1. Push this `Velocity` folder as a GitHub repository.
2. Open the **Actions** tab on GitHub (it runs automatically on push to `main`/`master`, or tap **Run workflow**).
3. Download the **`Velocity-Debug-APK`** artifact (`app-debug.apk`) and install it on your Android device.

## License
Licensed under the [MIT License](LICENSE).
