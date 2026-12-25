# Database Schema (Room v1)

SQLite database name: `trailvault.db` · Schema version: `1` · Exported JSON: `app/schemas/`

## Relationships

```text
journeys (1) ──< (N) location_points  [ON DELETE CASCADE]
journeys (1) ──< (N) stops            [ON DELETE CASCADE]
journeys (1) ──< (N) bookmarks        [ON DELETE CASCADE]
journeys (1) ──< (N) journey_notes    [ON DELETE CASCADE]
app_settings (singleton row id = 1)
```

## Tables

- **`journeys`** — UUID primary key, metadata (`name`, `description`, `type`, `status`, `isFavorite`), timestamps/durations (`totalDurationMs`, `movingDurationMs`, `pausedDurationMs`, `stopDurationMs`), speed/distance/elevation aggregates, start/end coordinates, bounding box, point counts. Indexed on `startTimeMs`, `type`, `status`, `isFavorite`, `totalDistanceM`.
- **`location_points`** — Auto-increment PK, `journeyId` FK, `sequence`, lat/lng, raw & smoothed altitude, horizontal/vertical accuracy, speed, bearing, timestamp, elapsed time, `isAccepted`, `rejectReason`, `provider`, `isRawStationary`. Composite indexes `(journeyId, timestampMs)` and `(journeyId, isAccepted)`.
- **`stops`** — UUID PK, `journeyId` FK, `name`, `note`, coordinates, `arrivalTimeMs`, `departureTimeMs`, `durationMs`, `isAutoDetected`.
- **`bookmarks`** — UUID PK, `journeyId` FK, `title`, `category` (Rest/Fuel/Food/Hotel/Scenic/Photo/Custom), `note`, coordinates, optional altitude, timestamp.
- **`journey_notes`** — UUID PK, `journeyId` FK, `title`, `content`, timestamps.
- **`app_settings`** — Singleton row storing theme, units, tracking mode, GPS thresholds, auto-stop parameters, notification preference, and display name.

## Migrations

Future schema changes must be registered in `TrailVaultDatabase.MIGRATIONS`. Destructive fallback migrations are intentionally disabled to preserve user journeys.
