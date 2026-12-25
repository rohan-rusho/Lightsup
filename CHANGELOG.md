# Changelog

## [1.0.0] - 2026-12-25

### Added
- Complete offline-first Java + XML Android application (`com.rohanrusho.trailvault`).
- Material 3 dark-first charcoal-forest & lime-moss design system with light mode support and floating pill bottom navigation.
- Room database (`v1`) with 6 entities, foreign keys, cascade deletes, indexes, and exported schema.
- `TrackingEngine` state machine (`IDLE → RECORDING → PAUSED → COMPLETED`), `GeoCalculator`, `GpsPointFilter`, `ElevationSmoother`, and `StopDetector`.
- `LocationProvider` abstraction supporting Fused Location Provider with native `LocationManager` fallback.
- `LocationTrackingService` foreground service with live notification metrics, Pause/Resume/Stop actions, and session recovery.
- Custom offline `Canvas` views: `RouteMapView`, `RouteThumbnailView`, `CompassView`, `BarChartView`, `LineProfileChartView`, and `DonutChartView`.
- Home dashboard, Journey history (search/filter/sort/favorites), Journey detail & editing, Journey summary, Live recording, Statistics, Settings, Privacy, and Permission Education screens.
- GPX 1.1, KML 2.2, CSV, JSON, and PDF (`PdfDocument`) export via SAF and Share Sheet.
- Integrity-checked ZIP Backup & Restore with SHA-256 verification and transactional duplicate-safe imports.
- JVM and Robolectric unit test suite covering math, filtering, elevation smoothing, stop detection, exports, Room persistence, analytics, and backup/restore.
