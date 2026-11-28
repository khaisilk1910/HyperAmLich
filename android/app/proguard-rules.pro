# Native Java class/method names are consumed by the hand-written JNI bridge.
-keep class com.hyperlicham.app.NativeCalendar { *; }
# WebView JavascriptInterface methods are called from locally served UI.
-keepclassmembers class * {
    @android.webkit.JavascriptInterface <methods>;
}
