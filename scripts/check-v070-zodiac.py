#!/usr/bin/env python3
from pathlib import Path
import re
root=Path(__file__).resolve().parents[1]
assets=root/'android/app/src/main/assets'
app=(assets/'app.js').read_text()
java=(root/'android/app/src/main/java/com/hyperlicham/app/WidgetArtwork.java').read_text()
css=(assets/'zodiac-v070.css').read_text()
html=(root/'docs/mascot-html-preview.html').read_text()
ids=['ty','suu','dan','mao','thin','tysnake','ngo','mui','than','dau','tuat','hoi']
assert len(ids)==12 and len(set(ids))==12
assert "['Mão','Mèo','mao']" in app
assert '"Mão"' in java and '"mao"' in java
assert 'String dayStem=today.optString("dayCanChi"' in java
assert "String(info?.dayCanChi||'')" in app
assert 'mascotForDay(info)' in app
assert "mascotImg(today,'hero-corner-mascot')" in app
assert 'prefers-reduced-motion' in css
assert 'id="widgetMascot"' in html and 'id="appMascot"' in html
assert html.count('data:image/webp;base64,')==12
assert 'id="position"' not in html
assert 'ResizeObserver' in html
for id in ids:
 p=assets/'zodiac'/f'{id}.webp'
 assert p.is_file() and p.stat().st_size>1000,p
 data=p.read_bytes()
 assert data[0:4]==b'RIFF' and data[8:12]==b'WEBP',p
assert java.count('mascotBadge(')>=12
assert 'mascotBadge(' not in java.split('private void weekCard(){',1)[1].split('private void compactWeatherPill(',1)[0]
assert 'mascotBadge(' not in java.split('private void monthGrid(boolean agenda,boolean pro){',1)[1]
assert 'canvas.drawCircle(cx,cy,size*.44f,p);' not in java
assert 'mascotImg(today' in app
print('PASS: 12 zodiac images, Mão = mèo, dayCanChi mapping from Rust, native 11 widgets, HTML preview and reduced motion')
