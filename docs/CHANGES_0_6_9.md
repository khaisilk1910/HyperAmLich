# HyperLichAm v0.6.9 — Responsive home-screen widgets

## User-reported problems

- On HyperOS the large lunar date (e.g. **20**) was visually offset between the **ÂM LỊCH** label and the lunar month caption.
- Resizing the launcher widget distorted and squeezed the content because a fixed 400 × 170/245/300/390 layout was stretched independently on the X and Y axes.
- The month widget's highlighted cell could intersect the small lunar-date line at certain heights.

## Changes

1. **Optical lunar-date centering.** `WidgetArtwork` uses measured glyph ink bounds (`Paint.getTextBounds`) to calculate the baseline of the big lunar day between the bottom of its title and the top of its month caption. Applies to the main hero widget and other date-first layouts, including circular medallions.
2. **Aspect-preserving artwork.** Uses one uniform Canvas scale for X and Y, with an aspect-dependent virtual height. The `ImageView` uses `fitCenter` rather than `fitXY` to prevent a launcher from distorting the final bitmap.
3. **Responsive layout modes.** Tall/short daily widgets, weekly and monthly calendars have specialized reflowed designs: compact sizes prioritize lunar day/month and solar date. Narrow, tall calendar widgets switch to a readable vertical seven-day list rather than rendering 7 miniature columns; larger daily widgets can show more supporting information.
4. **Android 12+ exact sizes.** When `OPTION_APPWIDGET_SIZES` is provided by the launcher, send up to four `RemoteViews` designs mapped to their corresponding `SizeF` entries. Total bitmap memory is bounded. For older or noncompliant launchers, use the resize callback and the MIN/MAX dimensions from the host.
5. **Efficient drawing.** For a single widget with multiple size variants, Rust date/calendar results are reused within the render pass instead of repeating JNI calls for each size.
6. **Monthly calendar highlight.** Uses a two-line cell border sized to the full solar/lunar content; adjusts row spacing and footers in tall/six-week months.
7. **Navigation.** Monthly arrow buttons only appear where their touch targets fit, and are hidden for small layouts. The calendar itself remains tappable to open the app.
8. **Regression tests.** New resize/alignment check is wired to GitHub Actions, alongside the previous tests for 10 widget providers and the Rust/Android bridge.

## Verification and limitations

- Java sources for `WidgetArtwork` and `TodayWidgetProvider` compiled against lightweight Android API mocks with Java 17.
- Desktop JVM smoke test successfully exercised **100 draw cases** (10 styles × 10 dimensions) and four Android 12+ `RemoteViews(SizeF)` variants.
- Source geometry check and all existing Python/Node UI checks passed.
- This environment does **not** have the Android 17 SDK/NDK or a HyperOS launcher. Real Android APK compilation and on-device resize/appearance testing still require GitHub Actions and a device.
- Widget rendering is responsive at layout breakpoints, but not infinitely elastic. Extremely small launcher cells display fewer details to preserve readability.
