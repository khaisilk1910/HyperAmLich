# HyperLichAm v0.8.0.1 — Java forecast build fix

## Evidence
GitHub Actions run `46695198861` stopped at `:app:compileDebugJavaWithJavac` with:
`WidgetArtwork.java:1063: variable iconY is already defined in method forecastCard(float)`.

## Fix
- Keep `iconY` for the prominent current-weather icon in the forecast header.
- Rename the seven-day forecast loop position to `dayIconY`, including its two usage sites.
- Add `scripts/check-v0801-forecast-icon-variable.py` before Android Java compilation in CI.
- Bump Android version to 0.8.0.1 (`versionCode` 38) and let v0.8.0 regression accept patch versions.

This patch does not change the widget layout, dates, weather values, 11 widget registrations, 12 zodiac mascot files, or the app's settings/UI.

## Validation limits
The fix directly targets the one Java compile error in the submitted log. Run GitHub Actions with Android 17 SDK to confirm the full APK build, since the local container does not have the SDK installed.
