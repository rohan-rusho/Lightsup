# TrailVault — Offline Journey Recorder

**Your journeys. Your data. Your device.**

TrailVault is a privacy-first, offline-first native Android GPS journey recording application built with **100% Java + XML** (Material Design 3, MVVM, Room SQLite). It records, stores, visualizes, analyzes, and exports GPS journeys with **zero internet permission**, **zero accounts**, **zero cloud servers**, **zero ads**, and **zero tracking SDKs**.

---

## Download APK

[![Download TrailVault v1.0.0 APK](https://img.shields.io/badge/Download-TrailVault_v1.0.0_APK_(6.6_MB)-246B50?style=for-the-badge&logo=android&logoColor=B8D98A)](https://github.com/rohan-rusho/Lightsup/raw/main/releases/TrailVault-v1.0.0-debug.apk)

- **Direct Download:** [TrailVault-v1.0.0-debug.apk](https://github.com/rohan-rusho/Lightsup/raw/main/releases/TrailVault-v1.0.0-debug.apk) (`6.6 MB`, Android 8.0+ / API 26+)
- **SHA-256:** `dcb4ad6b84b257221558a0a037c24435f6b0fa51b0f8dc127152e3c4a06d813d`
- **Signing:** Debug-signed for direct sideload installation. To produce a signed production release, build `assembleRelease` with your own keystore (see [Build Instructions](#build-instructions)).

> **Install note:** Open the downloaded `.apk` on your Android device and allow *Install unknown apps* if prompted. Because this build has zero `INTERNET` permission, all journey data remains exclusively on your device.

---

## Key Features

- **Offline-First GPS Tracking Engine:** `IDLE → RECORDING → PAUSED → RECORDING → COMPLETED` lifecycle with configurable update intervals (default `2s`), minimum distance (`3m`), accuracy threshold (`25m`), impossible speed-spike guard, EMA elevation smoothing with hysteresis, and automatic stationary stop detection.
- **Dual Location Provider Abstraction:** Uses Google Play Services `FusedLocationProviderClient` when available, with automatic fallback to native Android `LocationManager` for de-Googled devices.
- **Persistent Foreground Service:** `LocationTrackingService` runs independently of Activity lifecycle with live distance/duration/speed notification, Pause/Resume/Stop actions, duplicate-service protection, and session restoration across restarts.
- **Immersive Live Recording & Offline Route Map:** Custom `Canvas`-based `RouteMapView` (topographic dark coordinate grid, lime-moss route polyline, direction arrows, start/finish/stop/bookmark markers, pinch-to-zoom, pan, tap-to-inspect telemetry) plus a circular `CompassView` heading dial. Zero online map tiles required.
- **Room Database Persistence:** 6 normalized entities (`JourneyEntity`, `LocationPointEntity`, `StopEntity`, `BookmarkEntity`, `JourneyNoteEntity`, `AppSettingsEntity`) with foreign keys, cascade deletes, indexes, schema export, and transaction safety. Raw and rejected fixes are preserved transparently with `rejectReason`.
- **Journey Management:** Auto-naming, rename, description, journey types (Motorcycle, Car, Bicycle, Walking, Hiking, Running, Other), search, filter by type/favorites, sort by date/distance/duration, notes, editable stops, and 7 bookmark categories.
- **Local Analytics & Charts:** All-time / 7d / 30d / 90d / Custom date filters, overview cards, daily/weekly/monthly bar chart, journey-type donut chart, speed profile, and elevation profile — all rendered offline via custom Android `Canvas` views.
- **Interoperable Exports:** GPX 1.1, KML 2.2, CSV, JSON, and PDF journey reports (`PdfDocument` with embedded route visual) using Android Storage Access Framework (SAF) and Share Sheet (`FileProvider`).
- **Validated ZIP Backup & Restore:** Full local archive with `manifest.json`, schema version, SHA-256 checksums, zip-slip protection, duplicate-ID skip guard, and transactional Room restore.
- **Premium Material 3 Design System:** Dark-first charcoal-forest (`#101713` / `#1A241E`) + lime-moss (`#B8D98A`) aesthetic with crisp light theme counterpart (`#F6F8F5` / `#246B50`) and floating pill 5-tab navigation.

---

## Tech Stack

- **Language:** Java 17 (zero Kotlin application code)
- **UI:** XML layouts, Material Components for Android (M3), ViewBinding, custom `Canvas` views
- **Architecture:** MVVM + Repository + Foreground Service + `ExecutorService`
- **Database:** Room / SQLite (`exportSchema = true`)
- **Location:** `play-services-location` + native `LocationManager` fallback
- **Exports:** Native Java XML/CSV/JSON builders, Android `PdfDocument`, `java.util.zip`
- **Build:** Gradle Kotlin DSL (`compileSdk 35`, `targetSdk 35`, `minSdk 26`)

---

## Privacy & Permissions

TrailVault explicitly removes `INTERNET` and `ACCESS_NETWORK_STATE` via `tools:node="remove"` during manifest merging.

| Permission | Purpose |
| --- | --- |
| `ACCESS_FINE_LOCATION` / `ACCESS_COARSE_LOCATION` | Read GPS satellite fixes while recording |
| `ACCESS_BACKGROUND_LOCATION` | Continue recording with screen locked or minimized |
| `FOREGROUND_SERVICE` / `FOREGROUND_SERVICE_LOCATION` | Keep `LocationTrackingService` alive visibly |
| `POST_NOTIFICATIONS` | Show live tracking notification and Pause/Stop controls |
| `WAKE_LOCK` | Maintain accurate timing during background fixes |
| `RECEIVE_BOOT_COMPLETED` | Safely preserve unfinished session state across reboot |

> Note: Local SQLite database encryption (SQLCipher/Keystore) is **not** enabled in v1.0.0. Device lock-screen encryption protects app-private storage.

---

## Build Instructions

```bash
# Run JVM & Robolectric unit tests
gradle testDebugUnitTest

# Build debug APK
gradle assembleDebug

# Build unsigned release APK
gradle assembleRelease
```

Open the repository directly in Android Studio (JDK 17+, Android SDK 35).

---

## Known Limitations & Roadmap

- Headless CI environments verify compilation, unit tests, Room persistence, export serialization, and backup/restore — **on-device GPS field tests** (30-minute motorcycle ride, airplane mode, OEM battery killers) must be run on physical hardware.
- Aggressive OEM battery savers may still throttle background recording; TrailVault provides direct access to system Battery Optimization settings rather than making false guarantees.
- Future offline map tile packs (MBTiles) can plug into the `OfflineTileProvider` interface.

---

## License

MIT License — © 2026 Md. Rohan Islam
