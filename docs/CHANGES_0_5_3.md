# Hyper Lich Am v0.5.3 - Lunar-first home screen widgets

## Scope

- Preserve the existing **Month Calendar** (`month`) and **Week Calendar** (`week`) drawing methods and launcher thumbnail binaries.
- Retain the existing ten widget providers and identifiers, so installed widgets can be updated in place.
- Remove the Android `TextClock` overlay for **all** widgets and do not render clock time in any of the eight redesigned layouts.
- Use the Rust `dayJson` calendar facts through `NativeCalendar` for lunar date, leap month, Can Chi, favorable-day status, direct/star and Gregorian date.
- Use cached Open-Meteo weather **only if valid for the configured city and updated within six hours**; otherwise show an explicit missing-weather value.
- Include the 12 original emerald/gold decorative WebP icons in the application assets; Android Canvas draws a compact premium badge and weather icons as vectors.

## Ten choices

| Widget ID | Focus | Layout |
|---|---|---|
| hero | Lunar-day folio | Large framed lunar date left, Gregorian date and daily Can Chi right |
| month | Month calendar | **Unchanged**, 7 columns and month/year navigation |
| agenda | Lunar events | Large lunar date top, events or daily almanac in a tall card below |
| lunar | Moon orbit | Large centred day, ring geometry, month/year and concise almanac |
| minimal | Typographic minimal | Giant left-aligned lunar date and an editorial facts column |
| weather | Weather and lunar | Oversized weather icon and temperature, distinct lunar-date plate |
| classic | Traditional wall calendar | Gold framed lunar date and separate smaller Gregorian panel |
| neon | Lunar nightscape | Glowing orbital lunar day with cyan secondary information |
| week | Week calendar | **Unchanged**, seven aligned days and lunar labels |
| month_pro | Daily almanac | Tall reference layout: large lunar day plus Can Chi, star, direct and status |

## Validation performed

- `node --check android/app/src/main/assets/app.js`
- `node scripts/ui-smoke.cjs`
- `python3 scripts/check-widget-picker.py`
- `python3 scripts/check-widget-contracts.py`
- `python3 scripts/check-v052-calendar-widget.py`
- `python3 scripts/check-v053-lunar-widgets.py`
- Java source checked with `javac` and test stubs for Android drawing/JSON APIs (not a replacement for Gradle/Android SDK).
- Original calendar-grid and week-grid Java code and original month/week launcher previews compared to v0.5.2.

The launcher may cache existing widget preview thumbnails; it can be necessary to restart the launcher/phone after the upgraded APK is installed. Do not clear launcher app data, which can reset home screen setup. Existing user events and widget settings are not migrated or deleted by these layout changes.

## Remaining device tests

1. Build the APK in GitHub Actions (Android 17 SDK and NDK r28c).
2. Install as an upgrade signed with the **same key**; otherwise back up events before reinstalling.
3. Place all ten widgets using HyperOS 4 launcher, test 3x2 / 4x3 / 4x4 sizing, transparency and text contrast on light and dark wallpapers.
4. Verify the `month` and `week` widget drawings and interactions have not regressed.
5. Compare weather conditions/temperature in the `weather` widget with the app's current city.
6. Verify that all eight redesigned widgets contain no clock time and their lunar day/month/year match the app.

[Widget layouts](widget_gallery_v053.png)
