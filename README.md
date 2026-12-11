# AURA FM — Single-Folder Kotlin Android App

All source files (`MainActivity.kt`, `AndroidManifest.xml`, `index.html`, `build.gradle.kts`, `settings.gradle.kts`, `gradle.properties`, `proguard-rules.pro`) live in **one flat root folder** — no `src/`, `app/`, `assets/`, or `res/` subfolders needed.

## Integrated Endpoints (Identical to Web)
- **Cloudflare R2 Manifest:** `https://pub-116db932d3614b1c8a7766e1c594bdab.r2.dev/stations.json`
- **Backend API (Chat & Presence):** `https://aura-fm-backend1.vercel.app`
- **Public Share / Deep-Link Origin:** `https://aura-fm-pi.vercel.app/`

## Build APK with GitHub Actions
1. Upload all files from this folder to your GitHub repository root (keep `.github/workflows/build-apk.yml` in `.github/workflows/` so GitHub Actions detects it).
2. Open the **Actions** tab and run **Build AURA FM Android APK**.
3. Download **`aura-fm-debug-apk`** from **Artifacts**.
