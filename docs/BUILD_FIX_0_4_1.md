# Hyper Lịch Âm 0.4.1 — Java widget build fix

Source: GitHub Actions `run-46082796906-logs.zip`, `build/14_Assemble debug APK.txt`.

## Confirmed failure

```text
WidgetArtwork.java:84: error: unreported exception JSONException; must be caught or declared to be thrown
JSONObject plan=new JSONObject(NativeCalendar.scheduleJson(state.toString(),
```

The previous `catch(RuntimeException | LinkageError)` did not catch the checked
`org.json.JSONException` thrown by the JSON string constructor on Android.

## Repair

- `WidgetArtwork.loadEvents` catches `Exception | LinkageError`; widget event
  markers are omitted if JSON/native code fails, while the basic widget still draws.
- CI runs `:app:compileDebugJavaWithJavac` before Rust cross-compilation.
- Version updated to 0.4.1 (Android `versionCode` 11).

## Validation status

- Original GitHub log: 17 Rust tests pass; all 3 Rust targets cross-compile.
- This source patch is checked locally with static/UI scripts and syntax inspection;
  full Gradle/APK build still requires GitHub Actions / Android SDK.
- No changes were made to Rust calendar calculations or 10 widget templates.
