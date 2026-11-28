# Hyper Lich Am 0.5.2: Calendar and widget visual consistency

## Changes

1. Calendar hero: replaced the duplicated "today is lunar day N" headline with the month's Can Chi, obtained from Rust `monthCanChi`. Displays the day star from Rust `star` when present. The large lunar day and lunar month remain on the right-side date card.
2. Calendar cells: the current day uses a pale-gold translucent fill with a gold border, consistent with native and in-app widget preview. A *different* selected date keeps a gentle green outline. Saturday uses blue and Sunday uses coral even when the day is current.
3. New moon / full moon: small moon icons indicate lunar day 1 and lunar day 15 in the calendar and widget preview. Real Android widgets draw crescent and full moon as vector Canvas shapes and retain a separate red event dot. The legend uses the same icon language.
4. Native widget centring: all seven columns use `(left + (column + 0.5) * columnWidth)`. The weekday heading, solar day, lunar day, Today background, lunar marker and event marker all derive from that centre. The weekly layout follows the same rule. The change applies to month, agenda, perpetual and week widgets; all other widget styles and their settings remain intact.
5. Version is 0.5.2, code 14; widget providers, package ID, Rust calendar formulas, events, reminders, and storage formats are preserved.

## Verification

Run:

```sh
node scripts/ui-smoke.cjs
python3 scripts/check-widget-contracts.py
python3 scripts/check-widget-picker.py
python3 scripts/check-v050-features.py
python3 scripts/check-v052-calendar-widget.py
python3 scripts/verify-native-bridge.py
```

These are static / JavaScript checks, not a Gradle build and not a screenshot of the compiled APK. CI compiles Java and Rust, assembles the APK and validates its native libraries. Device QA remains required.

## Xiaomi HyperOS 4 / Android 17 test plan

- Install APK *over* existing version using the same signing key, without removing event data.
- Open the Lich tab and confirm month Can Chi is in the hero; the big lunar date on the right is unchanged. Check Saturday 28/11/2026 is blue with a golden outlined Today background, and Sunday 29/11/2026 remains coral.
- Check 09/11/2026 (lunar day 1) shows a crescent, and 23/11/2026 (lunar day 15) shows a full moon, based on Rust results. Test event markers separately.
- Add each of the 10 launcher widget variants. Check *month, agenda, perpetual, week* on both 4x3 and 4x4 sizes with light, dark and 0%-opacity backgrounds.
- Verify all weekday labels, solar numbers and lunar numbers share their respective column centres. Repeat on February and a month with 6 calendar rows.
- Navigate months/years independently in two installed widgets and verify settings are retained after reboot.
- Confirm event notifications and weather continue working; these modules were not changed in this release.

If a widget is still clipped on a particular launcher grid, include its **widget type, grid dimensions, screenshot and Android display size** for layout-specific correction.
