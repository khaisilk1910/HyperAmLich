package com.hyperlicham.app;

import android.content.Context;
/** v0.7.6: the app launcher icon is permanently number 8 plus a horse.
 * Keep this class as a no-op migration entry point for old APK components. */
public final class LauncherAppIcon {
    private LauncherAppIcon() {}
    public static void refreshIfNeeded(Context context) { /* never change the icon for lunar dates */ }
    public static String apply(Context context,String style) {
        return "Biểu tượng ứng dụng số 8 và linh vật ngựa đã được cố định.";
    }
    public static String status(Context context) {
        return "{\"applied\":true,\"static\":true}";
    }
}
