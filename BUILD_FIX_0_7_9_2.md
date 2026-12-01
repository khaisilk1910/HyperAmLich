# HyperLichAm v0.7.9.2: CI version-check fix and original icon restoration

## GitHub Actions build failure `run-46676370921`

The earliest failing step was `Sắc Ngọc UI regression`:

```
File "scripts/check-v060-luxe-ui.py", line 39
assert re.search(r'versionName\s*=\s*"(?:0\.6\.\d+|0\.7\.\d+)"', gradle)
AssertionError
```

The regression script only recognized **three-component** versions (e.g. `0.7.9`), while the application had `versionName = "0.7.9.1"`.

Fixed `check-v060-luxe-ui.py` and three other outdated checks (`check-v064-inapp-jade.py`, `check-v065-reference-migration.py`, `check-v066-theme-widgets.py`). They now parse three- and four-component versions and check the minimum version without rejecting the fourth component. Version is now `0.7.9.2` / code `36`.

Java compilation **passed in the supplied GitHub Actions log**, but the complete Rust/Gradle APK build has **not** been verified in this environment.

## User-approved icon

- `docs/launcher_icon_reference_8_horse.png` stores the **exact provided 1536x1536 image**.
- Replaced all five Android launcher density resources and both standard/round variants from that image, rather than redrawing an approximate logo.
- Recreated Android adaptive foreground using a centered safe region so the double gold frame, `LỊCH ÂM`, `8`, horse, and `LỊCH VIỆT` are not clipped by the launcher mask.
- Updated `brand-icon.png` used inside the application, the static high-resolution drawable, and the documentation icon.
- Set adaptive background to a shade of the image's own blue-teal backdrop.
- `scripts/create-static-app-icon-v076.py` now always regenerates from the approved original; manually rerunning it requires Pillow, but CI and the Android build do not run it or require Pillow.
- `scripts/check-v0792-launcher-artwork.py` verifies exact approved source bytes, mipmap artwork hashes, resource consistency, adaptive XML, 11 widgets, and all 12 zodiac mascots with only Python's standard library. This test is included in the workflow.

## Upgrade / launcher cache

On Xiaomi HyperOS, launchers sometimes cache app icons. If the installed icon still appears old after upgrading, first restart the phone and then remove/re-add **only the home-screen shortcut**. Do not clear launcher data: that can erase the user's layout. System Themes/icon packs may also override the APK-provided icon.

## Unchanged

11 native widget types, all 12 Vietnamese zodiac mascots (Mão = mèo), Liquid Glass, 5 tabs, Rust calendar, weather, and adaptive resize remain unchanged.
