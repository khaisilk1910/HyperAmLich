#!/usr/bin/env python3
"""v0.8.0 source regressions; not a substitute for device APK tests."""
from pathlib import Path
from xml.etree import ElementTree as ET
import re
r=Path(__file__).resolve().parents[1]
a=r/'android/app/src/main'
js=(a/'assets/app.js').read_text()
art=(a/'java/com/hyperlicham/app/WidgetArtwork.java').read_text()
html=(a/'assets/index.html').read_text()
assert "[['appearance','Giao diện','sparkles'],['settings','Cài đặt','settings']]" in js
assert "a==='set-unified-material'" in js
assert 'cfg.appMaterial=material;cfg.widgetTheme=material;' in js
assert "if(native)AndroidApp.applyWidgetStyles();" in js
assert 'data-cfg="widgetOpacity"' in js and 'data-cfg="widgetText"' in js
assert 'data-cfg="city"' in js and 'data-action="export"' in js
for removed in ('Đồng bộ chất liệu này','Biểu tượng ứng dụng cố định','Chất liệu trong ứng dụng',
    'Giao diện ứng dụng','data-action="sync-material"','data-action="sync-widget-material"',
    'data-action="widget-apply-all"','data-action="widget-reference-preset"'):
 assert removed not in js, removed
assert 'unified-settings-v080.css' in html
# No repeated weather details or old year text on right side of 7-day forecast.
fragment=art.split('private void forecastCard(float widthDp){',1)[1].split('final JSONArray daily=',1)[0]
for expect in ('weatherIcon(wx,iconY,iconScale)', 'fittedCenter(weatherLabel(),wx',
               'fittedCenter(temp(),wx','fittedCenter(city(),wx','fittedCenter("Ngày: "+stemOrDash(dayStem()),102f'):
 assert expect in fragment,expect
assert fragment.index('weatherIcon(wx,iconY,iconScale)') < fragment.index('fittedCenter(weatherLabel(),wx')
assert fragment.index('fittedCenter(weatherLabel(),wx') < fragment.index('fittedCenter(temp(),wx')
assert 'truncate(lunarYearText(),222f' not in fragment
assert 'const target=Math.min(132,width*.34,height*.57)' in js
assert 'size*1.16f' in art and 'canvas.scale(w/W,w/W)' in art
assert len(list((a/'assets/zodiac').glob('*.webp')))==12
xml=ET.parse(a/'AndroidManifest.xml').getroot();ns='{http://schemas.android.com/apk/res/android}'
app=xml.find('application');aliases=app.findall('activity-alias')
assert len(aliases)==1 and aliases[0].get(ns+'name')=='.Launcher_Static8_2026'
assert aliases[0].get(ns+'icon')=='@mipmap/ic_launcher'
assert len(app.findall('receiver'))>=11
assert re.search(r'versionName\s*=\s*"0\.8\.0(?:\.\d+)?"', (r/'android/app/build.gradle.kts').read_text())
print('PASS: unified instant appearance/settings, forecast weather hero, responsive mascots, 11 widgets, fixed icon')
