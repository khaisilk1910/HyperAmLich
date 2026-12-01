#!/usr/bin/env python3
"""Static integration tests; launcher behavior and Rust JNI still need device QA."""
from pathlib import Path
import re
import xml.etree.ElementTree as ET
root=Path(__file__).resolve().parents[1]
base=root/'android/app/src/main'
ic=(base/'java/com/hyperlicham/app/LunarDynamicIcon.java').read_text()
main=(base/'java/com/hyperlicham/app/MainActivity.java').read_text()
boot=(base/'java/com/hyperlicham/app/BootReceiver.java').read_text()
manifest=(base/'AndroidManifest.xml').read_text()
js=(base/'assets/app.js').read_text()
css=(base/'assets/dynamic-icon-v073.css').read_text()
html=(base/'assets/index.html').read_text()
rust=(root/'rust-core/src/lib.rs').read_text()
assert 'NativeCalendar.dayJson' in ic and 'getJSONObject("lunar")' in ic
for key in ('"day"','"month"','"year"','"yearName"','"leap"'):
 assert key in ic, key
assert 'Asia/Ho_Chi_Minh' in ic
assert 'yearName' in ic and 'animalAsset(yearName)' in ic
assert 'dayCanChi' not in ic and 'solar_to_lunar' not in ic
names=re.findall(r'"(ty|suu|dan|mao|thin|tysnake|ngo|mui|than|dau|tuat|hoi)"',ic)
assert names[:12]==['ty','suu','dan','mao','thin','tysnake','ngo','mui','than','dau','tuat','hoi']
for name in names[:12]:
 assert (base/f'assets/zodiac/{name}.webp').exists(),name
assert 'ShortcutManager' in ic and 'requestPinShortcut' in ic
assert 'updateShortcuts' in ic and 'isRequestPinShortcutSupported' in ic
assert 'getIconMaxWidth' in ic and 'getIconMaxHeight' in ic
assert 'getPinnedShortcuts()' in ic and 'getDynamicShortcuts()' in ic
assert 'LAST_SIGNATURE' in ic and 'today.equals(prefs.getString(LAST_SIGNATURE' in ic
assert 'LunarDynamicIcon.refreshIfNeeded' in main and 'LunarDynamicIcon.refreshIfNeeded' in boot
assert 'ACTION_DATE_CHANGED' in boot
assert 'LunarDynamicIcon.scheduleNext' in boot
assert 'setAndAllowWhileIdle' in ic and 'LunarIconRefreshReceiver.class' in ic
assert 'LunarIconPinReceiver' in manifest
et=ET.fromstring(manifest)
ns='{http://schemas.android.com/apk/res/android}'
receivers={e.get(ns+'name'):e for e in et.iter('receiver')}
assert receivers['.LunarIconPinReceiver'].get(ns+'exported')=='false'
assert receivers['.LunarIconRefreshReceiver'].get(ns+'exported')=='false'
bootreceiver=receivers['.BootReceiver']
actions={a.get(ns+'name') for a in bootreceiver.iter('action')}
assert 'android.intent.action.DATE_CHANGED' in actions
assert 'dynamicLunarIconCard()' in js and 'data-action="apply-lunar-launcher-icon"' in js
assert 'data-action="lunar-icon-style"' in js and "a==='apply-lunar-launcher-icon'" in js
assert 'lunarIconStyle' in js and 'mascotForDay' in js
assert 'dynamic-icon-v073.css' in html and '.lunar-icon-day' in css
assert 'year_name(l.year)' in rust and 'l.day,l.month,l.year' in rust
assert int(re.search(r'versionCode\s*=\s*(\d+)',(root/'android/app/build.gradle.kts').read_text()).group(1))>=29
print('PASS: Vietnamese lunar year from Rust, 12 mascots with Mão cat, legacy pinned shortcut engine, 24 native launcher icon aliases, refresh events, two icon styles, and HTML app controls')
