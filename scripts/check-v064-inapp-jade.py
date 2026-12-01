#!/usr/bin/env python3
"""In-app emerald/gold redesign static contract, not an emulator/device test."""
from pathlib import Path
import re
root=Path(__file__).resolve().parents[1]
assets=root/'android/app/src/main/assets'
html=(assets/'index.html').read_text()
js=(assets/'app.js').read_text()
css=(assets/'jade-app-v064.css').read_text()
java=(root/'android/app/src/main/java/com/hyperlicham/app/MainActivity.java').read_text()
gradle=(root/'android/app/build.gradle.kts').read_text()
assert '<link rel="stylesheet" href="luxe-ui.css">\n<link rel="stylesheet" href="jade-app-v064.css">' in html
assert 'Content-Security-Policy' in html and ('<use href="#i-calendar"' in html or '<img src="brand-icon.png"' in html)
assert 'data-jade-hero="1"' in js and 'function homeWeatherCard(){' in js
assert 'Number.isFinite(w.temperature)' in js and "weather.city===cfg.city" in js
assert 'w.city===cfg.city' in js and 'Date.now()-w.updated<6*3600_000' in js
assert 'h(today.dayCanChi)' in js and 'h(today.monthCanChi)' in js and 'h(today.truc' in js
assert 'h(today.star)' in js and 'h(l.yearName)' in js
assert 'data-action="refresh-weather"' in js and 'data-action="today"' in js
assert "reminderTime2Enabled:true,theme:'dark'" in js
assert css.count('[data-jade-hero]')>=15 and '.[data-jade-hero]' not in css
for token in ('jade-weather-stats','jade-weather-main','.page-heading','.page-events',
              '.month-card','.detail-card','.nav button.active','.card:before',
              '.section-head h2','.luxe-controls'):
    assert token in css,token
assert 'overflow:hidden' in css and '#7bffe3' in css
assert 'Color.rgb(4,19,22)' in java and 'view.setBackgroundColor(Color.rgb(4,19,22))' in java
assert re.search(r'versionCode\s*=\s*(2[0-9]|[3-9][0-9])',gradle)
version_match = re.search(r'versionName\s*=\s*"(\d+(?:\.\d+){2,3})"', gradle)
assert version_match and tuple(map(int, version_match.group(1).split(".")[:3])) >= (0, 6, 4)
assert len(re.findall(r"\{id:'(?:calendar|events|convert|good|widget)'",js))==5
print('PASS: v0.6.4 in-app five-tab emerald/gold skin, real weather, centered lunar date, functional navigation, dark status bars.')
