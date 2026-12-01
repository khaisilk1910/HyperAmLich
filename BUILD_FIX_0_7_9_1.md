# HyperLichAm v0.7.9.1 — GitHub Actions build correction

## Exact failure in run-46672085874

`python3 scripts/check-v050-features.py` fails its assertion that `WidgetPinReceiver` must not be present in `AndroidManifest.xml` or the Java source. The v0.7.9 ZIP does not include the retired Java file, but uploading a ZIP **over** a GitHub repository does **not delete** old tracked files. Old `WidgetPinReceiver.java` may remain in the repository from v0.7.8 and earlier.

## Fix

1. Extended the existing pre-Gradle `scripts/cleanup-legacy-icon-components.py` to remove the retired `WidgetPinReceiver.java` and any old self-closing receiver declaration in `AndroidManifest.xml`.
2. Added `scripts/test-legacy-widget-pin-cleanup.py`, which reproduces both stale files in a temporary repository, tests repeated clean-up, and protects the 12 zodiac mascots.
3. Updated `.github/workflows/android.yml`: the clean-up and regression test run **before** the Java compile; `check-v050-features.py` is also run immediately to fail early if any retired component remains.
4. Increased `versionCode` from 34 to 35 and `versionName` to `0.7.9.1` for the next APK build.

The 11 registered widgets, 12 zodiac mascots, v0.7.6.2 week widget, 7-day weather widget, app UI, Liquid Glass and Rust code are unchanged.

## Local verification

- Reintroduced the exact `WidgetPinReceiver.java` from v0.7.8 and its manifest entry into v0.7.9; pre-build cleanup removed both. The same clean-up can run again without errors.
- `check-v050-features.py` and `check-v079-forecast-cleanup.py` passed.
- 19 of 19 source check scripts passed; Node.js UI smoke test and JS syntax checks passed.
- Shell/Android build-entrypoint mock test passed (NOT a real Android SDK/Rust build).

## Updating GitHub

**Preferred:** upload the entire v0.7.9.1 tree in a Git commit that removes old tracked files; in particular delete `android/app/src/main/java/com/hyperlicham/app/WidgetPinReceiver.java` using `git rm` if present. Ensure `.github/workflows/android.yml` and `scripts/cleanup-legacy-icon-components.py` are updated. If only files are copied over, the new GitHub Actions cleanup still removes old Java/manifest receiver before compile.

**Limit:** GitHub Actions runs after the failed step, including Cargo tests and APK assembly, have not been verified for this version. Re-run the workflow for final validation.
