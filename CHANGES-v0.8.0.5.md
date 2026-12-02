# HyperLichAm v0.8.0.5 — Weather hero & mascot resize

- Widget `hero`: pictogram on the upper-left, large temperature on the upper-right. Beneath them, condition and city share a neat horizontal caption line (matching the supplied Paint layout).
- Weather block uses actual allocated height; icon size and caption positions vary with launcher resize, with a compact two-column fallback for small cells.
- Lunar mascot grows within the ink-measured free region, anchored at the lower-right edge of the lunar frame. The five almanac facts receive a dedicated non-overlapping text column.
- Refreshed `widget_preview_hero.png` to depict the new layout.
- Kept all eleven widgets, twelve Vietnamese mascots, Liquid Glass, Rust/JNI and settings.
- Regression tests updated and extended; full Xiaomi launcher QA still requires an installed APK.
