#!/usr/bin/env python3
"""v0.7.6 regression: fixed number-8/horse icon, 5 tabs and responsive 10 widgets."""
from pathlib import Path
from PIL import Image
import hashlib
import xml.etree.ElementTree as ET
ROOT=Path(__file__).resolve().parents[1]
MAIN=ROOT/'android/app/src/main'
ASSETS=MAIN/'assets'
BASE=MAIN/'java/com/hyperlicham/app'
ICON=MAIN/'res/drawable-nodpi/launcher_static_8_horse.png'
assert ICON.is_file()
im=Image.open(ICON);assert im.size==(432,432) and im.mode=='RGBA'
assert im.getpixel((0,0))[3]==0
assert im.getpixel((216,216))[3]>240
# All previous launcher activity-alias component names continue to resolve and
# show the same permanent icon even if the user had selected a style before.
hash0=hashlib.sha256(ICON.read_bytes()).hexdigest()
animals=['ty','suu','dan','mao','thin','tysnake','ngo','mui','than','dau','tuat','hoi']
for theme in ('jade','ivory'):
 for animal in animals:
  p=MAIN/f'res/drawable-nodpi/launcher_{theme}_{animal}.png'
  assert p.is_file() and hashlib.sha256(p.read_bytes()).hexdigest()==hash0, p
for density in ('mdpi','hdpi','xhdpi','xxhdpi','xxxhdpi'):
 for kind in ('ic_launcher.png','ic_launcher_round.png','ic_launcher_foreground.png'):
  assert (MAIN/f'res/mipmap-{density}'/kind).is_file()
xml=ET.parse(MAIN/'AndroidManifest.xml').getroot()
ns='{http://schemas.android.com/apk/res/android}'
aliases=[a for a in xml.iter('activity-alias')]
assert len(aliases)==24
assert sum(a.get(ns+'enabled')=='true' for a in aliases)==1
assert not [x for x in xml.iter('receiver') if x.get(ns+'name') in ('.LunarIconRefreshReceiver','.LunarIconPinReceiver')]
assert not [x for x in xml.iter('provider') if x.get(ns+'name')=='.LunarIconDataProvider']
assert not (ASSETS/'hyperlicham_lunar_dynamic.mtz').exists()
assert not (BASE/'LunarDynamicIcon.java').exists()
assert (BASE/'LunarIconTileArtwork.java').exists() and (BASE/'LunarIconTileProvider.java').exists()
js=(ASSETS/'app.js').read_text()
assert 'staticAppIconCard()' in js
assert 'Biểu tượng ứng dụng cố định' in js
for stale in ('export-xiaomi-maml','apply-lunar-launcher-icon','lunar-icon-style','pin-lunar-icon-tile','dynamicLunarIconCard'):
 assert stale not in js, stale
assert 'function mascotForDay' in js and 'VIET_ZODIAC' in js
html=(ASSETS/'index.html').read_text()
assert 'layout-polish-v076.css' in html
css=(ASSETS/'layout-polish-v076.css').read_text()
for item in ('@media(max-width:679px)','@media(max-width:359px)','@media(min-width:680px)',
             '.page-heading','.ref-view','.widget-stage','.month-card','.nav','.hub-group-tabs'):
 assert item in css,item
widget=(BASE/'WidgetArtwork.java').read_text()
for feature in ('canvas.scale(w/W,w/W)','float renderSize=Math.min','compactDailyCard()','tallDailyCard()','stackedWeekCard','todayHighlight'):
 assert feature in widget,feature
assert 'canvas.scale(w/W,h/H)' not in widget
catalog=(BASE/'WidgetCatalog.java').read_text()
assert catalog.count('TodayWidgetProvider.class')>=1
assert len([n for n in ['hero','month','agenda','lunar','minimal','weather','classic','neon','week','month_pro'] if '"'+n+'"' in catalog])==10
print('PASS: single branded number 8 + horse launcher icon, legacy alias compatibility, retired MAML/shortcuts, 5-tab compact CSS, 10 responsive widgets.')
