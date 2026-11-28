# Hyper Lich Am v0.5.1 - Ten widget entries in the Android launcher

## The original defect

The old version displayed ten styles in the in-app dropdown but declared only one `.TodayWidgetProvider` component in `AndroidManifest.xml`. A launcher can list only the AppWidgetProvider components that Android advertises. Xiaomi/HyperOS therefore displayed one 4x3 card, regardless of the in-app selection.

## Resolution

- Preserve `.TodayWidgetProvider` and its existing provider XML so previously placed widgets can continue using their saved style.
- Register **nine new named AppWidgetProvider components**, giving a total of **ten independent launcher-visible components**.
- Supply separate `res/xml/widget_info*.xml` metadata files, localized labels and descriptions, cell sizes and `previewImage` assets for every component.
- Route `requestPinAppWidget()` to the provider matching the currently selected style. The launcher still controls whether a pin request is accepted.
- Resolve a widget instance's provider using `AppWidgetManager.getAppWidgetInfo(id).provider` and use the provider's style for newly placed widgets.
- Refresh **every installed provider**, not just the old one, after weather/data/theme changes. Keep month navigation per widget ID, and direct navigation broadcasts to the correct receiver class.
- Applying settings to all installed widgets now updates color, text and transparency **without changing a widget's design**.
- Add `scripts/check-widget-picker.py` to continuous integration to reject builds that accidentally drop a widget entry or preview resource.

## Ten selectable widgets

| Style ID | Launcher label suffix | Suggested grid size |
| --- | --- | --- |
| hero | Dong ho | 4x3 |
| month | Lich thang | 4x4 |
| agenda | Su kien | 4x4 |
| lunar | Am lich | 3x2 |
| minimal | Toi gian | 3x3 |
| weather | Thoi tiet | 4x3 |
| classic | Co dien | 4x3 |
| neon | Da quang | 4x3 |
| week | Lich tuan | 4x3 |
| month_pro | Van nien | 4x4 |

The actual Android labels are in Vietnamese. The preview images are static illustrations; the installed widgets display live calendar data from the Rust engine and cached city weather.

## Device verification on Xiaomi HyperOS 4 / Android 17

1. Back up events before replacing debug APKs if the signing certificate has changed. Do not delete data or clear Xiaomi Launcher storage just to refresh the widget picker.
2. Install the freshly built v0.5.1 APK over v0.5.0 using the same signing key. Check application launches.
3. Long press an empty area on the home screen, open **Widgets**, find **Hyper Lich Am** and expand its group. Verify ten individually named designs (the launcher may group them under one application heading).
4. Add one month widget and one weather widget. Confirm **different** visuals on screen. Add all remaining variants if space allows.
5. Check month/year arrows in month and month_pro; compare solar/lunar data with the main Calendar tab. Test color and transparency changes, then choose **Apply colors** and confirm installed designs stay independent.
6. In the app, select e.g. **Lich tuan** and tap **Add widget**. Where `requestPinAppWidget()` is supported, accept the system prompt and check the chosen style. If unsupported, add this specific type manually in Xiaomi's widget picker.
7. Rotate/resize a widget, reboot and verify persistence; wait for network-enabled weather refresh. Check device battery restrictions if weather is delayed.
8. If after installing the new APK Xiaomi still shows old items, close the chooser and reboot the phone to refresh Launcher widget discovery. Do **not** clear Launcher app data, which can reset the home-screen layout.

## Build verification performed here

- Parsed all ten widget metadata files and Android Manifest receivers.
- Checked preview asset PNG headers/dimensions and resource references.
- Compiled the ten class declarations and `WidgetCatalog` using a Java 17 Android API stub harness; verified provider-to-style and all-provider enumeration.
- Ran the project's static widget checks, Android/Rust bridge checks and JavaScript UI smoke tests.

**Not yet verified:** a complete Android SDK/NDK Gradle APK build in the local environment, or runtime enumeration by Xiaomi Launcher on a physical HyperOS 4 phone. GitHub Actions and the device test above are still required.
