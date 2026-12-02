# HyperLichAm 0.8.0.2 - Week/month Can Chi and compact auspicious hours

- Tab Lich: detail mascot grows responsively and faces left; its image remains in the card's own flex column so dates stay readable.
- Six auspicious hour slots are shown as HH-HH without redundant zero minutes. Detail tools also display compact ranges.
- Week widget: replaces its former solar "Hom nay" line with the Rust-sourced day/year Can Chi; removes mascot from the top. Compact and portrait week views no longer draw a top mascot.
- Month widget: header separator sits below weekday labels; rows use the actual 4/5/6-week month height; footer shows day/month/year Can Chi from Rust instead of 3-event legend; removes top mascot.
- The month month-grid typography scales with actual week-row height for narrow/short widget sizing; a very short widget retains a condensed week strip.
- Launcher-picker thumbnails for week/month were refreshed to illustrate new footer text. Other nine widget compositions and 12 zodiac image assets remain untouched.
- Regression tests were updated to enforce the new layout, replacing obsolete fixed-six-row assumptions. CI includes targeted geometry and HTML compact-hour tests.

Verification at source level: 23 source checks, Node UI smoke, six-hour rendering, nine height variants / all 4-6-week Gregorian month shapes, 19 Android XML files, 11 widget-picker items, and shell entrypoint contracts passed.

Limitations: Android SDK, Rust Cargo and direct HyperOS 4 launcher rendering were unavailable in this environment. The ZIP is a source project, not a verified APK.
