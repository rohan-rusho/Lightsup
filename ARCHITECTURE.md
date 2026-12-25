# Architecture

TrailVault uses a clean, dependency-light **MVVM + Repository + Foreground Service** architecture written entirely in Java.

## Layers

1. **Presentation (`ui/`):** Single `MainActivity` hosting 5 top-level fragments (`Home`, `Journeys`, `Record`, `Statistics`, `Settings`) with a floating pill bottom navigation bar, plus focused activities for `JourneyDetailActivity`, `JourneySummaryActivity`, `PrivacyActivity`, and `PermissionEducationActivity`.
2. **Custom Offline Visuals (`ui/view/` & `ui/map/`):** Zero-network `Canvas` views (`RouteMapView`, `RouteThumbnailView`, `CompassView`, `BarChartView`, `LineProfileChartView`, `DonutChartView`) plus the `OfflineTileProvider` extension interface for future MBTiles packs.
3. **Domain / Tracking Engine (`tracking/`):**
   - `LocationProvider` abstraction with `FusedLocationProviderImpl` and `LegacyLocationManagerImpl` selected dynamically by `LocationProviderFactory`.
   - Pure Java `GeoCalculator`, `GpsPointFilter`, `ElevationSmoother`, and `StopDetector`.
   - `TrackingEngine` authoritative state machine managing `IDLE → RECORDING → PAUSED → COMPLETED`, live telemetry snapshots, and prompt Room persistence independent of Activity lifecycle.
   - `LocationTrackingService` foreground service with live notification controls, duplicate-start guard, and process-death recovery.
4. **Data (`data/`):** `TrailVaultDatabase` (Room SQLite, 6 entities, schema export enabled), `PreferencesManager` mirror for fast service startup, and `JourneyRepository`, `SettingsRepository`, and `StatisticsRepository`.
5. **Interoperability (`export/` & `backup/`):** Native GPX 1.1, KML 2.2, CSV, JSON, and `PdfDocument` report generators, plus integrity-checked ZIP backup/restore.

## Strict Offline Guarantee

`AndroidManifest.xml` removes `INTERNET` and `ACCESS_NETWORK_STATE` with `tools:node="remove"` so even transitive library manifests cannot re-introduce network access.
