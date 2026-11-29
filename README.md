# Koi v2.0.0 — Nocturnal Pond Music Player

**Koi** is an Android music streaming and offline playback app built with **Kotlin**, **Jetpack Compose**, **Material 3**, and **Media3 ExoPlayer**, powered by YouTube Music InnerTube streaming, real-time 8D/16D spatial audio DSP, timed lyrics, and custom Koi Pond QR playlist sharing.

---

## What's New in v2.0.0

- **Midnight Koi & Sakura Daylight Dual-Theme System**: Switch live between **Midnight Koi** (deep obsidian-indigo), **Sakura Day** (warm ivory-stone), and **System** across 4 selectable Koi accent swatches (**Kohaku Orange**, **Vermilion**, **Ogon Gold**, **Asagi Teal**).
- **Editorial Typography & Custom 2dp Iconography**: **Playfair Display** editorial headings, **Manrope** UI/body typography with tabular numerals (`tnum`), **Noto Sans JP** accents, custom 2dp-stroke SVG icons, animated **Swimming Koi** glyphs, **Midnight Koi Splash**, and **4-Step Pond Onboarding**.
- **Vinyl Record Player & Dual Orbiting Koi**: Counter-clockwise gramophone vinyl disc with animated tonearm and two independently swimming Koi fish (`KoiVelocityModulator`), paired with a segmented **Player | Queue | Lyrics** switcher and redesigned **8D/16D Spatial Studio** & **10-Band Equalizer** sheets.
- **Polar Circular Disc Arc Playlists & Album Detail**: Interactive polar disc arc view, calm empty-pond state, and dedicated editorial album view.
- **Concentric 3-Ring Rotating Sleep Timer Dial**: Interactive rotatable Hours, Minutes, and Seconds dial with haptic tick detents, presets, and gentle final-60s fade-out.
- **Pro Queue Manager & Smart Shuffle**: Deterministic queue state machine (`PlaybackQueueManager`) preserving active playback when toggling Shuffle and restoring original order on unshuffle, with drag-and-drop reordering, multi-select batch editing, **Add to Queue** source tabs (`Suggested`, `Favorites`, `Recent`, `Offline`), and Undo.
- **Similar Vibe Radio & Studio-First Search Ranking**: `VibeRecommendationEngine` blends YouTube Music Song Radio (`RDAMVM`) and Related (`MPTR`) graphs while filtering unrequested slowed, 8D, karaoke, and cover spam and pacing artists evenly.
- **Offline & Error Recovery System**: Real-time `NetworkCoverageMonitor` offline banner, playback retry recovery banner, and a full **System States & Motion** reference screen in Settings.

---

## Project Architecture

