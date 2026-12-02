#!/usr/bin/env python3
"""v0.6.6 source contracts, separate from Android 17/HyperOS device QA."""
from pathlib import Path
import re
ROOT=Path(__file__).resolve().parents[1]
A=ROOT/'android/app/src/main'
java=(A/'java/com/hyperlicham/app/WidgetArtwork.java').read_text()
activity=(A/'java/com/hyperlicham/app/MainActivity.java').read_text()
js=(A/'assets/app.js').read_text()
html=(A/'assets/index.html').read_text()
css=(A/'assets/jade-wallpaper-v066.css').read_text()
gradle=(ROOT/'android/app/build.gradle.kts').read_text()
assert '<link rel="stylesheet" href="jade-wallpaper-v066.css">' in html
assert ':root[data-theme=dark]' in css and ':root[data-theme=light]' in css
assert '--back-mid:#073e38' in css and '--back-mid:#e4f5e9' in css
assert '#app-shell' in css and 'linear-gradient(161deg' in css
assert '.topbar:before' in css and '.jade-home-title' in css
assert "a==='set-unified-material'" in js
assert "a==='widget-reference-preset'" not in js
for item in ("cfg.widgetColor", "cfg.widgetOpacity", "cfg.widgetTransparent", "cfg.widgetText='auto'"):
    assert item in js,item
assert 'AndroidApp.applyWidgetStyles()' in js
assert 'style="--wp-top:' not in js  # previously blocked by CSP
assert 'widgetOpacity' in js and 'widgetTransparent' in js
assert 'widgetText' in js
assert 'widgetTheme' in js
assert 'let lastAppliedNativeTheme' in js
assert 'AndroidApp.setAppTheme(theme===' in js
assert '@JavascriptInterface public void setAppTheme(boolean light)' in activity
assert 'WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS' in activity
assert 'WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS' in activity
assert 'runOnUiThread(' in activity
assert 'if(backgroundOpacity<=0)return;' in java
assert 'Math.round(198f*backgroundOpacity/100f)' in java
assert 'Math.round(189f*backgroundOpacity/100f)' in java
assert 'Math.round(176f*backgroundOpacity/100f)' in java
assert 'Math.round(239f*backgroundOpacity/100f)' in java
assert 'canvas.clipPath(clip);' in java
assert 'private void drawCardFrame()' in java and 'withAlpha(Color.WHITE' in java
assert 'p.setStrokeWidth(8f)' not in java  # v0.7.2 removes permanently glowing cyan outline
assert 'private void goldOutline(' in java and 'private void premiumLunarNumber(' in java
assert 'Paint.FontMetrics fm=p.getFontMetrics()' in java
assert 'final float rowH=Math.max(1f,(gridEnd-gridStart)/weeks);' in java and 'final float footerDivider=H-32f;' in java
assert 'STYLES = {"hero","month","agenda","lunar","minimal"' in java
assert len(re.findall(r'<receiver android:name="\.',(A/'AndroidManifest.xml').read_text()))>=10
assert re.search(r'versionCode\s*=\s*(2[2-9]|[3-9][0-9])',gradle)
version_match = re.search(r'versionName\s*=\s*"(\d+(?:\.\d+){2,3})"', gradle)
assert version_match and tuple(map(int, version_match.group(1).split(".")[:3])) >= (0, 6, 6)
assert 'targetSdk = 37' in gradle and 'minSdk = 26' in gradle
print('PASS: dark/light themes, Android bars, preview CSSOM, 10 rounded widgets without fixed cyan rim, 6-row month and transparent options.')
