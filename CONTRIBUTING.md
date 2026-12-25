# Contributing

1. Fork the repository and create a feature branch.
2. Keep application code in **Java** and UI layouts in **XML** (no Jetpack Compose or Kotlin app classes).
3. Never introduce `INTERNET`, analytics, ads, or cloud dependencies.
4. Preserve raw GPS data transparency — never fabricate coordinates or silently discard fixes.
5. Run `gradle testDebugUnitTest assembleDebug` before opening a Pull Request.