```
Koi/
├── .github/workflows/release.yml                # Automated GitHub Release publishing on tag push
├── releases/                                    # Versioned signed APKs (Koi-v1.0.0.apk .. Koi-v2.0.0.apk)
├── app/
│   ├── build.gradle.kts                         # Android Gradle config (SDK 26..35, Compose BOM, Media3)
│   └── src/main/
│       ├── AndroidManifest.xml                  # Deep links (koi://, https://koi.music/p), media service
│       ├── java/com/koi/
│       │   ├── KoiApplication.kt                # App singleton: DB, InnerTube, PlayerEngine, UpdateManager
│       │   ├── backend/
│       │   │   ├── audio/                       # AudioDspConfig, EightDAudioProcessor (10-band EQ, 8D/16D DSP)
│       │   │   ├── db/                          # KoiDatabase (playlists, likes, history, downloads, stats)
│       │   │   ├── download/                    # DownloaderEngine, AudioConverter, DownloadModels
│       │   │   ├── innertube/                   # InnerTubeClient, InnerTubeModels, VibeRecommendationEngine
│       │   │   ├── lyrics/                      # LyricsProvider (Android Music cueRange & LRCLIB), LyricsModels
│       │   │   ├── player/                      # PlayerEngine, PlaybackQueueManager, PlaybackService, NetworkCoverageMonitor
│       │   │   ├── profile/                     # UserProfileManager (username & versioned update tour tracking)
│       │   │   ├── share/                       # PlaylistShareCodec, QrCodeHelper (full-color Koi Art QR v40)
│       │   │   └── update/                      # AppUpdateManager, VersionComparator, UpdateModels
│       │   └── ui/
│       │       ├── MainActivity.kt              # Root KoiApp orchestration, deep links, sheets & tour overlay
│       │       ├── model/Models.kt              # Track, Album, Playlist, GenreCategory, NavigationTab
│       │       ├── viewmodel/PlaybackViewModel.kt # Reactive state, queue, vibe radio, DSP & appearance prefs
│       │       ├── screens/
│       │       │   ├── HomeScreen.kt            # Nocturnal/Sakura Pond Hero, Continue Listening, shelves
│       │       │   ├── SearchScreen.kt          # Koi-variety tiles, live InnerTube search & Similar Vibe
│       │       │   ├── LibraryScreen.kt         # Library tabs, multi-select queue, QR scanner, grid/list
│       │       │   ├── PlaylistDetailScreen.kt  # Polar Circular Disc Arc view, List/Manage, Album view
│       │       │   ├── ArtistProfileScreen.kt   # Artist hero, top songs, discography & similar artists
│       │       │   ├── ProfileScreen.kt         # 7-day listening activity, top genres/tracks & storage
│       │       │   ├── DownloadManagerScreen.kt # Offline downloads manager & active progress
│       │       │   └── SettingsScreen.kt        # Themes, Accents, Audio DSP, 3-Ring Timer, Tour & Updates
│       │       ├── components/
│       │       │   ├── KoiIcons.kt              # Custom 2dp SVG icons, SwimmingKoiGlyph, KoiPatternArtwork
│       │       │   ├── KoiSplashOverlay.kt      # Nocturnal Koi splash screen
│       │       │   ├── KoiOnboardingScreen.kt   # 4-step pond welcome & permissions walkthrough
│       │       │   ├── KoiSystemComponents.kt   # Offline/Error banners, Confirmation dialogs, Pill snackbar
│       │       │   ├── KoiBottomNavBar.kt       # 4-tab nav bar (Home, Search, Library, Settings)
│       │       │   ├── NowPlayingMiniBar.kt     # Floating mini-player with swipe expand/dismiss
│       │       │   ├── NowPlayingFullScreenSheet.kt # Vinyl record, dual orbiting Koi, Player/Queue/Lyrics
│       │       │   ├── NowPlayingQueueContent.kt # Drag-reorder, multi-select & Similar Vibe queue tab
│       │       │   ├── AddToQueueSheet.kt       # Queue search + Suggested/Favorites/Recent/Offline tabs
│       │       │   ├── MinimalSleepTimerClock.kt # Concentric 3-ring rotatable dial canvas
│       │       │   ├── SleepTimerSheet.kt       # 3-ring Sleep Timer dialog & fade-out curve
│       │       │   ├── SleepTimerDialMath.kt    # Angle/duration math helpers
│       │       │   ├── EightDAudioStudioSheet.kt # 8D/16D Spatial Studio sheet
│       │       │   ├── EqualizerProfilesSheet.kt # 10-band EQ with biquad frequency response curve
│       │       │   ├── EightDProfileSelectorSheet.kt # Acoustic profile selector
│       │       │   ├── SharePlaylistQrSheet.kt  # Full-color Koi Pond Art QR generator & export
│       │       │   ├── QrScannerSheet.kt        # CameraX + MLKit QR scanner & gallery image import
│       │       │   ├── UpdateAvailableDialog.kt # Interactive multi-page What's New & in-app updater
│       │       │   ├── UpdateFeatureParser.kt   # Changelog parser & spotlight demos
│       │       │   └── GameMechanicsTutorialOverlay.kt # v2.0.0 5-step interactive spotlight tour
│       │       └── theme/
│       │           ├── Color.kt                 # Midnight Koi & Sakura Daylight palettes + 4 KoiAccents
│       │           ├── Theme.kt                 # KoiTheme, KoiSpacing, KoiMotion, reduced-motion helpers
│       │           └── Type.kt                  # Playfair Display, Manrope & Noto Sans JP typography
│       └── res/
│           ├── drawable/                        # Pond hero art, vector icons, launcher assets
│           ├── font/                            # Playfair Display, Manrope & Noto Sans JP fonts
│           └── values/                          # strings.xml & colors.xml
└── app/src/test/java/com/koi/                   # Unit tests (Queue, Vibe Engine, DSP, QR, Timer, Update, Tour)
```

---

## Design Tokens

| Token | Midnight Koi (Dark) | Sakura Day (Light) |
| :--- | :--- | :--- |
| **Surface** | `#0A1018` (`PondBlack`) | `#FAF6EE` (`WarmIvory`) |
| **Surface Container** | `#141B2E` (`DeepIndigo`) | `#E9E4DA` (`SoftStone`) |
| **Surface Raised** | `#1C2540` (`RaisedSurface`) | `#F3EFF7` (`LavenderMist`) |
| **Primary (Kohaku)** | `#FF7A3D` (`KoiOrange`) | `#C23B22` (`SakuraVermilionPrimary`) |
| **Success / Spatial** | `#3FA7A0` (`AquaticTeal`) | `#2D7D77` (`SakuraSuccessTeal`) |
| **Subtle Gold** | `#C9A45C` (`SubtleGold`) | `#C9A45C` (`SubtleGold`) |
| **On Surface** | `#F4EFE6` | `#1B1B22` |

---

## Build, Test & Release

```bash
cd ~/Projects/Koi

# Run all unit tests
./gradlew testDebugUnitTest

# Build debug or release APK
./gradlew assembleDebug
./gradlew assembleRelease
```

The signed release APK is built to `app/build/outputs/apk/release/app-release.apk` and archived at `releases/Koi-v2.0.0.apk` for automated GitHub Releases on `v*` tag pushes.
