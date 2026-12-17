# Nierika - Modern Gallery & Vault

**Nierika** is a clean, modern, and privacy-focused gallery app for Android, built with Kotlin and Jetpack Compose. Crafted around Material Design 3 Expressive, it gives you tripartite spatial motion, adaptive support for foldables and large screens, deep visual personalization, on-device OCR, a full photo and video studio with GIF export and Pixel device frames, and a protected secret vault—all while staying 100% offline with zero ads and zero tracking.

[<img src="https://img.shields.io/badge/Download-Latest_Release-6A994E?style=for-the-badge&logo=android&logoColor=white" height="45">](https://github.com/Ixeken-Studios/nierika-app/releases/latest)

![Nierika Feature Graphic](fastlane/metadata/android/en-US/images/featureGraphic.png)


## Key Features

### Material 3 Expressive Design & Theming
- **Foldables & large screens:** Adaptive UI designed for foldables, tablets, and wide displays with responsive multi-column grids, canonical `NavigationRail` layouts, and a multi-tier adaptive editor.
- **Tripartite motion & spatial transitions:** Choose between **Expressive**, **Standard**, and **Reduced** motion styles. Photos open from and return to their exact grid position with predictive back gesture support.
- **Dynamic colors, palette styles & Pure Black OLED:** Adapt to your wallpaper with Dynamic Color or pick from 13 color seeds (including Graphite), 4 palette styles (**Tonal Spot**, **Expressive**, **Fidelity**, **Monochrome**), and **Pure Black** mode for OLED displays.
- **Custom typography:** Switch freely between 8 bundled local fonts (`Google Sans Flex`, `Outfit`, `DM Sans`, `Nunito`, `Josefin Sans`, `Anonymous Pro`, `Kode Mono`, `Lilita One`) or your system default font.
- **Customizable bars & glass effects:** Pick from 4 navigation bar styles (**Floating Pill**, **Docked Bar**, **Experimental Pill**, **Split Pill**), configure progressive frosted glass blur intensity via Haze, and customize media badge styles.

### Media Organization, Search & Custom Albums
- **Flexible grids & date grouping:** Switch between **3x3**, **4x4**, **5x5**, and **Comfy** layouts with independent chronological grouping by **Day**, **Week**, **Month**, or **Year**, an interactive date fast scroller, and continuous swipe-to-select with auto-scroll.
- **Custom albums & drag-and-drop sorting:** Organize collections with personalized covers, descriptions, and tags. Switch between list or 2/3/4-column layouts and sort by **Custom** drag-and-drop order, **Date**, **Item count**, or **Name**.
- **Smart search & filters:** Browse by **Favorites**, **Videos**, **GIFs**, **Screenshots**, **Camera**, **Uncategorized**, and **Trash**, or search across albums, tags, and media types.
- **Export & import via .ZIP:** Back up or move entire albums using standard `.zip` archives without relying on cloud services.
- **Batch management:** Multi-select items via tap or continuous drag gesture to organize, favorite, move to trash, or restore in seconds.

### Immersive Viewer, OCR & Video Player
- **M3 Expressive video player:** Redesigned controls with 3 selectable progress slider styles (**Squiggly**, **Wavy**, **Slim**), variable precision scrubbing (`1x`, `0.5x`, `0.25x`, `Fine`), playback speed options, and Picture-in-Picture (PiP).
- **On-device text recognition (OCR):** Detect, select, copy, search, and share text directly from photos offline using on-device ML Kit recognition.
- **EXIF details, date editor & privacy cleaner:** Inspect camera model, exposure settings, ISO, focal length, flash status, and GPS altitude, adjust capture date and time, or strip metadata in one tap before sharing.

### Built-in Photo & Video Studio
- **Canvas expansion & Pixel device frames:** Expand photo frames to square (`1:1`), portrait (`4:5`, `9:16`), wide (`16:9`), or custom ratios with blurred or solid fills, or wrap screenshots and photos in minimal **Pixel** and **Pixel Fold** device frames (`Portrait`/`Landscape`, `Fit`/`Fill`, `Black`/`White`) with transparent `.png` export.
- **Photo adjustments:** Tactile sliders with zero detent to fine-tune brightness, contrast, saturation, highlights, shadows, and warmth.
- **Markup & privacy blur:** Draw with custom brush sizes, write styled text, or use the pixelate tool to censor sensitive information.
- **Crop & rotate:** Custom Compose cropper with freeform and preset ratios, 90° rotation, and horizontal or vertical flipping.
- **Video editing & GIF export:** Trim playback, adjust volume levels, mute audio, adjust speed, save any video frame as a photo, or export clips as animated `.GIF` (`10`/`15 FPS`, `360p`/`480p`), powered by AndroidX Media3.

### Secret Vault & Camouflage
- **Protected vault:** An isolated space locked with your PIN or biometric fingerprint/face unlock to keep private photos and videos away from gallery scans.
- **Stealth disguise:** Change the launcher icon and name at any time to disguise Nierika as **Nepo Calculator**, **Drafto Notes**, **Camera**, **Library**, **Photos**, or standard **Gallery**.
- **ZIP backup:** Export your secret vault into a standard `.zip` archive whenever you need to save a local backup.

### 100% Offline & Absolute Privacy
- **No ads, no trackers:** Zero telemetry, zero analytics libraries, and zero cloud uploads. Your memories stay strictly on your phone.
- **Transparent updates:** An optional update checker that only contacts GitHub Releases when you choose to check for updates.

## Screenshots

<p align="center">
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/01_Library_Grid.png" width="190" alt="Library Grid" />
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/02_Library_Comfy.png" width="190" alt="Library Comfy" />
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/03_Library_Light.png" width="190" alt="Library Light" />
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/04_Library_Options.png" width="190" alt="Library Options" />
</p>
<p align="center">
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/05_Collections.png" width="190" alt="Collections" />
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/06_Album_Detail.png" width="190" alt="Album Detail" />
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/07_Create_Album.png" width="190" alt="Create Album" />
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/08_Album_Photo_Picker.png" width="190" alt="Album Photo Picker" />
</p>
<p align="center">
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/09_Photo_Viewer.png" width="190" alt="Photo Viewer" />
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/10_Video_Player.png" width="190" alt="Video Player" />
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/11_Editor_Canvas_Frame.png" width="190" alt="Editor Canvas and Pixel Frame" />
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/12_Search.png" width="190" alt="Search" />
</p>
<p align="center">
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/13_Hidden_Vault.png" width="190" alt="Hidden Vault" />
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/14_Settings_Theme.png" width="190" alt="Theme and Typography Settings" />
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/15_Settings_Interface.png" width="190" alt="Interface and Effects Settings" />
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/16_Settings_Gallery.png" width="190" alt="Gallery and Viewer Settings" />
</p>
<p align="center">
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/17_Settings_Privacy.png" width="190" alt="Privacy and Security Settings" />
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/18_Video_Player_Landscape.png" width="550" alt="Video Player Landscape" />
</p>

## Tech Stack

| Layer | Technology |
|---|---|
| Language | Kotlin 2.4 |
| UI & Design | Jetpack Compose (BOM 2026.11.01), Material Design 3 Expressive, Haze 2.1 |
| Architecture | Multi-Module Gradle, Clean Architecture, MVI (Model-View-Intent) |
| Dependency Injection | Dagger Hilt 2.60 |
| Media & Playback | AndroidX Media3 1.11 (ExoPlayer, Transformer, Effects), Coil 3 (Images, GIFs, Videos) |
| Database & Persistence | Room 2.8, DataStore Preferences, Paging 3 |
| Image & Text Processing | AndroidX ExifInterface, Custom Compose Cropper, On-device ML Kit Text Recognition |
| Security & Biometrics | AndroidX Biometric |
| Build & Tooling | Kotlin DSL, Version Catalogs (`libs.versions.toml`), KSP, R8 Full Mode optimization |

<p align="center">
  <img src="https://ziadoua.github.io/m3-Markdown-Badges/badges/Android/android2.svg">&nbsp;&nbsp;
  <img src="https://ziadoua.github.io/m3-Markdown-Badges/badges/Kotlin/kotlin2.svg">&nbsp;&nbsp;
  <img src="https://img.shields.io/badge/Jetpack%20Compose-4285F4?style=for-the-badge&logo=jetpackcompose&logoColor=white">&nbsp;&nbsp;
  <img src="https://img.shields.io/badge/Material%20Design%203-7C4DFF?style=for-the-badge&logo=materialdesign&logoColor=white">
</p>

## Requirements

To build and run Nierika locally, ensure you have:
- **Android Studio** compatible with AGP 9.5.
- **JDK 21** (configured via Gradle JVM toolchain).
- **Android SDK Platform 37** (Minimum SDK 34) installed via Android Studio SDK Manager.

## Getting Started

### 1. Clone the repository
```bash
git clone https://github.com/Ixeken-Studios/nierika-app.git
cd nierika-app
```

### 2. Build the application

- **Debug Build (Recommended for testing):**
  - *Linux/macOS:* `./gradlew assembleDebug`
  - *Windows:* `.\gradlew.bat assembleDebug`

- **Release Build (Requires local signing configuration in `keystore.properties`):**
  - *Linux/macOS:* `./gradlew assembleRelease --no-configuration-cache`
  - *Windows:* `.\gradlew.bat assembleRelease --no-configuration-cache`

The compiled APKs will be located in: `app/build/outputs/apk/`

## Acknowledgements

- **[Material Design 3](https://m3.material.io/)** - For the modern, expressive design foundation and tonal palette system.
- **[Coil](https://coil-kt.github.io/coil/)** - For lightweight, asynchronous image, GIF, and video thumbnail loading.
- **[AndroidX Media3](https://developer.android.com/media/media3)** - For media playback, Picture-in-Picture support, and video transformer editing engines.
- **[Haze](https://github.com/chrisbanes/haze)** - For progressive frosted glass blur effects in Jetpack Compose.
- **[ML Kit Text Recognition](https://developers.google.com/ml-kit/vision/text-recognition)** - For fast on-device offline OCR text detection.

## License
<p align="center">
  <a href="LICENSE">
    <img src="https://img.shields.io/badge/License-GPLv3-blue.svg?style=for-the-badge" alt="License: GPL v3">
  </a>
</p>

This project is licensed under the GNU General Public License v3.0 - see the [LICENSE](LICENSE) file for details.
