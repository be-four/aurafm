# AURA FM — Android Kotlin App

Complete Kotlin Android app for **AURA — Artist Radio** with identical UI/UX, Web Audio DSP & 10-band equalizer, Cloudflare R2 station manifest sync, Vercel backend global chat & live listener presence, deep linking, background audio service, and native Android share cards.

## Integrated Endpoints (Identical to Web)
- **Cloudflare R2 Manifest:** `https://pub-116db932d3614b1c8a7766e1c594bdab.r2.dev/stations.json`
- **Backend API (Chat & Presence):** `https://aura-fm-backend1.vercel.app`
- **Public Share / Deep-Link Origin:** `https://aura-fm-pi.vercel.app/`

## Build APK Automatically with GitHub Actions
1. Create a new GitHub repository and push all files from this folder to the `main` branch.
2. Open the **Actions** tab in your GitHub repository.
3. Select **Build AURA FM Android APK** (or click **Run workflow**).
4. Once completed, download **`aura-fm-debug-apk`** from the **Artifacts** section and install `app-debug.apk` on your Android device.

## Build Locally in Android Studio
1. Open this folder in **Android Studio** (Jellyfish or newer, JDK 17).
2. Let Gradle sync.
3. Click **Build > Build Bundle(s) / APK(s) > Build APK(s)**.
