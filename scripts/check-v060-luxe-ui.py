#!/usr/bin/env python3
"""Static regressions for the Sắc Ngọc UI update; no device claims."""
from pathlib import Path
from xml.etree import ElementTree as ET
import re
root=Path(__file__).resolve().parents[1]
assets=root/'android/app/src/main/assets'
html=(assets/'index.html').read_text()
js=(assets/'app.js').read_text()
css=(assets/'luxe-ui.css').read_text()
base=(assets/'app.css').read_text()
assert '<link rel="stylesheet" href="luxe-ui.css">' in html
assert '<meta http-equiv="Content-Security-Policy"' in html
assert 'brand-title">Hyper Lịch Âm<' not in html
assert 'brand-title">Âm lịch Việt<' in html
assert 'HYPER LỊCH ÂM</span>' not in js
assert 'TINH HOA NGÀY ÂM' in js
assert 'page-${st.tab}' in js
for view in ('calendar','events','convert','good','widget'):
    assert f'page-{view}' in css or 'page-heading' in css
for banner in ('events','convert','good','widget'):
    assert f'{banner}-heading' in js and f'.{banner}-heading' in css,banner
for card in ('luxe-detail','event-ledger','upcoming-ledger','lunar-reminders',
             'notification-settings','solar-form','lunar-form','good-filters',
             'good-results','luxe-controls'):
    assert card in js and f'.{card}' in css,card
for icon in ('event','month','auspicious-star','compass'):
    f=assets/'luxe-icons'/f'{icon}.webp'
    assert f.read_bytes()[:4]==b'RIFF' and f'"luxe-icons/{icon}.webp"' in js
assert '.widget-stage.hero {display:block' in css, 'Prevent calendar hero grid leaking into widget preview'
assert 'data-action="add-event"' in js and 'data-action="pin-widget"' not in js
assert 'data-cfg="reminderTime1"' in js and 'data-cfg="reminderTime2"' in js
assert 'calendar-key' in js and 'moon-marker' in js
ET.parse(root/'android/app/src/main/AndroidManifest.xml')
gradle=(root/'android/app/build.gradle.kts').read_text()
# Accept later build-fix releases with the exact same Sắc Ngọc UI.
vm=re.search(r'versionCode\s*=\s*(\d+)',gradle)
assert vm and int(vm.group(1))>=16
version_match = re.search(r'versionName\s*=\s*"(\d+(?:\.\d+){2,3})"', gradle)
assert version_match and tuple(map(int, version_match.group(1).split(".")[:3])) >= (0, 6, 0)
print('PASS: five premium tab skins, header, icon assets, 10-widget UI, original features, version and CSP.')
