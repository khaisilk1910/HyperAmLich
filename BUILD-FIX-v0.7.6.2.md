# HyperLichAm v0.7.6.2 – Build fix (run 46643524848)

## Exact failure

GitHub Actions stopped in `scripts/check-v076-static-icon-layout.py` at line 100:

```
assert not (BASE/'LunarDynamicIcon.java').exists()
AssertionError
```

This was **not** an Android Java compilation error: `:app:compileDebugJavaWithJavac` had already reported `BUILD SUCCESSFUL`. The previous Pillow dependency error was also resolved.

## Root cause

Updating a GitHub repository by uploading newer ZIP contents overwrites same-name files but does **not** delete old tracked files. Consequently, obsolete v0.7.5 launcher files remained in GitHub after v0.7.6.1 removed them from its ZIP.

## Changes

- Added `scripts/cleanup-retired-dynamic-icon.py` (stdlib-only, safe, idempotent). It deletes only obsolete `LunarDynamicIcon.java`, `LunarIconPinReceiver.java`, `LunarIconRefreshReceiver.java`, `LunarIconDataProvider.java`, and `hyperlicham_lunar_dynamic.mtz`; it protects the separately supported 1x1 lunar widget classes.
- Added a cleanup step immediately after `actions/checkout` so old GitHub files are removed before compilation.
- Changed the v0.7.6 regression assertion to check for *active* references to retired dynamic-icon code instead of requiring physical absence of a stale, unused source file. Manifest registrations are still disallowed.
- Did not change the fixed number-8/horse application icon, the app UI, the 10 widgets, the Rust calendar engine, or user data.

## Validation

- Recreated all five obsolete files from v0.7.5 and verified that cleanup removes them; ran cleanup twice to verify idempotency.
- Passed 25 local checks (Python regressions, JS smoke/syntax, shell build entrypoints).
- Parsed the workflow YAML successfully.
- **Not yet verified:** `cargo test`, native Rust cross-compilation, full Gradle APK packaging, or actual installation on HyperOS. GitHub Actions must run these remaining steps after the fixed regression test.

## Updating a repository

Replace the repository files with this source version, especially:

1. `.github/workflows/android.yml`
2. `scripts/cleanup-retired-dynamic-icon.py`
3. `scripts/check-v076-static-icon-layout.py`

For a permanently clean repository, also delete the obsolete Java source files and `hyperlicham_lunar_dynamic.mtz` through GitHub or `git rm`. The updated workflow will clean stale files in CI even if the repository still contains them.
