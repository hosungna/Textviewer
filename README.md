# Textviewer (Android)

A native Kotlin + Jetpack Compose plain-text (.txt) book reader for Android — a faithful port of Hosung's C# WPF **BookReader** desktop app.

## Build configuration
- Android Gradle Plugin 8.7.3, Kotlin 2.0.21, Compose BOM 2024.12.01
- compileSdk 36, targetSdk 36, minSdk 24
- applicationId / namespace: `com.hosungna.textviewer`
- versionCode 1, versionName "1.0.0"
- Google Mobile Ads (`play-services-ads:23.6.0`)

## Features
- **Open .txt files** through the Android Storage Access Framework (persistable read permission), plus an app-private cached copy so every book always reopens.
- **Encoding auto-detection & manual override** (`BookParser.kt`): UTF-8 (with/without BOM), UTF-16 LE/BE, Korean CP949/EUC-KR, Japanese Shift-JIS, Chinese GBK; manual menu: Auto, UTF-8, UTF-16LE, UTF-16BE, CP949/EUC-KR, Shift-JIS, GBK.
- **Chapter heading detection** for Latin (`Chapter`, `Part`, `Book`, `Prologue`, …) and Asian titles (`제1장`, `제2화`, `프롤로그`, `第1章`, `序章`, `プロローグ`, …), skipping table-of-contents runs.
- **Hard-wrap detection and line joining** (Auto / On / Off).
- **Real pagination** (`Pagination.kt`) matching the desktop layout: chapter pages, indented justified paragraphs, heading gaps, 0.6-line paragraph gaps; recomputed for viewport, font, size, spacing.
- **Reader UI** (`MainActivity.kt`): toggleable top bar (Open, Contents, title, Search, Bookmark, Aa), page spread with cover/gutter/gutter shading, running title, page number, bookmark ribbon; bottom bar (Prev, page slider, `Page X of Y (Z%)`, Next) above a pinned AdMob banner with `navigationBarsPadding()`.
- **Page turning**: tap left/right edges or swipe; center tap toggles the bars; optional slide+fade animation; optional two-page spread in landscape/tablet (`usableWidth >= 760dp`).
- **Search**: case-insensitive whole-book search, `3 / 42` counter, prev/next jump, yellow/amber highlights.
- **Contents / Bookmarks / Recent** bottom sheet with 3 tabs.
- **Settings (Aa)** bottom sheet: 4 page colors (Paper, Sepia, Green, Night), text size (10–40 sp), line spacing (1.1–2.5), font (Serif/Sans/Monospace), two-page toggle, page-turn animation toggle, Join broken lines cycle, Encoding menu, **Language (System / English / 한국어)**.
- **Localization**: English (`res/values/strings.xml`) and Korean (`res/values-ko/strings.xml`); the in-app Language setting rebuilds labels instantly via `UiStrings` with no activity restart.
- **State**: `SharedPreferences` + JSON (`org.json`), including per-book position, progress, codePage, joinMode, lastRead, bookmarks.

## AdMob (placeholders)
Configured with Google's official test IDs until the Textviewer AdMob app is created:
- App ID (`app/src/main/AndroidManifest.xml`): `ca-app-pub-3940256099942544~3347511713`
- Banner unit (`MainActivity.kt`, `BannerAdView`): `ca-app-pub-3940256099942544/6300978111`

Both are marked with `// TODO: replace with Textviewer AdMob ID`. Never click your own live ads; keep test ads during development.

## Build
GitHub Actions (`.github/workflows/build.yml`) runs `gradle assembleDebug` and `gradle bundleRelease` with JDK 17 and Gradle 8.10.2, uploading `Textviewer-debug-apk` and `Textviewer-release-aab` artifacts.

Release signing uses an optional `keystore.properties` (see `keystore.properties.example`); without it the release bundle is unsigned. The project contains no Gradle wrapper files; use Gradle 8.10.2 (or Android Studio).

## Privacy policy & Play Store listing
- `privacy_policy.html` — English + Korean policy for local-only `.txt` reading and Google AdMob ads (matches the Data Safety form). Host at a public HTTPS URL and enter it in Play Console.
- `play_store_listing.md` — en-US and ko-KR store listing text.

## Artwork
- `../downloads/textviewer-icon-512.png` — 512×512 Play Store icon (leather `#9A3B2E` cover + cream `#FBF8F1` open book)
- `../downloads/textviewer-feature-1024x500.png` — 1024×500 feature graphic
- `app/src/main/res/mipmap-*` — launcher icons (`ic_launcher`, `ic_launcher_round`, `ic_launcher_foreground`) + adaptive icon XML; background color `#FF57483B`
