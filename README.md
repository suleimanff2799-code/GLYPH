# GLYPH — Time, Shaped by You

Native Android live-wallpaper clock studio, built with Kotlin and Jetpack Compose. Targets Android 8.0+ (API 26+) and mid-range devices such as Samsung Galaxy A15.

## Included
- Premium obsidian/violet Compose editor with a live clock preview.
- 40 named typography treatments mapped to locally installed Android system typefaces. These are curated styles, not 40 separately bundled/licensed font files.
- 25 colour/type presets; clock size, placement, colour, date, seconds, 12/24-hour format, signature and glow controls.
- Custom image picker with persistable URI permission.
- Live wallpaper renderer with per-character wallpaper luminance sampling and a visibility-aware time ticker.
- Local preferences and a profile-save marker; no account, analytics SDK or network permission.
- GitHub Actions debug APK build.

## Build
Use JDK 17, Android Gradle Plugin 8.7.3, Gradle 8.9 and Android SDK 35:
`gradle assembleDebug`
APK: `app/build/outputs/apk/debug/app-debug.apk`.
Actions → Android build → Run workflow creates artifact `GLYPH-debug-apk`.

## Apply
Install APK → open GLYPH → optionally choose an image → customize → Apply clock → confirm the live wallpaper.

## Platform limitation
GLYPH is a live wallpaper, not a replacement for Samsung's secure lock-screen clock. Android does not allow ordinary third-party apps to replace or draw over the system lock-screen clock. No root or deceptive overlay integration is used. Depending on One UI/device support, the wallpaper appears on the home screen.

When a custom image is selected, GLYPH renders it as the live-wallpaper background. It cannot silently read another app's current wallpaper. With no image selected it uses a dark background.

## Structure
- MainActivity.kt — Compose studio, typography, presets and profiles.
- GlyphWallpaperService.kt — live wallpaper renderer and ticker.
- GlyphPrefs.kt — local settings.
- app/src/main/res/drawable-nodpi/glyph_logo.png — supplied logo in the downloadable source archive.

Crafted by **suleiman_cr7**.
