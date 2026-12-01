#!/usr/bin/env python3
"""Validate reference-feature integration without suggesting it replaces device QA."""
from pathlib import Path
import re, json, hashlib, zipfile
root=Path(__file__).resolve().parents[1]
assets=root/'android/app/src/main/assets'
html=(assets/'index.html').read_text()
app=(assets/'app.js').read_text()
tools=(assets/'reference-features.js').read_text()
css=(assets/'jade-reference-v065.css').read_text()
rust=(root/'rust-core/src/lib.rs').read_text()
almanac=(root/'rust-core/src/almanac.rs').read_text()
gradle=(root/'android/app/build.gradle.kts').read_text()
manifest=(root/'android/app/src/main/AndroidManifest.xml').read_text()
assert '<script src="reference-features.js" defer></script>\n<script src="app.js" defer></script>' in html
assert '<link rel="stylesheet" href="jade-reference-v065.css">' in html
assert "script-src 'self'" in html and "connect-src 'none'" in html
assert "['terms','24 tiết khí'" in tools
assert "['hours','Giờ hoàng đạo'" in tools
assert "['weekly','Lịch tuần'" in tools
assert "['holidays','Lễ Tết'" in tools
assert "['countdown','Đếm ngược'" in tools
assert "['zodiac','Con giáp & tuổi'" in tools
assert "['journal','Nhật ký tâm an'" in tools
assert 'h(item.text||\'\')' in tools and 'h(r.event.title)' in tools and 'h(x.holiday)' in tools
assert 'const ReferenceFeatures' in tools and 'const noteKey' in tools
assert 'mod almanac;' in rust and 'almanac::hours_json(cd)' in rust
assert 'almanac::solar_term_json(s)' in rust and '"goodHours"' not in rust.replace('\\"goodHours\\"','')
assert '"goodHours' in rust and '"solarTerm' in rust
assert '"xungChi' in rust
m=re.search(r'const TERMS: \[&str; 24\] = \[(.*?)\];',almanac,re.S)
assert m and len(re.findall(r'"[^"]+"',m.group(1)))==24
m=re.search(r'const GOOD_HOURS: \[\[usize; 6\]; 6\] = \[(.*?)\];',almanac,re.S)
assert m
rows=[list(map(int,re.findall(r'\d+',line))) for line in m.group(1).splitlines() if '[' in line]
assert len(rows)==6 and all(len(x)==6 and len(set(x))==6 and all(0<=v<12 for v in x) for x in rows)
assert re.search(r'versionCode\s*=\s*(2[2-9]|[3-9][0-9])',gradle)
version_match = re.search(r'versionName\s*=\s*"(\d+(?:\.\d+){2,3})"', gradle)
assert version_match and tuple(map(int, version_match.group(1).split(".")[:3])) >= (0, 6, 6)
assert 'targetSdk = 37' in gradle and 'minSdk = 26' in gradle
assert 'android:allowBackup="false"' in manifest
assert len(re.findall(r'<receiver android:name="\.(?:TodayWidgetProvider|MonthWidgetProvider|AgendaWidgetProvider|LunarWidgetProvider|MinimalWidgetProvider|WeatherWidgetProvider|ClassicWidgetProvider|NeonWidgetProvider|WeekWidgetProvider|MonthProWidgetProvider)"',manifest))==10
assert 'color:#ffe' in css and 'grid-template-columns:repeat(7' in css and 'overflow:hidden' in css
# v0.6.6 deliberately improves WidgetArtwork's rendering while keeping
# the same ten Android provider classes and the Rust data contracts.
assert 'class WidgetArtwork' in (root/'android/app/src/main/java/com/hyperlicham/app/WidgetArtwork.java').read_text()
print('PASS: seven original UI utilities, Rust 24-term/six-hour data, data escaping, 10 providers, Android 17 config.')
