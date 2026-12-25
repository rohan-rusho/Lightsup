# Privacy Policy

**TrailVault collects zero data.**

- No user accounts or sign-in.
- No Firebase, Supabase, or remote backends.
- No advertising, telemetry, crash reporting, or tracking SDKs.
- No automatic cloud uploads or background sync.
- `INTERNET` and `ACCESS_NETWORK_STATE` permissions are explicitly removed from the merged Android manifest.

All journeys, GPS coordinates, stops, bookmarks, notes, and settings remain solely on your device inside app-private SQLite storage. Files leave your device only when **you** explicitly export or share them via Android's Storage Access Framework or Share Sheet.

## Storage Encryption Disclosure

TrailVault v1.0.0 does **not** use custom SQLCipher/Keystore database encryption. Standard Android app-sandboxing and device lock-screen encryption protect your local database.
