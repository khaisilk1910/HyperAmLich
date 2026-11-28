# HyperLichAm v0.6.8 — GitHub Actions UI smoke build fix 1

## Incident

Build `46129160157` (uploaded log `run-46129160157-logs.zip`) failed in the **UI smoke test** step:

```
AssertionError [ERR_ASSERTION]: 0 !== 10
at scripts/ui-smoke.cjs:39:8
```

This was an outdated smoke-test assumption, **not evidence that all ten Android widgets disappeared**. In v0.6.8, the UI intentionally moved the widget catalog behind **Tiện ích → Widget & giao diện → Mẫu widget**. The old test searched for ten `<option>` entries on the initial **Tra cứu lịch** utility view, where the catalog is correctly absent.

## Fix

Changed only `scripts/ui-smoke.cjs`:

- Navigate through the actual `handleAction` route for the appearance group and the three widget subgroups (`samples`, `colors`, `system`).
- Assert ten widget choices in **Mẫu widget**, and verify calendar previews and opacity there.
- Assert color/opacity, city/weather and apply-to-widget controls in **Màu & thời tiết**.
- Assert theme and backup/import/settings controls in **Ứng dụng & dữ liệu**.
- Confirm hidden groups do not render their catalogs in unrelated views.
- Retain existing input sanitization, reminders, HSV picker, transparency and five-tab tests.

No APK visual, Rust, JNI or Android widget layout source was modified in this patch; it preserves the v0.6.8 user interface and features.

## Verification

- Reproduced the original `0 !== 10` failure with the unmodified v0.6.8 source.
- Fixed `node scripts/ui-smoke.cjs` — PASS (Node.js 22).
- `node --check` for the modified test and both app scripts — PASS.
- Fourteen GitHub Actions Python contract checks — PASS.
- `qa-feature-groups-v068.py` — PASS: 60 phone viewport/route checks across 320/360/393/430 pixels, no horizontal overflow or browser JavaScript errors.
- Android build entrypoint shell checks — PASS.
- From the user-provided CI log, Gradle `:app:compileDebugJavaWithJavac` completed successfully **before** the old test failed.

This environment did not run the complete Android APK assembly or on-device HyperOS 4 tests. Re-run the GitHub Actions workflow to verify Rust/ABI compilation, APK packaging and any later steps not reached in the failed run.
